package com.turtmod.visual;

import com.turtmod.TurtModClient;
import com.turtmod.config.TurtModConfig;
import net.minecraft.class_2960;
import net.minecraft.class_304;
import net.minecraft.class_310;
import net.minecraft.class_304.class_11900;
import net.minecraft.class_3675.class_307;

public class ZoomFeature {
   private static float zoomModifier = 0.1F;
   private static boolean toggleZoomActive = false;
   private static boolean wasZooming = false;
   private static boolean initialized = false;
   private static final class_304 zoomKey;

   /** Menu live preview: zoom as if the key were held (the menu is open, so the key itself can't be). */
   public static boolean previewForce;

   public static boolean isZooming() {
      TurtModConfig config = TurtModClient.getConfig();
      class_310 client = class_310.method_1551();
      if (config != null && client != null && config.misc.enabled && config.visual.zoomEnabled) {
         if (previewForce) return true;   // menu live preview
         if (client.field_1755 != null) {
            return false;   // a screen is open
         } else {
            // Works in all perspectives (first person + both third-person views)
            return config.visual.zoomToggleMode ? toggleZoomActive : com.turtmod.config.TurtKeys.held(zoomKey);
         }
      } else {
         return false;
      }
   }

   public static boolean isZoomActive() {
      return isZooming();
   }

   public static float getFovModifier() {
      if (zoomModifier > 1.0F) {
         zoomModifier = 1.0F;
      }

      if (zoomModifier <= 0.0F) {
         zoomModifier = 1.0E-10F;
      }

      return zoomModifier;
   }

   public static boolean shouldUseSmoothZoom() {
      TurtModConfig config = TurtModClient.getConfig();
      return config != null && config.misc.enabled && config.visual.zoomEnabled && config.visual.zoomSmoothInOut;
   }

   public static boolean shouldHideArmsWhenZooming() {
      TurtModConfig config = TurtModClient.getConfig();
      return isZooming() && config != null && config.visual.zoomHideArms;
   }

   public static class_304 getZoomKey() {
      return zoomKey;
   }

   public static void tick(class_310 client, TurtModConfig config) {
      if (config == null) {
         toggleZoomActive = false;
         wasZooming = false;
         zoomModifier = 0.1F;
      } else {
         if (config.visual.zoomToggleMode) {
            while(zoomKey.method_1436()) {
               if (!com.turtmod.config.TurtKeys.accept(zoomKey)) continue;
               toggleZoomActive = !toggleZoomActive;
               if (config.visual.zoomEnabled) {
                  com.turtmod.hud.ModuleToastFeature.notifyKey("Zoom", toggleZoomActive);
               }
            }
         } else {
            toggleZoomActive = false;
         }

         if (!config.visual.zoomEnabled && toggleZoomActive) {
            toggleZoomActive = false;
         }

         if (zoomModifier <= 0.0F || Float.isNaN(zoomModifier)) {
            zoomModifier = getBaseZoomLevel(config);
         }

         boolean zooming = isZooming();
         // Rising edge: sync to the configured base level when zoom STARTS, not only when it stops.
         // Without this the very first zoom after launch uses the stale initial modifier instead of
         // the level set in settings (subsequent zooms looked fine because the stop-reset had run).
         if (zooming && !wasZooming) {
            if (config.visual.zoomResetOnStop || !initialized) {
               zoomModifier = getBaseZoomLevel(config);
            }
            initialized = true;
         }
         if (!zooming && wasZooming && config.visual.zoomResetOnStop) {
            zoomModifier = getBaseZoomLevel(config);
         }

         wasZooming = zooming;
      }
   }

   public static boolean onMouseScroll(double delta) {
      TurtModConfig config = TurtModClient.getConfig();
      if (config != null && isZooming()) {
         if (delta < (double)0.0F) {
            zoomModifier += config.visual.zoomOutPerScroll;
         } else if (delta > (double)0.0F) {
            zoomModifier -= config.visual.zoomInPerScroll;
         }

         zoomModifier = Math.max(0.01F, Math.min(1.0F, zoomModifier));
         return true;
      } else {
         return false;
      }
   }

