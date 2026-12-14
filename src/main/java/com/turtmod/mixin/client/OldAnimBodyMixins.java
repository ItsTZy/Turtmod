package com.turtmod.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.turtmod.config.TurtModConfig.OldVersion;
import com.turtmod.visual.OldAnimations;
import net.minecraft.class_1309;
import net.minecraft.class_1657;
import net.minecraft.class_3532;
import net.minecraft.class_4587;
import net.minecraft.class_572;
import net.minecraft.class_630;
import net.minecraft.class_746;
import net.minecraft.class_757;
import net.minecraft.class_7833;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Old Animations part 2: bodies, heads, blocking arms and camera tilts (1.21.11 intermediary). All client-side visuals. */
public final class OldAnimBodyMixins {
   private OldAnimBodyMixins() {
   }

   /** class_1309 = LivingEntity: body turning while walking (method_5773 tick, method_6031 tickHeadTurn), head lerp. */
   @Mixin(class_1309.class)
   public abstract static class Living {
      @Shadow public float field_6283;
      @Shadow public float field_6241;

      /** Before 1.12 walking backwards didn't flip the body: it turned toward the way you move. */
      @WrapOperation(method = "method_5773", at = @At(value = "INVOKE", target = "Lnet/minecraft/class_3532;method_15379(F)F"), require = 0)
      private float turtmod$noBackwardsFlip(float f, Operation<Float> op) {
         if ((Object) this instanceof class_1657 && OldAnimations.backwardsWalk()) return 0f;
         return op.call(f);
      }

      /** The old body turn: follow the movement, but never more than 75 degrees from where the head looks. */
      @Inject(method = "method_6031", at = @At("HEAD"), cancellable = true, require = 0)
      private void turtmod$oldHeadTurn(float target, CallbackInfo ci) {
         if (!((Object) this instanceof class_1657 pl) || !OldAnimations.backwardsWalk()) return;
         this.field_6283 += class_3532.method_15393(target - this.field_6283) * 0.3f;
         float h = class_3532.method_15393(pl.method_36454() - this.field_6283);
         h = class_3532.method_15363(h, -75f, 75f);
         this.field_6283 = pl.method_36454() - h;
         if (h * h > 2500f) this.field_6283 += h * 0.2f;
         ci.cancel();
      }

      /** 1.7: other players' heads jumped straight to each update instead of gliding. */
      @Inject(method = "method_52539", at = @At("HEAD"), cancellable = true, require = 0)
      private void turtmod$headSnap(int steps, double target, CallbackInfo ci) {
         if ((Object) this instanceof class_1657 && !((Object) this instanceof class_746) && OldAnimations.headSnap()) {
            this.field_6241 = (float) target;
            ci.cancel();
         }
      }
   }

   /** class_1657 = Player: since 1.20.2 the head can only turn 15 degrees from the body while blocking. */
   @Mixin(class_1657.class)
   public abstract static class Player {
      @Inject(method = "method_53964", at = @At("HEAD"), cancellable = true, require = 0)
      private void turtmod$uncapBlockingHead(CallbackInfoReturnable<Float> cir) {
         if (OldAnimations.blockingHead()) cir.setReturnValue(50f);
      }
   }

   /** class_572 = HumanoidModel, method_54131 = the blocking arm pose. Old versions didn't follow the head. */
   @Mixin(class_572.class)
   public abstract static class Model {
      @Inject(method = "method_54131", at = @At("HEAD"), cancellable = true, require = 0)
      private void turtmod$oldBlockingArm(class_630 arm, boolean right, CallbackInfo ci) {
         OldVersion v = OldAnimations.blockingArm();
         if (v == OldVersion.VANILLA) return;
         arm.field_3654 = arm.field_3654 * 0.5f - 0.9424779f;
         arm.field_3675 = v == OldVersion.V1_8 ? (right ? -30f : 30f) * ((float) Math.PI / 180f) : 0f;
         ci.cancel();
      }
   }

   /** class_757 = GameRenderer: hurt tilt timing (method_3198) and the falling view tilt in view bobbing (method_3186). */
   @Mixin(class_757.class)
   public abstract static class Camera {
      @ModifyExpressionValue(method = "method_3198", at = @At(value = "FIELD", target = "Lnet/minecraft/class_1309;field_6235:I"), require = 0)
      private int turtmod$oldHurtTiltTime(int hurtTime) {
         return OldAnimations.hurtTilt() ? Math.max(hurtTime - 1, 0) : hurtTime;
      }

      @Inject(method = "method_3186", at = @At("TAIL"), require = 0)
      private void turtmod$fallTilt(class_4587 pose, float pt, CallbackInfo ci) {
         float t = OldAnimations.fallTilt(pt);
         if (t != 0f) pose.method_22907(class_7833.field_40714.rotationDegrees(t));
      }
   }
}
