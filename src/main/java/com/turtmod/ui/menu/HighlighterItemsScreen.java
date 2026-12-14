package com.turtmod.ui.menu;

import com.turtmod.TurtModClient;
import com.turtmod.config.ConfigManager;
import com.turtmod.config.TurtModConfig;
import com.turtmod.ui.TurtColorPicker;
import com.turtmod.ui.menu.Paint;
import com.turtmod.ui.menu.TurtMenuScreen;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.class_11905;
import net.minecraft.class_11908;
import net.minecraft.class_11909;
import net.minecraft.class_1799;
import net.minecraft.class_2561;
import net.minecraft.class_2960;
import net.minecraft.class_327;
import net.minecraft.class_332;
import net.minecraft.class_437;
import net.minecraft.class_7923;

/**
 * The Highlighter's own item list: every item (type to search). Items you gave a colour sit at the top with their
 * swatch and a remove button; click any item to add it / pick its colour.
 */
public class HighlighterItemsScreen extends class_437 {
   private static final int DEFAULT_COLOR = 0xFFFFD166;
   private static final int ROW = 22;

   private final class_437 parent;
   private final List<String> allIds = new ArrayList<>();
   private final List<String> shown = new ArrayList<>();
   private final Map<String, class_1799> eggs = new HashMap<>();
   private final List<float[]> hits = new ArrayList<>();   // {x, y, w, h, kind, index}
   private String query = "";
   private float scroll, scrollTarget, maxScroll, open, time;
   private long lastNs = System.nanoTime();
   private TurtColorPicker picker;
   private String editing;
   private float[] pendingChip;

   private final boolean enchants;   // false = your items, true = enchantments
   private final String forItem;   // enchantments of this one item (null = on any item)
   private final com.turtmod.ui.kit.EditSession session;
   /** Gradient colours live in their own map: Cancel puts those back too. */
   private final com.turtmod.ui.kit.EditSession gradSession = new com.turtmod.ui.kit.EditSession(cfg().gradients,
      new com.google.gson.reflect.TypeToken<java.util.HashMap<String, com.turtmod.config.TurtModConfig.GradientDef>>() { }.getType());

   private String gradKey(String id) {
      if (this.enchants && this.forItem != null) return com.turtmod.visual.Highlighter.ENCH_GRAD + this.forItem + "|" + id;
      return (this.enchants ? com.turtmod.visual.Highlighter.ENCH_GRAD : com.turtmod.visual.Highlighter.ITEM_GRAD) + id;
   }

   public HighlighterItemsScreen(class_437 parent) {
      this(parent, false);
   }

   public HighlighterItemsScreen(class_437 parent, boolean enchants) {
      this(parent, enchants, null);
   }

   /** forItem != null: colours for that item when it has a given enchantment (mace + density, mace + breach). */
   public HighlighterItemsScreen(class_437 parent, boolean enchants, String forItem) {
      super(class_2561.method_43470(enchants ? "Highlighter Enchantments" : "Highlighter Items"));
      this.parent = parent;
      this.enchants = enchants;
      this.forItem = forItem;
      this.session = new com.turtmod.ui.kit.EditSession(this.map(), new com.google.gson.reflect.TypeToken<java.util.LinkedHashMap<String, Integer>>() { }.getType());
   }

   private static TurtModConfig cfg() {
      return TurtModClient.getConfig();
   }

   private static Map<String, Map<String, Integer>> combos() {
      TurtModConfig c = cfg();
      if (c.visual.highlighterItemEnchants == null) c.visual.highlighterItemEnchants = new java.util.LinkedHashMap<>();
      c.visual.highlighterItemEnchants.values().removeIf(Map::isEmpty);
      return c.visual.highlighterItemEnchants;
   }

