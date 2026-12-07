package com.turtmod.visual;

import com.turtmod.TurtModClient;
import com.turtmod.config.TurtModConfig;
import net.minecraft.class_1294;
import net.minecraft.class_1297;
import net.minecraft.class_1309;
import net.minecraft.class_1937;
import net.minecraft.class_5636;
import net.minecraft.class_638;

/**
 * Fog Tweaks (ideas from Sodium Extra's fog settings, No Fog Perfected and Disable Fog; own code).
 *
 * <p>Vanilla (class_758.method_3211) picks ONE fog environment (lava, powder snow, blindness, darkness, water,
 * else atmospheric), fills a class_7285 and sends start/end values to the GPU via method_71110:
 * env start/end (field_60582/60584), render-distance edge start/end (60583/60585), sky end (60099), cloud end (60100).
 * We change those final values in one place (FogRendererMixin), so the setting always wins.
 */
public final class FogTweaks {
   /** "Off" = pushed this far away (finite: shader packs dislike infinities). */
   private static final float FAR = 1.0e6f;

   public static class_5636 lastSubmersion;

   private FogTweaks() {
   }

   private static TurtModConfig active() {
      TurtModConfig c = TurtModClient.getConfig();
      if (c == null || !c.misc.enabled || !c.visual.fogTweaksEnabled) return null;
      migrate(c);
      return c;
   }

   /** Old on/off toggles (round 5 and older) -> the new distance settings, once. */
   public static void migrate(TurtModConfig c) {
      TurtModConfig.Visual v = c.visual;
      if (v.fogV2) return;
      v.fogV2 = true;
      if (v.disableAllFog || v.disableAtmosphericFog) {
         v.fogDistOverworld = v.fogDistNether = v.fogDistEnd = v.fogDistOther = -1;
      } else if (v.disableNetherFog) {
         v.fogSameAllDims = false;
         v.fogDistNether = -1;
      }
      if (v.disableAllFog || v.disableWaterFog) v.fogWater = -1;
      if (v.disableAllFog || v.disableLavaFog) v.fogLava = -1;
      if (v.disablePowderSnowFog) v.fogPowderSnow = -1;
      if (v.disableBlindnessFog) v.fogBlindness = -1;
      com.turtmod.config.ConfigManager.save(c);
   }

   private enum Kind { LAVA, SNOW, BLINDNESS, DARKNESS, WATER, AIR }

   /** Same order vanilla uses to pick the environment. */
   private static Kind kind(class_1297 cam) {
      class_5636 s = lastSubmersion;
      if (s == class_5636.field_27885) return Kind.LAVA;
      if (s == class_5636.field_27887) return Kind.SNOW;
      if (cam instanceof class_1309 l) {
         if (l.method_6059(class_1294.field_5919)) return Kind.BLINDNESS;
         if (l.method_6059(class_1294.field_38092)) return Kind.DARKNESS;
      }
      if (s == class_5636.field_27886) return Kind.WATER;
      return Kind.AIR;
   }

   /**
    * Rewrites the 6 fog distances in place: v = {envStart, envEnd, edgeStart, edgeEnd, skyEnd, cloudEnd}.
    * @param renderBlocks render distance in blocks
    */
   public static void apply(float[] v, class_1297 cam, class_638 world, float renderBlocks) {
      TurtModConfig c = active();
      if (c == null) return;
      TurtModConfig.Visual o = c.visual;
      Kind k = kind(cam);
      if (k == Kind.AIR) {
         int dist, start;
         if (o.fogSameAllDims || world == null) {
            dist = o.fogDistOverworld;
            start = o.fogStartOverworld;
         } else if (world.method_27983() == class_1937.field_25180) {
            dist = o.fogDistNether;
            start = o.fogStartNether;
         } else if (world.method_27983() == class_1937.field_25181) {
            dist = o.fogDistEnd;
            start = o.fogStartEnd;
         } else if (world.method_27983() == class_1937.field_25179) {
            dist = o.fogDistOverworld;
            start = o.fogStartOverworld;
         } else {
            dist = o.fogDistOther;
            start = o.fogStartOther;
         }
         if (dist < 0) {
            v[0] = v[1] = v[2] = v[3] = v[4] = FAR;
         } else if (dist > 0) {
            float end = (dist + 1) * 16f;
            float st = dist * 16f * Math.max(0, Math.min(100, start)) / 100f;
            v[2] = st;
            v[3] = end;
            v[0] = Math.max(v[0], st);   // biome / weather fog never closer than your setting
            v[1] = Math.max(v[1], end);
            v[4] = Math.max(v[4], end);
         }
         if (o.fogCloudPercent != 100) v[5] = v[5] * Math.max(0, o.fogCloudPercent) / 100f;
         return;
      }
      int blocks = switch (k) {
         case LAVA -> o.fogLava;
         case SNOW -> o.fogPowderSnow;
         case BLINDNESS -> o.fogBlindness;
         case DARKNESS -> o.fogDarkness;
         default -> o.fogWater;
      };
      if (blocks < 0) {
         v[0] = v[1] = v[4] = v[5] = FAR;
      } else if (blocks > 0) {
         v[0] = Math.min(v[0], 0f);
         v[1] = blocks;
         v[4] = blocks;
         v[5] = blocks;
      }
   }
}
