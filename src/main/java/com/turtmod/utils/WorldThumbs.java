package com.turtmod.utils;

import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import net.minecraft.class_310;

/**
 * World thumbnails for Worlds / Home (round 11). A capture is only *requested* while you're calm (still 3 s, not hurt):
 * on the pause menu, 10 s after joining, then every 5 minutes or after moving 24 blocks. {@link SpotScore} then judges
 * the spot (refuse void/lava/water/no-sky/looking down; score >= 34) and a new picture only replaces a nicer old one.
 * The capture itself happens once, right after the world is drawn and before the HUD (no HUD, no menus), at a small size.
 * An 8x8 colour fingerprint decides whether the picture changed enough to be written; the file is
 * saves/&lt;world&gt;/turtmod_thumb.png (vanilla's icon.png is never touched), written on the IO pool via a temp file.
 * Round 12: servers get the same world-only picture in config/turtmod/server-pictures/&lt;server&gt;.png (local only,
 * never sent anywhere; own toggle misc.serverPictures). A capture is refused unless the frame is world-only (no screen
 * other than the pause menu, no chat) and not a near-uniform loading/black frame.
 * Every step is guarded and logs once, and never touches saving or world loading.
 */
public final class WorldThumbs {
   private WorldThumbs() {
   }

   public static final String FILE = "turtmod_thumb.png";
   private static final int W = 192, H = 108;
   // OneClient-style timing: first try 10 s after joining, then every 5 minutes or after moving 24 blocks, and only
   // while "calm" (standing still 3 s, not hurt for 10 s). Each attempt is judged by SpotScore first.
   private static final long FIRST_MS = 10_000, EVERY_MS = 300_000, STILL_MS = 3_000, HURT_MS = 10_000, RETRY_MS = 5_000;
   private static final long FALLBACK_MS = 120_000;   // a place with NO picture yet takes an OK (not dull-refused) spot after 2 min
   private static final double MOVED = 24;
   private static long stillSince, hurtAt, lastTry;
   private static double stillX, stillY, stillZ;
   private static float stillYaw, stillPitch;
   private static final float CHANGE = 18f;   // mean colour difference (0..255) that counts as "changed"

   private static boolean requested, busy, loggedError;
   private static long joinedAt, lastCapture;
   private static boolean firstDone;
   private static double lastX, lastZ;
   private static float lastYaw;

   private static boolean enabled() {
      com.turtmod.config.TurtModConfig c = com.turtmod.TurtModClient.getConfig();
      if (c == null || !c.misc.enabled) return false;
      class_310 mc = class_310.method_1551();
      if (mc.method_1542()) return c.misc.worldThumbs;
      return c.misc.serverPictures && mc.method_1558() != null;
   }

   /** Folder for server pictures. */
   public static Path serverDir() {
      return net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve("turtmod").resolve("server-pictures");
   }

   /** Safe file name for a server address (lower case, [a-z0-9._-] only). */
   public static String serverFile(String address) {
      String a = address.toLowerCase(java.util.Locale.ROOT).trim();
      String safe = a.replaceAll("[^a-z0-9._-]", "_");
      if (safe.isEmpty() || safe.length() > 80 || safe.startsWith(".")) safe = Integer.toHexString(a.hashCode());
      return safe + ".png";
   }

   public static void onJoin() {
      joinedAt = System.currentTimeMillis();
      stillSince = joinedAt;
      hurtAt = 0;
      lastTry = 0;
      firstDone = false;
      requested = false;
   }

   /** Pause menu opened: a good, still moment for a picture. */
   public static void onPause() {
      requested = true;
   }

   /** Called every client tick: decides when to ask for a capture (cheap). */
   public static void tick(class_310 mc) {
      if (!enabled() || mc.field_1724 == null || joinedAt == 0) return;
      long now = System.currentTimeMillis();
      var p = mc.field_1724;
      // calm tracking: any real movement or look-around restarts the "still" clock; getting hurt blocks for 10 s
      double mx = p.method_23317() - stillX, my = p.method_23318() - stillY, mz = p.method_23321() - stillZ;
      float dyaw = Math.abs(net.minecraft.class_3532.method_15393(p.method_36454() - stillYaw));
      float dpitch = Math.abs(p.method_36455() - stillPitch);
      if (mx * mx + my * my + mz * mz > 0.01 || dyaw > 2f || dpitch > 2f) {
         stillSince = now;
         stillX = p.method_23317();
         stillY = p.method_23318();
         stillZ = p.method_23321();
         stillYaw = p.method_36454();
         stillPitch = p.method_36455();
      }
      if (p.field_6235 > 0) hurtAt = now;
      if (!calm(now) || now - lastTry < RETRY_MS) return;
      if (!firstDone) {
         if (now - joinedAt >= FIRST_MS) requested = true;
         return;
      }
      double dx = p.method_23317() - lastX, dz = p.method_23321() - lastZ;
      if (now - lastCapture >= EVERY_MS || dx * dx + dz * dz > MOVED * MOVED) requested = true;
   }

