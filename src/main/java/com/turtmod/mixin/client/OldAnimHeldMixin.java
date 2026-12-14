package com.turtmod.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.turtmod.TurtModClient;
import com.turtmod.config.TurtModConfig;
import com.turtmod.config.TurtModConfig.OldVersion;
import com.turtmod.visual.OldAnimations;
import net.minecraft.class_10444;
import net.minecraft.class_11659;
import net.minecraft.class_1268;
import net.minecraft.class_1306;
import net.minecraft.class_1799;
import net.minecraft.class_1819;
import net.minecraft.class_1839;
import net.minecraft.class_239;
import net.minecraft.class_310;
import net.minecraft.class_3532;
import net.minecraft.class_4587;
import net.minecraft.class_742;
import net.minecraft.class_746;
import net.minecraft.class_759;
import net.minecraft.class_7833;
import net.minecraft.class_804;
import net.minecraft.class_811;
import net.minecraft.class_9334;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Old Animations, first person (class_759 = ItemInHandRenderer, 1.21.11):
 * block-hit swing inside the use pose, the 1.7/1.8 sword-block pose, 1.7 flat-item positions and 1.7/1.8 equip dips.
 */
@Mixin(class_759.class)
public abstract class OldAnimHeldMixin {
   @Shadow private float field_4043;
   @Shadow private float field_4053;
   @Shadow private float field_4052;
   @Shadow private float field_4051;
   @Shadow private class_1799 field_4047;
   @Shadow private class_1799 field_4048;
   @Unique private int turtmod$slot = -1;

   @Shadow
   private void method_3224(class_4587 pose, class_1306 arm, float equip) {
      throw new AssertionError();
   }

   @Shadow
   private void method_3217(class_4587 pose, class_1306 arm, float swing) {
      throw new AssertionError();
   }

   @Shadow
   private boolean method_65910(class_1799 shown, class_1799 live) {
      throw new AssertionError();
   }

   @Shadow public abstract void method_3233(net.minecraft.class_1309 e, class_1799 stack, class_811 ctx, class_4587 pose, class_11659 queue, int light);

   // ---------------------------------------------------------------- block-hit: the 1.7 swing on top of the use pose

   @Inject(method = "method_3228", at = @At(value = "INVOKE", target = "Lnet/minecraft/class_759;method_3224(Lnet/minecraft/class_4587;Lnet/minecraft/class_1306;F)V",
      ordinal = 1, shift = At.Shift.AFTER), require = 0)
   private void turtmod$blockHitUse(class_742 p, float pt, float pitch, class_1268 hand, float swing, class_1799 stack, float equip,
                                    class_4587 pose, class_11659 queue, int light, CallbackInfo ci) {
      this.turtmod$blockHit(p, hand, swing, pose);
   }

   @Inject(method = "method_3228", at = @At(value = "INVOKE", target = "Lnet/minecraft/class_759;method_3224(Lnet/minecraft/class_4587;Lnet/minecraft/class_1306;F)V",
      ordinal = 2, shift = At.Shift.AFTER), require = 0)
   private void turtmod$blockHitEat(class_742 p, float pt, float pitch, class_1268 hand, float swing, class_1799 stack, float equip,
                                    class_4587 pose, class_11659 queue, int light, CallbackInfo ci) {
      this.turtmod$blockHit(p, hand, swing, pose);
   }

   @Unique
   private void turtmod$blockHit(class_742 p, class_1268 hand, float swing, class_4587 pose) {
      if (swing <= 0f || !OldAnimations.blockHit() || !p.method_6115() || p.method_6058() != hand) return;
      this.method_3217(pose, turtmod$arm(p, hand), swing);
   }

   @Unique
   private static class_1306 turtmod$arm(class_742 p, class_1268 hand) {
      return hand == class_1268.field_5808 ? p.method_6068() : p.method_6068().method_5928();
   }

   // ---------------------------------------------------------------- 1.7/1.8 sword-block pose

   @Inject(method = "method_3228", at = @At("HEAD"), cancellable = true, require = 0)
   private void turtmod$swordBlock(class_742 p, float pt, float pitch, class_1268 hand, float swing, class_1799 stack, float equip,
                                   class_4587 pose, class_11659 queue, int light, CallbackInfo ci) {
      if (stack.method_7960() || p.method_31550()) return;
      boolean main = hand == class_1268.field_5808;
      if (!main && stack.method_7909() instanceof class_1819 && OldAnimations.hideOffhandShield(p)) {
         ci.cancel();   // sword + shield: the shield stays out of sight all the time, not only while blocking
         return;
      }
      if (!OldAnimations.swordBlock()) return;
      boolean viaShield = main && OldAnimations.swordBlocking(p);
      if (!viaShield) {   // or an item that blocks by itself (servers that give swords blocking)
         if (!p.method_6115() || p.method_6014() <= 0 || p.method_6058() != hand) return;
         if (stack.method_7976() != class_1839.field_8949 || stack.method_7909() instanceof class_1819 || stack.method_57826(class_9334.field_49646)) return;
      }
      class_1306 arm = turtmod$arm(p, hand);
      float d = arm == class_1306.field_6183 ? 1f : -1f;
      float s = OldAnimations.blockHit() ? swing : 0f;
      float sq = class_3532.method_15374(s * s * (float) Math.PI);
      float sr = class_3532.method_15374(class_3532.method_15355(s) * (float) Math.PI);
      pose.method_22903();
      this.method_3224(pose, arm, equip);
      // the old first-person item frame: yaw 45, the swing, scale 0.4 ...
      pose.method_22907(class_7833.field_40716.rotationDegrees(d * 45f));
      pose.method_22907(class_7833.field_40716.rotationDegrees(d * sq * -20f));
      pose.method_22907(class_7833.field_40718.rotationDegrees(d * sr * -20f));
      pose.method_22907(class_7833.field_40714.rotationDegrees(sr * -80f));
      pose.method_22905(0.4f, 0.4f, 0.4f);
      // ... the old sword block ...
      pose.method_46416(d * -0.5f, 0.2f, 0f);
      pose.method_22907(class_7833.field_40716.rotationDegrees(d * 30f));
      pose.method_22907(class_7833.field_40714.rotationDegrees(-80f));
      pose.method_22907(class_7833.field_40716.rotationDegrees(d * 60f));
      // ... and back to the modern frame the item display expects
      pose.method_22905(2.5f, 2.5f, 2.5f);
      pose.method_22907(class_7833.field_40716.rotationDegrees(d * -45f));
      this.method_3233(p, stack, arm == class_1306.field_6183 ? class_811.field_4322 : class_811.field_4321, pose, queue, light);
      pose.method_22909();
      ci.cancel();
   }

