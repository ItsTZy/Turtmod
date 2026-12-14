package com.turtmod.hud;

import com.turtmod.config.TurtModConfig;
import com.turtmod.ui.menu.Paint;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.class_1109;
import net.minecraft.class_1661;
import net.minecraft.class_1792;
import net.minecraft.class_1799;
import net.minecraft.class_2960;
import net.minecraft.class_310;
import net.minecraft.class_327;
import net.minecraft.class_332;
import net.minecraft.class_7923;

/**
 * Item Counter: how many of each PvP item you carry (inventory + offhand), as icons with counts.
 * A normal HUD-editor element (drag / scroll to resize), column or row. Yellow at or below the low limit,
 * red at 0, optional ping when a tracked item runs out. Counted once per game tick.
 */
public final class ItemCounterFeature {
   /** item id, extra id counted together (or null). */
   private static final String[][] ITEMS = {
      {"totem_of_undying", null}, {"end_crystal", null}, {"obsidian", null}, {"respawn_anchor", null},
      {"glowstone", null}, {"golden_apple", "enchanted_golden_apple"}, {"ender_pearl", null}, {"wind_charge", null},
      {"cobweb", null}, {"splash_potion", null}, {"experience_bottle", null}, {"arrow", "spectral_arrow"}};
   private static final Map<String, class_1799> ICONS = new HashMap<>();
   private static final int[] COUNTS = new int[ITEMS.length];
   private static final int[] LAST = new int[ITEMS.length];
   private static long countedTick = Long.MIN_VALUE;
   private static final int CELL_W = 34, CELL_H = 18, PAD = 2;

   private ItemCounterFeature() {
   }

   private static boolean shown(TurtModConfig c, int i) {
      return switch (i) {
         case 0 -> c.hud.itemCounterTotems;
         case 1 -> c.hud.itemCounterCrystals;
         case 2 -> c.hud.itemCounterObsidian;
         case 3 -> c.hud.itemCounterAnchors;
         case 4 -> c.hud.itemCounterGlowstone;
         case 5 -> c.hud.itemCounterGapples;
         case 6 -> c.hud.itemCounterPearls;
         case 7 -> c.hud.itemCounterWindCharges;
         case 8 -> c.hud.itemCounterCobwebs;
         case 9 -> c.hud.itemCounterPotions;
         case 10 -> c.hud.itemCounterXpBottles;
         default -> c.hud.itemCounterArrows;
      };
   }

   private static class_1799 icon(String id) {
      return ICONS.computeIfAbsent(id, k -> class_7923.field_41178.method_10223(class_2960.method_60656(k))
         .map(r -> new class_1799(r.comp_349())).orElse(class_1799.field_8037));
   }

   private static void count(class_310 mc, TurtModConfig cfg) {
      long tick = mc.field_1724.field_6012;
      if (tick == countedTick) return;
      countedTick = tick;
      System.arraycopy(COUNTS, 0, LAST, 0, COUNTS.length);
      java.util.Arrays.fill(COUNTS, 0);
      class_1661 inv = mc.field_1724.method_31548();
      class_1792[] a = new class_1792[ITEMS.length], b = new class_1792[ITEMS.length];
      for (int i = 0; i < ITEMS.length; i++) {
         a[i] = icon(ITEMS[i][0]).method_7909();
         b[i] = ITEMS[i][1] == null ? null : icon(ITEMS[i][1]).method_7909();
      }
      for (int s = 0; s < inv.method_5439(); s++) {   // main + armor + offhand
         class_1799 st = inv.method_5438(s);
         if (st.method_7960()) continue;
         class_1792 it = st.method_7909();
         for (int i = 0; i < ITEMS.length; i++) {
            if (it == a[i] || it == b[i]) COUNTS[i] += st.method_7947();
         }
      }
      if (cfg.hud.itemCounterSound && countedTick > 0) {
         for (int i = 0; i < ITEMS.length; i++) {
            if (shown(cfg, i) && LAST[i] > 0 && COUNTS[i] == 0) {
               class_7923.field_41172.method_10223(class_2960.method_60656("block.note_block.bass"))
                  .ifPresent(e -> mc.method_1483().method_4873(class_1109.method_4758(e.comp_349(), 0.6F)));
               break;
            }
         }
      }
   }

