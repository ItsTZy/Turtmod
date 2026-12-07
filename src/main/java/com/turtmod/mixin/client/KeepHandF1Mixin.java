package com.turtmod.mixin.client;

import com.turtmod.TurtModClient;
import com.turtmod.config.TurtModConfig;
import net.minecraft.class_315;
import net.minecraft.class_757;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Screenshot Tools "F1 Keeps Your Hand": F1 hides the HUD but your hand / held item stays (for clean screenshots that
 * still show what you hold). class_757.method_3172 = render hand; it reads options.field_1842 (hudHidden), 1.21.11.
 */
@Mixin(class_757.class)
public abstract class KeepHandF1Mixin {
   @Redirect(method = "method_3172", at = @At(value = "FIELD", target = "Lnet/minecraft/class_315;field_1842:Z"), require = 0)
   private boolean turtmod$keepHand(class_315 options) {
      TurtModConfig c = TurtModClient.getConfig();
      if (c != null && c.misc.enabled && c.hud.f1KeepHand) return false;
      return options.field_1842;
   }
}
