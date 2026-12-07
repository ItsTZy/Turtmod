package com.turtmod.mixin.client;

import net.minecraft.class_332;
import net.minecraft.class_3928;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(class_3928.class)
public interface LevelLoadingInvoker {
   @Invoker("method_72799")
   void turtmod$bar(class_332 ctx, int x, int y, int w, int h, float p);
}
