package com.turtmod.ui.shell;

import com.turtmod.ui.Motion;
import com.turtmod.ui.menu.Paint;
import com.turtmod.ui.menu.TurtMenuScreen;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.class_327;
import net.minecraft.class_332;

/**
 * The Ctrl+K command palette: one search over everything a screen offers (modules, settings, General
 * sections, places to go). Each screen hands it a list of {@link Source}s; results are grouped by category,
 * best first. Fully keyboard driven: type, Up/Down, Enter, Esc.
 */
public final class ShellPalette {
   /** One result. {@code score} orders results inside its category (higher first). */
   public record Item(String category, String label, String sub, String[] icon, float score, Runnable run) {
   }

   /** Adds the results for {@code query} (empty query = a few useful defaults). */
   @FunctionalInterface
   public interface Source {
      void collect(String query, List<Item> out);
   }

   private static final int MAX = 9;

   private final List<Source> sources;
   private String query = "";
   private final List<Item> shown = new ArrayList<>();
   private int sel;
   private boolean closed;
   private float open;
   private long lastNs = System.nanoTime();
   // geometry of the drawn rows, for clicks
   private float boxX, boxY, boxW, rowsY;
   private static final float ROW = 18f;
   private int lastMx = -1, lastMy = -1;
   private boolean mouseMoved;

   public ShellPalette(List<Source> sources) {
      this.sources = sources;
      this.refresh();
   }

   public boolean closed() {
      return this.closed;
   }

   private void refresh() {
      List<Item> all = new ArrayList<>();
      for (Source s : this.sources) {
         try {
            s.collect(this.query.trim(), all);
         } catch (RuntimeException ignored) {
         }
      }
      // group by category in first-seen order, best category first (by its best item); empty query: recent first
      Map<String, List<Item>> groups = new LinkedHashMap<>();
      if (this.query.isBlank()) {
         List<String> recent = com.turtmod.utils.PlayData.recentCommands();
         List<Item> rec = new ArrayList<>();
         for (int r = 0; r < recent.size(); r++) {
            for (Item i : all) {
               if (i.label().equals(recent.get(r))) {
                  rec.add(new Item("Recent", i.label(), i.sub(), i.icon(), 100 - r, i.run()));
                  break;
               }
            }
         }
         if (!rec.isEmpty()) {
            groups.put("Recent", rec);
            List<String> labels = new ArrayList<>();
            for (Item i : rec) labels.add(i.label());
            all.removeIf(i -> labels.contains(i.label()));
         }
      }
      for (Item i : all) groups.computeIfAbsent(i.category(), k -> new ArrayList<>()).add(i);
      List<List<Item>> ordered = new ArrayList<>(groups.values());
      for (List<Item> g : ordered) g.sort((a, b) -> Float.compare(b.score(), a.score()));
      if (!this.query.isBlank()) ordered.sort((a, b) -> Float.compare(b.get(0).score(), a.get(0).score()));
      this.shown.clear();
      for (List<Item> g : ordered) {
         for (Item i : g) {
            if (this.shown.size() >= MAX) break;
            this.shown.add(i);
         }
      }
      this.sel = Math.max(0, Math.min(this.sel, this.shown.size() - 1));
   }

   private void run(int index) {
      if (index < 0 || index >= this.shown.size()) return;
      this.closed = true;
      com.turtmod.utils.PlayData.rememberCommand(this.shown.get(index).label());
      Runnable r = this.shown.get(index).run();
      if (r != null) r.run();
   }

