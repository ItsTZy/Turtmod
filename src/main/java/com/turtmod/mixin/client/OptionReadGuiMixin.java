package com.turtmod.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.turtmod.visual.OptionOverrides;
import net.minecraft.class_329;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Slice;

/** Gui (class_329) nausea overlay reads the distortion option in method_55798 (verified with javap, 1.21.11). */
@Mixin(class_329.class)
public abstract class OptionReadGuiMixin {
   @ModifyExpressionValue(method = "method_55798",
      slice = @Slice(from = @At(value = "INVOKE", target = "Lnet/minecraft/class_315;method_42453()Lnet/minecraft/class_7172;")),
      at = @At(value = "INVOKE", target = "Lnet/minecraft/class_7172;method_41753()Ljava/lang/Object;", ordinal = 0))
   private Object turtmod$distortion(Object original) {
      return OptionOverrides.distortion(original);
   }
}
