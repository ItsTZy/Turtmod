package com.turtmod.mixin.client;

import java.util.Map;
import java.util.UUID;
import net.minecraft.class_337;
import net.minecraft.class_345;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Menu live preview (Boss Bar): add / remove a fake boss bar on your screen only. */
@Mixin(class_337.class)
public interface BossBarAccess {
   @Accessor("field_2060")
   Map<UUID, class_345> turtmod$bars();
}
