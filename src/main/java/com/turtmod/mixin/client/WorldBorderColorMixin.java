package com.turtmod.mixin.client;

import com.turtmod.TurtModClient;
import com.turtmod.config.TurtModConfig;
import net.minecraft.class_12078;
import net.minecraft.class_243;
import net.minecraft.class_2784;
import net.minecraft.class_9978;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** World Colors: world border colour. 1.21.11 class_9978.method_74927 fills the border render state; field_63109 = its colour. */
@Mixin(class_9978.class)
public class WorldBorderColorMixin {
   @Inject(method = "method_74927", at = @At("RETURN"), require = 0)
   private void turtmod$borderColor(class_2784 border, float tick, class_243 cam, double dist, class_12078 state, CallbackInfo ci) {
      TurtModConfig c = TurtModClient.getConfig();
      if (c != null && c.misc.enabled && c.visual.worldColorsEnabled && c.visual.worldBorderOn) {
         state.field_63109 = 0xFF000000 | (c.visual.worldBorderColor & 0xFFFFFF);
      }
   }
}
