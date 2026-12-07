package com.turtmod.visual;

import com.turtmod.config.TurtModConfig;
import com.turtmod.event.OverlayReloadListener;

/** Re-applies the hit-color overlay whenever its effective state changes (module/master toggled, color edited). */
public final class HitColorSync {
   private static long lastKey = Long.MIN_VALUE;

   private HitColorSync() {
   }

   public static void tick(TurtModConfig config) {
      if (config == null) {
         return;
      }
      HitColorConfig hc = config.visual.hitColor;
      boolean active = config.misc.enabled && hc.enabled;
      long key = active ? (0x100000000L | (hc.getTintColor() & 0xFFFFFFFFL)) : 0L;
      if (key != lastKey) {
         lastKey = key;
         OverlayReloadListener.callEvent();
      }
   }
}
