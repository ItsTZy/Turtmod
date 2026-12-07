package com.turtmod.mixin.client;

import com.turtmod.TurtModClient;
import com.turtmod.config.TurtModConfig;
import com.turtmod.visual.Highlighter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

public final class HighlighterMixins {
   /** class_465.method_2385 = draw one container slot (verified 1.21.11 with javap): fill behind the item. */
   @Mixin(net.minecraft.class_465.class)
   public abstract static class Slots {
      @Inject(method = "method_2385", at = @At("HEAD"), require = 0)
      private void turtmod$highlight(net.minecraft.class_332 ctx, net.minecraft.class_1735 slot, int mx, int my, CallbackInfo ci) {
         TurtModConfig c = TurtModClient.getConfig();
         if (Highlighter.on(c)) Highlighter.draw(ctx, slot.method_7677(), slot.field_7873, slot.field_7872, c);
      }
   }

   /** class_329.method_1762 = draw one hotbar item. */
   @Mixin(net.minecraft.class_329.class)
   public abstract static class Hotbar {
      @Inject(method = "method_1762", at = @At("HEAD"), require = 0)
      private void turtmod$highlight(net.minecraft.class_332 ctx, int x, int y, net.minecraft.class_9779 tick, net.minecraft.class_1657 p,
                                     net.minecraft.class_1799 st, int seed, CallbackInfo ci) {
         TurtModConfig c = TurtModClient.getConfig();
         if (Highlighter.on(c) && c.visual.highlighterHotbar) Highlighter.draw(ctx, st, x, y, c);
      }
   }

   private HighlighterMixins() {}
}
