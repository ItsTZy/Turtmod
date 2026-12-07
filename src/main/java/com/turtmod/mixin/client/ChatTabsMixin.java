package com.turtmod.mixin.client;

import net.minecraft.class_303;
import net.minecraft.class_338;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Chat tabs: a message that isn't in the current tab isn't added to the visible lines (class_338.method_1815, 1.21.11). */
@Mixin(class_338.class)
public abstract class ChatTabsMixin {
   @Inject(method = "method_1815", at = @At("HEAD"), cancellable = true, require = 0)
   private void turtmod$tab(class_303 msg, CallbackInfo ci) {
      if (!com.turtmod.chat.ChatTabs.shows(msg)) ci.cancel();
   }
}
