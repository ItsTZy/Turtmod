package com.turtmod.visual;

import com.turtmod.config.TurtModConfig;
import net.minecraft.class_1792;
import net.minecraft.class_1799;
import net.minecraft.class_1802;
import net.minecraft.class_332;

/**
 * Highlighter (own code; same rules and default colours as TheMasterKitty's MIT "Highlighter"): fills the slot behind
 * PvP items with a solid colour - crossbow piercing/multishot, mace breach/density, totem, elytra, rocket, pearl,
 * golden apple, XP bottle, end crystal, obsidian, respawn anchor, glowstone. Inventories always, hotbar optional.
 */
public final class Highlighter {
   /** Config keys (gradient keys too), names shown in the module page, default colours. */
   public static final String[] KEYS = {"piercing", "multishot", "breach", "density", "totem", "elytra", "rocket", "pearl",
      "gapple", "xp", "crystal", "obsidian", "anchor", "glowstone"};
   public static final String[] NAMES = {"Crossbow: Piercing", "Crossbow: Multishot", "Mace: Breach", "Mace: Density", "Totem",
      "Elytra", "Rocket", "Ender Pearl", "Golden Apple", "XP Bottle", "End Crystal", "Obsidian", "Respawn Anchor", "Glowstone"};
   public static final int[] DEFAULTS = {0xFFFF0000, 0xFF00FF00, 0xFF00FFD9, 0xFF00AAFF, 0xFFFFC800, 0xFFDBDBDB, 0xFFF26A39,
      0xFF13A889, 0xFFF7BF09, 0xFFAFF26A, 0xFFF23AF5, 0xFF2D2B2B, 0xFF8F14E5, 0xFFFFDE00};

   public static boolean on(TurtModConfig c) {
      return c != null && c.misc.enabled && c.visual.highlighter;
   }

   private static boolean ench(class_1799 st, String id) {
      for (var e : st.method_58657().method_57534()) {
         if (e.method_40230().map(k -> k.method_29177().method_12832().equals(id)).orElse(false)) return true;
      }
      return false;
   }

   /** Index into KEYS for this stack, or -1. */
   public static int kind(class_1799 st) {
      if (st == null || st.method_7960()) return -1;
      class_1792 it = st.method_7909();
      if (it == class_1802.field_8399) return ench(st, "multishot") ? 1 : ench(st, "piercing") ? 0 : -1;
      if (it == class_1802.field_49814) return ench(st, "breach") ? 2 : ench(st, "density") ? 3 : -1;
      if (it == class_1802.field_8288) return 4;
      if (it == class_1802.field_8833) return 5;
      if (it == class_1802.field_8639) return 6;
      if (it == class_1802.field_8634) return 7;
      if (it == class_1802.field_8463) return 8;
      if (it == class_1802.field_8287) return 9;
      if (it == class_1802.field_8301) return 10;
      if (it == class_1802.field_8281) return 11;
      if (it == class_1802.field_23141) return 12;
      if (it == class_1802.field_8801) return 13;
      return -1;
   }

   public static int color(TurtModConfig c, int k) {
      return k >= 0 && k < c.visual.highlighterColors.length ? c.visual.highlighterColors[k] : 0;
   }

   // ------------------------------------------------------------------ custom items (config/turtmod/highlight.txt)

   private static java.util.Map<class_1792, Integer> custom = java.util.Map.of();
   private static long customCheckedAt;

   public static java.nio.file.Path customFile() {
      return net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve("turtmod").resolve("highlight.txt");
   }

   /** Gradient keys (in cfg.gradients) for your own items and enchantments. */
   public static final String ITEM_GRAD = "highlighter.item.", ENCH_GRAD = "highlighter.ench.";
   private static final java.util.Map<class_1792, String> CUSTOM_KEYS = new java.util.HashMap<>();
   private static String lastEnchKey;
   private static int customHash = 0;
   private static java.util.Map<String, Integer> customFrom;