   private static boolean calm(long now) {
      return now - stillSince >= STILL_MS && now - hurtAt >= HURT_MS;
   }

   private static String folder(class_310 mc) {
      net.minecraft.server.MinecraftServer srv = mc.method_1576();
      if (srv == null) return null;
      Path p = srv.method_27050(net.minecraft.class_5218.field_24188).normalize().getFileName();
      return p == null ? null : p.toString();
   }

   /** Right after the world was drawn (before the HUD). Takes the picture when one was requested. */
   public static void afterWorld(class_310 mc) {
      if (!requested || busy || !enabled()) return;
      requested = false;
      try {
         if (mc.field_1724 == null || mc.field_1687 == null) return;
         if (mc.field_1755 != null && !(mc.field_1755 instanceof net.minecraft.class_433)) return;   // only the pause menu
         if (mc.field_1724.method_6113() || mc.field_1724.method_29504()) return;   // sleeping / dead: not a world view
         final String folder;   // fingerprint key ("server:<addr>" for servers)
         final Path dir, target;
         final String cacheKey;
         if (mc.method_1542() && mc.method_1576() != null) {
            String f = folder(mc);
            if (f == null) return;
            folder = f;
            dir = net.fabricmc.loader.api.FabricLoader.getInstance().getGameDir().resolve("saves").resolve(f);
            if (!Files.isDirectory(dir)) return;
            target = dir.resolve(FILE);
            cacheKey = "world:" + f;
         } else {
            net.minecraft.class_642 info = mc.method_1558();
            if (info == null || info.field_3761 == null || info.field_3761.isBlank()) return;
            String addr = info.field_3761.toLowerCase(java.util.Locale.ROOT).trim();
            folder = "server:" + addr;
            dir = serverDir();
            Files.createDirectories(dir);
            target = dir.resolve(serverFile(addr));
            cacheKey = "serverpic:" + addr;
         }
         long now = System.currentTimeMillis();
         if (!calm(now)) return;
         lastTry = now;
         float score = SpotScore.score(mc);
         if (score < 0) return;   // refused spot (void, lava, mostly water, no sky, looking at the floor...)
         if (score < SpotScore.MIN && (Files.exists(target) || now - joinedAt < FALLBACK_MS)) return;   // dull spot
         if (!better(target, score)) return;   // the saved picture is still nicer
         final float spot = score;
         net.minecraft.class_276 fb = mc.method_1522();
         int fw = fb.field_1482, fh = fb.field_1481;
         int down = 1;
         for (int d = 8; d >= 1; d--) {   // shrink on the GPU side, as far as the size divides evenly
            if (fw % d == 0 && fh % d == 0 && fw / d >= W) { down = d; break; }
         }
         busy = true;
         firstDone = true;
         lastCapture = System.currentTimeMillis();
         lastX = mc.field_1724.method_23317();
         lastZ = mc.field_1724.method_23321();
         lastYaw = mc.field_1724.method_36454();
         net.minecraft.class_318.method_71641(fb, down, img -> {
            Path raw = target.resolveSibling(target.getFileName() + ".raw.tmp");
            try {
               img.method_4314(raw);
            } catch (Exception e) {
               fail(e);
               busy = false;
               return;
            } finally {
               img.close();
            }
            TurtAsync.IO.execute(() -> process(folder, target, cacheKey, raw, spot));
         });
      } catch (Throwable t) {
         busy = false;
         fail(t);
      }
   }

   private static void process(String folder, Path file, String cacheKey, Path raw, float spot) {
      try {
         BufferedImage src = javax.imageio.ImageIO.read(raw.toFile());
         Files.deleteIfExists(raw);
         if (src == null) return;
         // cover-crop to 16:9 and scale to 192x108
         // trim 1 px off every edge first: the frame's border rows can be junk
         int sw = Math.max(1, src.getWidth() - 2), sh = Math.max(1, src.getHeight() - 2);
         float sa = sw / (float) sh, ta = W / (float) H;
         int cw = sw, ch = sh, cx = 1, cy = 1;
         if (sa > ta) { cw = Math.round(ch * ta); cx = 1 + (sw - cw) / 2; }
         else { ch = Math.round(cw / ta); cy = 1 + (sh - ch) / 2; }
         BufferedImage out = new BufferedImage(W, H, BufferedImage.TYPE_INT_RGB);
         Graphics2D g = out.createGraphics();
         g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
         g.drawImage(src, 0, 0, W, H, cx, cy, cx + cw, cy + ch, null);
         g.dispose();
         int[] fp = fingerprint(out);
         if (flat(fp)) return;   // near-uniform frame (loading, black, fog wall): not a real world picture
         int[] old = PlayData.thumbPrint(folder);
         if (old != null && Files.exists(file) && difference(old, fp) < CHANGE) return;   // nothing meaningful changed
         Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
         javax.imageio.ImageIO.write(out, "png", tmp.toFile());
         Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
         PlayData.setThumbPrint(folder, fp);
         writeScore(file, spot);
         class_310.method_1551().execute(() -> com.turtmod.ui.shell.ShellImages.invalidate(cacheKey));
      } catch (Throwable t) {
         fail(t);
      } finally {
         busy = false;
      }
   }

