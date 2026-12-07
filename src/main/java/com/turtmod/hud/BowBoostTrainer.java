package com.turtmod.hud;

import com.turtmod.config.TurtModConfig;
import net.minecraft.class_1293;
import net.minecraft.class_1294;
import net.minecraft.class_1297;
import net.minecraft.class_1299;
import net.minecraft.class_1799;
import net.minecraft.class_1802;
import net.minecraft.class_1893;
import net.minecraft.class_2338;
import net.minecraft.class_243;
import net.minecraft.class_310;
import net.minecraft.class_327;
import net.minecraft.class_332;
import net.minecraft.class_638;
import net.minecraft.class_746;

/**
 * Bow Boost Trainer: coaches bow boosting, never does it for you (no input, no aiming, no release).
 * Shows the pitch window where a release would hit you (for your real speed / jump / Speed effect), the draw ticks,
 * and after each attempt a grade with the boost you got and one hint. Plays by the rules of the server you're on:
 * 1.21.11 rules by default, old (1.8-style) rules detected from your first arrow.
 */
public final class BowBoostTrainer {
   private BowBoostTrainer() {
   }

   private static final int W = 170, LINE = 10, PAD = 4;
   private static final int GOOD = 0xFF6BE675, WARN = 0xFFFFC14D, BAD = 0xFFFF6B6B;

   // ---- live state (refreshed each tick while holding a bow)
   private static final BowBoostSim.State S = new BowBoostSim.State();
   private static double lastX, lastY, lastZ, groundY;
   private static boolean havePos;
   private static boolean holding, charging;
   private static int draw, speedLvl, punch;
   private static float pitch;
   private static float[] window;       // for the current draw ("release now")
   private static float[] best;         // {draw, lo, hi} best draw for this state
   private static boolean predictHit;
   private static String blocked;       // red reason when a boost can't work here
   private static String phase = "";
   private static long tick;
   private static long showUntil;

   // ---- attempt tracking
   private enum Phase { IDLE, RELEASED, HIT, FLYING }
   private static Phase state = Phase.IDLE;
   private static long releaseTick, hitTick;
   private static float relPitch;
   private static int relDraw, relBestDraw;
   private static float[] relWindow;
   private static double relMx, relMz;
   private static boolean relGround, relForward, wReleased;
   private static int arrowId = -1;
   private static int arrowStill;
   private static double boostSpeed, startX, startZ;
   private static boolean leftGround;

   // ---- result
   private static String grade, gradeLine, hint;
   private static boolean lastPredict;
   private static String resultText;
   private static int resultColor;
   private static long resultUntil;

   private static void result(String text, int color) {
      resultText = text;
      resultColor = color;
      resultUntil = tick + 50;
   }

   private static void sound(net.minecraft.class_3414 ev, float pitchMul, float vol) {
      TurtModConfig c = com.turtmod.TurtModClient.getConfig();
      if (c == null || !c.hud.bowBoostSound) return;
      class_310.method_1551().method_1483().method_4873(net.minecraft.class_1109.method_4757(ev, pitchMul, vol));
   }
   private static int gradeColor;
   private static int attempts, hits;
   private static double bestDist;

   // ---- server rules: null = unknown (assume 1.21.11), per server address
   private static String rulesFor;
   private static Boolean legacy;

   public static boolean enabled(TurtModConfig c) {
      return c != null && c.misc.enabled && c.hud.bowBoostTrainer;
   }

   private static boolean isBow(class_1799 s) {
      return s != null && !s.method_7960() && s.method_31574(class_1802.field_8102);
   }

   private static int punchLevel(class_1799 bow) {
      try {
         for (var e : bow.method_58657().method_57539()) {
            if (e.getKey().method_40225(class_1893.field_9116)) return e.getIntValue();
         }
      } catch (RuntimeException ignored) {
      }
      return 0;
   }

   private static String serverKey(class_310 mc) {
      return mc.method_1558() != null && mc.method_1558().field_3761 != null ? mc.method_1558().field_3761 : "singleplayer";
   }

   // ------------------------------------------------------------------ tick

