package com.turtmod.mixin.client;

import net.minecraft.class_1297;
import net.minecraft.class_1937;
import net.minecraft.class_3414;
import net.minecraft.class_3417;
import net.minecraft.class_3419;
import net.minecraft.class_638;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Arrow hitmarker: when your arrow hits a player the server sends a game event and the client plays
 * "entity.arrow.hit_player" with class_1937.method_43128 (class_634 game-state handler), NOT the coordinate
 * playSound we hook in MuteSoundsMixin. So listen here too (client world only).
 */
@Mixin(class_1937.class)
public abstract class ArrowHitSoundMixin {
   @Inject(method = "method_43128(Lnet/minecraft/class_1297;DDDLnet/minecraft/class_3414;Lnet/minecraft/class_3419;FF)V", at = @At("HEAD"), require = 0)
   private void turtmod$arrowHit(class_1297 who, double x, double y, double z, class_3414 sound, class_3419 cat, float vol, float pitch, CallbackInfo ci) {
      if (sound == class_3417.field_15224 && (Object) this instanceof class_638) com.turtmod.visual.PixelCrosshair.onArrowHit();
   }
}
