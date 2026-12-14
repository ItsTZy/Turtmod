package com.turtmod.config;

import com.turtmod.ui.menu.Paint;
import com.turtmod.ui.menu.TurtMenuScreen;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.class_11905;
import net.minecraft.class_11908;
import net.minecraft.class_11909;
import net.minecraft.class_2561;
import net.minecraft.class_327;
import net.minecraft.class_332;
import net.minecraft.class_437;

/**
 * Every TurtMod key on one page: searchable, grouped by module, with a red tag when a key clashes with another
 * TurtMod key or a vanilla control. Click a key to rebind it (combos allowed), ↺ resets, ✕ clears.
 * Type to search; "@conflicts" / "@unbound" also work as filters.
 */
public class KeybindsScreen extends com.turtmod.ui.kit.ScaledScreen {
   private static final String[] FILTERS = {"All", "Bound", "Conflicts", "Unbound"};
   private final class_437 parent;
   private String query = "";
   private int filter = 0;
   private float scroll, scrollTarget, maxScroll;
   private float open;
   private long lastNs = System.nanoTime();

   private record Row(String header, TurtKeys.Entry entry, TurtKeys.Combo combo, List<String> conflicts) {
   }

   private record Hit(String kind, float x, float y, float w, float h, Object payload) {
      boolean in(double mx, double my) {
         return mx >= x && mx < x + w && my >= y && my < y + h;
      }
   }

   private final List<Row> rows = new ArrayList<>();
   private final List<Hit> hits = new ArrayList<>();
   private int conflictCount;

   public KeybindsScreen(class_437 parent) {
      super(class_2561.method_43470("TurtMod Keybinds"));
      this.parent = parent;
   }

   @Override
   protected void method_25426() {
      this.rebuild();
   }

   private void rebuild() {
      this.rows.clear();
      this.conflictCount = 0;
      String q = this.query.trim().toLowerCase(Locale.ROOT);
      int f = this.filter;
      if (q.equals("@conflicts")) {
         f = 2;
         q = "";
      } else if (q.equals("@unbound")) {
         f = 3;
         q = "";
      }
      TurtKeys.ComboIndex index = new TurtKeys.ComboIndex();   // one scan for the whole page
      for (Map.Entry<String, List<TurtKeys.Entry>> g : TurtKeys.grouped().entrySet()) {
         boolean headerDone = false;
         for (TurtKeys.Entry e : g.getValue()) {
            TurtKeys.Combo c = e.get();
            List<String> conf = index.conflicts(e, c);
            List<String> over = index.overlaps(c);   // Ctrl+K also presses a vanilla key bound to plain K
            if (!over.isEmpty()) {
               conf = new java.util.ArrayList<>(conf);
               for (String o : over) conf.add(o + " (same key)");
            }
            if (!conf.isEmpty()) this.conflictCount++;
            if (f == 1 && !c.bound()) continue;
            if (f == 2 && conf.isEmpty()) continue;
            if (f == 3 && c.bound()) continue;
            if (!q.isEmpty() && !(e.name().toLowerCase(Locale.ROOT).contains(q) || g.getKey().toLowerCase(Locale.ROOT).contains(q)
                  || (c.bound() && c.label().toLowerCase(Locale.ROOT).contains(q)))) {
               continue;
            }
            this.rows.add(new Row(headerDone ? null : g.getKey(), e, c, conf));
            headerDone = true;
         }
      }
   }

