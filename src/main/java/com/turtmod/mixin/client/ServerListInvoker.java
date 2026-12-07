package com.turtmod.mixin.client;

import net.minecraft.class_4267;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** class_4267.method_20131 = rebuild the server list entries (1.21.11). */
@Mixin(class_4267.class)
public interface ServerListInvoker {
   @Invoker("method_20131")
   void turtmod$refresh();
}
