package com.turtmod.mixin.client;

import net.minecraft.class_9919;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Background / menu FPS caps: class_9919 = the client's frame limiter, method_61937 = current cap (verified 1.21.11). */
@Mixin(class_9919.class)
public abstract class FpsCapMixin {
   @Inject(method = "method_61937", at = @At("RETURN"), cancellable = true, require = 0)
   private void turtmod$cap(CallbackInfoReturnable<Integer> cir) {
      int v = cir.getReturnValueI();
      int capped = com.turtmod.utils.UtilityTweaks.fpsCap(v);
      if (capped != v) cir.setReturnValue(capped);
   }
}