   private Map<String, Integer> map() {
      TurtModConfig c = cfg();
      if (this.enchants && this.forItem != null) {
         if (c.visual.highlighterItemEnchants == null) c.visual.highlighterItemEnchants = new java.util.LinkedHashMap<>();
         return c.visual.highlighterItemEnchants.computeIfAbsent(this.forItem, k -> new java.util.LinkedHashMap<>());
      }
      if (this.enchants) {
         if (c.visual.highlighterEnchants == null) c.visual.highlighterEnchants = new java.util.LinkedHashMap<>();
         return c.visual.highlighterEnchants;
      }
      if (c.visual.highlighterCustom == null) c.visual.highlighterCustom = new java.util.LinkedHashMap<>();
      return c.visual.highlighterCustom;
   }

   @Override
   protected void method_25426() {
      if (this.allIds.isEmpty()) {
         if (this.enchants) {
            this.allIds.addAll(com.turtmod.visual.Highlighter.enchantIds());
         } else {
            for (net.minecraft.class_1792 item : class_7923.field_41178) {
               class_2960 id = class_7923.field_41178.method_10221(item);
               if (id != null && item != net.minecraft.class_1802.field_8162) this.allIds.add(id.toString());
            }
         }
         this.allIds.sort(String::compareTo);
      }
      this.refilter();
   }

   private void refilter() {
      this.shown.clear();
      String q = this.query.trim().toLowerCase(Locale.ROOT);
      Map<String, Integer> colors = map();
      java.util.LinkedHashSet<String> set = new java.util.LinkedHashSet<>(colors.keySet());
      if (!this.enchants) set.addAll(combos().keySet());
      for (String id : set) {   // ones you set first
         if (q.isEmpty() || id.contains(q) || pretty(id).toLowerCase(Locale.ROOT).contains(q)) this.shown.add(id);
      }
      for (String id : this.allIds) {
         if (set.contains(id)) continue;
         if (q.isEmpty() || id.contains(q) || pretty(id).toLowerCase(Locale.ROOT).contains(q)) this.shown.add(id);
      }
   }

   private static String pretty(String id) {
      String path = id.contains(":") ? id.substring(id.indexOf(':') + 1) : id;
      StringBuilder sb = new StringBuilder();
      for (String part : path.split("_")) {
         if (part.isEmpty()) continue;
         if (sb.length() > 0) sb.append(' ');
         sb.append(Character.toUpperCase(part.charAt(0))).append(part.substring(1));
      }
      return sb.toString();
   }

   private static final class_1799 BOOK = new class_1799(net.minecraft.class_1802.field_8598);

   /** The item itself as its icon (a book for enchantments). */
   private class_1799 egg(String id) {
      if (this.enchants) return BOOK;
      return this.eggs.computeIfAbsent(id, k -> {
         class_2960 rid = class_2960.method_12829(k);
         if (rid == null) return class_1799.field_8037;
         return class_7923.field_41178.method_10223(rid).map(ref -> new class_1799(ref.comp_349())).orElse(class_1799.field_8037);
      });
   }

   private final java.util.List<com.turtmod.ui.kit.Kit.Hit> kitHits = new java.util.ArrayList<>();
   private long savedAt;

