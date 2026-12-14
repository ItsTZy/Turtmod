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

   // ---- Turtle Flat timings (the only place durations live; see .claude/skills/turtmod-designer) ----
   /** Hover colour change. */
   public static final int HOVER_MS = 100;
   /** Panels / popovers / dropdowns opening (ease-out from the trigger side). */
   public static final int OPEN_MS = 180;
   /** Closing is quicker than opening. */
   public static final int CLOSE_MS = 110;
   /** Toasts sliding in. */
   public static final int TOAST_MS = 220;

   /** Ease-out (cubic) for 0..1 progress. */
   public static float easeOut(float t) {
      t = Math.max(0f, Math.min(1f, t));
      float u = 1f - t;
      return 1f - u * u * u;
   }

   /** Scale for something opening at progress 0..1: starts at 0.95, never from zero; 1 with Reduced Motion. */
   public static float openScale(float t) {
      return reduced() ? 1f : 0.95f + 0.05f * easeOut(t);
   }

   /** A looping pulse 0..1 (constant 1 with Reduced Motion). */
   public static float pulse(float seconds) {
      if (reduced()) return 1f;
      double t = (System.currentTimeMillis() % (long) (seconds * 1000)) / (seconds * 1000.0);
      return (float) (0.5 + 0.5 * Math.sin(t * Math.PI * 2));
   }
}
