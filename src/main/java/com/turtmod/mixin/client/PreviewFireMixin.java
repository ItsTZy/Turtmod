package com.turtmod.mixin.client;

import net.minecraft.class_1297;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Menu live preview of Low Fire: you look on fire for the preview (class_1297.method_5809 = isOnFire, which the first-person fire overlay checks; 1.21.11). */
@Mixin(class_1297.class)
public abstract class PreviewFireMixin {
   @Inject(method = "method_5809", at = @At("HEAD"), cancellable = true, require = 0)
   private void turtmod$previewFire(CallbackInfoReturnable<Boolean> cir) {
      if (com.turtmod.visual.PreviewSim.fakeFire(this)) cir.setReturnValue(true);
   }
}