   public static void tick(class_310 mc, TurtModConfig c) {
      if (!enabled(c)) {
         state = Phase.IDLE;
         return;
      }
      class_746 p = mc.field_1724;
      class_638 w = mc.field_1687;
      if (p == null || w == null) {
         havePos = false;
         return;
      }
      tick++;
      String sk = serverKey(mc);
      if (!sk.equals(rulesFor)) {
         rulesFor = sk;
         legacy = null;
      }
      double x = p.method_23317(), y = p.method_23318(), z = p.method_23321();
      if (!havePos) {
         lastX = x;
         lastY = y;
         lastZ = z;
         havePos = true;
      }
      boolean ground = p.method_24828();
      if (ground) groundY = y;
      class_1799 main = p.method_6047(), off = p.method_6079();
      class_1799 bow = isBow(main) ? main : isBow(off) ? off : null;
      punch = bow == null ? 0 : punchLevel(bow);
      holding = bow != null && punch > 0;   // Punch bows only: without Punch the boost is too small to be worth coaching
      charging = holding && p.method_6115() && isBow(p.method_6030());
      draw = charging ? p.method_6048() : 0;
      pitch = p.method_36455();
      class_1293 sp = p.method_6112(class_1294.field_5904);
      speedLvl = sp == null ? 0 : sp.method_5578() + 1;

      // phase of the jump
      double vy = p.method_18798().field_1351;
      phase = ground ? "ground" : vy > 0.15 ? "rising" : vy > -0.15 ? "peak" : "falling";

      // the prediction (only while holding a bow: costs a few thousand arithmetic steps)
      window = null;
      if (!holding) best = null;
      predictHit = false;
      blocked = null;
      if (holding) {
         showUntil = tick + 60;
         S.x = x;
         S.y = y;
         S.z = z;
         S.mx = x - lastX;
         S.my = y - lastY;
         S.mz = z - lastZ;
         class_243 v = p.method_18798();
         S.vx = v.field_1352;
         S.vy = v.field_1351;
         S.vz = v.field_1350;
         S.onGround = ground;
         S.sprint = p.method_5624();
         S.forward = mc.field_1690.field_1894.method_1434();
         S.jumpHeld = mc.field_1690.field_1903.method_1434();
         S.moveSpeed = p.method_6029();
         S.yaw = p.method_36454();
         S.groundY = groundY;
         S.ceilingY = ceiling(w, x, y, z);
         S.legacy = Boolean.TRUE.equals(legacy);
         if (p.method_68878()) blocked = "creative: you can't be hit";
         else if (p.method_5799()) blocked = "in water";
         else if (p.method_18808(bow).method_7960()) blocked = "no arrows";
         if (charging && draw >= 3) {
            window = BowBoostSim.window(S, draw, pitch);
            predictHit = blocked == null && BowBoostSim.hitTicks(S, pitch, draw) > 0;
         }
         if (predictHit && !lastPredict && c.hud.bowBoostSound) sound(net.minecraft.class_3417.field_15204.comp_349(), 1.8f, 0.5f);   // tick: let go now
         if (tick % 4 == 0 || best == null) best = BowBoostSim.bestDraw(S);
         if (window == null && !charging && best != null) window = new float[]{best[1], best[2]};
         if (blocked == null && best == null && !Double.isNaN(S.ceilingY)) blocked = "low ceiling";
      }

      lastPredict = predictHit;

      // attempt bookkeeping
      if (state == Phase.RELEASED) {
         if (relForward && !mc.field_1690.field_1894.method_1434()) wReleased = true;
         boolean gone = false;
         if (arrowId >= 0) {
            class_1297 a = w.method_8469(arrowId);
            if (a == null) gone = true;
            else if (a.method_18798().method_1027() < 1.0E-4) gone = ++arrowStill > 2;
         }
         if (gone || tick - releaseTick > 60) missed();
      } else if (state == Phase.HIT && tick - hitTick > 4) {
         finishHit(Math.hypot(p.method_18798().field_1352, p.method_18798().field_1350), x, z);   // no velocity packet seen
      } else if (state == Phase.FLYING) {
         if (!ground) leftGround = true;
         if ((leftGround && ground) || tick - hitTick > 40) {
            double dist = Math.hypot(x - startX, z - startZ);
            bestDist = Math.max(bestDist, dist);
            gradeLine = String.format(java.util.Locale.ROOT, "+%.2f b/t  %.1f blocks", boostSpeed, dist);
            if (resultColor != BAD) {
               long n = Math.round(dist);
               result("\u2713 " + n + (n == 1 ? " block" : " blocks"), resultColor);
            }
            state = Phase.IDLE;
            showUntil = tick + 80;
         }
      }
      lastX = x;
      lastY = y;
      lastZ = z;
   }

