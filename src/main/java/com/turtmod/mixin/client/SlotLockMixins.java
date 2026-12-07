package com.turtmod.mixin.client;

import com.turtmod.visual.SlotLock;
import net.minecraft.class_11908;
import net.minecraft.class_1657;
import net.minecraft.class_1735;
import net.minecraft.class_1799;
import net.minecraft.class_310;
import net.minecraft.class_329;
import net.minecraft.class_332;
import net.minecraft.class_465;
import net.minecraft.class_9779;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Slot Lock hooks outside the container click path (1.21.11, verified in the decompiled source). */
public final class SlotLockMixins {
   private SlotLockMixins() {
   }

   /** F (swap hands) in game: swallow the press when the held slot or the offhand is locked.
    *  class_310.method_1508 = handleInputEvents (the swap-hands loop reads field_1831). */
   @Mixin(class_310.class)
   public abstract static class SwapHands {
      @Inject(method = "method_1508", at = @At("HEAD"), require = 0)
      private void turtmod$lockedSwap(CallbackInfo ci) {
         class_310 mc = (class_310) (Object) this;
         if (mc.field_1724 == null || SlotLock.active() == null) return;
         if (SlotLock.isLocked(mc.field_1724.method_31548().method_67532()) || SlotLock.isLocked(40)) {
            while (mc.field_1690.field_1831.method_1436()) {
               // consumed: no swap packet is sent
            }
         }
      }
   }

   /** Padlock on locked hotbar / offhand slots during play. class_329.method_1762 = draw one hotbar item;
    *  its last argument counts 1..9 for the hotbar, then 10 for the offhand. */
   @Mixin(class_329.class)
   public abstract static class HotbarIcon {
      @Inject(method = "method_1762", at = @At("TAIL"), require = 0)
      private void turtmod$hotbarLock(class_332 ctx, int x, int y, class_9779 tick, class_1657 player, class_1799 stack, int seed, CallbackInfo ci) {
         com.turtmod.config.TurtModConfig c = SlotLock.active();
         if (c == null || !c.hud.slotLockHotbarIcon) return;
         int idx = seed >= 1 && seed <= 9 ? seed - 1 : seed == 10 ? 40 : -1;
         if (SlotLock.isLocked(idx)) SlotLock.drawLock(ctx, x, y);
      }
   }

   /** The lock key while hovering a slot in any container (screens swallow normal key bindings). */
   @Mixin(class_465.class)
   public abstract static class LockKey {
      @Shadow protected class_1735 field_2787;

      @Inject(method = "method_25404", at = @At("HEAD"), cancellable = true, require = 0)
      private void turtmod$lockKey(class_11908 input, CallbackInfoReturnable<Boolean> cir) {
         if (SlotLock.active() == null || field_2787 == null) return;
         net.minecraft.class_304 key = com.turtmod.TurtModClient.getSlotLockKey();
         if (key != null && !key.method_1415() && key.method_1417(input) && SlotLock.invIndex(field_2787) >= 0) {
            SlotLock.toggleLock(SlotLock.invIndex(field_2787));
            cir.setReturnValue(true);
         }
      }
   }
}
