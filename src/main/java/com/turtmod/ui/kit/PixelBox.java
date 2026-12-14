package com.turtmod.ui.kit;

import net.minecraft.class_332;

/**
 * Turtle boxes: soft rounded corners (anti-aliased), hairline borders, plain fills on whole GUI pixels (no textures, no per-pixel loops).
 * The old stair-corner / bevel API is kept so every screen picks up the flat look without changes; the {@code steps}
 * and radius arguments are ignored. The scute (turtle-shell hexagon) stays: it is TurtMod's one signature shape.
 */
public final class PixelBox {
   private PixelBox() {
   }

   private static void fill(class_332 ctx, int x, int y, int w, int h, int color) {
      if (w > 0 && h > 0) ctx.method_25294(x, y, x + w, y + h, color);
   }

   /** Default corner radius (drawing units): cards, buttons, fields. Small things get half their short side. */
   public static final float RADIUS = 4f;

   static float autoRadius(float w, float h) {
      if (Tokens.pixel()) return 0f;   // Pixel style: square everything
      return Math.min(RADIUS, (float) Math.floor(Math.min(w, h) / 2f));
   }

   private static int withAlpha(int color, float cov) {
      int a = Math.round((color >>> 24) * cov);
      return (a << 24) | (color & 0xFFFFFF);
   }

   /** How far row {@code i} (0 = outermost) of a corner with radius {@code r} is pushed in, in screen pixels. */
   private static float inset(float r, int i) {
      float dy = r - (i + 0.5f);
      if (dy <= 0) return 0f;
      return r - (float) Math.sqrt(Math.max(0f, r * r - dy * dy));
   }

   /** Filled rounded rect in screen pixels; {@code aa} = soft outer edge (1-pixel coverage blend). */
   private static void rrect(class_332 ctx, int x, int y, int w, int h, float r, int color, boolean aa) {
      r = Math.min(r, Math.min(w, h) / 2f);
      int band = (int) Math.ceil(r);
      if (band <= 0) {
         fill(ctx, x, y, w, h, color);
         return;
      }
      fill(ctx, x, y + band, w, h - 2 * band, color);
      for (int i = 0; i < band; i++) {
         float in = inset(r, i);
         int full = (int) Math.ceil(in);
         int top = y + i, bot = y + h - 1 - i;
         fill(ctx, x + full, top, w - 2 * full, 1, color);
         if (bot != top) fill(ctx, x + full, bot, w - 2 * full, 1, color);
         float cov = full - in;
         if (aa && full > 0 && cov > 0.04f) {
            int c = withAlpha(color, cov);
            fill(ctx, x + full - 1, top, 1, 1, c);
            fill(ctx, x + w - full, top, 1, 1, c);
            if (bot != top) {
               fill(ctx, x + full - 1, bot, 1, 1, c);
               fill(ctx, x + w - full, bot, 1, 1, c);
            }
         }
      }
   }

   /** A rounded ring {@code t} pixels thick (border only, never under the fill: glass stays even). */
   private static void ring(class_332 ctx, int x, int y, int w, int h, float r, int t, int color) {
      r = Math.min(r, Math.min(w, h) / 2f);
      float ri = Math.max(0f, r - t);
      int band = Math.max(t, (int) Math.ceil(r));
      for (int i = 0; i < band && i < (h + 1) / 2; i++) {
         float oi = inset(r, i);
         int a = (int) Math.ceil(oi);
         int top = y + i, bot = y + h - 1 - i;
         if (i < t) {
            fill(ctx, x + a, top, w - 2 * a, 1, color);
            if (bot != top) fill(ctx, x + a, bot, w - 2 * a, 1, color);
         } else {
            int c = t + (int) Math.ceil(inset(ri, i - t));
            if (c < a) c = a;
            fill(ctx, x + a, top, c - a, 1, color);
            fill(ctx, x + w - c, top, c - a, 1, color);
            if (bot != top) {
               fill(ctx, x + a, bot, c - a, 1, color);
               fill(ctx, x + w - c, bot, c - a, 1, color);
            }
         }
         float cov = a - oi;
         if (a > 0 && cov > 0.04f) {
            int cc = withAlpha(color, cov);
            fill(ctx, x + a - 1, top, 1, 1, cc);
            fill(ctx, x + w - a, top, 1, 1, cc);
            if (bot != top) {
               fill(ctx, x + a - 1, bot, 1, 1, cc);
               fill(ctx, x + w - a, bot, 1, 1, cc);
            }
         }
      }
      int mid = h - 2 * band;
      if (mid > 0) {
         fill(ctx, x, y + band, t, mid, color);
         fill(ctx, x + w - t, y + band, t, mid, color);
      }
   }

   /** Rounded fill + optional border, everything on whole screen pixels (drawn at 1/px scale). */
   public static void rounded(class_332 ctx, float fx, float fy, float fw, float fh, float radius, int fillColor, int border) {
      if (fw <= 0 || fh <= 0) return;
      boolean hasFill = (fillColor >>> 24) != 0, hasBorder = (border >>> 24) != 0;
      if (!hasFill && !hasBorder) return;
      float d = com.turtmod.ui.menu.Paint.px();
      int X = Math.round(fx * d), Y = Math.round(fy * d);
      int W = Math.round((fx + fw) * d) - X, H = Math.round((fy + fh) * d) - Y;
      if (W <= 0 || H <= 0) return;
      float R = Math.max(0f, radius) * d;
      ctx.method_51448().pushMatrix();
      ctx.method_51448().scale(1f / d, 1f / d);
      if (hasBorder) {
         int t = Math.max(1, Math.round(d / 2f));
         if (W <= 2 * t || H <= 2 * t) rrect(ctx, X, Y, W, H, R, border, true);
         else {
            ring(ctx, X, Y, W, H, R, t, border);
            if (hasFill) rrect(ctx, X + t, Y + t, W - 2 * t, H - 2 * t, Math.max(0f, R - t), fillColor, false);
         }
      } else {
         rrect(ctx, X, Y, W, H, R, fillColor, true);
      }
      ctx.method_51448().popMatrix();
   }

