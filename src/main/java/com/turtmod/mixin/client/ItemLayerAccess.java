package com.turtmod.mixin.client;

import net.minecraft.class_10444;
import net.minecraft.class_804;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** class_10444.class_10446 = one layer of an item render state; field_56967 = its display transform. */
@Mixin(class_10444.class_10446.class)
public interface ItemLayerAccess {
   @Accessor("field_56967")
   class_804 turtmod$transform();
}
