package com.turtmod.mixin.client;

import net.minecraft.class_1291;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Old Potion Colours: effect colours as they were before 1.19.4 (23w04a recoloured many effects). Potion items
 * mix their colour from these (class_1844 -> class_1291.method_5556), so bottles look like old potions again.
 */
@Mixin(class_1291.class)
public abstract class OldPotionColorsMixin {
   @Inject(method = "method_5556", at = @At("RETURN"), cancellable = true, require = 0)
   private void turtmod$oldColor(CallbackInfoReturnable<Integer> cir) {
      Integer old = com.turtmod.visual.OldPotionColors.of((class_1291) (Object) this);
      if (old != null) cir.setReturnValue(old);
   }
}