   private static double ceiling(class_638 w, double x, double y, double z) {
      int bx = (int) Math.floor(x), bz = (int) Math.floor(z), by = (int) Math.floor(y + 1.8);
      for (int k = 0; k < 7; k++) {
         class_2338 pos = new class_2338(bx, by + k, bz);
         if (!w.method_8320(pos).method_26220(w, pos).method_1110()) return by + k;
      }
      return Double.NaN;
   }

   // ------------------------------------------------------------------ events (from BowBoostMixins)

   /** You let go of the use key (class_636.method_2897). */
   public static void onRelease(class_310 mc) {
      TurtModConfig c = com.turtmod.TurtModClient.getConfig();
      class_746 p = mc.field_1724;
      if (!enabled(c) || p == null || !isBow(p.method_6030()) || punchLevel(p.method_6030()) <= 0) return;
      int d = p.method_6048();
      if (BowBoostSim.pull(d) < 0.1f) return;   // too short: no arrow
      relPitch = p.method_36455();
      relDraw = d;
      relWindow = window != null && charging ? window.clone() : BowBoostSim.window(S, d, relPitch);
      relBestDraw = best != null ? (int) best[0] : -1;
      relMx = S.mx;
      relMz = S.mz;
      relGround = p.method_24828();
      relForward = mc.field_1690.field_1894.method_1434();
      wReleased = false;
      arrowId = -1;
      arrowStill = 0;
      releaseTick = tick;
      state = Phase.RELEASED;
      attempts++;
      grade = null;
      showUntil = tick + 100;
   }

   /** An entity spawned (class_634.method_11112): pick up our arrow and learn the server's rules from it. */
   public static void onSpawn(class_310 mc, net.minecraft.class_2604 pkt) {
      if (state != Phase.RELEASED || arrowId >= 0 || mc.field_1724 == null) return;
      class_1299<?> t = pkt.method_11169();
      if (t != class_1299.field_6122 && t != class_1299.field_6135) return;
      if (pkt.method_11166() != mc.field_1724.method_5628() || tick - releaseTick > 6) return;
      arrowId = pkt.method_11167();
      // modern servers add your movement to the arrow; old ones don't. One moving shot tells them apart.
      double moving = Math.hypot(relMx, relMz);
      if (moving > 0.12) {
         class_243 v = pkt.method_73084();
         float f = BowBoostSim.pull(relDraw) * 3f;
         double p = Math.toRadians(relPitch), yw = Math.toRadians(mc.field_1724.method_36454());
         double ox = -Math.sin(yw) * Math.cos(p) * f, oz = Math.cos(yw) * Math.cos(p) * f;
         double withMove = Math.hypot(v.field_1352 - (ox + relMx), v.field_1350 - (oz + relMz));
         double without = Math.hypot(v.field_1352 - ox, v.field_1350 - oz);
         legacy = without + 0.03 < withMove;
      }
   }

   /** Damage event (class_634.method_49034): was it our arrow hitting us? */
   public static void onDamage(class_310 mc, net.minecraft.class_8143 pkt) {
      if (state != Phase.RELEASED || mc.field_1724 == null) return;
      int me = mc.field_1724.method_5628();
      if (pkt.comp_1267() != me) return;
      boolean ours = arrowId >= 0 ? pkt.comp_1270() == arrowId : pkt.comp_1269() == me && pkt.comp_1270() != me;
      if (!ours) return;
      hitTick = tick;
      state = Phase.HIT;
   }

