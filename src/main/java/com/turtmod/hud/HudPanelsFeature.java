package com.turtmod.hud;

import com.turtmod.config.TurtModConfig;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.class_1074;
import net.minecraft.class_10799;
import net.minecraft.class_1291;
import net.minecraft.class_1292;
import net.minecraft.class_1293;
import net.minecraft.class_1304;
import net.minecraft.class_1799;
import net.minecraft.class_2561;
import net.minecraft.class_2960;
import net.minecraft.class_310;
import net.minecraft.class_329;
import net.minecraft.class_332;
import net.minecraft.class_3532;

public final class HudPanelsFeature {
   private static final int SLOT_SIZE = 18;
   private static final int GAP = 2;
   private static final int ARMOR_SLOT_GAP = 3;
   private static final int PANEL_PADDING = 4;
   private static final int TITLE_HEIGHT = 0;
   private static final int ARMOR_TEXT_WIDTH = 24;
   private static final int ARMOR_DURABILITY_GAP = 4;
   // Icons-only layout mirrors the Inventory HUD exactly for a clean, consistent look: an 18px slot on
   // a 20px pitch (a neat 2px gap), 4px panel padding, the 16px icon drawn at slot+1,+1, and a themed
   // panel background behind it. (Was a bespoke 22px bubble offset outside the panel — it never lined up
   // with the panel edge/screen corner.)
   // Match the Inventory HUD slots EXACTLY (InventoryHudFeature: SLOT 18, GAP 2 -> pitch 20, PANEL_PADDING 4).
   // The old cramped 1px gap/pad made the accent slot outlines merge into an ugly block.
   private static final int POTION_SLOT = 18;
   private static final int POTION_SLOT_PITCH_BASE = 20; // 2px gap, same as the inv HUD (+ the user's Gap)
   /** Potion HUD "Gap Between Effects" (px, can be negative) added to every style's spacing. */
   private static int potionGap() {
      TurtModConfig c = com.turtmod.TurtModClient.getConfig();
      return c == null ? 0 : Math.max(-2, Math.min(16, c.hud.potionGap));
   }
   private static int potionSlotPitch() { return POTION_SLOT_PITCH_BASE + potionGap(); }
   private static int vanPitch() { return VAN_PITCH_BASE + potionGap(); }
   private static int cardGap() { return Math.max(0, CARD_GAP_BASE + potionGap()); }
   private static final int POTION_PAD = 4;         // 4px panel padding, same as the inv HUD
   private static final int POTION_CELL_WIDTH = potionSlotPitch();
   private static final int POTION_CELL_HEIGHT = potionSlotPitch();
   private static final int POTION_MAX_SIMPLE_EFFECTS = 8;
   private static final int POTION_FULL_COL_WIDTH = 132;
   private static final int POTION_FULL_ROW_H = 22;
   private static final int POTION_COMPACT_COL_WIDTH = 116;
   private static final int POTION_COMPACT_ROW_H = 18;
   // Vanilla hotbar tray sprite (class_329.field_45310 = "hud/hotbar"), 182x22, registered as a
   // nine-slice sprite so it stretches cleanly to any width without distorting the slot dividers.
   private static final class_2960 HOTBAR_SPRITE = class_2960.method_60656("hud/hotbar");
   private static final int HOTBAR_STEP = 20;
   private static final int HOTBAR_HEIGHT = 22;
   private static final class_1304[] ARMOR_ORDER;

   private HudPanelsFeature() {
   }

   public static void render(class_332 context, class_310 client, TurtModConfig config) {
      if (client.field_1724 != null && config.misc.enabled) {
         // In the HUD editor an empty HUD shows sample content (Lunar style), so you can still place it
         if (config.hud.movableArmorHud && ((hasArmorHudItems(client, config) && (!config.hud.armorHudHideNoArmor || wearsArmor(client))) || editing(client))) {
            renderArmorHud(context, client, config);
         }

         if (config.hud.movablePotionHud && (!client.field_1724.method_6026().isEmpty() || editing(client))) {
            renderPotionHud(context, client, config);
         }

         if (config.combat.compactHeartsMode) {
            renderCompactHearts(context, client, config);
         }

      }
   }

   /** In game the armor HUD is hidden right now ("Hide When No Armor" and nothing worn): the editor says so. */
   static boolean armorHiddenNow(class_310 client, TurtModConfig config) {
      return client.field_1724 != null && config.hud.armorHudHideNoArmor && !wearsArmor(client);
   }

   private static boolean wearsArmor(class_310 client) {
      for (class_1304 slot : ARMOR_ORDER) if (!client.field_1724.method_6118(slot).method_7960()) return true;
      return false;
   }

   private static boolean hasArmorHudItems(class_310 client, TurtModConfig config) {
      if (client.field_1724 == null) {
         return false;
      } else {
         for(class_1304 slot : ARMOR_ORDER) {
            if (!client.field_1724.method_6118(slot).method_7960()) {
               return true;
            }
         }

         if (config.hud.armorHudShowOffhand && !client.field_1724.method_6079().method_7960()) {
            return true;
         }

         return config.hud.armorHudShowMainHand && !client.field_1724.method_6047().method_7960();
      }
   }

   private static boolean isHotbarTray(TurtModConfig config) {
      return config.hud.armorHudStyle == TurtModConfig.ArmorHudStyle.HOTBAR || config.hud.armorHudHotbarStyle;
   }

   static void renderArmorHud(class_332 context, class_310 client, TurtModConfig config) {
      int x = HudEditorFeature.placeX(client, config.hud.armorHudX, getArmorHudScaledWidth(config));
      int y = HudEditorFeature.placeY(client, config.hud.armorHudY, getArmorHudScaledHeight(config));
      float scale = CustomThemeRenderer.getHudScale(config, config.hud.armorHudScalePercent);
      List<class_1799> stacks = getArmorHudStacks(client, config);
      if (stacks.isEmpty()) {
         return;
      }
      if (config.hud.armorHudSplit && !editing(client)) {
         renderArmorSplit(context, client, config, stacks, scale);
         return;
      }
      ArmorLayout L = armorLayout(config, stacks);
      int scaledWidth = client.method_22683().method_4486();
      int scaledHeight = client.method_22683().method_4502();
      // Placed against an edge from the main menu (sample armor, other size): keep it on that edge in game too.
      int realW = Math.round((float)L.width * scale), realH = Math.round((float)L.height * scale);
      int sampleW = sampleScaled(config, true), sampleH = sampleScaled(config, false);
      if (HudEditorFeature.placeX(client, config.hud.armorHudX, sampleW) + sampleW >= scaledWidth - 1) x = scaledWidth - realW;
      if (HudEditorFeature.placeY(client, config.hud.armorHudY, sampleH) + sampleH >= scaledHeight - 1) y = scaledHeight - realH;
      x = Math.max(0, Math.min(x, scaledWidth - Math.round((float)L.width * scale)));
      y = Math.max(0, Math.min(y, scaledHeight - Math.round((float)L.height * scale)));
      drawArmorAt(context, client, config, stacks, L, x, y, scale);
   }

   /** Split mode: first half of the slots (helmet, chestplate) left of the hotbar, the rest right of it, as two
    *  horizontal strips sitting on the hotbar line. Moves out of the way of the vanilla offhand slot. */
   private static void renderArmorSplit(class_332 context, class_310 client, TurtModConfig config, List<class_1799> stacks, float scale) {
      int sw = client.method_22683().method_4486(), sh = client.method_22683().method_4502();
      int left = sw / 2 - 91 - 3, right = sw / 2 + 91 + 3;
      var p = client.field_1724;
      if (p != null && !p.method_6079().method_7960()) {
         if (p.method_6068() == net.minecraft.class_1306.field_6183) left -= 29; else right += 29;
      }
      int half = (stacks.size() + 1) / 2;
      boolean wasVertical = config.hud.armorHudVertical;
      config.hud.armorHudVertical = false;   // two rows beside the hotbar (layout reads the flag; restored below)
      try {
         for (int part = 0; part < 2; part++) {
            List<class_1799> sub = part == 0 ? stacks.subList(0, half) : stacks.subList(half, stacks.size());
            if (sub.isEmpty()) continue;
            ArmorLayout L = armorLayout(config, sub);
            int w = Math.round(L.width * scale), h = Math.round(L.height * scale);
            int x = part == 0 ? left - w : right;
            int y = sh - h;
            drawArmorAt(context, client, config, sub, L, Math.max(0, x), Math.max(0, y), scale);
         }
      } finally {
         config.hud.armorHudVertical = wasVertical;
      }
   }

