package com.turtmod.mixin.client;

import net.minecraft.class_1259;
import net.minecraft.class_332;
import net.minecraft.class_337;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** class_337.method_1799 = draw one boss bar (1.21.11). */
@Mixin(class_337.class)
public interface BossBarInvoker {
   @Invoker("method_1799")
   void turtmod$drawBar(class_332 ctx, int x, int y, class_1259 bar);
}
