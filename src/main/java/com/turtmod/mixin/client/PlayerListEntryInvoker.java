package com.turtmod.mixin.client;

import net.minecraft.class_640;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** class_640.method_2970 = set latency (protected). Used for the tab-list preview's sample players. */
@Mixin(class_640.class)
public interface PlayerListEntryInvoker {
   @Invoker("method_2970")
   void turtmod$setLatency(int ms);
}