   private static void drawArmorAt(class_332 context, class_310 client, TurtModConfig config, List<class_1799> stacks, ArmorLayout L, int x, int y, float scale) {
      context.method_51448().pushMatrix();
      context.method_51448().translate((float)x, (float)y);
      context.method_51448().scale(scale, scale);
      context.method_51448().translate((float)(-x), (float)(-y));
      if (!L.tray && config.hud.armorHudStyle != TurtModConfig.ArmorHudStyle.MINIMAL) {
         CustomThemeRenderer.renderThemedBox(context, x, y, L.width, L.height, config);
      }
      int trayColor = CustomThemeRenderer.applyHudOpacity(config, -1);
      if (L.tray && L.perp) {
         // One continuous vanilla hotbar tray (1:1 sprite, right cap blitted separately so the dividers keep
         // vanilla proportions), rotated 90deg when vertical. Same as ru.berdinskiybear.armorhud's HOTBAR style.
         int len = HOTBAR_HEIGHT + (stacks.size() - 1) * HOTBAR_STEP;
         context.method_51448().pushMatrix();
         if (L.vertical) {
            context.method_51448().translate((float)(x + L.slotX(0) + HOTBAR_HEIGHT), (float)(y + L.slotY(0)));
            context.method_51448().rotate((float)(Math.PI / 2.0));
         } else {
            context.method_51448().translate((float)(x + L.slotX(0)), (float)(y + L.slotY(0)));
         }
         drawTraySprite(context, len, trayColor);
         context.method_51448().popMatrix();
      }

      long now = System.currentTimeMillis();
      for(int i = 0; i < stacks.size(); ++i) {
         class_1799 stack = stacks.get(i);
         int sx = x + L.slotX(i);
         int sy = y + L.slotY(i);
         if (L.tray && !L.perp) {
            // Text sits between slots, so each slot gets its own one-slot tray.
            context.method_51448().pushMatrix();
            context.method_51448().translate((float)sx, (float)sy);
            drawTraySprite(context, HOTBAR_HEIGHT, trayColor);
            context.method_51448().popMatrix();
         } else if (!L.tray) {
            CustomThemeRenderer.renderSlotCell(context, sx, sy, 18, 18, config, !stack.method_7960());
         }
         int inset = L.tray ? 3 : 1;
         String countLabel = COUNT_LABEL.get(stack);
         if (countLabel != null) {   // arrow total / free slots: our own number, no durability extras
            context.method_51427(stack, sx + inset, sy + inset);
            context.method_51432(client.field_1772, stack, sx + inset, sy + inset, countLabel);
            continue;
         }
         if (!stack.method_7960()) {
            context.method_51427(stack, sx + inset, sy + inset);
            context.method_51431(client.field_1772, stack, sx + inset, sy + inset);
         }

         boolean low = config.hud.armorHudWarnings && isLowDurability(stack, config.hud.armorHudWarningThresholdPercent);
         String text = getDurabilityText(stack, config.hud.armorHudDurabilityMode, config.hud.armorHudShowDurability);
         int tw = text == null ? 0 : client.field_1772.method_1727(text);
         int c = L.cell;
         int tx = sx, ty = sy, wx = sx, wy = sy;
         switch (L.side) {
            case RIGHT -> {
               tx = sx + c + 2;
               ty = sy + (c - 8) / 2;
               wx = text != null ? tx + tw + 1 : sx + c + 2;
               wy = sy + (c - 8) / 2;
            }
            case LEFT -> {
               tx = sx - 2 - tw;
               ty = sy + (c - 8) / 2;
               wx = text != null ? tx - 9 : sx - 10;
               wy = sy + (c - 8) / 2;
            }
            case BOTTOM -> {
               tx = sx + (c - tw) / 2;
               ty = sy + c + 2;
               wx = sx + (c - 8) / 2;
               wy = text != null ? ty + 10 : sy + c + 2;
            }
            case TOP -> {
               tx = sx + (c - tw) / 2;
               ty = sy - 10;
               wx = sx + (c - 8) / 2;
               wy = text != null ? ty - 9 : sy - 10;
            }
         }
         if (text != null) {
            int color = low ? CustomThemeRenderer.applyHudOpacity(config, 0xFFFF5050) : armorDurabilityColor(stack, config);
            CustomThemeRenderer.drawHudLabel(context, client.field_1772, text, tx, ty, color, config);
         }
         if (low && !L.perp) {
            // badge on the slot's top corner (side of the text), never between slots
            boolean leftish = L.side == TurtModConfig.ArmorHudSide.LEFT;
            wx = leftish ? sx - 1 : sx + c - 7;
            wy = sy - 1;
         }
         if (low) {
            // smooth gentle bob (sub-pixel, eased sine), each slot slightly out of phase; still with Reduced Motion
            float bob = com.turtmod.ui.Motion.reduced() ? 0f : (float) Math.sin(now / 260.0 + i * 0.9) * 1.25f;
            context.method_51448().pushMatrix();
            context.method_51448().translate(ArmorAlert.shakeFor(stack, config), bob);
            drawWarnBadge(context, config, wx, wy);
            context.method_51448().popMatrix();
         }
      }

      context.method_51448().popMatrix();
   }

   /** Vanilla hotbar sprite at 1:1 from the current origin, {@code len} px long, with the 3 px right cap. */
   private static void drawTraySprite(class_332 context, int len, int color) {
      context.method_52708(class_10799.field_56883, HOTBAR_SPRITE, 182, 22, 0, 0, 0, 0, len - 3, HOTBAR_HEIGHT, color);
      context.method_52708(class_10799.field_56883, HOTBAR_SPRITE, 182, 22, 182 - 3, 0, len - 3, 0, 3, HOTBAR_HEIGHT, color);
   }

   /** Own 8x8 pixel warning badge: round red disc with a light "!". */
   private static final String[] WARN_BADGE = {
      "..RRRR..",
      ".RFWWFR.",
      "RFFWWFFR",
      "RFFWWFFR",
      "RFFWWFSR",
      "RFFFFFSR",
      ".RFWWSR.",
      "..RRRR.."};

   private static void drawWarnBadge(class_332 context, TurtModConfig config, int x, int y) {
      for (int row = 0; row < 8; row++) {
         String line = WARN_BADGE[row];
         int col = 0;
         while (col < 8) {
            char ch = line.charAt(col);
            int end = col + 1;
            while (end < 8 && line.charAt(end) == ch) end++;
            int argb = switch (ch) {
               case 'R' -> 0xFF8A1212;
               case 'F' -> 0xFFD42A2A;
               case 'S' -> 0xFFAE1818;
               case 'W' -> 0xFFF4DCDC;
               default -> 0;
            };
            if (argb != 0) context.method_25294(x + col, y + row, x + end, y + row + 1, CustomThemeRenderer.applyHudOpacity(config, argb));
            col = end;
         }
      }
   }

   public static int getArmorHudScaledWidth(TurtModConfig config) {
      PanelSize size = getArmorHudSize(config);
      return Math.round((float)size.width * CustomThemeRenderer.getHudScale(config, config.hud.armorHudScalePercent));
   }

   public static int getArmorHudScaledHeight(TurtModConfig config) {
      PanelSize size = getArmorHudSize(config);
      return Math.round((float)size.height * CustomThemeRenderer.getHudScale(config, config.hud.armorHudScalePercent));
   }


   /** Where every slot and its extras (durability text + warning badge) go, for all 4 sides x 2 orientations.
    *  Slots always run helmet->boots (left->right / top->bottom; "Reverse Order" flips that). Side = the side
    *  of each slot the extras sit on. When extras sit across the strip ("perp": vertical+LEFT/RIGHT,
    *  horizontal+TOP/BOTTOM) the slots stay packed; otherwise each slot's extras sit between slots. */
   private static final class ArmorLayout {
      boolean tray, vertical, perp;
      TurtModConfig.ArmorHudSide side;
      int cell, pad, width, height;
      int[] sx, sy;

      int slotX(int i) {
         return sx[i];
      }

      int slotY(int i) {
         return sy[i];
      }
   }

   /** Layout for the given stacks. Every slot gets the same number room: the widest number shown (or the sample
    *  set's, whichever is bigger), so the HUD is the same size whatever you wear. */
   private static ArmorLayout armorLayout(TurtModConfig config, List<class_1799> stacks) {
      int count = Math.max(1, stacks.size());
      ArmorLayout L = new ArmorLayout();
      L.tray = isHotbarTray(config);
      L.vertical = config.hud.armorHudVertical;
      L.side = config.hud.armorHudSide == null ? TurtModConfig.ArmorHudSide.RIGHT : config.hud.armorHudSide;
      boolean beside = L.side == TurtModConfig.ArmorHudSide.LEFT || L.side == TurtModConfig.ArmorHudSide.RIGHT;
      L.perp = L.vertical == beside;
      L.cell = L.tray ? HOTBAR_HEIGHT : 18;
      L.pad = L.tray || config.hud.armorHudStyle == TurtModConfig.ArmorHudStyle.MINIMAL ? 0 : 4;   // no box in Minimal: no padding, so it sits flush on the edge
      class_310 mc = class_310.method_1551();
      int[] ext = new int[count];
      int maxExt = 0;
      for (int i = 0; i < count; i++) {
         class_1799 st = i < stacks.size() ? stacks.get(i) : class_1799.field_8037;
         String t = getDurabilityText(st, config.hud.armorHudDurabilityMode, config.hud.armorHudShowDurability);
         int e = 0;
         if (t != null) e = 2 + (beside ? (mc != null && mc.field_1772 != null ? mc.field_1772.method_1727(t) : 18) : 9);
         // the warning sits beyond the text only across the strip; between slots it overlays the slot corner
         if (config.hud.armorHudWarnings && L.perp && isLowDurability(st, config.hud.armorHudWarningThresholdPercent)) e += (t != null ? 1 : 2) + 8;
         ext[i] = e;
         maxExt = Math.max(maxExt, e);
      }
      // never less number room than the sample set has (the main menu / editor shows it): the size stays put
      if (stacks != sampleArmor && mc != null && mc.field_1772 != null) {
         for (class_1799 st : sampleArmor(config)) {
            String t = getDurabilityText(st, config.hud.armorHudDurabilityMode, config.hud.armorHudShowDurability);
            if (t != null) maxExt = Math.max(maxExt, 2 + (beside ? mc.field_1772.method_1727(t) : 9));
         }
      }
      L.sx = new int[count];
      L.sy = new int[count];
      boolean before = L.side == TurtModConfig.ArmorHudSide.LEFT || L.side == TurtModConfig.ArmorHudSide.TOP;
      int along = 0, across;
      if (L.perp) {
         int step = L.tray ? HOTBAR_STEP : 21 + Math.max(-3, config.hud.armorHudGap);   // one continuous tray keeps vanilla's step
         for (int i = 0; i < count; i++) {
            int a = i * step, c = before ? maxExt : 0;
            L.sx[i] = L.pad + (L.vertical ? c : a);
            L.sy[i] = L.pad + (L.vertical ? a : c);
         }
         along = (count - 1) * step + L.cell;
         across = L.cell + maxExt;
      } else {
         // every slot keeps the same number room (empty ones too): the HUD's size doesn't change with what you
         // wear, so where you place it in the editor (or the main menu) is exactly where it stays in game
         for (int i = 0; i < count; i++) {
            int a = along + (before ? maxExt : 0);
            L.sx[i] = L.pad + (L.vertical ? 0 : a);
            L.sy[i] = L.pad + (L.vertical ? a : 0);
            along += L.cell + maxExt + (i < count - 1 ? 1 + Math.max(-1, config.hud.armorHudGap) : 0);
         }
         across = L.cell;
      }
      L.width = 2 * L.pad + (L.vertical ? across : along);
      L.height = 2 * L.pad + (L.vertical ? along : across);
      return L;
   }