   // ---------------------------------------------------------------- 1.7 flat item positions

   @WrapOperation(method = "method_3233", at = @At(value = "INVOKE", target = "Lnet/minecraft/class_10444;method_65604(Lnet/minecraft/class_4587;Lnet/minecraft/class_11659;III)V"), require = 0)
   private void turtmod$oldPositions(class_10444 state, class_4587 pose, class_11659 queue, int light, int overlay, int outline,
                                     Operation<Void> op, @Local(argsOnly = true) class_811 ctx) {
      Matrix4f m = null;
      if (ctx.method_29998() && OldAnimations.itemPositions()) {
         class_804 display = null;
         var acc = (ItemRenderStateAccess) state;
         int n = acc.turtmod$count();
         for (int i = 0; i < n; i++) {
            class_804 t = ((ItemLayerAccess) acc.turtmod$layers()[i]).turtmod$transform();
            if (display == null) display = t;
            else if (display != t) {   // layers disagree: leave it alone
               display = null;
               break;
            }
         }
         m = OldAnimations.itemPose(display, ctx.method_67675());
      }
      if (m == null) {
         op.call(state, pose, queue, light, overlay, outline);
         return;
      }
      pose.method_22903();
      pose.method_34425(m);
      op.call(state, pose, queue, light, overlay, outline);
      pose.method_22909();
   }

   // ---------------------------------------------------------------- 1.7 / 1.8 equip dips

   @Inject(method = "method_3220", at = @At("HEAD"), cancellable = true, require = 0)
   private void turtmod$oldEquip(CallbackInfo ci) {
      OldVersion ver = OldAnimations.equip();
      if (ver == OldVersion.VANILLA) return;
      TurtModConfig c = TurtModClient.getConfig();
      if (c.visual.heldItemTweaksEnabled && c.visual.heldItemNoEquipBob) return;   // "never dip" wins
      class_746 p = class_310.method_1551().field_1724;
      if (p == null) return;
      this.field_4053 = this.field_4043;
      this.field_4051 = this.field_4052;
      class_1799 main = p.method_6047(), off = p.method_6079();
      if (this.method_65910(this.field_4048, off)) this.field_4048 = off;
      int slot = p.method_31548().method_67532();
      if (this.turtmod$slot < 0) this.turtmod$slot = slot;
      class_1799 shown = this.field_4047;
      boolean keep;   // false = the hand dips to change item
      if (shown.method_7960() && main.method_7960()) keep = true;
      else if (shown.method_7960() || main.method_7960()) keep = false;
      else if (shown.method_7909() == main.method_7909() && shown.method_7919() == main.method_7919()) {
         if (ver == OldVersion.V1_7 && slot != this.turtmod$slot) keep = false;   // 1.7 dips on any slot change
         else {
            this.field_4047 = main;
            keep = true;
         }
      } else keep = false;
      if (p.method_3144()) {
         this.field_4043 = class_3532.method_15363(this.field_4043 - 0.4f, 0f, 1f);
         this.field_4052 = class_3532.method_15363(this.field_4052 - 0.4f, 0f, 1f);
      } else {
         float g = keep ? 1f : 0f;   // no attack-cooldown dip on old versions
         float h = this.field_4048 != off ? 0f : 1f;
         this.field_4043 += class_3532.method_15363(g - this.field_4043, -0.4f, 0.4f);
         this.field_4052 += class_3532.method_15363(h - this.field_4052, -0.4f, 0.4f);
      }
      if (this.field_4043 < 0.1f) {
         this.field_4047 = main;
         this.turtmod$slot = slot;
      }
      if (this.field_4052 < 0.1f) this.field_4048 = off;
      ci.cancel();
   }

   /** Old versions only re-equip on use for creative block placing. */
   @Inject(method = "method_3215", at = @At("HEAD"), cancellable = true, require = 0)
   private void turtmod$noUseDip(class_1268 hand, CallbackInfo ci) {
      if (OldAnimations.previewDip || OldAnimations.equip() == OldVersion.VANILLA) return;
      class_310 mc = class_310.method_1551();
      boolean creativePlace = mc.field_1724 != null && mc.field_1724.method_56992()
         && mc.field_1765 != null && mc.field_1765.method_17783() == class_239.class_240.field_1332;
      if (!creativePlace) ci.cancel();
   }
}
