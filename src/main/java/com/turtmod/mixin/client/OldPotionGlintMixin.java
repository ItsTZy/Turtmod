package com.turtmod.mixin.client;

import com.turtmod.TurtModClient;
import com.turtmod.config.TurtModConfig;
import net.minecraft.class_1799;
import net.minecraft.class_1802;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Potion Glint: potions shine again (1.19.4 removed it "because it obscured the potion colour"). class_1799.method_7958 = hasGlint. */
@Mixin(class_1799.class)
public abstract class OldPotionGlintMixin {
   @Inject(method = "method_7958", at = @At("RETURN"), cancellable = true, require = 0)
   private void turtmod$potionGlint(CallbackInfoReturnable<Boolean> cir) {
      if (cir.getReturnValueZ()) return;
      TurtModConfig c = TurtModClient.getConfig();
      if (c == null || !c.misc.enabled || !c.visual.glintColorOn || !c.visual.potionGlint) return;
      class_1799 st = (class_1799) (Object) this;
      var it = st.method_7909();
      if (it != class_1802.field_8574 && it != class_1802.field_8436 && it != class_1802.field_8150) return;
      // only potions with effects (like before 1.19.4); water bottles stay plain
      net.minecraft.class_1844 contents = st.method_58694(net.minecraft.class_9334.field_49651);
      if (contents != null && contents.method_57397().iterator().hasNext()) cir.setReturnValue(true);
   }
}
