package com.turtmod.mixin.client;

import com.turtmod.TurtModClient;
import com.turtmod.config.TurtModConfig;
import net.minecraft.class_329;
import net.minecraft.class_338;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Chat Tweaks "Keep Chat When Leaving" (like Chat Patches): leaving a world/server no longer wipes chat and
 * your sent-message history. class_329.method_1747 = InGameHud.clear() -> ChatHud.clear(boolean) (1.21.11).
 * F3+D (Keyboard) still clears chat as usual.
 */
@Mixin(class_329.class)
public abstract class ChatKeepMixin {
   @Redirect(method = "method_1747", at = @At(value = "INVOKE", target = "Lnet/minecraft/class_338;method_1808(Z)V"), require = 0)
   private void turtmod$keepChat(class_338 chat, boolean clearHistory) {
      TurtModConfig c = TurtModClient.getConfig();
      if (c != null && c.misc.enabled && c.hud.chatTweaksEnabled && c.hud.chatKeepOnLeave) return;
      chat.method_1808(clearHistory);
   }
}
