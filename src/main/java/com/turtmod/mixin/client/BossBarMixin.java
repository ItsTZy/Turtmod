package com.turtmod.mixin.client;

import com.turtmod.TurtModClient;
import com.turtmod.config.TurtModConfig;
import com.turtmod.visual.BossBarTweaks;
import net.minecraft.class_1259;
import net.minecraft.class_2561;
import net.minecraft.class_310;
import net.minecraft.class_327;
import net.minecraft.class_332;
import net.minecraft.class_337;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Boss Bar tweaks (class_337.method_1796 = render, 1.21.11): hide all, hide the title text or the bar,
 * max bars, and move/scale through the HUD editor (top-left of the group = vanilla's (w/2-91, 3)).
 */
@Mixin(class_337.class)
public abstract class BossBarMixin {
   @Unique
   private boolean turtmod$pushed;
   @Unique
   private int turtmod$drawn;

   @Unique
   private static TurtModConfig turtmod$cfg() {
      TurtModConfig cfg = TurtModClient.getConfig();
      return cfg != null && cfg.misc.enabled && cfg.visual.bossBarTweaks ? cfg : null;
   }

   @Inject(method = "method_1796", at = @At("HEAD"), cancellable = true)
   private void turtmod$bossBarHead(class_332 ctx, CallbackInfo ci) {
      this.turtmod$pushed = false;
      this.turtmod$drawn = 0;
      TurtModConfig cfg = turtmod$cfg();
      if (cfg == null) return;
      if (cfg.visual.bossBarHide) {
         ci.cancel();
         return;
      }
      class_310 mc = class_310.method_1551();
      float s = BossBarTweaks.scale(cfg);
      int vx = ctx.method_51421() / 2 - 91;
      int px = BossBarTweaks.displayX(mc, cfg);
      int py = BossBarTweaks.displayY(mc, cfg);
      ctx.method_51448().pushMatrix();
      ctx.method_51448().translate(px, py);
      ctx.method_51448().scale(s, s);
      ctx.method_51448().translate(-vx, -3);
      this.turtmod$pushed = true;
   }

   @Redirect(method = "method_1796", at = @At(value = "INVOKE", target = "Lnet/minecraft/class_337;method_1799(Lnet/minecraft/class_332;IILnet/minecraft/class_1259;)V"))
   private void turtmod$bar(class_337 self, class_332 ctx, int x, int y, class_1259 bar) {
      this.turtmod$drawn++;
      TurtModConfig cfg = turtmod$cfg();
      if (cfg != null && (cfg.visual.bossBarHideBar || (cfg.visual.bossBarMax > 0 && this.turtmod$drawn > cfg.visual.bossBarMax))) return;
      ((BossBarInvoker) self).turtmod$drawBar(ctx, x, y, bar);
   }

   @Redirect(method = "method_1796", at = @At(value = "INVOKE", target = "Lnet/minecraft/class_332;method_27535(Lnet/minecraft/class_327;Lnet/minecraft/class_2561;III)V"))
   private void turtmod$title(class_332 ctx, class_327 font, class_2561 text, int x, int y, int color) {
      TurtModConfig cfg = turtmod$cfg();
      if (cfg != null && (cfg.visual.bossBarHideText || (cfg.visual.bossBarMax > 0 && this.turtmod$drawn > cfg.visual.bossBarMax))) return;
      ctx.method_27535(font, text, x, y, color);
   }

   @Inject(method = "method_1796", at = @At("RETURN"))
   private void turtmod$bossBarTail(class_332 ctx, CallbackInfo ci) {
      BossBarTweaks.barsShown = this.turtmod$drawn;
      if (this.turtmod$pushed) {
         this.turtmod$pushed = false;
         ctx.method_51448().popMatrix();
      }
   }

   /** "Bar Colour": the fill uses the white sprite tinted with your colour (sprite id boss_bar/<colour>_progress). */
   @Redirect(method = "method_41830", at = @At(value = "INVOKE", ordinal = 0,
      target = "Lnet/minecraft/class_332;method_70846(Lcom/mojang/blaze3d/pipeline/RenderPipeline;Lnet/minecraft/class_2960;IIIIIIII)V"), require = 0)
   private void turtmod$barColour(net.minecraft.class_332 ctx, com.mojang.blaze3d.pipeline.RenderPipeline pipe, net.minecraft.class_2960 sprite,
                                  int tw, int th, int u, int v, int x, int y, int w, int h) {
      com.turtmod.config.TurtModConfig c = com.turtmod.TurtModClient.getConfig();
      String path = sprite.method_12832();
      if (c != null && c.misc.enabled && c.visual.bossBarTweaks && c.visual.bossBarOwnColor && path.endsWith("_progress")) {
         net.minecraft.class_2960 white = net.minecraft.class_2960.method_60656("boss_bar/white_progress");
         ctx.method_52708(pipe, white, tw, th, u, v, x, y, w, h, 0xFF000000 | c.visual.bossBarColor);
         return;
      }
      ctx.method_70846(pipe, sprite, tw, th, u, v, x, y, w, h);
   }
}
