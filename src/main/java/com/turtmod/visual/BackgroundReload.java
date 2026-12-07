package com.turtmod.visual;

import com.turtmod.TurtModClient;
import com.turtmod.config.TurtModConfig;
import net.minecraft.class_4071;
import net.minecraft.class_425;

/** Background Reload helpers for BackgroundReloadMixins (kept outside the mixin package so mixins can call them). */
public final class BackgroundReload {
   private BackgroundReload() {
   }

   /** True for a reload overlay (not the start-up load) that should run behind the game. */
   public static boolean hidden(class_4071 overlay) {
      if (!(overlay instanceof class_425) || !((com.turtmod.mixin.client.LoadingOverlayAccess) overlay).turtmod$fadeIn()) return false;
      TurtModConfig c = TurtModClient.getConfig();
      return c != null && c.misc.enabled && c.misc.backgroundReload;
   }

   public static class_4071 visible(class_4071 overlay) {
      return hidden(overlay) ? null : overlay;
   }
}
