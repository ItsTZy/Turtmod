package com.turtmod.visual;

import com.turtmod.TurtModClient;
import com.turtmod.config.TurtModConfig;

/** No Death Animation helper for NoDeathAnimMixin: the config when it applies to this entity, else null. */
public final class NoDeathAnim {
   private NoDeathAnim() {
   }

   public static TurtModConfig on(net.minecraft.class_1297 e) {
      TurtModConfig c = TurtModClient.getConfig();
      if (c == null || !c.misc.enabled || !c.visual.noDeathAnimation) return null;
      java.util.List<String> only = c.visual.noDeathAnimMobs;
      if (!only.isEmpty() && !only.contains(net.minecraft.class_1299.method_5890(e.method_5864()).toString())) return null;
      return c;
   }
}
