package com.turtmod.mixin.client;

import com.turtmod.TurtModClient;
import com.turtmod.config.TurtModConfig;
import net.minecraft.class_2394;
import net.minecraft.class_2398;
import net.minecraft.class_702;
import net.minecraft.class_703;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Particle Tweaks "Hit Particle Multiplier": crit, sharpness (enchanted hit) and damage-indicator particles spawn
 * N times (slightly spread). Only these hit types, so it costs nothing elsewhere. class_702.method_3056 = createParticle.
 */
@Mixin(class_702.class)
public abstract class ParticleMultiplierMixin {
   @Unique private static boolean turtmod$extra;

   @Inject(method = "method_3056", at = @At("RETURN"), require = 0)
   private void turtmod$multiply(class_2394 effect, double x, double y, double z, double vx, double vy, double vz, CallbackInfoReturnable<class_703> cir) {
      if (turtmod$extra || effect == null) return;
      Object type = effect.method_10295();
      if (type != class_2398.field_11205 && type != class_2398.field_11208 && type != class_2398.field_11209) return;
      TurtModConfig c = TurtModClient.getConfig();
      if (c == null || !c.misc.enabled || c.misc.hitParticleMultiplier <= 1) return;
      turtmod$extra = true;
      try {
         java.util.concurrent.ThreadLocalRandom r = java.util.concurrent.ThreadLocalRandom.current();
         for (int i = 1; i < Math.min(5, c.misc.hitParticleMultiplier); i++) {
            ((class_702) (Object) this).method_3056(effect, x + r.nextGaussian() * 0.15, y + r.nextGaussian() * 0.15, z + r.nextGaussian() * 0.15,
               vx * (0.8 + r.nextDouble() * 0.4), vy * (0.8 + r.nextDouble() * 0.4), vz * (0.8 + r.nextDouble() * 0.4));
         }
      } finally {
         turtmod$extra = false;
      }
   }
}