   /** Item -> colour from the config list (rebuilt only when the list changes; checked at most once a second). */
   private static java.util.Map<class_1792, Integer> custom() {
      long now = System.currentTimeMillis();
      if (now - customCheckedAt < 1000) return custom;
      customCheckedAt = now;
      com.turtmod.config.TurtModConfig c = com.turtmod.TurtModClient.getConfig();
      if (c == null) return custom;
      if (!c.visual.highlighterFileImported) importFile(c);
      java.util.Map<String, Integer> src = c.visual.highlighterCustom;
      if (src == null) return custom = java.util.Map.of();
      int h = src.hashCode();
      if (src == customFrom && h == customHash) return custom;
      customFrom = src;
      customHash = h;
      java.util.Map<class_1792, Integer> m = new java.util.HashMap<>();
      CUSTOM_KEYS.clear();
      for (var e : src.entrySet()) {
         net.minecraft.class_2960 rid = net.minecraft.class_2960.method_12829(e.getKey());
         if (rid == null || e.getValue() == null) continue;
         var item = net.minecraft.class_7923.field_41178.method_63535(rid);
         if (item != class_1802.field_8162) {
            m.put(item, e.getValue());
            CUSTOM_KEYS.put(item, ITEM_GRAD + e.getKey());
         }
      }
      return custom = m;
   }

   /** One time: the old highlight.txt lines go into the config list. */
   private static void importFile(com.turtmod.config.TurtModConfig c) {
      c.visual.highlighterFileImported = true;
      if (c.visual.highlighterCustom == null) c.visual.highlighterCustom = new java.util.LinkedHashMap<>();
      try {
         java.nio.file.Path p = customFile();
         if (java.nio.file.Files.exists(p)) {
            for (String line : java.nio.file.Files.readAllLines(p)) {
               line = line.trim();
               int eq = line.indexOf('=');
               if (line.isEmpty() || line.startsWith("#") || eq < 1) continue;
               String id = line.substring(0, eq).trim().toLowerCase(java.util.Locale.ROOT);
               String col = line.substring(eq + 1).trim().replace("#", "");
               try {
                  int rgb = (int) Long.parseLong(col, 16);
                  c.visual.highlighterCustom.putIfAbsent(id.contains(":") ? id : "minecraft:" + id, col.length() > 6 ? rgb : 0xFF000000 | rgb);
               } catch (NumberFormatException ignored) {
               }
            }
         }
      } catch (Exception ignored) {
      }
      com.turtmod.config.ConfigManager.save(c);
   }

   /** Your item + enchantment combos (mace + density...): colour of the first enchantment on this item that has one. */
   private static Integer comboColor(class_1799 st, TurtModConfig c) {
      var all = c.visual.highlighterItemEnchants;
      if (all == null || all.isEmpty()) return null;
      class_1792 item = st.method_7909();
      String itemId = ITEM_IDS.computeIfAbsent(item, i -> net.minecraft.class_7923.field_41178.method_10221(i).toString());
      java.util.Map<String, Integer> m = all.get(itemId);
      if (m == null || m.isEmpty()) return null;
      Integer col = comboIn(st.method_58657(), m, itemId);
      if (col != null) return col;
      var stored = st.method_58694(net.minecraft.class_9334.field_49643);   // enchanted books
      return stored != null ? comboIn(stored, m, itemId) : null;
   }

   private static Integer comboIn(net.minecraft.class_9304 list, java.util.Map<String, Integer> m, String itemId) {
      for (var e : list.method_57534()) {
         var key = e.method_40230().orElse(null);
         if (key == null) continue;
         String id = ENCH_IDS.computeIfAbsent(key, k -> k.method_29177().toString());
         Integer col = m.get(id);
         if (col != null) {
            lastEnchKey = ENCH_KEYS.computeIfAbsent(itemId + "|" + id, i -> ENCH_GRAD + i);
            return col;
         }
      }
      return null;
   }

