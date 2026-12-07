package com.turtmod.ui.menu;

import net.minecraft.class_310;
import net.minecraft.class_327;
import net.minecraft.class_332;

/**
 * Small drawing kit for the TurtMod menu. Shapes are drawn in real framebuffer pixels (the GUI matrix is
 * scaled down by the GUI scale while drawing them), which gives smooth anti-aliased rounded corners
 * instead of the old stair-step corners at GUI scale 2-4.
 */
public final class Paint {
   private Paint() {
   }

   /** GUI scale (framebuffer pixels per GUI unit). */
   public static float px() {
      class_310 mc = class_310.method_1551();
      return Math.max(1, mc.method_22683().method_4495());
   }

   public static int alpha(int argb, float a) {
      int base = (argb >>> 24) & 0xFF;
      return (Math.round(base * Math.max(0f, Math.min(1f, a))) << 24) | (argb & 0x00FFFFFF);
   }

   public static int mix(int a, int b, float t) {
      t = Math.max(0f, Math.min(1f, t));
      int aa = (a >>> 24) & 255, ar = (a >> 16) & 255, ag = (a >> 8) & 255, ab = a & 255;
      int ba = (b >>> 24) & 255, br = (b >> 16) & 255, bg = (b >> 8) & 255, bb = b & 255;
      return (Math.round(aa + (ba - aa) * t) << 24) | (Math.round(ar + (br - ar) * t) << 16)
         | (Math.round(ag + (bg - ag) * t) << 8) | Math.round(ab + (bb - ab) * t);
   }

   public static void rect(class_332 ctx, float x, float y, float w, float h, int color) {
      if (w <= 0 || h <= 0 || (color >>> 24) == 0) return;
      float s = px();
      ctx.method_51448().pushMatrix();
      ctx.method_51448().scale(1f / s, 1f / s);
      ctx.method_25294(Math.round(x * s), Math.round(y * s), Math.round((x + w) * s), Math.round((y + h) * s), color);
      ctx.method_51448().popMatrix();
   }

   /**
    * A smooth left-to-right gradient in ONE fill (the GPU blends it), instead of many thin strips that show as lines.
    * Done by turning vanilla's top-to-bottom gradient on its side.
    */
   public static void hGradient(class_332 ctx, float x, float y, float w, float h, int left, int right) {
      if (w <= 0 || h <= 0) return;
      float s = px();
      int W = Math.round(w * s), H = Math.round(h * s);
      ctx.method_51448().pushMatrix();
      ctx.method_51448().scale(1f / s, 1f / s);
      ctx.method_51448().translate(Math.round(x * s), Math.round(y * s) + H);
      ctx.method_51448().rotate((float) (-Math.PI / 2));
      ctx.method_25296(0, 0, H, W, left, right);
      ctx.method_51448().popMatrix();
   }

   /**
    * Rounds the corners of something square (a picture, a preview) that sits inside a rounded box: paints the four
    * corner bits outside radius {@code r} in {@code color} (the box's own colour), at device-pixel accuracy.
    */
   public static void cornerMask(class_332 ctx, float x, float y, float w, float h, float r, int color) {
      if (w <= 0 || h <= 0 || r <= 0) return;
      float s = px();
      int X = Math.round(x * s), Y = Math.round(y * s), W = Math.round(w * s), H = Math.round(h * s);
      int R = Math.max(0, Math.min(Math.round(r * s), Math.min(W, H) / 2));
      ctx.method_51448().pushMatrix();
      ctx.method_51448().scale(1f / s, 1f / s);
      for (int i = 0; i < R; i++) {
         double dy = R - i - 0.5;
         int in = (int) Math.round(R - Math.sqrt(Math.max(0, (double) R * R - dy * dy)));
         if (in <= 0) continue;
         ctx.method_25294(X, Y + i, X + in, Y + i + 1, color);
         ctx.method_25294(X + W - in, Y + i, X + W, Y + i + 1, color);
         ctx.method_25294(X, Y + H - 1 - i, X + in, Y + H - i, color);
         ctx.method_25294(X + W - in, Y + H - 1 - i, X + W, Y + H - i, color);
      }
      ctx.method_51448().popMatrix();
   }

   /** Anti-aliased filled rounded rectangle (radius in GUI units). Rows with the same shape are merged. */
   public static void round(class_332 ctx, float x, float y, float w, float h, float r, int color) {
      if (w <= 0 || h <= 0 || (color >>> 24) == 0) return;
      float s = px();
      int X = Math.round(x * s), Y = Math.round(y * s), W = Math.round(w * s), H = Math.round(h * s);
      int R = Math.max(0, Math.min(Math.round(r * s), Math.min(W, H) / 2));
      ctx.method_51448().pushMatrix();
      ctx.method_51448().scale(1f / s, 1f / s);
      fillRounded(ctx, X, Y, W, H, R, color, true);
      ctx.method_51448().popMatrix();
   }

