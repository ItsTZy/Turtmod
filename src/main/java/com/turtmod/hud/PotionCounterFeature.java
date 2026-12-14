package com.turtmod.hud;

import com.turtmod.config.TurtModConfig;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.class_1293;
import net.minecraft.class_1661;
import net.minecraft.class_1799;
import net.minecraft.class_1802;
import net.minecraft.class_1844;
import net.minecraft.class_310;
import net.minecraft.class_327;
import net.minecraft.class_332;

/**
 * Potion Counter: one row per kind of splash potion in your inventory (icon + count), e.g. 32 Healing, 7 Strength.
 * Idea from uku's PotionCounter; own code. Counts the 36 main slots only (not armour / offhand), splash potions only.
 * "Keep upgrades apart" splits Healing / Healing II and marks strong ones with glowstone, long ones with redstone.
 * Effects in {@code hud.potionCounterHidden} (effect ids like "minecraft:speed") are left out.
 * The list grows away from the nearest screen edge: bottom half = upward, right half = right-aligned.
 */
public final class PotionCounterFeature {
   private static final int ROW_H = 18, PAD = 2, ICON = 16;

   private record Row(class_1799 icon, int count, int badge) { }   // badge: 0 none, 1 strong (glowstone), 2 long (redstone)

   private static final List<Row> ROWS = new ArrayList<>();
   private static long countedTick = Long.MIN_VALUE;
   private static class_1799 glowstone, redstone;

   private PotionCounterFeature() {
   }

   private static void count(class_310 mc, TurtModConfig cfg) {
      long t = mc.field_1724 == null ? 0 : mc.field_1724.field_6012;
      if (t == countedTick) return;   // once per game tick is plenty
      countedTick = t;
      ROWS.clear();
      if (mc.field_1724 == null) return;
      Map<String, Object[]> groups = new LinkedHashMap<>();   // key -> {icon, count, badge}
      class_1661 inv = mc.field_1724.method_31548();
      for (int s = 0; s < 36; s++) {
         class_1799 st = inv.method_5438(s);
         if (st.method_7960() || !st.method_31574(class_1802.field_8436)) continue;
         class_1844 pc = st.method_58694(net.minecraft.class_9334.field_49651);
         if (pc == null) continue;
         String effect = null;
         for (class_1293 e : pc.method_57397()) { effect = e.method_5579().method_55840(); break; }
         if (effect == null || cfg.hud.potionCounterHidden.contains(effect)) continue;
         String key = effect;
         int badge = 0;
         if (cfg.hud.potionCounterUpgrades) {
            String potion = pc.comp_2378().map(net.minecraft.class_6880::method_55840).orElse(effect);
            key = potion;
            badge = potion.contains("strong") ? 1 : potion.contains("long") ? 2 : 0;
         }
         Object[] g = groups.get(key);
         if (g == null) groups.put(key, new Object[]{st.method_46651(1), st.method_7947(), badge});
         else g[1] = (int) g[1] + st.method_7947();
      }
      for (Object[] g : groups.values()) ROWS.add(new Row((class_1799) g[0], (int) g[1], (int) g[2]));
   }

   private static boolean editing(class_310 mc) {
      return mc.field_1755 instanceof HudEditorScreen;
   }

   /** Rows to draw: your real potions; in the HUD editor with none in your inventory, one sample row. The editor
    *  box is always exactly what is drawn. */
   private static List<Row> rows(class_310 mc, TurtModConfig cfg) {
      if (!ROWS.isEmpty() || !editing(mc)) return ROWS;
      return sample(cfg).subList(0, 1);
   }

   private static List<Row> sample(TurtModConfig cfg) {
      List<Row> out = new ArrayList<>();
      out.add(new Row(splash(net.minecraft.class_1847.field_8980), 32, cfg.hud.potionCounterUpgrades ? 1 : 0));   // strong healing
      out.add(new Row(splash(net.minecraft.class_1847.field_8965), 7, cfg.hud.potionCounterUpgrades ? 2 : 0));    // long strength
      out.add(new Row(splash(net.minecraft.class_1847.field_9005), 1, 0));                                       // swiftness
      return out;
   }

   private static class_1799 splash(net.minecraft.class_6880<net.minecraft.class_1842> potion) {
      return class_1844.method_57400(class_1802.field_8436, potion);
   }

   private static int textW(class_327 f, TurtModConfig cfg) {
      return CustomThemeRenderer.textWidth(f, "999", cfg);
   }

   private static int rawW(class_310 mc, TurtModConfig cfg) {
      return PAD * 2 + ICON + 3 + textW(mc.field_1772, cfg) + (cfg.hud.potionCounterUpgrades ? 10 : 0);
   }

   private static int rawH(int n) {
      return PAD * 2 + Math.max(1, n) * ROW_H - 2;
   }

   private static float scale(TurtModConfig cfg) {
      return Math.max(25, Math.min(400, cfg.hud.potionCounterScalePercent)) / 100f;
   }

