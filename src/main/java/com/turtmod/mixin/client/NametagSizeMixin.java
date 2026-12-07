package com.turtmod.mixin.client;

import com.turtmod.TurtModClient;
import com.turtmod.config.TurtModConfig;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

/**
 * Nametags "Size": scales every name label. class_11689.class_12050.method_74829 scales the label by
 * (0.025, -0.025, 0.025) through class_4587.method_22905 (1.21.11); this multiplies those by the size percent.
 */
@Mixin(targets = "net.minecraft.class_11689$class_12050")
public abstract class NametagSizeMixin {
   @ModifyArgs(method = "method_74829", at = @At(value = "INVOKE", target = "Lnet/minecraft/class_4587;method_22905(FFF)V"), require = 0)
   private void turtmod$size(Args args) {
      TurtModConfig c = TurtModClient.getConfig();
      if (c == null || !c.misc.enabled || c.visual.nametagSizePercent == 100) return;
      float k = Math.max(25, Math.min(300, c.visual.nametagSizePercent)) / 100f;
      args.set(0, (float) args.get(0) * k);
      args.set(1, (float) args.get(1) * k);
      args.set(2, (float) args.get(2) * k);
   }
}
