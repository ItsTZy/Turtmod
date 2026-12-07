package com.turtmod.mixin.client;

import net.minecraft.class_419;
import net.minecraft.class_9812;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** class_419 (disconnected screen) field_52131 = the disconnect info (reason text first). For "Copy reason". */
@Mixin(class_419.class)
public interface DisconnectedScreenAccessor {
   @Accessor("field_52131")
   class_9812 turtmod$info();
}
