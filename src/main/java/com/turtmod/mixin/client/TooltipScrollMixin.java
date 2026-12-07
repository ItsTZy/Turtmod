package com.turtmod.mixin.client;

import com.turtmod.TurtModClient;
import com.turtmod.config.TurtModConfig;
import net.minecraft.class_332;
import net.minecraft.class_8000;
import org.joml.Vector2i;
import org.joml.Vector2ic;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Tooltip Scroll: long tooltips (shulkers, heavily enchanted gear) can be scrolled with the mouse wheel while you
 * hover the item. The offset is added where vanilla positions the tooltip (class_332.method_51435 asks its positioner,
 * class_8000.method_47944, 1.21.11). Reset when you hover something else (TooltipScrollState).
 */
@Mixin(class_332.class)
public abstract class TooltipScrollMixin {
   @Redirect(method = "method_51435", at = @At(value = "INVOKE", target = "Lnet/minecraft/class_8000;method_47944(IIIIII)Lorg/joml/Vector2ic;"), require = 0)
   private Vector2ic turtmod$scrollTooltip(class_8000 positioner, int sw, int sh, int x, int y, int w, int h) {
      Vector2ic v = positioner.method_47944(sw, sh, x, y, w, h);
      TurtModConfig c = TurtModClient.getConfig();
      int off = com.turtmod.utils.TooltipScrollState.offset;
      if (c == null || !c.misc.enabled || !c.hud.tooltipScroll || off == 0) return v;
      // never scroll past the ends of the tooltip
      int min = Math.min(0, sh - 4 - (v.y() + h)), max = Math.max(0, 4 - v.y());
      int o = Math.max(min, Math.min(max, off));
      com.turtmod.utils.TooltipScrollState.offset = o;
      return new Vector2i(v.x(), v.y() + o);
   }
}
