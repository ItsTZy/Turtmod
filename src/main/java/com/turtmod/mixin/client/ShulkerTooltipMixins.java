package com.turtmod.mixin.client;

import com.turtmod.visual.ShulkerTooltips;
import java.util.Optional;
import java.util.function.Consumer;
import net.minecraft.class_1792;
import net.minecraft.class_1799;
import net.minecraft.class_1836;
import net.minecraft.class_2561;
import net.minecraft.class_5632;
import net.minecraft.class_9288;
import net.minecraft.class_9473;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Shulker Tooltips hooks (1.21.11). */
public final class ShulkerTooltipMixins {
   private ShulkerTooltipMixins() {
   }

   /** ItemStack.getTooltipData (class_1799.method_32347): our grid for container items. */
   @Mixin(class_1799.class)
   public abstract static class Stack {
      @Inject(method = "method_32347", at = @At("HEAD"), cancellable = true, require = 0)
      private void turtmod$grid(CallbackInfoReturnable<Optional<class_5632>> cir) {
         Optional<class_5632> data = ShulkerTooltips.dataFor((class_1799) (Object) this);
         if (data.isPresent()) cir.setReturnValue(data);
      }
   }

   /** ContainerComponent.appendTooltip (class_9288.method_57409): vanilla's "item x5 / and N more" lines. */
   @Mixin(class_9288.class)
   public abstract static class ContainerText {
      @Inject(method = "method_57409", at = @At("HEAD"), cancellable = true, require = 0)
      private void turtmod$hideList(class_1792.class_9635 ctx, Consumer<class_2561> out, class_1836 type, class_9473 components, CallbackInfo ci) {
         if (ShulkerTooltips.hideVanillaList()) ci.cancel();
      }
   }
}
