package com.turtmod.utils;

import net.minecraft.class_310;

/**
 * Hidden detail budget (no setting, never shown): when your FPS stays under 80% of your cap (60 when the cap is
 * unlimited) for 2 s in a world, a few optional TurtMod visuals step down one level; after 10 s of good FPS they come
 * back. Level 1 = hitbox gradients use fewer segments, fewer damage numbers on screen at once.
 */
public final class DetailBudget {
   private static int level;
   private static long badSince, goodSince;

   private DetailBudget() {
   }

   /** 0 = full detail, 1 = reduced. */
   public static int level() {
      return level;
   }

   /** Called every client tick. */
   public static void tick(class_310 mc) {
      if (mc.field_1687 == null || mc.field_1755 != null) {   // menus: nothing to protect
         badSince = goodSince = 0;
         return;
      }
      int cap = mc.field_1690.method_42524().method_41753();
      int target = cap >= 260 ? 60 : Math.min(cap, 240);
      boolean bad = mc.method_47599() < target * 0.8f;
      long now = System.currentTimeMillis();
      if (bad) {
         goodSince = 0;
         if (badSince == 0) badSince = now;
         if (level == 0 && now - badSince > 2000L) level = 1;
      } else {
         badSince = 0;
         if (goodSince == 0) goodSince = now;
         if (level == 1 && now - goodSince > 10_000L) level = 0;
      }
   }
}
