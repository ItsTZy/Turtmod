package com.turtmod.utils;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.turtmod.TurtModClient;
import com.turtmod.config.TurtModConfig;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.loader.api.FabricLoader;

/**
 * TurtMod's own play history (config/turtmod/play.json): what you played last, servers and worlds mixed.
 * servers.dat stays vanilla's. Saved off the render thread, and only when something changed.
 * Round 11 phase 3 = the recent list; Play (phase 4) adds folders, ping history and play time.
 */
public final class PlayData {
   private PlayData() {
   }

   public static final String SERVER = "server", WORLD = "world";
   private static final int MAX_RECENT = 16;

   public static final class Recent {
      public String type = SERVER;
      /** Server address, or the world's folder name. */
      public String id = "";
      public String name = "";
      public long time;

      public Recent() {
      }

      Recent(String type, String id, String name, long time) {
         this.type = type;
         this.id = id;
         this.name = name;
         this.time = time;
      }

      public boolean isWorld() {
         return WORLD.equals(this.type);
      }

      public String title() {
         if (!this.isWorld()) return ServerNames.display(this.name, this.id);
         return this.name == null || this.name.isBlank() ? this.id : this.name;
      }
   }

   /** Per-server stats (key = lower-case address). */
   public static final class Stats {
      public int sessions;
      public long minutes;
      public long lastPlayed;
      public long firstSeen;
      public String lastMotd = "";
      public String lastVersion = "";
      public boolean lastOnline;
      /** Ping history: one slot per hour for the last 7 days (168), -1 = no sample. {@code histHour} = epoch hour of the newest slot. */
      public int[] hist = new int[0];
      public long histHour;
      /** Bumped on every change of the ping history (not saved): lets history() hand out a cached array. */
      transient int ver;
   }

   /** history() results cached per address+length; rebuilt only when the data or the hour changes. */
   private static final java.util.Map<String, Object[]> HIST_CACHE = new java.util.HashMap<>();

   /** A folder of servers (Play's left column). */
   public static final class Folder {
      public String name = "Folder";
      public int color = 0x7CC35A;
      public List<String> servers = new ArrayList<>();
   }

   private static final class Data {
      List<Recent> recent = new ArrayList<>();
      java.util.Map<String, Stats> stats = new java.util.HashMap<>();
      List<Folder> folders = new ArrayList<>();
      List<String> watch = new ArrayList<>();
      List<String> practice = new ArrayList<>();
      List<String> commands = new ArrayList<>();
      java.util.Map<String, int[]> thumbs = new java.util.HashMap<>();
   }

   /** Ctrl+K: commands you ran, newest first (shown first in an empty palette). */
   public static synchronized List<String> recentCommands() {
      return new ArrayList<>(get().commands);
   }

   public static synchronized void rememberCommand(String label) {
      List<String> c = get().commands;
      c.remove(label);
      c.add(0, label);
      while (c.size() > 6) c.remove(c.size() - 1);
      save();
   }

   /** Worlds marked "Practice" (Home's Practice opens one). */
   public static synchronized boolean isPractice(String folder) {
      return get().practice.contains(folder);
   }

   public static synchronized void setPractice(String folder, boolean on) {
      get().practice.remove(folder);
      if (on) get().practice.add(0, folder);
      save();
   }

   public static synchronized List<String> practiceWorlds() {
      return new ArrayList<>(get().practice);
   }

   /** The colour fingerprint of a world's last written thumbnail (null = none). */
   public static synchronized int[] thumbPrint(String folder) {
      return get().thumbs.get(folder);
   }

   public static synchronized void clearServerPrints() {
      get().thumbs.keySet().removeIf(k -> k.startsWith("server:"));
      save();
   }

   public static synchronized void setThumbPrint(String folder, int[] fp) {
      if (fp == null) get().thumbs.remove(folder);
      else get().thumbs.put(folder, fp);
      save();
   }

   public static final int HOURS = 168;

   public static String key(String address) {
      return address == null ? "" : address.trim().toLowerCase(java.util.Locale.ROOT);
   }

   /** Stats for a server (created on first use). */
   public static synchronized Stats stats(String address) {
      return get().stats.computeIfAbsent(key(address), k -> {
         Stats s = new Stats();
         s.firstSeen = System.currentTimeMillis();
         return s;
      });
   }

   /** What one ping told us, compared with last time. */
   public record PingNews(boolean backOnline, boolean motdChanged, boolean versionChanged) {
   }

