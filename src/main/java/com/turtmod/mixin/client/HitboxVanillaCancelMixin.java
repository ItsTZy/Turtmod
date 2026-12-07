package com.turtmod.mixin.client;

import com.turtmod.TurtModClient;
import com.turtmod.visual.HitboxGradientRenderer;
import net.minecraft.class_12021;
import net.minecraft.class_12155;
import net.minecraft.class_4604;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Hitbox "Gradient" mode: vanilla's hitbox debug renderer (class_12155.method_23109, verified 1.21.11) is skipped
 * while TurtMod draws its own gradient hitboxes. Checked every frame, so the mode switches live (no restart).
 */
@Mixin(class_12155.class)
public abstract class HitboxVanillaCancelMixin {
   @Inject(method = "method_23109", at = @At("HEAD"), cancellable = true, require = 0)
   private void turtmod$skipVanillaHitboxes(double d, double e, double f, class_12021 a, class_4604 frustum, float g, CallbackInfo ci) {
      if (HitboxGradientRenderer.active(TurtModClient.getConfig())) ci.cancel();
   }
}
