package com.turtmod.visual;

import com.turtmod.TurtModClient;
import com.turtmod.config.ConfigManager;
import com.turtmod.config.TurtModConfig;
import com.turtmod.ui.menu.Paint;
import com.turtmod.ui.menu.TurtMenuScreen;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import net.minecraft.class_11908;
import net.minecraft.class_11909;
import net.minecraft.class_2561;
import net.minecraft.class_310;
import net.minecraft.class_327;
import net.minecraft.class_332;
import net.minecraft.class_437;

/**
 * Pixel editor for the crosshair and its indicators. Left click / drag draws, right click / drag erases.
 * Mirror left-right and top-bottom are on by default so shapes stay centred. Ctrl+Z / Ctrl+Y undo / redo.
 * Presets, clear, reset, and copy / paste share codes. The preview shows it at real in-game size.
 */
public class CrosshairEditorScreen extends class_437 {
   private static final int N = PixelCrosshair.N;
   private final class_437 parent;
   private PixelCrosshair.Layer layer = PixelCrosshair.Layer.CROSSHAIR;
   private boolean[] grid;
   private boolean mirrorX = true, mirrorY = true;
   private final Deque<boolean[]> undo = new ArrayDeque<>(), redo = new ArrayDeque<>();
   private int paintMode = -1;   // -1 none, 1 draw, 0 erase
   /** Tools (ideas from CrosshairX / Simple Crosshair Editor; own code): 0 pencil, 1 line, 2 box, 3 fill. */
   private int tool = 0;
   private static final String[] TOOLS = {"Pencil", "Line", "Box", "Fill"};
   private int[] dragStart, dragEnd;   // line / box being dragged (cells)
   private String toast;
   private long toastAt;

   private record Hit(String kind, float x, float y, float w, float h, Object payload) {
      boolean in(double mx, double my) {
         return mx >= x && mx < x + w && my >= y && my < y + h;
      }
   }

   private final List<Hit> hits = new ArrayList<>();
   private float gx, gy, cell;   // canvas origin + cell size

   public CrosshairEditorScreen(class_437 parent) {
      super(class_2561.method_43470("Crosshair Editor"));
      this.parent = parent;
      this.load();
      this.session = new com.turtmod.ui.kit.EditSession(cfg().visual);
   }

   // Cancel / Save (changes still apply live while you draw)
   private final com.turtmod.ui.kit.EditSession session;
   private final java.util.List<com.turtmod.ui.kit.Kit.Hit> kitHits = new java.util.ArrayList<>();
   private long savedAt;

   private static TurtModConfig cfg() {
      return TurtModClient.getConfig();
   }

   private void load() {
      this.grid = PixelCrosshair.grid(cfg(), this.layer).clone();
      this.undo.clear();
      this.redo.clear();
   }

   private void commit() {
      PixelCrosshair.store(cfg(), this.layer, this.grid);
      ConfigManager.save(cfg());
   }

   private void snapshot() {
      this.undo.push(this.grid.clone());
      while (this.undo.size() > 60) this.undo.removeLast();
      this.redo.clear();
   }

   private void say(String s) {
      this.toast = s;
      this.toastAt = System.currentTimeMillis();
   }

   // ------------------------------------------------------------------ render
   // Layout ideas: Walksy's pixel editor (big checker canvas, live preview card top right, settings card) and
   // Lunar's crosshair editor (Draw / Presets tabs, hold Tab for a big preview). Own code and look.

   private boolean presetsTab;
   private static final int[] SWATCHES = {0xFFFFFFFF, 0xFF000000, 0xFFFF5555, 0xFF55FF55, 0xFF55FFFF, 0xFFFFFF55, 0xFFFF55FF, 0xFF7CC35A};
   private static final java.util.Map<String, boolean[]> PRESET_CACHE = new java.util.HashMap<>();

   private boolean alertLayer() {
      return this.layer == PixelCrosshair.Layer.HITMARKER || this.layer == PixelCrosshair.Layer.SHIELD_BREAK;
   }

   private int paintColor() {
      TurtModConfig.Visual v = cfg().visual;
      return PixelCrosshair.layerColor(v, this.layer);
   }

