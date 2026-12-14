package com.turtmod.mixin.client;

import com.turtmod.visual.OldAnimations;
import net.minecraft.class_1297;
import net.minecraft.class_4184;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Old sneak camera: class_4184.method_19317 = Camera.tick; field_18721 / field_18722 = eye height now / last tick. */
@Mixin(class_4184.class)
public abstract class OldAnimCameraMixin {
   @Shadow private class_1297 field_18711;
   @Shadow private float field_18721;
   @Shadow private float field_18722;

   @Inject(method = "method_19317", at = @At("TAIL"), require = 0)
   private void turtmod$oldSneak(CallbackInfo ci) {
      float[] eye = OldAnimations.sneakEye(this.field_18711);
      if (eye == null) return;
      this.field_18722 = eye[0];
      this.field_18721 = eye[1];
   }
}
