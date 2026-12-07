package com.turtmod.mixin.client;

import net.minecraft.class_1799;
import net.minecraft.class_2371;
import net.minecraft.class_9288;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The slot list of a CONTAINER data component (class_9288.field_49338, 1.21.11), in slot order. */
@Mixin(class_9288.class)
public interface ContainerComponentAccessor {
   @Accessor("field_49338")
   class_2371<class_1799> turtmod$getStacks();
}
