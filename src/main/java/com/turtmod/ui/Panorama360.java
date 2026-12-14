package com.turtmod.ui;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import net.minecraft.class_10539;
import net.minecraft.class_1011;
import net.minecraft.class_1084;
import net.minecraft.class_11405;
import net.minecraft.class_2960;
import net.minecraft.class_310;
import net.minecraft.class_332;
import net.minecraft.class_3300;
import net.minecraft.class_751;
import net.minecraft.class_766;

/**
 * "360 background": a spinning view of a place you were (a world or a server) behind the menus, like the title
 * screen's panorama but yours. Pause menu > "360 background" takes the 6 pictures around you with the game's own
 * panorama camera (4096 px a side; saved, then shrunk to 1024 for the menu) into config/turtmod/panorama.
 */
public final class Panorama360 {
   private Panorama360() {
   }

   /** Cube faces in the order the game's cubemap texture wants them (class_11405). */
   private static final String[] ORDER = {"_1", "_3", "_5", "_4", "_0", "_2"};
   private static final int MAX_SIDE = 1024;

   private static volatile class_10539 pending;
   private static volatile boolean loading;
   private static class_766 spin;
   private static class_2960 texId;
   private static int version;
   private static boolean wantCapture;

   public static File dir() {
      return net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve("turtmod").resolve("panorama").toFile();
   }

   public static boolean has() {
      File d = dir();
      for (int i = 0; i < 6; i++) if (!new File(d, "panorama_" + i + ".png").isFile()) return false;
      return true;
   }

   /** Draws the spinning 360 background; false when there is none (yet). */
   public static boolean render(class_332 ctx, int w, int h) {
      if (!has()) return false;
      try {
         if (pending != null) {   // upload on the render thread
            class_10539 c = pending;
            pending = null;
            class_310 mc = class_310.method_1551();
            if (texId != null) mc.method_1531().method_4615(texId);
            texId = class_2960.method_60655("turtmod", "panorama360/v" + (++version));
            Tex t = new Tex(texId);
            t.method_65857(c);
            mc.method_1531().method_4616(texId, t);
            spin = new class_766(new class_751(texId));
         }
         if (spin == null) {
            startLoad();
            ctx.method_25294(0, 0, w, h, 0xFF0B0E12);
            return true;
         }
         spin.method_3317(ctx, w, h, true);
         return true;
      } catch (Throwable t) {
         com.turtmod.utils.TurtLogger.info("360 background failed: " + t);
         spin = null;
         return false;
      }
   }

   private static void startLoad() {
      if (loading) return;
      loading = true;
      Thread th = new Thread(() -> {
         try {
            pending = load();
         } catch (Throwable t) {
            com.turtmod.utils.TurtLogger.info("360 background not readable: " + t);
         } finally {
            loading = false;
         }
      }, "TurtMod 360 background");
      th.setContextClassLoader(Panorama360.class.getClassLoader());   // knot loader (see thread rule)
      th.setDaemon(true);
      th.start();
   }

   /** Reads the 6 sides, shrinks them to at most 1024 px and stacks them like the game's cubemap loader does. */
   static class_10539 load() throws IOException {
      File d = dir();
      class_1011 all = null;
      int t = 0;
      for (int k = 0; k < 6; k++) {
         class_1011 face;
         try (InputStream in = new FileInputStream(new File(d, "panorama" + ORDER[k] + ".png"))) {
            face = class_1011.method_4309(in);
         }
         try {
            int s = Math.min(face.method_4307(), face.method_4323());
            if (all == null) {
               t = Math.min(s, MAX_SIDE);
               all = new class_1011(t, t * 6, false);
            }
            class_1011 small = face;
            if (s != t) {   // nearest-neighbour shrink (the menu shows it blurred and dim anyway)
               small = new class_1011(t, t, false);
               for (int y = 0; y < t; y++) {
                  int sy = y * s / t;
                  for (int x = 0; x < t; x++) small.method_61941(x, y, face.method_61940(x * s / t, sy));
               }
            }
            small.method_47594(all, 0, 0, 0, k * t, t, t, false, true);
            if (small != face) small.close();
         } finally {
            face.close();
         }
      }
      return new class_10539(all, new class_1084(true, false, net.minecraft.class_12253.field_64077, 0f));
   }

   /** The game's cubemap texture, but its sides come from our folder. */
   private static final class Tex extends class_11405 {
      Tex(class_2960 id) {
         super(id);
      }

