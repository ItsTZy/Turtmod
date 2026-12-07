package com.turtmod.mixin.client;

import java.util.List;
import net.minecraft.class_303;
import net.minecraft.class_338;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Chat lines (newest first) + rebuild of the wrapped visible lines. class_338.field_2061 / method_44813 (1.21.11). */
@Mixin(class_338.class)
public interface ChatHudAccessor {
   @Accessor("field_2061")
   List<class_303> turtmod$messages();

   /** Wrapped visible lines, newest first (field_2064). */
   @Accessor("field_2064")
   List<class_303.class_7590> turtmod$visible();

   /** How far chat is scrolled up, in lines (field_2066). */
   @Accessor("field_2066")
   int turtmod$scroll();

   @Invoker("method_44813")
   void turtmod$refresh();
}
