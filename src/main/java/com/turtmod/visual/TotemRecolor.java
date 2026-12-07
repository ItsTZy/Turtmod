package com.turtmod.visual;

import com.turtmod.TurtModClient;
import com.turtmod.config.TurtModConfig;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.class_1297;
import net.minecraft.class_310;

/**
 * Totem Recolor: gives totem pop particles your own colours instead of vanilla's green/yellow. One colour, a random
 * mix between two colours, or rainbow. Can be limited to your own pops or other players' pops.
 * The popping entity is known while its particle emitter ticks (class_733.method_3070), see TotemEmitterMixin.
 */
public final class TotemRecolor {
   /** The entity whose totem emitter is spawning particles right now (client thread only), or null. */
   public static class_1297 popper;

   private TotemRecolor() {
   }

   /** The colour for a new totem particle as 0xRRGGBB, or -1 to keep vanilla's. */
   public static int nextColor() {
      TurtModConfig c = TurtModClient.getConfig();
      if (c == null || !c.misc.enabled || !c.visual.totemRecolor) return -1;
      class_310 mc = class_310.method_1551();
      boolean self = popper != null && mc != null && popper == mc.field_1724;
      if (self ? !c.visual.totemRecolorSelf : !c.visual.totemRecolorOthers) return -1;
      ThreadLocalRandom r = ThreadLocalRandom.current();
      int rgb = switch (c.visual.totemRecolorMode) {
         case ONE_COLOR -> c.visual.totemRecolorColor1;
         case TWO_COLORS -> lerp(c.visual.totemRecolorColor1, c.visual.totemRecolorColor2, r.nextFloat());
         case RAINBOW -> java.awt.Color.HSBtoRGB((float) ((System.currentTimeMillis() % 4000L) / 4000.0 + r.nextFloat() * 0.18), 0.75f, 1f);
      };
      // a little brightness variation so a pop doesn't look flat (vanilla varies its colours too)
      float k = 0.82f + r.nextFloat() * 0.3f;
      int red = clamp(((rgb >> 16) & 0xFF) * k), green = clamp(((rgb >> 8) & 0xFF) * k), blue = clamp((rgb & 0xFF) * k);
      return (red << 16) | (green << 8) | blue;
   }

   private static int lerp(int a, int b, float t) {
      int r = Math.round(((a >> 16) & 0xFF) + (((b >> 16) & 0xFF) - ((a >> 16) & 0xFF)) * t);
      int g = Math.round(((a >> 8) & 0xFF) + (((b >> 8) & 0xFF) - ((a >> 8) & 0xFF)) * t);
      int bl = Math.round((a & 0xFF) + ((b & 0xFF) - (a & 0xFF)) * t);
      return (r << 16) | (g << 8) | bl;
   }

   private static int clamp(float v) {
      return Math.max(0, Math.min(255, Math.round(v)));
   }
}
