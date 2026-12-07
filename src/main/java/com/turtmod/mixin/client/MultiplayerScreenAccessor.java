package com.turtmod.mixin.client;

import net.minecraft.class_4267;
import net.minecraft.class_500;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** class_500.field_3043 = the multiplayer screen's server list widget (1.21.11). */
@Mixin(class_500.class)
public interface MultiplayerScreenAccessor {
   @Accessor("field_3043")
   class_4267 turtmod$list();

   /** field_3049 = the screen to go back to. */
   @Accessor("field_3049")
   net.minecraft.class_437 turtmod$parent();
}