   @Override
   public void method_25394(class_332 ctx, int mx, int my, float delta) {
      com.turtmod.ui.shell.ShellTheme.refresh();   // follow the kit theme (and its fade)
      long now = System.nanoTime();
      float dt = Math.min((now - this.lastNs) / 1e9f, 0.1f);
      this.lastNs = now;
      this.time += dt;
      this.open = Paint.approach(this.open, 1f, dt, 14f);
      this.scroll = Paint.approach(this.scroll, this.scrollTarget, dt, 18f);
      this.hits.clear();
      class_327 f = this.field_22793;
      int pmx = this.picker != null ? -9999 : mx, pmy = this.picker != null ? -9999 : my;

      int sw = this.field_22789, sh = this.field_22790;
      float pw = com.turtmod.ui.kit.PanelSize.w(sw), ph = com.turtmod.ui.kit.PanelSize.h(sh);
      float px = (sw - pw) / 2f, py = (sh - ph) / 2f + (1f - this.open) * 6f;
      Paint.shadow(ctx, px, py, pw, ph, 10, 10, 0xFF000000);
      com.turtmod.ui.kit.PixelBox.round(ctx, px, py, pw, ph, 10, TurtMenuScreen.PANEL);

      // header: title + search
      String title = this.forItem != null ? pretty(this.forItem) + " + enchantment" : this.enchants ? "Enchantment colours" : "Your items";
      Paint.uiText(ctx, f, title, px + 12, py + 11, TurtMenuScreen.TEXT);
      float sx = px + 22 + Paint.uiWidth(f, title), sy = py + 7, sW = pw - (sx - px) - 10;
      com.turtmod.ui.kit.PixelBox.round(ctx, sx, sy, sW, 17, 5, this.query.isEmpty() ? TurtMenuScreen.SURFACE : Paint.mix(TurtMenuScreen.SURFACE, TurtMenuScreen.ACCENT, 0.18f));
      String q = this.query.isEmpty() ? (this.enchants ? "Type to find an enchantment" : "Type to find an item") : this.query + ((this.time % 1f) < 0.5f ? "_" : "");
      Paint.uiText(ctx, f, Paint.uiFit(f, q, sW - 14, 1f), sx + 7, sy + 5, this.query.isEmpty() ? TurtMenuScreen.FAINT : TurtMenuScreen.TEXT);
      Paint.rect(ctx, px, py + 29, pw, 1, TurtMenuScreen.LINE);

      // list
      Map<String, Integer> colors = map();
      float lx = px + 8, ly = py + 34, lw = pw - 16, lh = ph - 34 - 30;
      ctx.method_44379((int) lx, (int) ly, (int) (lx + lw), (int) (ly + lh));
      if (this.shown.isEmpty()) {
         String m = "Nothing matches that search.";
         Paint.uiText(ctx, f, m, lx + lw / 2f - Paint.uiWidth(f, m) / 2f, ly + lh / 2f - 4, TurtMenuScreen.FAINT);
      }
      int first = Math.max(0, (int) (this.scroll / ROW));
      for (int i = first; i < this.shown.size(); i++) {
         float y = ly + i * ROW - this.scroll;
         if (y > ly + lh) break;
         String id = this.shown.get(i);
         Integer col = colors.get(id);
         boolean hov = pmx >= lx && pmx < lx + lw && pmy >= Math.max(y, ly) && pmy < Math.min(y + ROW - 2, ly + lh);
         com.turtmod.ui.kit.PixelBox.round(ctx, lx, y, lw, ROW - 2, 5, hov ? TurtMenuScreen.ROW_HOVER : (col != null ? TurtMenuScreen.SURFACE : 0));
         class_1799 egg = this.egg(id);
         if (!egg.method_7960()) ctx.method_51427(egg, (int) lx + 4, (int) y + 2);
         Paint.uiText(ctx, f, pretty(id), lx + 26, y + 3, col != null ? TurtMenuScreen.TEXT : TurtMenuScreen.MUTED);
         Paint.uiTextScaled(ctx, f, id, lx + 26, y + 12.5f, 0.65f, TurtMenuScreen.FAINT);
         if (!this.enchants) {   // "Enchants" chip: this item's enchantment colours
            Map<String, Integer> cm = combos().get(id);
            int nC = cm == null ? 0 : cm.size();
            if (hov || nC > 0) {
               String cl = nC > 0 ? "Enchants (" + nC + ")" : "Enchants";
               float cw = Paint.uiWidth(f, cl) + 12, cx = lx + lw - (col != null ? 64 : 62) - cw;
               boolean ch = pmx >= cx && pmx < cx + cw && pmy >= y + 3 && pmy < y + ROW - 5;
               com.turtmod.ui.kit.PixelBox.round(ctx, cx, y + 3, cw, ROW - 8, 4, ch ? TurtMenuScreen.ACCENT : TurtMenuScreen.SURFACE);
               Paint.uiText(ctx, f, cl, cx + 6, y + 6, ch ? TurtMenuScreen.ACCENT_INK : TurtMenuScreen.TEXT);
               this.pendingChip = new float[]{cx, y + 3, cw, ROW - 8, 4, i};
            }
         }
         if (col != null) {
            float swX = lx + lw - 58;
            com.turtmod.ui.kit.PixelBox.round(ctx, swX, y + 4, 30, ROW - 10, 3, 0xFF2A2F37);
            com.turtmod.config.TurtModConfig.GradientDef gd = cfg().gradients.get(this.gradKey(id));
            if (gd != null && gd.isGradient()) {
               for (int gx = 0; gx < 30; gx++) ctx.method_25294((int) swX + gx, (int) y + 5, (int) swX + gx + 1, (int) y + ROW - 7, gd.colorAt(gx / 29f) | 0xFF000000);
            } else {
               com.turtmod.ui.kit.PixelBox.round(ctx, swX, y + 4, 30, ROW - 10, 3, col);
            }
            float rx = lx + lw - 22;
            boolean rh = pmx >= rx && pmx < rx + 16 && pmy >= y + 3 && pmy < y + ROW - 5;
            com.turtmod.ui.kit.PixelBox.round(ctx, rx, y + 3, 16, ROW - 8, 4, rh ? TurtMenuScreen.DANGER : 0);
            com.turtmod.ui.shell.ShellIcons.draw(ctx, com.turtmod.ui.shell.ShellIcons.CLOSE, (rx + 5) - 1, (y + 6) - 0.5f, 8, rh ? 0xFFFFFFFF : TurtMenuScreen.MUTED);
            this.hit(lx, y, lw, ROW - 2, 0, i, ly, lh);
            this.hit(rx, y + 3, 16, ROW - 8, 1, i, ly, lh);
         } else {
            if (hov) Paint.uiText(ctx, f, "+ colour", lx + lw - 10 - Paint.uiWidth(f, "+ colour"), y + 6, TurtMenuScreen.ACCENT);
            this.hit(lx, y, lw, ROW - 2, 0, i, ly, lh);
         }
         if (this.pendingChip != null) {
            float[] pc = this.pendingChip;
            this.hit(pc[0], pc[1], pc[2], pc[3], 4, i, ly, lh);
            this.pendingChip = null;
         }
      }
      this.maxScroll = Math.max(0, this.shown.size() * ROW - lh);
      this.scrollTarget = Math.max(0, Math.min(this.scrollTarget, this.maxScroll));
      ctx.method_44380();

      // footer: status · Clear all · Cancel · Save
      float fy = py + ph - com.turtmod.ui.kit.SaveFooter.H;
      this.kitHits.clear();
      com.turtmod.ui.kit.SaveFooter.draw(ctx, f, "footer", px, fy, pw, this.session.dirty() || this.gradSession.dirty(), this.savedAt, pmx, pmy, this.kitHits);
      if (!colors.isEmpty()) {
         float bx = px + pw - 8 - (Paint.uiWidth(f, "Save") + 20) - 4 - (Paint.uiWidth(f, "Cancel") + 16) - 4 - (Paint.uiWidth(f, "Clear all") + 14);
         this.button(ctx, f, pmx, pmy, bx, fy + 4, "Clear all", 3, TurtMenuScreen.SURFACE, TurtMenuScreen.DANGER);
      }

      if (this.picker != null) this.picker.render(ctx, f, sw, sh, mx, my);
   }

