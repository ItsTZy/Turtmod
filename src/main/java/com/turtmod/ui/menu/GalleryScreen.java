package com.turtmod.ui.menu;

import com.turtmod.gallery.ScreenshotEditorScreen;
import com.turtmod.gallery.ScreenshotViewScreen;
import com.turtmod.utils.ImageClipboardUtils;
import com.turtmod.utils.TurtAsync;
import java.io.File;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.class_1011;
import net.minecraft.class_1043;
import net.minecraft.class_10799;
import net.minecraft.class_11905;
import net.minecraft.class_11908;
import net.minecraft.class_11909;
import net.minecraft.class_156;
import net.minecraft.class_2561;
import net.minecraft.class_2960;
import net.minecraft.class_310;
import net.minecraft.class_327;
import net.minecraft.class_332;
import net.minecraft.class_437;

/**
 * Screenshot gallery in the TurtMod menu style: one calm panel, search + sort, a grid of rounded
 * thumbnails with hover actions (view, edit, copy, delete), and a footer with folder actions.
 */
public class GalleryScreen extends com.turtmod.ui.kit.ScaledScreen {
   private static final String[] SORTS = {"Newest", "Oldest", "Today"};
   private static final int THUMB_W = 160, THUMB_H = 90;
   private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH);
   private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm", Locale.ENGLISH);

   private final class_437 parent;
   private final File dir;
   private final List<File> all = new ArrayList<>();
   private final List<File> shown = new ArrayList<>();
   private final Map<String, class_2960> thumbs = new HashMap<>();
   private final Set<String> loading = ConcurrentHashMap.newKeySet();
   private volatile boolean closed;
   private final List<Hit> hits = new ArrayList<>();
   private final Map<File, Long> mtime = new HashMap<>();
   private boolean keepThumbs;
   private final Map<File, String> labels = new HashMap<>();

   private long mt(File f) {
      Long t = this.mtime.get(f);
      return t != null ? t : f.lastModified();
   }
   private String query = "";
   private int sort = 0;
   private float scroll, scrollTarget, maxScroll;
   private float open;
   private long lastNs = System.nanoTime();
   private float time;
   private File armedDelete;
   private long armedAt;
   private String toast;
   private long toastAt;
   private float px, py, pw, ph;

   private record Hit(String kind, float x, float y, float w, float h, Object payload) {
      boolean in(double mx, double my) {
         return mx >= x && mx < x + w && my >= y && my < y + h;
      }
   }

   public GalleryScreen(class_437 parent) {
      super(class_2561.method_43470("Gallery"));
      this.parent = parent;
      this.dir = new File(class_310.method_1551().field_1697, "screenshots");
   }

   @Override
   protected void method_25426() {
      this.closed = false;   // re-opened after the viewer/editor: thumbnails reload
      this.reload();
   }

   private void reload() {
      this.all.clear();
      File[] files = this.dir.listFiles((d, n) -> n.toLowerCase(Locale.ROOT).endsWith(".png"));
      if (files != null) this.all.addAll(Arrays.asList(files));
      // read each file's date ONCE here (it was read from disk per card, every frame, and per sort compare)
      this.mtime.clear();
      this.labels.clear();
      for (File f : this.all) this.mtime.put(f, f.lastModified());
      this.filter();
   }

   private void filter() {
      this.shown.clear();
      String q = this.query.trim().toLowerCase(Locale.ROOT);
      LocalDate today = LocalDate.now();
      for (File f : this.all) {
         LocalDate d = Instant.ofEpochMilli(this.mt(f)).atZone(ZoneId.systemDefault()).toLocalDate();
         if (this.sort == 2 && !d.equals(today)) continue;
         if (!q.isEmpty() && !f.getName().toLowerCase(Locale.ROOT).contains(q) && !DAY.format(d).toLowerCase(Locale.ROOT).contains(q)) continue;
         this.shown.add(f);
      }
      Comparator<File> c = Comparator.comparingLong(this::mt);
      this.shown.sort(this.sort == 1 ? c : c.reversed());
   }

   private void flash(String msg) {
      this.toast = msg;
      this.toastAt = System.currentTimeMillis();
   }

   // ------------------------------------------------------------------ thumbnails (decoded off-thread)

   private class_2960 thumb(File f) {
      String key = f.getAbsolutePath() + "@" + this.mt(f);
      if (this.thumbs.containsKey(key)) return this.thumbs.get(key);
      if (this.loading.add(key)) {
         TurtAsync.IO.execute(() -> {
            class_1011 out = null;
            try (java.io.InputStream in = new java.io.FileInputStream(f)) {
               class_1011 img = class_1011.method_4309(in);
               try {
                  out = new class_1011(img.method_4318(), THUMB_W, THUMB_H, false);
                  float sx = img.method_4307() / (float) THUMB_W, sy = img.method_4323() / (float) THUMB_H;
                  float s = Math.min(sx, sy);   // cover: crop to fill the 16:9 card
                  float ox = (img.method_4307() - THUMB_W * s) / 2f, oy = (img.method_4323() - THUMB_H * s) / 2f;
                  for (int x = 0; x < THUMB_W; x++) {
                     for (int y = 0; y < THUMB_H; y++) {
                        int ix = Math.min(img.method_4307() - 1, (int) (ox + x * s));
                        int iy = Math.min(img.method_4323() - 1, (int) (oy + y * s));
                        out.method_61941(x, y, img.method_61940(ix, iy));
                     }
                  }
               } finally {
                  img.close();
               }
            } catch (Exception e) {
               if (out != null) { out.close(); out = null; }
            }
            final class_1011 done = out;
            class_310.method_1551().execute(() -> {
               this.loading.remove(key);
               if (this.closed) { if (done != null) done.close(); return; }
               if (done == null) { this.thumbs.put(key, null); return; }
               String name = "gallery/" + Integer.toHexString(key.hashCode());
               class_2960 id = class_2960.method_60655("turtmod", name);
               class_310.method_1551().method_1531().method_4616(id, new class_1043(() -> "turtmod:" + name, done));
               this.thumbs.put(key, id);
            });
         });
      }
      return null;
   }

   // ------------------------------------------------------------------ render

   @Override
   protected void renderScaled(class_332 ctx, int mx, int my, float delta) {
      com.turtmod.ui.shell.ShellTheme.refresh();   // kit theme colours
      long now = System.nanoTime();
      float dt = Math.min((now - this.lastNs) / 1e9f, 0.1f);
      this.lastNs = now;
      this.time += dt;
      this.open = Paint.approach(this.open, 1f, dt, 14f);
      this.scroll = Paint.approach(this.scroll, this.scrollTarget, dt, 18f);
      this.hits.clear();
      class_327 f = this.field_22793;

      int sw = this.field_22789, sh = this.field_22790;
      this.pw = com.turtmod.ui.kit.PanelSize.w(sw);
      this.ph = com.turtmod.ui.kit.PanelSize.h(sh);
      this.px = (sw - this.pw) / 2f;
      this.py = (sh - this.ph) / 2f + (1f - this.open) * 6f;
      Paint.shadow(ctx, px, py, pw, ph, 10, 10, 0xFF000000);
      com.turtmod.ui.kit.PixelBox.round(ctx, px, py, pw, ph, 10, TurtMenuScreen.PANEL);

      // header: title · search · close
      com.turtmod.ui.TurtModuleIcons.drawItem(ctx, com.turtmod.ui.TurtModuleIcons.forModule("Gallery"), (int) px + 10, (int) py + 7);
      Paint.uiText(ctx, f, "Gallery", px + 30, py + 11, TurtMenuScreen.TEXT);
      float sx = px + 84, sy = py + 7, sW = pw - 84 - 34, sH = 17;
      com.turtmod.ui.kit.PixelBox.round(ctx, sx, sy, sW, sH, 5, this.query.isEmpty() ? TurtMenuScreen.SURFACE : Paint.mix(TurtMenuScreen.SURFACE, TurtMenuScreen.ACCENT, 0.18f));
      String shownQ = this.query.isEmpty() ? "Type to search by date or name" : this.query + ((this.time % 1f) < 0.5f ? "_" : "");
      Paint.uiText(ctx, f, Paint.uiFit(f, shownQ, sW - 14, 1f), sx + 7, sy + 5, this.query.isEmpty() ? TurtMenuScreen.FAINT : TurtMenuScreen.TEXT);
      float cx = px + pw - 22, cy = py + 7;
      boolean ch = mx >= cx && mx < cx + 15 && my >= cy && my < cy + 15;
      com.turtmod.ui.kit.PixelBox.round(ctx, cx, cy, 15, 15, 4, ch ? TurtMenuScreen.SURFACE_2 : 0);
      com.turtmod.ui.shell.ShellIcons.draw(ctx, com.turtmod.ui.shell.ShellIcons.CLOSE, (cx + 5) - 1, (cy + 4) - 0.5f, 8, ch ? TurtMenuScreen.TEXT : TurtMenuScreen.MUTED);
      this.hits.add(new Hit("close", cx, cy, 15, 15, null));

      // sort pills (same row as the menu tabs)
      float tx = px + 8, ty = py + 30;
      for (int i = 0; i < SORTS.length; i++) {
         String t = SORTS[i];
         float w = Paint.uiWidth(f, t) + 12;
         boolean act = i == this.sort;
         Paint.uiText(ctx, f, t, tx + 6, ty, act ? TurtMenuScreen.TEXT : TurtMenuScreen.MUTED);
         if (act) com.turtmod.ui.kit.PixelBox.round(ctx, tx + 6, ty + 12, w - 12, 1.5f, 1, TurtMenuScreen.ACCENT);
         this.hits.add(new Hit("sort", tx, ty - 3, w, 16, i));
         tx += w;
      }
      Paint.rect(ctx, px, py + 45, pw, 1, TurtMenuScreen.LINE);

      // grid
      float gx = px + 10, gy = py + 52, gw = pw - 20, gh = ph - 52 - 28;
      ctx.method_44379((int) gx, (int) gy, (int) (gx + gw), (int) (gy + gh));
      int cols = Math.max(2, (int) (gw / 130));
      float gap = 8;
      float cardW = (gw - gap * (cols - 1) - 6) / cols, cardH = cardW * 9f / 16f + 16;
      if (this.shown.isEmpty()) {
         String msg = this.all.isEmpty() ? "No screenshots yet. Press F2 in game to take one." : "Nothing matches that search.";
         Paint.uiText(ctx, f, msg, gx + gw / 2f - Paint.uiWidth(f, msg) / 2f, gy + gh / 2f - 4, TurtMenuScreen.MUTED);
      }
      for (int i = 0; i < this.shown.size(); i++) {
         File file = this.shown.get(i);
         int col = i % cols, row = i / cols;
         float x = gx + col * (cardW + gap), y = gy + row * (cardH + gap) - this.scroll;
         if (y + cardH < gy || y > gy + gh) continue;
         boolean hov = mx >= x && mx < x + cardW && my >= y && my < y + cardH && my >= gy && my < gy + gh;
         float imgH = cardH - 16;
         com.turtmod.ui.kit.PixelBox.round(ctx, x, y, cardW, cardH, 6, hov ? TurtMenuScreen.SURFACE_2 : TurtMenuScreen.SURFACE);
         class_2960 id = this.thumb(file);
         if (id != null) {
            ctx.method_25290(class_10799.field_56883, id, Math.round(x + 2), Math.round(y + 2), 0f, 0f,
               Math.round(cardW - 4), Math.round(imgH - 2), Math.round(cardW - 4), Math.round(imgH - 2));
         } else {
            com.turtmod.ui.kit.PixelBox.round(ctx, x + 2, y + 2, cardW - 4, imgH - 2, 4, 0xFF0D1015);
         }
         String label = this.labels.computeIfAbsent(file, ff -> {
            LocalDate d = Instant.ofEpochMilli(this.mt(ff)).atZone(ZoneId.systemDefault()).toLocalDate();
            return (d.equals(LocalDate.now()) ? "Today" : DAY.format(d)) + "  " + TIME.format(Instant.ofEpochMilli(this.mt(ff)).atZone(ZoneId.systemDefault()));
         });
         Paint.uiTextScaled(ctx, f, Paint.uiFit(f, label, cardW - 10, 0.75f), x + 5, y + imgH + 4, 0.75f, TurtMenuScreen.MUTED);
         this.hits.add(new Hit("card", x, Math.max(y, gy), cardW, Math.min(cardH, gy + gh - Math.max(y, gy)), file));
         if (hov && id != null) com.turtmod.ui.pet.TurtPet.INSTANCE.holdUp(id, (cardW - 4) / Math.max(1f, imgH - 2));   // the pet holds it up
         if (hov) {
            // hover actions along the top of the image
            String[] acts = {"View", "Edit", "Copy", this.armedDelete == file && System.currentTimeMillis() - this.armedAt < 3000 ? "Sure?" : "Delete"};
            float bx = x + 5;
            for (String a : acts) {
               float bw = Paint.uiWidth(f, a) * Paint.eff(0.75f) + 8;
               boolean danger = a.equals("Delete") || a.equals("Sure?");
               boolean bh = mx >= bx && mx < bx + bw && my >= y + 5 && my < y + 15;
               int fill = a.equals("Sure?") ? TurtMenuScreen.DANGER : (bh ? com.turtmod.ui.menu.TurtMenuScreen.SURFACE_2 : com.turtmod.ui.menu.TurtMenuScreen.PANEL);
               com.turtmod.ui.kit.PixelBox.round(ctx, bx, y + 5, bw, 10, 3, fill);
               Paint.uiTextScaled(ctx, f, a, bx + 4, y + 7.5f, 0.75f, danger && !a.equals("Sure?") ? TurtMenuScreen.DANGER : TurtMenuScreen.TEXT);
               this.hits.add(new Hit("act:" + a, bx, y + 5, bw, 10, file));
               bx += bw + 3;
            }
         }
      }
      int rows = (this.shown.size() + cols - 1) / cols;
      float contentH = rows * (cardH + gap);
      this.maxScroll = Math.max(0, contentH - gh);
      this.scrollTarget = Math.max(0, Math.min(this.scrollTarget, this.maxScroll));
      ctx.method_44380();

      // footer
      float fy = py + ph - 21;
      Paint.rect(ctx, px, fy - 5, pw, 1, TurtMenuScreen.LINE);
      String count = this.shown.size() + (this.shown.size() == 1 ? " screenshot" : " screenshots");
      boolean showToast = this.toast != null && System.currentTimeMillis() - this.toastAt < 1800;
      Paint.uiText(ctx, f, showToast ? this.toast : count, px + 12, fy + 4, showToast ? TurtMenuScreen.ACCENT : TurtMenuScreen.MUTED);
      float bx = px + pw - 10;
      bx -= Paint.uiWidth(f, "Refresh") + 14;
      this.button(ctx, mx, my, bx, fy, "Refresh", "refresh", TurtMenuScreen.SURFACE, TurtMenuScreen.TEXT);
      bx -= Paint.uiWidth(f, "Open folder") + 14 + 4;
      this.button(ctx, mx, my, bx, fy, "Open folder", "folder", TurtMenuScreen.ACCENT, TurtMenuScreen.ACCENT_INK);
   }

   private void button(class_332 ctx, int mx, int my, float x, float y, String label, String kind, int fill, int text) {
      float w = Paint.uiWidth(this.field_22793, label) + 14;
      boolean hov = mx >= x && mx < x + w && my >= y && my < y + 15;
      com.turtmod.ui.kit.TurtButton.legacy(ctx, this.field_22793, x, y, w, 15, label, fill, mx, my, 1f);
      this.hits.add(new Hit(kind, x, y, w, 15, null));
   }

   // ------------------------------------------------------------------ input

   @Override
   protected boolean clickScaled(class_11909 click, boolean doubled) {
      double mx = click.comp_4798(), my = click.comp_4799();
      for (int i = this.hits.size() - 1; i >= 0; i--) {
         Hit h = this.hits.get(i);
         if (!h.in(mx, my)) continue;
         File file = h.payload() instanceof File ff ? ff : null;
         switch (h.kind()) {
            case "close" -> this.method_25419();
            case "sort" -> { this.sort = (Integer) h.payload(); this.scrollTarget = 0; this.filter(); }
            case "refresh" -> { this.reload(); this.flash("Refreshed"); }
            case "folder" -> class_156.method_668().method_672(this.dir);
            case "card", "act:View" -> { this.keepThumbs = true; this.field_22787.method_1507(new ScreenshotViewScreen(this, file)); }
            case "act:Edit" -> { this.keepThumbs = true; this.field_22787.method_1507(new ScreenshotEditorScreen(this, file)); }
            case "act:Copy" -> TurtAsync.IO.execute(() -> {
               boolean ok = ImageClipboardUtils.copyImageToClipboard(file);
               class_310.method_1551().execute(() -> this.flash(ok ? "Copied to clipboard" : "Could not copy"));
            });
            case "act:Delete" -> { this.armedDelete = file; this.armedAt = System.currentTimeMillis(); }
            case "act:Sure?" -> {
               if (file.delete()) this.flash("Deleted");
               this.armedDelete = null;
               this.reload();
            }
            default -> {
               continue;
            }
         }
         return true;
      }
      return super.clickScaled(click, doubled);
   }

   @Override
   protected boolean scrollScaled(double mx, double my, double h, double v) {
      this.scrollTarget = (float) Math.max(0, Math.min(this.maxScroll, this.scrollTarget - v * 30));
      return true;
   }

   @Override
   public boolean method_25400(class_11905 input) {
      char ch = (char) input.comp_4793();
      if (ch >= ' ' && ch != 127 && this.query.length() < 32) {
         this.query += ch;
         this.scrollTarget = 0;
         this.filter();
         return true;
      }
      return super.method_25400(input);
   }

   @Override
   public boolean method_25404(class_11908 input) {
      int key = input.comp_4795();
      if (key == 259 && !this.query.isEmpty()) {
         this.query = this.query.substring(0, this.query.length() - 1);
         this.filter();
         return true;
      }
      if (key == 256 && !this.query.isEmpty()) {
         this.query = "";
         this.filter();
         return true;
      }
      return super.method_25404(input);
   }

   @Override
   public void method_25432() {
      if (this.keepThumbs) {
         // only opening the viewer/editor from here: keep the thumbnails for when we come back
         this.keepThumbs = false;
         super.method_25432();
         return;
      }
      this.closed = true;
      var tm = class_310.method_1551().method_1531();
      for (class_2960 id : this.thumbs.values()) {
         if (id != null) {
            try { tm.method_4615(id); } catch (Throwable ignored) { }
         }
      }
      this.thumbs.clear();
      super.method_25432();
   }

   @Override
   public void method_25419() {
      this.field_22787.method_1507(this.parent);
   }
}
