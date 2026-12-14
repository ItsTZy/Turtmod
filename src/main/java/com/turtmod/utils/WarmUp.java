package com.turtmod.utils;

import net.minecraft.class_310;

/**
 * Startup warm-up, so the first Right Shift / Esc / Home opens without a hitch. A few seconds after the title screen
 * first shows: the menu classes are loaded and verified on a background thread (no static init there), then the
 * module search index is built one module per tick, only while you are in a menu (never in a world).
 */
public final class WarmUp {
   private static final String[] CLASSES = {
      "com.turtmod.ui.menu.TurtMenuScreen", "com.turtmod.ui.menu.TurtPauseScreen", "com.turtmod.ui.menu.MenuSearch",
      "com.turtmod.ui.menu.MenuModules", "com.turtmod.ui.menu.MenuPreviews", "com.turtmod.ui.menu.ModsScreen",
      "com.turtmod.ui.menu.ModConfigScreens", "com.turtmod.ui.menu.QuickSearchScreen", "com.turtmod.ui.menu.Paint",
      "com.turtmod.ui.shell.ShellScreen", "com.turtmod.ui.shell.home.HomeScreen", "com.turtmod.ui.shell.ShellIcons",
      "com.turtmod.ui.shell.ShellPalette", "com.turtmod.ui.shell.worlds.WorldsScreen", "com.turtmod.ui.kit.Kit",
      "com.turtmod.ui.kit.PixelBox", "com.turtmod.ui.kit.Tokens", "com.turtmod.ui.kit.ScaledScreen",
      "com.turtmod.ui.ForeignButtons", "com.turtmod.hud.HudEditorScreen", "com.turtmod.config.TurtModConfigScreenFactory"};

   private static long titleSince;
   private static boolean classesDone, indexDone;

   private WarmUp() {
   }

   /** Called every client tick. */
   public static void tick(class_310 mc) {
      reduceFpsOnce(mc);
      if (indexDone) return;
      if (mc.field_1687 != null || mc.field_1755 == null) {   // in a world or no screen: wait for the next menu
         titleSince = 0;
         return;
      }
      long now = System.currentTimeMillis();
      if (titleSince == 0) titleSince = now;
      if (now - titleSince < 3000L) return;   // let the title screen settle first
      if (!classesDone) {
         classesDone = true;
         ClassLoader cl = WarmUp.class.getClassLoader();
         TurtAsync.IO.execute(() -> {
            long t0 = System.nanoTime();
            for (String c : CLASSES) {
               try {
                  Class.forName(c, false, cl);
               } catch (Throwable ignored) {
               }
            }
            TurtLogger.debug("Warm-up: menu classes loaded in " + (System.nanoTime() - t0) / 1_000_000 + " ms");
         });
         return;
      }
      Guard.run("warmup", () -> indexDone = com.turtmod.ui.menu.TurtMenuScreen.warmIndexStep(mc.field_1755));
   }

   /**
    * Once ever: vanilla's "Reduce FPS" (inactivity FPS limit) from AFK to Minimized. AFK caps your FPS while you
    * stand still, which feels like lag; Minimized only caps it when the window is minimized. If you change it later,
    * it's never touched again.
    */
   private static boolean reduceChecked;

   private static void reduceFpsOnce(class_310 mc) {
      if (reduceChecked) return;
      com.turtmod.config.TurtModConfig c = com.turtmod.TurtModClient.getConfig();
      if (c == null || mc.field_1690 == null) return;
      reduceChecked = true;
      if (!c.misc.vanillaPauseDefaulted) {   // once: back to vanilla's pause layout (the user asked for it)
         c.misc.vanillaPauseDefaulted = true;
         c.misc.turtPauseScreen = false;
         com.turtmod.config.ConfigManager.save(c);
      }
      if (c.misc.reduceFpsDefaulted) return;
      c.misc.reduceFpsDefaulted = true;
      try {
         var opt = mc.field_1690.method_61970();
         if (opt.method_41753() == net.minecraft.class_9927.field_52744) {   // AFK (the game's default)
            opt.method_41748(net.minecraft.class_9927.field_52743);
            mc.field_1690.method_1640();
         }
      } catch (RuntimeException e) {
         TurtLogger.error("Could not set Reduce FPS: " + e);
      }
      com.turtmod.config.ConfigManager.save(c);
   }
}
