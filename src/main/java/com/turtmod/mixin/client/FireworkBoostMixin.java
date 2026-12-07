package com.turtmod.mixin.client;

import net.minecraft.class_1309;
import net.minecraft.class_1671;
import net.minecraft.class_1799;
import net.minecraft.class_310;
import net.minecraft.class_9284;
import net.minecraft.class_9334;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Rocket boost bar: class_1671 (firework rocket) tick. field_7613 = age in ticks, field_7616 = the entity it boosts
 * (set on the client from the tracked id). The client never gets the real lifetime, so it is estimated from the
 * item's flight duration like vanilla rolls it: 10 * (1 + flight) + 5..6 ticks.
 */
@Mixin(class_1671.class)
public abstract class FireworkBoostMixin {
   @Shadow private int field_7613;
   @Shadow private class_1309 field_7616;

   @Inject(method = "method_5773", at = @At("TAIL"))
   private void turtmod$trackBoost(CallbackInfo ci) {
      class_310 mc = class_310.method_1551();
      if (this.field_7616 == null || mc.field_1724 == null || this.field_7616 != mc.field_1724) return;
      class_1799 stack = ((class_1671) (Object) this).method_7495();
      class_9284 fw = stack == null ? null : stack.method_58694(class_9334.field_49616);
      int flight = 1 + (fw == null ? 0 : fw.comp_2391());
      com.turtmod.visual.PixelCrosshair.onBoost(this.field_7613, 10 * flight + 6);
   }
}
