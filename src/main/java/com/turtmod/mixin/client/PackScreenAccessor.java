package com.turtmod.mixin.client;

import java.nio.file.Path;
import net.minecraft.class_5369;
import net.minecraft.class_5375;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Vanilla resource pack screen (class_5375): its pack organizer (field_25468) and pack folder (field_25474), 1.21.11. */
@Mixin(class_5375.class)
public interface PackScreenAccessor {
   @Accessor("field_25468")
   class_5369 turtmod$organizer();

   @Accessor("field_25474")
   Path turtmod$dir();
}
