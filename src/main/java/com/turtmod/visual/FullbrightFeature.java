package com.turtmod.visual;

import com.turtmod.TurtModClient;
import com.turtmod.config.TurtModConfig;
import net.minecraft.class_310;

/**
 * Gamma-style fullbright (same idea as Gamma Utils / most fullbright mods).
 *
 * Instead of forcing the lightmap's ambient light to max (which made everything flat
 * white instantly), we raise the lightmap's BrightnessFactor uniform (= the vanilla
 * "gamma" slider value) past 100%. The vanilla lightmap shader keeps the light-level
 * falloff, so blocks keep their shading — dark areas just become very visible.
 *
 * The boost fades in/out over {@code fullbrightFadeMs} instead of snapping. Nothing is
 * written to options.txt, so the player's real gamma setting is never touched.
 */
public final class FullbrightFeature {
   /** 0 = off, 1 = fully on. Advanced once per lightmap update (per frame). */
   private static float progress = 0.0F;
   private static long lastNanos = -1L;

   private FullbrightFeature() {
   }

   /** Kept for the client tick hook; all work happens per-frame in {@link #updateAndGetBlend()}. */
   public static void tick(class_310 client, TurtModConfig config) {
   }

   public static void onDisable() {
      progress = 0.0F;
      lastNanos = -1L;
   }

   private static boolean isActive(TurtModConfig config) {
      return config != null && config.misc.enabled && config.visual.fullbright.enabled;
   }

   /**
    * Advances the fade and returns an eased 0..1 blend. Call once per lightmap update.
    */
   public static float updateAndGetBlend() {
      TurtModConfig config = TurtModClient.getConfig();
      boolean active = isActive(config);
      long now = System.nanoTime();
      float dt = lastNanos < 0L ? 0.0F : (float)((now - lastNanos) / 1.0E9D);
      lastNanos = now;
      // Clamp huge gaps (pause menu, alt-tab) so it doesn't jump.
      dt = Math.min(dt, 0.1F);

      float target = active ? 1.0F : 0.0F;
      boolean smooth = config == null || config.visual.fullbrightSmooth;
      int fadeMs = config == null ? 400 : Math.max(0, config.visual.fullbrightFadeMs);
      if (!smooth || fadeMs == 0) {
         progress = target;
      } else {
         float step = dt / (fadeMs / 1000.0F);
         if (progress < target) {
            progress = Math.min(target, progress + step);
         } else if (progress > target) {
            progress = Math.max(target, progress - step);
         }
      }

      // smoothstep easing so it eases in and out instead of ramping linearly
      float p = progress;
      return p * p * (3.0F - 2.0F * p);
   }

   /** Target brightness factor (1.0 = vanilla 100% gamma, 15.0 = 1500%). */
   /** Round 12: the TurtMod menu is showing Fullbright's live world preview (set each frame; expires by itself). */
   private static long livePreviewUntil;

   public static void markLivePreview() {
      livePreviewUntil = System.currentTimeMillis() + 250;
   }

   public static boolean livePreview() {
      return System.currentTimeMillis() < livePreviewUntil;
   }

   public static float targetGamma() {
      TurtModConfig config = TurtModClient.getConfig();
      int percent = config == null ? 1500 : config.visual.fullbrightPercent;
      percent = Math.max(0, Math.min(2000, percent));
      return percent / 100.0F;
   }

   /** Night Vision method: light the world through the night-vision factor instead of gamma. */
   public static boolean nightVisionMethod() {
      TurtModConfig config = TurtModClient.getConfig();
      return config != null && config.visual.fullbrightNightVision;
   }

   public static boolean removeDarkness() {
      TurtModConfig config = TurtModClient.getConfig();
      return config == null || config.visual.fullbrightRemoveDarkness;
   }
}