   // ---- per-tick caches: the armor HUD's size / sample-set size / sample list were rebuilt ~6 times a frame
   private static long cacheStamp = Long.MIN_VALUE;
   private static Object cacheCfg;
   private static int cacheEdit = -1;
   private static PanelSize armorSizeCache;
   private static int sampleWCache = -1, sampleHCache = -1;
   private static List<class_1799> sampleListCache;

   private static void cacheCheck(TurtModConfig config) {
      class_310 mc = class_310.method_1551();
      long stamp = mc != null && mc.field_1724 != null ? mc.field_1724.field_6012 : System.currentTimeMillis() / 50L;
      int ed = mc != null && editing(mc) ? 1 : 0;
      if (stamp != cacheStamp || config != cacheCfg || ed != cacheEdit) {
         cacheStamp = stamp;
         cacheCfg = config;
         cacheEdit = ed;
         armorSizeCache = null;
         sampleWCache = sampleHCache = -1;
         sampleListCache = null;
         stacksCache = null;
      }
   }

   /** Scaled size of the sample set (what the main-menu editor shows). */
   private static int sampleScaled(TurtModConfig config, boolean width) {
      cacheCheck(config);
      if (sampleWCache < 0) {
         ArmorLayout L = armorLayout(config, sampleArmor(config));
         float sc = CustomThemeRenderer.getHudScale(config, config.hud.armorHudScalePercent);
         sampleWCache = Math.round((float) L.width * sc);
         sampleHCache = Math.round((float) L.height * sc);
      }
      return width ? sampleWCache : sampleHCache;
   }

   /** Real size in a world (what you wear), the sample set's in the main menu. */
   private static PanelSize getArmorHudSize(TurtModConfig config) {
      cacheCheck(config);
      if (armorSizeCache == null) armorSizeCache = getArmorHudSizeUncached(config);
      return armorSizeCache;
   }

   private static PanelSize getArmorHudSizeUncached(TurtModConfig config) {
      class_310 c = class_310.method_1551();
      List<class_1799> stacks = c != null && c.field_1724 != null ? getArmorHudStacks(c, config) : new ArrayList<>();
      if (stacks.isEmpty()) stacks = sampleArmor(config);
      ArmorLayout L = armorLayout(config, stacks);
      return new PanelSize(L.width, L.height);
   }


   /** The slots we actually draw. The offhand and main-hand slots only appear when their toggle
    *  is on AND the slot is non-empty — so a disabled or empty offhand never reserves/loads a
    *  ghost slot (the old "Reserve Offhand Space" behaviour is gone). Armor slots always show. */
   /** True while a settings-page preview box is drawn: HUDs show sample content (works outside a world too). */
   public static volatile boolean previewing;

   static boolean editing(class_310 client) {
      return previewing || client.field_1755 instanceof HudEditorScreen;
   }

   private static List<class_1799> sampleArmor;
   private static List<class_1293> sampleEffects;

   /** Preview armor (built on first use, never in a static initializer): diamond set, a bit worn. */
   private static List<class_1799> sampleArmor(TurtModConfig config) {
      cacheCheck(config);
      if (sampleListCache != null) return sampleListCache;
      if (sampleArmor == null) {
         net.minecraft.class_1792[] items = {net.minecraft.class_1802.field_8805, net.minecraft.class_1802.field_8058,
            net.minecraft.class_1802.field_8348, net.minecraft.class_1802.field_8285};
         int[] worn = {40, 120, 260, 30};
         sampleArmor = new ArrayList<>();
         for (int i = 0; i < items.length; i++) {
            class_1799 s = new class_1799(items[i]);
            s.method_7974(worn[i]);
            sampleArmor.add(s);
         }
      }
      List<class_1799> out = new ArrayList<>();
      if (config.hud.armorHudShowOffhand) out.add(new class_1799(net.minecraft.class_1802.field_8288));
      out.addAll(sampleArmor);
      if (config.hud.armorHudShowMainHand) out.add(new class_1799(net.minecraft.class_1802.field_8802));
      class_310 mc = class_310.method_1551();
      if (mc != null) addCounters(mc, config, out);
      sampleListCache = out;
      return out;
   }

   /** Preview effects for the editor when you have none. */
   private static List<class_1293> sampleEffects() {
      if (sampleEffects == null) {
         sampleEffects = new ArrayList<>();
         sampleEffects.add(new class_1293(net.minecraft.class_1294.field_5904, 20 * 90, 1));
         sampleEffects.add(new class_1293(net.minecraft.class_1294.field_5910, 20 * 45, 0));
         sampleEffects.add(new class_1293(net.minecraft.class_1294.field_5918, 20 * 180, 0));
      }
      return sampleEffects;
   }

   private static List<class_1799> getArmorHudStacks(class_310 client, TurtModConfig config) {
      if (editing(client) && !hasArmorHudItems(client, config)) return sampleArmor(config);
      cacheCheck(config);   // what you wear / hold changes at most once a tick
      if (stacksCache == null) stacksCache = getArmorHudStacksUncached(client, config);
      return stacksCache;
   }

   private static List<class_1799> stacksCache;

   private static List<class_1799> getArmorHudStacksUncached(class_310 client, TurtModConfig config) {
      List<class_1799> stacks = new ArrayList();
      if (config.hud.armorHudShowOffhand) {
         class_1799 off = client.field_1724.method_6079();
         if (!off.method_7960()) {
            stacks.add(off);
         }
      }

      for(class_1304 slot : ARMOR_ORDER) {
         if (!pieceOn(config, slot)) continue;
         class_1799 st = client.field_1724.method_6118(slot);
         if (config.hud.armorHudHideEmptySlots && st.method_7960()) continue;
         stacks.add(st);
      }

      if (config.hud.armorHudShowMainHand) {
         class_1799 main = client.field_1724.method_6047();
         if (!main.method_7960()) {
            stacks.add(main);
         }
      }

      if (config.hud.armorHudReverse) java.util.Collections.reverse(stacks);
      addCounters(client, config, stacks);
      return stacks;
   }

   /** Extra slots after the armour (Inventory HUD+ idea): total arrows and free inventory slots, drawn with a
    *  custom count label. Marker stacks are compared by identity in the draw loop. */
   private static final java.util.Map<class_1799, String> COUNT_LABEL = new java.util.WeakHashMap<>();   // ItemStack has identity equals; old markers drop on GC

   /** "Show Helmet / Chestplate / Leggings / Boots" (Inventory HUD+ per-slot visibility). */
   private static boolean pieceOn(TurtModConfig c, class_1304 slot) {
      return switch (slot) {
         case field_6169 -> c.hud.armorHudShowHelmet;
         case field_6174 -> c.hud.armorHudShowChest;
         case field_6172 -> c.hud.armorHudShowLegs;
         case field_6166 -> c.hud.armorHudShowBoots;
         default -> true;
      };
   }

   private static void addCounters(class_310 client, TurtModConfig config, List<class_1799> stacks) {
      if (!config.hud.armorHudArrowCount && !config.hud.armorHudFreeSlots) return;
      int arrows = 0, free = 0;
      var inv = client.field_1724 != null ? client.field_1724.method_31548() : null;
      if (inv != null) {
         for (int i = 0; i < 36; i++) {
            class_1799 st = inv.method_5438(i);
            if (st.method_7960()) free++;
            else if (st.method_7909() instanceof net.minecraft.class_1744) arrows += st.method_7947();
         }
         class_1799 off = client.field_1724.method_6079();
         if (off.method_7909() instanceof net.minecraft.class_1744) arrows += off.method_7947();
      } else {
         arrows = 64;
         free = 12;
      }
      if (config.hud.armorHudArrowCount && (arrows > 0 || editing(client))) {
         class_1799 m = new class_1799(net.minecraft.class_1802.field_8107);
         COUNT_LABEL.put(m, String.valueOf(arrows));
         stacks.add(m);
      }
      if (config.hud.armorHudFreeSlots) {
         class_1799 m = new class_1799(net.minecraft.class_1802.field_8106);
         COUNT_LABEL.put(m, String.valueOf(free));
         stacks.add(m);
      }
   }

   private static int getArmorLaneWidth() {
      return ARMOR_ORDER.length * 18 + (ARMOR_ORDER.length - 1) * 3;
   }

   private static int getArmorLaneWidth(TurtModConfig config) {
      int count = ARMOR_ORDER.length + (config.hud.armorHudShowMainHand ? 1 : 0) + (config.hud.armorHudShowOffhand || config.hud.armorHudReserveOffhandSpace ? 1 : 0);
      return count * 18 + Math.max(0, count - 1) * 3;
   }

   private static int getArmorLaneHeight() {
      return ARMOR_ORDER.length * 18 + (ARMOR_ORDER.length - 1) * 3;
   }

   private static int getArmorLaneHeight(TurtModConfig config) {
      int count = ARMOR_ORDER.length + (config.hud.armorHudShowMainHand ? 1 : 0) + (config.hud.armorHudShowOffhand || config.hud.armorHudReserveOffhandSpace ? 1 : 0);
      return count * 18 + Math.max(0, count - 1) * 3;
   }

   /** Colour for an armour piece's durability number: theme Text colour when at full durability and the
    *  "Text Color at Full Durability" setting is on, otherwise the vanilla green→red durability-bar colour. */
   private static int armorDurabilityColor(class_1799 stack, TurtModConfig config) {
      boolean full = !stack.method_7963() || stack.method_7919() <= 0;
      if (config.hud.armorHudFullDurabilityTextColor && full) {
         // getTextColor already carries the HUD opacity; return it as-is so drawHudLabel can also apply the
         // theme's Text-colour gradient (per-glyph) when one is set.
         return CustomThemeRenderer.getTextColor(config);
      }
      return CustomThemeRenderer.applyHudOpacity(config, -16777216 | stack.method_31580());
   }

