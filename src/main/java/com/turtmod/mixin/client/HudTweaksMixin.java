package com.turtmod.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.turtmod.config.TurtModConfig;
import com.turtmod.hud.HudTweaks;
import com.turtmod.hud.HudTweaks.Part;
import net.minecraft.class_11223;
import net.minecraft.class_1657;
import net.minecraft.class_2960;
import net.minecraft.class_310;
import net.minecraft.class_329;
import net.minecraft.class_332;
import net.minecraft.class_5819;
import net.minecraft.class_9779;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * HUD Tweaks hooks in class_329 (in-game HUD, 1.21.11, verified in the decompiled source):
 *  method_55805 = hotbar + bars + xp block (calls the xp bar renderer class_11223 method_70865 / method_70868,
 *  static class_11223.method_70866 = xp level, method_1749 = held item name), method_1759 = hotbar
 *  (sprite 0 = hotbar, 1 = selection), method_1760 = status bars (static method_58478 armor, method_37298 hearts,
 *  method_58477 food, method_65022 air), method_1753 -> method_1765 = effect icons, method_55800 = action bar.
 * Each part's call is wrapped: skipped when hidden, or drawn inside its own move / resize matrix.
 */
public final class HudTweaksMixin {
   private HudTweaksMixin() {
   }

   @Mixin(class_329.class)
   public abstract static class Hud {
      @Unique private boolean turtmod$hudTwPushed;
      @Unique private boolean turtmod$hudTwAbPushed;

      // ---------------------------------------------------------------- whole hotbar block + action bar

      @Inject(method = "method_55805", at = @At("HEAD"), require = 0)
      private void turtmod$barsIn(class_332 ctx, class_9779 t, CallbackInfo ci) {
         this.turtmod$hudTwPushed = HudTweaks.push(ctx);
      }

      @Inject(method = "method_55805", at = @At("RETURN"), require = 0)
      private void turtmod$barsOut(class_332 ctx, class_9779 t, CallbackInfo ci) {
         try {
            HudTweaks.drawNumbers(ctx, class_310.method_1551());
         } finally {
            HudTweaks.pop(ctx, this.turtmod$hudTwPushed);
            this.turtmod$hudTwPushed = false;
         }
      }

      @Inject(method = "method_55800", at = @At("HEAD"), require = 0)
      private void turtmod$actionIn(class_332 ctx, class_9779 t, CallbackInfo ci) {
         float lift = HudTweaks.actionBarLift();
         this.turtmod$hudTwAbPushed = lift != 0f;
         if (this.turtmod$hudTwAbPushed) {
            ctx.method_51448().pushMatrix();
            ctx.method_51448().translate(0f, -lift);
         }
      }

      @Inject(method = "method_55800", at = @At("RETURN"), require = 0)
      private void turtmod$actionOut(class_332 ctx, class_9779 t, CallbackInfo ci) {
         if (this.turtmod$hudTwAbPushed) ctx.method_51448().popMatrix();
         this.turtmod$hudTwAbPushed = false;
      }

      // ---------------------------------------------------------------- hotbar look

      @Redirect(method = "method_1759", at = @At(value = "INVOKE", ordinal = 0,
         target = "Lnet/minecraft/class_332;method_52706(Lcom/mojang/blaze3d/pipeline/RenderPipeline;Lnet/minecraft/class_2960;IIII)V"), require = 0)
      private void turtmod$hotbarBg(class_332 ctx, RenderPipeline pipe, class_2960 sprite, int x, int y, int w, int h) {
         TurtModConfig c = HudTweaks.active();
         if (c == null || c.hud.hudHotbarOpacity >= 100) {
            ctx.method_52706(pipe, sprite, x, y, w, h);
            return;
         }
         int a = Math.round(255 * Math.max(0, c.hud.hudHotbarOpacity) / 100f);
         if (a > 0) ctx.method_52707(pipe, sprite, x, y, w, h, (a << 24) | 0xFFFFFF);
      }

