package com.turtmod.mixin.client;

import com.turtmod.TurtModClient;
import com.turtmod.config.TurtModConfig;
import com.turtmod.event.OverlayReloadListener;
import com.turtmod.utils.TurtLogger;
import com.turtmod.visual.HitColorConfig;
import net.minecraft.class_1011;
import net.minecraft.class_1043;
import net.minecraft.class_4608;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({class_4608.class})
public abstract class HitColorMixin implements OverlayReloadListener {
   @Shadow @Final
   private class_1043 field_21013;
   @Unique
   private static class_4608 turtmod$instance;
   @Unique
   private HitColorConfig hitColorConfig;
   @Unique
   private boolean turtmod$registered = false;

   @Inject(method = {"<init>"}, at = {@At("TAIL")}, require = 0)
   private void turtmod$initOverlay(CallbackInfo ci) {
      turtmod$instance = (class_4608)(Object)this;
      this.turtmod$ensureRegistered();
      this.turtmod$reloadOverlay();
   }

   public void turtmod$onOverlayReload() {
      this.turtmod$ensureRegistered();
      this.turtmod$reloadOverlay();
   }

   @Unique
   private void turtmod$ensureRegistered() {
      if (this.turtmod$registered) return;
      TurtModConfig config = TurtModClient.getConfig();
      if (config != null) {
         this.hitColorConfig = config.visual.hitColor;
         OverlayReloadListener.register(this);
         this.turtmod$registered = true;
      }
   }

   @Unique
   private static int turtmod$getColorInt(int red, int green, int blue, int alpha) {
      alpha = 255 - alpha;
      return alpha << 24 | blue << 16 | green << 8 | red;
   }

   @Unique
   private void turtmod$reloadOverlay() {
      if (this.hitColorConfig == null) {
         TurtModConfig config = TurtModClient.getConfig();
         if (config == null) return;
         this.hitColorConfig = config.visual.hitColor;
      }

      // Respect the feature's own on/off switch: when Hit Color is disabled, leave the shared overlay
      // texture as vanilla so nothing else that samples it (e.g. the TNT/minecart white flash) is touched.
      class_1011 nativeImage = this.field_21013 != null ? this.field_21013.method_4525() : null;
      TurtModConfig master = TurtModClient.getConfig();
      boolean active = this.hitColorConfig.enabled && master != null && master.misc.enabled;
      if (!active) {
         // Put vanilla's red hurt overlay back (values verified from the 1.21.11 class_4608 constructor).
         if (nativeImage != null) {
            for (int i = 0; i < 8; ++i) {
               for (int j = 0; j < 16; ++j) {
                  nativeImage.method_61941(j, i, -1291911168);
               }
            }
            this.field_21013.method_4524();
         }
         return;
      }

      if (nativeImage == null) {
         TurtLogger.info("[turtmod] HitColor reload skipped: nativeImage=null (texture=" + (this.field_21013 != null) + ")");
         return;
      }

      int color = this.hitColorConfig.getTintColor();
      int alpha = color >> 24 & 255;
      int red = color >> 16 & 255;
      int green = color >> 8 & 255;
      int blue = color & 255;

      for (int i = 0; i < 8; ++i) {
         for (int j = 0; j < 16; ++j) {
            nativeImage.method_4305(j, i, turtmod$getColorInt(red, green, blue, alpha));
         }
      }
      this.field_21013.method_4524();
   }
}
