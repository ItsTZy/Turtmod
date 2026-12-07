package com.turtmod.mixin.client;

import net.minecraft.class_342;
import net.minecraft.class_526;
import net.minecraft.class_528;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** class_526 = singleplayer world screen: field_3218 world list, field_3220 search box (1.21.11). */
@Mixin(class_526.class)
public interface SelectWorldAccessor {
   @Accessor("field_3218")
   class_528 turtmod$list();

   @Accessor("field_3220")
   class_342 turtmod$search();
}
