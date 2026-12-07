package com.turtmod.mixin.client;

import com.turtmod.combat.TotemPopCounter;
import net.minecraft.class_1297;
import net.minecraft.class_2663;
import net.minecraft.class_310;
import net.minecraft.class_634;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Feeds the totem pop counter. Injected right AFTER the "run on the game thread" check
 * (class_2600.method_11074), so it runs once, on the game thread. Verified 1.21.11:
 * class_634.method_11148 = onEntityStatus, class_2663.method_11469 = getEntity(world), method_11470 = status.
 */
@Mixin(class_634.class)
public abstract class TotemPopStatusMixin {
   @Inject(method = "method_11148", at = @At(value = "INVOKE",
      target = "Lnet/minecraft/class_2600;method_11074(Lnet/minecraft/class_2596;Lnet/minecraft/class_2547;Lnet/minecraft/class_11980;)V",
      shift = At.Shift.AFTER))
   private void turtmod$countPops(class_2663 packet, CallbackInfo ci) {
      class_310 mc = class_310.method_1551();
      if (mc.field_1687 == null) return;
      class_1297 entity = packet.method_11469(mc.field_1687);
      if (entity != null) TotemPopCounter.onStatus(entity, packet.method_11470());
   }
}
