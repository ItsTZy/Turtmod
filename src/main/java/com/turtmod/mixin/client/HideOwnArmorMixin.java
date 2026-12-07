package com.turtmod.mixin.client;

import com.turtmod.TurtModClient;
import com.turtmod.config.TurtModConfig;
import net.minecraft.class_10034;
import net.minecraft.class_10442;
import net.minecraft.class_1309;
import net.minecraft.class_1799;
import net.minecraft.class_310;
import net.minecraft.class_909;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Wardrobe › Armour: hides the pieces you picked on YOUR player only, and only on your screen (the armour stays
 * equipped). class_909.method_62461 = HumanoidMobRenderer.extractHumanoidRenderState, which fills the four
 * equipment stacks the armour layer draws (field_55309 head, 53418 chest, 53419 legs, 53420 feet).
 */
@Mixin(class_909.class)
public abstract class HideOwnArmorMixin {
   @Inject(method = "method_62461", at = @At("TAIL"))
   private static void turtmod$hideOwnArmor(class_1309 entity, class_10034 st, float f, class_10442 r, CallbackInfo ci) {
      TurtModConfig c = TurtModClient.getConfig();
      if (c == null || c.hud.hideArmor == null || c.hud.hideArmor.length < 4) return;
      if (entity != class_310.method_1551().field_1724) return;
      boolean[] h = c.hud.hideArmor;
      if (h[0]) st.field_55309 = class_1799.field_8037;
      if (h[1]) st.field_53418 = class_1799.field_8037;
      if (h[2]) st.field_53419 = class_1799.field_8037;
      if (h[3]) st.field_53420 = class_1799.field_8037;
   }
}
