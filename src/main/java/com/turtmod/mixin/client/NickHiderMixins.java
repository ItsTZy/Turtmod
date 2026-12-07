package com.turtmod.mixin.client;

import com.turtmod.visual.NickHider;
import net.minecraft.class_2561;
import net.minecraft.class_355;
import net.minecraft.class_640;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Nick Hider in the tab list: class_355.method_1918 = getPlayerName(entry) (1.21.11). */
@Mixin(class_355.class)
public abstract class NickHiderMixins {
   @com.llamalad7.mixinextras.injector.ModifyReturnValue(method = "method_1918", at = @At("RETURN"))
   private class_2561 turtmod$hideNickInTab(class_2561 v, class_640 entry) {
      class_2561 n = com.turtmod.utils.Hot.nickHider ? NickHider.apply(v) : v;
      return com.turtmod.combat.TotemPopCounter.decorateTab(entry.method_2966().id(), n);   // " | -N" when on
   }
}