   /** Velocity set by the server (class_634.method_11132): the boost you actually got. */
   public static void onVelocity(class_310 mc, net.minecraft.class_2743 pkt) {
      if (state != Phase.HIT || mc.field_1724 == null || pkt.method_11818() != mc.field_1724.method_5628()) return;
      class_243 v = pkt.method_73085();
      finishHit(Math.hypot(v.field_1352, v.field_1350), mc.field_1724.method_23317(), mc.field_1724.method_23321());
   }

   private static void finishHit(double speed, double x, double z) {
      hits++;
      boostSpeed = speed;
      startX = x;
      startZ = z;
      leftGround = false;
      state = Phase.FLYING;
      long flight = hitTick - releaseTick;
      boolean centred = relWindow != null && inMiddle(relPitch, relWindow);
      boolean bestDraw = relBestDraw < 0 || relDraw == relBestDraw;
      if (flight > 25) {
         setGrade("LATE", WARN, "arrow took " + flight + "t: shoot higher");
      } else if (centred && bestDraw) {
         setGrade("PERFECT", GOOD, null);
      } else {
         setGrade("GOOD", GOOD, !bestDraw ? "try a " + relBestDraw + " tick draw" : aimHint(relPitch, relWindow, true));
      }
      gradeLine = String.format(java.util.Locale.ROOT, "+%.2f b/t", speed);
      showUntil = tick + 100;
         result(flight > 25 ? "\u2713 late" : "\u2713", flight > 25 ? WARN : GOOD);
         sound(net.minecraft.class_3417.field_14627, 1.2f, 0.5f);   // xp ding: it worked
   }

   private static void missed() {
      state = Phase.IDLE;
      String h;
      if (wReleased) h = "keep W held after shooting";
      else if (relWindow == null) {
         if (!relGround && "falling".equals(phase)) h = "shoot before the jump peaks";
         else if (relBestDraw > 0 && relDraw != relBestDraw) h = "draw " + relBestDraw + " ticks, not " + relDraw;
         else h = "sprint-jump, shoot at the top";
      } else {
         h = aimHint(relPitch, relWindow, false);
         if (h == null) h = "draw " + (relBestDraw > 0 ? relBestDraw : 3) + " ticks and keep W";
      }
      setGrade("MISSED", BAD, h);
      gradeLine = null;
      showUntil = tick + 100;
      // one or two plain words, readable at a glance
      String w;
      if (wReleased) w = "hold W";
      else if (relWindow == null) w = !relGround && "falling".equals(phase) ? "shoot earlier"
         : relBestDraw > 0 && relDraw > relBestDraw ? "let go sooner" : "jump, shoot at top";
      else if (relPitch < relWindow[0]) w = "aim lower";
      else if (relPitch > relWindow[1]) w = "aim higher";
      else w = "let go sooner";
      result("\u2717 " + w, BAD);
      sound(net.minecraft.class_3417.field_14624.comp_349(), 0.7f, 0.4f);
   }

   private static boolean inMiddle(float p, float[] w) {
      float q = (w[1] - w[0]) / 4f;
      return p >= w[0] + q && p <= w[1] - q;
   }

   /** -90 = straight up. "flatter" = towards the horizon, "steeper" = more upwards. */
   private static String aimHint(float p, float[] w, boolean centre) {
      if (w == null) return null;
      float target = centre ? (w[0] + w[1]) / 2f : (p < w[0] ? w[0] + 1 : p > w[1] ? w[1] - 1 : p);
      float d = target - p;
      if (Math.abs(d) < 1f) return null;
      return String.format(java.util.Locale.ROOT, "aim %.0f° %s", Math.abs(d), d > 0 ? "flatter" : "steeper");
   }

   private static void setGrade(String g, int col, String h) {
      grade = g;
      gradeColor = col;
      hint = h;
   }

   // ------------------------------------------------------------------ render
   // No card to read: brackets around the crosshair (green = let go now), a chevron that points where to aim,
   // and a short "✓ 7 blocks" / "✗ aim lower" under the crosshair after each try (movable in the HUD editor).

   private static final int CW = 72, CH = 12;

   public static int getScaledWidth(TurtModConfig c) {
      return Math.round(CW * scale(c));
   }