   @Override
   public void method_25394(class_332 ctx, int mx, int my, float delta) {
      com.turtmod.ui.shell.ShellTheme.refresh();   // follow the kit theme (and its fade)
      this.hits.clear();
      class_327 f = this.field_22793;
      ctx.method_25294(0, 0, this.field_22789, this.field_22790, 0xC0000000);
      // hold Tab: big preview (Lunar)
      if (net.minecraft.class_3675.method_15987(class_310.method_1551().method_22683(), 258)) {
         this.bigPreview(ctx);
         return;
      }
      int FH = com.turtmod.ui.kit.SaveFooter.H;
      float pw = com.turtmod.ui.kit.PanelSize.w(this.field_22789), ph = com.turtmod.ui.kit.PanelSize.h(this.field_22790) - FH;
      float px = (this.field_22789 - pw) / 2f, py = (this.field_22790 - ph - FH) / 2f;
      Paint.shadow(ctx, px, py, pw, ph + FH, 10, 10, 0xFF000000);
      com.turtmod.ui.kit.PixelBox.box(ctx, px, py, pw, ph + FH, TurtMenuScreen.PANEL, TurtMenuScreen.LINE);
      this.kitHits.clear();
      com.turtmod.ui.kit.SaveFooter.draw(ctx, f, "footer", px, py + ph, pw, this.session.dirty(), this.savedAt, mx, my, this.kitHits);

      // header: back, title, Draw / Presets tabs
      this.button(ctx, mx, my, px + 8, py + 8, 16, 16, "‹", "back", null, false);
      Paint.uiText(ctx, f, "Crosshair", px + 30, py + 12, TurtMenuScreen.TEXT);
      float tabX = px + 30 + Paint.uiWidth(f, "Crosshair") + 14;
      tabX = this.tab(ctx, mx, my, tabX, py + 8, "Draw", !this.presetsTab, false);
      this.tab(ctx, mx, my, tabX + 2, py + 8, "Presets", this.presetsTab, true);
      Paint.rect(ctx, px, py + 31, pw, 1, TurtMenuScreen.LINE);
      // layer picker: its own row, shrinks its text to always fit
      PixelCrosshair.Layer[] ls = PixelCrosshair.Layer.values();
      float total = 0;
      for (PixelCrosshair.Layer l : ls) total += Paint.uiWidth(f, l.label) + 12;
      float ks = Math.min(0.75f, (pw - 20 - 3 * (ls.length - 1) - 12 * ls.length) / Math.max(1f, total - 12 * ls.length));
      float lx = px + 10, ly = py + 36;
      for (PixelCrosshair.Layer l : ls) {
         float tw = Paint.uiWidth(f, l.label) * ks + 12;
         boolean on = l == this.layer;
         boolean hov = mx >= lx && mx < lx + tw && my >= ly && my < ly + 14;
         com.turtmod.ui.kit.PixelBox.round(ctx, lx, ly, tw, 14, 7, on ? TurtMenuScreen.ACCENT : (hov ? TurtMenuScreen.SURFACE_2 : TurtMenuScreen.SURFACE));
         Paint.uiTextScaled(ctx, f, l.label, lx + 6, ly + 7 - 3.5f * ks, ks, on ? TurtMenuScreen.ACCENT_INK : TurtMenuScreen.MUTED);
         this.hits.add(new Hit("layer", lx, ly, tw, 14, l));
         lx += tw + 3;
      }

      float top = py + 56, bottom = py + ph - 20;
      float rightW = Math.min(150, pw * 0.32f), rx = px + pw - 10 - rightW;
      if (this.presetsTab) {
         this.drawPresets(ctx, mx, my, px + 10, top, rx - 10 - (px + 10), bottom - top);
      } else {
         // tool rail (left)
         float railX = px + 10, ty = top;
         this.rb = Math.max(14, Math.min(22, (float) Math.floor((bottom - top - 7 * 2 - 2 * 4) / 8f)));
         float step = this.rb + 2;
         for (int t = 0; t < TOOLS.length; t++) {
            this.railButton(ctx, mx, my, railX, ty, "tool", t, this.tool == t);
            ty += step;
         }
         ty += 4;
         this.railButton(ctx, mx, my, railX, ty, "mirrorX", 10, this.mirrorX);
         ty += step;
         this.railButton(ctx, mx, my, railX, ty, "mirrorY", 11, this.mirrorY);
         ty += step + 4;
         this.railButton(ctx, mx, my, railX, ty, "undo", 12, false);
         ty += step;
         this.railButton(ctx, mx, my, railX, ty, "redo", 13, false);
         // canvas (centre)
         float cx0 = railX + this.rb + 8, cw = rx - 12 - cx0, chh = bottom - top;
         this.cell = Math.max(3, (float) Math.floor(Math.min(cw, chh) / N));
         float size = this.cell * N;
         this.gx = cx0 + (cw - size) / 2f;
         this.gy = top + (chh - size) / 2f;
         this.drawCanvas(ctx, mx, my);
      }

      // right column: live preview card, then the settings card
      float sw = (rightW - 16 - 7 * 3) / 8f;
      float cardNeed = 8 + 11 + sw + 8 + 16 + 4 + 16 + 8;
      float pvH = Math.max(30, Math.min(84, bottom - top - cardNeed - 8));
      float y = top;
      com.turtmod.ui.kit.PixelBox.round(ctx, rx, y, rightW, pvH, 8, TurtMenuScreen.SURFACE);
      this.preview(ctx, rx + 4, y + 4, rightW - 8, pvH - 8, 1f);
      Paint.uiTextScaled(ctx, f, "LIVE", rx + 8, y + 8, 0.6f, 0xCCFFFFFF);
      y += pvH + 8;
      float cardH = bottom - y;
      com.turtmod.ui.kit.PixelBox.round(ctx, rx, y, rightW, cardH, 8, TurtMenuScreen.SURFACE);
      float ix = rx + 8, iy = y + 8;
      Paint.uiTextScaled(ctx, f, this.layer.label + " colour", ix, iy, 0.75f, TurtMenuScreen.MUTED);
      iy += 11;
      int cur = this.paintColor() | 0xFF000000;
      for (int i = 0; i < SWATCHES.length; i++) {
         float sx = ix + i * (sw + 3);
         boolean on = (SWATCHES[i] | 0xFF000000) == cur;
         if (on) com.turtmod.ui.kit.PixelBox.round(ctx, sx - 1.5f, iy - 1.5f, sw + 3, sw + 3, 4, TurtMenuScreen.ACCENT);
         com.turtmod.ui.kit.PixelBox.round(ctx, sx, iy, sw, sw, 3, SWATCHES[i]);
         this.hits.add(new Hit("color", sx, iy, sw, sw, SWATCHES[i]));
      }
      iy += sw + 8;
      float third = (rightW - 16 - 8) / 3f;
      this.cardButton(ctx, mx, my, ix, iy, third, "Copy", "copy");
      this.cardButton(ctx, mx, my, ix + third + 4, iy, third, "Paste", "paste");
      this.cardButton(ctx, mx, my, ix + 2 * (third + 4), iy, third, "Invert", "invert");
      iy += 20;
      this.cardButton(ctx, mx, my, ix, iy, third, "Clear", "clear");
      this.cardButton(ctx, mx, my, ix + third + 4, iy, third, "Reset", "reset");

      String[][] hint = this.presetsTab ? new String[][]{{"Click", "Use preset"}, {"Tab", "Big preview"}, {"Esc", "Save + close"}}
         : new String[][]{{"Left", "Draw"}, {"Right", "Erase"}, {"Arrows", "Move"}, {"Ctrl+Z", "Undo"}, {"Tab", "Preview"}};
      if (ph >= 290) com.turtmod.ui.kit.KeyHints.draw(ctx, f, px + 10, py + ph - 14, pw - 120, hint);   // short window: the tool rail needs that row
      if (this.toast != null && System.currentTimeMillis() - this.toastAt < 1800) {
         Paint.uiTextScaled(ctx, f, this.toast, px + pw - 10 - Paint.uiWidth(f, this.toast) * Paint.eff(0.75f), py + ph - 13, 0.75f, TurtMenuScreen.ACCENT);
      }
   }

