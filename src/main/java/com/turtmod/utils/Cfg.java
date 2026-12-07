package com.turtmod.utils;

import com.turtmod.TurtModClient;
import com.turtmod.config.TurtModConfig;

/** The config when the mod is switched on, else null. (Mixin classes can't hold shared helpers, so they live here.) */
public final class Cfg {
   private Cfg() {
   }

   public static TurtModConfig on() {
      TurtModConfig c = TurtModClient.getConfig();
      return c != null && c.misc.enabled ? c : null;
   }
}
