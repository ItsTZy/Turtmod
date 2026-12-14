package com.turtmod.mixin.client;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Reads a widget's tooltip holder (used to tell vanilla's server-options button apart from other mods' buttons). */
@Mixin(net.minecraft.class_339.class)
public interface WidgetTooltipAccessor {
   @Accessor("field_41095")
   net.minecraft.class_9110 turtmod$tooltipHolder();

   /** The tooltip's own text. */
   @Mixin(net.minecraft.class_7919.class)
   interface Tip {
      @Accessor("field_41102")
      net.minecraft.class_2561 turtmod$message();
   }
}