   private void hit(float x, float y, float w, float h, int kind, int index, float clipY, float clipH) {
      float top = Math.max(y, clipY), bottom = Math.min(y + h, clipY + clipH);
      if (bottom - top >= 1) this.hits.add(new float[]{x, top, w, bottom - top, kind, index});
   }

   private void button(class_332 ctx, class_327 f, int mx, int my, float x, float y, String label, int kind, int fill, int text) {
      float w = Paint.uiWidth(f, label) + 14;
      boolean hov = mx >= x && mx < x + w && my >= y && my < y + 15;
      com.turtmod.ui.kit.TurtButton.legacy(ctx, f, x, y, w, 15, label, fill, mx, my, 1f);
      this.hits.add(new float[]{x, y, w, 15, kind, -1});
   }

   private void openPicker(String id) {
      Map<String, Integer> colors = map();
      if (!colors.containsKey(id)) {
         colors.put(id, DEFAULT_COLOR);
         this.refilter();
      }
      this.editing = id;
      this.picker = new TurtColorPicker(colors.get(id), pretty(id), true, argb -> colors.put(id, argb), this::closePicker, this.gradKey(id));
   }

   private void closePicker() {
      if (this.editing != null) ConfigManager.save(cfg());
      this.editing = null;
      this.picker = null;
   }

