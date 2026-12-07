package com.turtmod.mixin.client;

import java.util.Map;
import java.util.UUID;
import net.minecraft.class_337;
import net.minecraft.class_345;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** class_337 = BossBarHud, field_2060 = the shown boss bars (verified 1.21.11). Lyrics sit below them by default. */
@Mixin(class_337.class)
public interface BossBarHudAccessor {
   @Accessor("field_2060")
   Map<UUID, class_345> turtmod$bars();
}
