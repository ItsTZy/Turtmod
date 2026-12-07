package com.turtmod.hud;

/**
 * Bow Boost Trainer physics: "if I let go of the bow right now, does my own arrow come back and hit me?"
 * A Java port of the research simulator (plan: C:\Users\hp\.claude\plans\bow-boost-trainer.md), run from the
 * player's REAL current state instead of a scripted run-up. Pure arithmetic, no game objects.
 *
 * <p>1.21.11 rules (verified in the decompiled source):
 * <ul>
 *   <li>bow pull f = ((t/20)^2 + 2(t/20)) / 3, capped at 1; no shot below 0.1 (so 3 ticks minimum); arrow speed f*3
 *       (class_1753.method_7722 / method_7840)</li>
 *   <li>arrow velocity = aim * speed + your last movement (x/z always, y only when you're in the air)
 *       (class_1676.method_24919)</li>
 *   <li>arrow can hit you only after it has "left" you: its box stretched by its velocity and grown by 1.0 no longer
 *       touches yours (class_1676.method_74960); your hitbox is grown by clamp((age-2)/20, 0, 0.3) for the hit test</li>
 *   <li>arrow tick: move, then velocity *0.99, then y -0.05 (class_1665)</li>
 *   <li>player: ground accel = movement speed, air accel 0.026 sprinting / 0.02; friction 0.546 ground / 0.91 air;
 *       y: (vy - 0.08) * 0.98; jump 0.42 (+0.2 forward when sprinting)</li>
 * </ul>
 * Legacy rules (old servers, e.g. 1.8 behind ViaVersion): no movement inheritance, owner hittable from age 5,
 * fixed 0.3 margin.
 */
public final class BowBoostSim {
   private BowBoostSim() {
   }

   public static final float MIN_PITCH = -90f, MAX_PITCH = -30f, STEP = 0.5f;
   private static final double EYE = 1.62 - 0.1;

   /** Everything the prediction needs about you, read once per tick. */
   public static final class State {
      public double x, y, z;            // position now
      public double mx, my, mz;         // last tick's movement (what the arrow inherits)
      public double vx, vy, vz;         // client velocity
      public boolean onGround, sprint, forward, jumpHeld;
      public double moveSpeed;          // movement speed attribute (includes sprint + Speed effect)
      public float yaw;
      public double groundY;            // the floor you'll land on (flat-ground assumption)
      public double ceilingY = Double.NaN;
      public boolean legacy;
   }

   public static float pull(int ticks) {
      float f = ticks / 20f;
      f = (f * f + f * 2f) / 3f;
      return Math.min(1f, f);
   }

   /** Ticks until the arrow hits you if released now at this pitch / draw, or -1 when it misses. */
   public static int hitTicks(State s, float pitch, int draw) {
      float f = pull(draw);
      if (f < 0.1f) return -1;
      double p = Math.toRadians(pitch), yw = Math.toRadians(s.yaw);
      double dx = -Math.sin(yw) * Math.cos(p), dy = -Math.sin(p), dz = Math.cos(yw) * Math.cos(p);
      double spd = f * 3.0;
      double ax = dx * spd, ay = dy * spd, az = dz * spd;
      if (!s.legacy) {
         ax += s.mx;
         az += s.mz;
         if (!s.onGround) ay += s.my;
      }
      double apx = s.x, apy = s.y + EYE, apz = s.z;   // spawns at your current (server) position

      // player copy
      double px = s.x, py = s.y, pz = s.z, pvx = s.vx, pvy = s.vy, pvz = s.vz;
      boolean ground = s.onGround;
      double fx = -Math.sin(yw), fz = Math.cos(yw);    // forward direction (W)
      double inp = s.forward ? 0.98 : 0.0;
      boolean left = false;

      for (int age = 1; age <= 60; age++) {
         // --- player tick (keeps holding W, no longer slowed by the bow)
         if (s.jumpHeld && ground) {
            pvy = Math.max(0.42, pvy);
            if (s.sprint) {
               pvx += fx * 0.2;
               pvz += fz * 0.2;
            }
         }
         boolean wasGround = ground;
         double acc = wasGround ? s.moveSpeed * inp : (s.sprint ? 0.026 : 0.02) * inp;
         pvx += fx * acc;
         pvz += fz * acc;
         px += pvx;
         pz += pvz;
         double ny = py + pvy;
         if (!Double.isNaN(s.ceilingY) && ny + 1.8 > s.ceilingY && pvy > 0) {
            ny = s.ceilingY - 1.8;
            pvy = 0;
         }
         if (ny <= s.groundY) {
            ny = s.groundY;
            pvy = 0;
            ground = true;
         } else {
            ground = false;
         }
         py = ny;
         double fr = wasGround ? 0.546 : 0.91;
         pvx *= fr;
         pvz *= fr;
         pvy = (pvy - 0.08) * 0.98;

         // --- arrow tick
         double bx0 = px - 0.3, by0 = py, bz0 = pz - 0.3, bx1 = px + 0.3, by1 = py + 1.8, bz1 = pz + 0.3;
         if (!left) {
            if (s.legacy) {
               left = age >= 5;
            } else {
               double ax0 = apx - 0.25, ay0 = apy, az0 = apz - 0.25, ax1 = apx + 0.25, ay1 = apy + 0.5, az1 = apz + 0.25;
               if (ax < 0) ax0 += ax; else ax1 += ax;
               if (ay < 0) ay0 += ay; else ay1 += ay;
               if (az < 0) az0 += az; else az1 += az;
               ax0 -= 1; ay0 -= 1; az0 -= 1; ax1 += 1; ay1 += 1; az1 += 1;
               left = !(ax0 < bx1 && ax1 > bx0 && ay0 < by1 && ay1 > by0 && az0 < bz1 && az1 > bz0);
            }
         }
         double ex = apx + ax, ey = apy + ay, ez = apz + az;
         double tBlock = -1;
         if (ey < s.groundY && apy >= s.groundY) tBlock = (apy - s.groundY) / (apy - ey);
         if (!Double.isNaN(s.ceilingY) && ey > s.ceilingY && apy <= s.ceilingY) tBlock = (s.ceilingY - apy) / (ey - apy);
         if (tBlock >= 0) {
            ex = apx + ax * tBlock;
            ey = apy + ay * tBlock;
            ez = apz + az * tBlock;
         }
         if (left) {
            double m = s.legacy ? 0.3 : Math.max(0, Math.min(0.3, (age - 2) / 20.0));
            if (segmentHits(bx0 - m, by0 - m, bz0 - m, bx1 + m, by1 + m, bz1 + m, apx, apy, apz, ex, ey, ez)) return age;
         }
         if (tBlock >= 0) return -1;   // stuck in the floor / ceiling
         apx = ex;
         apy = ey;
         apz = ez;
         ax *= 0.99;
         ay *= 0.99;
         az *= 0.99;
         ay -= 0.05;
         if (apy < s.groundY - 4) return -1;
      }
      return -1;
   }

