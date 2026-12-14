package com.turtmod.mixin.client;

import com.turtmod.visual.OldAnimations;
import net.minecraft.class_12250;
import net.minecraft.class_156;
import net.minecraft.class_310;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Old glint speed for held / inventory items (class_12250.method_76031 = glint texture matrix, scale 8 = items).
 * 1.8 moved the two glint passes over 3000 ms and 4873 ms; modern uses 110000 / 30000 at 8x the clock.
 */
@Mixin(class_12250.class)
public abstract class OldGlintSpeedMixin {
   @Inject(method = "method_76031", at = @At("HEAD"), cancellable = true, require = 0)
   private static void turtmod$oldGlintSpeed(float scale, CallbackInfoReturnable<Matrix4f> cir) {
      if (scale != 8.0f || !OldAnimations.glintSpeed()) return;
      long l = (long) ((double) class_156.method_658() * class_310.method_1551().field_1690.method_48580().method_41753());
      float g = (float) (l % 4873L) / 4873.0f;
      float h = (float) (l % 3000L) / 3000.0f;
      cir.setReturnValue(new Matrix4f().translation(-g, h, 0.0f).rotateZ(0.17453292f).scale(scale));
   }
}
