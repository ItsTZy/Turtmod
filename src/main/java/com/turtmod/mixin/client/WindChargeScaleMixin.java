package com.turtmod.mixin.client;

import com.turtmod.visual.ItemScaleFeature;
import net.minecraft.class_10017;
import net.minecraft.class_11659;
import net.minecraft.class_12075;
import net.minecraft.class_4587;
import net.minecraft.class_8987;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Item Scale for flying wind charges (own model renderer; verified 1.21.11: class_8987.method_3936). */
@Mixin(class_8987.class)
public abstract class WindChargeScaleMixin {
   @Unique
   private boolean turtmod$pushed;

   @Inject(method = "method_3936", at = @At("HEAD"))
   private void turtmod$scaleHead(class_10017 state, class_4587 matrices, class_11659 queue, class_12075 camera, CallbackInfo ci) {
      float s = ItemScaleFeature.thrownScale("wind_charge", Float.MAX_VALUE);
      this.turtmod$pushed = s != 1f;
      if (this.turtmod$pushed) {
         matrices.method_22903();
         matrices.method_22905(s, s, s);
      }
   }

   @Inject(method = "method_3936", at = @At("RETURN"))
   private void turtmod$scaleTail(class_10017 state, class_4587 matrices, class_11659 queue, class_12075 camera, CallbackInfo ci) {
      if (this.turtmod$pushed) {
         matrices.method_22909();
         this.turtmod$pushed = false;
      }
   }
}