   /** Segment p0->p1 enters the box from outside (class_238.method_992 style slab test). */
   private static boolean segmentHits(double x0, double y0, double z0, double x1, double y1, double z1,
                                      double ax, double ay, double az, double bx, double by, double bz) {
      if (ax > x0 && ax < x1 && ay > y0 && ay < y1 && az > z0 && az < z1) return false;
      double t0 = 0, t1 = 1;
      double[] p = {ax, ay, az}, d = {bx - ax, by - ay, bz - az}, lo = {x0, y0, z0}, hi = {x1, y1, z1};
      for (int i = 0; i < 3; i++) {
         if (Math.abs(d[i]) < 1e-12) {
            if (p[i] < lo[i] || p[i] > hi[i]) return false;
            continue;
         }
         double ta = (lo[i] - p[i]) / d[i], tb = (hi[i] - p[i]) / d[i];
         if (ta > tb) {
            double t = ta;
            ta = tb;
            tb = t;
         }
         t0 = Math.max(t0, ta);
         t1 = Math.min(t1, tb);
         if (t0 > t1) return false;
      }
      return true;
   }

   /** The hitting pitch range [lo, hi] for this draw that contains (or is nearest to) {@code pitch}; null if none. */
   public static float[] window(State s, int draw, float pitch) {
      float bestLo = Float.NaN, bestHi = Float.NaN, bestDist = Float.MAX_VALUE;
      float runLo = Float.NaN;
      for (float a = MIN_PITCH; a <= MAX_PITCH + 0.001f; a += STEP) {
         boolean hit = hitTicks(s, a, draw) > 0;
         if (hit && Float.isNaN(runLo)) runLo = a;
         boolean end = !hit || a + STEP > MAX_PITCH + 0.001f;
         if (end && !Float.isNaN(runLo)) {
            float runHi = hit ? a : a - STEP;
            float dist = pitch < runLo ? runLo - pitch : pitch > runHi ? pitch - runHi : 0;
            if (dist < bestDist) {
               bestDist = dist;
               bestLo = runLo;
               bestHi = runHi;
            }
            runLo = Float.NaN;
         }
      }
      return Float.isNaN(bestLo) ? null : new float[]{bestLo, bestHi};
   }

   /** Draw (3..8 ticks) with the widest window for this state; {draw, lo, hi} or null when nothing works. */
   public static float[] bestDraw(State s) {
      float[] best = null;
      for (int d = 3; d <= 8; d++) {
         float[] w = window(s, d, -70f);
         if (w != null && (best == null || w[1] - w[0] > best[2] - best[1] + 0.01f)) best = new float[]{d, w[0], w[1]};
      }
      return best;
   }
}
