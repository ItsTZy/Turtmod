package com.turtmod.mixin.client;

import com.turtmod.TurtModClient;
import com.turtmod.config.TurtModConfig;
import net.minecraft.class_761;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin({class_761.class})
public abstract class WorldRendererMixin {
   /**
    * Block outline gradient (bottom -> top), drawn the vanilla way (class_9974.method_62296: two line vertices per
    * edge with position, colour, normal, width) but with each vertex coloured by its height in the shape, so the GPU
    * blends along the vertical edges. Only while the outline colour is a gradient; otherwise vanilla draws it.
    */
   @org.spongepowered.asm.mixin.injection.Inject(method = "method_22712", at = @At("HEAD"), cancellable = true, require = 0)
   private void turtmod$gradientOutline(net.minecraft.class_4587 matrices, net.minecraft.class_4588 vc, double camX, double camY, double camZ,
                                        net.minecraft.class_12074 state, int color, float width, org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
      TurtModConfig cfg = TurtModClient.getConfig();
      if (cfg == null || !cfg.misc.enabled || !cfg.visual.recolorBlockOutline || cfg.visual.blockOutlineRainbow) return;
      TurtModConfig.GradientDef g = cfg.gradients.get(com.turtmod.config.GradientKeys.BLOCK_OUTLINE);
      if (g == null || !g.isGradient() || state == null || state.comp_4935() == null) return;
      ci.cancel();
      net.minecraft.class_2338 pos = state.comp_4932();
      net.minecraft.class_238 b = state.comp_4935().method_1107();
      double minY = b.field_1322, span = Math.max(1e-4, b.field_1325 - b.field_1322);
      int alpha = Math.max(0, Math.min(255, cfg.visual.blockOutlineAlpha)) << 24;
      double ox = pos.method_10263() - camX, oy = pos.method_10264() - camY, oz = pos.method_10260() - camZ;
      net.minecraft.class_4587.class_4665 entry = matrices.method_23760();
      state.comp_4935().method_1104((x1, y1, z1, x2, y2, z2) -> {
         org.joml.Vector3f n = new org.joml.Vector3f((float) (x2 - x1), (float) (y2 - y1), (float) (z2 - z1)).normalize();
         int c1 = alpha | (g.colorAt((float) ((y1 - minY) / span)) & 0xFFFFFF);
         int c2 = alpha | (g.colorAt((float) ((y2 - minY) / span)) & 0xFFFFFF);
         vc.method_56824(entry, (float) (x1 + ox), (float) (y1 + oy), (float) (z1 + oz)).method_39415(c1).method_61959(entry, n).method_75298(width);
         vc.method_56824(entry, (float) (x2 + ox), (float) (y2 + oy), (float) (z2 + oz)).method_39415(c2).method_61959(entry, n).method_75298(width);
      });
   }

   @ModifyVariable(
      method = {"method_22712"},
      at = @At("HEAD"),
      argsOnly = true,
      require = 0
   )
   private static int turtmod$recolorBlockOutline(int originalColor) {
      TurtModConfig cfg = TurtModClient.getConfig();
      if (cfg == null || !cfg.misc.enabled || !cfg.visual.recolorBlockOutline) return originalColor;
      int alpha = cfg.visual.blockOutlineAlpha;
      if (alpha < 0 || alpha > 255) alpha = 255;
      int rgb;
      if (cfg.visual.blockOutlineRainbow) {
         // Animated chroma hue (ported from CustomBlockHighlight's rainbow outline).
         float speed = Math.max(0.1F, cfg.visual.blockOutlineRainbowSpeed);
         float hue = (float)((System.currentTimeMillis() % (long)(6000.0F / speed * 6.0F)) / (double)(6000.0F / speed * 6.0F));
         rgb = java.awt.Color.HSBtoRGB(hue, 1.0F, 1.0F) & 0xFFFFFF;
      } else {
         rgb = cfg.visual.blockOutlineColor & 0xFFFFFF;
      }
      return (alpha << 24) | rgb;
   }

   @ModifyArg(
      method = {"method_22712"},
      // 1.21.11: the line width is the last argument of the shape-outline draw (class_9974.method_62296)
      at = @At(value = "INVOKE", target = "Lnet/minecraft/class_9974;method_62296(Lnet/minecraft/class_4587;Lnet/minecraft/class_4588;Lnet/minecraft/class_265;DDDIF)V"), index = 7,
      require = 0
   )
   private static float turtmod$modifyOutlineWidth(float originalWidth) {
      TurtModConfig cfg = TurtModClient.getConfig();
      if (cfg == null || !cfg.misc.enabled || !cfg.visual.recolorBlockOutline) return originalWidth;
      float width = cfg.visual.blockOutlineWidth;
      return width > 0.0F ? width : originalWidth;
   }
}
