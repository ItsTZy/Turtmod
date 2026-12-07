package com.turtmod.visual;

import com.turtmod.TurtModClient;
import com.turtmod.config.TurtModConfig;

/**
 * XP Orbs module: hide, resize and recolor experience orbs. Each orb's colour is worked out from its own age
 * (like vanilla), so orbs don't all pulse in sync, and speed 0 really means a still colour.
 *
 * <p>1.21.11 draws orbs later from a queue, so the colour travels inside the values vanilla already passes
 * along per orb: red = our packed ARGB, blue = {@link #MARKER}. See XpOrbRendererMixin.
 */
public final class XpOrbs {
   /** Marks "red holds a packed ARGB colour" (vanilla blue is always 0..51, never this). */
   public static final int MARKER = Integer.MIN_VALUE + 7;

   private XpOrbs() {
   }

   public static TurtModConfig active() {
      TurtModConfig c = TurtModClient.getConfig();
      return c != null && c.misc.enabled && c.visual.xpOrbsEnabled ? c : null;
   }

   public static boolean hidden() {
      TurtModConfig c = active();
      return c != null && c.visual.xpOrbsHide;
   }

   public static float scale() {
      TurtModConfig c = active();
      return c == null ? 1f : Math.max(0.1f, Math.min(4f, c.visual.xpOrbScalePercent / 100f));
   }

   /** Packed ARGB for an orb of this age (render ticks), or -1 to keep vanilla's colour. */
   public static int color(float age) {
      TurtModConfig c = active();
      if (c == null || c.visual.xpOrbColorMode == TurtModConfig.XpOrbColorMode.VANILLA) return -1;
      int a = Math.max(0, Math.min(255, Math.round(c.visual.xpOrbOpacityPercent * 2.55f)));
      float speed = Math.max(0, c.visual.xpOrbPulseSpeedPercent) / 100f;
      int rgb = switch (c.visual.xpOrbColorMode) {
         case ONE_COLOR -> c.visual.xpOrbColor1;
         case PULSE -> {
            if (speed <= 0) yield c.visual.xpOrbColor1;
            float t = ((float) Math.sin(age / 2f * speed) + 1f) * 0.5f;   // same rhythm as vanilla at 100%
            yield lerp(c.visual.xpOrbColor1, c.visual.xpOrbColor2, t);
         }
         case RAINBOW -> java.awt.Color.HSBtoRGB((age * 0.02f * Math.max(0.05f, speed)) % 1f, 0.8f, 1f);
         default -> 0;
      };
      return (a << 24) | (rgb & 0xFFFFFF);
   }

   public static boolean glow() {
      TurtModConfig c = active();
      return c != null && c.visual.xpOrbGlow;
   }

   private static int lerp(int a, int b, float t) {
      int r = Math.round(((a >> 16) & 0xFF) + (((b >> 16) & 0xFF) - ((a >> 16) & 0xFF)) * t);
      int g = Math.round(((a >> 8) & 0xFF) + (((b >> 8) & 0xFF) - ((a >> 8) & 0xFF)) * t);
      int bl = Math.round((a & 0xFF) + ((b & 0xFF) - (a & 0xFF)) * t);
      return (r << 16) | (g << 8) | bl;
   }
}
