package com.turtmod.mixin.client;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.turtmod.config.TurtModConfig;
import com.turtmod.visual.PixelCrosshair;
import net.minecraft.class_10799;
import net.minecraft.class_2960;
import net.minecraft.class_310;
import net.minecraft.class_329;
import net.minecraft.class_332;
import net.minecraft.class_9779;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Pixel Crosshair (1.21.11): class_329.method_1736 draws the crosshair. Its first method_52706 call is the vanilla
 * "hud/crosshair" sprite; only that call is swapped for your pixel crosshair + indicators, so vanilla's spectator /
 * F3 checks and the attack indicator drawn after it keep working. A HEAD hook shows it in third person if asked.
 */
@Mixin(class_329.class)
public abstract class CrosshairMixin {
   private static final class_2960 TURTMOD$CROSSHAIR = class_2960.method_60656("hud/crosshair");

   @Redirect(method = "method_1736", at = @At(value = "INVOKE", ordinal = 0,
      target = "Lnet/minecraft/class_332;method_52706(Lcom/mojang/blaze3d/pipeline/RenderPipeline;Lnet/minecraft/class_2960;IIII)V"), require = 0)
   private void turtmod$crosshair(class_332 ctx, RenderPipeline pipeline, class_2960 sprite, int x, int y, int w, int h) {
      TurtModConfig c = PixelCrosshair.active();
      PixelCrosshair.lastStackBottom = 0;
      if (c == null || !c.visual.crosshairCustom) ctx.method_52706(pipeline, sprite, x, y, w, h);
      if (c != null) PixelCrosshair.render(ctx, ctx.method_51421() / 2f, ctx.method_51443() / 2f, c, c.visual.crosshairCustom);
   }

   /** Attack indicator (sprites 1 + 2 and the progress strip): moved under the stacked icons so they never overlap. */
   @org.spongepowered.asm.mixin.injection.ModifyArg(method = "method_1736", at = @At(value = "INVOKE", ordinal = 1,
      target = "Lnet/minecraft/class_332;method_52706(Lcom/mojang/blaze3d/pipeline/RenderPipeline;Lnet/minecraft/class_2960;IIII)V"), index = 3, require = 0)
   private int turtmod$attackFull(int y) {
      return y + turtmod$attackShift();
   }

   @org.spongepowered.asm.mixin.injection.ModifyArg(method = "method_1736", at = @At(value = "INVOKE", ordinal = 2,
      target = "Lnet/minecraft/class_332;method_52706(Lcom/mojang/blaze3d/pipeline/RenderPipeline;Lnet/minecraft/class_2960;IIII)V"), index = 3, require = 0)
   private int turtmod$attackBack(int y) {
      return y + turtmod$attackShift();
   }

   @org.spongepowered.asm.mixin.injection.ModifyArg(method = "method_1736", at = @At(value = "INVOKE",
      target = "Lnet/minecraft/class_332;method_70846(Lcom/mojang/blaze3d/pipeline/RenderPipeline;Lnet/minecraft/class_2960;IIIIIIII)V"), index = 7, require = 0)
   private int turtmod$attackBar(int y) {
      return y + turtmod$attackShift();
   }

   private static int turtmod$attackShift() {
      TurtModConfig c = PixelCrosshair.active();
      if (c == null || !c.visual.crosshairPushAttackIndicator) return 0;
      float need = PixelCrosshair.lastStackBottom + 2 - 9;   // vanilla draws it 9 GUI px under the centre
      return need > 0 ? (int) Math.ceil(need) : 0;
   }

   @Inject(method = "method_1736", at = @At("HEAD"), cancellable = true, require = 0)
   private void turtmod$thirdPerson(class_332 ctx, class_9779 tick, CallbackInfo ci) {
      TurtModConfig c = PixelCrosshair.active();
      class_310 mc = class_310.method_1551();
      if (c == null || !c.visual.crosshairThirdPerson || mc.field_1690.method_31044().method_31034()) return;
      int w = ctx.method_51421(), h = ctx.method_51443();
      if (!c.visual.crosshairCustom) ctx.method_52706(class_10799.field_56890, TURTMOD$CROSSHAIR, (w - 15) / 2, (h - 15) / 2, 15, 15);
      PixelCrosshair.render(ctx, w / 2f, h / 2f, c, c.visual.crosshairCustom);
      ci.cancel();
   }
}
