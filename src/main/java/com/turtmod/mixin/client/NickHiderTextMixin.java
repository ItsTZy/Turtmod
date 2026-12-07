package com.turtmod.mixin.client;

import com.llamalad7.mixinextras.sugar.Local;
import com.turtmod.utils.Hot;
import com.turtmod.visual.NickHider;
import net.minecraft.class_5223;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Nick Hider catch-all: class_5223.method_27473 = visitFormatted(text, start, style, resetStyle, sink) (1.21.11).
 * Every drawn / measured styled text piece goes through it (so widths match). The text argument is swapped
 * before vanilla reads it: no callback object per call, and a single flag check when Nick Hider is off.
 */
@Mixin(class_5223.class)
public abstract class NickHiderTextMixin {
   @ModifyVariable(method = "method_27473", at = @At("HEAD"), argsOnly = true, ordinal = 0)
   private static String turtmod$nick(String text, @Local(argsOnly = true) int start) {
      if (!Hot.nickHider || start != 0 || text == null || text.isEmpty()) return text;
      return NickHider.replace(text);
   }
}
