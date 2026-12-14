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

   // ---- headings (menu font; 2x for page titles) ----------------------------------------------------------------

   /** Headings use TurtMod's own menu font, sentence case (no all-caps labels in Turtle Flat). */
   public static class_5250 heading(String s) {
      return Paint.styled(1, s);
   }

   /** Heading text at 1x / 2x / 3x (each its own real font size, SemiBold). */
   public static class_5250 heading(String s, int scale) {
      return Paint.styled(Math.max(1, Math.min(3, scale)), s);
   }

   public static float headingWidth(class_327 font, String s, float scale) {
      if (Tokens.pixel()) return font.method_27525(Paint.ui(s)) * scale;
      int sc = Math.max(1, Math.min(3, Math.round(scale)));
      return font.method_27525(heading(s, sc)) * (scale / sc);
   }

   /** Pixel-font text at an integer scale (1 = section label, 2 = page title), snapped to whole GUI pixels. */
   public static void drawHeading(class_332 ctx, class_327 font, String s, float x, float y, int scale, int color) {
      ctx.method_51448().pushMatrix();
      ctx.method_51448().translate(Math.round(x), Math.round(y));
      if (Tokens.pixel()) {
         if (scale != 1) ctx.method_51448().scale(scale, scale);
         ctx.method_51439(font, Paint.ui(s), 0, 0, color, false);
      } else ctx.method_51439(font, heading(s, scale), 0, 0, color, false);
      ctx.method_51448().popMatrix();
   }

   /** Page title: the pixel heading font at 2x in the text colour, on whole pixels. Quiet on purpose (Turtle Flat). */
   public static void drawTitle(class_332 ctx, class_327 font, String s, float x, float y, Tokens t) {
      drawHeading(ctx, font, s, x, y, 2, t.text);
   }

   /** Width taken by {@link #drawTitle}. */
   public static float titleWidth(class_327 font, String s) {
      return headingWidth(font, s, 2f);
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
