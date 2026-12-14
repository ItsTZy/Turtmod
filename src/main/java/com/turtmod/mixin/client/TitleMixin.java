package com.turtmod.mixin.client;

import com.turtmod.TurtModClient;
import com.turtmod.config.TurtModConfig;
import com.turtmod.visual.TitleTweaks;
import net.minecraft.class_2561;
import net.minecraft.class_310;
import net.minecraft.class_327;
import net.minecraft.class_329;
import net.minecraft.class_332;
import net.minecraft.class_9779;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Titles module (1.21.11): class_329.method_55801 = title + subtitle, method_55800 = action bar.
 * Each is moved/scaled into its HUD-editor box; title and subtitle text can be hidden separately.
 */
@Mixin(class_329.class)
public abstract class TitleMixin {
   @Unique
   private boolean turtmod$titlePushed;
   @Unique
   private boolean turtmod$barPushed;

   @Unique
   private static TurtModConfig turtmod$cfg() {
      TurtModConfig c = TurtModClient.getConfig();
      return TitleTweaks.active(c) ? c : null;
   }

   @Inject(method = "method_55801", at = @At("HEAD"), cancellable = true)
   private void turtmod$titleHead(class_332 ctx, class_9779 tick, CallbackInfo ci) {
      this.turtmod$titlePushed = false;
      TurtModConfig c = turtmod$cfg();
      if (c == null) return;
      if (c.visual.titleHide && c.visual.subtitleHide) {
         ci.cancel();
         return;
      }
      TitleTweaks.pushTitle(ctx, class_310.method_1551(), c);
      this.turtmod$titlePushed = true;
   }

   @Inject(method = "method_55801", at = @At("RETURN"))
   private void turtmod$titleTail(class_332 ctx, class_9779 tick, CallbackInfo ci) {
      if (this.turtmod$titlePushed) {
         this.turtmod$titlePushed = false;
         ctx.method_51448().popMatrix();
      }
   }

   @Redirect(method = "method_55801", at = @At(value = "INVOKE", ordinal = 0,
      target = "Lnet/minecraft/class_332;method_60649(Lnet/minecraft/class_327;Lnet/minecraft/class_2561;IIII)V"))
   private void turtmod$drawTitle(class_332 ctx, class_327 font, class_2561 text, int x, int y, int width, int color) {
      TurtModConfig c = turtmod$cfg();
      if (c != null && c.visual.titleHide) return;
      // "Shrink Long Titles": vanilla draws titles 4x; a long one runs off both sides of the screen
      class_310 mc = class_310.method_1551();
      if (c != null && c.visual.titleShrinkLong && mc != null && width > 0) {
         float eff = 4f * (TitleTweaks.active(c) ? TitleTweaks.titleScale(c) : 1f);
         float room = mc.method_22683().method_4486() - 16f;
         if (width * eff > room) {
            float k = room / (width * eff);
            ctx.method_51448().pushMatrix();
            ctx.method_51448().scale(k, k);
            turtmod$draw(ctx, font, text, x, y, width, color, c);
            ctx.method_51448().popMatrix();
            return;
         }
      }
      turtmod$draw(ctx, font, text, x, y, width, color, c);
   }

   /** "No Rainbow Now Playing": the jukebox action-bar line stays one colour. method_1758 = setOverlayMessage(text, tinted). */
   @org.spongepowered.asm.mixin.injection.ModifyVariable(method = "method_1758", at = @At("HEAD"), argsOnly = true, require = 0)
   private boolean turtmod$noRainbow(boolean tinted) {
      TurtModConfig c = com.turtmod.TurtModClient.getConfig();
      return tinted && !(c != null && c.misc.enabled && c.visual.noRainbowNowPlaying);
   }

   /** method_60649 = text with the chat-style background, always shadowed: our copy adds opacity + optional no shadow. */
   @Unique
   private static void turtmod$draw(class_332 ctx, class_327 font, class_2561 text, int x, int y, int width, int color, TurtModConfig c) {
      if (c == null || (c.visual.titleOpacity >= 100 && !c.visual.titleNoShadow)) {
         ctx.method_60649(font, text, x, y, width, color);
         return;
      }
      int a = Math.round(((color >>> 24) & 0xFF) * Math.max(0, Math.min(100, c.visual.titleOpacity)) / 100f);
      if (a <= 3) return;
      int col = (a << 24) | (color & 0xFFFFFF);
      int bg = class_310.method_1551().field_1690.method_19345(0.0f);
      if (bg != 0) ctx.method_25294(x - 2, y - 2, x + width + 2, y + font.field_2000 + 2, net.minecraft.class_9848.method_61322(bg, col));
      ctx.method_51439(font, text, x, y, col, !c.visual.titleNoShadow);
   }

   @Redirect(method = "method_55801", at = @At(value = "INVOKE", ordinal = 1,
      target = "Lnet/minecraft/class_332;method_60649(Lnet/minecraft/class_327;Lnet/minecraft/class_2561;IIII)V"))
   private void turtmod$drawSubtitle(class_332 ctx, class_327 font, class_2561 text, int x, int y, int width, int color) {
      TurtModConfig c = turtmod$cfg();
      if (c != null && c.visual.subtitleHide) return;
      turtmod$draw(ctx, font, text, x, y, width, color, c);
   }

   @Inject(method = "method_55800", at = @At("HEAD"), cancellable = true)
   private void turtmod$barHead(class_332 ctx, class_9779 tick, CallbackInfo ci) {
      this.turtmod$barPushed = false;
      TurtModConfig c = turtmod$cfg();
      if (c == null) return;
      if (c.visual.actionBarHide) {
         ci.cancel();
         return;
      }
      TitleTweaks.pushBar(ctx, class_310.method_1551(), c);
      this.turtmod$barPushed = true;
   }

   @Inject(method = "method_55800", at = @At("RETURN"))
   private void turtmod$barTail(class_332 ctx, class_9779 tick, CallbackInfo ci) {
      if (this.turtmod$barPushed) {
         this.turtmod$barPushed = false;
         ctx.method_51448().popMatrix();
      }
   }
}