   /** Filled shape with soft rounded corners ({@code steps} ignored; radius from the size). Thin lines stay square. */
   public static void shape(class_332 ctx, float fx, float fy, float fw, float fh, int steps, int color) {
      if ((color >>> 24) == 0) return;
      float r = autoRadius(fw, fh);
      if (r < 1f) {
         fill(ctx, Math.round(fx), Math.round(fy), Math.round(fw), Math.round(fh), color);
         return;
      }
      rounded(ctx, fx, fy, fw, fh, r, color, 0);
   }

   /** A card: rounded corners, optional hairline border (alpha 0 = none). Border and fill never overlap. */
   public static void box(class_332 ctx, float fx, float fy, float fw, float fh, int fillColor, int border) {
      if (fw <= 0 || fh <= 0) return;
      rounded(ctx, fx, fy, fw, fh, autoRadius(fw, fh), fillColor, border);
   }

   /**
    * A pressable face: flat box, lighter on hover; pressed = the content drops 1 px (instant feedback, no animation).
    * Disabled = flat, no hover. Returns the y to draw the content from.
    */
   public static float pressable(class_332 ctx, float fx, float fy, float fw, float fh, int face, int border,
                                 Kit.State st) {
      Tokens t = Tokens.cur();
      int y = Math.round(fy);
      int shown = st.hover() && st != Kit.State.DISABLED ? t.hoverOf(face) : face;
      box(ctx, fx, y, fw, fh, shown, border);
      return st == Kit.State.PRESSED ? y + 1 : y;
   }

   /**
    * The turtle-shell "scute": a pixel hexagon (flat top, pointed sides). TurtMod's signature shape for the logo
    * tile, the loading spinner, empty states and the selected-sidebar marker.
    */
   public static void scute(class_332 ctx, float fx, float fy, int size, int color) {
      logo(ctx, fx, fy, size, (color >>> 24) / 255f);
   }

   private static final int[] LOGO_SIZES;

   static {
      java.util.List<Integer> l = new java.util.ArrayList<>();
      for (int n = 8; n <= 64; n += 2) l.add(n);
      for (int n = 72; n <= 160; n += 8) l.add(n);
      LOGO_SIZES = l.stream().mapToInt(Integer::intValue).toArray();
   }

   /**
    * TurtMod's logo (the turtle head), {@code size} drawing units square. Pre-scaled copies exist for every common
    * screen size, so it is drawn 1:1 (smooth) instead of a big image squashed by nearest-neighbour sampling.
    */
   public static void logo(class_332 ctx, float fx, float fy, float size, float alpha) {
      if (size <= 0 || alpha <= 0f) return;
      float d = com.turtmod.ui.menu.Paint.px();
      int want = Math.max(8, Math.round(size * d));
      int S = LOGO_SIZES[LOGO_SIZES.length - 1];
      for (int n : LOGO_SIZES) if (n >= want) { S = n; break; }
      if (S > want) {   // nearest copy below when the one above is too far
         for (int i = LOGO_SIZES.length - 1; i >= 0; i--) if (LOGO_SIZES[i] <= want) { if (want - LOGO_SIZES[i] <= S - want) S = LOGO_SIZES[i]; break; }
      }
      int X = Math.round(fx * d + (want - S) / 2f), Y = Math.round(fy * d + (want - S) / 2f);
      net.minecraft.class_2960 tex = net.minecraft.class_2960.method_60655("turtmod", "textures/gui/logo/l" + S + ".png");
      ctx.method_51448().pushMatrix();
      ctx.method_51448().scale(1f / d, 1f / d);
      int tint = (Math.round(Math.min(1f, alpha) * 255) << 24) | 0xFFFFFF;
      ctx.method_25293(net.minecraft.class_10799.field_56883, tex, X, Y, 0f, 0f, S, S, S, S, S, S, tint);
      ctx.method_51448().popMatrix();
   }

   /** Loading spinner: three scutes lighting up in turn (steady with Reduced Motion). */
   public static void spinner(class_332 ctx, float x, float y, int size, int color) {
      int step = com.turtmod.ui.Motion.reduced() ? -1 : (int) ((System.currentTimeMillis() / 220) % 3);
      int gap = Math.max(1, size / 4);
      for (int i = 0; i < 3; i++) {   // three dots lighting up in turn
         float a = step < 0 ? 0.8f : i == step ? 1f : 0.3f;
         shape(ctx, x + i * (size + gap), y, size, size, 0, com.turtmod.ui.menu.Paint.alpha(color, a));
      }
   }

   /** Rounded fill with an explicit radius (capped at half the short side). */
   public static void round(class_332 ctx, float x, float y, float w, float h, float r, int color) {
      if ((color >>> 24) == 0) return;
      rounded(ctx, x, y, w, h, Tokens.pixel() ? 0f : Math.min(r, Math.min(w, h) / 2f), color, 0);
   }

   /** Corners are square now: nothing to mask (kept so older callers still compile). */
   public static void cornerMask(class_332 ctx, float fx, float fy, float fw, float fh, float ignoredR, int color) {
   }
}
