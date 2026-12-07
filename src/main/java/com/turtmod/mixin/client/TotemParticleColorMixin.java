package com.turtmod.mixin.client;

import com.turtmod.visual.TotemRecolor;
import net.minecraft.class_3940;
import net.minecraft.class_734;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Totem Recolor: after vanilla picks its random green/yellow in TotemParticle's constructor (class_734, 1.21.11), set ours. */
@Mixin(class_734.class)
public abstract class TotemParticleColorMixin {
   @Inject(method = "<init>", at = @At("TAIL"), require = 0)
   private void turtmod$recolor(CallbackInfo ci) {
      int rgb = TotemRecolor.nextColor();
      if (rgb < 0) return;
      ((class_3940) (Object) this).method_74305(((rgb >> 16) & 0xFF) / 255f, ((rgb >> 8) & 0xFF) / 255f, (rgb & 0xFF) / 255f);
   }
}
