package com.turtmod.mixin.client;

import com.turtmod.TurtModClient;
import com.turtmod.config.TurtModConfig;
import net.minecraft.class_310;
import net.minecraft.class_437;
import net.minecraft.class_465;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * HUD & Screen Tweaks "Inventory Size": its own GUI scale while an inventory / container is open (Better Screens
 * idea, own code). class_310.method_15993 = onResolutionChanged, which computes the scale (class_1041.method_4476)
 * and applies it with method_15997; we swap that value while a class_465 screen is open, and re-run it when a
 * container opens or closes (method_1507 = setScreen). Verified in the 1.21.11 decompile.
 */
@Mixin(class_310.class)
public abstract class InventoryScaleMixin {
   @Unique private static boolean turtmod$invScaled;

   @Unique
   private static int turtmod$wanted(class_310 mc) {
      TurtModConfig c = TurtModClient.getConfig();
      if (c == null || !c.misc.enabled || !c.visual.screenTweaks || c.hud.inventoryGuiScale <= 0) return 0;
      return mc.field_1755 instanceof class_465 ? c.hud.inventoryGuiScale : 0;
   }

   @ModifyArg(method = "method_15993", at = @At(value = "INVOKE", target = "Lnet/minecraft/class_1041;method_15997(I)V"), index = 0, require = 0)
   private int turtmod$inventoryScale(int scale) {
      class_310 mc = (class_310) (Object) this;
      int want = turtmod$wanted(mc);
      if (want <= 0) return scale;
      int max = mc.method_22683().method_4476(0, mc.method_1573());   // the largest scale this window allows
      return Math.max(1, Math.min(want, max));
   }

   @Inject(method = "method_1507", at = @At("TAIL"), require = 0)
   private void turtmod$applyOnOpen(class_437 screen, CallbackInfo ci) {
      class_310 mc = (class_310) (Object) this;
      boolean scaled = turtmod$wanted(mc) > 0;
      if (scaled != turtmod$invScaled) {
         turtmod$invScaled = scaled;
         mc.method_15993();   // re-layout at the inventory size (or back to the normal size)
      }
   }
}