   /** Same shape at GUI resolution and without edge smoothing: for soft things like shadows (far fewer fills). */
   private static void roundCoarse(class_332 ctx, float x, float y, float w, float h, float r, int color) {
      if (w <= 0 || h <= 0 || (color >>> 24) == 0) return;
      int X = Math.round(x), Y = Math.round(y), W = Math.round(w), H = Math.round(h);
      int R = Math.max(0, Math.min(Math.round(r), Math.min(W, H) / 2));
      fillRounded(ctx, X, Y, W, H, R, color, false);
   }

   /** Corner row runs per radius, computed once: {startRow, rowCount, fullInset, coverx1000}. Menus draw
    *  hundreds of rounded shapes per frame, so no sqrt / search per draw. */
   private static final int[][][] RUNS_AA = new int[129][][], RUNS_FLAT = new int[129][][];

   private static int[][] runs(int R, boolean aa) {
      int[][][] cache = aa ? RUNS_AA : RUNS_FLAT;
      if (R < cache.length && cache[R] != null) return cache[R];
      java.util.ArrayList<int[]> out = new java.util.ArrayList<>();
      int i = 0;
      while (i < R) {
         float dy = R - i - 0.5f;
         float inset = R - (float) Math.sqrt(Math.max(0f, R * (float) R - dy * dy));
         int full = (int) Math.ceil(inset);
         float cover = aa ? full - inset : 0f;
         // extend the run while the next rows have the same inset (one fill for all of them)
         int j = i + 1;
         while (j < R) {
            float dy2 = R - j - 0.5f;
            float in2 = R - (float) Math.sqrt(Math.max(0f, R * (float) R - dy2 * dy2));
            int f2 = (int) Math.ceil(in2);
            float c2 = aa ? f2 - in2 : 0f;
            if (f2 != full || Math.abs(c2 - cover) > 0.06f) break;
            j++;
         }
         out.add(new int[]{i, j - i, full, Math.round(cover * 1000f)});
         i = j;
      }
      int[][] t = out.toArray(new int[0][]);
      if (R < cache.length) cache[R] = t;
      return t;
   }

   /**
    * Rounded rect in 7 draws: 3 plain fills + 4 tinted quarters of a cached anti-aliased circle texture (one per
    * radius). The old version drew every corner row as its own fill (~100 per shape); the menu draws hundreds of
    * shapes, and each extra GUI element makes the next one slower to add (profiled: 72% of a menu frame).
    */
   private static void fillRounded(class_332 ctx, int X, int Y, int W, int H, int R, int color, boolean aa) {
      if (R == 0) {
         ctx.method_25294(X, Y, X + W, Y + H, color);
         return;
      }
      net.minecraft.class_2960 tex = circle(R);
      if (tex == null) {   // texture couldn't be made: old row-by-row path
         fillRoundedRows(ctx, X, Y, W, H, R, color, aa);
         return;
      }
      ctx.method_25294(X, Y + R, X + W, Y + H - R, color);          // middle band
      ctx.method_25294(X + R, Y, X + W - R, Y + R, color);          // top strip
      ctx.method_25294(X + R, Y + H - R, X + W - R, Y + H, color);  // bottom strip
      var pipe = net.minecraft.class_10799.field_56883;
      int T = 2 * R;
      ctx.method_25293(pipe, tex, X, Y, 0, 0, R, R, R, R, T, T, color);                    // top left
      ctx.method_25293(pipe, tex, X + W - R, Y, R, 0, R, R, R, R, T, T, color);            // top right
      ctx.method_25293(pipe, tex, X, Y + H - R, 0, R, R, R, R, R, T, T, color);            // bottom left
      ctx.method_25293(pipe, tex, X + W - R, Y + H - R, R, R, R, R, R, R, T, T, color);    // bottom right
   }

   private static final java.util.Map<Integer, net.minecraft.class_2960> CIRCLES = new java.util.HashMap<>();
   private static final java.util.Set<Integer> FAILED = new java.util.HashSet<>();

   /** A white circle of radius R (alpha = coverage, 4x4 samples per pixel), registered once per radius. */
   private static net.minecraft.class_2960 circle(int R) {
      net.minecraft.class_2960 id = CIRCLES.get(R);
      if (id != null || FAILED.contains(R)) return id;
      try {
         int T = 2 * R;
         net.minecraft.class_1011 img = new net.minecraft.class_1011(T, T, true);
         for (int y = 0; y < T; y++) {
            for (int x = 0; x < T; x++) {
               int in = 0;
               for (int sy = 0; sy < 4; sy++) {
                  for (int sx = 0; sx < 4; sx++) {
                     float dx = x + (sx + 0.5f) / 4f - R, dy = y + (sy + 0.5f) / 4f - R;
                     if (dx * dx + dy * dy <= R * (float) R) in++;
                  }
               }
               img.method_61941(x, y, (Math.round(in / 16f * 255f) << 24) | 0xFFFFFF);
            }
         }
         id = net.minecraft.class_2960.method_60655("turtmod", "ui/circle_" + R);
         final net.minecraft.class_1011 fimg = img;
         class_310.method_1551().method_1531().method_4616(id, new net.minecraft.class_1043(() -> "turtmod circle", fimg));
         CIRCLES.put(R, id);
         return id;
      } catch (RuntimeException e) {
         FAILED.add(R);
         return null;
      }
   }

