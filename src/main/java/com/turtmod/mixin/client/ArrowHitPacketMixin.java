package com.turtmod.mixin.client;

import net.minecraft.class_2668;
import net.minecraft.class_634;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Arrow hitmarker, from the source: the server tells the shooter "your projectile hit a player" with a game-state
 * packet (class_2668, reason field_25651); class_634.method_11085 then plays entity.arrow.hit_player. Hooking the
 * world's playSound missed it (the call never reached the injected method), so hook the handler's sound call itself.
 */
@Mixin(class_634.class)
public abstract class ArrowHitPacketMixin {
   @Inject(method = "method_11085", require = 0, at = @At(value = "INVOKE",
      target = "Lnet/minecraft/class_638;method_43128(Lnet/minecraft/class_1297;DDDLnet/minecraft/class_3414;Lnet/minecraft/class_3419;FF)V"))
   private void turtmod$arrowHitClientWorld(class_2668 packet, CallbackInfo ci) {
      com.turtmod.visual.PixelCrosshair.onArrowHit();
   }

   /**
    * Arrow hits on ANY entity (mobs, dummies too): the damage packet names the attacker (comp_1269) and the damage
    * type. Your arrow / trident damaging something else = hitmarker. Runs after the main-thread hand-off.
    */
   @Inject(method = "method_49034", at = @At("RETURN"), require = 0)
   private void turtmod$projectileDamage(net.minecraft.class_8143 packet, CallbackInfo ci) {
      net.minecraft.class_310 mc = net.minecraft.class_310.method_1551();
      if (mc.field_1724 == null || packet.comp_1269() != mc.field_1724.method_5628() || packet.comp_1267() == mc.field_1724.method_5628()) return;
      String type = packet.comp_1268().method_40230().map(k -> k.method_29177().method_12832()).orElse("");
      if (type.equals("arrow") || type.equals("trident")) com.turtmod.visual.PixelCrosshair.onArrowHit();
   }
}
