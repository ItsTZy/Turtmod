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
   private static long customStamp = -1, customCheckedAt;

   public static java.nio.file.Path customFile() {
      return net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve("turtmod").resolve("highlight.txt");
   }

   /** Item -> colour from the file, re-read at most once a second and only when the file changed. */
   private static java.util.Map<class_1792, Integer> custom() {
      long now = System.currentTimeMillis();
      if (now - customCheckedAt < 1000) return custom;
      customCheckedAt = now;
      try {
         java.nio.file.Path p = customFile();
         long stamp = java.nio.file.Files.exists(p) ? java.nio.file.Files.getLastModifiedTime(p).toMillis() : 0;
         if (stamp == customStamp) return custom;
         customStamp = stamp;
         java.util.Map<class_1792, Integer> m = new java.util.HashMap<>();
         if (stamp != 0) {
            for (String line : java.nio.file.Files.readAllLines(p)) {
               line = line.trim();
               int eq = line.indexOf('=');
               if (line.isEmpty() || line.startsWith("#") || eq < 1) continue;
               String id = line.substring(0, eq).trim().toLowerCase(java.util.Locale.ROOT);
               String col = line.substring(eq + 1).trim().replace("#", "");
               net.minecraft.class_2960 rid = net.minecraft.class_2960.method_12829(id.contains(":") ? id : "minecraft:" + id);
               if (rid == null) continue;
               var item = net.minecraft.class_7923.field_41178.method_63535(rid);
               if (item == class_1802.field_8162) continue;   // unknown id -> air
               try {
                  int rgb = (int) Long.parseLong(col, 16);
                  m.put(item, col.length() > 6 ? rgb : 0xFF000000 | rgb);
               } catch (NumberFormatException ignored) {
               }
            }
         }
         custom = m;
      } catch (Exception e) {
         custom = java.util.Map.of();
      }
      return custom;
   }

   /** Fill (or outline) the 16x16 slot at x,y behind the item (call before the item is drawn). */
   public static void draw(class_332 ctx, class_1799 st, int x, int y, TurtModConfig c) {
      if (st == null || st.method_7960()) return;
      int k = kind(st);
      int a = Math.round(c.visual.highlighterOpacity * 2.55f) << 24;
      int top, bot;
      if (k >= 0 && c.visual.highlighterOn[k]) {
         TurtModConfig.GradientDef g = c.gradients.get("highlighter." + KEYS[k]);
         boolean grad = g != null && g.isGradient();
         top = ((grad ? g.colorAt(0f) : color(c, k)) & 0xFFFFFF) | a;
         bot = grad ? (g.colorAt(1f) & 0xFFFFFF) | a : top;
      } else {
         Integer cc = custom().get(st.method_7909());
         if (cc == null) return;
         top = bot = (cc & 0xFFFFFF) | a;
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
