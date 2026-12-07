package com.turtmod.ui;

/**
 * One switch for every TurtMod UI animation (round 9). With Reduced Motion on, things fade instead of sliding,
 * nothing bounces or pulses, and the text caret stops blinking.
 */
public final class Motion {
   private Motion() {
   }

   /** True when the player asked for less movement (Theme > Reduced Motion). */
   public static boolean reduced() {
      com.turtmod.config.TurtModConfig c = com.turtmod.TurtModClient.getConfig();
      return c != null && c.misc.reducedMotion;
   }

   /** A slide / travel distance: 0 when motion is reduced. */
   public static float slide(float distance) {
      return reduced() ? 0f : distance;
   }

   /** Caret visible this frame (a steady caret with Reduced Motion). */
   public static boolean caretOn() {
      return reduced() || (System.currentTimeMillis() / 500) % 2 == 0;
   }

   /** A looping pulse 0..1 (constant 1 with Reduced Motion). */
   public static float pulse(float seconds) {
      if (reduced()) return 1f;
      double t = (System.currentTimeMillis() % (long) (seconds * 1000)) / (seconds * 1000.0);
      return (float) (0.5 + 0.5 * Math.sin(t * Math.PI * 2));
   }
}
