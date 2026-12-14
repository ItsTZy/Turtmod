package com.turtmod.ui;

import com.turtmod.TurtModClient;
import com.turtmod.config.TurtModConfig;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.class_2561;
import net.minecraft.class_310;
import net.minecraft.class_339;
import net.minecraft.class_4185;
import net.minecraft.class_437;

/**
 * The vanilla pause menu keeps vanilla's layout (so every mod's buttons sit where they expect); TurtMod adds one
 * full-width "TurtMod" button where the quit button was and moves quit one row down.
 */
public final class PauseExtras {
   private PauseExtras() {
   }

   public static void add(class_310 mc, class_437 screen) {
      if (screen.getClass() != net.minecraft.class_433.class) return;   // exact vanilla pause menu only
      TurtModConfig c = TurtModClient.getConfig();
      if (c == null || !c.misc.enabled || !c.misc.turtPauseButtons) return;
      List<class_339> buttons = Screens.getButtons(screen);
      List<class_339> quit = new ArrayList<>();
      for (class_339 w : buttons) {
         String k = ForeignButtons.key(w);
         if ("menu.disconnect".equals(k) || "menu.returnToMenu".equals(k)) quit.add(w);
      }
      if (quit.isEmpty()) return;   // F3+Esc: no menu
      class_339 q = null;
      for (class_339 w : quit) if (w.field_22764 && (q == null || w.method_46427() > q.method_46427())) q = w;
      if (q == null) q = quit.get(0);
      int x = q.method_46426(), y = q.method_46427(), bw = q.method_25368(), bh = q.method_25364();
      for (class_339 w : quit) w.method_46419(w.method_46427() + bh + 4);
      int half = (bw - 8) / 2;   // "TurtMod | Mods": vanilla two-column rows are 98 + 8 gap + 98
      buttons.add(ForeignButtons.ours(class_4185.method_46430(class_2561.method_43470("TurtMod"),
         b -> mc.method_1507(new com.turtmod.ui.menu.TurtMenuScreen(screen))).method_46434(x, y, half, bh).method_46431()));
      buttons.add(ForeignButtons.ours(class_4185.method_46430(class_2561.method_43470("Mods"),
         b -> mc.method_1507(new com.turtmod.ui.menu.ModsScreen(screen))).method_46434(x + bw - half, y, half, bh).method_46431()));
   }
}