   public static int getScaledHeight(TurtModConfig c) {
      return Math.round(CH * scale(c));
   }

   private static float scale(TurtModConfig c) {
      return CustomThemeRenderer.getHudScale(c, c.hud.bowBoostHudScalePercent);
   }

   public static int x(class_310 mc, TurtModConfig c) {
      int w = getScaledWidth(c);
      if (c.hud.bowBoostHudX < 0) return mc.method_22683().method_4486() / 2 - w / 2;
      return HudEditorFeature.placeX(mc, c.hud.bowBoostHudX, w);
   }

   public static int y(class_310 mc, TurtModConfig c) {
      int h = getScaledHeight(c);
      if (c.hud.bowBoostHudY < 0) return mc.method_22683().method_4502() / 2 + 26;
      return HudEditorFeature.placeY(mc, c.hud.bowBoostHudY, h);
   }

   public static void render(class_332 ctx, class_310 mc, TurtModConfig c) {
      if (!enabled(c)) return;
      boolean sample = HudPanelsFeature.editing(mc);
      if (!sample && mc.field_1724 == null) return;
      if (!sample && c.hud.bowBoostCrosshairGuide && charging) crosshairCue(ctx, mc);
      String txt = sample ? "\u2713 7 blocks" : resultText;
      if (txt == null || !c.hud.bowBoostGrades || (!sample && tick >= resultUntil)) return;
      float fade = sample ? 1f : Math.min(1f, (resultUntil - tick) / 10f);
      int col = sample ? GOOD : resultColor;
      int a = Math.round(((col >>> 24) & 0xFF) * fade);
      if (a < 8) return;
      col = (a << 24) | (col & 0xFFFFFF);
      int x = x(mc, c), y = y(mc, c);
      float sc = scale(c);
      ctx.method_51448().pushMatrix();
      ctx.method_51448().translate((float) x, (float) y);
      ctx.method_51448().scale(sc, sc);
      class_327 f = mc.field_1772;
      int tw = f.method_1727(txt);
      ctx.method_51433(f, txt, (CW - tw) / 2, 2, col, true);
      ctx.method_51448().popMatrix();
   }

   /** Around the crosshair while you draw: brackets go green when letting go now boosts you;
    *  a small chevron above / below points the way to move your aim. */
   private static void crosshairCue(class_332 ctx, class_310 mc) {
      int cx = mc.method_22683().method_4486() / 2, cy = mc.method_22683().method_4502() / 2;
      int col = blocked != null ? 0xAAFF6B6B : predictHit ? GOOD : 0x66FFFFFF;
      int o = 7, l = 3;
      // four corner brackets
      ctx.method_25294(cx - o, cy - o, cx - o + l, cy - o + 1, col);
      ctx.method_25294(cx - o, cy - o, cx - o + 1, cy - o + l, col);
      ctx.method_25294(cx + o - l + 1, cy - o, cx + o + 1, cy - o + 1, col);
      ctx.method_25294(cx + o, cy - o, cx + o + 1, cy - o + l, col);
      ctx.method_25294(cx - o, cy + o, cx - o + l, cy + o + 1, col);
      ctx.method_25294(cx - o, cy + o - l + 1, cx - o + 1, cy + o + 1, col);
      ctx.method_25294(cx + o - l + 1, cy + o, cx + o + 1, cy + o + 1, col);
      ctx.method_25294(cx + o, cy + o - l + 1, cx + o + 1, cy + o + 1, col);
      if (predictHit || blocked != null) return;
      float[] w = window != null ? window : best != null ? new float[]{best[1], best[2]} : null;
      if (w == null) return;
      int chev = 0xDDFFFFFF;
      if (pitch > w[1]) {          // aiming too flat: look up
         for (int i = 0; i < 3; i++) ctx.method_25294(cx - i, cy - o - 4 + i, cx + i + 1, cy - o - 3 + i, chev);
      } else if (pitch < w[0]) {   // aiming too steep: look down
         for (int i = 0; i < 3; i++) ctx.method_25294(cx - i, cy + o + 5 - i, cx + i + 1, cy + o + 6 - i, chev);
      }
   }
}
