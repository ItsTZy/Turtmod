package com.turtmod.mixin.client;

import net.minecraft.class_437;
import net.minecraft.class_526;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** class_526.field_3221 = the world list screen's parent (1.21.11). */
@Mixin(class_526.class)
public interface SelectWorldScreenAccessor {
   @Accessor("field_3221")
   class_437 turtmod$parent();
}
