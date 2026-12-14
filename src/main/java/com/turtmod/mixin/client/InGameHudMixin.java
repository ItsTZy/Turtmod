package com.turtmod.mixin.client;

import com.turtmod.TurtModClient;
import com.turtmod.config.TurtModConfig;
import net.minecraft.class_1297;
import net.minecraft.class_2960;
import net.minecraft.class_329;
import net.minecraft.class_332;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({class_329.class})
public abstract class InGameHudMixin {
   @Inject(
      method = {"method_1746"},
      at = {@At("HEAD")},
      cancellable = true,
      require = 0
   )
   private void turtmod$hidePortal(class_332 context, float strength, CallbackInfo ci) {
      TurtModConfig config = TurtModClient.getConfig();
      if (config != null && config.misc.enabled && (config.visual.overlaysEnabled && config.visual.hidePortalOverlay)) {
         ci.cancel();
      }
   }

   // Carved-pumpkin blur AND powder-snow frosted border both render through the
   // generic camera texture-overlay (Gui.renderTextureOverlay). Filter by texture.
   @Inject(
      method = {"method_31977"},
      at = {@At("HEAD")},
      cancellable = true,
      require = 0
   )
   private void turtmod$hideTextureOverlay(class_332 context, class_2960 texture, float alpha, CallbackInfo ci) {
      TurtModConfig config = TurtModClient.getConfig();
      if (config == null || !config.misc.enabled || texture == null) {
         return;
      }
      String path = texture.method_12832();
      if ((config.visual.overlaysEnabled && config.visual.disablePumpkinBlur) && path.contains("pumpkin")) {
         ci.cancel();
      } else if ((config.visual.overlaysEnabled && config.visual.disablePowderSnowOverlay) && path.contains("powder_snow")) {
         ci.cancel();
      } else if (config.visual.overlaysEnabled) {
         // opacity sliders (Overlay Tweaks idea): redraw vanilla's full-screen blit with a lower alpha
         int pct = path.contains("pumpkin") ? config.visual.pumpkinOverlayOpacity : path.contains("powder_snow") ? config.visual.powderSnowOverlayOpacity : 100;
         if (pct < 100) {
            ci.cancel();
            int w = context.method_51421(), h = context.method_51443();
            context.method_25291(net.minecraft.class_10799.field_56883, texture, 0, 0, 0.0f, 0.0f, w, h, w, h,
               net.minecraft.class_9848.method_61317(alpha * Math.max(0, pct) / 100f));
         }
      }
   }

   // Spyglass scope overlay (Gui.method_32598 -> spyglass_scope.png)
   @Inject(
      method = {"method_32598"},
      at = {@At("HEAD")},
      cancellable = true,
      require = 0
   )
   private void turtmod$hideSpyglass(class_332 context, float scale, CallbackInfo ci) {
      TurtModConfig config = TurtModClient.getConfig();
      if (config != null && config.misc.enabled && (config.visual.overlaysEnabled && config.visual.disableSpyglassOverlay)) {
         ci.cancel();
         return;
      }
      if (config != null && config.misc.enabled && config.visual.overlaysEnabled && config.visual.spyglassOverlayOpacity < 100) {
         // vanilla's scope drawing (1.21.11 Gui.method_32598) with your opacity
         ci.cancel();
         float a = Math.max(0, config.visual.spyglassOverlayOpacity) / 100f;
         if (a <= 0.01f) return;
         int sw = context.method_51421(), sh = context.method_51443();
         float g = Math.min(sw, sh);
         float i = Math.min(sw / g, sh / g) * scale;
         int j = net.minecraft.class_3532.method_15375(g * i), k = j;
         int l = (sw - j) / 2, m = (sh - k) / 2, n = l + j, o = m + k;
         context.method_25291(net.minecraft.class_10799.field_56883, net.minecraft.class_2960.method_60656("textures/misc/spyglass_scope.png"),
            l, m, 0.0f, 0.0f, j, k, j, k, net.minecraft.class_9848.method_61317(a));
         int black = Math.round(a * 255) << 24;
         context.method_25294(0, o, sw, sh, black);
         context.method_25294(0, 0, sw, m, black);
         context.method_25294(0, m, l, o, black);
         context.method_25294(n, m, sw, o, black);
      }
   }

   // Vignette darkening at screen edges (Gui.method_1735 -> vignette.png)
   @Inject(
      method = {"method_1735"},
      at = {@At("HEAD")},
      cancellable = true,
      require = 0
   )
   private void turtmod$hideVignette(class_332 context, class_1297 entity, CallbackInfo ci) {
      TurtModConfig config = TurtModClient.getConfig();
      if (config != null && config.misc.enabled && (config.visual.overlaysEnabled && config.visual.disableVignette)) {
         ci.cancel();
      }
   }

   @ModifyArg(
      method = {"method_1760"},
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/class_329;method_37298(Lnet/minecraft/class_332;Lnet/minecraft/class_1657;IIIIFIIIZ)V"
      ),
      index = 10
   )
   private boolean turtmod$disableHeartBlink(boolean blinking) {
      TurtModConfig config = TurtModClient.getConfig();
      return config != null && config.misc.enabled && config.visual.disableHeartBlink ? false : blinking;
   }
}
