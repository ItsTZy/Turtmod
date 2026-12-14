package com.turtmod.mixin.client;

import com.turtmod.TurtModClient;
import com.turtmod.config.TurtModConfig;
import com.turtmod.visual.ZoomFeature;
import net.minecraft.class_329;
import net.minecraft.class_332;
import net.minecraft.class_9779;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Zoom: optionally hide the whole HUD while zoomed in. class_329.method_1753 = Gui.render (verified 1.21.11). */
@Mixin(class_329.class)
public abstract class ZoomHideHudMixin {
   @Inject(method = "method_1753", at = @At("HEAD"), cancellable = true)
   private void turtmod$hideHudWhileZoomed(class_332 ctx, class_9779 tick, CallbackInfo ci) {
      TurtModConfig c = TurtModClient.getConfig();
      if (c != null && c.misc.enabled && c.visual.zoomHideHud && ZoomFeature.isZooming()) {
         ci.cancel();
      }
   }

   /** Zoom: hide only the crosshair while zoomed (class_329.method_1736 = renderCrosshair). */
   @Inject(method = "method_1736", at = @At("HEAD"), cancellable = true, require = 0)
   private void turtmod$hideCrosshairWhileZoomed(class_332 ctx, class_9779 tick, CallbackInfo ci) {
      TurtModConfig c = TurtModClient.getConfig();
      if (c != null && c.misc.enabled && c.visual.zoomHideCrosshair && ZoomFeature.isZooming()) ci.cancel();
   }
}
