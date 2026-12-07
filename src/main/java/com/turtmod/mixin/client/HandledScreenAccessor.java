package com.turtmod.mixin.client;

import net.minecraft.class_465;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** class_465: field_2776 = container left x, field_2792 = background width. */
@Mixin(class_465.class)
public interface HandledScreenAccessor {
   @Accessor("field_2776")
   void turtmod$setLeft(int x);

   @Accessor("field_2792")
   int turtmod$bgWidth();

   @Accessor("field_2776")
   int turtmod$left();

   @Accessor("field_2800")
   int turtmod$top();
}
