package com.turtmod.mixin.client;

import com.turtmod.visual.WorldColors;
import net.minecraft.class_1011;
import net.minecraft.class_2960;
import net.minecraft.class_7764;
import net.minecraft.class_7771;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * World Colors fire / lava: the textures are orange, so a tint can't change them. When the atlas loads a sprite
 * (class_7764 = sprite contents, built from its class_1011 image) we repaint fire_0/1 and lava_still/flow by
 * brightness onto the chosen colour. Fire sprites are shared by fire blocks, the first-person overlay and burning
 * mobs, so all of those follow. Needs a texture reload to apply (button on the page).
 */
@Mixin(class_7764.class)
public abstract class SpriteRecolorMixin {
   @Inject(method = "<init>(Lnet/minecraft/class_2960;Lnet/minecraft/class_7771;Lnet/minecraft/class_1011;Ljava/util/Optional;Ljava/util/List;Ljava/util/Optional;)V",
      at = @At("RETURN"), require = 0)
   private void turtmod$recolor(class_2960 id, class_7771 size, class_1011 image, java.util.Optional<?> anim, java.util.List<?> meta,
                                java.util.Optional<?> extra, CallbackInfo ci) {
      try {
         WorldColors.recolorSprite(id, image);
      } catch (Throwable ignored) {
      }
   }
}