      @Override
      public class_10539 method_65809(class_3300 rm) throws IOException {
         return load();
      }
   }

   // ── capture ──

   private static final java.util.concurrent.atomic.AtomicInteger saved = new java.util.concurrent.atomic.AtomicInteger();
   private static volatile boolean savedAll, announce;

   /** Pause menu button: take it now (with a message when it is done). */
   public static void requestCapture() {
      wantCapture = true;
   }

   /**
    * Takes the 6 sides around the camera right now, silently: the world is drawn 6 times at 2048 px and shrunk to
    * 1024 (smooth edges), in a fraction of a second; no sound, no chat line, no HUD or hand in the pictures.
    * Called when you leave a world or server from the pause menu, so Home always shows the last place you were.
    */
   public static void captureNow(class_310 mc, boolean tell) {
      if (mc.field_1724 == null || mc.field_1687 == null) return;
      com.turtmod.config.TurtModConfig cfg = com.turtmod.TurtModClient.getConfig();
      File d = dir();
      d.mkdirs();
      net.minecraft.class_276 fb = mc.method_1522();
      net.minecraft.class_1041 win = mc.method_22683();
      int l = win.method_4489(), m = win.method_4506();
      var p = mc.field_1724;
      float pitch = p.method_36455(), yaw = p.method_36454(), pPrev = p.field_6004, yPrev = p.field_5982;
      final int size = 2048;
      saved.set(0);
      savedAll = false;
      announce = tell;
      mc.field_1773.method_35769(false);
      try {
         mc.field_1773.method_76543(new net.minecraft.class_12335(new org.joml.Vector3f(mc.field_1773.method_19418().method_19335())));
         win.method_35642(size);
         win.method_35643(size);
         fb.method_1234(size, size);
         for (int o = 0; o < 6; o++) {
            switch (o) {   // the same 6 directions as the game's own panorama
               case 0 -> { p.method_36456(yaw); p.method_36457(0f); }
               case 1 -> { p.method_36456((yaw + 90f) % 360f); p.method_36457(0f); }
               case 2 -> { p.method_36456((yaw + 180f) % 360f); p.method_36457(0f); }
               case 3 -> { p.method_36456((yaw - 90f) % 360f); p.method_36457(0f); }
               case 4 -> { p.method_36456(yaw); p.method_36457(-90f); }
               default -> { p.method_36456(yaw); p.method_36457(90f); }
            }
            p.field_5982 = p.method_36454();
            p.field_6004 = p.method_36455();
            mc.field_1773.method_76295(net.minecraft.class_9779.field_51956);
            mc.field_1773.method_3188(net.minecraft.class_9779.field_51956);
            final int idx = o;
            net.minecraft.class_318.method_71641(fb, 2, img -> save(img, idx));
         }
      } catch (Throwable t) {
         com.turtmod.utils.TurtLogger.info("360 capture failed: " + t);
      } finally {
         p.method_36457(pitch);
         p.method_36456(yaw);
         p.field_6004 = pPrev;
         p.field_5982 = yPrev;
         mc.field_1773.method_35769(true);
         win.method_35642(l);
         win.method_35643(m);
         fb.method_1234(l, m);
         mc.field_1773.method_76543(null);
      }
      if (cfg != null && !cfg.misc.menuBackground360) {
         cfg.misc.menuBackground360 = true;
         com.turtmod.config.ConfigManager.save(cfg);
      }
   }

   /** Writes one side in the background (to a temp name first, so a half-written file is never loaded). */
   private static void save(class_1011 img, int idx) {
      Thread th = new Thread(() -> {
         try (class_1011 im = img) {
            File d = dir(), tmp = new File(d, "panorama_" + idx + ".tmp"), to = new File(d, "panorama_" + idx + ".png");
            im.method_4325(tmp);
            to.delete();
            if (!tmp.renameTo(to)) com.turtmod.utils.TurtLogger.info("360: could not save side " + idx);
         } catch (Throwable t) {
            com.turtmod.utils.TurtLogger.info("360: side " + idx + " failed: " + t);
         }
         if (saved.incrementAndGet() == 6) savedAll = true;
      }, "TurtMod 360 save");
      th.setContextClassLoader(Panorama360.class.getClassLoader());
      th.setDaemon(true);
      th.start();
   }