   private static String getDurabilityText(class_1799 stack, TurtModConfig.ArmorHudDurabilityMode mode, boolean legacyShowDurability) {
      if (!legacyShowDurability || mode == TurtModConfig.ArmorHudDurabilityMode.OFF || stack.method_7960() || !stack.method_7963()) {
         return null;
      }

      int max = stack.method_7936();
      int damage = stack.method_7919();
      // the same few texts are asked for several times every frame (drawing + layout): build each once
      long key = ((long) mode.ordinal() << 56) | ((long) (damage & 0xFFFFFFF) << 28) | (max & 0xFFFFFFF);
      String cached = DURA_TEXT.get(key);
      if (cached != null) return cached;
      int remaining = Math.max(0, max - damage);
      String text = switch (mode) {
         case PERCENT -> Math.max(0, Math.round((float)remaining * 100.0F / (float)Math.max(1, max))) + "%";
         case DAMAGE -> Integer.toString(damage);
         case REMAINING -> Integer.toString(remaining);
         case FRACTION -> remaining + "/" + max;
         case OFF -> null;
      };
      if (text != null) {
         if (DURA_TEXT.size() > 512) DURA_TEXT.clear();
         DURA_TEXT.put(key, text);
      }
      return text;
   }

   private static final java.util.HashMap<Long, String> DURA_TEXT = new java.util.HashMap<>();

   private static boolean isLowDurability(class_1799 stack, int thresholdPercent) {
      if (stack.method_7960() || !stack.method_7963()) {
         return false;
      }

      int max = Math.max(1, stack.method_7936());
      int remaining = Math.max(0, stack.method_7936() - stack.method_7919());
      int percent = Math.round((float)remaining * 100.0F / (float)max);
      return percent <= Math.max(1, Math.min(100, thresholdPercent));
   }

   // ── Scoreboard HUD-editor sync: live bounds captured from the sidebar's background fills, so the
   //    editor box overlays the real scoreboard exactly (and dragging stays in sync). ──
   private static int sbL, sbT, sbR, sbB;
   private static boolean sbValid;
   private static long sbNs;

   /** Sidebar top / bottom (GUI y) as last measured, for the scoreboard background gradient. */
   public static int scoreboardTop() {
      return sbT;
   }

   public static int scoreboardBottom() {
      return sbB;
   }

   public static void captureScoreboard(int x1, int y1, int x2, int y2) {
      long now = System.nanoTime();
      int l = Math.min(x1, x2), t = Math.min(y1, y2), r = Math.max(x1, x2), b = Math.max(y1, y2);
      if (now - sbNs > 5_000_000L) { sbL = l; sbT = t; sbR = r; sbB = b; }
      else { sbL = Math.min(sbL, l); sbT = Math.min(sbT, t); sbR = Math.max(sbR, r); sbB = Math.max(sbB, b); }
      sbNs = now;
      sbValid = true;
   }

   private static float sbScale(TurtModConfig c) {
      int sp = c.visual.scoreboardScalePercent;
      return (sp <= 0 ? 100 : sp) / 100.0F;
   }

   public static int scoreboardEditorWidth(TurtModConfig c) { return Math.round((sbValid ? sbR - sbL : 100) * sbScale(c)); }
   public static int scoreboardEditorHeight(TurtModConfig c) { return Math.round((sbValid ? sbB - sbT : 90) * sbScale(c)); }

   public static int scoreboardEditorX(class_310 mc, TurtModConfig c) {
      // SCALED width — sbL/sbR are captured from the sidebar's GuiGraphics fills (scaled gui space), so
      // mixing them with the RAW window width put the box/clamp in the wrong space at GUI scale != 1.
      float s = sbScale(c);
      int sw = mc.method_22683().method_4486();
      int ox = c.visual.scoreboardOffsetX;
      return sbValid ? Math.round(sw + ox + (sbL - sw) * s) : (sw - 103 + ox);
   }

   public static int scoreboardEditorY(class_310 mc, TurtModConfig c) {
      float s = sbScale(c);
      int sh = mc.method_22683().method_4502();
      int oy = c.visual.scoreboardOffsetY;
      return sbValid ? Math.round(oy + sbT * s) : (sh / 2 - 45 + oy);
   }

   public static void scoreboardApplyMove(class_310 mc, TurtModConfig c, int x, int y) {
      float s = sbScale(c);
      int sw = mc.method_22683().method_4486();
      int sh = mc.method_22683().method_4502();
      if (sbValid) {
         c.visual.scoreboardOffsetX = Math.round(x - sw - (sbL - sw) * s);
         c.visual.scoreboardOffsetY = Math.round(y - sbT * s);
      } else {
         c.visual.scoreboardOffsetX = x - (sw - 103);
         c.visual.scoreboardOffsetY = y - (sh / 2 - 45);
      }
   }

   static void renderPotionHud(class_332 context, class_310 client, TurtModConfig config) {
      List<class_1293> effects = client.field_1724 != null ? new ArrayList(client.field_1724.method_6026()) : new ArrayList<>();
      if (!effects.isEmpty()) pruneEffectMax(effects);
      if (effects.isEmpty() && editing(client)) effects.addAll(sampleEffects());
      if (config.hud.potionHideAmbient) {
         effects.removeIf(e -> e.method_5591() || e.method_48559());   // beacon / infinite effects
      }
      if (!effects.isEmpty()) {
         // Honour the user's chosen sort order (was hard-coded to longest-duration before).
         if (config.hud.potionSortMode != null) {
            sortEffects(effects, config.hud.potionSortMode);
         } else {
            sortEffectsByLongestDuration(effects);
         }
         int visibleCount = Math.max(1, Math.min(effects.size(), POTION_MAX_SIMPLE_EFFECTS));
         // Read-only view (consumers only iterate/size it, and 'effects' isn't modified after) — avoids a copy.
         List<class_1293> visibleEffects = effects.subList(0, visibleCount);
         float scale = CustomThemeRenderer.getHudScale(config, config.hud.potionHudScalePercent);
         PanelSize size = getPotionHudSize(config, visibleEffects.size());
         // Anchor-aware placement: potionEditorX/Y pin whichever edge the panel was dropped near and
         // grow the panel INWARD as effects are added/removed — so the anchored edge never drifts and
         // a full panel can never spill off-screen, while a small panel can still be dropped anywhere
         // (no dead zone). The HUD editor draws this exact same rect, so what you place is what you get.
         int x = potionEditorX(client, config);
         int y = potionEditorY(client, config);
         context.method_51448().pushMatrix();
         context.method_51448().translate((float)x, (float)y);
         context.method_51448().scale(scale, scale);
         context.method_51448().translate((float)(-x), (float)(-y));
         // Full-panel themed background behind every style (draws nothing in the transparent theme),
         // exactly like the Inventory HUD — so it reaches the panel edge / screen corner and each pot
         // still sits in its own slot cell (drawn per-icon below), matching the inv-HUD look.
         TurtModConfig.PotionHudStyle st = config.hud.potionHudStyle;
         if (st != TurtModConfig.PotionHudStyle.INVENTORY && st != TurtModConfig.PotionHudStyle.CARDS && st != TurtModConfig.PotionHudStyle.CARDS_MINI && st != TurtModConfig.PotionHudStyle.VANILLA && st != TurtModConfig.PotionHudStyle.VANILLA_CLASSIC) {
            CustomThemeRenderer.renderThemedBox(context, x, y, size.width, size.height, config);
         }
         // Honour the chosen style (FULL / COMPACT / ICONS_ONLY) — previously only icons rendered.
         int cols = potionTextColumns(config, visibleEffects.size());
         switch (config.hud.potionHudStyle) {
            case FULL -> renderPotionFull(context, client, config, x, y, size.width, cols, visibleEffects);
            case COMPACT -> renderPotionCompact(context, client, config, x, y, size.width, cols, visibleEffects);
            case INVENTORY -> renderPotionInventory(context, client, config, x, y, visibleEffects);
            case CARDS -> renderPotionCards(context, client, config, x, y, visibleEffects, false);
            case CARDS_MINI -> renderPotionCards(context, client, config, x, y, visibleEffects, true);
            case VANILLA, VANILLA_CLASSIC -> renderPotionVanilla(context, client, config, x, y, visibleEffects);
            default -> renderPotionIconsOnly(context, client, config, x, y, visibleEffects);
         }

         context.method_51448().popMatrix();
      }
   }

   /** Column count for the text potion styles (FULL/COMPACT). Horizontal = one row of all effects. */
   private static int potionTextColumns(TurtModConfig config, int count) {
      if (config.hud.potionHudHorizontal) {
         return Math.max(1, count);
      }
      int c = config.hud.potionHudColumns <= 0 ? 1 : config.hud.potionHudColumns;
      return Math.max(1, Math.min(c, count));
   }

   // ── Potion HUD editor / anchor sync ────────────────────────────────────────────────────────────
   //  The stored (potionHudX/Y) is an ANCHOR corner, not a fixed top-left. Whichever screen half the
   //  panel sits in, that edge is pinned and the panel grows inward as effects are added/removed — so
   //  the anchored edge never drifts, a full panel never spills off-screen, AND a small panel can be
   //  dropped anywhere (no more max-footprint dead zone / oversized editor box). The editor box and the
   //  live HUD both go through these helpers, so they line up exactly. Mirrors the scoreboard sync above.

   /** Number of effect cells to size the panel for right now (min 1 so the editor box is never empty). */
   private static int potionLiveEffectCount() {
      class_310 client = class_310.method_1551();
      int count = client != null && client.field_1724 != null ? client.field_1724.method_6026().size() : 1;
      if (client != null && editing(client) && (client.field_1724 == null || client.field_1724.method_6026().isEmpty())) count = 3;   // editor preview effects
      return Math.max(1, Math.min(count, POTION_MAX_SIMPLE_EFFECTS));
   }

   /** Current on-screen footprint of the potion panel (live effect count, scaled). */
   private static PanelSize potionScaledLiveSize(TurtModConfig config) {
      PanelSize s = getPotionHudSize(config, potionLiveEffectCount());
      float scale = CustomThemeRenderer.getHudScale(config, config.hud.potionHudScalePercent);
      return new PanelSize(Math.round((float)s.width * scale), Math.round((float)s.height * scale));
   }

   public static int getPotionHudScaledWidth(TurtModConfig config) { return potionScaledLiveSize(config).width; }

   public static int getPotionHudScaledHeight(TurtModConfig config) { return potionScaledLiveSize(config).height; }

   public static int potionEditorWidth(TurtModConfig config) { return potionScaledLiveSize(config).width; }

