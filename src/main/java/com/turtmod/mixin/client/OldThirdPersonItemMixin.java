package com.turtmod.mixin.client;

import com.turtmod.visual.OldAnimations;
import net.minecraft.class_10426;
import net.minecraft.class_10444;
import net.minecraft.class_11659;
import net.minecraft.class_1306;
import net.minecraft.class_1799;
import net.minecraft.class_1819;
import net.minecraft.class_4587;
import net.minecraft.class_572;
import net.minecraft.class_804;
import net.minecraft.class_989;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Old Animations "1.7 Third-Person Items": swords, tools, rods and flat items in other players' hands sit at the 1.7
 * angles. class_989.method_4192 = ItemInHandLayer.submitArmWithItem (1.21.11); we add our pose right after its hand
 * frame (the only translate in the method). Blocks, bows, shields and resource-pack models keep the modern pose.
 */
@Mixin(class_989.class)
public abstract class OldThirdPersonItemMixin {
   @Inject(method = "method_4192", at = @At(value = "INVOKE", target = "Lnet/minecraft/class_4587;method_46416(FFF)V", shift = At.Shift.AFTER), require = 0)
   private void turtmod$old3p(class_10426 state, class_10444 item, class_1799 stack, class_1306 arm, class_4587 pose, class_11659 queue, int light, CallbackInfo ci) {
      if (!OldAnimations.itemPositions3P() || item.method_65606()) return;
      var acc = (ItemRenderStateAccess) item;
      if (acc.turtmod$count() <= 0) return;
      class_804 display = ((ItemLayerAccess) acc.turtmod$layers()[0]).turtmod$transform();
      boolean left = arm == class_1306.field_6182;
      class_572.class_573 armPose = left ? state.field_55306 : state.field_55304;
      boolean blocking = armPose == class_572.class_573.field_3406 && !(stack.method_7909() instanceof class_1819);
      Matrix4f m = OldAnimations.thirdPersonPose(display, left, blocking);
      if (m != null) pose.method_34425(m);
   }
}
