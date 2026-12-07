package com.turtmod.mixin.client;

import net.minecraft.class_2561;
import net.minecraft.class_355;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** class_355 header (field_2153, drawn on top) / footer (field_2154) text, for Tab Tweaks' hide options. */
@Mixin(class_355.class)
public interface PlayerListHudAccessor {
   @Accessor("field_2153")
   class_2561 turtmod$header();

   @Accessor("field_2154")
   class_2561 turtmod$footer();
}
