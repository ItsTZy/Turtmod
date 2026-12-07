package com.turtmod.mixin.client;

import net.minecraft.class_364;
import net.minecraft.class_437;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** class_437.method_37063 = addDrawableChild (generic, erased to class_364). */
@Mixin(class_437.class)
public interface ScreenAccessor {
   @Invoker("method_37063")
   class_364 turtmod$addDrawableChild(class_364 element);
}
