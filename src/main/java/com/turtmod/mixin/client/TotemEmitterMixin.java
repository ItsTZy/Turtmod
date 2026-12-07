package com.turtmod.mixin.client;

import com.turtmod.visual.TotemRecolor;
import net.minecraft.class_1297;
import net.minecraft.class_733;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Remembers which entity's emitter (class_733, field_3894) is spawning particles, so Totem Recolor knows self vs others. */
@Mixin(class_733.class)
public abstract class TotemEmitterMixin {
   @Shadow @Final private class_1297 field_3894;

   @Inject(method = "method_3070", at = @At("HEAD"), require = 0)
   private void turtmod$start(CallbackInfo ci) {
      TotemRecolor.popper = this.field_3894;
   }

   @Inject(method = "method_3070", at = @At("RETURN"), require = 0)
   private void turtmod$end(CallbackInfo ci) {
      TotemRecolor.popper = null;
   }
}