   private float tab(class_332 ctx, int mx, int my, float x, float y, String label, boolean on, boolean presets) {
      class_327 f = this.field_22793;
      float w = Paint.uiWidth(f, label) + 14;
      boolean hov = mx >= x && mx < x + w && my >= y && my < y + 16;
      if (on || hov) com.turtmod.ui.kit.TurtButton.legacy(ctx, f, x, y, w, 16, label, TurtMenuScreen.SURFACE, mx, my, 1f);
      if (on) com.turtmod.ui.kit.PixelBox.round(ctx, x + 7, y + 14, w - 14, 2, 1, TurtMenuScreen.ACCENT);
      this.hits.add(new Hit("tab", x, y, w, 16, presets));
      return x + w;
   }

   private void cardButton(class_332 ctx, int mx, int my, float x, float y, float w, String label, String kind) {
      class_327 f = this.field_22793;
      boolean hov = mx >= x && mx < x + w && my >= y && my < y + 16;
      com.turtmod.ui.kit.PixelBox.round(ctx, x, y, w, 16, 4, hov ? TurtMenuScreen.ROW_HOVER : TurtMenuScreen.SURFACE_2);
      float tw = Paint.uiWidth(f, label) * Paint.eff(0.8f);
      Paint.uiTextScaled(ctx, f, label, x + w / 2f - tw / 2f, y + 4.5f, 0.8f, TurtMenuScreen.TEXT);
      this.hits.add(new Hit(kind, x, y, w, 16, null));
   }

   private float rb = 22;   // rail button size (fits the window height)