   @Override
   protected void renderScaled(class_332 ctx, int mx, int my, float delta) {
      com.turtmod.ui.shell.ShellTheme.refresh();   // kit theme colours
      long now = System.nanoTime();
      float dt = Math.min((now - this.lastNs) / 1e9f, 0.1f);
      this.lastNs = now;
      this.open = Paint.approach(this.open, 1f, dt, 14f);
      this.scroll = Paint.approach(this.scroll, this.scrollTarget, dt, 18f);
      this.hits.clear();
      class_327 font = this.field_22793;
      ctx.method_25294(0, 0, this.field_22789, this.field_22790, Paint.alpha(0xAA000000, this.open));

      float w = com.turtmod.ui.kit.PanelSize.w(this.field_22789), h = com.turtmod.ui.kit.PanelSize.h(this.field_22790);
      float x = (this.field_22789 - w) / 2f, y = (this.field_22790 - h) / 2f + (1f - this.open) * 6f;
      Paint.shadow(ctx, x, y, w, h, 10, 10, 0xFF000000);
      com.turtmod.ui.kit.PixelBox.round(ctx, x, y, w, h, 10, TurtMenuScreen.PANEL);

      // header: back, title, search
      boolean backHov = mx >= x + 8 && mx < x + 24 && my >= y + 8 && my < y + 24;
      com.turtmod.ui.kit.PixelBox.round(ctx, x + 8, y + 8, 16, 16, 4, backHov ? TurtMenuScreen.SURFACE_2 : TurtMenuScreen.SURFACE);
      com.turtmod.ui.shell.ShellIcons.draw(ctx, com.turtmod.ui.shell.ShellIcons.CHEV_LEFT, (x + 14) - 1, (y + 12) - 0.5f, 8, TurtMenuScreen.TEXT);
      this.hits.add(new Hit("back", x + 8, y + 8, 16, 16, null));
      Paint.uiText(ctx, font, "Keybinds", x + 30, y + 12, TurtMenuScreen.TEXT);
      float sx = x + 30 + Paint.uiWidth(font, "Keybinds") + 12, sw = x + w - 10 - sx;
      com.turtmod.ui.kit.PixelBox.round(ctx, sx, y + 7, sw, 18, 5, TurtMenuScreen.SURFACE);
      boolean hasQ = !this.query.isEmpty();
      String shown = hasQ ? this.query + ((System.currentTimeMillis() / 500) % 2 == 0 ? "_" : "") : "Type to search keys, modules or @conflicts";
      Paint.uiText(ctx, font, Paint.uiFit(font, shown, sw - 12, 1f), sx + 6, y + 12, hasQ ? TurtMenuScreen.TEXT : TurtMenuScreen.FAINT);

      // filter chips
      float fx = x + 10, fy = y + 31;
      for (int i = 0; i < FILTERS.length; i++) {
         String l = FILTERS[i] + (i == 2 && this.conflictCount > 0 ? " (" + this.conflictCount + ")" : "");
         float cw = Paint.uiWidth(font, l) * Paint.eff(0.8f) + 12;
         boolean active = this.filter == i;
         com.turtmod.ui.kit.PixelBox.round(ctx, fx, fy, cw, 13, 4, active ? TurtMenuScreen.ACCENT_WEAK : TurtMenuScreen.SURFACE);
         int tc = active ? TurtMenuScreen.ACCENT : (i == 2 && this.conflictCount > 0 ? 0xFFFF8A80 : TurtMenuScreen.MUTED);
         Paint.uiTextScaled(ctx, font, l, fx + 6, fy + 3.5f, 0.8f, tc);
         this.hits.add(new Hit("filter", fx, fy, cw, 13, i));
         fx += cw + 4;
      }
      {   // "Keyboard" chip: see every bound key on a drawn keyboard
         String kb = "Keyboard";
         float kw = Paint.uiWidth(font, kb) * Paint.eff(0.8f) + 12;
         com.turtmod.ui.kit.PixelBox.round(ctx, fx + 6, fy, kw, 13, 4, TurtMenuScreen.SURFACE);
         Paint.uiTextScaled(ctx, font, kb, fx + 12, fy + 3.5f, 0.8f, TurtMenuScreen.TEXT);
         this.hits.add(new Hit("keyboard", fx + 6, fy, kw, 13, null));
      }
      String hint = "Click a key to change it";
      Paint.uiTextScaled(ctx, font, hint, x + w - 10 - Paint.uiWidth(font, hint) * Paint.eff(0.7f), fy + 4, 0.7f, TurtMenuScreen.FAINT);

      // list
      float ly = y + 50, lh = h - 50 - 8;
      Paint.rect(ctx, x, ly - 3, w, 1, TurtMenuScreen.LINE);
      ctx.method_44379((int) x, (int) ly, (int) (x + w), (int) (ly + lh));
      float cy = ly + 2 - this.scroll;
      if (this.rows.isEmpty()) {
         String none = "No keys match";
         Paint.uiText(ctx, font, none, x + w / 2f - Paint.uiWidth(font, none) / 2f, ly + 20, TurtMenuScreen.MUTED);
      }
      for (Row r : this.rows) {
         if (r.header() != null) {
            cy += 4;
            Paint.uiTextScaled(ctx, font, r.header().toUpperCase(Locale.ROOT), x + 14, cy + 2, 0.7f, TurtMenuScreen.FAINT);
            cy += 11;
         }
         boolean conf = !r.conflicts().isEmpty();
         float rh = conf ? 26 : 20;
         boolean inView = cy + rh > ly && cy < ly + lh;
         if (inView) this.drawRow(ctx, font, mx, my, r, x + 8, cy, w - 16, rh, ly, lh);
         cy += rh + 2;
      }
      float content = cy + this.scroll - ly;
      this.maxScroll = Math.max(0, content - lh + 6);
      this.scrollTarget = Math.max(0, Math.min(this.scrollTarget, this.maxScroll));
      ctx.method_44380();
      if (this.maxScroll > 0) {
         float th = Math.max(16, lh * lh / content);
         float tt = ly + (lh - th) * (this.scroll / this.maxScroll);
         com.turtmod.ui.kit.PixelBox.round(ctx, x + w - 5, tt, 2, th, 1, 0x40FFFFFF);
      }
   }

