package com.turtmod.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.turtmod.TurtModClient;
import com.turtmod.config.TurtModConfig;
import net.minecraft.class_156;
import net.minecraft.class_310;
import net.minecraft.class_332;
import net.minecraft.class_4011;
import net.minecraft.class_4071;
import net.minecraft.class_425;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Background Reload (idea from Remove Reloading Screen / RRLS, own code), 1.21.11.
 * F3+T and resource pack changes run behind the game: the loading overlay (class_425) is still there and still
 * finishes the reload in its tick (method_74217), but
 * - it draws a small bar / text over the HUD instead of the full-screen logo (method_25394 cancelled),
 * - it doesn't pause the game (method_18640 -> false),
 * - keys and mouse work: the places that ignore input while an overlay is up read it as "no overlay"
 *   (class_310 tick keybind gate + method_1508, class_309 method_1457, class_312 method_1598 / 1601 / 55793).
 * Only reload overlays (field_18219 = fade in = true): the first start-up load has nothing to draw a game with.
 * The world and HUD keep drawing during any reload in vanilla too (only covered by the overlay), so this is safe.
 */
public final class BackgroundReloadMixins {
   @Mixin(class_425.class)
   public abstract static class Overlay {
      @Shadow @Final private class_310 field_18217;
      @Shadow @Final private class_4011 field_17767;
      @Shadow private float field_17770;
      @Shadow private long field_17771;
      @Shadow private long field_18220;

      @Inject(method = "method_18640", at = @At("HEAD"), cancellable = true, require = 0)
      private void turtmod$noPause(CallbackInfoReturnable<Boolean> cir) {
         if (com.turtmod.visual.BackgroundReload.hidden((class_4071) (Object) this)) cir.setReturnValue(false);
      }

      @Inject(method = "method_25394", at = @At("HEAD"), cancellable = true, require = 0)
      private void turtmod$mini(class_332 ctx, int mx, int my, float delta, CallbackInfo ci) {
         if (!com.turtmod.visual.BackgroundReload.hidden((class_4071) (Object) this)) return;
         ci.cancel();
         long now = class_156.method_658();
         // vanilla waits for a 1 s fade-in before it lets the reload finish (method_74218): no fade-in to wait for here
         if (this.field_18220 == -1L) this.field_18220 = now - 1000L;
         this.field_17770 = Math.max(0f, Math.min(1f, this.field_17770 * 0.95f + this.field_17767.method_18229() * 0.05f));
         TurtModConfig c = TurtModClient.getConfig();
         int fade = c == null ? 400 : Math.max(0, c.misc.backgroundReloadFadeMs);
         float alpha = 1f;
         if (this.field_17771 > -1L) {   // finished: show it full for a moment, fade, then go away
            float t = fade == 0 ? 1f : (now - this.field_17771) / (float) fade;
            if (t >= 1f) {
               this.field_18217.method_18502(null);
               return;
            }
            alpha = 1f - t;
            this.field_17770 = 1f;
         }
         draw(ctx, c, this.field_17770, alpha);
      }

      private static void draw(class_332 ctx, TurtModConfig c, float p, float alpha) {
         TurtModConfig.BackgroundReloadStyle style = c == null ? TurtModConfig.BackgroundReloadStyle.BAR : c.misc.backgroundReloadStyle;
         if (style == TurtModConfig.BackgroundReloadStyle.NONE) return;
         int w = ctx.method_51421();
         int accent = com.turtmod.ui.menu.TurtMenuScreen.ACCENT;
         if (style == TurtModConfig.BackgroundReloadStyle.BAR) {   // thin bar along the very top
            int fill = Math.round(w * p);
            ctx.method_25294(0, 0, w, 2, com.turtmod.ui.menu.Paint.alpha(0xFF262C35, alpha * 0.8f));
            ctx.method_25294(0, 0, fill, 2, com.turtmod.ui.menu.Paint.alpha(accent, alpha));
         } else {   // small text, top right
            var f = class_310.method_1551().field_1772;
            String s = "Reloading resources " + Math.round(p * 100) + "%";
            int x = w - f.method_1727(s) - 4;
            ctx.method_25294(x - 3, 2, w - 1, 14, com.turtmod.ui.menu.Paint.alpha(0xC0101318, alpha));
            ctx.method_51433(f, s, x, 4, com.turtmod.ui.menu.Paint.alpha(accent, alpha), false);
         }
      }
   }

   /** Client tick: keybinds run while a background reload is up (3rd read of field_18175 in method_1574). */
   @Mixin(class_310.class)
   public abstract static class Client {
      @WrapOperation(method = "method_1574", at = @At(value = "FIELD", target = "Lnet/minecraft/class_310;field_18175:Lnet/minecraft/class_4071;", ordinal = 2), require = 0)
      private class_4071 turtmod$tickKeys(class_310 self, Operation<class_4071> op) {
         return com.turtmod.visual.BackgroundReload.visible(op.call(self));
      }

      @WrapOperation(method = "method_1508", at = @At(value = "FIELD", target = "Lnet/minecraft/class_310;field_18175:Lnet/minecraft/class_4071;"), require = 0)
      private class_4071 turtmod$keybinds(class_310 self, Operation<class_4071> op) {
         return com.turtmod.visual.BackgroundReload.visible(op.call(self));
      }
   }

   @Mixin(net.minecraft.class_309.class)
   public abstract static class Keyboard {
      @WrapOperation(method = "method_1457", at = @At(value = "INVOKE", target = "Lnet/minecraft/class_310;method_18506()Lnet/minecraft/class_4071;"), require = 0)
      private class_4071 turtmod$keys(class_310 mc, Operation<class_4071> op) {
         return com.turtmod.visual.BackgroundReload.visible(op.call(mc));
      }
   }

   @Mixin(net.minecraft.class_312.class)
   public abstract static class Mouse {
      @WrapOperation(method = {"method_1598", "method_1601", "method_55793"}, at = @At(value = "INVOKE", target = "Lnet/minecraft/class_310;method_18506()Lnet/minecraft/class_4071;"), require = 0)
      private class_4071 turtmod$mouse(class_310 mc, Operation<class_4071> op) {
         return com.turtmod.visual.BackgroundReload.visible(op.call(mc));
      }
   }
}