   public void render(class_332 ctx, class_327 f, int sw, int sh, int mx, int my) {
      long now = System.nanoTime();
      float dt = Math.min((now - this.lastNs) / 1e9f, 0.1f);
      this.lastNs = now;
      this.open = Paint.approach(this.open, 1f, dt, 18f);
      ctx.method_25294(0, 0, sw, sh, Paint.alpha(0x99000000, this.open));
      float w = Math.min(320, sw - 24);
      float x = (sw - w) / 2f;
      float y = Math.max(12, sh * 0.18f) + Motion.slide((1f - this.open) * 8f);
      int rowsN = Math.max(1, this.shown.size());
      // category captions add height
      int captions = 0;
      String last = null;
      for (Item i : this.shown) {
         if (!i.category().equals(last)) captions++;
         last = i.category();
      }
      float h = 26 + rowsN * ROW + captions * 11 + 18;
      this.boxX = x;
      this.boxY = y;
      this.boxW = w;
      Paint.shadow(ctx, x, y, w, h, 10, 10, 0xFF000000);
      com.turtmod.ui.kit.PixelBox.round(ctx, x, y, w, h, 10, Paint.alpha(TurtMenuScreen.PANEL, this.open));
      // input line
      ShellIcons.draw(ctx, ShellIcons.SEARCH, x + 10, y + 8, 10, TurtMenuScreen.MUTED);
      String shownQ = this.query.isEmpty() ? "Search anything: modules, servers, worlds, actions" : this.query + (Motion.caretOn() ? "_" : "");
      Paint.text(ctx, f, Paint.fit(f, shownQ, w - 70, 1f), x + 26, y + 9, this.query.isEmpty() ? TurtMenuScreen.FAINT : TurtMenuScreen.TEXT);
      Paint.textScaled(ctx, f, "Ctrl+K", x + w - 36, y + 10, 0.75f, TurtMenuScreen.FAINT);
      Paint.rect(ctx, x, y + 25, w, 1, TurtMenuScreen.LINE);
      float cy = y + 30;
      this.rowsY = cy;
      if (this.shown.isEmpty()) {
         Paint.text(ctx, f, "Nothing matches \"" + this.query + "\"", x + 12, cy + 5, TurtMenuScreen.MUTED);
      }
      this.mouseMoved = mx != this.lastMx || my != this.lastMy;
      this.lastMx = mx;
      this.lastMy = my;
      last = null;
      int idx = 0;
      for (Item it : this.shown) {
         if (!it.category().equals(last)) {
            Paint.textScaled(ctx, f, it.category().toUpperCase(java.util.Locale.ROOT), x + 12, cy + 2, 0.7f, TurtMenuScreen.FAINT);
            cy += 11;
         }
         last = it.category();
         boolean hov = mx >= x + 4 && mx < x + w - 4 && my >= cy && my < cy + ROW;
         if (hov && this.mouseMoved) this.sel = idx;
         boolean on = idx == this.sel;
         if (on) com.turtmod.ui.kit.PixelBox.round(ctx, x + 4, cy, w - 8, ROW - 1, 5, TurtMenuScreen.SURFACE_2);
         if (on) com.turtmod.ui.kit.PixelBox.round(ctx, x + 4, cy + 4, 2, ROW - 9, 1, TurtMenuScreen.ACCENT);
         if (it.icon() != null) ShellIcons.draw(ctx, it.icon(), x + 12, cy + 4, 9, on ? TurtMenuScreen.ACCENT : TurtMenuScreen.MUTED);
         float tx = x + 27;
         Paint.text(ctx, f, Paint.fit(f, it.label(), w * 0.5f, 1f), tx, cy + 5, TurtMenuScreen.TEXT);
         if (it.sub() != null && !it.sub().isEmpty()) {
            float lw = Math.min(f.method_1727(it.label()), w * 0.5f);
            Paint.textScaled(ctx, f, Paint.fit(f, it.sub(), w - (tx - x) - lw - 22, 0.75f), tx + lw + 8, cy + 6, 0.75f, TurtMenuScreen.FAINT);
         }
         if (on) Paint.textScaled(ctx, f, "Enter", x + w - 30, cy + 6, 0.75f, TurtMenuScreen.MUTED);
         cy += ROW;
         idx++;
      }
      Paint.textScaled(ctx, f, "↑↓ move   Enter open   Esc close", x + 12, y + h - 12, 0.7f, TurtMenuScreen.FAINT);
   }

   /** Mouse click: runs a row, or closes when clicking outside. Always consumes the click. */
   public boolean click(double mx, double my) {
      if (mx < this.boxX || mx > this.boxX + this.boxW || my < this.boxY) {
         this.closed = true;
         return true;
      }
      float cy = this.rowsY;
      String last = null;
      for (int i = 0; i < this.shown.size(); i++) {
         Item it = this.shown.get(i);
         if (!it.category().equals(last)) cy += 11;
         last = it.category();
         if (my >= cy && my < cy + ROW) {
            this.run(i);
            return true;
         }
         cy += ROW;
      }
      return true;
   }

   /** Key press (GLFW code). Always consumes it. */
   public boolean key(int key) {
      switch (key) {
         case 256 -> this.closed = true;                                       // Esc
         case 257, 335 -> this.run(this.sel);                                  // Enter
         case 264 -> this.sel = this.shown.isEmpty() ? 0 : (this.sel + 1) % this.shown.size();   // Down
         case 265 -> this.sel = this.shown.isEmpty() ? 0 : Math.floorMod(this.sel - 1, this.shown.size());   // Up
         case 259 -> {                                                         // Backspace
            if (!this.query.isEmpty()) {
               this.query = this.query.substring(0, this.query.length() - 1);
               this.sel = 0;
               this.refresh();
            }
         }
         default -> {
         }
      }
      return true;
   }

   public void chr(char c) {
      if (c < ' ' || c == 127 || this.query.length() >= 40) return;
      this.query += c;
      this.sel = 0;
      this.refresh();
   }
}