   public static int potionEditorHeight(TurtModConfig config) { return potionScaledLiveSize(config).height; }

   /** Screen-space top-left of the panel, derived from the anchored edge + the live size. */
   public static int potionEditorX(class_310 mc, TurtModConfig config) {
      // SCALED gui width — must match the HUD editor + GuiGraphics space. Using raw width here made the
      // panel's own clamp disagree with the editor's per-frame clamp at any GUI scale != 1, so the two
      // fought each other and the HUD jittered.
      int sw = mc.method_22683().method_4486();
      int w = potionScaledLiveSize(config).width;
      int ax = config.hud.potionHudX;
      int left = ax > sw / 2 ? ax - w : ax; // right-anchored → ax is the right edge; else the left edge
      return Math.max(0, Math.min(left, Math.max(0, sw - w)));
   }

   public static int potionEditorY(class_310 mc, TurtModConfig config) {
      int sh = mc.method_22683().method_4502();
      int h = potionScaledLiveSize(config).height;
      int ay = config.hud.potionHudY;
      int top = ay > sh / 2 ? ay - h : ay; // bottom-anchored → ay is the bottom edge; else the top edge
      return Math.max(0, Math.min(top, Math.max(0, sh - h)));
   }

   /** Convert a dragged top-left back into the anchored corner, picking the edge nearest to it. */
   public static void potionApplyMove(class_310 mc, TurtModConfig config, int x, int y) {
      int sw = mc.method_22683().method_4486();
      int sh = mc.method_22683().method_4502();
      PanelSize sz = potionScaledLiveSize(config);
      int cx = x + sz.width / 2;
      int cy = y + sz.height / 2;
      config.hud.potionHudX = cx > sw / 2 ? x + sz.width : x;
      config.hud.potionHudY = cy > sh / 2 ? y + sz.height : y;
   }

   private static PanelSize getPotionHudSize(TurtModConfig config, int effectCount) {
      int count = Math.max(1, Math.min(effectCount, POTION_MAX_SIMPLE_EFFECTS));
      TurtModConfig.PotionHudStyle style = config.hud.potionHudStyle;
      if (style == TurtModConfig.PotionHudStyle.CARDS || style == TurtModConfig.PotionHudStyle.CARDS_MINI) {
         boolean mini = style == TurtModConfig.PotionHudStyle.CARDS_MINI;
         int cw = mini ? CARD_MINI_W : CARD_W, ch = mini ? CARD_MINI_H : CARD_H;
         if (config.hud.potionHudHorizontal) {
            int w = mini ? CARD_MINI_H + 6 : CARD_ICON;   // vertical stacks: icon over bar/pill
            int h = mini ? CARD_ICON_MINI + 5 : CARD_ICON + 3 + CARD_PILL_H;
            return new PanelSize(count * (w + cardGap()) - cardGap(), h);
         }
         return new PanelSize(cw, count * (ch + cardGap()) - cardGap());
      }
      if (style == TurtModConfig.PotionHudStyle.VANILLA || style == TurtModConfig.PotionHudStyle.VANILLA_CLASSIC) {
         int len = count * vanPitch() - (vanPitch() - VAN_BG);
         return config.hud.potionHudHorizontal ? new PanelSize(len, VAN_BG) : new PanelSize(VAN_BG, len);
      }
      if (style == TurtModConfig.PotionHudStyle.INVENTORY) {
         return new PanelSize(INV_EFFECT_W, count * INV_EFFECT_PITCH - (INV_EFFECT_PITCH - INV_EFFECT_H));
      }
      if (style == TurtModConfig.PotionHudStyle.FULL || style == TurtModConfig.PotionHudStyle.COMPACT) {
         int cols = potionTextColumns(config, count);
         int rowsPerColumn = class_3532.method_15386((float) count / (float) cols);
         int colW = style == TurtModConfig.PotionHudStyle.FULL ? POTION_FULL_COL_WIDTH : POTION_COMPACT_COL_WIDTH;
         int rowH = style == TurtModConfig.PotionHudStyle.FULL ? POTION_FULL_ROW_H : POTION_COMPACT_ROW_H;
         return new PanelSize(cols * colW, rowsPerColumn * rowH + 8);
      }
      // Inv-HUD-style icons: slots on a 20px pitch + 4px padding. The grid WRAPS into extra columns/rows
      // so the panel can never be bigger than the screen (see potionIconGrid).
      int[] grid = potionIconGrid(config, count);
      int cols = grid[0], rows = grid[1];
      int w = 2 * POTION_PAD + cols * potionSlotPitch() - (potionSlotPitch() - POTION_SLOT);
      int h = 2 * POTION_PAD + rows * potionSlotPitch() - (potionSlotPitch() - POTION_SLOT);
      return new PanelSize(w, h);
   }

   /** Icons-only grid {cols, rows} for `count` effects. Wraps along the growth axis so the (base, unscaled)
    *  panel fits the current screen: vertical fills a column top-to-bottom then starts a new column when it
    *  would exceed the screen height; horizontal mirrors that across the width. Uses scaled screen dims
    *  divided by the HUD scale (the panel is drawn under the scale matrix). */
   private static int[] potionIconGrid(TurtModConfig config, int count) {
      count = Math.max(1, Math.min(count, POTION_MAX_SIMPLE_EFFECTS));
      class_310 mc = class_310.method_1551();
      float scale = CustomThemeRenderer.getHudScale(config, config.hud.potionHudScalePercent);
      int margin = 4;
      int slack = potionSlotPitch() - POTION_SLOT; // trailing gap the last slot doesn't use
      if (config.hud.potionHudHorizontal) {
         int availW = (mc != null && mc.method_22683() != null) ? mc.method_22683().method_4486() : 10000;
         int usable = Math.max(potionSlotPitch(), Math.round(availW / Math.max(0.01F, scale)) - 2 * margin - 2 * POTION_PAD);
         int maxCols = Math.max(1, (usable + slack) / potionSlotPitch());
         int cols = Math.min(count, maxCols);
         int rows = (int) Math.ceil((double) count / cols);
         return new int[]{cols, rows};
      } else {
         int availH = (mc != null && mc.method_22683() != null) ? mc.method_22683().method_4502() : 10000;
         int usable = Math.max(potionSlotPitch(), Math.round(availH / Math.max(0.01F, scale)) - 2 * margin - 2 * POTION_PAD);
         int maxRows = Math.max(1, (usable + slack) / potionSlotPitch());
         int rows = Math.min(count, maxRows);
         int cols = (int) Math.ceil((double) count / rows);
         return new int[]{cols, rows};
      }
   }

   private static void renderPotionFull(class_332 context, class_310 client, TurtModConfig config, int x, int y, int panelWidth, int columns, List<class_1293> effects) {
      int startY = y + 4 + 0;
      columns = Math.max(1, Math.min(8, columns));
      int colWidth = panelWidth / columns;
      int rowsPerColumn = class_3532.method_15386((float)effects.size() / (float)columns);

      for(int i = 0; i < effects.size(); ++i) {
         class_1293 effect = (class_1293)effects.get(i);
         int col = i / rowsPerColumn;
         int rowInCol = i % rowsPerColumn;
         int colX = x + col * colWidth;
         int rowY = startY + rowInCol * 22;
         int iconX = colX + 4;
         int textX = iconX + 18 + 8;
         CustomThemeRenderer.renderSlotCell(context, iconX, rowY, 18, 18, config, true);
         drawEffectIcon(context, effect, iconX + 1, rowY + 1);
         timeBar(context, config, effect, iconX, rowY);
         String name = trim(buildPotionName(effect), 22);
         String meta = trim(buildPotionMeta(effect, config), 22);
         context.method_27535(client.field_1772, class_2561.method_43470(name), textX, rowY + 2, CustomThemeRenderer.getTextColor(config));
         context.method_27535(client.field_1772, class_2561.method_43470(meta), textX, rowY + 11, CustomThemeRenderer.getMutedTextColor(config));
         if (rowInCol < rowsPerColumn - 1 && i < effects.size() - 1) {
            int lineY = rowY + 21;
            context.method_25294(textX, lineY, colX + colWidth - 4, lineY + 1, CustomThemeRenderer.applyHudOpacity(config, 860509542));
         }
      }

   }

   private static final int INV_EFFECT_W = 120;
   private static final int INV_EFFECT_H = 32;
   private static final int INV_EFFECT_PITCH = 33;
   private static final net.minecraft.class_2960 INV_EFFECT_BG = net.minecraft.class_2960.method_60656("container/inventory/effect_background");
   private static final net.minecraft.class_2960 INV_EFFECT_BG_AMBIENT = net.minecraft.class_2960.method_60656("container/inventory/effect_background_ambient");

   /** Vanilla inventory look: the same effect panels, icon, "Name II" and timer as next to the inventory. */
   // Vanilla style (round 10, idea from Status Effect Timer / EffectTimerPlus; own code): vanilla's own effect tile
   private static final int VAN_BG = 24, VAN_PITCH_BASE = 25;
   private static final net.minecraft.class_2960 VAN_BG_TEX = net.minecraft.class_2960.method_60656("hud/effect_background");
   private static final net.minecraft.class_2960 VAN_BG_AMBIENT = net.minecraft.class_2960.method_60656("hud/effect_background_ambient");

