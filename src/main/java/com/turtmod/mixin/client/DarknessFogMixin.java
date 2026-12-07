package com.turtmod.mixin.client;

import com.turtmod.TurtModClient;
import com.turtmod.config.TurtModConfig;
import net.minecraft.class_1309;
import net.minecraft.class_7284;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Darkness (class_7284) also dims the whole screen via method_42592. Only class_7284 declares it on 1.21.11 (it used to
 * sit in FogEnvironmentMixin with five classes that don't have it, which made the whole hook miss).
 */
@Mixin(class_7284.class)
public abstract class DarknessFogMixin {
   @Inject(method = "method_42592", at = @At("HEAD"), cancellable = true, require = 0)
   private void turtmod$noDarkening(class_1309 entity, float f, float g, CallbackInfoReturnable<Float> cir) {
      TurtModConfig config = TurtModClient.getConfig();
      if (config != null && config.misc.enabled && config.visual.overlaysEnabled && config.visual.disableDarknessOverlay) {
         cir.setReturnValue(f);
      }
   }
}
