package com.turtmod.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.turtmod.TurtModClient;
import com.turtmod.utils.Hot;
import net.minecraft.class_1309;
import net.minecraft.class_310;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Held Item "Swing Speed": how long YOUR arm swing animation takes, on your screen only (attack timing unchanged).
 *  class_1309.method_6028 (1.21.11) is asked for every living entity, so: flag check, no callback object. */
@Mixin(class_1309.class)
public abstract class SwingSpeedMixin {
   @ModifyReturnValue(method = "method_6028", at = @At("RETURN"))
   private int turtmod$swingSpeed(int original) {
      if (!Hot.swing || (Object) this != class_310.method_1551().field_1724) return original;
      int pct = Math.max(25, Math.min(300, TurtModClient.getConfig().visual.heldItemSwingPercent));
      return Math.max(1, Math.round(original * 100f / pct));
   }
}
