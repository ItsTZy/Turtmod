package com.turtmod.mixin.client;

import com.turtmod.TurtModClient;
import com.turtmod.config.TurtModConfig;
import net.minecraft.class_11885;
import net.minecraft.class_2561;
import net.minecraft.class_310;
import net.minecraft.class_338;
import net.minecraft.class_640;
import net.minecraft.class_9296;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Chat Tweaks: player heads in front of player messages (1.21.11 text can hold a player-head object,
 * class_11885 via class_2561.method_74062) and smooth chat (new lines slide up; offset read by ChatSmooth).
 * Heads only for players in the tab list, so no skin lookups by name.
 */
@Mixin(class_338.class)
public abstract class ChatHeadsMixin {
   @ModifyVariable(method = "method_44811", at = @At("HEAD"), argsOnly = true, ordinal = 0, require = 0)
   private class_2561 turtmod$head(class_2561 msg) {
      TurtModConfig c = TurtModClient.getConfig();
      if (msg == null || com.turtmod.hud.ChatHistoryStore.RESTORING || c == null || !c.misc.enabled || !c.hud.chatTweaksEnabled || !c.hud.chatHeads) return msg;
      String name = com.turtmod.chat.ChatTabs.senderName(msg.getString());
      var net = class_310.method_1551().method_1562();
      if (name == null || net == null) return msg;
      class_640 entry = net.method_2874(name);
      if (entry == null) return msg;
      return class_2561.method_43473().method_10852(class_2561.method_74062(new class_11885(class_9296.method_73307(entry.method_2966()), true)))
         .method_27693(" ").method_10852(msg);
   }

   @Inject(method = "method_44811", at = @At("HEAD"), require = 0)
   private void turtmod$smooth(CallbackInfo ci) {
      com.turtmod.chat.ChatTabs.lastAdd = System.currentTimeMillis();
   }

   @Inject(method = "method_75804", at = @At(value = "INVOKE", target = "Lnet/minecraft/class_338;method_1805(Lnet/minecraft/class_338$class_12233;IIZ)V"), require = 0)
   private void turtmod$slide(net.minecraft.class_332 ctx, net.minecraft.class_327 font, int a, int b, int d, boolean e, boolean f, CallbackInfo ci) {
      float off = com.turtmod.chat.ChatTabs.smoothOffset();
      if (off != 0) ctx.method_51448().translate(0, off);
   }
}
