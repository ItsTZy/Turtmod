package com.turtmod.mixin.client;

import net.minecraft.class_425;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** class_425 (loading overlay): field_18219 = fade in, true for F3+T / pack reloads, false for the start-up load. */
@Mixin(class_425.class)
public interface LoadingOverlayAccess {
   @Accessor("field_18219")
   boolean turtmod$fadeIn();
}