   /** One square rail button with a small drawn 12px icon. */
   private void railButton(class_332 ctx, int mx, int my, float x, float y, String kind, int icon, boolean on) {
      float b = this.rb;
      boolean hov = mx >= x && mx < x + b && my >= y && my < y + b;
      com.turtmod.ui.kit.PixelBox.round(ctx, x, y, b, b, 5, on ? TurtMenuScreen.ACCENT : (hov ? TurtMenuScreen.SURFACE_2 : TurtMenuScreen.SURFACE));
      int c = on ? TurtMenuScreen.ACCENT_INK : TurtMenuScreen.TEXT;
      ctx.method_51448().pushMatrix();
      float k = Math.min(1f, (b - 6) / 12f);
      ctx.method_51448().translate(x + b / 2f - 6 * k, y + b / 2f - 6 * k);
      ctx.method_51448().scale(k, k);
      int ix = 0, iy = 0;   // 12x12 icon box
      switch (icon) {
         case 0 -> {   // pencil: a thick diagonal with a tip
            for (int i = 0; i < 9; i++) ctx.method_25294(ix + 2 + i, iy + 9 - i, ix + 4 + i, iy + 11 - i, c);
            ctx.method_25294(ix + 1, iy + 10, ix + 3, iy + 12, c);
         }
         case 1 -> {   // line
            for (int i = 0; i < 12; i++) ctx.method_25294(ix + i, iy + 11 - i, ix + i + 1, iy + 12 - i, c);
         }
         case 2 -> ctx.method_73198(ix + 1, iy + 1, 10, 10, c);   // box
         case 3 -> {   // fill: a filled square with a drop
            ctx.method_25294(ix + 1, iy + 3, ix + 9, iy + 11, c);
            ctx.method_25294(ix + 10, iy + 6, ix + 12, iy + 10, c);
         }
         case 10 -> {   // mirror left/right
            ctx.method_25294(ix + 5, iy, ix + 7, iy + 12, c);
            ctx.method_25294(ix, iy + 5, ix + 4, iy + 7, c);
            ctx.method_25294(ix + 8, iy + 5, ix + 12, iy + 7, c);
         }
         case 11 -> {   // mirror up/down
            ctx.method_25294(ix, iy + 5, ix + 12, iy + 7, c);
            ctx.method_25294(ix + 5, iy, ix + 7, iy + 4, c);
            ctx.method_25294(ix + 5, iy + 8, ix + 7, iy + 12, c);
         }
         default -> {   // undo / redo: a hook arrow
            boolean redo = icon == 13;
            int ax = redo ? ix + 10 : ix + 1;
            ctx.method_25294(ix + 2, iy + 3, ix + 10, iy + 5, c);
            ctx.method_25294(redo ? ix + 2 : ix + 8, iy + 3, redo ? ix + 4 : ix + 10, iy + 10, c);
            ctx.method_25294(ix + 3, iy + 8, ix + 9, iy + 10, c);
            ctx.method_25294(redo ? ax - 2 : ax, iy + 1, redo ? ax : ax + 2, iy + 7, c);
         }
      }
      ctx.method_51448().popMatrix();
      this.hits.add(new Hit(kind, x, y, b, b, icon < 10 ? (Object) icon : null));
   }

   /** The crosshair over a little sky / ground scene, at real in-game size times {@code zoom}. */
   private void preview(class_332 ctx, float x, float y, float w, float h, float zoom) {
      int x0 = (int) x, y0 = (int) y, x1 = (int) (x + w), y1 = (int) (y + h), mid = (int) (y + h * 0.58f);
      com.turtmod.ui.menu.ScenePreviews.shot(ctx, com.turtmod.ui.menu.ScenePreviews.DAY, x, y, w, h, -1);   // a real world screenshot
      ctx.method_44379(x0, y0, x1, y1);
      TurtModConfig c = cfg();
      ctx.method_51448().pushMatrix();
      float k = PixelCrosshair.pixelUnit(c) * zoom;
      ctx.method_51448().translate(x + w / 2f, y + h / 2f);
      ctx.method_51448().scale(k, k);
      ctx.method_51448().translate(-PixelCrosshair.C - 0.5f, -PixelCrosshair.C - 0.5f);
      TurtModConfig.Visual v = c.visual;
      TurtModConfig.GradientDef cg = c.gradients.get(com.turtmod.config.GradientKeys.CROSSHAIR);
      PixelCrosshair.rowGradient = cg != null && cg.isGradient() ? cg : null;
      try {
         PixelCrosshair.layer(ctx, this.layer == PixelCrosshair.Layer.CROSSHAIR ? this.grid : PixelCrosshair.grid(c, PixelCrosshair.Layer.CROSSHAIR), v.crosshairColor, v.crosshairBlend,
            v.crosshairOutline && !v.crosshairBlend, v.crosshairOutlineColor);
      } finally {
         PixelCrosshair.rowGradient = null;
      }
      if (this.layer != PixelCrosshair.Layer.CROSSHAIR) {   // where it really shows in game, not on top of the crosshair
         int[] o = offsets(c)[this.layer.ordinal()];
         ctx.method_51448().pushMatrix();
         ctx.method_51448().translate(o[0], o[1]);
         PixelCrosshair.layer(ctx, this.grid, PixelCrosshair.layerColor(v, this.layer), !this.alertLayer() && v.crosshairBlend, false, 0);
         ctx.method_51448().popMatrix();
      }
      ctx.method_51448().popMatrix();
      ctx.method_44380();
   }

   private void bigPreview(class_332 ctx) {
      float w = Math.min(this.field_22789 - 40, 360), h = Math.min(this.field_22790 - 40, 220);
      float x = (this.field_22789 - w) / 2f, y = (this.field_22790 - h) / 2f;
      Paint.shadow(ctx, x, y, w, h, 10, 10, 0xFF000000);
      this.preview(ctx, x, y, w, h, 3f);
      Paint.uiTextScaled(ctx, this.field_22793, "Preview (3x)  ·  let go of Tab to edit", x + 6, y + h + 4, 0.75f, TurtMenuScreen.MUTED);
   }

