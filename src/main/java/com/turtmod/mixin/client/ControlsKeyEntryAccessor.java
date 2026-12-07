package com.turtmod.mixin.client;

import net.minecraft.class_2561;
import net.minecraft.class_304;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** One key row of the vanilla Key Binds list (class_459$class_462): binding, shown name, duplicate flag. 1.21.11. */
@Mixin(targets = "net.minecraft.class_459$class_462")
public interface ControlsKeyEntryAccessor {
   @Accessor("field_2740")
   class_304 turtmod$getBinding();

   @Accessor("field_2741")
   class_2561 turtmod$getName();

   @Accessor("field_42497")
   boolean turtmod$isDuplicate();
}
