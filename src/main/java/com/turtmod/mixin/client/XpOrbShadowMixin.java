package com.turtmod.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.turtmod.utils.Hot;
import com.turtmod.visual.XpOrbs;
import net.minecraft.class_10017;
import net.minecraft.class_10022;
import net.minecraft.class_1297;
import net.minecraft.class_1303;
import net.minecraft.class_4604;
import net.minecraft.class_897;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** XP Orbs: hidden orbs are skipped entirely (no shadow either), and the shadow follows the orb size. class_897, 1.21.11.
 *  Runs for EVERY entity every frame, so it uses return-value hooks (no callback object) behind a flag. */
@Mixin(class_897.class)
public abstract class XpOrbShadowMixin {
   @ModifyReturnValue(method = "method_3933", at = @At("RETURN"))
   private boolean turtmod$hide(boolean original, class_1297 entity, class_4604 frustum, double x, double y, double z) {
      return original && !(Hot.xpOrbsHide && entity instanceof class_1303);
   }

   @ModifyReturnValue(method = "method_55831", at = @At("RETURN"))
   private float turtmod$shadow(float original, class_10017 state) {
      return Hot.xpOrbs && state instanceof class_10022 ? original * XpOrbs.scale() : original;
   }
}
