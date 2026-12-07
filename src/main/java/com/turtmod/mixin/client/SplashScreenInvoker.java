package com.turtmod.mixin.client;

import net.minecraft.class_332;
import net.minecraft.class_425;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** class_425.method_18103 = LoadingOverlay's progress bar (1.21.11), so the vanilla bar can still be drawn. */
@Mixin(class_425.class)
public interface SplashScreenInvoker {
   @Invoker("method_18103")
   void turtmod$drawBar(class_332 ctx, int x1, int y1, int x2, int y2, float opacity);
}