   // ── Auto 360: keep the BEST-looking moment of the session, not just wherever you happened to leave ──────────
   /** Score of the picture taken this session (-1 = none yet); reset when you join another world or server. */
   private static float sessionBest = -1f;
   private static Object sessionWorld;
   private static long lastAuto, stillSince;
   private static double lastX, lastY, lastZ;
   private static float lastYaw, lastPitch;
   private static boolean wasPaused, fast;
   private static long lastHurt, fastAt;
   private static double fastX, fastZ;

   /**
    * How good a 360 picture would look from here, 0..100 (scene rules adapted from a well-known client's lobby
    * capture): a survey of the ground 16 blocks around you, 2 blocks apart - flat share, open sky, block variety,
    * gentle relief, things players built, lights, minus water - plus daytime / rain / sky above you. Rejects void,
    * lava, flooded or cliff-only spots. A few hundred heightmap reads: only run when a capture is considered.
    */
   public static float score(class_310 mc) {
      var p = mc.field_1724;
      var w = mc.field_1687;
      if (p == null || w == null || p.method_5869()) return 0f;   // nothing / under water
      net.minecraft.class_243 eye = p.method_33571();
      int fx = (int) Math.floor(p.method_23317()), fy = (int) Math.floor(p.method_23318()), fz = (int) Math.floor(p.method_23321());
      int bottom = w.method_31607();
      int cells = 0, voids = 0, flat = 0, sky = 0, water = 0, lava = 0, built = 0, lights = 0;
      java.util.Set<net.minecraft.class_2248> kinds = new java.util.HashSet<>();
      double sum = 0, sumSq = 0;
      net.minecraft.class_2338.class_2339 pos = new net.minecraft.class_2338.class_2339();
      for (int dx = -16; dx <= 16; dx += 2) {
         for (int dz = -16; dz <= 16; dz += 2) {
            int x = fx + dx, z = fz + dz;
            cells++;
            int ground = w.method_8624(net.minecraft.class_2902.class_2903.field_13203, x, z);   // ignores tree tops
            int top = w.method_8624(net.minecraft.class_2902.class_2903.field_13202, x, z);
            if (ground <= bottom + 1) {
               voids++;
               continue;
            }
            net.minecraft.class_2680 st = w.method_8320(pos.method_10103(x, ground - 1, z));
            net.minecraft.class_2248 blk = st.method_26204();
            kinds.add(blk);
            if (!st.method_26227().method_15769()) {
               if (st.method_26227().method_15767(net.minecraft.class_3486.field_15518)) lava++;
               else water++;
            }
            String id = net.minecraft.class_7923.field_41175.method_10221(blk).method_12832();
            if (isBuilt(id)) built++;
            if (id.contains("lantern") || id.contains("torch") || id.equals("glowstone") || id.equals("shroomlight") || id.contains("campfire")) lights++;
            if (Math.abs(ground - fy) <= 1) flat++;
            if (top <= eye.field_1351 + 2) sky++;
            sum += ground;
            sumSq += (double) ground * ground;
         }
      }
      int real = Math.max(1, cells - voids);
      double mean = sum / real, relief = Math.sqrt(Math.max(0, sumSq / real - mean * mean));
      if (voids > cells * 0.08 || lava > real * 0.05 || water > real * 0.65 || relief > 26) return 10f;   // not a scene
      float flatS = flat / (float) real, skyS = sky / (float) real, waterS = water / (float) real, builtS = built / (float) real;
      float s = 30f * flatS + 15f * skyS + 20f * Math.min(1f, kinds.size() / 14f) + 10f * (float) Math.min(1.0, relief / 5.0)
         + 20f * Math.min(1f, builtS / 0.12f) + 8f * Math.min(1f, lights / 8f) - 10f * waterS;
      if (!w.method_8311(net.minecraft.class_2338.method_49638(eye))) s -= 20f;   // a roof or a cave over you
      long day = Math.floorMod(w.method_8532(), 24000L);
      if (day < 12000L || day > 23300L) s += 15f;   // daytime
      else if (day < 13200L) s += 8f;   // sunset is nice too
      else s -= 10f;
      if (w.method_8419()) s -= 10f;   // rain
      return Math.max(0f, Math.min(100f, s));
   }

   private static boolean isBuilt(String id) {
      for (String k : BUILT) if (id.contains(k)) return true;
      return false;
   }

