package com.turtmod.ui.kit;

import net.minecraft.class_332;

/**
 * The "pixel-rounded" box: corners cut as a 2-step staircase on whole GUI pixels (crisp like pixel art, soft like a
 * card). Flat boxes are for cards and panels; {@link #pressable} adds the bottom bevel for things you can press.
 * Every shape is a handful of plain fills (no textures, no per-pixel loops).
 */
public final class PixelBox {
   private PixelBox() {
   }

   private static void fill(class_332 ctx, int x, int y, int w, int h, int color) {
      if (w > 0 && h > 0) ctx.method_25294(x, y, x + w, y + h, color);
   }

   /** Filled shape with corners cut by {@code steps} (0, 1 or 2) pixel stairs. Non-overlapping fills. */
   public static void shape(class_332 ctx, float fx, float fy, float fw, float fh, int steps, int color) {
      if ((color >>> 24) == 0) return;
      int x = Math.round(fx), y = Math.round(fy), w = Math.round(fw), h = Math.round(fh);
      if (w <= 0 || h <= 0) return;
      steps = Math.min(steps, Math.min(w, h) / 2);
      for (int i = 0; i < steps; i++) {
         int in = steps - i;
         fill(ctx, x + in, y + i, w - 2 * in, 1, color);
         fill(ctx, x + in, y + h - 1 - i, w - 2 * in, 1, color);
      }
      fill(ctx, x, y + steps, w, h - 2 * steps, color);
   }

   /** A flat card: 2-step corners, optional 1 px border (alpha 0 = none). Border and fill never overlap. */
   public static void box(class_332 ctx, float fx, float fy, float fw, float fh, int fillColor, int border) {
      if ((border >>> 24) == 0) {
         shape(ctx, fx, fy, fw, fh, 2, fillColor);
         return;
      }
      int x = Math.round(fx), y = Math.round(fy), w = Math.round(fw), h = Math.round(fh);
      if (w < 5 || h < 5) {
         shape(ctx, x, y, w, h, 1, border);
         return;
      }
      fill(ctx, x + 2, y, w - 4, 1, border);
      fill(ctx, x + 2, y + h - 1, w - 4, 1, border);
      fill(ctx, x, y + 2, 1, h - 4, border);
      fill(ctx, x + w - 1, y + 2, 1, h - 4, border);
      fill(ctx, x + 1, y + 1, 1, 1, border);
      fill(ctx, x + w - 2, y + 1, 1, 1, border);
      fill(ctx, x + 1, y + h - 2, 1, 1, border);
      fill(ctx, x + w - 2, y + h - 2, 1, 1, border);
      shape(ctx, x + 1, y + 1, w - 2, h - 2, 1, fillColor);
   }

   /**
    * A pressable face with the bottom bevel: the face is {@code h - 2} tall; pressed, it moves down 1 px and the
    * bevel shrinks to 1 px. Disabled = flat, no bevel. Returns the face's top y (draw the content from there).
    */
   public static float pressable(class_332 ctx, float fx, float fy, float fw, float fh, int face, int border,
                                 Kit.State st) {
      Tokens t = Tokens.cur();
      int y = Math.round(fy);
      int faceH = Math.round(fh) - Tokens.BEVEL;
      if (st == Kit.State.DISABLED) {
         box(ctx, fx, y + 1, fw, faceH, face, border);
         return y + 1;
      }
      int faceY = st == Kit.State.PRESSED ? y + 1 : y;
      int shown = st.hover() ? t.hoverOf(face) : face;
      int bevel = t.bevelOf((border >>> 24) != 0 ? border : face);
      shape(ctx, fx, faceY, fw, Math.round(fh) - (faceY - y), 2, bevel);
      box(ctx, fx, faceY, fw, faceH, shown, border);
      return faceY;
   }

   /**
    * The turtle-shell "scute": a pixel hexagon (flat top, pointed sides). TurtMod's signature shape for the logo
    * tile, the loading spinner, empty states and the selected-sidebar marker.
    */
   public static void scute(class_332 ctx, float fx, float fy, int size, int color) {
      if ((color >>> 24) == 0 || size <= 0) return;
      int x = Math.round(fx), y = Math.round(fy);
      int c = Math.max(1, size / 4);
      float mid = (size - 1) / 2f;
      int runStart = 0, runIn = -1;
      for (int i = 0; i <= size; i++) {
         int in = i == size ? -2 : Math.round(c * Math.abs(i - mid) / mid);
         if (in != runIn) {
            if (runIn >= 0) fill(ctx, x + runIn, y + runStart, size - 2 * runIn, i - runStart, color);
            runStart = i;
            runIn = in;
         }
      }
   }

   /** Loading spinner: three scutes lighting up in turn (steady with Reduced Motion). */
   public static void spinner(class_332 ctx, float x, float y, int size, int color) {
      int step = com.turtmod.ui.Motion.reduced() ? -1 : (int) ((System.currentTimeMillis() / 220) % 3);
      int gap = Math.max(1, size / 4);
      for (int i = 0; i < 3; i++) {
         float a = step < 0 ? 0.8f : i == step ? 1f : 0.3f;
         scute(ctx, x + i * (size + gap), y, size, com.turtmod.ui.menu.Paint.alpha(color, a));
      }
   }

   /** Drop-in for {@code Paint.round}: the radius picks the stair steps (tiny = square, small = 1, else 2). */
   public static void round(class_332 ctx, float x, float y, float w, float h, float r, int color) {
      shape(ctx, x, y, w, h, r < 1.5f ? 0 : r < 4f ? 1 : 2, color);
   }

   /** Paints the 2-step corner pixels of a box in {@code color}: squares off a picture so it sits in a pixel card. */
   public static void cornerMask(class_332 ctx, float fx, float fy, float fw, float fh, float ignoredR, int color) {
      int x = Math.round(fx), y = Math.round(fy), w = Math.round(fw), h = Math.round(fh);
      if (w < 4 || h < 4) return;
      fill(ctx, x, y, 2, 1, color);
      fill(ctx, x, y + 1, 1, 1, color);
      fill(ctx, x + w - 2, y, 2, 1, color);
      fill(ctx, x + w - 1, y + 1, 1, 1, color);
      fill(ctx, x, y + h - 1, 2, 1, color);
      fill(ctx, x, y + h - 2, 1, 1, color);
      fill(ctx, x + w - 2, y + h - 1, 2, 1, color);
      fill(ctx, x + w - 1, y + h - 2, 1, 1, color);
   }
}
