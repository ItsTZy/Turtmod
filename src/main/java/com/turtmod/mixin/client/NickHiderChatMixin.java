package com.turtmod.mixin.client;

import com.turtmod.visual.NickHider;
import net.minecraft.class_2561;
import net.minecraft.class_338;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Nick Hider in chat: swaps your name in every incoming chat line. class_338.method_44811 = addMessage(text, sig, indicator). */
@Mixin(class_338.class)
public abstract class NickHiderChatMixin {
   @ModifyVariable(method = "method_44811", at = @At("HEAD"), argsOnly = true, ordinal = 0)
   private class_2561 turtmod$hideNickInChat(class_2561 message) {
      com.turtmod.combat.TotemPopCounter.onChat(message);   // "X has won the round" etc. reset pop counts
      return NickHider.apply(message);
   }
}
