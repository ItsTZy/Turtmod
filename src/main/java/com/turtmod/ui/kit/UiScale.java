package com.turtmod.ui.kit;

import com.turtmod.TurtModClient;
import com.turtmod.config.TurtModConfig;
import net.minecraft.class_310;

/**
 * TurtMod menus draw at their own whole-pixel scale, independent of the GUI Scale: one menu pixel is
 * {@link #px()} screen pixels (720p = 1, 1080p = 2, 1440p = 3), so menus look the same dense, crisp way on every
 * screen. General › Appearance › Menu size nudges it one step. Screens apply it with {@link #factor()}.
 */
public final class UiScale {
   private UiScale() {
   }

   /** Screen pixels per menu pixel. */
   public static int px() {
      class_310 mc = class_310.method_1551();
      if (mc == null || mc.method_22683() == null) return 2;
      int fbH = Math.max(1, mc.method_22683().method_4506());
      int base = Math.max(1, Math.min(Math.round(fbH / 540f), fbH / 300));
      TurtModConfig c = TurtModClient.getConfig();
      int nudge = c == null ? 0 : Math.max(-1, Math.min(1, c.misc.menuSize));
      return Math.max(1, Math.min(base + nudge, Math.max(1, fbH / 240)));
   }

   /** Pose scale from GUI units to menu pixels (1 = the GUI Scale already matches). */
   public static float factor() {
      class_310 mc = class_310.method_1551();
      if (mc == null || mc.method_22683() == null) return 1f;
      int gui = Math.max(1, mc.method_22683().method_4495());
      return px() / (float) gui;
   }
}
