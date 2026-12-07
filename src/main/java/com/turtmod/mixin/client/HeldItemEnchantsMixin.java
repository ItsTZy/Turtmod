package com.turtmod.mixin.client;

import com.turtmod.TurtModClient;
import com.turtmod.config.TurtModConfig;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.class_1799;
import net.minecraft.class_1887;
import net.minecraft.class_2561;
import net.minecraft.class_310;
import net.minecraft.class_329;
import net.minecraft.class_332;
import net.minecraft.class_6880;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Held Item Info: when you switch items, its enchantments are listed in small text under the item name above the
 * hotbar, fading with it. class_329.method_1749 = selected item name, field_2040 = its fade timer, field_2031 = the
 * item (1.21.11).
 */
@Mixin(class_329.class)
public abstract class HeldItemEnchantsMixin {
   @Shadow private int field_2040;
   @Shadow private class_1799 field_2031;

   @Inject(method = "method_1749", at = @At("TAIL"), require = 0)
   private void turtmod$enchants(class_332 ctx, CallbackInfo ci) {
      TurtModConfig c = TurtModClient.getConfig();
      class_310 mc = class_310.method_1551();
      if (c == null || !c.misc.enabled || !c.hud.heldItemEnchants || this.field_2040 <= 0 || this.field_2031.method_7960()) return;
      List<String> lines = new ArrayList<>();
      for (Object2IntMap.Entry<class_6880<class_1887>> e : this.field_2031.method_58657().method_57539()) {
         lines.add(class_1887.method_8179(e.getKey(), e.getIntValue()).getString());
      }
      if (lines.isEmpty()) return;
      int a = Math.min(255, (int) (this.field_2040 * 256f / 10f));
      if (a <= 8) return;
      String s = String.join(", ", lines);
      float k = 0.75f;
      int y = ctx.method_51443() - 59 + (mc.field_1761.method_2908() ? 0 : 14) - 9;   // just above the item name
      float w = mc.field_1772.method_1727(s) * k;
      ctx.method_51448().pushMatrix();
      ctx.method_51448().translate((ctx.method_51421() - w) / 2f, y);
      ctx.method_51448().scale(k, k);
      ctx.method_51433(mc.field_1772, s, 0, 0, (a << 24) | 0xB7A8FF, true);
      ctx.method_51448().popMatrix();
   }
}
