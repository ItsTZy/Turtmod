package com.turtmod.mixin.client;

import com.turtmod.hud.BowBoostTrainer;
import net.minecraft.class_1657;
import net.minecraft.class_2604;
import net.minecraft.class_2743;
import net.minecraft.class_310;
import net.minecraft.class_634;
import net.minecraft.class_636;
import net.minecraft.class_8143;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Bow Boost Trainer listeners (read-only: nothing is cancelled or changed). Verified in the 1.21.11 decompile:
 * class_636.method_2897 = stopUsingItem (sends the release), class_634.method_11112 = entity spawn,
 * method_49034 = damage event, method_11132 = entity velocity. The packet hooks run after class_2600.method_11074
 * (the "move to the game thread" step), so they fire once, on the game thread.
 */
public final class BowBoostMixins {
   private BowBoostMixins() {
   }

   @Mixin(class_636.class)
   public abstract static class Release {
      @Inject(method = "method_2897", at = @At("HEAD"), require = 0)
      private void turtmod$bowRelease(class_1657 player, CallbackInfo ci) {
         BowBoostTrainer.onRelease(class_310.method_1551());
      }
   }

   @Mixin(class_634.class)
   public abstract static class Packets {
      private static final String MAIN = "Lnet/minecraft/class_2600;method_11074(Lnet/minecraft/class_2596;Lnet/minecraft/class_2547;Lnet/minecraft/class_11980;)V";

      @Inject(method = "method_11112", at = @At(value = "INVOKE", target = MAIN, shift = At.Shift.AFTER), require = 0)
      private void turtmod$bowSpawn(class_2604 pkt, CallbackInfo ci) {
         BowBoostTrainer.onSpawn(class_310.method_1551(), pkt);
      }

      @Inject(method = "method_49034", at = @At(value = "INVOKE", target = MAIN, shift = At.Shift.AFTER), require = 0)
      private void turtmod$bowDamage(class_8143 pkt, CallbackInfo ci) {
         BowBoostTrainer.onDamage(class_310.method_1551(), pkt);
      }

      @Inject(method = "method_11132", at = @At(value = "INVOKE", target = MAIN, shift = At.Shift.AFTER), require = 0)
      private void turtmod$bowVelocity(class_2743 pkt, CallbackInfo ci) {
         BowBoostTrainer.onVelocity(class_310.method_1551(), pkt);
      }
   }
}
