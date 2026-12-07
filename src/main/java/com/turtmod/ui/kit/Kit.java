package com.turtmod.ui.kit;

import com.turtmod.ui.menu.Paint;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.class_11719;
import net.minecraft.class_2561;
import net.minecraft.class_2583;
import net.minecraft.class_2960;
import net.minecraft.class_310;
import net.minecraft.class_327;
import net.minecraft.class_332;
import net.minecraft.class_5250;
import org.lwjgl.glfw.GLFW;

/**
 * Shared bits of the "Turtle Pixel" kit: hit rectangles, widget states, the pixel heading font and tiny
 * per-widget animations. Widgets are immediate-mode: a screen calls {@code draw(...)} every frame and keeps the
 * returned {@link Hit}s to route clicks.
 */
public final class Kit {
   private Kit() {
   }

   /** A clickable rectangle a widget drew. {@code id} is whatever the screen passed in. */
   public record Hit(String id, float x, float y, float w, float h) {
      public boolean in(double mx, double my) {
         return mx >= this.x && mx < this.x + this.w && my >= this.y && my < this.y + this.h;
      }
   }

   public enum State {
      NORMAL, HOVER, PRESSED, DISABLED;

      public boolean hover() {
         return this == HOVER || this == PRESSED;
      }
   }

   /** The state of a widget at this rectangle for the real mouse. */
   public static State state(double mx, double my, float x, float y, float w, float h, boolean enabled) {
      if (!enabled) return State.DISABLED;
      if (mx < x || mx >= x + w || my < y || my >= y + h) return State.NORMAL;
      return mouseDown() ? State.PRESSED : State.HOVER;
   }

   public static boolean mouseDown() {
      class_310 mc = class_310.method_1551();
      return GLFW.glfwGetMouseButton(mc.method_22683().method_4490(), GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
   }

   // ---- pixel heading font (titles, section labels, tiny tags only; never body text) ----------------------------

   private static final class_2583 HEADING = class_2583.field_24360
      .method_27704(new class_11719.class_11721(class_2960.method_60655("turtmod", "heading")));

   public static class_5250 heading(String s) {
      return class_2561.method_43470(s.toUpperCase(java.util.Locale.ROOT)).method_10862(HEADING);
   }

   public static float headingWidth(class_327 font, String s, float scale) {
      return font.method_27525(heading(s)) * scale;
   }

   /** Pixel-font text at an integer scale (1 = section label, 2 = page title), snapped to whole GUI pixels. */
   public static void drawHeading(class_332 ctx, class_327 font, String s, float x, float y, int scale, int color) {
      ctx.method_51448().pushMatrix();
      ctx.method_51448().translate(Math.round(x), Math.round(y));
      if (scale != 1) ctx.method_51448().scale(scale, scale);
      ctx.method_51439(font, heading(s), 0, 0, color, false);
      ctx.method_51448().popMatrix();
   }

   /**
    * Big page title with some punch: the pixel font at 2x in a top-to-bottom accent gradient (light top, deep bottom,
    * done as clipped bands), a dark 3D drop under it, and small pixel diamonds either side: <> TITLE <>.
    */
   public static void drawTitle(class_332 ctx, class_327 font, String s, float x, float y, Tokens t) {
      int ix = Math.round(x) + 9, iy = Math.round(y);
      int w = Math.round(headingWidth(font, s, 2f));
      int top = t.light > 0.5f ? t.accent : Paint.mix(t.accent, 0xFFFFFFFF, 0.45f);
      int bottom = t.light > 0.5f ? Paint.mix(t.accent, 0xFF000000, 0.35f) : t.accent;
      int drop = t.light > 0.5f ? Paint.mix(t.accent, 0xFF000000, 0.7f) : Paint.mix(t.accent, 0xFF000000, 0.75f);
      diamond(ctx, ix - 9, iy + 5, top);
      diamond(ctx, ix + w + 4, iy + 5, top);
      drawHeading(ctx, font, s, ix + 1, iy + 2, 2, drop);   // the 3D drop
      drawHeading(ctx, font, s, ix + 1, iy + 1, 2, drop);
      final int bands = 4;
      for (int b = 0; b < bands; b++) {
         int y0 = iy + b * 16 / bands, y1 = iy + (b + 1) * 16 / bands;
         ctx.method_44379(ix - 1, y0, ix + w + 2, y1);
         drawHeading(ctx, font, s, ix, iy, 2, Paint.mix(top, bottom, b / (float) (bands - 1)));
         ctx.method_44380();
      }
   }

   /** Width taken by {@link #drawTitle} (diamonds included). */
   public static float titleWidth(class_327 font, String s) {
      return headingWidth(font, s, 2f) + 18;
   }

   private static void diamond(class_332 ctx, int x, int y, int c) {
      ctx.method_25294(x + 2, y, x + 3, y + 1, c);
      ctx.method_25294(x + 1, y + 1, x + 4, y + 2, c);
      ctx.method_25294(x, y + 2, x + 5, y + 3, c);
      ctx.method_25294(x + 1, y + 3, x + 4, y + 4, c);
      ctx.method_25294(x + 2, y + 4, x + 3, y + 5, c);
   }

   // ---- small animations ----------------------------------------------------------------------------------------

   private static final class Anim {
      float v;
      long t;
   }

   private static final Map<String, Anim> ANIM = new HashMap<>();

   /**
    * Moves a per-widget value 0..1 toward {@code target} at constant speed ({@code ms} for the full way).
    * Instant with Reduced Motion.
    */
   public static float anim(String id, float target, int ms) {
      long now = System.nanoTime();
      Anim a = ANIM.computeIfAbsent(id, k -> {
         Anim n = new Anim();
         n.v = target;
         return n;
      });
      float dt = a.t == 0 ? 0f : (now - a.t) / 1e6f;
      a.t = now;
      if (ms <= 0 || com.turtmod.ui.Motion.reduced()) a.v = target;
      else {
         float step = Math.min(1f, dt / ms);
         a.v = a.v < target ? Math.min(target, a.v + step) : Math.max(target, a.v - step);
      }
      return a.v;
   }
}
