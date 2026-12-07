package com.turtmod.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.turtmod.visual.OptionOverrides;
import net.minecraft.class_757;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Slice;

/** Swaps option values where GameRenderer reads them (see OptionOverrides). Call sites verified with javap (1.21.11). */
@Mixin(class_757.class)
public abstract class OptionReadGameRendererMixin {
   // method_3198 = tiltViewWhenHurt: options.method_48974() (damage tilt) -> getValue()
   @ModifyExpressionValue(method = "method_3198",
      slice = @Slice(from = @At(value = "INVOKE", target = "Lnet/minecraft/class_315;method_48974()Lnet/minecraft/class_7172;")),
      at = @At(value = "INVOKE", target = "Lnet/minecraft/class_7172;method_41753()Ljava/lang/Object;", ordinal = 0))
   private Object turtmod$damageTilt(Object original) {
      return OptionOverrides.damageTilt(original);
   }

   // method_3188 = render: nausea distortion read
   @ModifyExpressionValue(method = "method_3188",
      slice = @Slice(from = @At(value = "INVOKE", target = "Lnet/minecraft/class_315;method_42453()Lnet/minecraft/class_7172;")),
      at = @At(value = "INVOKE", target = "Lnet/minecraft/class_7172;method_41753()Ljava/lang/Object;", ordinal = 0))
   private Object turtmod$distortion(Object original) {
      return OptionOverrides.distortion(original);
   }

   // method_3188 = render: bob view read
   @ModifyExpressionValue(method = "method_3188",
      slice = @Slice(from = @At(value = "INVOKE", target = "Lnet/minecraft/class_315;method_42448()Lnet/minecraft/class_7172;")),
      at = @At(value = "INVOKE", target = "Lnet/minecraft/class_7172;method_41753()Ljava/lang/Object;", ordinal = 0))
   private Object turtmod$bobRender(Object original) {
      return OptionOverrides.bobView(original);
   }

   // method_3172 = renderHand: bob view read
   @ModifyExpressionValue(method = "method_3172",
      slice = @Slice(from = @At(value = "INVOKE", target = "Lnet/minecraft/class_315;method_42448()Lnet/minecraft/class_7172;")),
      at = @At(value = "INVOKE", target = "Lnet/minecraft/class_7172;method_41753()Ljava/lang/Object;", ordinal = 0))
   private Object turtmod$bobHand(Object original) {
      return OptionOverrides.bobView(original);
   }
}
