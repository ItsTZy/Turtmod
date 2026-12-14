package com.turtmod.media;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.loader.api.FabricLoader;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.util.Base64;
import java.util.HexFormat;

/**
 * Talks to the small Windows helper (assets/turtmod/native/turtmod-media.exe, source in /helper) that reads the
 * Windows media sessions — the same "now playing" info as the volume flyout — for ANY player (Spotify, YouTube in a
 * browser, Apple Music...). No account, no network, no audio capture. The helper exits when Minecraft closes.
 * Runs only while the Media Player module is on.
 */
public final class MediaHelper {
   private MediaHelper() {
   }

   /** What's playing right now (immutable snapshot, swapped atomically). */
   public record Now(String id, String title, String artist, String album, boolean playing, long positionMs, long durationMs,
                     long updatedEpochMs, double rate, boolean canToggle, boolean canNext, boolean canPrev) {
      /** Smooth position now (players report rarely; the clock fills the gaps and snaps on real seeks). */
      public long position() {
         long p = CLOCK.valid() ? CLOCK.position(System.currentTimeMillis(), System.nanoTime()) : positionMs;
         return durationMs > 0 ? Math.max(0, Math.min(p, durationMs)) : Math.max(0, p);
      }
   }

   /** Smooth playback clock (from the user's Resonance project): extrapolates between reports, slews jitter, snaps seeks. */
   public static final com.turtmod.media.lyrics.PlaybackClock CLOCK = new com.turtmod.media.lyrics.PlaybackClock();

   private static final String RESOURCE = "/assets/turtmod/native/turtmod-media.exe";
   private static volatile Now now;
   private static volatile String status = "Off";
   private static volatile byte[] art;
   private static volatile String artKey = "";
   private static volatile long artVersion;
   private static volatile boolean running;
   private static volatile Process process;
   private static volatile Writer stdin;

   public static Now now() {
      return now;
   }

   public static String status() {
      return status;
   }

   public static byte[] art() {
      return art;
   }

   public static long artVersion() {
      return artVersion;
   }

   public static boolean windows() {
      return System.getProperty("os.name", "").toLowerCase(java.util.Locale.ROOT).contains("win");
   }

   /** Start / stop to match the module switch (called every tick, cheap). */
   public static synchronized void setActive(boolean on) {
      if (on && !running) start();
      else if (!on && running) stop();
   }

   private static void start() {
      if (!windows()) {
         status = "Windows only";
         return;
      }
      running = true;
      Thread t = new Thread(MediaHelper::loop, "TurtMod media helper");
      t.setContextClassLoader(com.turtmod.TurtModClient.class.getClassLoader());
      t.setDaemon(true);
      t.start();
   }

   private static void stop() {
      running = false;
      Writer w = stdin;
      stdin = null;
      try {
         if (w != null) w.close();   // the helper exits when its input closes
      } catch (IOException ignored) {
      }
      Process p = process;
      if (p != null) p.destroy();
      process = null;
      now = null;
      status = "Off";
   }

   private static void loop() {
      int restarts = 0;
      while (running) {
         Path exe;
         try {
            exe = install();
         } catch (IOException e) {
            status = "Helper could not be installed";
            return;
         }
         if (exe == null) {
            status = "Helper missing";
            return;
         }
         long started = System.currentTimeMillis();
         try {
            Process p = new ProcessBuilder(exe.toString()).redirectErrorStream(false).start();
            process = p;
            stdin = new OutputStreamWriter(p.getOutputStream(), StandardCharsets.UTF_8);
            status = "Connected";
            try (BufferedReader r = new BufferedReader(new InputStreamReader(p.getInputStream(), StandardCharsets.UTF_8))) {
               String line;
               while (running && (line = r.readLine()) != null) handle(line);
            }
            p.destroy();
         } catch (IOException e) {
            status = "Helper failed to start";
         }
         if (!running) break;
         now = null;
         if (System.currentTimeMillis() - started > 60_000) restarts = 0;
         if (++restarts > 5) {
            status = "Helper keeps stopping";
            running = false;
            return;
         }
         try {
            Thread.sleep(1000L * restarts);
         } catch (InterruptedException e) {
            return;
         }
      }
   }

