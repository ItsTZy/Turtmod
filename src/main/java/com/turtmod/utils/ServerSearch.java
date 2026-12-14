package com.turtmod.utils;

import net.minecraft.class_2561;
import net.minecraft.class_310;
import net.minecraft.class_342;
import net.minecraft.class_437;
import net.minecraft.class_500;

/** Search box on the multiplayer screen (round 10): filters saved servers by name or address while you type. */
public final class ServerSearch {
   private ServerSearch() {
   }

   private static String query = "";
   private static Object lastScreen;

   public static String query() {
      return query;
   }

   public static void afterInit(class_310 mc, class_437 screen, int w) {
      if (!(screen instanceof class_500 mp)) return;
      if (screen != lastScreen) {   // a fresh multiplayer screen starts with an empty search (it used to keep the old one)
         lastScreen = screen;
         if (!query.isEmpty()) {
            query = "";
            try {
               ((com.turtmod.mixin.client.ServerListInvoker) ((com.turtmod.mixin.client.MultiplayerScreenAccessor) mp).turtmod$list()).turtmod$refresh();
            } catch (RuntimeException ignored) {
            }
         }
      }
      com.turtmod.config.TurtModConfig c = com.turtmod.TurtModClient.getConfig();
      if (c == null || !c.misc.enabled || !c.misc.serverSearch) {
         query = "";
         return;
      }
      class_342 box = new class_342(mc.field_1772, w - 136, 6, 128, 14, class_2561.method_43470("Search servers"));
      box.method_47404(class_2561.method_43470("Search servers"));
      box.method_1852(query);
      box.method_1863(s -> {
         query = s.trim().toLowerCase(java.util.Locale.ROOT);
         try {
            ((com.turtmod.mixin.client.ServerListInvoker) ((com.turtmod.mixin.client.MultiplayerScreenAccessor) mp).turtmod$list()).turtmod$refresh();
         } catch (RuntimeException ignored) {
         }
      });
      net.fabricmc.fabric.api.client.screen.v1.Screens.getButtons(screen).add(com.turtmod.ui.ForeignButtons.ours(box));
   }
}