   /** Presets tab: every preset as a picture card (Lunar's Presets tab idea). */
   private void drawPresets(class_332 ctx, int mx, int my, float x, float y, float w, float h) {
      class_327 f = this.field_22793;
      int cols = Math.max(2, (int) ((w + 6) / 70));
      float cw = (w - (cols - 1) * 6) / cols, chh = Math.min(cw, (h - 6 * 2) / 3f);
      for (int i = 0; i < PixelCrosshair.PRESETS.length; i++) {
         String name = PixelCrosshair.PRESETS[i];
         float cx = x + (i % cols) * (cw + 6), cy = y + (i / cols) * (chh + 6);
         if (cy + chh > y + h + 1) break;
         boolean hov = mx >= cx && mx < cx + cw && my >= cy && my < cy + chh;
         com.turtmod.ui.kit.PixelBox.round(ctx, cx, cy, cw, chh, 8, hov ? TurtMenuScreen.SURFACE_2 : TurtMenuScreen.SURFACE);
         boolean[] g = PRESET_CACHE.computeIfAbsent(name, PixelCrosshair::preset);
         float cs = Math.max(1, (float) Math.floor(Math.min(cw - 16, chh - 22) / N));
         float gx0 = cx + cw / 2f - cs * N / 2f, gy0 = cy + 6 + (chh - 22 - cs * N) / 2f;
         for (int py = 0; py < N; py++) for (int px = 0; px < N; px++) {
            if (g[py * N + px]) ctx.method_25294((int) (gx0 + px * cs), (int) (gy0 + py * cs), (int) (gx0 + (px + 1) * cs), (int) (gy0 + (py + 1) * cs), 0xFFFFFFFF);
         }
         String n = Paint.uiFit(f, name, (cw - 8) / Paint.eff(0.75f), 1f);
         Paint.uiTextScaled(ctx, f, n, cx + cw / 2f - Paint.uiWidth(f, n) * Paint.eff(0.375f), cy + chh - 12, 0.75f, hov ? TurtMenuScreen.TEXT : TurtMenuScreen.MUTED);
         this.hits.add(new Hit("preset", cx, cy, cw, chh, name));
      }
   }

   private void drawCanvas(class_332 ctx, int mx, int my) {
      float size = this.cell * N;
      TurtModConfig c = cfg();
      this.ghost = this.buildGhost(c);   // every frame: option changes (offsets, gap, other layers) show straight away
      int hx = (int) Math.floor((mx - this.gx) / this.cell), hy = (int) Math.floor((my - this.gy) / this.cell);
      int x0 = (int) this.gx, y0 = (int) this.gy, cs = (int) this.cell, s = cs * N;
      com.turtmod.ui.kit.PixelBox.round(ctx, x0 - 4, y0 - 4, s + 8, s + 8, 6, 0xFF0B0D11);
      // checker "paper" (blocks of 3 cells), like a paint program
      ctx.method_25294(x0, y0, x0 + s, y0 + s, 0xFF1E222A);
      for (int by = 0; by * 3 < N; by++) for (int bx = 0; bx * 3 < N; bx++) {
         if (((bx + by) & 1) != 0) continue;
         ctx.method_25294(x0 + bx * 3 * cs, y0 + by * 3 * cs, x0 + Math.min(N, (bx + 1) * 3) * cs, y0 + Math.min(N, (by + 1) * 3) * cs, 0xFF252A33);
      }
      // the other layers as a faint ghost, then this layer in its real colour
      int on = this.paintColor() | 0xFF000000;
      for (int y = 0; y < N; y++) {
         this.runs(ctx, this.ghost, y, x0, y0, cs, 0x55FFFFFF);
         this.runs(ctx, this.grid, y, x0, y0, cs, on);
      }
      // line / box being dragged
      if (this.dragStart != null && this.dragEnd != null) {
         boolean[] pv = this.shape(this.dragStart, this.dragEnd);
         int col = this.paintMode == 0 ? 0x99FF6B6B : (TurtMenuScreen.ACCENT & 0x00FFFFFF) | 0xCC000000;
         for (int y = 0; y < N; y++) this.runs(ctx, pv, y, x0, y0, cs, col);
      }
      // hairline grid + centre ring
      for (int i = 0; i <= N; i++) {
         ctx.method_25294(x0 + i * cs, y0, x0 + i * cs + 1, y0 + s, 0x14FFFFFF);
         ctx.method_25294(x0, y0 + i * cs, x0 + s, y0 + i * cs + 1, 0x14FFFFFF);
      }
      ctx.method_73198(x0 + PixelCrosshair.C * cs, y0 + PixelCrosshair.C * cs, cs + 1, cs + 1, (TurtMenuScreen.ACCENT & 0x00FFFFFF) | 0x99000000);
      // hover highlight (and its mirrors)
      if (hx >= 0 && hy >= 0 && hx < N && hy < N) {
         for (int[] p : this.mirrors(hx, hy)) {
            ctx.method_25294(x0 + p[0] * cs + 1, y0 + p[1] * cs + 1, x0 + (p[0] + 1) * cs, y0 + (p[1] + 1) * cs, 0x40FFFFFF);
         }
      }
      this.hits.add(new Hit("canvas", this.gx, this.gy, size, size, null));
   }

