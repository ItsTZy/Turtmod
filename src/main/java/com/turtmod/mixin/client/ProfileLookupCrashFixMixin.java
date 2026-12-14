package com.turtmod.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.class_11784;
import net.minecraft.class_634;
import net.minecraft.class_640;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Crash fix (vanilla race, 1.21.11): player heads in chat that name a player are resolved on a background thread,
 * which reads the tab list (a plain HashMap) while the game thread changes it -> ConcurrentModificationException
 * kills the game. Chat search redraws every line at once, so it hit this often. Retry a few times, then fall back
 * to "not in the tab list" (the head is then looked up the normal way) instead of crashing.
 * class_11784.method_73289 = the client's name -> profile resolver; class_634.method_73471 = tab-list entry by name.
 */
@Mixin(class_11784.class)
public abstract class ProfileLookupCrashFixMixin {
   @WrapOperation(method = "method_73289", at = @At(value = "INVOKE", target = "Lnet/minecraft/class_634;method_73471(Ljava/lang/String;)Lnet/minecraft/class_640;"), require = 0)
   private class_640 turtmod$safeLookup(class_634 net, String name, Operation<class_640> op) {
      for (int i = 0; i < 4; i++) {
         try {
            return op.call(net, name);
         } catch (java.util.ConcurrentModificationException e) {
            Thread.onSpinWait();
         }
      }
      return null;
   }
}
