package com.turtmod.mixin.client;

import net.minecraft.class_266;
import net.minecraft.class_2561;
import net.minecraft.class_329;
import net.minecraft.class_332;
import net.minecraft.class_9779;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Round 12 real previews: vanilla's own sidebar / title / action-bar drawers (class_329, verified 1.21.11). */
@Mixin(class_329.class)
public interface InGameHudPreviewAccess {
   @Invoker("method_1757")
   void turtmod$sidebar(class_332 ctx, class_266 objective);

   @Invoker("method_55801")
   void turtmod$title(class_332 ctx, class_9779 tick);

   @Invoker("method_31977")
   void turtmod$cameraOverlay(class_332 ctx, net.minecraft.class_2960 texture, float opacity);

   @Invoker("method_32598")
   void turtmod$spyglass(class_332 ctx, float scale);

   @Invoker("method_55800")
   void turtmod$overlay(class_332 ctx, class_9779 tick);

   @Accessor("field_2016") class_2561 turtmod$getTitle();
   @Accessor("field_2016") void turtmod$setTitle(class_2561 v);
   @Accessor("field_2039") class_2561 turtmod$getSubtitle();
   @Accessor("field_2039") void turtmod$setSubtitle(class_2561 v);
   @Accessor("field_2023") int turtmod$getTitleTicks();
   @Accessor("field_2023") void turtmod$setTitleTicks(int v);
   @Accessor("field_2036") int turtmod$getFadeIn();
   @Accessor("field_2036") void turtmod$setFadeIn(int v);
   @Accessor("field_2017") int turtmod$getStay();
   @Accessor("field_2017") void turtmod$setStay(int v);
   @Accessor("field_2037") int turtmod$getFadeOut();
   @Accessor("field_2037") void turtmod$setFadeOut(int v);
   @Accessor("field_2018") class_2561 turtmod$getOverlay();
   @Accessor("field_2018") void turtmod$setOverlay(class_2561 v);
   @Accessor("field_2041") int turtmod$getOverlayTicks();
   @Accessor("field_2041") void turtmod$setOverlayTicks(int v);
   @Accessor("field_2038") boolean turtmod$getOverlayTinted();
   @Accessor("field_2038") void turtmod$setOverlayTinted(boolean v);
}