   /** Records a ping result (any thread), and returns what changed since the last one. */
   public static synchronized PingNews onPing(String address, boolean online, long pingMs, String motd, String version) {
      Stats s = stats(address);
      boolean back = online && !s.lastOnline && hasHistory(s);
      boolean motdCh = online && motd != null && !s.lastMotd.isEmpty() && !s.lastMotd.equals(motd);
      boolean verCh = online && version != null && !s.lastVersion.isEmpty() && !s.lastVersion.equals(version);
      boolean changed = s.lastOnline != online;
      s.lastOnline = online;
      if (online) {
         changed |= motd != null && !motd.equals(s.lastMotd) || version != null && !version.equals(s.lastVersion);
         if (motd != null) s.lastMotd = motd;
         if (version != null) s.lastVersion = version;
         long hour = System.currentTimeMillis() / 3_600_000L;
         if (s.hist.length != HOURS || hour - s.histHour >= HOURS) {
            s.hist = new int[HOURS];
            java.util.Arrays.fill(s.hist, -1);
            s.histHour = hour;
         }
         for (long h = s.histHour + 1; h <= hour; h++) s.hist[(int) (h % HOURS)] = -1;   // hours with no sample
         s.histHour = Math.max(s.histHour, hour);
         int slot = (int) (hour % HOURS);
         int v = (int) Math.min(32767, Math.max(0, pingMs));
         int nv = s.hist[slot] < 0 ? v : (s.hist[slot] + v) / 2;
         if (nv != s.hist[slot]) {
            s.hist[slot] = nv;
            changed = true;
         }
         s.ver++;
      }
      if (changed) save();   // pings come every few seconds: write only when something really changed
      return new PingNews(back, motdCh, verCh);
   }

   private static boolean hasHistory(Stats s) {
      for (int v : s.hist) if (v >= 0) return true;
      return false;
   }

   /** The last {@code n} hourly samples, oldest first (-1 = none). */
   public static synchronized int[] history(String address, int n) {
      Stats s = get().stats.get(key(address));
      long hourNow = System.currentTimeMillis() / 3_600_000L;
      String ck = address + '#' + n;
      Object[] c = HIST_CACHE.get(ck);
      int ver = s == null ? -1 : s.ver;
      if (c != null && (Integer) c[0] == ver && (Long) c[1] == hourNow) return (int[]) c[2];
      int[] out = new int[n];
      java.util.Arrays.fill(out, -1);
      if (HIST_CACHE.size() > 256) HIST_CACHE.clear();
      HIST_CACHE.put(ck, new Object[]{ver, hourNow, out});
      if (s == null || s.hist.length != HOURS) return out;
      long now = System.currentTimeMillis() / 3_600_000L;
      for (int i = 0; i < n; i++) {
         long h = now - (n - 1 - i);
         if (h > s.histHour || s.histHour - h >= HOURS) continue;
         out[i] = s.hist[(int) (h % HOURS)];
      }
      return out;
   }

   /** Your usual ping to a server around this time of day (last week), or -1 when we don't know yet. */
   public static synchronized int usualPing(String address) {
      Stats s = get().stats.get(key(address));
      if (s == null || s.hist.length != HOURS) return -1;
      long now = System.currentTimeMillis() / 3_600_000L;
      long sum = 0;
      int n = 0;
      for (int d = 1; d <= 7; d++) {
         for (int off = -1; off <= 1; off++) {
            long h = now - d * 24L + off;
            if (h > s.histHour || s.histHour - h >= HOURS) continue;
            int v = s.hist[(int) (h % HOURS)];
            if (v >= 0) {
               sum += v;
               n++;
            }
         }
      }
      return n >= 2 ? (int) (sum / n) : -1;
   }

   // ── sessions (time played) ──
   private static String sessionAddr;
   private static long sessionStart;

   public static synchronized void sessionStart(String address) {
      sessionEnd();
      sessionAddr = address;
      sessionStart = System.currentTimeMillis();
      Stats s = stats(address);
      s.sessions++;
      s.lastPlayed = sessionStart;
      save();
   }

   public static synchronized void sessionEnd() {
      if (sessionAddr == null) return;
      long mins = (System.currentTimeMillis() - sessionStart) / 60_000L;
      Stats s = stats(sessionAddr);
      s.minutes += Math.max(0, mins);
      s.lastPlayed = System.currentTimeMillis();
      sessionAddr = null;
      save();
   }

