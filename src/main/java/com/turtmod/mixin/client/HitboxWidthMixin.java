package com.turtmod.mixin.client;

import com.turtmod.TurtModClient;
import com.turtmod.config.TurtModConfig;
import net.minecraft.class_12155;
import net.minecraft.class_12179;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Hitboxes: line width. Vanilla builds each hitbox style with class_12179.method_75535(color) = fixed 2.5px;
 *  we swap it for method_75536(color, width) (verified 1.21.11, class_12155.method_75432). */
@Mixin(class_12155.class)
public abstract class HitboxWidthMixin {
   @Redirect(method = "method_75432", at = @At(value = "INVOKE", target = "Lnet/minecraft/class_12179;method_75535(I)Lnet/minecraft/class_12179;"), require = 0)
   private class_12179 turtmod$hitboxWidth(int color) {
      TurtModConfig cfg = TurtModClient.getConfig();
      if (cfg != null && cfg.misc.enabled && cfg.hud.customHitboxes) {
         return class_12179.method_75536(color, Math.max(0.5F, Math.min(8.0F, cfg.hud.hitboxLineWidth / 10.0F)));
      }
      return class_12179.method_75535(color);
   }
}
