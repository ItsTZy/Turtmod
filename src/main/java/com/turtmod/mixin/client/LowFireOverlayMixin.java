package com.turtmod.mixin.client;

import com.turtmod.TurtModClient;
import com.turtmod.config.TurtModConfig;
import net.minecraft.class_4603;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({class_4603.class})
public abstract class LowFireOverlayMixin {
   @Inject(
      method = {"method_23070"},
      at = {@At("HEAD")},
      cancellable = true,
      require = 0
   )
   private static void turtmod$cancelFireOverlay(CallbackInfo ci) {
      TurtModConfig config = TurtModClient.getConfig();
      // Only fully hide fire when the explicit "Hide Fire Completely" option is on.
      if (config != null && config.misc.enabled && config.visual.hideFireOverlay) {
         ci.cancel();
      }

   }

   @ModifyArg(
      method = {"method_23070"},
      at = @At(
   value = "INVOKE",
   target = "Lnet/minecraft/class_4587;method_46416(FFF)V"
),
      index = 1,
      require = 0
   )
   private static float turtmod$offsetFireY(float originalY) {
      TurtModConfig config = TurtModClient.getConfig();
      // Lower/raise the fire only when the Low Fire module is enabled.
      if (turtmod$lowFireActive(config)) {
         float dy = (float)config.visual.fireYOffset / 100.0F;
         return originalY + dy;
      } else {
         return originalY;
      }
   }

   /** "Fire Spread %": how far the two flames sit to the sides (vanilla translate x = +-0.24). 100 = vanilla. */
   @ModifyArg(method = {"method_23070"}, at = @At(value = "INVOKE", target = "Lnet/minecraft/class_4587;method_46416(FFF)V"), index = 0, require = 0)
   private static float turtmod$fireSpread(float originalX) {
      TurtModConfig config = TurtModClient.getConfig();
      if (turtmod$lowFireActive(config) && config.visual.fireSpreadPercent != 100) return originalX * Math.max(0, config.visual.fireSpreadPercent) / 100f;
      return originalX;
   }

   @org.spongepowered.asm.mixin.Unique
   private static boolean turtmod$lowFireActive(TurtModConfig config) {
      if (config == null || !config.misc.enabled || !config.visual.disableFireOverlay) return false;
      if (!config.visual.fireOnlyWithFireRes) return true;
      net.minecraft.class_746 p = net.minecraft.class_310.method_1551().field_1724;
      return p != null && p.method_6059(net.minecraft.class_1294.field_5918);
   }

   @ModifyArg(
      method = {"method_23070"},
      at = @At(value = "INVOKE", target = "Lnet/minecraft/class_4588;method_22915(FFFF)Lnet/minecraft/class_4588;"),
      index = 3,
      require = 0
   )
   private static float turtmod$fireOpacity(float alpha) {
      TurtModConfig config = TurtModClient.getConfig();
      return turtmod$lowFireActive(config) ? Math.max(0, Math.min(100, config.visual.fireOpacity)) / 100.0F : alpha;
   }
}
