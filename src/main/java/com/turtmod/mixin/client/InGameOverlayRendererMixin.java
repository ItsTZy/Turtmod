package com.turtmod.mixin.client;

import com.turtmod.TurtModClient;
import com.turtmod.config.TurtModConfig;
import net.minecraft.class_1657;
import net.minecraft.class_2246;
import net.minecraft.class_2338;
import net.minecraft.class_2464;
import net.minecraft.class_2680;
import net.minecraft.class_4603;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin({class_4603.class})
public abstract class InGameOverlayRendererMixin {
   // NOTE: In 1.21.11 the carved-pumpkin blur and powder-snow frosted border render
   // through Gui (class_329) — handled by InGameHudMixin. The methods here
   // (method_23068 / method_24225) are the IN-WALL (suffocation) camera overlay only.
   // We only suppress the in-wall overlay when the player is buried in a powder-snow
   // block AND the powder-snow overlay is disabled; everything else stays vanilla.
   @Redirect(
      method = {"method_23067"},
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/class_4603;method_24225(Lnet/minecraft/class_1657;)Lnet/minecraft/class_2680;"
      ),
      require = 0
   )
   private class_2680 turtmod$filterOverlayBlockState(class_1657 player) {
      class_2680 state = method_24225(player);   // vanilla's own 8-point check (the old 1-point copy differed at block edges)
      TurtModConfig config = TurtModClient.getConfig();
      if (config != null && config.misc.enabled && (config.visual.overlaysEnabled && config.visual.disablePowderSnowOverlay)
            && state != null && state.method_27852(class_2246.field_27879)) {
         return null;
      }
      return state;
   }

   @org.spongepowered.asm.mixin.Shadow
   private static class_2680 method_24225(class_1657 player) {
      throw new AssertionError();
   }
}
