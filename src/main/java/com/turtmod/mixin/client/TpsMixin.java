package com.turtmod.mixin.client;

import net.minecraft.class_2761;
import net.minecraft.class_634;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** TPS estimate: the server sends the world time once a second (20 ticks); class_634.method_11079 handles it, 1.21.11. */
@Mixin(class_634.class)
public abstract class TpsMixin {
   @Inject(method = "method_11079", at = @At("HEAD"), require = 0)
   private void turtmod$timePacket(class_2761 packet, CallbackInfo ci) {
      com.turtmod.utils.Tps.onTimePacket();
   }
}
