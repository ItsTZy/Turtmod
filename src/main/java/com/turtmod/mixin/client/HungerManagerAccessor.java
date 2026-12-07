package com.turtmod.mixin.client;

import net.minecraft.class_1702;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Exhaustion (0..4, hunger drops a point when it passes 4). class_1702.field_7752 (1.21.11). */
@Mixin(class_1702.class)
public interface HungerManagerAccessor {
   @Accessor("field_7752")
   float turtmod$getExhaustion();
}
