package com.turtmod.mixin.client;

import com.turtmod.visual.WorldColors;
import net.minecraft.class_2246;
import net.minecraft.class_2248;
import net.minecraft.class_2361;
import net.minecraft.class_322;
import net.minecraft.class_324;
import net.minecraft.class_7923;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * World Colors per block: class_324 (block colours) is built once by method_1689. We wrap the grass / plant
 * providers so each group gets its own colour (the biome hook can't tell a grass block from a fern: vanilla caches
 * the biome tint per position). Re-registering also makes Sodium use these providers (it keeps mod overrides).
 */
public final class BlockColorsMixin {
   private BlockColorsMixin() {
   }

   @Mixin(class_324.class)
   public interface Access {
      @Accessor("field_1995")
      class_2361<class_322> turtmod$providers();
   }

   @Mixin(class_324.class)
   public abstract static class Create {
      @Inject(method = "method_1689", at = @At("RETURN"), require = 0)
      private static void turtmod$wrapPlants(CallbackInfoReturnable<class_324> cir) {
         class_324 colors = cir.getReturnValue();
         wrap(colors, WorldColors.Plant.GRASS_BLOCK, class_2246.field_10219);
         wrap(colors, WorldColors.Plant.GRASS_PLANTS, class_2246.field_10479, class_2246.field_10214, class_2246.field_10112,
            class_2246.field_10313, class_2246.field_56454, class_2246.field_10128);
         wrap(colors, WorldColors.Plant.OTHER_PLANTS, class_2246.field_10597, class_2246.field_10424, class_2246.field_10588,
            class_2246.field_42750, class_2246.field_55741);
      }

      private static void wrap(class_324 colors, WorldColors.Plant kind, class_2248... blocks) {
         for (class_2248 b : blocks) {
            class_322 orig = ((Access) colors).turtmod$providers().method_10200(class_7923.field_41175.method_10206(b));
            if (orig == null) continue;
            colors.method_1690((state, world, pos, tint) -> WorldColors.plant(kind, orig.getColor(state, world, pos, tint)), b);
         }
      }
   }
}
