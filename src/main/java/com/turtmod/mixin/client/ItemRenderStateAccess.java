package com.turtmod.mixin.client;

import net.minecraft.class_10444;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** class_10444 = ItemStackRenderState: how many layers are active and the layer array (Old Animations item positions). */
@Mixin(class_10444.class)
public interface ItemRenderStateAccess {
   @Accessor("field_55339")
   int turtmod$count();

   @Accessor("field_55340")
   class_10444.class_10446[] turtmod$layers();
}