   private static int visible(class_310 mc, TurtModConfig cfg, boolean editing) {
      int n = 0;
      for (int i = 0; i < ITEMS.length; i++) {
         if (shown(cfg, i) && (editing || cfg.hud.itemCounterShowZero || COUNTS[i] > 0)) n++;
      }
      return n;
   }

   private static boolean editing(class_310 mc) {
      return mc.field_1755 instanceof HudEditorScreen;
   }

   private static int rawW(int n, TurtModConfig cfg) {
      return cfg.hud.itemCounterHorizontal ? n * CELL_W + PAD * 2 : CELL_W + PAD * 2;
   }

   private static int rawH(int n, TurtModConfig cfg) {
      return cfg.hud.itemCounterHorizontal ? CELL_H + PAD * 2 : n * CELL_H + PAD * 2;
   }

   private static float scale(TurtModConfig cfg) {
      return Math.max(25, Math.min(400, cfg.hud.itemCounterScalePercent)) / 100f;
   }

   public static int getScaledWidth(class_310 mc, TurtModConfig cfg) {
      int n = mc.field_1724 == null ? 1 : Math.max(1, visible(mc, cfg, editing(mc)));
      return Math.round(rawW(n, cfg) * scale(cfg));
   }

   public static int getScaledHeight(class_310 mc, TurtModConfig cfg) {
      int n = mc.field_1724 == null ? 1 : Math.max(1, visible(mc, cfg, editing(mc)));
      return Math.round(rawH(n, cfg) * scale(cfg));
   }

   /** On-screen top-left. Not moved yet (-1) = just right of the hotbar, sitting on the bottom. */
   /** Items the box is sized for in the HUD editor (every tracked item). */
   private static int fullCount(TurtModConfig cfg) {
      int n = 0;
      for (int i = 0; i < ITEMS.length; i++) if (shown(cfg, i)) n++;
      return Math.max(1, n);
   }

   /** Top-left of the FULL box (same as the HUD editor box), so the counter never jumps when items come and go. */
   private static int fullX(class_310 mc, TurtModConfig cfg) {
      int w = Math.round(rawW(fullCount(cfg), cfg) * scale(cfg));
      if (cfg.hud.itemCounterX < 0) return mc.method_22683().method_4486() / 2 + 91 + 6;
      return HudEditorFeature.placeX(mc, cfg.hud.itemCounterX, w);
   }

   private static int fullY(class_310 mc, TurtModConfig cfg) {
      int h = Math.round(rawH(fullCount(cfg), cfg) * scale(cfg));
      if (cfg.hud.itemCounterY < 0) return mc.method_22683().method_4502() - 2 - h;
      return HudEditorFeature.placeY(mc, cfg.hud.itemCounterY, h);
   }

   /** Shown items stick to the side of the full box nearest the screen edge (bottom half = bottom, right half = right). */
   public static int displayX(class_310 mc, TurtModConfig cfg) {
      int x = fullX(mc, cfg);
      if (!cfg.hud.itemCounterHorizontal || editing(mc)) return x;
      int full = Math.round(rawW(fullCount(cfg), cfg) * scale(cfg)), cur = getScaledWidth(mc, cfg);
      return x + full / 2 > mc.method_22683().method_4486() / 2 ? x + full - cur : x;
   }

   public static int displayY(class_310 mc, TurtModConfig cfg) {
      int y = fullY(mc, cfg);
      if (cfg.hud.itemCounterHorizontal || editing(mc)) return y;
      int full = Math.round(rawH(fullCount(cfg), cfg) * scale(cfg)), cur = getScaledHeight(mc, cfg);
      return y + full / 2 > mc.method_22683().method_4502() / 2 ? y + full - cur : y;
   }

