package com.turtmod.mixin.client;

import com.turtmod.TurtModClient;
import com.turtmod.config.TurtModConfig;
import net.minecraft.class_4587;
import net.minecraft.class_916;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Dropped items "Lie Flat": the item lies on the ground instead of standing up and floating.
 * class_916.method_3996 (1.21.11) lifts the item (method_46416) and turns it (method_22907) before drawing.
 */
@Mixin(class_916.class)
public abstract class ItemsFlatMixin {
   private static boolean turtmod$flat() {
      TurtModConfig c = TurtModClient.getConfig();
      return c != null && c.misc.enabled && c.visual.droppedFlat;
   }

   @Redirect(method = "method_3996", at = @At(value = "INVOKE", target = "Lnet/minecraft/class_4587;method_46416(FFF)V"), require = 0)
   private void turtmod$lift(class_4587 pose, float x, float y, float z) {
      if (turtmod$flat()) pose.method_46416(x, 0.02f, z);
      else pose.method_46416(x, y, z);
   }

   @Redirect(method = "method_3996", at = @At(value = "INVOKE", target = "Lnet/minecraft/class_4587;method_22907(Lorg/joml/Quaternionfc;)V"), require = 0)
   private void turtmod$turn(class_4587 pose, org.joml.Quaternionfc q) {
      pose.method_22907(q);   // keep its own turn so a pile doesn't line up
      if (turtmod$flat()) {
         pose.method_22907(net.minecraft.class_7833.field_40714.rotationDegrees(90f));
         pose.method_46416(0f, -0.12f, 0f);
      }
   }
}
