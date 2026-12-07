package com.turtmod.visual;

import com.turtmod.config.TurtModConfig;
import net.minecraft.class_310;
import net.minecraft.class_332;

/** With "Hide Fire Completely" on you'd never notice burning: a small orange "On fire" under the crosshair instead. */
public final class FireWarning {
   private FireWarning() {
   }

   public static void render(class_332 ctx, class_310 mc, TurtModConfig cfg) {
      if (!cfg.misc.enabled || !cfg.visual.hideFireOverlay || !cfg.visual.fireHiddenWarning || mc.field_1724 == null || mc.field_1690.field_1842) return;
      if (!mc.field_1724.method_5809() || mc.field_1724.method_5753()) return;   // burning, and not fire immune
      String s = "On fire";
      float pulse = 0.65f + 0.35f * (float) Math.sin(System.currentTimeMillis() / 160.0);
      int a = Math.round(255 * pulse);
      var f = mc.field_1772;
      int x = ctx.method_51421() / 2 - f.method_1727(s) / 2, y = ctx.method_51443() / 2 + 12;
      ctx.method_51433(f, s, x, y, (a << 24) | 0xFF8A2B, true);
   }
}
