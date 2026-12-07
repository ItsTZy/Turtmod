package com.turtmod.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.turtmod.TurtModClient;
import com.turtmod.config.TurtModConfig;
import net.minecraft.class_746;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Slice;

/**
 * Sprint Display "No Double-Tap W Sprint": class_746.method_6007 (tick movement) arms the double-tap timer with
 * options.method_72709() (sprint window ticks). Reading it as 0 means a second W press never starts a sprint.
 */
@Mixin(class_746.class)
public abstract class SprintTweaksMixin {
   @ModifyExpressionValue(method = "method_6007",
      slice = @Slice(from = @At(value = "INVOKE", target = "Lnet/minecraft/class_315;method_72709()Lnet/minecraft/class_7172;")),
      at = @At(value = "INVOKE", target = "Lnet/minecraft/class_7172;method_41753()Ljava/lang/Object;", ordinal = 0),
      require = 0)
   private Object turtmod$noDoubleTap(Object original) {
      TurtModConfig c = TurtModClient.getConfig();
      return c != null && c.misc.enabled && c.misc.sprintNoDoubleTap ? Integer.valueOf(0) : original;
   }
}
