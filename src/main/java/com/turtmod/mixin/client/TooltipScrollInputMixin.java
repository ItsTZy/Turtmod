package com.turtmod.mixin.client;

import com.turtmod.TurtModClient;
import com.turtmod.config.TurtModConfig;
import net.minecraft.class_1735;
import net.minecraft.class_332;
import net.minecraft.class_465;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Tooltip Scroll input: the wheel over a hovered item scrolls its tooltip (class_465 = container screens, 1.21.11). */
@Mixin(class_465.class)
public abstract class TooltipScrollInputMixin {
   @Shadow @Nullable protected class_1735 field_2787;

   @Inject(method = "method_25401", at = @At("HEAD"), cancellable = true, require = 0)
   private void turtmod$wheel(double mx, double my, double h, double v, CallbackInfoReturnable<Boolean> cir) {
      TurtModConfig c = TurtModClient.getConfig();
      if (c == null || !c.misc.enabled || !c.hud.tooltipScroll || this.field_2787 == null || !this.field_2787.method_7681()) return;
      com.turtmod.utils.TooltipScrollState.offset += (int) Math.round(v * 12);
      cir.setReturnValue(true);
   }

   @Inject(method = "method_25394", at = @At("HEAD"), require = 0)
   private void turtmod$resetOnNewItem(class_332 ctx, int mx, int my, float delta, CallbackInfo ci) {
      if (this.field_2787 != com.turtmod.utils.TooltipScrollState.slot) {
         com.turtmod.utils.TooltipScrollState.slot = this.field_2787;
         com.turtmod.utils.TooltipScrollState.offset = 0;
      }
   }
}
