package com.turtmod.mixin.client;

import com.turtmod.ui.MenuBackground;
import net.minecraft.class_332;
import net.minecraft.class_437;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Custom menu background: replaces the panorama (class_437.method_57728 = renderPanorama, used by the title
 * screen and every menu without a world; verified 1.21.11) with the user's own image.
 */
@Mixin(class_437.class)
public abstract class MenuBackgroundMixin {
   @Inject(method = "method_57728", at = @At("HEAD"), cancellable = true)
   private void turtmod$customBackground(class_332 ctx, float delta, CallbackInfo ci) {
      class_437 self = (class_437) (Object) this;
      if ((self instanceof net.minecraft.class_424 || self instanceof net.minecraft.class_419)
         && com.turtmod.ui.JoinScreenArt.leavingBackground(ctx, self.field_22789, self.field_22790)) {
         ci.cancel();
         return;
      }
      if ((self instanceof net.minecraft.class_412 || self instanceof net.minecraft.class_3928)
         && com.turtmod.ui.JoinScreenArt.background(ctx, self.field_22789, self.field_22790)) {   // round 12 join screen
         ci.cancel();
         return;
      }
      if (MenuBackground.render(ctx, self.field_22789, self.field_22790)) {
         ci.cancel();
      }
   }

   /** After the background (blur + darkening), before the widgets: Add Server / Direct Connect / Edit World get a TurtMod panel. */
   @Inject(method = "method_25420", at = @At("TAIL"), require = 0)
   private void turtmod$vanillaFrame(class_332 ctx, int mx, int my, float delta, CallbackInfo ci) {
      com.turtmod.ui.VanillaFrame.draw(ctx, (class_437) (Object) this);
   }
}