   private static final java.util.Map<class_1792, String> ITEM_IDS = new java.util.HashMap<>();
   private static final java.util.Map<net.minecraft.class_5321<net.minecraft.class_1887>, String> ENCH_IDS = new java.util.HashMap<>();
   private static final java.util.Map<String, String> ENCH_KEYS = new java.util.HashMap<>();

   /** Every enchantment id: the world's list when you're in one (includes server/datapack ones), else vanilla's. */
   public static java.util.List<String> enchantIds() {
      java.util.TreeSet<String> out = new java.util.TreeSet<>();
      try {
         var mc = net.minecraft.class_310.method_1551();
         if (mc.field_1687 != null) {
            var reg = mc.field_1687.method_30349().method_30530(net.minecraft.class_7924.field_41265);
            for (var id : reg.method_10235()) out.add(id.toString());
         }
      } catch (RuntimeException ignored) {
      }
      if (out.isEmpty()) {
         for (String id : new String[]{"aqua_affinity", "bane_of_arthropods", "binding_curse", "blast_protection", "breach", "channeling",
            "density", "depth_strider", "efficiency", "feather_falling", "fire_aspect", "fire_protection", "flame", "fortune", "frost_walker",
            "impaling", "infinity", "knockback", "looting", "loyalty", "luck_of_the_sea", "lunge", "lure", "mending", "multishot", "piercing", "power",
            "projectile_protection", "protection", "punch", "quick_charge", "respiration", "riptide", "sharpness", "silk_touch", "smite",
            "soul_speed", "sweeping_edge", "swift_sneak", "thorns", "unbreaking", "vanishing_curse", "wind_burst"}) out.add("minecraft:" + id);
      }
      return new java.util.ArrayList<>(out);
   }

   /** Fill (or outline) the 16x16 slot at x,y behind the item (call before the item is drawn). */
   public static void draw(class_332 ctx, class_1799 st, int x, int y, TurtModConfig c) {
      if (st == null || st.method_7960()) return;
      int k = kind(st);
      int a = Math.round(c.visual.highlighterOpacity * 2.55f) << 24;
      int top, bot;
      Integer combo = comboColor(st, c);   // your item + enchantment combos win over everything
      String comboKey = combo != null ? lastEnchKey : null;
      if (combo == null && k >= 0 && c.visual.highlighterOn[k]) {
         TurtModConfig.GradientDef g = c.gradients.get("highlighter." + KEYS[k]);
         boolean grad = g != null && g.isGradient();
         top = ((grad ? g.colorAt(0f) : color(c, k)) & 0xFFFFFF) | a;
         bot = grad ? (g.colorAt(1f) & 0xFFFFFF) | a : top;
      } else {
         Integer cc = combo;
         String gk = comboKey;
         if (cc == null) {
            cc = custom().get(st.method_7909());
            gk = cc != null ? CUSTOM_KEYS.get(st.method_7909()) : null;
         }
         if (cc == null) return;
         TurtModConfig.GradientDef g = gk != null && !c.gradients.isEmpty() ? c.gradients.get(gk) : null;
         if (g != null && g.isGradient()) {
            top = (g.colorAt(0f) & 0xFFFFFF) | a;
            bot = (g.colorAt(1f) & 0xFFFFFF) | a;
         } else {
            top = bot = (cc & 0xFFFFFF) | a;
         }
      }
      if (c.visual.highlighterBorder) {
         ctx.method_25294(x, y, x + 16, y + 1, top);
         ctx.method_25294(x, y + 15, x + 16, y + 16, bot);
         ctx.method_25296(x, y + 1, x + 1, y + 15, top, bot);
         ctx.method_25296(x + 15, y + 1, x + 16, y + 15, top, bot);
      } else if (top == bot) {
         ctx.method_25294(x, y, x + 16, y + 16, top);
      } else {
         ctx.method_25296(x, y, x + 16, y + 16, top, bot);
      }
   }

   private Highlighter() {}
}
