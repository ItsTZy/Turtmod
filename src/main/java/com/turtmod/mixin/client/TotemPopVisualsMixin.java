package com.turtmod.mixin.client;

import com.turtmod.TurtModClient;
import com.turtmod.config.TurtModConfig;
import net.minecraft.class_1297;
import net.minecraft.class_1799;
import net.minecraft.class_2394;
import net.minecraft.class_634;
import net.minecraft.class_702;
import net.minecraft.class_757;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Totem Tweaks (like Totem Tweaks / Totem Plus): totem pop particle amount and hiding the big pop animation.
 * Both happen in class_634.method_11148 (entity status 35): addEmitter(entity, TOTEM_OF_UNDYING, 30) and
 * GameRenderer.showFloatingItem(stack) (1.21.11).
 */
@Mixin(class_634.class)
public abstract class TotemPopVisualsMixin {
   private static TurtModConfig turtmod$cfg() {
      TurtModConfig c = TurtModClient.getConfig();
      return c != null && c.misc.enabled && c.visual.totemPopTweaks ? c : null;
   }

   @Redirect(method = "method_11148", at = @At(value = "INVOKE", target = "Lnet/minecraft/class_702;method_3051(Lnet/minecraft/class_1297;Lnet/minecraft/class_2394;I)V"), require = 0)
   private void turtmod$popParticles(class_702 pm, class_1297 entity, class_2394 type, int count) {
      TurtModConfig c = turtmod$cfg();
      if (c != null) count = Math.round(count * Math.max(0, Math.min(100, c.visual.totemPopParticlesPercent)) / 100f);
      if (count > 0) pm.method_3051(entity, type, count);
   }

   @Redirect(method = "method_11148", at = @At(value = "INVOKE", target = "Lnet/minecraft/class_757;method_3189(Lnet/minecraft/class_1799;)V"), require = 0)
   private void turtmod$popAnimation(class_757 renderer, class_1799 stack) {
      TurtModConfig c = turtmod$cfg();
      if (c != null && c.visual.totemPopHideAnimation) return;
      renderer.method_3189(stack);
   }
}
