package com.turtmod.mixin.client;

import net.minecraft.class_11909;
import net.minecraft.class_408;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Media Player: the previous / play-pause / next buttons under the card are clickable while chat is open.
 *  class_408 = ChatScreen, method_25402 = mouseClicked (verified 1.21.11, same hook as ChatSearchSendMixin). */
@Mixin(class_408.class)
public abstract class MediaChatMixin {
   @Inject(method = "method_25402", at = @At("HEAD"), cancellable = true, require = 0)
   private void turtmod$mediaButtons(class_11909 click, boolean doubled, CallbackInfoReturnable<Boolean> cir) {
      if (click.method_74245() == 0 && com.turtmod.hud.MediaPlayerHud.click(click.comp_4798(), click.comp_4799())) cir.setReturnValue(true);
   }
}