   private static void handle(String line) {
      JsonObject o;
      try {
         JsonElement e = JsonParser.parseString(line);
         if (!e.isJsonObject()) return;
         o = e.getAsJsonObject();
      } catch (RuntimeException ignored) {
         return;
      }
      switch (str(o, "t")) {
         case "sessions" -> {
            String current = str(o, "current");
            JsonArray arr = o.has("list") && o.get("list").isJsonArray() ? o.getAsJsonArray("list") : new JsonArray();
            JsonObject pick = null, playing = null, first = null;
            for (JsonElement el : arr) {
               if (!el.isJsonObject()) continue;
               JsonObject s = el.getAsJsonObject();
               if (ignored(str(s, "id"))) continue;   // "Ignore Apps" list
               if (first == null) first = s;
               if (playing == null && "Playing".equals(str(s, "status"))) playing = s;
               if (str(s, "id").equals(current)) pick = s;
            }
            // what Windows calls "current"; but a playing app wins over a paused "current" one
            if (pick == null || (!"Playing".equals(str(pick, "status")) && playing != null)) pick = playing != null ? playing : pick != null ? pick : first;
            if (pick == null || str(pick, "title").isEmpty()) {
               now = null;
               return;
            }
            long start = num(pick, "startMs"), end = num(pick, "endMs");
            Now prev = now;
            String artist = str(pick, "artist");
            com.turtmod.config.TurtModConfig mc = com.turtmod.TurtModClient.getConfig();
            if (mc != null && mc.hud.mediaShowApp) {
               String app = appName(str(pick, "id"));
               if (!app.isEmpty()) artist = artist.isEmpty() ? app : artist + " · " + app;
            }
            Now next = new Now(str(pick, "id"), str(pick, "title"), artist, str(pick, "album"), "Playing".equals(str(pick, "status")),
               Math.max(0, num(pick, "positionMs") - start), Math.max(0, end - start), num(pick, "updatedEpochMs"),
               pick.has("rate") ? pick.get("rate").getAsDouble() : 1.0,
               bool(pick, "canToggle"), bool(pick, "canNext"), bool(pick, "canPrev"));
            long wall = System.currentTimeMillis(), nano = System.nanoTime();
            boolean sameTrack = prev != null && prev.id().equals(next.id()) && prev.title().equals(next.title()) && prev.artist().equals(next.artist());
            if (sameTrack) CLOCK.report(next.positionMs(), next.updatedEpochMs(), next.playing(), next.rate(), wall, nano);
            else {
               CLOCK.reset(next.positionMs(), next.playing(), wall, nano);
               CLOCK.report(next.positionMs(), next.updatedEpochMs(), next.playing(), next.rate(), wall, nano);
            }
            now = next;
         }
         case "art" -> {
            Now n = now;
            String key = str(o, "key");
            if (n != null && !str(o, "id").equals(n.id())) return;
            try {
               art = Base64.getDecoder().decode(str(o, "png"));
               artKey = key;
               artVersion++;
            } catch (IllegalArgumentException ignored) {
            }
         }
         default -> {
         }
      }
   }

   /** Key of the cover currently loaded ("title|artist"), so a stale cover isn't shown for a new song. */
   public static String artKey() {
      return artKey;
   }

   public static void togglePlayPause() {
      Now n = now;
      if (n != null) send("toggle " + n.id());
   }

   public static void next() {
      Now n = now;
      if (n != null) send("next " + n.id());
   }

   public static void previous() {
      Now n = now;
      if (n != null) send("prev " + n.id());
   }

   private static void send(String command) {
      Writer w = stdin;
      if (w == null) return;
      Thread t = new Thread(() -> {   // never block the game thread on the pipe
         try {
            synchronized (MediaHelper.class) {
               w.write(command + "\n");
               w.flush();
            }
         } catch (IOException ignored) {
         }
      }, "TurtMod media command");
      t.setDaemon(true);
      t.start();
   }

   private static Path install() throws IOException {
      byte[] bytes;
      try (InputStream in = MediaHelper.class.getResourceAsStream(RESOURCE)) {
         if (in == null) return null;
         bytes = in.readAllBytes();
      }
      String hash;
      try {
         hash = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes)).substring(0, 12);
      } catch (Exception e) {
         throw new IOException(e);
      }
      Path dir = FabricLoader.getInstance().getConfigDir().resolve("turtmod").resolve("bin");
      Files.createDirectories(dir);
      Path target = dir.resolve("turtmod-media-" + hash + ".exe");
      if (Files.isRegularFile(target) && Files.size(target) == bytes.length) return target;
      Path tmp = Files.createTempFile(dir, "turtmod-media", ".tmp");
      try {
         Files.write(tmp, bytes);
         Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
      } finally {
         Files.deleteIfExists(tmp);
      }
      try (var old = Files.list(dir)) {   // remove helpers from older TurtMod versions
         old.filter(p -> p.getFileName().toString().startsWith("turtmod-media-") && !p.equals(target)).forEach(p -> {
            try {
               Files.deleteIfExists(p);
            } catch (IOException ignored) {
            }
         });
      } catch (IOException ignored) {
      }
      return target;
   }

   private static String str(JsonObject o, String k) {
      return o.has(k) && o.get(k).isJsonPrimitive() ? o.get(k).getAsString() : "";
   }

   private static long num(JsonObject o, String k) {
      try {
         return o.has(k) ? o.get(k).getAsLong() : 0;
      } catch (RuntimeException e) {
         return 0;
      }
   }

   private static boolean bool(JsonObject o, String k) {
      return o.has(k) && o.get(k).isJsonPrimitive() && o.get(k).getAsBoolean();
   }

   /** Windows session id ("Spotify.exe", "SpotifyAB.SpotifyMusic_zpd...!Spotify", "Chrome") to a short app name. */
   static String appName(String id) {
      if (id == null || id.isBlank()) return "";
      String n = id;
      int bang = n.lastIndexOf('!');
      if (bang >= 0 && bang < n.length() - 1) n = n.substring(bang + 1);
      n = n.replaceAll("(?i)\\.exe$", "");
      int slash = Math.max(n.lastIndexOf('\\'), n.lastIndexOf('/'));
      if (slash >= 0) n = n.substring(slash + 1);
      if (n.equalsIgnoreCase("msedge")) n = "Edge";
      return n.isEmpty() ? n : Character.toUpperCase(n.charAt(0)) + n.substring(1);
   }

   /** True when the session id matches a word in "Ignore Apps" (comma separated, case ignored). */
   static boolean ignored(String id) {
      com.turtmod.config.TurtModConfig c = com.turtmod.TurtModClient.getConfig();
      if (c == null || c.hud.mediaIgnoreApps == null || c.hud.mediaIgnoreApps.isBlank() || id == null) return false;
      String low = id.toLowerCase(java.util.Locale.ROOT);
      for (String w : c.hud.mediaIgnoreApps.split(",")) {
         String t = w.trim().toLowerCase(java.util.Locale.ROOT);
         if (!t.isEmpty() && low.contains(t)) return true;
      }
      return false;
   }
}
