package com.turtmod.visual;

import com.turtmod.TurtModClient;
import com.turtmod.config.TurtModConfig;

/**
 * Render-time overrides for vanilla video options. Mixins swap the value at the exact spot Minecraft
 * READS the option, so the player's saved options.txt is never modified. (The old tick-based approach
 * wrote options every tick, which could permanently change the player's settings and spammed
 * "Illegal option value" for hurt-cam values above 100%.)
 */
public final class OptionOverrides {
   private OptionOverrides() {
   }

   private static TurtModConfig active() {
      TurtModConfig c = TurtModClient.getConfig();
      return c != null && c.misc.enabled ? c : null;
   }

   /** Damage tilt strength (vanilla range 0..1; values above 1 are allowed here on purpose). */
   public static Object damageTilt(Object original) {
      TurtModConfig c = active();
      if (c == null || !c.visual.hurtCamEnabled) {
         return original;
      }
      if (c.visual.hurtCamMode == TurtModConfig.HurtCamMode.OFF) {
         return 0.0D;
      }
      return Math.max(0, Math.min(200, c.visual.hurtCameraShakePercent)) / 100.0D;
   }

   /** Nausea / portal screen distortion. */
   public static Object distortion(Object original) {
      TurtModConfig c = active();
      return c != null && (c.visual.overlaysEnabled && c.visual.disableNauseaDistortion) ? (Object) 0.0D : original;
   }

   /** View bobbing. */
   public static Object bobView(Object original) {
      TurtModConfig c = active();
      return c != null && (c.visual.overlaysEnabled && c.visual.disableScreenShake) ? (Object) Boolean.FALSE : original;
   }

   /** Darkness effect pulse (Warden / sculk shrieker). */
   public static Object darknessScale(Object original) {
      TurtModConfig c = active();
      return c != null && (c.visual.overlaysEnabled && c.visual.disableDarknessOverlay) ? (Object) 0.0D : original;
   }
}