   private static final String[] BUILT = {"planks", "stairs", "slab", "wall", "fence", "door", "wool", "_bed", "brick", "glass",
      "cobblestone", "lantern", "torch", "concrete", "terracotta", "log"};

   /** Calm: not hurt for 10 s, not moving fast (more than 10 blocks in the last second), FPS 20+. */
   public static boolean calmNow(class_310 mc) {
      return calm(mc);
   }

   private static boolean calm(class_310 mc) {
      long now = System.currentTimeMillis();
      return now - lastHurt > 10_000L && !fast && mc.method_47599() >= 20;
   }

   /** Takes the 360 silently if this spot beats the session's best. Only called when the game is already still. */
   private static void maybeAuto(class_310 mc, String why) {
      com.turtmod.config.TurtModConfig cfg = com.turtmod.TurtModClient.getConfig();
      if (cfg == null || !cfg.misc.menuBackground360Auto) return;
      long now = System.currentTimeMillis();
      float sc = score(mc);
      if (net.fabricmc.loader.api.FabricLoader.getInstance().isDevelopmentEnvironment()) {
         com.turtmod.utils.TurtLogger.info("360 check (" + why + "): score " + Math.round(sc) + ", calm " + calm(mc) + ", best " + Math.round(sessionBest)
            + ", wait " + Math.max(0, 45_000L - (now - lastAuto)) + " ms");
      }
      if (now - lastAuto < 45_000L || !calm(mc)) return;
      if (sc < 40f || sc <= sessionBest + 5f) return;
      lastAuto = now;
      sessionBest = sc;
      captureNow(mc, false);
      com.turtmod.utils.TurtLogger.info("360: new best view (" + why + ", score " + Math.round(sc) + ")");
   }

   /** Leaving from the pause menu: only replace the picture if this spot is at least as good as the session's best. */
   public static void onLeave(class_310 mc) {
      float sc = score(mc);
      if (sessionBest >= 0f && sc <= sessionBest) return;   // a better view was already kept this session
      if (sc < 40f && has()) return;   // a dull spot never replaces a picture you already have
      captureNow(mc, false);
   }

   /** Every client tick: the pause-menu button capture, and picking up freshly saved pictures. */
   public static void tick(class_310 mc) {
      if (mc.field_1687 != sessionWorld) {   // new world / server: start a new session
         sessionWorld = mc.field_1687;
         sessionBest = -1f;
         stillSince = System.currentTimeMillis();
      }
      if (mc.field_1724 != null && mc.field_1687 != null) {
         var p = mc.field_1724;
         boolean moved = Math.abs(p.method_23317() - lastX) > 0.01 || Math.abs(p.method_23318() - lastY) > 0.01 || Math.abs(p.method_23321() - lastZ) > 0.01
            || Math.abs(p.method_36454() - lastYaw) > 0.5f || Math.abs(p.method_36455() - lastPitch) > 0.5f;
         lastX = p.method_23317();
         lastY = p.method_23318();
         lastZ = p.method_23321();
         lastYaw = p.method_36454();
         lastPitch = p.method_36455();
         long now = System.currentTimeMillis();
         if (moved || mc.field_1755 != null || p.field_6235 > 0) stillSince = now;
         if (p.field_6235 > 0) lastHurt = now;
         if (now - fastAt >= 1000L) {   // distance covered in the last second
            fast = Math.hypot(p.method_23317() - fastX, p.method_23321() - fastZ) > 10.0;
            fastX = p.method_23317();
            fastZ = p.method_23321();
            fastAt = now;
         }
         boolean paused = mc.field_1755 instanceof net.minecraft.class_433 || mc.field_1755 instanceof com.turtmod.ui.menu.TurtPauseScreen;
         if (paused && !wasPaused) maybeAuto(mc, "pause");   // the game is already still: nobody sees the hitch
         else if (mc.field_1755 == null && now - stillSince > 8_000L) {   // standing still with no input for a while
            stillSince = now;
            maybeAuto(mc, "idle");
         }
         wasPaused = paused;
      }
      if (wantCapture && mc.field_1755 == null && mc.field_1724 != null && mc.field_1687 != null) {
         wantCapture = false;
         captureNow(mc, true);
      }
      if (savedAll) {
         savedAll = false;
         spin = null;   // load the new pictures next time a menu shows
         if (announce) com.turtmod.ui.shell.ShellToasts.push("360 background saved. You'll see it on Home", 0);
      }
   }
}
