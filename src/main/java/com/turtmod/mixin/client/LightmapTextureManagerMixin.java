package com.turtmod.mixin.client;

import com.turtmod.visual.FullbrightFeature;
import net.minecraft.class_765;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Slice;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 1.21.11 lightmap update (class_765.method_3313) writes its uniform block via
 * Std140Builder.putFloat in this order (verified with javap on the 1.21.11 jar):
 *   0 AmbientLightFactor, 1 SkyFactor, 2 BlockFactor, 3 NightVisionFactor,
 *   4 DarknessScale, 5 BossOverlayWorldDarkening, 6 BrightnessFactor (= max(0, gamma - darkness)).
 * Fullbright only boosts #6 (gamma) and fades out #4/#5 — light falloff is left intact.
 */
@Mixin({class_765.class})
public abstract class LightmapTextureManagerMixin {
   @Unique
   private float turtmod$blend = 0.0F;

   @org.spongepowered.asm.mixin.Shadow
   private boolean field_4135;   // lightmap dirty flag (set by tick; singleplayer pauses ticks while a menu is open)

   @Inject(method = {"method_3313"}, at = @At("HEAD"), require = 0)
   private void turtmod$advanceFullbright(float tickDelta, CallbackInfo ci) {
      if (FullbrightFeature.livePreview()) this.field_4135 = true;   // round 12: live preview updates even while paused
      this.turtmod$blend = FullbrightFeature.updateAndGetBlend();
   }

   // Darkness effect scale option read (options.method_42472 -> getValue), see OptionOverrides.
   @ModifyExpressionValue(method = "method_3313",
      slice = @Slice(from = @At(value = "INVOKE", target = "Lnet/minecraft/class_315;method_42472()Lnet/minecraft/class_7172;")),
      at = @At(value = "INVOKE", target = "Lnet/minecraft/class_7172;method_41753()Ljava/lang/Object;", ordinal = 0),
      require = 0)
   private Object turtmod$darknessScale(Object original) {
      return com.turtmod.visual.OptionOverrides.darknessScale(original);
   }

   // #3 NightVisionFactor: the "Night Vision" fullbright method (same look as the potion, no gamma change)
   @ModifyArg(method = {"method_3313"}, at = @At(value = "INVOKE",
      target = "Lcom/mojang/blaze3d/buffers/Std140Builder;putFloat(F)Lcom/mojang/blaze3d/buffers/Std140Builder;", ordinal = 3),
      index = 0, require = 0)
   private float turtmod$fullbrightNightVision(float original) {
      return FullbrightFeature.nightVisionMethod() ? Math.max(original, this.turtmod$blend) : original;
   }

   @ModifyArg(
      method = {"method_3313"},
      at = @At(
         value = "INVOKE",
         target = "Lcom/mojang/blaze3d/buffers/Std140Builder;putFloat(F)Lcom/mojang/blaze3d/buffers/Std140Builder;",
         ordinal = 4
      ),
      index = 0,
      require = 0
   )
   private float turtmod$fullbrightDarkness(float original) {
      return FullbrightFeature.removeDarkness() ? original * (1.0F - this.turtmod$blend) : original;
   }

   @ModifyArg(
      method = {"method_3313"},
      at = @At(
         value = "INVOKE",
         target = "Lcom/mojang/blaze3d/buffers/Std140Builder;putFloat(F)Lcom/mojang/blaze3d/buffers/Std140Builder;",
         ordinal = 5
      ),
      index = 0,
      require = 0
   )
   private float turtmod$fullbrightDarkenWorld(float original) {
      return FullbrightFeature.removeDarkness() ? original * (1.0F - this.turtmod$blend) : original;
   }

   @ModifyArg(
      method = {"method_3313"},
      at = @At(
         value = "INVOKE",
         target = "Lcom/mojang/blaze3d/buffers/Std140Builder;putFloat(F)Lcom/mojang/blaze3d/buffers/Std140Builder;",
         ordinal = 6
      ),
      index = 0,
      require = 0
   )
   private float turtmod$fullbrightGamma(float original) {
      float blend = this.turtmod$blend;
      if (blend <= 0.0F || FullbrightFeature.nightVisionMethod()) {
         return original;
      }
      float target = FullbrightFeature.targetGamma();   // below 100% = darker than vanilla
      return original + (target - original) * blend;
   }
}
