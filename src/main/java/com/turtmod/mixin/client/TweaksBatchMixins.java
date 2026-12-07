package com.turtmod.mixin.client;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.turtmod.TurtModClient;
import com.turtmod.config.TurtModConfig;
import net.minecraft.class_1309;
import net.minecraft.class_310;
import net.minecraft.class_4184;
import net.minecraft.class_4587;
import net.minecraft.class_4597;
import net.minecraft.class_5636;
import net.minecraft.class_312;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Small vanilla tweaks folded into existing modules (round 6, ideas from Shake Tweaks / Overlay Tweaks /
 * Scroll Tweaks / Dropped Item Tweaks / Better Night Vision; own code). All targets checked in the 1.21.11 source.
 */
public final class TweaksBatchMixins {
   private TweaksBatchMixins() {
   }

   /** class_757 = game renderer: method_3172 hand render (calls method_3198 hurt tilt + method_3186 bob),
    *  method_3188 world render (same calls for the screen), method_3196 FOV, static method_3174 night vision strength. */
   @Mixin(net.minecraft.class_757.class)
   public abstract static class Camera {
      @WrapWithCondition(method = "method_3172", at = @At(value = "INVOKE", target = "Lnet/minecraft/class_757;method_3198(Lnet/minecraft/class_4587;F)V"), require = 0)
      private boolean turtmod$handTilt(net.minecraft.class_757 self, class_4587 m, float f) {
         TurtModConfig c = com.turtmod.utils.Cfg.on();
         return c == null || !c.visual.hurtCamEnabled || !c.visual.camNoHandTilt;
      }

      @WrapWithCondition(method = "method_3172", at = @At(value = "INVOKE", target = "Lnet/minecraft/class_757;method_3186(Lnet/minecraft/class_4587;F)V"), require = 0)
      private boolean turtmod$handBob(net.minecraft.class_757 self, class_4587 m, float f) {
         TurtModConfig c = com.turtmod.utils.Cfg.on();
         return c == null || !c.visual.hurtCamEnabled || !c.visual.camNoHandBob;
      }

      @WrapWithCondition(method = "method_3188", at = @At(value = "INVOKE", target = "Lnet/minecraft/class_757;method_3198(Lnet/minecraft/class_4587;F)V"), require = 0)
      private boolean turtmod$screenTilt(net.minecraft.class_757 self, class_4587 m, float f) {
         TurtModConfig c = com.turtmod.utils.Cfg.on();
         return c == null || !c.visual.hurtCamEnabled || !c.visual.camNoScreenTilt;
      }

      /** Hurt Cam: Shake % (or Off) also scales the death roll, vanilla's first rotation in method_3198 (40 - 8000 / (t + 200)). */
      @org.spongepowered.asm.mixin.injection.ModifyArg(method = "method_3198", at = @At(value = "INVOKE", target = "Lnet/minecraft/class_7833;rotationDegrees(F)Lorg/joml/Quaternionf;", ordinal = 0), require = 0)
      private float turtmod$deathRoll(float degrees) {
         TurtModConfig c = com.turtmod.utils.Cfg.on();
         if (c == null || !c.visual.hurtCamEnabled || !c.visual.hurtCamDeathRoll) return degrees;
         if (c.visual.hurtCamMode == TurtModConfig.HurtCamMode.OFF) return 0f;
         return degrees * Math.max(0, Math.min(200, c.visual.hurtCameraShakePercent)) / 100f;
      }

      @Redirect(method = "method_3196", at = @At(value = "INVOKE", target = "Lnet/minecraft/class_4184;method_19334()Lnet/minecraft/class_5636;"), require = 0)
      private class_5636 turtmod$noWaterFov(class_4184 camera) {
         TurtModConfig c = com.turtmod.utils.Cfg.on();
         if (c != null && c.visual.overlaysEnabled && c.visual.noUnderwaterFov) return class_5636.field_60563;
         return camera.method_19334();
      }

      @Inject(method = "method_3174", at = @At("HEAD"), cancellable = true, require = 0)
      private static void turtmod$smoothNightVision(class_1309 e, float f, CallbackInfoReturnable<Float> cir) {
         TurtModConfig c = com.turtmod.utils.Cfg.on();
         if (c == null || !c.visual.nightVisionSmoothEnd) return;
         net.minecraft.class_1293 nv = e.method_6112(net.minecraft.class_1294.field_5925);
         if (nv == null || !nv.method_48557(200)) return;
         cir.setReturnValue(Math.max(0f, Math.min(1f, (nv.method_5584() - f) / 200f)));
      }
   }

   /** class_4603 = in-game overlays: method_23067 draws the under-water overlay with static method_23069. */
   @Mixin(net.minecraft.class_4603.class)
   public abstract static class WaterOverlay {
      @WrapWithCondition(method = "method_23067", at = @At(value = "INVOKE",
         target = "Lnet/minecraft/class_4603;method_23069(Lnet/minecraft/class_310;Lnet/minecraft/class_4587;Lnet/minecraft/class_4597;)V"), require = 0)
      private static boolean turtmod$water(class_310 mc, class_4587 m, class_4597 v) {
         TurtModConfig c = com.turtmod.utils.Cfg.on();
         return c == null || !c.visual.overlaysEnabled || !c.visual.hideWaterOverlay;
      }
   }

   /** class_312 = mouse: method_1598 scroll picks the hotbar slot with class_9928.method_61972(scroll, selected, 9). */
   @Mixin(class_312.class)
   public abstract static class Scroll {
      @Redirect(method = "method_1598", at = @At(value = "INVOKE", target = "Lnet/minecraft/class_9928;method_61972(DII)I"), require = 0)
      private int turtmod$scroll(double amount, int selected, int slots) {
         TurtModConfig c = com.turtmod.utils.Cfg.on();
         if (c == null || !c.hud.hudTweaks) return net.minecraft.class_9928.method_61972(amount, selected, slots);
         if (c.hud.hudScrollDisable) return selected;
         if (c.hud.hudScrollReverse) amount = -amount;
         if (c.hud.hudScrollNoWrap) {
            int next = selected - (int) Math.signum(amount);
            return Math.max(0, Math.min(slots - 1, next));
         }
         return net.minecraft.class_9928.method_61972(amount, selected, slots);
      }
   }

   /** class_916 = dropped item renderer: method_3996 bobs with class_3532.method_15374 and spins with class_1542.method_27314. */
   @Mixin(net.minecraft.class_916.class)
   public abstract static class DroppedItems {
      @Redirect(method = "method_3996", at = @At(value = "INVOKE", target = "Lnet/minecraft/class_3532;method_15374(D)F"), require = 0)
      private float turtmod$bob(double x) {
         TurtModConfig c = com.turtmod.utils.Cfg.on();
         return c != null && c.visual.itemScaleEnabled && c.visual.droppedNoBob ? 0f : net.minecraft.class_3532.method_15374(x);
      }

      @Redirect(method = "method_3996", at = @At(value = "INVOKE", target = "Lnet/minecraft/class_1542;method_27314(FF)F"), require = 0)
      private float turtmod$spin(float age, float offset) {
         TurtModConfig c = com.turtmod.utils.Cfg.on();
         return c != null && c.visual.itemScaleEnabled && c.visual.droppedNoSpin ? offset : net.minecraft.class_1542.method_27314(age, offset);
      }
   }
}