   private boolean[] ghost;   // the other layers combined, rebuilt only when switching layers

   /**
    * The other layers where they really show up in game, relative to the layer being edited: target / hitmarker at
    * their X/Y offsets, shield (or shield break), elytra and rocket stacked under the crosshair in that order
    * (same maths as PixelCrosshair.stack). Pixels that fall outside the canvas are left out.
    */
   private boolean[] buildGhost(TurtModConfig c) {
      int[][] off = offsets(c);
      int[] me = off[this.layer.ordinal()];
      boolean[] g = new boolean[N * N];
      for (PixelCrosshair.Layer l : PixelCrosshair.Layer.values()) {
         if (l == this.layer) continue;
         // editing the crosshair: no other icons behind it. Editing an icon: only the crosshair, to place it against
         if (this.layer == PixelCrosshair.Layer.CROSSHAIR || l != PixelCrosshair.Layer.CROSSHAIR) continue;
         if (l == PixelCrosshair.Layer.SHIELD_BREAK) continue;   // same slot as the shield: never show both at once
         if (l == PixelCrosshair.Layer.SHIELD && this.layer == PixelCrosshair.Layer.SHIELD_BREAK) continue;
         boolean[] o = PixelCrosshair.grid(c, l);
         int dx = off[l.ordinal()][0] - me[0], dy = off[l.ordinal()][1] - me[1];
         for (int y = 0; y < N; y++) for (int x = 0; x < N; x++) {
            if (!o[y * N + x]) continue;
            int nx = x + dx, ny = y + dy;
            if (nx >= 0 && ny >= 0 && nx < N && ny < N) g[ny * N + nx] = true;
         }
      }
      return g;
   }

   /** In-game offset (grid pixels) of each layer's grid from the crosshair grid. */
   private static int[][] offsets(TurtModConfig c) {
      TurtModConfig.Visual v = c.visual;
      int[][] off = new int[PixelCrosshair.Layer.values().length][2];
      off[PixelCrosshair.Layer.TARGET.ordinal()] = new int[]{v.crosshairTargetX, v.crosshairTargetY};
      off[PixelCrosshair.Layer.HITMARKER.ordinal()] = new int[]{v.crosshairHitX, v.crosshairHitY};
      int cursor = PixelCrosshair.stackStart(c, v.crosshairCustom);   // same flag the game passes
      PixelCrosshair.Layer[] stacked = {PixelCrosshair.Layer.SHIELD, PixelCrosshair.Layer.ELYTRA, PixelCrosshair.Layer.ROCKET};
      int[][] d = {{v.crosshairShieldX, v.crosshairShieldY}, {v.crosshairElytraX, v.crosshairElytraY}, {v.crosshairRocketX, v.crosshairRocketY}};
      for (int i = 0; i < stacked.length; i++) {
         int[] bd = PixelCrosshair.bounds(PixelCrosshair.grid(c, stacked[i]));
         if (bd[3] < 0) continue;
         off[stacked[i].ordinal()] = new int[]{d[i][0], cursor - (bd[1] - PixelCrosshair.C) + d[i][1]};   // same maths as PixelCrosshair.stack
         if (i == 0) off[PixelCrosshair.Layer.SHIELD_BREAK.ordinal()] = off[stacked[i].ordinal()];
         cursor += (bd[3] - bd[1] + 1) + 1;
      }
      return off;
   }

   /** Draws one row of set cells as merged rectangles (1 px gap keeps the grid look). */
   private void runs(class_332 ctx, boolean[] g, int y, int x0, int y0, int cs, int color) {
      int x = 0;
      while (x < N) {
         if (!g[y * N + x]) {
            x++;
            continue;
         }
         int s = x;
         while (x < N && g[y * N + x]) x++;
         ctx.method_25294(x0 + s * cs + 1, y0 + y * cs + 1, x0 + x * cs, y0 + (y + 1) * cs, color);
      }
   }

   private float chip(class_332 ctx, int mx, int my, float x, float y, String label, String kind, boolean on) {
      class_327 f = this.field_22793;
      float w = Paint.uiWidth(f, label) * Paint.eff(0.8f) + 12;
      boolean hov = mx >= x && mx < x + w && my >= y && my < y + 14;
      com.turtmod.ui.kit.TurtButton.chip(ctx, f, x, y, w, 14, label, on, mx, my, 0.8f);
      this.hits.add(new Hit(kind, x, y, w, 14, null));
      return x + w + 3;
   }

   private float toolChip(class_332 ctx, int mx, int my, float x, float y, String label, int t) {
      float nx = this.chip(ctx, mx, my, x, y, label, "tool", this.tool == t);
      Hit last = this.hits.remove(this.hits.size() - 1);
      this.hits.add(new Hit("tool", last.x(), last.y(), last.w(), last.h(), t));
      return nx;
   }