   /** Sidecar "<picture>.score": the spot score and when it was taken. */
   private static Path scoreFile(Path picture) {
      return picture.resolveSibling(picture.getFileName() + ".score");
   }

   private static void writeScore(Path picture, float score) {
      try {
         Files.writeString(scoreFile(picture), score + " " + System.currentTimeMillis());
      } catch (Exception ignored) {
      }
   }

   /**
    * True when a spot with {@code score} should replace the saved picture: always when there is none (or it predates
    * scoring), else only if it beats the old score after ageing it (half-life 14 days, never below 30%), so fresh
    * pictures win over time but a great old one isn't replaced by a dull new one.
    */
   private static boolean better(Path picture, float score) {
      try {
         if (!Files.exists(picture)) return true;
         Path sf = scoreFile(picture);
         if (!Files.exists(sf)) return true;
         String[] parts = Files.readString(sf).trim().split(" ");
         float old = Float.parseFloat(parts[0]);
         double days = (System.currentTimeMillis() - Long.parseLong(parts[1])) / 86_400_000.0;
         double kept = old * Math.max(0.3, Math.pow(0.5, days / 14.0));
         return score >= kept;
      } catch (Exception e) {
         return true;
      }
   }

   /** 8x8 average colours (192 numbers). */
   static int[] fingerprint(BufferedImage img) {
      int[] fp = new int[8 * 8 * 3];
      int bw = img.getWidth() / 8, bh = img.getHeight() / 8;
      for (int by = 0; by < 8; by++) {
         for (int bx = 0; bx < 8; bx++) {
            long r = 0, gg = 0, b = 0, n = 0;
            for (int y = by * bh; y < (by + 1) * bh; y += 2) {
               for (int x = bx * bw; x < (bx + 1) * bw; x += 2) {
                  int p = img.getRGB(x, y);
                  r += (p >> 16) & 255;
                  gg += (p >> 8) & 255;
                  b += p & 255;
                  n++;
               }
            }
            int i = (by * 8 + bx) * 3;
            fp[i] = (int) (r / Math.max(1, n));
            fp[i + 1] = (int) (gg / Math.max(1, n));
            fp[i + 2] = (int) (b / Math.max(1, n));
         }
      }
      return fp;
   }

   /** True when every 8x8 block is within a few levels of the average (a blank frame). */
   static boolean flat(int[] fp) {
      long[] avg = new long[3];
      for (int i = 0; i < fp.length; i++) avg[i % 3] += fp[i];
      int n = fp.length / 3;
      float dev = 0;
      for (int i = 0; i < fp.length; i++) dev += Math.abs(fp[i] - avg[i % 3] / (float) n);
      return dev / fp.length < 4f;
   }

   /** Deletes every server picture. Returns how many. */
   public static int deleteAllServers() {
      int n = 0;
      try (var files = Files.list(serverDir())) {
         for (Path f : (Iterable<Path>) files::iterator) {
            String name = f.getFileName().toString();
            if (!name.endsWith(".png")) continue;
            if (Files.deleteIfExists(f)) n++;
         }
      } catch (Exception ignored) {
      }
      PlayData.clearServerPrints();
      com.turtmod.ui.shell.ShellImages.invalidatePrefix("serverpic:");
      return n;
   }

   static float difference(int[] a, int[] b) {
      if (a.length != b.length) return 255;
      long sum = 0;
      for (int i = 0; i < a.length; i++) sum += Math.abs(a[i] - b[i]);
      return sum / (float) a.length;
   }

   private static void fail(Throwable t) {
      if (loggedError) return;
      loggedError = true;
      TurtLogger.error("World thumbnail failed (only logged once): " + t);
   }

   /** Deletes one world's TurtMod thumbnail (never icon.png). */
   public static boolean delete(String folder) {
      try {
         Path f = net.fabricmc.loader.api.FabricLoader.getInstance().getGameDir().resolve("saves").resolve(folder).resolve(FILE);
         boolean ok = Files.deleteIfExists(f);
         PlayData.setThumbPrint(folder, null);
         com.turtmod.ui.shell.ShellImages.invalidate("world:" + folder);
         return ok;
      } catch (Exception e) {
         return false;
      }
   }

   /** Deletes every TurtMod thumbnail in saves/. Returns how many. */
   public static int deleteAll() {
      int n = 0;
      Path saves = net.fabricmc.loader.api.FabricLoader.getInstance().getGameDir().resolve("saves");
      try (var dirs = Files.list(saves)) {
         for (Path d : (Iterable<Path>) dirs::iterator) {
            if (Files.isDirectory(d) && delete(d.getFileName().toString())) n++;
         }
      } catch (Exception ignored) {
      }
      return n;
   }
}
