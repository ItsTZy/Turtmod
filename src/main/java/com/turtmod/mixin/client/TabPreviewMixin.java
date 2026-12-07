package com.turtmod.mixin.client;

import com.turtmod.ui.menu.RealPreviews;
import java.util.List;
import java.util.UUID;
import net.minecraft.class_1657;
import net.minecraft.class_2535;
import net.minecraft.class_355;
import net.minecraft.class_634;
import net.minecraft.class_638;
import net.minecraft.class_640;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Lets vanilla's real tab list (class_355.method_1919) draw sample players for the menu preview, also in the
 * main menu where there is no world or connection: entries come from RealPreviews.TAB while it is set.
 */
@Mixin(class_355.class)
public abstract class TabPreviewMixin {
   @Inject(method = "method_48213", at = @At("HEAD"), cancellable = true, require = 0)
   private void turtmod$previewEntries(CallbackInfoReturnable<List<class_640>> cir) {
      if (RealPreviews.TAB != null) cir.setReturnValue(RealPreviews.TAB);
   }

   @Redirect(method = "method_1919", at = @At(value = "INVOKE", target = "Lnet/minecraft/class_638;method_18470(Ljava/util/UUID;)Lnet/minecraft/class_1657;"), require = 0)
   private class_1657 turtmod$safePlayer(class_638 world, UUID id) {
      return world == null ? null : world.method_18470(id);
   }

   @Redirect(method = "method_1919", at = @At(value = "INVOKE", target = "Lnet/minecraft/class_634;method_48296()Lnet/minecraft/class_2535;"), require = 0)
   private class_2535 turtmod$safeConnection(class_634 handler) {
      return handler == null ? null : handler.method_48296();
   }
}