   /** Cells of a line (Bresenham) or a box outline between two cells, with the mirrors applied. */
   private boolean[] shape(int[] a, int[] b) {
      boolean[] out = new boolean[N * N];
      List<int[]> cells = new ArrayList<>();
      if (this.tool == 2) {
         int x1 = Math.min(a[0], b[0]), x2 = Math.max(a[0], b[0]), y1 = Math.min(a[1], b[1]), y2 = Math.max(a[1], b[1]);
         for (int x = x1; x <= x2; x++) { cells.add(new int[]{x, y1}); cells.add(new int[]{x, y2}); }
         for (int y = y1; y <= y2; y++) { cells.add(new int[]{x1, y}); cells.add(new int[]{x2, y}); }
      } else {
         int x = a[0], y = a[1], dx = Math.abs(b[0] - x), dy = -Math.abs(b[1] - y), sx = x < b[0] ? 1 : -1, sy = y < b[1] ? 1 : -1, err = dx + dy;
         while (true) {
            cells.add(new int[]{x, y});
            if (x == b[0] && y == b[1]) break;
            int e2 = 2 * err;
            if (e2 >= dy) { err += dy; x += sx; }
            if (e2 <= dx) { err += dx; y += sy; }
         }
      }
      for (int[] c : cells) for (int[] p : this.mirrors(c[0], c[1])) out[p[1] * N + p[0]] = true;
      return out;
   }

   /** Flood fill (4-way) from a cell with draw/erase, on every mirror of the start cell. */
   private void fill(int sx, int sy, boolean v) {
      for (int[] s : this.mirrors(sx, sy)) {
         boolean from = this.grid[s[1] * N + s[0]];
         if (from == v) continue;
         ArrayDeque<int[]> q = new ArrayDeque<>();
         q.add(s);
         while (!q.isEmpty()) {
            int[] c = q.poll();
            if (c[0] < 0 || c[1] < 0 || c[0] >= N || c[1] >= N) continue;
            int i = c[1] * N + c[0];
            if (this.grid[i] != from) continue;
            this.grid[i] = v;
            q.add(new int[]{c[0] + 1, c[1]});
            q.add(new int[]{c[0] - 1, c[1]});
            q.add(new int[]{c[0], c[1] + 1});
            q.add(new int[]{c[0], c[1] - 1});
         }
      }
   }

   /** Moves the whole drawing one cell (pixels pushed off the edge are dropped). */
   private void shift(int dx, int dy) {
      this.snapshot();
      boolean[] g = new boolean[N * N];
      for (int y = 0; y < N; y++) for (int x = 0; x < N; x++) {
         int nx = x + dx, ny = y + dy;
         if (this.grid[y * N + x] && nx >= 0 && ny >= 0 && nx < N && ny < N) g[ny * N + nx] = true;
      }
      this.grid = g;
      this.commit();
   }

   private int[] cellAt(double mx, double my) {
      int x = (int) Math.floor((mx - this.gx) / this.cell), y = (int) Math.floor((my - this.gy) / this.cell);
      return new int[]{Math.max(0, Math.min(N - 1, x)), Math.max(0, Math.min(N - 1, y))};
   }

   private void button(class_332 ctx, int mx, int my, float x, float y, float w, float h, String label, String kind, Object payload, boolean on) {
      boolean hov = mx >= x && mx < x + w && my >= y && my < y + h;
      com.turtmod.ui.kit.TurtButton.legacy(ctx, this.field_22793, x, y, w, h, label, TurtMenuScreen.SURFACE, mx, my, 1f);
      this.hits.add(new Hit(kind, x, y, w, h, payload));
   }

   // ------------------------------------------------------------------ painting

   private List<int[]> mirrors(int x, int y) {
      List<int[]> out = new ArrayList<>();
      int mxp = N - 1 - x, myp = N - 1 - y;
      out.add(new int[]{x, y});
      if (this.mirrorX) out.add(new int[]{mxp, y});
      if (this.mirrorY) out.add(new int[]{x, myp});
      if (this.mirrorX && this.mirrorY) out.add(new int[]{mxp, myp});
      return out;
   }

   private void paintAt(double mx, double my) {
      int x = (int) Math.floor((mx - this.gx) / this.cell), y = (int) Math.floor((my - this.gy) / this.cell);
      if (x < 0 || y < 0 || x >= N || y >= N || this.paintMode < 0) return;
      boolean v = this.paintMode == 1;
      boolean changed = false;
      for (int[] p : this.mirrors(x, y)) {
         int i = p[1] * N + p[0];
         if (this.grid[i] != v) {
            this.grid[i] = v;
            changed = true;
         }
      }
      if (changed) this.commit();
   }

   // ------------------------------------------------------------------ input

