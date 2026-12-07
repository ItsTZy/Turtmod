package com.turtmod.mixin.client;

import com.turtmod.TurtModClient;
import com.turtmod.config.TurtModConfig;
import net.minecraft.class_1297;
import net.minecraft.class_310;
import net.minecraft.class_4604;
import net.minecraft.class_898;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** "See Through Mount": in first person the horse / boat / minecart you ride isn't drawn (class_898.method_3950 = shouldRender, 1.21.11). */
@Mixin(class_898.class)
public abstract class HideMountMixin {
   @Inject(method = "method_3950", at = @At("HEAD"), cancellable = true, require = 0)
   private <E extends class_1297> void turtmod$hideMount(E entity, class_4604 frustum, double x, double y, double z, CallbackInfoReturnable<Boolean> cir) {
      TurtModConfig c = TurtModClient.getConfig();
      if (c == null || !c.misc.enabled || !c.visual.hideMountFirstPerson) return;
      class_310 mc = class_310.method_1551();
      if (mc.field_1724 != null && entity == mc.field_1724.method_5854() && mc.field_1690.method_31044().method_31034()) cir.setReturnValue(false);
   }
}
