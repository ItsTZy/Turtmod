package com.turtmod.mixin.client;

import net.minecraft.class_310;
import net.minecraft.class_742;
import net.minecraft.class_8685;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Menu live preview: the preview dummy wears your own skin (and cape). */
@Mixin(class_742.class)
public abstract class PreviewSkinMixin {
   @Inject(method = "method_52814", at = @At("HEAD"), cancellable = true, require = 0)
   private void turtmod$dummySkin(CallbackInfoReturnable<class_8685> cir) {
      if (!com.turtmod.visual.PreviewSim.isDummy(this)) return;
      class_310 mc = class_310.method_1551();
      if (mc.field_1724 != null && (Object) mc.field_1724 != this) cir.setReturnValue(mc.field_1724.method_52814());
   }
}