   // ── folders + watch list ──
   public static synchronized List<Folder> folders() {
      return get().folders;
   }

   public static synchronized void changedFolders() {
      save();
   }

   public static synchronized boolean watching(String address) {
      return get().watch.contains(key(address));
   }

   public static synchronized void setWatching(String address, boolean on) {
      List<String> w = get().watch;
      w.remove(key(address));
      if (on) w.add(key(address));
      save();
   }

   public static synchronized List<String> watchList() {
      return new ArrayList<>(get().watch);
   }

   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
   private static Data data;

   private static Path file() {
      return FabricLoader.getInstance().getConfigDir().resolve("turtmod").resolve("play.json");
   }

   private static synchronized Data get() {
      if (data != null) return data;
      Data d = null;
      try {
         Path f = file();
         if (Files.exists(f)) d = GSON.fromJson(Files.readString(f, StandardCharsets.UTF_8), Data.class);
      } catch (Exception e) {
         TurtLogger.error("Could not read play.json, starting fresh: " + e);
      }
      if (d == null) {   // first run: bring over the old "last 5 servers"
         d = new Data();
         TurtModConfig c = TurtModClient.getConfig();
         if (c != null && c.misc.recentServers != null) {
            for (TurtModConfig.RecentServer r : c.misc.recentServers) {
               if (r != null && r.address != null && !r.address.isBlank()) d.recent.add(new Recent(SERVER, r.address, r.name, r.time));
            }
         }
      }
      if (d.recent == null) d.recent = new ArrayList<>();
      if (d.stats == null) d.stats = new java.util.HashMap<>();
      if (d.folders == null) d.folders = new ArrayList<>();
      if (d.watch == null) d.watch = new ArrayList<>();
      if (d.practice == null) d.practice = new ArrayList<>();
      if (d.commands == null) d.commands = new ArrayList<>();
      if (d.thumbs == null) d.thumbs = new java.util.HashMap<>();
      d.recent.removeIf(r -> r == null || r.id == null || r.id.isBlank());
      data = d;
      return d;
   }

   /** Newest first (a copy). */
   public static synchronized List<Recent> recent() {
      return new ArrayList<>(get().recent);
   }

   public static void recordServer(String name, String address) {
      record(SERVER, address, name);
   }

   public static void recordWorld(String folder, String name) {
      record(WORLD, folder, name);
   }

   private static synchronized void record(String type, String id, String name) {
      if (id == null || id.isBlank()) return;
      Data d = get();
      d.recent.removeIf(r -> r.type.equals(type) && r.id.equalsIgnoreCase(id));
      d.recent.add(0, new Recent(type, id, name, System.currentTimeMillis()));
      while (d.recent.size() > MAX_RECENT) d.recent.remove(d.recent.size() - 1);
      save();
   }

   /** Forget one entry (the ✕ on a Home tile). */
   public static synchronized void remove(String type, String id) {
      if (get().recent.removeIf(r -> r.type.equals(type) && r.id.equalsIgnoreCase(id))) save();
   }

   /** The name we last saw for a world folder (worlds have no list of their own here). */
   public static synchronized String worldName(String folder) {
      for (Recent r : get().recent) if (r.isWorld() && r.id.equals(folder)) return r.title();
      return folder;
   }

   private static long saveAt;
   private static boolean savePending;

   /** Debounced: at most one write every 2 s (ping results come in bursts); written on the IO pool. */
   private static void save() {
      if (savePending) return;
      savePending = true;
      long delay = Math.max(0, 2000 - (System.currentTimeMillis() - saveAt));
      java.util.concurrent.CompletableFuture.delayedExecutor(delay, java.util.concurrent.TimeUnit.MILLISECONDS, TurtAsync.IO).execute(PlayData::writeNow);
   }

   private static void writeNow() {
      String json;
      synchronized (PlayData.class) {
         savePending = false;
         saveAt = System.currentTimeMillis();
         json = GSON.toJson(get());
      }
      {
         try {
            Path f = file();
            Files.createDirectories(f.getParent());
            Path tmp = f.resolveSibling("play.json.tmp");
            Files.writeString(tmp, json, StandardCharsets.UTF_8);
            Files.move(tmp, f, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
         } catch (Exception e) {
            TurtLogger.error("Could not save play.json: " + e);
         }
      }
   }
}
