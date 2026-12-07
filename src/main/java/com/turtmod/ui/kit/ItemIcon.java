package com.turtmod.ui.kit;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.class_1792;
import net.minecraft.class_1799;
import net.minecraft.class_1802;
import net.minecraft.class_2960;
import net.minecraft.class_332;
import net.minecraft.class_6880;
import net.minecraft.class_7923;

/**
 * Real Minecraft items as UI icons, drawn at a whole-pixel scale (every item texel = the same number of screen
 * pixels) and centred in a box, so they never look smeared like an emoji.
 */
public final class ItemIcon {
   private ItemIcon() {
   }

   private static final Map<String, class_1799> CACHE = new HashMap<>();

   public static class_1799 stack(String id) {
      return CACHE.computeIfAbsent(id, k -> {
         class_1792 item = class_7923.field_41178.method_10223(class_2960.method_60656(k)).map(class_6880.class_6883::comp_349).orElse(null);
         return item == null || item == class_1802.field_8162 ? class_1799.field_8037 : new class_1799(item);
      });
   }

   /** Draws item {@code id} as large as fits in a {@code box} x {@code box} square (GUI px) at an exact pixel scale. */
   public static void draw(class_332 ctx, String id, float x, float y, float box) {
      draw(ctx, stack(id), x, y, box);
   }

   public static void draw(class_332 ctx, class_1799 st, float x, float y, float box) {
      if (st == null || st.method_7960()) return;
      float s = com.turtmod.ui.menu.Paint.px();
      int m = Math.max(1, (int) Math.floor(box * s / 16f));   // device pixels per item texel
      float size = 16f * m / s;                                // drawn size in GUI px
      float k = size / 16f;
      float ox = x + (box - size) / 2f, oy = y + (box - size) / 2f;
      ctx.method_51448().pushMatrix();
      ctx.method_51448().translate(Math.round(ox * s) / s, Math.round(oy * s) / s);
      ctx.method_51448().scale(k, k);
      ctx.method_51427(st, 0, 0);
      ctx.method_51448().popMatrix();
   }
}
