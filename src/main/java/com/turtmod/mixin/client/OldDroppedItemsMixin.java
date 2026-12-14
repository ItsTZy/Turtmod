package com.turtmod.mixin.client;

import com.turtmod.visual.OldAnimations;
import net.minecraft.class_10039;
import net.minecraft.class_11659;
import net.minecraft.class_12075;
import net.minecraft.class_1542;
import net.minecraft.class_310;
import net.minecraft.class_4587;
import net.minecraft.class_7833;
import net.minecraft.class_804;
import net.minecraft.class_916;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Old Animations "2D Dropped Items": flat items on the ground are drawn like 1.7 did, as a flat picture that always
 * faces you instead of a spinning 3D model. Blocks stay 3D. class_916.method_3996 = ItemEntityRenderer.submit (1.21.11):
 * it turns the item by the spin angle, then draws it with method_72986. We undo the spin there and face the camera.
 */
@Mixin(class_916.class)
public abstract class OldDroppedItemsMixin {
   @Inject(method = "method_3996", at = @At(value = "INVOKE", target = "Lnet/minecraft/class_916;method_72986(Lnet/minecraft/class_4587;Lnet/minecraft/class_11659;ILnet/minecraft/class_10428;Lnet/minecraft/class_5819;Lnet/minecraft/class_238;)V"), require = 0)
   private void turtmod$flat2d(class_10039 state, class_4587 pose, class_11659 queue, class_12075 camera, CallbackInfo ci) {
      if (!OldAnimations.flatDrops()) return;
      var acc = (ItemRenderStateAccess) state.field_55310;
      if (acc.turtmod$count() <= 0) return;
      class_804 ground = ((ItemLayerAccess) acc.turtmod$layers()[0]).turtmod$transform();
      if (!OldAnimations.flatGroundDisplay(ground)) return;
      // undo exactly the turn that was applied (Item Scale "No Spin" swaps it for the fixed offset)
      var c = com.turtmod.utils.Cfg.on();
      float spin = c != null && c.visual.itemScaleEnabled && c.visual.droppedNoSpin ? state.field_53435
         : class_1542.method_27314(state.field_53328, state.field_53435);
      pose.method_22907(class_7833.field_40716.rotation(-spin));
      float camYaw = class_310.method_1551().field_1773.method_19418().method_19330();
      pose.method_22907(class_7833.field_40716.rotationDegrees(180f - camYaw));
      pose.method_22905(1f, 1f, 0.05f);
   }
}
