package com.turtmod.mixin.client;

import com.turtmod.TurtModClient;
import com.turtmod.config.TurtModConfig;
import net.minecraft.class_2960;
import net.minecraft.class_279;
import net.minecraft.class_310;
import net.minecraft.class_757;
import net.minecraft.class_9779;
import net.minecraft.class_9920;
import net.minecraft.class_9960;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Colour Filter: runs a TurtMod post effect (assets/turtmod/post_effect/filter_*.json) on the world right after it's
 * drawn, before the HUD (class_757.method_3192 after class_761.method_3254, 1.21.11). The HUD stays unfiltered.
 */
@Mixin(class_757.class)
public abstract class ColorFilterMixin {
   @Shadow @Final private class_310 field_4015;
   @Shadow @Final private class_9920 field_53066;

   @Inject(method = "method_3192", at = @At(value = "INVOKE", target = "Lnet/minecraft/class_761;method_3254()V", shift = At.Shift.AFTER), require = 0)
   private void turtmod$filter(class_9779 tick, boolean render, CallbackInfo ci) {
      com.turtmod.utils.WorldThumbs.afterWorld(this.field_4015);   // world-only picture for Worlds / Home (when one was requested)
      TurtModConfig c = TurtModClient.getConfig();
      if (c == null || !c.misc.enabled || c.visual.colorFilter == null || c.visual.colorFilter == TurtModConfig.ColorFilter.OFF) return;
      try {
         class_2960 id = class_2960.method_60655("turtmod", "filter_" + c.visual.colorFilter.name().toLowerCase(java.util.Locale.ROOT));
         class_279 chain = this.field_4015.method_62887().method_62941(id, class_9960.field_53902);
         if (chain != null) chain.method_1258(this.field_4015.method_1522(), this.field_53066);
      } catch (Throwable t) {
         c.visual.colorFilter = TurtModConfig.ColorFilter.OFF;   // never break rendering
         com.turtmod.utils.TurtLogger.error("Colour filter failed, turned off: " + t);
      }
   }
}