   private void drawRow(class_332 ctx, class_327 font, int mx, int my, Row r, float x, float y, float w, float h, float clipY, float clipH) {
      boolean conf = !r.conflicts().isEmpty();
      boolean hov = mx >= x && mx < x + w && my >= y && my < y + h && my >= clipY && my < clipY + clipH;
      if (hov) com.turtmod.ui.kit.PixelBox.round(ctx, x, y, w, h, 5, 0x08FFFFFF);
      TurtKeys.Combo c = r.combo();
      String label = c.label();
      float chipW = Math.max(56, Paint.uiWidth(font, label) + 16);
      float chipX = x + w - chipW - 34;
      Paint.uiText(ctx, font, Paint.uiFit(font, r.entry().name(), chipX - x - 14, 1f), x + 6, y + 6, TurtMenuScreen.TEXT);
      if (conf) {
         String t = Paint.uiFit(font, "Conflicts with " + String.join(", ", r.conflicts()), (chipX - x - 14) / 0.7f, 1f);
         Paint.uiTextScaled(ctx, font, t, x + 6, y + 17, 0.7f, 0xFFFF8A80);
      }
      // key chip
      boolean chipHov = hov && mx >= chipX && mx < chipX + chipW;
      int fill = chipHov ? TurtMenuScreen.SURFACE_2 : TurtMenuScreen.SURFACE;
      if (conf) com.turtmod.ui.kit.PixelBox.round(ctx, chipX - 1, y + 2, chipW + 2, 16, 5, 0x80E0605A);
      com.turtmod.ui.kit.PixelBox.round(ctx, chipX, y + 3, chipW, 14, 4, fill);
      int tc = !c.bound() ? TurtMenuScreen.FAINT : (conf ? 0xFFFF8A80 : TurtMenuScreen.TEXT);
      Paint.uiText(ctx, font, label, chipX + chipW / 2f - Paint.uiWidth(font, label) / 2f, y + 6, tc);
      this.addClipped(new Hit("bind", chipX, y + 3, chipW, 14, r.entry()), clipY, clipH);
      // reset + clear
      boolean changed = !c.equals(r.entry().def());
      float rx = x + w - 30;
      if (changed) {
         boolean rh = hov && mx >= rx - 2 && mx < rx + 10;
         com.turtmod.ui.shell.ShellIcons.draw(ctx, com.turtmod.ui.shell.ShellIcons.RESET, (rx) - 1, (y + 6) - 0.5f, 8, rh ? TurtMenuScreen.ACCENT : TurtMenuScreen.FAINT);
         this.addClipped(new Hit("reset", rx - 2, y + 3, 12, 14, r.entry()), clipY, clipH);
      }
      if (c.bound()) {
         float cx = x + w - 14;
         boolean ch = hov && mx >= cx - 2 && mx < cx + 10;
         com.turtmod.ui.shell.ShellIcons.draw(ctx, com.turtmod.ui.shell.ShellIcons.CLOSE, (cx) - 1, (y + 6) - 0.5f, 8, ch ? TurtMenuScreen.DANGER : TurtMenuScreen.FAINT);
         this.addClipped(new Hit("clear", cx - 2, y + 3, 12, 14, r.entry()), clipY, clipH);
      }
   }