      @Redirect(method = "method_1759", at = @At(value = "INVOKE", ordinal = 1,
         target = "Lnet/minecraft/class_332;method_52706(Lcom/mojang/blaze3d/pipeline/RenderPipeline;Lnet/minecraft/class_2960;IIII)V"), require = 0)
      private void turtmod$hotbarSelection(class_332 ctx, RenderPipeline pipe, class_2960 sprite, int x, int y, int w, int h) {
         TurtModConfig c = HudTweaks.active();
         x = HudTweaks.smoothSelection(x);
         if (c == null || !c.hud.hudSelectionTint) ctx.method_52706(pipe, sprite, x, y, w, h);
         else ctx.method_52707(pipe, sprite, x, y, w, h, 0xFF000000 | (c.hud.hudSelectionColor & 0xFFFFFF));
      }

      // ---------------------------------------------------------------- status bars as their own parts

      @WrapOperation(method = "method_1760", at = @At(value = "INVOKE",
         target = "Lnet/minecraft/class_329;method_58478(Lnet/minecraft/class_332;Lnet/minecraft/class_1657;IIII)V"), require = 0)
      private void turtmod$armor(class_332 ctx, class_1657 p, int a, int b, int c, int d, Operation<Void> op) {
         TurtModConfig cfg = HudTweaks.active();
         if (cfg != null && cfg.hud.hudHideArmor) return;
         int s = HudTweaks.begin(ctx, Part.ARMOR);
         if (s < 0) return;
         try {
            op.call(ctx, p, a, b, c, d);
         } finally {
            HudTweaks.end(ctx, s);
         }
      }

      @WrapOperation(method = "method_1760", at = @At(value = "INVOKE",
         target = "Lnet/minecraft/class_329;method_37298(Lnet/minecraft/class_332;Lnet/minecraft/class_1657;IIIIFIIIZ)V"), require = 0)
      private void turtmod$hearts(class_329 self, class_332 ctx, class_1657 p, int i, int j, int k, int l, float f, int m, int n, int o,
                                  boolean flash, Operation<Void> op) {
         int s = HudTweaks.begin(ctx, Part.HEARTS);
         if (s < 0) return;
         try {
            op.call(self, ctx, p, i, j, k, l, f, m, n, o, flash && !HudTweaks.noHeartFlash());
         } finally {
            HudTweaks.end(ctx, s);
         }
      }

      @WrapOperation(method = "method_1760", at = @At(value = "INVOKE",
         target = "Lnet/minecraft/class_329;method_58477(Lnet/minecraft/class_332;Lnet/minecraft/class_1657;II)V"), require = 0)
      private void turtmod$food(class_329 self, class_332 ctx, class_1657 p, int y, int right, Operation<Void> op) {
         int s = HudTweaks.begin(ctx, Part.FOOD);
         if (s < 0) return;
         try {
            op.call(self, ctx, p, y, right);
         } finally {
            HudTweaks.end(ctx, s);
         }
      }

      @WrapOperation(method = "method_1760", at = @At(value = "INVOKE",
         target = "Lnet/minecraft/class_329;method_65022(Lnet/minecraft/class_332;Lnet/minecraft/class_1657;III)V"), require = 0)
      private void turtmod$airWrap(class_329 self, class_332 ctx, class_1657 p, int a, int b, int d, Operation<Void> op) {
         TurtModConfig cfg = HudTweaks.active();
         if (cfg != null && cfg.hud.hudHideAir) return;
         int s = HudTweaks.begin(ctx, Part.AIR);
         if (s < 0) return;
         try {
            op.call(self, ctx, p, a, b, d);
         } finally {
            HudTweaks.end(ctx, s);
         }
      }

      /** Saturation's exhaustion bar goes under the food icons (method_58477 = food row; i = y, j = right edge). */
      @Inject(method = "method_58477", at = @At("HEAD"), require = 0)
      private void turtmod$exhaustionUnder(class_332 ctx, class_1657 p, int y, int right, CallbackInfo ci) {
         com.turtmod.hud.SaturationFeature.renderExhaustion(ctx, class_310.method_1551(), com.turtmod.TurtModClient.getConfig(), right, y);
      }

      /** No heart shake at low health (the random jiggle in method_37298). */
      @Redirect(method = "method_37298", at = @At(value = "INVOKE", target = "Lnet/minecraft/class_5819;method_43048(I)I"), require = 0)
      private int turtmod$heartShake(class_5819 r, int bound) {
         return HudTweaks.noHeartShake() ? 0 : r.method_43048(bound);
      }