   @Override
   public boolean method_25402(class_11909 click, boolean doubled) {
      double mx = click.comp_4798(), my = click.comp_4799();
      for (com.turtmod.ui.kit.Kit.Hit kh : this.kitHits) {
         if (!kh.in(mx, my)) continue;
         if (kh.id().endsWith(":cancel")) {   // put everything back as it was when the editor opened
            this.session.revert();
            this.load();
         }
         this.session.saved();
         this.savedAt = System.currentTimeMillis();
         this.method_25419();
         return true;
      }
      for (int i = this.hits.size() - 1; i >= 0; i--) {
         Hit h = this.hits.get(i);
         if (!h.in(mx, my)) continue;
         switch (h.kind()) {
            case "canvas" -> {
               this.snapshot();
               this.paintMode = click.method_74245() == 1 ? 0 : 1;
               if (this.tool == 3) {
                  int[] c = this.cellAt(mx, my);
                  this.fill(c[0], c[1], this.paintMode == 1);
                  this.commit();
                  this.paintMode = -1;
               } else if (this.tool == 1 || this.tool == 2) {
                  this.dragStart = this.cellAt(mx, my);
                  this.dragEnd = this.dragStart;
               } else {
                  this.paintAt(mx, my);
               }
               return true;
            }
            case "tool" -> this.tool = (Integer) h.payload();
            case "tab" -> this.presetsTab = (Boolean) h.payload();
            case "color" -> {
               int col = (Integer) h.payload();
               PixelCrosshair.setLayerColor(cfg().visual, this.layer, col);
               ConfigManager.save(cfg());
            }
            case "invert" -> {
               this.snapshot();
               for (int k = 0; k < this.grid.length; k++) this.grid[k] = !this.grid[k];
               this.commit();
            }
            case "back" -> this.method_25419();
            case "layer" -> {
               this.layer = (PixelCrosshair.Layer) h.payload();
               this.load();
               this.ghost = null;
            }
            case "mirrorX" -> this.mirrorX = !this.mirrorX;
            case "mirrorY" -> this.mirrorY = !this.mirrorY;
            case "undo" -> this.undo();
            case "redo" -> this.redo();
            case "clear" -> {
               this.snapshot();
               this.grid = new boolean[N * N];
               this.commit();
            }
            case "reset" -> {
               this.snapshot();
               this.grid = PixelCrosshair.defaults(this.layer);
               this.commit();
               this.say("Reset to default");
            }
            case "preset" -> {
               this.snapshot();
               this.grid = PixelCrosshair.preset((String) h.payload());
               this.commit();
            }
            case "copy" -> {
               class_310.method_1551().field_1774.method_1455(PixelCrosshair.code(this.grid));
               this.say("Code copied");
            }
            case "paste" -> {
               boolean[] g = PixelCrosshair.fromCode(class_310.method_1551().field_1774.method_1460());
               if (g == null) {
                  this.say("No crosshair code on clipboard");
               } else {
                  this.snapshot();
                  this.grid = g;
                  this.commit();
                  this.say("Pasted");
               }
            }
            default -> {
               continue;
            }
         }
         com.turtmod.ui.TurtSounds.click();
         return true;
      }
      return super.method_25402(click, doubled);
   }

   @Override
   public boolean method_25403(class_11909 click, double dx, double dy) {
      if (this.paintMode >= 0) {
         if (this.dragStart != null) this.dragEnd = this.cellAt(click.comp_4798(), click.comp_4799());
         else this.paintAt(click.comp_4798(), click.comp_4799());
         return true;
      }
      return super.method_25403(click, dx, dy);
   }

   @Override
   public boolean method_25406(class_11909 click) {
      if (this.dragStart != null && this.dragEnd != null && this.paintMode >= 0) {
         boolean[] s = this.shape(this.dragStart, this.dragEnd);
         boolean v = this.paintMode == 1;
         for (int k = 0; k < s.length; k++) if (s[k]) this.grid[k] = v;
         this.commit();
      }
      this.dragStart = this.dragEnd = null;
      this.paintMode = -1;
      return super.method_25406(click);
   }

   private void undo() {
      if (this.undo.isEmpty()) return;
      this.redo.push(this.grid.clone());
      this.grid = this.undo.pop();
      this.commit();
   }

   private void redo() {
      if (this.redo.isEmpty()) return;
      this.undo.push(this.grid.clone());
      this.grid = this.redo.pop();
      this.commit();
   }

   @Override
   public boolean method_25404(class_11908 input) {
      boolean ctrl = (input.comp_4797() & 2) != 0 || (com.turtmod.config.TurtKeys.heldMods() & com.turtmod.config.TurtKeys.CTRL) != 0;
      int key = input.comp_4795();
      if (ctrl && key == 90) {   // Z
         this.undo();
         return true;
      }
      if (ctrl && key == 89) {   // Y
         this.redo();
         return true;
      }
      if (key >= 262 && key <= 265) {   // arrows move the drawing (262 right, 263 left, 264 down, 265 up)
         this.shift(key == 262 ? 1 : key == 263 ? -1 : 0, key == 264 ? 1 : key == 265 ? -1 : 0);
         return true;
      }
      if (key == 261) {   // Delete clears the layer
         this.snapshot();
         this.grid = new boolean[N * N];
         this.commit();
         return true;
      }
      return super.method_25404(input);
   }

   @Override
   public void method_25419() {
      ConfigManager.save(cfg());
      this.field_22787.method_1507(this.parent);
   }

   @Override
   public boolean method_25421() {
      return false;
   }
}