   @Override
   public boolean method_25402(class_11909 click, boolean doubled) {
      double mx = click.comp_4798(), my = click.comp_4799();
      int button = click.method_74245();
      if (this.picker != null) {
         if (this.picker.isOutside(mx, my) && !this.picker.isEditingField()) {
            this.picker.remember();
            this.closePicker();
            return true;
         }
         this.picker.mouseClicked(mx, my, button);
         return true;
      }
      for (com.turtmod.ui.kit.Kit.Hit kh : this.kitHits) {
         if (!kh.in(mx, my)) continue;
         if (kh.id().endsWith(":cancel")) {   // undo every colour change made since the screen opened
            this.session.revert();
            this.gradSession.revert();
            ConfigManager.save(cfg());
            this.refilter();
         }
         this.session.saved();
         this.gradSession.saved();
         this.savedAt = System.currentTimeMillis();
         this.method_25419();
         return true;
      }
      for (int i = this.hits.size() - 1; i >= 0; i--) {
         float[] h = this.hits.get(i);
         if (mx < h[0] || mx >= h[0] + h[2] || my < h[1] || my >= h[1] + h[3]) continue;
         int idx = (int) h[5];
         switch ((int) h[4]) {
            case 0 -> this.openPicker(this.shown.get(idx));
            case 1 -> {
               map().remove(this.shown.get(idx));
               cfg().gradients.remove(this.gradKey(this.shown.get(idx)));
               ConfigManager.save(cfg());
               this.refilter();
            }
            case 2 -> this.method_25419();
            case 4 -> {
               if (this.field_22787 != null) this.field_22787.method_1507(new HighlighterItemsScreen(this, true, this.shown.get(idx)));
            }
            case 3 -> {
               for (String k : map().keySet()) cfg().gradients.remove(this.gradKey(k));
               map().clear();
               ConfigManager.save(cfg());
               this.refilter();
            }
            default -> {
               continue;
            }
         }
         return true;
      }
      return super.method_25402(click, doubled);
   }

   @Override
   public boolean method_25403(class_11909 click, double dx, double dy) {
      if (this.picker != null && this.picker.mouseDragged(click.comp_4798(), click.comp_4799())) return true;
      return super.method_25403(click, dx, dy);
   }

   @Override
   public boolean method_25406(class_11909 click) {
      if (this.picker != null) {
         this.picker.mouseReleased();
         return true;
      }
      return super.method_25406(click);
   }

   @Override
   public boolean method_25401(double mx, double my, double h, double v) {
      if (this.picker != null) return true;
      this.scrollTarget = (float) Math.max(0, Math.min(this.maxScroll, this.scrollTarget - v * 30));
      return true;
   }

   @Override
   public boolean method_25400(class_11905 input) {
      char ch = (char) input.comp_4793();
      if (this.picker != null) {
         this.picker.charTyped(ch);
         return true;
      }
      if (ch >= ' ' && ch != 127 && this.query.length() < 32) {
         this.query += ch;
         this.scrollTarget = 0;
         this.refilter();
         return true;
      }
      return super.method_25400(input);
   }

   @Override
   public boolean method_25404(class_11908 input) {
      int key = input.comp_4795();
      if (this.picker != null) {
         if (key == 256 && !this.picker.isEditingField()) {
            this.picker.remember();
            this.closePicker();
            return true;
         }
         this.picker.keyPressed(key);
         return true;
      }
      if (key == 259 && !this.query.isEmpty()) {
         this.query = this.query.substring(0, this.query.length() - 1);
         this.refilter();
         return true;
      }
      if (key == 256 && !this.query.isEmpty()) {
         this.query = "";
         this.refilter();
         return true;
      }
      return super.method_25404(input);
   }

   @Override
   public void method_25419() {
      if (this.field_22787 != null) this.field_22787.method_1507(this.parent);
   }
}
