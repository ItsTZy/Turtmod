package com.turtmod.utils;

import net.minecraft.class_310;

/**
 * "Calm" moments for optional background work (texture uploads, thumbnails): not hurt for 10 s, not moving fast,
 * FPS 20+. Outside a world (menus) it's always calm. Shared by the 360 background and the upload queue.
 */
public final class Calm {
   private Calm() {
   }

   public static boolean now() {
      class_310 mc = class_310.method_1551();
      if (mc == null || mc.field_1724 == null) return true;
      return com.turtmod.ui.Panorama360.calmNow(mc);
   }
}
