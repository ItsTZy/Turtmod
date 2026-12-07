package com.turtmod.mixin.client;

import com.turtmod.ui.JoinScreenArt;
import net.minecraft.class_11544;
import net.minecraft.class_11653;
import net.minecraft.class_2561;
import net.minecraft.class_310;
import net.minecraft.class_327;
import net.minecraft.class_332;
import net.minecraft.class_3928;
import net.minecraft.class_412;
import net.minecraft.class_437;
import net.minecraft.class_639;
import net.minecraft.class_642;
import net.minecraft.class_9112;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Round 12 join screen + chat-history timing. All hooks verified against the 1.21.11 intermediary sources:
 * class_412 (ConnectScreen) method_36877 (static connect) / method_25394 (render: status text via method_27534),
 * class_3928 (LevelLoadingScreen) method_25394 (text method_27534, bar method_72799, chunk map static method_17538),
 * class_437.method_25420 (renderBackground), class_310.method_18096 (every disconnect path; chat is cleared inside it).
 */
public final class JoinScreenMixins {
   private JoinScreenMixins() {
   }

   /** Save chat history before vanilla clears the chat during a disconnect. */
   @Mixin(class_310.class)
   public abstract static class SaveChatBeforeDisconnect {
      @Inject(method = "method_18096", at = @At("HEAD"), require = 0)
      private void turtmod$saveChat(class_437 screen, boolean a, boolean b, CallbackInfo ci) {
         class_310 mc = (class_310) (Object) this;
         if (mc.field_1687 != null) com.turtmod.hud.ChatHistoryStore.save(mc);
      }
   }

   @Mixin(class_412.class)
   public abstract static class Connect {
      @Inject(method = "method_36877", at = @At("HEAD"), require = 0)
      private static void turtmod$start(class_437 parent, class_310 mc, class_639 address, class_642 info, boolean quickPlay, class_9112 transfer, CallbackInfo ci) {
         if (info != null) JoinScreenArt.onConnectStart(info.field_3761, info.field_3752);
         try {   // round 12: a different server than the kept server packs' one -> drop them first
            com.turtmod.utils.ServerPacks.beforeConnect(info == null ? null : info.field_3761);
         } catch (Throwable ignored) {
         }
      }

      @Redirect(method = "method_25394", at = @At(value = "INVOKE", target = "Lnet/minecraft/class_332;method_27534(Lnet/minecraft/class_327;Lnet/minecraft/class_2561;III)V"), require = 0)
      private void turtmod$status(class_332 ctx, class_327 font, class_2561 text, int x, int y, int color) {
         class_437 self = (class_437) (Object) this;
         if (!JoinScreenArt.info(ctx, self.field_22789, self.field_22790, text == null ? "" : text.getString(), -1f)) {
            ctx.method_27534(font, text, x, y, color);
         }
      }
   }

   @Mixin(class_3928.class)
   public abstract static class Loading {
      @Shadow
      private class_11653 field_61631;
      @Shadow
      private float field_61632;

      @Redirect(method = "method_25394", at = @At(value = "INVOKE", target = "Lnet/minecraft/class_332;method_27534(Lnet/minecraft/class_327;Lnet/minecraft/class_2561;III)V"), require = 0)
      private void turtmod$text(class_332 ctx, class_327 font, class_2561 text, int x, int y, int color) {
         class_437 self = (class_437) (Object) this;
         float p = this.field_61631 != null && this.field_61631.method_72906() ? this.field_61632 : -1f;
         if (!JoinScreenArt.info(ctx, self.field_22789, self.field_22790, text == null ? "" : text.getString(), p)) {
            ctx.method_27534(font, text, x, y, color);
         }
      }

      @Redirect(method = "method_25394", at = @At(value = "INVOKE", target = "Lnet/minecraft/class_3928;method_72799(Lnet/minecraft/class_332;IIIIF)V"), require = 0)
      private void turtmod$bar(class_3928 self, class_332 ctx, int x, int y, int w, int h, float p) {
         if (JoinScreenArt.on()) return;   // TurtMod's card draws the same real progress
         ((LevelLoadingInvoker) self).turtmod$bar(ctx, x, y, w, h, p);
      }

      @Redirect(method = "method_25394", at = @At(value = "INVOKE", target = "Lnet/minecraft/class_3928;method_17538(Lnet/minecraft/class_332;IIIILnet/minecraft/class_11544;)V"), require = 0)
      private void turtmod$map(class_332 ctx, int x, int y, int size, int gap, class_11544 map) {
         if (JoinScreenArt.on()) return;   // the chunk map would sit on top of the card
         class_3928.method_17538(ctx, x, y, size, gap, map);
      }
   }
}