      /** No hunger shake with zero saturation (method_58477 adds random(3) - 1). */
      @Redirect(method = "method_58477", at = @At(value = "INVOKE", target = "Lnet/minecraft/class_5819;method_43048(I)I"), require = 0)
      private int turtmod$hungerShake(class_5819 r, int bound) {
         return HudTweaks.noHungerShake() ? 1 : r.method_43048(bound);
      }

      // ---------------------------------------------------------------- xp bar, xp level, item name, effects

      @WrapOperation(method = "method_55805", at = @At(value = "INVOKE",
         target = "Lnet/minecraft/class_11223;method_70865(Lnet/minecraft/class_332;Lnet/minecraft/class_9779;)V"), require = 0)
      private void turtmod$xpBarBack(class_11223 bar, class_332 ctx, class_9779 t, Operation<Void> op) {
         int s = HudTweaks.begin(ctx, Part.XP_BAR);
         if (s < 0) return;
         try {
            op.call(bar, ctx, t);
         } finally {
            HudTweaks.end(ctx, s);
         }
      }

      @WrapOperation(method = "method_55805", at = @At(value = "INVOKE",
         target = "Lnet/minecraft/class_11223;method_70868(Lnet/minecraft/class_332;Lnet/minecraft/class_9779;)V"), require = 0)
      private void turtmod$xpBarFront(class_11223 bar, class_332 ctx, class_9779 t, Operation<Void> op) {
         int s = HudTweaks.begin(ctx, Part.XP_BAR);
         if (s < 0) return;
         try {
            op.call(bar, ctx, t);
         } finally {
            HudTweaks.end(ctx, s);
         }
      }

      /** XP level number: class_11223.method_70866 is a static interface method, so redirect the call here. */
      @Redirect(method = "method_55805", at = @At(value = "INVOKE",
         target = "Lnet/minecraft/class_11223;method_70866(Lnet/minecraft/class_332;Lnet/minecraft/class_327;I)V"), require = 0)
      private void turtmod$xpLevel(class_332 ctx, net.minecraft.class_327 font, int level) {
         TurtModConfig c = HudTweaks.active();
         int s = HudTweaks.begin(ctx, Part.XP_LEVEL);
         if (s < 0) return;
         try {
            if (c == null || !c.hud.hudXpTextTint) {
               class_11223.method_70866(ctx, font, level);
               return;
            }
            net.minecraft.class_5250 txt = net.minecraft.class_2561.method_43469("gui.experience.level", level);
            int x = (ctx.method_51421() - font.method_27525(txt)) / 2;
            int y = ctx.method_51443() - 24 - font.field_2000 - 2;
            ctx.method_51439(font, txt, x + 1, y, 0xFF000000, false);
            ctx.method_51439(font, txt, x - 1, y, 0xFF000000, false);
            ctx.method_51439(font, txt, x, y + 1, 0xFF000000, false);
            ctx.method_51439(font, txt, x, y - 1, 0xFF000000, false);
            ctx.method_51439(font, txt, x, y, 0xFF000000 | (c.hud.hudXpTextColor & 0xFFFFFF), false);
         } finally {
            HudTweaks.end(ctx, s);
         }
      }

      @WrapOperation(method = "method_55805", at = @At(value = "INVOKE",
         target = "Lnet/minecraft/class_329;method_1749(Lnet/minecraft/class_332;)V"), require = 0)
      private void turtmod$itemName(class_329 self, class_332 ctx, Operation<Void> op) {
         int s = HudTweaks.begin(ctx, Part.ITEM_NAME);
         if (s < 0) return;
         try {
            op.call(self, ctx);
         } finally {
            HudTweaks.end(ctx, s);
         }
      }

      @WrapOperation(method = "method_1753", at = @At(value = "INVOKE",
         target = "Lnet/minecraft/class_329;method_1765(Lnet/minecraft/class_332;Lnet/minecraft/class_9779;)V"), require = 0)
      private void turtmod$effects(class_329 self, class_332 ctx, class_9779 t, Operation<Void> op) {
         int s = HudTweaks.begin(ctx, Part.EFFECTS);
         if (s < 0) return;
         try {
            op.call(self, ctx, t);
         } finally {
            HudTweaks.end(ctx, s);
         }
      }
   }
}