   private static void fillRoundedRows(class_332 ctx, int X, int Y, int W, int H, int R, int color, boolean aa) {
      ctx.method_25294(X, Y + R, X + W, Y + H - R, color);
      for (int[] run : runs(R, aa)) {
         int i = run[0], n = run[1], full = run[2];
         float cover = run[3] / 1000f;
         int topA = Y + i, botB = Y + H - i;           // top run: [topA, topA+n), bottom run: [botB-n, botB)
         ctx.method_25294(X + full, topA, X + W - full, topA + n, color);
         ctx.method_25294(X + full, botB - n, X + W - full, botB, color);
         if (aa && cover > 0.02f && full > 0) {
            int edge = alpha(color, cover);
            ctx.method_25294(X + full - 1, topA, X + full, topA + n, edge);
            ctx.method_25294(X + W - full, topA, X + W - full + 1, topA + n, edge);
            ctx.method_25294(X + full - 1, botB - n, X + full, botB, edge);
            ctx.method_25294(X + W - full, botB - n, X + W - full + 1, botB, edge);
         }
      }
   }

   /** Rounded outline: an outer rounded rect with an inner one punched out by overpainting {@code inner}. */
   public static void roundBorder(class_332 ctx, float x, float y, float w, float h, float r, int border, int inner) {
      float t = 1f / px() * Math.max(1f, px() / 2f);
      round(ctx, x, y, w, h, r, border);
      round(ctx, x + t, y + t, w - 2 * t, h - 2 * t, Math.max(0, r - t), inner);
   }

   /** Soft drop shadow made of stacked translucent rounded rects. */
   public static void shadow(class_332 ctx, float x, float y, float w, float h, float r, float spread, int color) {
      int steps = 6;
      for (int i = steps; i >= 1; i--) {
         float k = i / (float) steps;
         float e = spread * k;
         roundCoarse(ctx, x - e, y - e * 0.6f + spread * 0.35f, w + 2 * e, h + 2 * e, r + e, alpha(color, (1f - k) * 0.22f + 0.02f));
      }
   }

   /** Line between two points (GUI units), drawn as a strip of device-pixel squares. */
   public static void line(class_332 ctx, float x1, float y1, float x2, float y2, float width, int color) {
      float s = px();
      float ax = x1 * s, ay = y1 * s, bx = x2 * s, by = y2 * s;
      float w = Math.max(1f, width * s * 0.5f);
      int half = Math.max(0, Math.round(w / 2f));
      float dx = bx - ax, dy = by - ay;
      int n = (int) Math.ceil(Math.max(Math.abs(dx), Math.abs(dy)));
      ctx.method_51448().pushMatrix();
      ctx.method_51448().scale(1f / s, 1f / s);
      for (int i = 0; i <= n; i++) {
         float t = n == 0 ? 0f : i / (float) n;
         int px = Math.round(ax + dx * t), py = Math.round(ay + dy * t);
         ctx.method_25294(px - half, py - half, px + half + 1, py + half + 1, color);
      }
      ctx.method_51448().popMatrix();
   }

   public static void text(class_332 ctx, class_327 font, String s, float x, float y, int color) {
      ctx.method_51448().pushMatrix();
      ctx.method_51448().translate(x - (int) x, y - (int) y);
      ctx.method_51433(font, s, (int) x, (int) y, color, false);
      ctx.method_51448().popMatrix();
   }

   public static void textScaled(class_332 ctx, class_327 font, String s, float x, float y, float scale, int color) {
      ctx.method_51448().pushMatrix();
      ctx.method_51448().translate(x, y);
      ctx.method_51448().scale(scale, scale);
      ctx.method_51433(font, s, 0, 0, color, false);
      ctx.method_51448().popMatrix();
   }

   /** Trim {@code s} with an ellipsis so it fits {@code maxW} GUI units at {@code scale}. */
   public static String fit(class_327 font, String s, float maxW, float scale) {
      if (font.method_1727(s) * scale <= maxW) return s;
      String e = "…";
      int lo = 0, hi = s.length();
      while (lo < hi) {
         int mid = (lo + hi + 1) / 2;
         if (font.method_1727(s.substring(0, mid) + e) * scale <= maxW) lo = mid; else hi = mid - 1;
      }
      return s.substring(0, lo) + e;
   }

   /** Exponential approach, frame-rate independent ({@code speed} ≈ 1/seconds). */
   public static float approach(float cur, float target, float dt, float speed) {
      com.turtmod.config.TurtModConfig c = com.turtmod.TurtModClient.getConfig();
      if (c != null && c.misc.reducedMotion) return target;   // Reduced motion: no easing anywhere in the menus
      return cur + (target - cur) * (1f - (float) Math.exp(-speed * dt));
   }
}
