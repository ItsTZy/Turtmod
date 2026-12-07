package com.turtmod.mixin.client;

import com.turtmod.TurtModClient;
import com.turtmod.chat.ChatSearch;
import com.turtmod.config.TurtModConfig;
import net.minecraft.class_11905;
import net.minecraft.class_310;
import net.minecraft.class_342;
import net.minecraft.class_408;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Chat search: while the search bar is open, letters typed into the chat box go to the search instead.
 *  class_342.method_25400 = TextFieldWidget.charTyped (1.21.11); class_11905.comp_4793 = codepoint. */
@Mixin(class_342.class)
public abstract class ChatSearchTypeMixin {
   @Inject(method = "method_25400", at = @At("HEAD"), cancellable = true)
   private void turtmod$typeIntoSearch(class_11905 input, CallbackInfoReturnable<Boolean> cir) {
      if (!ChatSearch.open || !(class_310.method_1551().field_1755 instanceof class_408)) return;
      TurtModConfig cfg = TurtModClient.getConfig();
      if (cfg == null || !cfg.misc.enabled || !cfg.hud.chatTweaksEnabled) return;
      int cp = input.comp_4793();
      if (cp >= 32 && cp != 127 && ChatSearch.text.length() < 64) {
         ChatSearch.text += new String(Character.toChars(cp));
      }
      cir.setReturnValue(true);
   }
}
