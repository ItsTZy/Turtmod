package com.turtmod.mixin.client;

import com.turtmod.TurtModClient;
import com.turtmod.config.TurtModConfig;
import net.minecraft.class_329;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** Chat Tweaks "Chat Peek": hold the key to see the whole chat (like when it's open) without opening it.
 *  class_329.method_55802 draws the HUD chat via class_338.method_75804(..., focused, ...) (verified 1.21.11). */
@Mixin(class_329.class)
public abstract class ChatPeekMixin {
   @ModifyArg(method = "method_55802", at = @At(value = "INVOKE",
      target = "Lnet/minecraft/class_338;method_75804(Lnet/minecraft/class_332;Lnet/minecraft/class_327;IIIZZ)V"), index = 5, require = 0)
   private boolean turtmod$chatPeek(boolean focused) {
      if (focused) return true;
      TurtModConfig c = TurtModClient.getConfig();
      net.minecraft.class_304 k = TurtModClient.getChatPeekKey();
      return c != null && c.misc.enabled && c.hud.chatTweaksEnabled && k != null && !k.method_1415() && k.method_1434();
   }
}
