package com.turtmod.mixin.client;

import java.util.List;
import net.minecraft.class_34;
import net.minecraft.class_528;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** World list order (round 10c): class_528.method_43454(search, worlds) builds the rows; favourites first + your sort. */
@Mixin(class_528.class)
public abstract class WorldSortMixin {
   @ModifyVariable(method = "method_43454", at = @At("HEAD"), argsOnly = true, require = 0)
   private List<class_34> turtmod$sort(List<class_34> worlds) {
      return com.turtmod.utils.WorldSort.sort(worlds);
   }
}
