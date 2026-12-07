package com.turtmod.mixin.client;

import com.turtmod.TurtModClient;
import com.turtmod.config.TurtModConfig;
import net.minecraft.class_243;
import net.minecraft.class_897;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * Nametags "Height Offset": moves every name label up or down (tenths of a block). class_897.method_3926 submits the
 * label through class_11659.method_73482; argument 1 is its position (1.21.11).
 */
@Mixin(class_897.class)
public abstract class NametagHeightMixin {
   @ModifyArg(method = "method_3926", at = @At(value = "INVOKE", target = "Lnet/minecraft/class_11659;method_73482(Lnet/minecraft/class_4587;Lnet/minecraft/class_243;ILnet/minecraft/class_2561;ZIDLnet/minecraft/class_12075;)V"), index = 1, require = 0)
   private class_243 turtmod$height(class_243 pos) {
      TurtModConfig c = TurtModClient.getConfig();
      if (pos == null || c == null || !c.misc.enabled || c.visual.nametagHeight == 0) return pos;
      return pos.method_1031(0, c.visual.nametagHeight / 10.0, 0);
   }
}
