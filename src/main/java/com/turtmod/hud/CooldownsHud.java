package com.turtmod.hud;

import com.turtmod.config.TurtModConfig;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.class_1792;
import net.minecraft.class_1796;
import net.minecraft.class_1799;
import net.minecraft.class_1802;
import net.minecraft.class_310;
import net.minecraft.class_327;
import net.minecraft.class_332;
import net.minecraft.class_746;

/**
 * Cooldowns: pearl / wind charge / chorus fruit / shield / mace... as small icons with a shrinking shade and the
 * seconds left, ONLY while something is cooling down (class_1796 = item cooldowns, method_7905 = progress 1 -> 0).
 */
public final class CooldownsHud {
   private CooldownsHud() {
   }

   private static final int CELL = 20, GAP = 2;
   private static class_1799[] items;
   private static final float[] ESTIMATE_TOTAL = new float[16];
   private static final long[] STARTED = new long[16];

   public static boolean enabled(TurtModConfig c) {
      return c != null && c.misc.enabled && c.hud.cooldownsHud;
   }

   private static class_1799[] items() {
      if (items == null) {   // built on first use (never in a static initializer)
         class_1792[] list = {class_1802.field_8634, class_1802.field_49098, class_1802.field_8233, class_1802.field_8255, class_1802.field_49814,
            class_1802.field_8288, class_1802.field_8463};
         items = new class_1799[list.length];
         for (int i = 0; i < list.length; i++) items[i] = new class_1799(list[i]);
      }
      return items;
   }

   private static float scale(TurtModConfig c) {
      return CustomThemeRenderer.getHudScale(c, c.hud.cooldownsScalePercent);
   }

   public static int getScaledWidth(TurtModConfig c) {
      return Math.round((CELL * 4 + GAP * 3) * scale(c));
   }

   public static int getScaledHeight(TurtModConfig c) {
      return Math.round((CELL + 10) * scale(c));
   }

   public static int x(class_310 mc, TurtModConfig c) {
      if (c.hud.cooldownsX < 0) return mc.method_22683().method_4486() / 2 + 100;
      return HudEditorFeature.placeX(mc, c.hud.cooldownsX, getScaledWidth(c));
   }

   public static int y(class_310 mc, TurtModConfig c) {
      if (c.hud.cooldownsY < 0) return mc.method_22683().method_4502() - 54;
      return HudEditorFeature.placeY(mc, c.hud.cooldownsY, getScaledHeight(c));
   }

   public static void render(class_332 ctx, class_310 mc, TurtModConfig c) {
      if (!enabled(c)) return;
      boolean sample = HudPanelsFeature.editing(mc);
      class_746 p = mc.field_1724;
      if (!sample && (p == null || mc.field_1690.field_1842)) return;
      class_1799[] all = items();
      List<Integer> show = new ArrayList<>(4);
      float[] prog = new float[all.length];
      long now = System.currentTimeMillis();
      if (sample) {
         show.add(0);
         show.add(1);
         prog[0] = 0.6f;
         prog[1] = 0.25f;
      } else {
         class_1796 cd = p.method_7357();
         for (int i = 0; i < all.length; i++) {
            if (cd.method_7904(all[i])) {
               prog[i] = cd.method_7905(all[i], 0f);
               if (STARTED[i] == 0 || prog[i] > ESTIMATE_TOTAL[i] + 0.05f) {   // a new cooldown: remember when it began
                  STARTED[i] = now;
                  ESTIMATE_TOTAL[i] = prog[i];
               }
               show.add(i);
            } else {
               STARTED[i] = 0;
            }
         }
      }
      if (show.isEmpty()) return;
      int x = x(mc, c), y = y(mc, c);
      float s = scale(c);
      class_327 f = mc.field_1772;
      ctx.method_51448().pushMatrix();
      ctx.method_51448().translate((float) x, (float) y);
      ctx.method_51448().scale(s, s);
      int cx = 0;
      for (int i : show) {
         CustomThemeRenderer.renderSlotCell(ctx, cx, 0, CELL, CELL, c, true);
         ctx.method_51427(all[i], cx + 2, 2);
         float pr = prog[i];
         if (c.hud.cooldownsCircle) {   // edge style: the time left runs clockwise round the border (max 4 fills)
            int per = (CELL - 1) * 4;
            int left = Math.round(per * pr), seg = CELL - 1, col = 0xE6FFFFFF;
            int top = Math.min(left, seg);
            if (top > 0) ctx.method_25294(cx, 0, cx + top, 1, col);
            int right = Math.min(Math.max(0, left - seg), seg);
            if (right > 0) ctx.method_25294(cx + CELL - 1, 0, cx + CELL, right, col);
            int bottom = Math.min(Math.max(0, left - 2 * seg), seg);
            if (bottom > 0) ctx.method_25294(cx + CELL - bottom, CELL - 1, cx + CELL, CELL, col);
            int leftSide = Math.min(Math.max(0, left - 3 * seg), seg);
            if (leftSide > 0) ctx.method_25294(cx, CELL - leftSide, cx + 1, CELL, col);
         } else {
            int shade = Math.round(CELL * pr);
            ctx.method_25294(cx, CELL - shade, cx + CELL, CELL, 0x99000000);   // shade drains as it cools
         }
         // seconds left, from how fast the shade has been going down
         String secs = "";
         if (!sample && STARTED[i] > 0 && ESTIMATE_TOTAL[i] > pr + 0.01f) {
            float rate = (ESTIMATE_TOTAL[i] - pr) / Math.max(1, now - STARTED[i]);
            secs = com.turtmod.utils.Fmt.tenths(pr / rate / 1000f);   // cached, same text as "%.1f"
         } else if (sample) {
            secs = i == 0 ? "0.6" : "0.1";
         }
         if (!secs.isEmpty()) CustomThemeRenderer.drawHudLabel(ctx, f, secs, cx + (CELL - CustomThemeRenderer.textWidth(f, secs, c)) / 2, CELL + 1, CustomThemeRenderer.getTextColor(c), c);
         cx += CELL + GAP;
      }
      ctx.method_51448().popMatrix();
   }
}
