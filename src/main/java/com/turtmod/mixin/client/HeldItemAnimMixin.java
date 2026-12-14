package com.turtmod.mixin.client;

import com.turtmod.TurtModClient;
import com.turtmod.config.TurtModConfig;
import net.minecraft.class_759;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Held Item "No Re-Equip Bob": hand items never dip down when they change or get used. class_759.method_3220 = updateHeldItems (1.21.11). */
@Mixin(class_759.class)
public abstract class HeldItemAnimMixin {
   @Shadow private float field_4043;
   @Shadow private float field_4053;
   @Shadow private float field_4052;
   @Shadow private float field_4051;

   @Inject(method = "method_3220", at = @At("TAIL"))
   private void turtmod$noEquipBob(CallbackInfo ci) {
      TurtModConfig c = TurtModClient.getConfig();
      if (c == null || !c.misc.enabled || !c.visual.heldItemTweaksEnabled || !c.visual.heldItemNoEquipBob) return;
      this.field_4043 = 1f;
      this.field_4053 = 1f;
      this.field_4052 = 1f;
      this.field_4051 = 1f;
   }

   /** "No Hand Sway": the hand lag when you turn (1.21.11 method_22976, first two Axis.rotationDegrees calls). */
   @org.spongepowered.asm.mixin.injection.ModifyArg(method = "method_22976", at = @At(value = "INVOKE",
      target = "Lnet/minecraft/class_7833;rotationDegrees(F)Lorg/joml/Quaternionf;", ordinal = 0), index = 0, require = 0)
   private float turtmod$noSwayYaw(float deg) {
      return turtmod$sway() ? 0f : deg;
   }

   @org.spongepowered.asm.mixin.injection.ModifyArg(method = "method_22976", at = @At(value = "INVOKE",
      target = "Lnet/minecraft/class_7833;rotationDegrees(F)Lorg/joml/Quaternionf;", ordinal = 1), index = 0, require = 0)
   private float turtmod$noSwayPitch(float deg) {
      return turtmod$sway() ? 0f : deg;
   }

   @org.spongepowered.asm.mixin.Unique
   private static boolean turtmod$sway() {
      TurtModConfig c = TurtModClient.getConfig();
      return c != null && c.misc.enabled && c.visual.overlaysEnabled && c.visual.noHandSway;
   }
}
