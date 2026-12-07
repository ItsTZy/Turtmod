package com.turtmod.mixin.client;

import com.turtmod.visual.ItemScaleFeature;
import net.minecraft.class_10072;
import net.minecraft.class_11659;
import net.minecraft.class_12075;
import net.minecraft.class_1297;
import net.minecraft.class_3856;
import net.minecraft.class_4587;
import net.minecraft.class_953;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Item Scale for thrown items (pearl, XP bottle, potions, snowball, egg...). Verified 1.21.11:
 * class_953 = FlyingItemEntityRenderer; method_62548(entity, state, tickDelta) = extract render state
 * (entity implements class_3856, method_7495 = getStack); method_62550(state, matrices, queue, camera) = draw.
 */
@Mixin(class_953.class)
public abstract class ThrownItemScaleMixin {
   @Unique
   private static int turtmod$pushed = 0;

   @Inject(method = "method_62548", at = @At("TAIL"))
   private void turtmod$pickScale(class_1297 entity, class_10072 state, float tickDelta, CallbackInfo ci) {
      if (!ItemScaleFeature.isActive()) {
         ItemScaleFeature.remember(state, 1f);
         return;
      }
      String id = entity instanceof class_3856 item ? ItemScaleFeature.id(item.method_7495()) : null;
      ItemScaleFeature.remember(state, ItemScaleFeature.thrownScale(id, entity.field_6012 + tickDelta));
   }

   @Inject(method = "method_62550", at = @At("HEAD"))
   private void turtmod$scaleHead(class_10072 state, class_4587 matrices, class_11659 queue, class_12075 camera, CallbackInfo ci) {
      float s = ItemScaleFeature.scaleFor(state);
      if (s != 1f) {
         matrices.method_22903();
         matrices.method_22905(s, s, s);
         turtmod$pushed++;
      }
   }

   @Inject(method = "method_62550", at = @At("RETURN"))
   private void turtmod$scaleTail(class_10072 state, class_4587 matrices, class_11659 queue, class_12075 camera, CallbackInfo ci) {
      if (ItemScaleFeature.scaleFor(state) != 1f && turtmod$pushed > 0) {
         matrices.method_22909();
         turtmod$pushed--;
      }
   }
}
