package com.turtmod.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.turtmod.visual.OldAnimations;
import net.minecraft.class_1268;
import net.minecraft.class_310;
import net.minecraft.class_746;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Old Animations, client side (class_310 = Minecraft, 1.21.11): block-hit tick, swing on missed clicks, and
 * "no swing" on item use / entity interact / drop. Swings removed here still send their packet.
 */
@Mixin(class_310.class)
public abstract class OldAnimClientMixin {
   @Shadow public int field_1771;
   @Shadow public class_746 field_1724;

   @Inject(method = "method_1574", at = @At("TAIL"), require = 0)
   private void turtmod$blockHitTick(CallbackInfo ci) {
      OldAnimations.tick((class_310) (Object) this);
   }

   /** startAttack while the miss cooldown runs: vanilla does nothing; 1.7/1.8 still swung (local only). */
   @Inject(method = "method_1536", at = @At("HEAD"), require = 0)
   private void turtmod$missSwing(CallbackInfoReturnable<Boolean> cir) {
      class_746 p = this.field_1724;
      if (this.field_1771 > 0 && p != null && !p.method_7325() && !p.method_3144() && OldAnimations.missSwing()) {
         OldAnimations.localSwing(p, class_1268.field_5808);
      }
   }

   /** startUseItem: 1st swing = entity interact, 3rd = item use. Old versions didn't animate those. */
   @WrapOperation(method = "method_1583", at = @At(value = "INVOKE", target = "Lnet/minecraft/class_746;method_6104(Lnet/minecraft/class_1268;)V", ordinal = 0), require = 0)
   private void turtmod$noInteractSwing(class_746 p, class_1268 hand, Operation<Void> op) {
      if (OldAnimations.noUseSwing()) OldAnimations.packetOnlySwing(p, hand);
      else op.call(p, hand);
   }

   @WrapOperation(method = "method_1583", at = @At(value = "INVOKE", target = "Lnet/minecraft/class_746;method_6104(Lnet/minecraft/class_1268;)V", ordinal = 2), require = 0)
   private void turtmod$noUseSwing(class_746 p, class_1268 hand, Operation<Void> op) {
      if (OldAnimations.noUseSwing()) OldAnimations.packetOnlySwing(p, hand);
      else op.call(p, hand);
   }

   /** handleKeybinds: the swing after dropping with the drop key. */
   @WrapOperation(method = "method_1508", at = @At(value = "INVOKE", target = "Lnet/minecraft/class_746;method_6104(Lnet/minecraft/class_1268;)V"), require = 0)
   private void turtmod$noDropSwing(class_746 p, class_1268 hand, Operation<Void> op) {
      if (OldAnimations.noDropSwing()) OldAnimations.packetOnlySwing(p, hand);
      else op.call(p, hand);
   }

   /** Block-hit: the game throws away attack clicks while an item is in use (eating, bow, potion, blocking); swing on each. */
   @WrapOperation(method = "method_1508", at = @At(value = "INVOKE", target = "Lnet/minecraft/class_304;method_1436()Z"), require = 0)
   private boolean turtmod$blockHitClicks(net.minecraft.class_304 key, Operation<Boolean> op) {
      boolean pressed = op.call(key);
      class_310 mc = (class_310) (Object) this;
      if (pressed && key == mc.field_1690.field_1886 && mc.field_1724 != null && mc.field_1724.method_6115()) OldAnimations.blockHitClick(mc.field_1724);
      return pressed;
   }
}
