package com.turtmod.mixin.client;

import com.turtmod.TurtModClient;
import com.turtmod.config.TurtModConfig;
import net.minecraft.class_10014;
import net.minecraft.class_1511;
import net.minecraft.class_4587;
import net.minecraft.class_892;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Item & Entity Scale "End Crystals": still crystals (no bob or spin: the render state's age, field_53328, is held at
 * 0) and their own size (the scale(2, 2, 2) in class_892.method_3908). 1.21.11.
 */
@Mixin(class_892.class)
public abstract class EndCrystalTweaksMixin {
   @Inject(method = "method_62417(Lnet/minecraft/class_1511;Lnet/minecraft/class_10014;F)V", at = @At("TAIL"), require = 0)
   private void turtmod$still(class_1511 crystal, class_10014 state, float delta, CallbackInfo ci) {
      TurtModConfig c = TurtModClient.getConfig();
      if (c != null && c.misc.enabled && c.visual.crystalStill) state.field_53328 = 0f;
   }

   @Redirect(method = "method_3908", at = @At(value = "INVOKE", target = "Lnet/minecraft/class_4587;method_22905(FFF)V", ordinal = 0), require = 0)
   private void turtmod$size(class_4587 matrices, float x, float y, float z) {
      TurtModConfig c = TurtModClient.getConfig();
      float k = c != null && c.misc.enabled ? Math.max(0.25f, Math.min(2f, c.visual.crystalScalePercent / 100f)) : 1f;
      matrices.method_22905(x * k, y * k, z * k);
   }
}
