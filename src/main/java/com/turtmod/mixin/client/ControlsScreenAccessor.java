package com.turtmod.mixin.client;

import net.minecraft.class_459;
import net.minecraft.class_6599;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Vanilla Key Binds screen (class_6599): its list widget field_34801 (class_459), 1.21.11. */
@Mixin(class_6599.class)
public interface ControlsScreenAccessor {
   @Accessor("field_34801")
   class_459 turtmod$getList();
}
