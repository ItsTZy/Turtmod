package com.turtmod.visual;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.Std140Builder;
import com.mojang.blaze3d.systems.RenderSystem;
import com.turtmod.config.TurtModConfig;
import com.turtmod.mixin.client.PostChainAccess;
import net.minecraft.class_279;
import net.minecraft.class_283;

/**
 * Colour Filter: Hue shift 0-360 degrees, Saturation / Brightness / Contrast 0-200 % (100 = unchanged), Grayscale. Values go straight into the post shader's
 * uniform block, so the sliders are live with no reload.
 */
public final class ColorAdjust {
   private static Object lastChain;
   private static long lastKey = Long.MIN_VALUE;

   private ColorAdjust() {
   }

   /** True when the filter would change nothing (then the pass is skipped entirely). */
   public static boolean neutral(TurtModConfig.Visual v) {
      return !v.colorGrayscale && v.colorHueDeg % 360f == 0f && v.colorSaturationPct == 100f && v.colorBrightnessPct == 100f && v.colorContrastPct == 100f;
   }

   public static void upload(class_279 chain, TurtModConfig.Visual v) {
      float hue = (float) Math.toRadians(Math.max(0f, Math.min(360f, v.colorHueDeg)));
      float sat = Math.max(0f, Math.min(200f, v.colorSaturationPct)) / 100f;
      float bri = Math.max(0f, Math.min(200f, v.colorBrightnessPct)) / 100f;
      float con = Math.max(0f, Math.min(200f, v.colorContrastPct)) / 100f;
      float gray = v.colorGrayscale ? 1f : 0f;
      // change check without boxing (this runs every frame while a filter is on)
      long key = Float.floatToIntBits(hue);
      key = key * 31 + Float.floatToIntBits(sat);
      key = key * 31 + Float.floatToIntBits(bri);
      key = key * 31 + Float.floatToIntBits(con);
      key = key * 31 + Float.floatToIntBits(gray);
      if (chain == lastChain && key == lastKey) return;
      for (class_283 pass : ((PostChainAccess.Chain) chain).turtmod$passes()) {
         GpuBuffer buf = ((PostChainAccess.Pass) pass).turtmod$uniforms().get("AdjustConfig");
         if (buf == null) continue;
         try (org.lwjgl.system.MemoryStack stack = org.lwjgl.system.MemoryStack.stackPush()) {
            java.nio.ByteBuffer data = Std140Builder.onStack(stack, (int) buf.size())
               .putFloat(hue).putFloat(sat).putFloat(bri).putFloat(con).putFloat(gray).get();
            RenderSystem.getDevice().createCommandEncoder().writeToBuffer(buf.slice(), data);
         }
      }
      lastChain = chain;
      lastKey = key;
   }
}