   private static void renderPotionVanilla(class_332 ctx, class_310 client, TurtModConfig config, int x, int y, List<class_1293> effects) {
      TurtModConfig.Hud h = config.hud;
      boolean classic = h.potionHudStyle == TurtModConfig.PotionHudStyle.VANILLA_CLASSIC;
      boolean horizontal = h.potionHudHorizontal;
      for (int i = 0; i < effects.size(); i++) {
         class_1293 e = effects.get(i);
         int ex = horizontal ? x + i * vanPitch() : x;
         int ey = horizontal ? y : y + i * vanPitch();
         drawEffectFrame(ctx, h, e.method_5591(), ex, ey);
         // icon, with vanilla's fade-out pulse in the last 10 s
         float a = 1f;
         if (h.potionBlinkWhenEnding && !e.method_5591() && e.method_48557(200)) {
            int m = e.method_5584();
            int n = 10 - m / 20;
            a = class_3532.method_15363((float)m / 10.0f / 5.0f * 0.5f, 0.0f, 0.5f)
               + class_3532.method_15362((float)m * (float)Math.PI / 5.0f) * class_3532.method_15363((float)n / 10.0f * 0.25f, 0.0f, 0.25f);
            a = class_3532.method_15363(a, 0.0f, 1.0f);
         }
         int iconCol = CustomThemeRenderer.applyHudOpacity(config, Math.round(a * 255) << 24 | 0xFFFFFF);
         ctx.method_52707(class_10799.field_56883, class_329.method_71644(e.method_5579()), ex + 3, ey + 3, 18, 18, iconCol);
         if (h.potionTimeBar) drawEffectBar(ctx, config, e, ex, ey);

         boolean showTimer = !(e.method_5591() && !h.potionBeaconTimers);
         if (classic) {
            // Status-Effect-Timer look: level top-right, time centred in the lower half, full-size text.
            int col = CustomThemeRenderer.applyHudOpacity(config, 0x99FFFFFF);
            if (e.method_5578() > 0) {
               String amp = getAmplifierText(e.method_5578() + 1);
               ctx.method_51433(client.field_1772, amp, ex + 22 - client.field_1772.method_1727(amp), ey + 3, col, true);
            }
            if (showTimer) {
               String t = h.potionTimerClock ? etpTime(e) : classicTime(e);
               ctx.method_51433(client.field_1772, t, ex + 13 - client.field_1772.method_1727(t) / 2, ey + 14, warnColor(h, e, col, config), true);
            }
         } else {
            // Effect-Timer-Plus look: two small labels on the frame, at any of 8 spots.
            int col = CustomThemeRenderer.applyHudOpacity(config, CustomThemeRenderer.pickedArgb(h.potionLabelColor));
            float k = Math.max(0.3f, h.potionLabelScale / 100f);
            if (e.method_5578() > 0 && h.potionLevelPos != TurtModConfig.PotionLabelPos.OFF) {
               drawEffectLabel(ctx, client, h, getAmplifierText(e.method_5578() + 1), h.potionLevelPos, ex, ey, k, col);
            }
            if (showTimer && h.potionTimerPos != TurtModConfig.PotionLabelPos.OFF) {
               drawEffectLabel(ctx, client, h, etpTime(e), h.potionTimerPos, ex, ey, k, warnColor(h, e, col, config));
            }
         }
      }
   }

   /** The 24x24 vanilla effect frame, drawn by us so a resource pack that blanks hud/effect_background
    *  (many PvP packs do) can't hide it. Same 4 colours as vanilla; beacon effects get the cyan rim. */
   private static void drawEffectFrame(class_332 ctx, TurtModConfig.Hud h, boolean ambient, int x, int y) {
      if (h.potionFrame == TurtModConfig.PotionFrame.NONE) return;
      if (h.potionFrame == TurtModConfig.PotionFrame.RESOURCE_PACK) {
         ctx.method_52706(class_10799.field_56883, ambient ? VAN_BG_AMBIENT : VAN_BG_TEX, x, y, VAN_BG, VAN_BG);
         return;
      }
      TurtModConfig cfg = com.turtmod.TurtModClient.getConfig();
      int outer = CustomThemeRenderer.applyHudOpacity(cfg, ambient ? 0xFF005454 : 0xFF000000);
      int rim = CustomThemeRenderer.applyHudOpacity(cfg, ambient ? 0xFF00A8A8 : 0xFF555555);
      int fill = CustomThemeRenderer.applyHudOpacity(cfg, 0xFF212121);
      // outer ring (corners cut)
      ctx.method_25294(x + 2, y, x + 22, y + 1, outer);
      ctx.method_25294(x + 2, y + 23, x + 22, y + 24, outer);
      ctx.method_25294(x, y + 2, x + 1, y + 22, outer);
      ctx.method_25294(x + 23, y + 2, x + 24, y + 22, outer);
      ctx.method_25294(x + 1, y + 1, x + 2, y + 2, outer);
      ctx.method_25294(x + 22, y + 1, x + 23, y + 2, outer);
      ctx.method_25294(x + 1, y + 22, x + 2, y + 23, outer);
      ctx.method_25294(x + 22, y + 22, x + 23, y + 23, outer);
      // light rim
      ctx.method_25294(x + 2, y + 1, x + 22, y + 2, rim);
      ctx.method_25294(x + 2, y + 22, x + 22, y + 23, rim);
      ctx.method_25294(x + 1, y + 2, x + 2, y + 22, rim);
      ctx.method_25294(x + 22, y + 2, x + 23, y + 22, rim);
      ctx.method_25294(x + 2, y + 2, x + 3, y + 3, rim);
      ctx.method_25294(x + 21, y + 2, x + 22, y + 3, rim);
      ctx.method_25294(x + 2, y + 21, x + 3, y + 22, rim);
      ctx.method_25294(x + 21, y + 21, x + 22, y + 22, rim);
      // dark fill
      ctx.method_25294(x + 3, y + 2, x + 21, y + 22, fill);
      ctx.method_25294(x + 2, y + 3, x + 3, y + 21, fill);
      ctx.method_25294(x + 21, y + 3, x + 22, y + 21, fill);
   }

   /** Status-Effect-Bars style 1 px duration bar on the icon: 18 px long, 3 px in, 2 px above the bottom. */
   private static void drawEffectBar(class_332 ctx, TurtModConfig config, class_1293 e, int ex, int ey) {
      if (e.method_48559()) return;
      if (e.method_5591() && effectMax(e) - e.method_5584() < 90) return;   // fresh beacon effects: no bar
      float frac = Math.max(0f, Math.min(1f, e.method_5584() / (float) Math.max(1, effectMax(e))));
      int col;
      if (config.hud.potionBarColorMode == TurtModConfig.PotionBarColor.CATEGORY) {
         net.minecraft.class_4081 cat = e.method_5579().comp_349().method_18792();
         col = cat == net.minecraft.class_4081.field_18271 ? 0xFF55AAFF : cat == net.minecraft.class_4081.field_18272 ? 0xFFFF5555 : 0xFFAAAAAA;
      } else if (config.hud.potionBarColorMode == TurtModConfig.PotionBarColor.TIME_LEFT) {
         col = frac > 0.5f ? 0xFF5AD16B : (frac > 0.2f ? 0xFFE7C35A : 0xFFE5574D);
      } else {
         col = 0xFF000000 | e.method_5579().comp_349().method_5556();
      }
      int bg = CustomThemeRenderer.applyHudOpacity(config, 0x80000000);
      col = CustomThemeRenderer.applyHudOpacity(config, col);
      int x0 = ex + 3, y0 = ey + 21, len = 18;
      switch (config.hud.potionBarDirection) {
         case RIGHT_TO_LEFT -> {
            ctx.method_25294(x0, y0, x0 + len, y0 + 1, bg);
            ctx.method_25294(x0 + len - Math.round(len * frac), y0, x0 + len, y0 + 1, col);
         }
         case BOTTOM_TO_TOP, TOP_TO_BOTTOM -> {
            // vertical bar along the right inner edge
            int bx = ex + 21, by = ey + 3;
            ctx.method_25294(bx - 1, by, bx, by + len, bg);
            int f = Math.round(len * frac);
            if (config.hud.potionBarDirection == TurtModConfig.PotionBarDirection.BOTTOM_TO_TOP) ctx.method_25294(bx - 1, by + len - f, bx, by + len, col);
            else ctx.method_25294(bx - 1, by, bx, by + f, col);
         }
         default -> {
            ctx.method_25294(x0, y0, x0 + len, y0 + 1, bg);
            ctx.method_25294(x0, y0, x0 + Math.round(len * frac), y0 + 1, col);
         }
      }
   }

   /** One Effect-Timer-Plus label: scaled toward its anchor corner, 3 px in from the frame edge. */
   private static void drawEffectLabel(class_332 ctx, class_310 client, TurtModConfig.Hud h, String text, TurtModConfig.PotionLabelPos pos, int ex, int ey, float k, int col) {
      float w = client.field_1772.method_1727(text) * k;
      float lh = 7 * k;
      float lx, ly;
      int ord = pos.ordinal();   // 0 TL,1 T,2 TR,3 R,4 BR,5 B,6 BL,7 L
      lx = switch (ord) {
         case 0, 6, 7 -> ex + 3;
         case 1, 5 -> ex + 12 - w / 2f;
         default -> ex + 21 - w + k;
      };
      ly = switch (ord) {
         case 0, 1, 2 -> ey + 3;
         case 3, 7 -> ey + 12 - lh / 2f;
         default -> ey + 21 - lh;
      };
      if (h.potionLabelBackground) {
         int bgc = CustomThemeRenderer.applyHudOpacity(com.turtmod.TurtModClient.getConfig(), 0x99000000);
         ctx.method_25294((int) Math.floor(lx - 1), (int) Math.floor(ly - 1), (int) Math.ceil(lx + w), (int) Math.ceil(ly + lh + 1), bgc);
      }
      ctx.method_51448().pushMatrix();
      ctx.method_51448().translate(lx, ly);
      ctx.method_51448().scale(k, k);
      ctx.method_51433(client.field_1772, text, 0, 0, col, h.potionLabelShadow);
      ctx.method_51448().popMatrix();
   }

   /** Timer colour: the warn colour once under the warn time, flashing in the 2nd half of each second. */
   private static int warnColor(TurtModConfig.Hud h, class_1293 e, int normal, TurtModConfig config) {
      if (e.method_48559() || e.method_5584() > h.potionWarnSeconds * 20) return normal;
      if (h.potionBlinkWhenEnding && e.method_5584() % 20 < 10) return normal;
      return CustomThemeRenderer.applyHudOpacity(config, CustomThemeRenderer.pickedArgb(h.potionWarnColor));
   }

   /** Effect Timer Plus format: 42 / 4:05 / 12m / 2h / infinity. */
   private static String etpTime(class_1293 e) {
      if (e.method_48559()) return class_1074.method_4662("effect.duration.infinite", new Object[0]);
      int s = e.method_5584() / 20;
      if (s >= 360000) return class_1074.method_4662("effect.duration.infinite", new Object[0]);
      if (s >= 3600) return s / 3600 + "h";
      if (s >= 600) return s / 60 + "m";
      if (s >= 60) return com.turtmod.utils.Fmt.two(new StringBuilder().append(s / 60).append(':'), s % 60).toString();
      return Integer.toString(s);
   }

