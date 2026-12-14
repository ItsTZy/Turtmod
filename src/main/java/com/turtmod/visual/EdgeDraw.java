package com.turtmod.visual;

/**
 * Shared box-edge drawing for the Block Outline and Hitboxes: "corners only" (each edge keeps just a piece at both
 * ends) and "tapered" lines (full width at the corners, thinner towards the middle; 1.21.11 lines carry their width
 * per vertex, so this costs nothing). An edge is cut at every point where colour or width changes direction, so
 * gradients stay exact.
 */
public final class EdgeDraw {
   private EdgeDraw() {
   }

   public interface Color {
      int at(double x, double y, double z);
   }

   public interface Line {
      void line(double ax, double ay, double az, double bx, double by, double bz, int ca, int cb, float wa, float wb);
   }

   /** Corner length as a 0..0.5 fraction of the edge (0 = full edges), from a 0-50 % setting. */
   public static float corner(int percent) {
      return percent <= 0 ? 0f : Math.min(0.5f, percent / 100f);
   }

   /** Width multiplier at the inner end, from a 10-100 % setting (100 = even lines). */
   public static float taper(int percent) {
      return percent >= 100 ? 1f : Math.max(0.1f, percent / 100f);
   }

   /**
    * @param splits extra even cuts (gradient stops along the edge); 1 = none
    */
   private static float[] CUTS = new float[16];

   public static void edge(Line out, Color col, double ax, double ay, double az, double bx, double by, double bz,
                           float w, float corner, float taper, int splits) {
      if (corner <= 0f && taper >= 1f && splits <= 1) {
         out.line(ax, ay, az, bx, by, bz, col.at(ax, ay, az), col.at(bx, by, bz), w, w);
         return;
      }
      if (CUTS.length < splits + 6) CUTS = new float[splits + 6];
      float[] cuts = CUTS;   // reused (render thread only)
      int n = 0;
      cuts[n++] = 0f;
      cuts[n++] = 1f;
      if (corner > 0f && corner < 0.5f) { cuts[n++] = corner; cuts[n++] = 1f - corner; }
      else if (taper < 1f) cuts[n++] = 0.5f;
      for (int i = 1; i < splits; i++) cuts[n++] = i / (float) splits;
      java.util.Arrays.sort(cuts, 0, n);
      double dx = bx - ax, dy = by - ay, dz = bz - az;
      for (int i = 0; i + 1 < n; i++) {
         float t0 = cuts[i], t1 = cuts[i + 1];
         if (t1 - t0 < 1e-5f) continue;
         float mid = (t0 + t1) / 2f;
         if (corner > 0f && corner < 0.5f && mid > corner && mid < 1f - corner) continue;   // the gap in the middle
         double x0 = ax + dx * t0, y0 = ay + dy * t0, z0 = az + dz * t0;
         double x1 = ax + dx * t1, y1 = ay + dy * t1, z1 = az + dz * t1;
         out.line(x0, y0, z0, x1, y1, z1, col.at(x0, y0, z0), col.at(x1, y1, z1), width(t0, w, corner, taper), width(t1, w, corner, taper));
      }
   }

   private static float width(float t, float w, float corner, float taper) {
      if (taper >= 1f) return w;
      float reach = corner > 0f && corner < 0.5f ? corner : 0.5f;
      float d = Math.min(1f, Math.min(t, 1f - t) / reach);
      return w * (1f - (1f - taper) * d);
   }
}