   public static void render(class_332 ctx, class_310 mc, TurtModConfig cfg) {
      if (!cfg.misc.enabled || !cfg.hud.itemCounter || mc.field_1724 == null) return;
      count(mc, cfg);
      boolean edit = editing(mc);
      int n = visible(mc, cfg, edit);
      if (n == 0) return;
      class_327 f = mc.field_1772;
      float s = scale(cfg);
      int x = displayX(mc, cfg);
      int y = displayY(mc, cfg);
      ctx.method_51448().pushMatrix();
      ctx.method_51448().translate(x, y);
      ctx.method_51448().scale(s, s);
      drawCells(ctx, mc, cfg, COUNTS, edit, n);
      ctx.method_51448().popMatrix();
   }

   /** The counter box itself, drawn at the current origin (unscaled). Shared by the HUD and the menu preview. */
   private static void drawCells(class_332 ctx, class_310 mc, TurtModConfig cfg, int[] counts, boolean edit, int n) {
      class_327 f = mc.field_1772;
      if (!CustomThemeRenderer.isTransparentTextMode(cfg)) {   // the theme's box (colour, opacity, border), like every TurtMod HUD
         CustomThemeRenderer.renderThemedBox(ctx, 0, 0, rawW(n, cfg), rawH(n, cfg), cfg);
      }
      int cx = PAD, cy = PAD;
      for (int i = 0; i < ITEMS.length; i++) {
         if (!shown(cfg, i) || (!edit && !cfg.hud.itemCounterShowZero && counts[i] <= 0)) continue;
         ctx.method_51427(icon(ITEMS[i][0]), cx, cy + 1);
         if (cfg.hud.itemCounterCooldowns && mc.field_1724 != null) {   // vanilla-style shading while the item is on cooldown
            float cd = mc.field_1724.method_7357().method_7905(icon(ITEMS[i][0]), 0f);
            if (cd > 0f) {
               int h = Math.round(16 * cd);
               ctx.method_25294(cx, cy + 1 + 16 - h, cx + 16, cy + 17, 0x7FFFFFFF);
            }
         }
         String c = CustomThemeRenderer.num(counts[i]);
         int col = counts[i] == 0 ? 0xFFFF6B6B : (counts[i] <= cfg.hud.itemCounterLowAt ? 0xFFFFD54A : CustomThemeRenderer.getTextColor(cfg));
         CustomThemeRenderer.drawHudLabel(ctx, f, c, cx + CELL_W - 1 - CustomThemeRenderer.textWidth(f, c, cfg), cy + 5, col, cfg);
         if (cfg.hud.itemCounterHorizontal) cx += CELL_W;
         else cy += CELL_H;
      }
   }

   private static final int[] SAMPLE = {4, 64, 128, 6, 32, 9, 14, 0, 16, 3, 40, 0};

   /** Menu preview: the real counter (your inventory in a world, a PvP kit in the main menu), centred in the box. */
   public static void renderPreview(class_332 ctx, class_310 mc, TurtModConfig cfg, int bx, int by, int bw, int bh) {
      int[] counts = SAMPLE;
      if (mc.field_1724 != null) {
         count(mc, cfg);
         counts = COUNTS;
      }
      int n = 0;
      for (int i = 0; i < ITEMS.length; i++) if (shown(cfg, i) && (cfg.hud.itemCounterShowZero || counts[i] > 0)) n++;
      if (n == 0) return;
      float s = Math.min(scale(cfg), Math.min((bw - 8) / (float) rawW(n, cfg), (bh - 8) / (float) rawH(n, cfg)));
      ctx.method_51448().pushMatrix();
      ctx.method_51448().translate(bx + (bw - rawW(n, cfg) * s) / 2f, by + (bh - rawH(n, cfg) * s) / 2f);
      ctx.method_51448().scale(s, s);
      drawCells(ctx, mc, cfg, counts, false, n);
      ctx.method_51448().popMatrix();
   }
}
