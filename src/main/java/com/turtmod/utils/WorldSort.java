package com.turtmod.utils;

import com.turtmod.TurtModClient;
import com.turtmod.config.TurtModConfig;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.class_2561;
import net.minecraft.class_310;
import net.minecraft.class_34;
import net.minecraft.class_4185;
import net.minecraft.class_437;
import net.minecraft.class_526;
import net.minecraft.class_528;

/** World list sort (round 10c): favourites first, then Last played / Name; "Favourites" shows only starred worlds. */
public final class WorldSort {
   private WorldSort() {
   }

   private static final String[] NAMES = {"Last played", "Name", "Favourites"};

   public static List<class_34> sort(List<class_34> in) {
      TurtModConfig c = TurtModClient.getConfig();
      if (c == null || !c.misc.enabled || !c.misc.worldCards || in == null) return in;
      List<String> fav = c.misc.favoriteWorlds == null ? List.of() : c.misc.favoriteWorlds;
      List<class_34> out = new ArrayList<>(in);
      if (c.misc.worldSort == 2) out.removeIf(w -> !fav.contains(w.method_248()));
      Comparator<class_34> by = c.misc.worldSort == 1
         ? Comparator.comparing(w -> w.method_252().toLowerCase(java.util.Locale.ROOT))
         : Comparator.comparingLong(w -> -w.method_249());
      out.sort(Comparator.<class_34>comparingInt(w -> fav.contains(w.method_248()) ? 0 : 1).thenComparing(by));
      return out;
   }

   /** Rebuilds the rows with the current search text (which runs the sort above). */
   public static void refresh(class_528 list) {
      class_437 s = class_310.method_1551().field_1755;
      String q = "";
      if (s instanceof class_526 sw) {
         var box = ((com.turtmod.mixin.client.SelectWorldAccessor) sw).turtmod$search();
         if (box != null) q = box.method_1882();
      }
      if (list != null) list.method_44677(q);
   }

   /** Sort button, top right of the world screen. */
   public static void afterInit(class_310 mc, class_437 screen, int w) {
      if (!(screen instanceof class_526 sw)) return;
      TurtModConfig c = TurtModClient.getConfig();
      if (c == null || !c.misc.enabled || !c.misc.worldCards) return;
      class_4185 btn = class_4185.method_46430(class_2561.method_43470("Sort: " + NAMES[Math.floorMod(c.misc.worldSort, 3)]), b -> {
         c.misc.worldSort = (c.misc.worldSort + 1) % 3;
         com.turtmod.config.ConfigManager.save(c);
         b.method_25355(class_2561.method_43470("Sort: " + NAMES[c.misc.worldSort]));
         refresh(((com.turtmod.mixin.client.SelectWorldAccessor) sw).turtmod$list());
      }).method_46434(w - 112, 6, 106, 18).method_46431();
      net.fabricmc.fabric.api.client.screen.v1.Screens.getButtons(screen).add(com.turtmod.ui.ForeignButtons.ours(btn));
   }
}