   public static float getMouseSensitivityMultiplier() {
      double zoomRatio = (double)getFovModifier();
      double scale = zoomRatio;
      if (zoomRatio < (double)0.5F) {
         scale = zoomRatio * zoomRatio;
      }

      if (zoomRatio < 0.1) {
         scale = Math.pow(zoomRatio, (double)3.0F);
      }

      return (float)scale;
   }

   private static float getBaseZoomLevel(TurtModConfig config) {
      // Slider is "zoom strength" (higher = more zoom). The FOV modifier is the inverse,
      // so a bigger strength yields a smaller FOV multiplier = more zoom.
      float strength = Math.max(1.0F, config.visual.zoomBaseLevel);
      return 1.0F / strength;
   }

   static {
      zoomKey = new class_304("key.turtmod.zoom", class_307.field_1668, 67, com.turtmod.config.TurtKeys.category());
   }

   private static float zoomProgress = 0f;
   private static long zoomLastNs = -1L;

   /**
    * FOV multiplier for this frame (1 = no zoom). Eases between 1 and the zoom level over the configured
    * time with the chosen curve. Frame-rate independent.
    */
   public static float currentFovMultiplier() {
      TurtModConfig config = TurtModClient.getConfig();
      long now = System.nanoTime();
      float dt = zoomLastNs < 0 ? 0f : Math.min(0.1f, (now - zoomLastNs) / 1e9f);
      zoomLastNs = now;
      boolean zooming = isZooming();
      boolean smooth = config != null && config.misc.enabled && config.visual.zoomSmoothInOut;
      float target = zooming ? 1f : 0f;
      if (!smooth) {
         zoomProgress = target;
      } else {
         float dur = Math.max(0.01f, (zooming ? config.visual.zoomTransitionMs : config.visual.zoomOutTransitionMs) / 1000f);
         float step = dt / dur;
         zoomProgress = zoomProgress < target ? Math.min(target, zoomProgress + step) : Math.max(target, zoomProgress - step);
      }
      if (zoomProgress <= 0f) {
         return 1f;
      }
      float p = zoomProgress;
      float e;
      TurtModConfig.ZoomTransition mode = config == null || config.visual.zoomTransition == null ? TurtModConfig.ZoomTransition.SMOOTH : config.visual.zoomTransition;
      switch (mode) {
         case LINEAR -> e = p;
         case SNAPPY -> e = 1f - (float) Math.pow(1f - p, 4);          // fast start, soft landing
         default -> e = (float) (0.5 - 0.5 * Math.cos(Math.PI * p));   // sine in-out
      }
      return 1f + (getFovModifier() - 1f) * e;
   }

   /** True while zoomed in or still easing (used to hide the HUD / arms). */
   public static boolean isZoomVisible() {
      return zoomProgress > 0.001f;
   }

   private static final net.minecraft.class_2960 SCOPE = net.minecraft.class_2960.method_60656("textures/misc/spyglass_scope.png");

   /** Round 12: vanilla's spyglass scope (same layout as class_329.method_32598) while zooming. */
   public static void drawScope(net.minecraft.class_332 ctx) {
      int sw = ctx.method_51421(), sh = ctx.method_51443();
      int s = Math.min(sw, sh), l = (sw - s) / 2, m = (sh - s) / 2;
      ctx.method_25290(net.minecraft.class_10799.field_56883, SCOPE, l, m, 0f, 0f, s, s, s, s);
      ctx.method_25294(0, m + s, sw, sh, 0xFF000000);
      ctx.method_25294(0, 0, sw, m, 0xFF000000);
      ctx.method_25294(0, m, l, m + s, 0xFF000000);
      ctx.method_25294(l + s, m, sw, m + s, 0xFF000000);
   }
}
