package com.turtmod.mixin.client;

import net.minecraft.class_310;
import net.minecraft.class_757;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Menu live preview (Block Outline): a block on the open side of the screen counts as looked at. */
@Mixin(class_757.class)
public abstract class PreviewTargetMixin {
   @Inject(method = "method_3190", at = @At("TAIL"), require = 0)
   private void turtmod$fakeTarget(float tickDelta, CallbackInfo ci) {
      var hit = com.turtmod.visual.PreviewSim.fakeTarget();
      if (hit != null) class_310.method_1551().field_1765 = hit;
   }
}