   private static int fullRows(class_310 mc, TurtModConfig cfg) {
      return Math.max(1, rows(mc, cfg).size());
   }

   public static int getScaledWidth(class_310 mc, TurtModConfig cfg) {
      return Math.round(rawW(mc, cfg) * scale(cfg));
   }

   public static int getScaledHeight(class_310 mc, TurtModConfig cfg) {
      return Math.round(rawH(editing(mc) ? fullRows(mc, cfg) : rows(mc, cfg).size()) * scale(cfg));
   }

   /** Top-left. Not moved yet (-1) = top-left corner, like PotionCounter's (5, 5). */
   public static int displayX(class_310 mc, TurtModConfig cfg) {
      if (cfg.hud.potionCounterX < 0) return 5;
      return HudEditorFeature.placeX(mc, cfg.hud.potionCounterX, getScaledWidth(mc, cfg));
   }

   public static int displayY(class_310 mc, TurtModConfig cfg) {
      int full = Math.round(rawH(fullRows(mc, cfg)) * scale(cfg));
      int y = cfg.hud.potionCounterY < 0 ? 5 : HudEditorFeature.placeY(mc, cfg.hud.potionCounterY, full);
      if (editing(mc)) return y;
      boolean bottom = y + full / 2 > mc.method_22683().method_4502() / 2;   // bottom half: grow upward from the box's bottom
      return bottom ? y + full - getScaledHeight(mc, cfg) : y;
   }

   public static void render(class_332 ctx, class_310 mc, TurtModConfig cfg) {
      if (!cfg.misc.enabled || !cfg.hud.potionCounter || mc.field_1724 == null) return;
      count(mc, cfg);
      List<Row> rows = rows(mc, cfg);
      if (rows.isEmpty()) return;
      float s = scale(cfg);
      int x = displayX(mc, cfg), y = displayY(mc, cfg);
      boolean right = x + getScaledWidth(mc, cfg) / 2 > mc.method_22683().method_4486() / 2;
      ctx.method_51448().pushMatrix();
      ctx.method_51448().translate(x, y);
      ctx.method_51448().scale(s, s);
      draw(ctx, mc, cfg, rows, right);
      ctx.method_51448().popMatrix();
   }

   /** The box at the current origin (unscaled). Shared by the HUD and the menu preview. */
   private static void draw(class_332 ctx, class_310 mc, TurtModConfig cfg, List<Row> rows, boolean right) {
      class_327 f = mc.field_1772;
      int w = rawW(mc, cfg), h = rawH(rows.size());
      if (!CustomThemeRenderer.isTransparentTextMode(cfg)) CustomThemeRenderer.renderThemedBox(ctx, 0, 0, w, h, cfg);
      if (glowstone == null) {
         glowstone = new class_1799(class_1802.field_8601);
         redstone = new class_1799(class_1802.field_8725);
      }
      int y = PAD;
      for (Row r : rows) {
         String c = CustomThemeRenderer.num(r.count());
         int tw = CustomThemeRenderer.textWidth(f, c, cfg);
         int col = r.count() <= cfg.hud.itemCounterLowAt ? 0xFFFFD54A : CustomThemeRenderer.getTextColor(cfg);
         // right half of the screen: icon on the right edge, number to its left (mirrors the left layout)
         int iconX = right ? w - PAD - ICON : PAD;
         ctx.method_51427(r.icon(), iconX, y);
         if (r.badge() != 0) {   // small glowstone / redstone in the icon's corner
            ctx.method_51448().pushMatrix();
            ctx.method_51448().translate(right ? iconX - 9 : iconX + ICON + 1, y + 4);
            ctx.method_51448().scale(0.5f, 0.5f);
            ctx.method_51427(r.badge() == 1 ? glowstone : redstone, 0, 0);
            ctx.method_51448().popMatrix();
         }
         int badgeW = cfg.hud.potionCounterUpgrades ? 10 : 0;
         int tx = right ? iconX - 3 - badgeW - tw : iconX + ICON + 3 + badgeW;
         CustomThemeRenderer.drawHudLabel(ctx, f, c, tx, y + 4, col, cfg);
         y += ROW_H;
      }
   }

   /** Menu preview: the sample list, centred in the preview box. */
   public static void renderPreview(class_332 ctx, class_310 mc, TurtModConfig cfg, int bx, int by, int bw, int bh) {
      List<Row> rows = sample(cfg);
      float s = Math.min(2f, Math.min(bw / (float) (rawW(mc, cfg) + 8), bh / (float) (rawH(rows.size()) + 8)));
      ctx.method_51448().pushMatrix();
      ctx.method_51448().translate(bx + bw / 2f - rawW(mc, cfg) * s / 2f, by + bh / 2f - rawH(rows.size()) * s / 2f);
      ctx.method_51448().scale(s, s);
      draw(ctx, mc, cfg, rows, false);
      ctx.method_51448().popMatrix();
   }
}