   private void addClipped(Hit h, float clipY, float clipH) {
      if (h.y() + h.h() > clipY && h.y() < clipY + clipH) this.hits.add(h);
   }

   @Override
   protected boolean clickScaled(class_11909 click, boolean doubled) {
      double mx = click.comp_4798(), my = click.comp_4799();
      for (int i = this.hits.size() - 1; i >= 0; i--) {
         Hit h = this.hits.get(i);
         if (!h.in(mx, my)) continue;
         switch (h.kind()) {
            case "back" -> this.method_25419();
            case "keyboard" -> {
               this.field_22787.method_1507(new KeyboardMapScreen(this));
               return true;
            }
            case "filter" -> {
               this.filter = (Integer) h.payload();
               this.scrollTarget = 0;
               this.rebuild();
            }
            case "bind" -> {
               TurtKeys.Entry e = (TurtKeys.Entry) h.payload();
               if (click.method_74245() == 1) {   // right click unbinds
                  e.set(TurtKeys.Combo.NONE);
                  this.rebuild();
               } else {
                  this.field_22787.method_1507(new KeybindListenScreen(e, () -> this));
               }
            }
            case "reset" -> {
               TurtKeys.Entry e = (TurtKeys.Entry) h.payload();
               e.set(e.def());
               this.rebuild();
            }
            case "clear" -> {
               ((TurtKeys.Entry) h.payload()).set(TurtKeys.Combo.NONE);
               this.rebuild();
            }
            default -> {
               continue;
            }
         }
         com.turtmod.ui.TurtSounds.click();
         return true;
      }
      return super.clickScaled(click, doubled);
   }

   @Override
   protected boolean scrollScaled(double mx, double my, double h, double v) {
      this.scrollTarget = Math.max(0, Math.min(this.maxScroll, this.scrollTarget - (float) v * 24));
      return true;
   }

   @Override
   public boolean method_25400(class_11905 input) {
      char ch = (char) input.comp_4793();
      if (ch >= ' ' && ch != 127 && this.query.length() < 32) {
         this.query += ch;
         this.scrollTarget = 0;
         this.rebuild();
         return true;
      }
      return super.method_25400(input);
   }

   @Override
   public boolean method_25404(class_11908 input) {
      int key = input.comp_4795();
      if (key == 259 && !this.query.isEmpty()) {
         this.query = this.query.substring(0, this.query.length() - 1);
         this.rebuild();
         return true;
      }
      if (key == 256 && !this.query.isEmpty()) {
         this.query = "";
         this.rebuild();
         return true;
      }
      return super.method_25404(input);
   }

   @Override
   public void method_25419() {
      this.field_22787.method_1507(this.parent);
   }

   @Override
   public boolean method_25421() {
      return false;
   }
}