   /** Status Effect Timer format: 42 / 5m / 2h / infinity. */
   private static String classicTime(class_1293 e) {
      if (e.method_48559()) return class_1074.method_4662("effect.duration.infinite", new Object[0]);
      int s = e.method_5584() / 20;
      if (s >= 3600) return s / 3600 + "h";
      if (s >= 60) return s / 60 + "m";
      return Integer.toString(s);
   }

   /** Largest duration seen for this effect since it started (a refresh with less time keeps the bigger max). */
   private static int effectMax(class_1293 e) {
      Object key = e.method_5579();
      int dur = e.method_5584();
      Integer m = CARD_MAX.get(key);
      if (m == null || dur > m) {
         CARD_MAX.put(key, dur);
         return dur;
      }
      return m;
   }

   /** Forget max durations of effects that ended, so the next potion of that type starts a fresh bar. */
   private static void pruneEffectMax(List<class_1293> active) {
      if (CARD_MAX.isEmpty()) return;
      CARD_MAX.keySet().removeIf(k -> {
         for (class_1293 e : active) if (e.method_5579() == k) return false;
         return true;
      });
   }

   private static void renderPotionInventory(class_332 context, class_310 client, TurtModConfig config, int x, int y, List<class_1293> effects) {
      for (int i = 0; i < effects.size(); ++i) {
         class_1293 effect = effects.get(i);
         int ry = y + i * INV_EFFECT_PITCH;
         context.method_52706(net.minecraft.class_10799.field_56883, effect.method_5591() ? INV_EFFECT_BG_AMBIENT : INV_EFFECT_BG, x, ry, INV_EFFECT_W, INV_EFFECT_H);
         drawEffectIcon(context, effect, x + 7, ry + 7);
         context.method_27535(client.field_1772, class_2561.method_43470(trim(buildPotionName(effect), 18)), x + 32, ry + 7, 0xFFFFFFFF);
         String dur = formatDuration(effect, config);
         int durColor = 0xFF7F7F7F;
         if (config.hud.potionBlinkWhenEnding && !effect.method_48559() && effect.method_5584() < 200) {
            durColor = (System.currentTimeMillis() / 250L) % 2L == 0L ? 0xFFFF5555 : 0xFF7A2A2A;
         }
         context.method_27535(client.field_1772, class_2561.method_43470(dur), x + 32, ry + 17, durColor);
      }
   }

   private static final int CARD_ICON = 22, CARD_ICON_MINI = 18, CARD_PILL_W = 40, CARD_PILL_H = 14, CARD_GAP_BASE = 3;
   private static final int CARD_W = CARD_ICON + 3 + CARD_PILL_W, CARD_H = CARD_ICON;
   private static final int CARD_MINI_W = CARD_ICON_MINI + 5, CARD_MINI_H = CARD_ICON_MINI;
   /** Longest duration seen per effect type, so the mini bar can show how much is left. */
   private static final java.util.Map<Object, Integer> CARD_MAX = new java.util.HashMap<>();

   /** Thin time-left bar along the bottom of an effect icon (Status Effect Bars / Lunar idea). */
   private static void timeBar(class_332 ctx, TurtModConfig config, class_1293 e, int iconX, int iconY) {
      if (!config.hud.potionTimeBar || e.method_48559()) return;
      Object key = e.method_5579();
      int dur = e.method_5584();
      if (dur > CARD_MAX.getOrDefault(key, 0)) CARD_MAX.put(key, dur);
      float frac = Math.max(0f, Math.min(1f, dur / (float) Math.max(1, CARD_MAX.getOrDefault(key, dur))));
      int col = frac > 0.5f ? 0xFF5AD16B : (frac > 0.2f ? 0xFFE7C35A : 0xFFE5574D);
      ctx.method_25294(iconX + 1, iconY + 16, iconX + 17, iconY + 18, CustomThemeRenderer.applyHudOpacity(config, 0x99000000));
      ctx.method_25294(iconX + 1, iconY + 16, iconX + 1 + Math.round(16 * frac), iconY + 18, CustomThemeRenderer.applyHudOpacity(config, col));
   }

   private static int cardTile(TurtModConfig config) {
      return CustomThemeRenderer.applyHudOpacity(config, 0xCC1A1E25);
   }

   /**
    * TurtMod "Cards" potion HUD: a rounded icon tile with the level in its corner, plus a timer pill
    * (normal) or a draining duration bar (mini). Horizontal stacks the pill/bar under each icon.
    */
   private static void renderPotionCards(class_332 ctx, class_310 client, TurtModConfig config, int x, int y, List<class_1293> effects, boolean mini) {
      boolean horiz = config.hud.potionHudHorizontal;
      int icon = mini ? CARD_ICON_MINI : CARD_ICON;
      for (int i = 0; i < effects.size(); i++) {
         class_1293 e = effects.get(i);
         int ex, ey;
         if (horiz) {
            int stride = (mini ? CARD_MINI_H + 6 : CARD_ICON) + cardGap();
            ex = x + i * stride;
            ey = y;
         } else {
            ex = x;
            ey = y + i * ((mini ? CARD_MINI_H : CARD_H) + cardGap());
         }
         // icon tile
         CustomThemeRenderer.smoothRound(ctx, ex, ey, icon, icon, Math.min(4, config.theme.hudRoundness), cardTile(config));
         drawEffectIcon(ctx, e, ex + (icon - 18) / 2, ey + (icon - 18) / 2);
         if (e.method_5578() > 0) {
            String lvl = CustomThemeRenderer.num(e.method_5578() + 1);
            ctx.method_51433(client.field_1772, lvl, ex + icon - 1 - client.field_1772.method_1727(lvl), ey + 1, 0xFFFFFFFF, true);
         }
         boolean infinite = e.method_48559();
         int dur = e.method_5584();
         boolean ending = !infinite && dur < 200;
         boolean blinkOff = ending && config.hud.potionBlinkWhenEnding && (System.currentTimeMillis() / 250L) % 2L == 1L;
         if (mini) {
            Object key = e.method_5579();
            int max = Math.max(dur, CARD_MAX.getOrDefault(key, 0));
            if (dur > CARD_MAX.getOrDefault(key, 0)) CARD_MAX.put(key, dur);
            float frac = infinite ? 1f : Math.max(0f, Math.min(1f, dur / (float) Math.max(1, max)));
            int barCol = frac > 0.5f ? 0xFF5AD16B : (frac > 0.2f ? 0xFFE7C35A : 0xFFE5574D);
            if (blinkOff) barCol = 0xFF7A2A2A;
            if (horiz) {
               int bw = icon, by = ey + icon + 2;
               ctx.method_25294(ex, by, ex + bw, by + 3, CustomThemeRenderer.applyHudOpacity(config, 0x99000000));
               ctx.method_25294(ex, by, ex + Math.round(bw * frac), by + 3, CustomThemeRenderer.applyHudOpacity(config, barCol));
            } else {
               int bx = ex + icon + 2;
               ctx.method_25294(bx, ey, bx + 3, ey + icon, CustomThemeRenderer.applyHudOpacity(config, 0x99000000));
               int fill = Math.round(icon * frac);
               ctx.method_25294(bx, ey + icon - fill, bx + 3, ey + icon, CustomThemeRenderer.applyHudOpacity(config, barCol));
            }
         } else {
            String t = infinite ? "\u221E" : formatCardTime(dur);
            int px, py;
            if (horiz) { px = ex - (CARD_PILL_W - icon) / 2; py = ey + icon + 3; } else { px = ex + icon + 3; py = ey + (icon - CARD_PILL_H) / 2; }
            int pw = horiz ? icon : CARD_PILL_W;
            if (horiz) px = ex;
            CustomThemeRenderer.smoothRound(ctx, px, py, pw, CARD_PILL_H, Math.min(4, config.theme.hudRoundness), cardTile(config));
            int tc = ending ? (blinkOff ? 0xFF7A2A2A : 0xFFFF6B6B) : 0xFFE9EDF1;
            float tw = client.field_1772.method_1727(t);
            float sc = tw > pw - 4 ? (pw - 4) / tw : 1f;
            ctx.method_51448().pushMatrix();
            ctx.method_51448().translate(px + pw / 2f - tw * sc / 2f, py + (CARD_PILL_H - 8 * sc) / 2f);
            ctx.method_51448().scale(sc, sc);
            ctx.method_51433(client.field_1772, t, 0, 0, CustomThemeRenderer.applyHudOpacity(config, tc), false);
            ctx.method_51448().popMatrix();
         }
      }
   }

   private static String formatCardTime(int ticks) {
      int s = Math.max(0, ticks / 20);
      int sec = s % 60, min = (s / 60) % 60;
      String tail = (sec < 10 ? ":0" : ":") + sec;
      if (s >= 3600) return s / 3600 + (min < 10 ? ":0" : ":") + min + tail;
      return (s / 60 < 10 ? "0" : "") + s / 60 + tail;
   }

   private static void renderPotionCompact(class_332 context, class_310 client, TurtModConfig config, int x, int y, int panelWidth, int columns, List<class_1293> effects) {
      int startY = y + 4 + 0;
      columns = Math.max(1, Math.min(8, columns));
      int colWidth = panelWidth / columns;
      int rowsPerColumn = class_3532.method_15386((float)effects.size() / (float)columns);

      for(int i = 0; i < effects.size(); ++i) {
         class_1293 effect = (class_1293)effects.get(i);
         int col = i / rowsPerColumn;
         int rowInCol = i % rowsPerColumn;
         int colX = x + col * colWidth;
         int rowY = startY + rowInCol * 18;
         int iconX = colX + 4;
         String durText = formatDuration(effect, config);
         int durationWidth = client.field_1772.method_1727(durText);
         int durationX = colX + colWidth - 4 - durationWidth;
         int nameX = iconX + 18 + 6;
         int available = Math.max(8, durationX - nameX - 6);
         String name = client.field_1772.method_27523(buildPotionName(effect), available);
         CustomThemeRenderer.renderSlotCell(context, iconX, rowY, 18, 18, config, true);
         drawEffectIcon(context, effect, iconX + 1, rowY + 1);
         timeBar(context, config, effect, iconX, rowY);
         context.method_27535(client.field_1772, class_2561.method_43470(name), nameX, rowY + 5, CustomThemeRenderer.getTextColor(config));
         context.method_27535(client.field_1772, class_2561.method_43470(durText), durationX, rowY + 5, CustomThemeRenderer.getMutedTextColor(config));
      }

   }

