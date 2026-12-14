package com.turtmod.mixin.client;

import com.turtmod.TurtModClient;
import com.turtmod.config.TurtModConfig;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Chat Tweaks "Only Show Chat While It's Open": the in-game chat lines are drawn only while the chat screen is open
 *  (class_338.method_75804, last-but-one flag = chat focused, 1.21.11). */
@Mixin(net.minecraft.class_338.class)
public abstract class ChatOnlyWhenOpenMixin {
   @Inject(method = "method_75804", at = @At("HEAD"), cancellable = true, require = 0)
   private void turtmod$onlyWhenOpen(net.minecraft.class_332 ctx, net.minecraft.class_327 font, int ticks, int mx, int my, boolean focused, boolean b2, CallbackInfo ci) {
      if (focused) return;
      TurtModConfig c = TurtModClient.getConfig();
      if (c != null && c.misc.enabled && c.hud.chatTweaksEnabled && c.hud.chatOnlyWhenOpen) ci.cancel();
   }
}
