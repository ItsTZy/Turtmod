package com.turtmod.visual;

import com.turtmod.config.TurtModConfig;
import net.minecraft.class_1297;
import net.minecraft.class_1309;
import net.minecraft.class_2398;
import net.minecraft.class_310;
import net.minecraft.class_746;

/**
 * Crit particles (like CritTweaks): more crit / sharpness sparks per hit, and optionally crit sparks on
 * every hit you land. Purely visual and only on your own screen; it never changes how much damage you do.
 */
public final class CritParticles {
   private CritParticles() {
   }

   /** Mirrors vanilla's crit rule (falling, not on ground / ladder / water / vehicle, not sprinting, charged). */
   private static boolean isCrit(class_746 p) {
      return p.method_7261(0.5F) > 0.9F && p.field_6017 > 0.0 && !p.method_24828() && !p.method_6101()
         && !p.method_5799() && !p.method_5765() && !p.method_5624();
   }

   public static void onAttack(class_310 mc, class_1297 target, TurtModConfig cfg) {
      if (cfg == null || !cfg.misc.enabled || !cfg.misc.clearViewEnabled || mc.field_1724 == null || !(target instanceof class_1309)) return;
      int mult = Math.max(1, Math.min(10, cfg.misc.critMultiplier));
      class_746 p = mc.field_1724;
      if (!cfg.misc.clearViewHideCritParticles) {
         boolean crit = isCrit(p);
         int extra = crit ? mult - 1 : (cfg.misc.critAlways ? mult : 0);   // vanilla already spawns one set on a real crit
         for (int i = 0; i < extra; i++) mc.field_1713.method_3061(target, class_2398.field_11205);
      }
      if (!cfg.misc.clearViewHideEnchantHitParticles && mult > 1 && p.method_6047().method_7942()) {
         for (int i = 0; i < mult - 1; i++) mc.field_1713.method_3061(target, class_2398.field_11208);
      }
   }
}