   private static void renderPotionIconsOnly(class_332 context, class_310 client, TurtModConfig config, int x, int y, List<class_1293> effects) {
      // Same geometry as the Inventory HUD: 4px padding, 18px slot cells on a 20px pitch, icon at +1,+1.
      // Wrap using the SAME grid the panel size is computed from, so the box == the drawn HUD exactly.
      int[] grid = potionIconGrid(config, effects.size());
      int cols = grid[0], rows = grid[1];
      boolean horizontal = config.hud.potionHudHorizontal;
      int startX = x + POTION_PAD;
      int startY = y + POTION_PAD;

      for(int i = 0; i < effects.size(); ++i) {
         class_1293 effect = (class_1293)effects.get(i);
         // Horizontal fills across-then-down; vertical fills down-then-across.
         int col = horizontal ? (i % cols) : (i / rows);
         int row = horizontal ? (i / cols) : (i % rows);
         int slotX = startX + col * potionSlotPitch();
         int slotY = startY + row * potionSlotPitch();
         // active=false → the subtle hairline border, not the bold accent outline (which read too thick).
         CustomThemeRenderer.renderSlotCell(context, slotX, slotY, POTION_SLOT, POTION_SLOT, config, false);
         drawEffectIcon(context, effect, slotX + 1, slotY + 1);
         drawIconOverlay(context, client, config, effect, slotX + 1, slotY + 1);
      }

   }

   private static void drawEffectIcon(class_332 context, class_1293 effect, int x, int y) {
      context.method_52706(class_10799.field_56883, class_329.method_71644(effect.method_5579()), x, y, 16, 16);
   }

   private static void drawIconOverlay(class_332 context, class_310 client, TurtModConfig config, class_1293 effect, int x, int y) {
      // Icon is 16px at (x,y) inside an 18px slot. Draw the timer + level SMALL (scaled ~0.66) so they
      // sit neatly inside the slot instead of dominating it: timer centred along the bottom, level top-right.
      float ts = 0.66F;
      // Vanilla-style effect colours (not themed): duration in a light gray (a touch lighter than vanilla's
      // 0xFF808080, which read too dark here), the level white like the effect name. Both fade with HUD opacity.
      int durationColor = CustomThemeRenderer.applyHudOpacity(config, 0xFFAAAAAA);
      // Ending soon: under 10 s the timer turns red and blinks (never for infinite effects).
      if (config.hud.potionBlinkWhenEnding && !effect.method_48559() && effect.method_5584() < 200) {
         boolean on = (System.currentTimeMillis() / 250L) % 2L == 0L;
         durationColor = CustomThemeRenderer.applyHudOpacity(config, on ? 0xFFFF5555 : 0xFF7A2A2A);
      }
      int levelColor = CustomThemeRenderer.applyHudOpacity(config, 0xFFFFFFFF);
      String duration = getTimerDuration(effect);
      int durationWidth = client.field_1772.method_1727(duration);
      context.method_51448().pushMatrix();
      context.method_51448().translate((float)(x + 8), (float)(y + 12));
      context.method_51448().scale(ts, ts);
      context.method_27535(client.field_1772, class_2561.method_43470(duration), -durationWidth / 2, 0, durationColor);
      context.method_51448().popMatrix();
      if (effect.method_5578() > 0) {
         String amp = getAmplifierText(effect.method_5578() + 1);
         int ampWidth = client.field_1772.method_1727(amp);
         context.method_51448().pushMatrix();
         context.method_51448().translate((float)(x + 15), (float)(y - 1));
         context.method_51448().scale(ts, ts);
         context.method_27535(client.field_1772, class_2561.method_43470(amp), -ampWidth, 0, levelColor);
         context.method_51448().popMatrix();
      }

   }

   private static void renderCompactHearts(class_332 context, class_310 client, TurtModConfig config) {
      float hp = client.field_1724.method_6032();
      float maxHp = client.field_1724.method_6063();
      float absorption = client.field_1724.method_6067();
      String hpText = com.turtmod.utils.Fmt.num(hp, 1) + " / " + com.turtmod.utils.Fmt.num(maxHp, 1);
      if (absorption > 0.0F) {
         hpText = hpText + " +" + com.turtmod.utils.Fmt.num(absorption, 1);
      }

      int x = client.method_22683().method_4486() / 2 - 28;
      int y = client.method_22683().method_4502() - 41;
      int width = client.field_1772.method_1727("HP " + hpText) + 12;
      CustomThemeRenderer.renderThemedBox(context, x, y, width, 14, config);
      context.method_27535(client.field_1772, class_2561.method_43470("HP " + hpText), x + 6, y + 3, CustomThemeRenderer.getTextColor(config));
   }

   private static void sortEffects(List<class_1293> effects, TurtModConfig.PotionSortMode mode) {
      Comparator var10000;
      switch (mode) {
         case DURATION_ASC -> var10000 = Comparator.comparingInt(class_1293::method_5584);
         case AMPLIFIER_DESC -> var10000 = Comparator.comparingInt(class_1293::method_5578).reversed().thenComparing(Comparator.comparingInt(class_1293::method_5584).reversed());
         case AMPLIFIER_ASC -> var10000 = Comparator.comparingInt(class_1293::method_5578).thenComparingInt(class_1293::method_5584);
         case NAME_ASC -> var10000 = Comparator.comparing(HudPanelsFeature::buildPotionName, String.CASE_INSENSITIVE_ORDER);
         case NAME_DESC -> var10000 = Comparator.comparing(HudPanelsFeature::buildPotionName, String.CASE_INSENSITIVE_ORDER).reversed();
         case DURATION_DESC -> var10000 = Comparator.comparingInt(class_1293::method_5584).reversed();
         default -> var10000 = Comparator.comparingInt(class_1293::method_5584).reversed();
      }

      Comparator<class_1293> comparator = var10000;
      effects.sort(comparator);
   }

   private static void sortEffectsByLongestDuration(List<class_1293> effects) {
      effects.sort((a, b) -> {
         boolean aInfinite = isInfinitePotion(a);
         boolean bInfinite = isInfinitePotion(b);
         if (aInfinite != bInfinite) {
            return aInfinite ? -1 : 1;
         }
         return Integer.compare(b.method_5584(), a.method_5584());
      });
   }

   private static boolean isInfinitePotion(class_1293 effect) {
      return effect.method_48559();
   }

   private static String buildPotionName(class_1293 effect) {
      String name = ((class_1291)effect.method_5579().comp_349()).method_5560().getString();
      if (effect.method_5578() > 0) {
         name = name + " " + toRoman(effect.method_5578() + 1);
      }

      return name;
   }

   private static String buildPotionMeta(class_1293 effect, TurtModConfig config) {
      String duration = formatDuration(effect, config);
      if (!config.hud.potionShowFlags) {
         return duration;
      } else {
         List<String> parts = new ArrayList();
         parts.add(duration);
         if (effect.method_5591()) {
            parts.add("Ambient");
         }

         if (effect.method_48559()) {
            parts.add("Infinite");
         }

         return String.join(" | ", parts);
      }
   }

   private static String getAmplifierText(int level) {
      if (level <= 0) {
         return "";
      } else {
         return level < 10 ? class_1074.method_4662("enchantment.level." + level, new Object[0]) : "**";
      }
   }

   private static String getTimerDuration(class_1293 effect) {
      if (effect.method_48559()) {
         return class_1074.method_4662("effect.duration.infinite", new Object[0]);
      } else {
         int ticks = class_3532.method_15375((float)effect.method_5584());
         int seconds = ticks / 20;
         TurtModConfig cfg = com.turtmod.TurtModClient.getConfig();
         if (cfg != null && cfg.hud.potionTimerClock) {
            return clockFormat(seconds);
         }
         if (seconds >= 3600) {
            return seconds / 3600 + "h";
         } else {
            return seconds >= 60 ? seconds / 60 + "m" : Integer.toString(seconds);
         }
      }
   }

   private static String toRoman(int value) {
      String var10000;
      switch (Math.max(1, Math.min(value, 5))) {
         case 1 -> var10000 = "I";
         case 2 -> var10000 = "II";
         case 3 -> var10000 = "III";
         case 4 -> var10000 = "IV";
         default -> var10000 = "V";
      }

      return var10000;
   }

   private static String formatDuration(class_1293 effect, TurtModConfig config) {
      if (!config.hud.potionTimerCompact) {
         return class_1292.method_5577(effect, 1.0F, 20.0F).getString();
      } else if (effect.method_48559()) {
         return "INF";
      } else {
         int seconds = Math.max(0, effect.method_5584() / 20);
         if (config.hud.potionTimerClock) {
            return clockFormat(seconds);   // "1:30" style
         }
         if (seconds >= 3600) {
            return seconds / 3600 + "h";
         } else {
            return seconds >= 60 ? seconds / 60 + "m" : Integer.toString(seconds);
         }
      }
   }

   /** m:ss (or h:mm:ss past an hour) clock format, e.g. 90s -> "1:30". */
   private static String clockFormat(int seconds) {
      // per potion per frame: plain concatenation (String.format parses the pattern every call)
      int s = seconds % 60, m = seconds / 60 % 60;
      String ss = (s < 10 ? ":0" : ":") + s;
      if (seconds >= 3600) return seconds / 3600 + (m < 10 ? ":0" : ":") + m + ss;
      return seconds / 60 + ss;
   }

   private static String trim(String value, int maxChars) {
      if (value.length() <= maxChars) {
         return value;
      } else {
         String var10000 = value.substring(0, Math.max(1, maxChars - 2));
         return var10000 + "..";
      }
   }

   static {
      ARMOR_ORDER = new class_1304[]{class_1304.field_6169, class_1304.field_6174, class_1304.field_6172, class_1304.field_6166};
   }

   private static record PanelSize(int width, int height) {
   }
}
