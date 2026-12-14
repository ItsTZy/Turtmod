package com.turtmod.mixin.client;

import com.turtmod.TurtModClient;
import com.turtmod.config.TurtModConfig;
import net.minecraft.class_1140;
import net.minecraft.class_2561;
import net.minecraft.class_310;
import net.minecraft.class_338;
import net.minecraft.class_3419;
import net.minecraft.class_4587;
import net.minecraft.class_7469;
import net.minecraft.class_757;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Small option hooks from the module-options pass (8 Dec 2026). All 1.21.11 intermediary, verified against _mcref. */
public final class MiscTweaksMixins {
   private MiscTweaksMixins() {
   }

   /** Window: lower volume while the game is tabbed out. SoundSystem.method_43222 = final volume of one sound. */
   @Mixin(class_1140.class)
   public abstract static class Volume {
      @com.llamalad7.mixinextras.injector.ModifyReturnValue(method = "method_43222", at = @At("RETURN"), require = 0)
      private float turtmod$unfocused(float v, float base, class_3419 cat) {
         return com.turtmod.utils.UtilityTweaks.unfocusedFactor() * v;
      }
   }

   /** Window: your own window title (method_24287 builds "Minecraft 1.21.11 - Multiplayer"). */
   @Mixin(class_310.class)
   public abstract static class Title {
      @com.llamalad7.mixinextras.injector.ModifyReturnValue(method = "method_24287", at = @At("RETURN"), require = 0)
      private String turtmod$title(String t) {
         TurtModConfig c = com.turtmod.utils.UtilityTweaks.activeConfig();
         if (c == null || c.misc.windowTitle == null || c.misc.windowTitle.isBlank()) return t;
         return c.misc.windowTitle.replace("{default}", t);
      }
   }

   /** Zoom: no view bobbing while zoomed (GameRenderer.method_3186 = bobView). */
   @Mixin(class_757.class)
   public abstract static class ZoomBob {
      @Inject(method = "method_3186", at = @At("HEAD"), cancellable = true, require = 0)
      private void turtmod$noBob(class_4587 m, float tick, CallbackInfo ci) {
         TurtModConfig c = com.turtmod.utils.UtilityTweaks.activeConfig();
         if (c != null && c.visual.zoomNoBob && com.turtmod.visual.ZoomFeature.isZooming()) ci.cancel();
      }
   }

   /** Chat: hide the "Saved screenshot as ..." line; keep messages a server tries to delete. */
   @Mixin(class_338.class)
   public abstract static class Chat {
      @Inject(method = "method_44811", at = @At("HEAD"), cancellable = true, require = 0)
      private void turtmod$hideScreenshot(class_2561 text, class_7469 sig, net.minecraft.class_7591 tag, CallbackInfo ci) {
         TurtModConfig c = com.turtmod.utils.UtilityTweaks.activeConfig();
         if (c != null && c.misc.hideScreenshotMessage && text != null
               && text.method_10851() instanceof net.minecraft.class_2588 tr && "screenshot.success".equals(tr.method_11022())) ci.cancel();
      }

      @Inject(method = "method_44812", at = @At("HEAD"), cancellable = true, require = 0)
      private void turtmod$noDelete(class_7469 sig, CallbackInfo ci) {
         TurtModConfig c = com.turtmod.utils.UtilityTweaks.activeConfig();
         if (c != null && c.hud.chatKeepDeleted) ci.cancel();
      }
   }
}
