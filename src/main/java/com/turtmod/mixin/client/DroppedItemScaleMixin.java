package com.turtmod.mixin.client;

import com.turtmod.visual.ItemScaleFeature;
import net.minecraft.class_10039;
import net.minecraft.class_11659;
import net.minecraft.class_12075;
import net.minecraft.class_1542;
import net.minecraft.class_4587;
import net.minecraft.class_916;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Item Scale for items lying on the ground. Verified 1.21.11: class_916 = ItemEntityRenderer;
 * method_62470(ItemEntity, state, tickDelta) = extract (class_1542.method_6983 = getStack);
 * method_3996(state, matrices, queue, camera) = draw.
 */
@Mixin(class_916.class)
public abstract class DroppedItemScaleMixin {
   @Unique
   private static int turtmod$pushed = 0;

   @Inject(method = "method_62470", at = @At("TAIL"))
   private void turtmod$pickScale(class_1542 entity, class_10039 state, float tickDelta, CallbackInfo ci) {
      if (!ItemScaleFeature.isActive()) {   // module off: no lookups, just clear any old size for this state
         ItemScaleFeature.remember(state, 1f);
         return;
      }
      ItemScaleFeature.remember(state, ItemScaleFeature.droppedScale(ItemScaleFeature.id(entity.method_6983())));
   }

   @Inject(method = "method_3996", at = @At("HEAD"))
   private void turtmod$scaleHead(class_10039 state, class_4587 matrices, class_11659 queue, class_12075 camera, CallbackInfo ci) {
      float s = ItemScaleFeature.scaleFor(state);
      if (s != 1f) {
         matrices.method_22903();
         matrices.method_22905(s, s, s);
         turtmod$pushed++;
      }
   }

   @Inject(method = "method_3996", at = @At("RETURN"))
   private void turtmod$scaleTail(class_10039 state, class_4587 matrices, class_11659 queue, class_12075 camera, CallbackInfo ci) {
      if (ItemScaleFeature.scaleFor(state) != 1f && turtmod$pushed > 0) {
         matrices.method_22909();
         turtmod$pushed--;
      }
   }
}
