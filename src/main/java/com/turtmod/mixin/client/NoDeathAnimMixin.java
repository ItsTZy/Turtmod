package com.turtmod.mixin.client;

import com.turtmod.TurtModClient;
import com.turtmod.config.TurtModConfig;
import net.minecraft.class_10042;
import net.minecraft.class_1309;
import net.minecraft.class_922;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Overlays "No Death Animation" (more options after Walksy's No Death Animation, own code), 1.21.11:
 * - dying mobs don't tip over: the render state's death time (class_10042.field_53449) is zeroed after
 *   class_922.method_62355 fills it;
 * - the red death flash (field_53460, vanilla: hurt OR dying the whole time) can be cut to N ticks;
 * - "Only These Mobs" (empty = every mob);
 * - the body can vanish early (client side only: the server still decides when it's really removed, so it
 *   can't stay LONGER than vanilla's 20 ticks).
 */
public final class NoDeathAnimMixin {   // holder for the two mixins below (no code of its own: mixin package)

   @Mixin(class_922.class)
   public abstract static class State {
      @Inject(method = "method_62355(Lnet/minecraft/class_1309;Lnet/minecraft/class_10042;F)V", at = @At("TAIL"), require = 0)
      private void turtmod$noDeathTilt(class_1309 entity, class_10042 state, float tickDelta, CallbackInfo ci) {
         TurtModConfig c = com.turtmod.visual.NoDeathAnim.on(entity);
         if (c == null) return;
         com.turtmod.visual.NoDeathAnim.pose(entity, state, c);
         state.field_53449 = 0f;
         state.field_53460 = entity.field_6235 > 0 && entity.field_6213 <= 0 || entity.field_6213 > 0 && entity.field_6213 <= c.visual.noDeathRedTicks;
      }
   }

   @Mixin(net.minecraft.class_897.class)
   public abstract static class Hide {
      @Inject(method = "method_3933", at = @At("HEAD"), cancellable = true, require = 0)
      private void turtmod$hideBody(net.minecraft.class_1297 entity, net.minecraft.class_4604 frustum, double x, double y, double z, CallbackInfoReturnable<Boolean> cir) {
         if (!(entity instanceof class_1309 living) || living.field_6213 <= 0) return;
         TurtModConfig c = com.turtmod.visual.NoDeathAnim.on(entity);
         if (c != null && c.visual.noDeathBodyTicks < 20 && living.field_6213 >= c.visual.noDeathBodyTicks) {
            com.turtmod.visual.NoDeathAnim.poof(living, c);
            cir.setReturnValue(false);
         }
      }
   }
}
