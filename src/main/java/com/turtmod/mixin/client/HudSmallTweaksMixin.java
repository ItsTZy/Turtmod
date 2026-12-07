package com.turtmod.mixin.client;

import com.turtmod.TurtModClient;
import com.turtmod.config.TurtModConfig;
import net.minecraft.class_310;
import net.minecraft.class_329;
import net.minecraft.class_332;
import net.minecraft.class_9779;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Small vanilla HUD tweaks (class_329, 1.21.11): hide the crosshair while a menu is open (method_1736 = crosshair)
 * and a smooth sliding hotbar selection (method_1759 = hotbar; its 2nd method_52706 draws hud/hotbar_selection, arg 2 = x).
 */
@Mixin(class_329.class)
public abstract class HudSmallTweaksMixin {
   @Unique private static float turtmod$selX = Float.NaN;
   @Unique private static long turtmod$last;

   @Inject(method = "method_1736", at = @At("HEAD"), cancellable = true, require = 0)
   private void turtmod$crosshairInMenus(class_332 ctx, class_9779 tick, CallbackInfo ci) {
      TurtModConfig c = TurtModClient.getConfig();
      if (c != null && c.misc.enabled && c.visual.hideCrosshairInMenus && class_310.method_1551().field_1755 != null) ci.cancel();
   }

   @ModifyArg(method = "method_1759", at = @At(value = "INVOKE", target = "Lnet/minecraft/class_332;method_52706(Lcom/mojang/blaze3d/pipeline/RenderPipeline;Lnet/minecraft/class_2960;IIII)V", ordinal = 1), index = 2, require = 0)
   private int turtmod$slide(int x) {
      TurtModConfig c = TurtModClient.getConfig();
      long now = System.nanoTime();
      float dt = Math.min(0.1f, (now - turtmod$last) / 1e9f);
      turtmod$last = now;
      if (c == null || !c.misc.enabled || !c.visual.smoothHotbar || com.turtmod.ui.Motion.reduced() || Float.isNaN(turtmod$selX) || Math.abs(turtmod$selX - x) > 200) {
         turtmod$selX = x;
         return x;
      }
      turtmod$selX += (x - turtmod$selX) * Math.min(1f, dt * 22f);
      if (Math.abs(turtmod$selX - x) < 0.5f) turtmod$selX = x;
      return Math.round(turtmod$selX);
   }
}
