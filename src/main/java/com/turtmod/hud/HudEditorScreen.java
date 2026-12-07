package com.turtmod.hud;

import com.turtmod.TurtModClient;
import com.turtmod.config.ConfigManager;
import com.turtmod.config.TurtModConfig;
import com.turtmod.ui.BrandingRenderer;
import com.turtmod.ui.Palette;
import com.turtmod.ui.TurtUIButton;
import com.turtmod.ui.TurtUIUtils;
import com.turtmod.ui.menu.Paint;
import com.turtmod.ui.menu.TurtMenuScreen;
import java.awt.Color;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.class_11905;
import net.minecraft.class_11908;
import net.minecraft.class_11909;
import net.minecraft.class_2561;
import net.minecraft.class_310;
import net.minecraft.class_332;
import net.minecraft.class_437;

public class HudEditorScreen extends class_437 {
   private final class_437 parent;
   private final List<TurtUIButton> buttons = new ArrayList();
   private TurtModConfig cfg;

   // Per-element hover glow state
   private final float[] elemGlow = new float[HudEditorFeature.Anchor.ALL.length];
   /** Per-element gear-button hitboxes {x,y,w,h}, refreshed each frame (off-screen when hidden). */
   private final int[][] gearRects = new int[HudEditorFeature.Anchor.ALL.length][4];
   private long lastFrameNs = System.nanoTime();
   private float openFade = 0.0F;

   // Colours come from the central Palette so a re-theme is one-file (values are identical).
   private static final Color PANEL_BORDER = Palette.PANEL_BORDER;
   private static final Color ACCENT_GREEN = Palette.GREEN;
   private static final Color ACCENT_PINK  = Palette.PINK;
   private static final Color TEXT_MAIN    = Palette.TEXT;
   private static final Color BTN_BG       = Palette.BTN_BG;
   private static final Color BTN_HOVER    = Palette.BTN_HOVER;
   private float resetFlash = 0f;  // green confirmation flash after Reset

   // Compact floating toolbar geometry (centered along the bottom edge).
   private int barX, barY, barW, barH;

   public HudEditorScreen(class_437 parent) {
      super(class_2561.method_43470("HUD Editor"));
      this.parent = parent;
   }

   private long hintSince = System.currentTimeMillis();

   protected void method_25426() {
      this.cfg = TurtModClient.getConfig();
      this.buttons.clear();
      HudEditorFeature.setEditorOpen(true);
      if (!this.cfg.hud.editorTourSeen && this.tourStep < 0) this.tourStep = 0;
   }

   @Override
   public void method_25432() {   // removed(): leaving for another screen (settings page, menu, game)
      HudEditorFeature.setEditorOpen(false);
      super.method_25432();
   }

   // ── First-open tour: 3 short cards, then never again (editorTourSeen) ─────────────────────────────
   private int tourStep = -1;
   private static final String[][] TOUR = {
      {"Move", "Drag any HUD to move it. It snaps to screen edges, the centre and other HUDs. Hold Alt while dragging to place it freely."},
      {"Pick several", "Shift-click or Ctrl-click to pick more, or drag a box over empty space. Ctrl+G groups them so they always move together."},
      {"Fine-tune", "Hover or click a HUD for its icon bar: settings, hide, lock, reset and size. Right click it to type an exact X, Y or size. F1 shows every shortcut."}};
   private float[] tourBtn = new float[4];

   private void endTour() {
      this.tourStep = -1;
      this.cfg.hud.editorTourSeen = true;
      ConfigManager.save(this.cfg);
   }

   private void advanceTour() {
      if (++this.tourStep >= TOUR.length) endTour();
   }

   private void renderTour(class_332 ctx, int mx, int my) {
      var f = this.field_22793;
      String[] step = TOUR[this.tourStep];
      int pw = Math.min(260, this.field_22789 - 32);
      List<net.minecraft.class_5481> lines = f.method_1728(class_2561.method_43470(step[1]), pw - 24);
      int ph = 46 + lines.size() * 10 + 20;
      int px = (this.field_22789 - pw) / 2, py = (this.field_22790 - ph) / 2;
      ctx.method_25294(0, 0, this.field_22789, this.field_22790, 0x55000000);
      Paint.shadow(ctx, px, py, pw, ph, 8, 8, 0xFF000000);
      com.turtmod.ui.kit.PixelBox.round(ctx, px, py, pw, ph, 8, 0xF2121519);
      Paint.text(ctx, f, (this.tourStep + 1) + " / " + TOUR.length, px + 12, py + 10, TurtMenuScreen.MUTED);
      Paint.text(ctx, f, step[0], px + 12, py + 24, TurtMenuScreen.TEXT);
      int y = py + 40;
      for (net.minecraft.class_5481 l : lines) {
         ctx.method_51430(f, l, px + 12, y, TurtMenuScreen.MUTED, false);
         y += 10;
      }
      String label = this.tourStep == TOUR.length - 1 ? "Got it" : "Next";
      float bw = chromeWidth(label), bx = px + pw - bw - 10, by = py + ph - 22;
      boolean hov = mx >= bx && mx < bx + bw && my >= by && my < by + 15;
      com.turtmod.ui.kit.PixelBox.round(ctx, bx, by, bw, 15, 4, hov ? Paint.mix(TurtMenuScreen.ACCENT, 0xFFFFFFFF, 0.07f) : TurtMenuScreen.ACCENT);
      Paint.text(ctx, f, label, bx + 7, by + 4, TurtMenuScreen.ACCENT_INK);
      this.tourBtn = new float[]{bx, by, bw, 15};
      if (this.tourStep < TOUR.length - 1) Paint.text(ctx, f, "Skip (Esc)", px + 12, by + 4, TurtMenuScreen.MUTED);
   }

   // menu-style chrome: hit boxes rebuilt every frame ({x, y, w, h, id})
   private final java.util.List<float[]> chromeHits = new java.util.ArrayList<>();
   private boolean armedReset;
   private long armedAt;

   private void chromeButton(class_332 ctx, int mx, int my, float x, float y, String label, int id, int fill, int text) {
      float w = this.field_22793.method_1727(label) + 14;
      boolean hov = mx >= x && mx < x + w && my >= y && my < y + 15;
      com.turtmod.ui.kit.PixelBox.round(ctx, x, y, w, 15, 4, hov ? Paint.mix(fill, 0xFFFFFFFF, 0.07f) : fill);
      Paint.text(ctx, this.field_22793, label, x + 7, y + 4, text);
      this.chromeHits.add(new float[]{x, y, w, 15, id});
   }

   private float chromeWidth(String label) {
      return this.field_22793.method_1727(label) + 14;
   }

   /** Toolbar pill with a small glyph before the label. */
   /** A kit bevel button for the island toolbar (glyph may be null = text only). */
   private void chromeIconButton(class_332 ctx, int mx, int my, float x, float y, String[] glyph, String label, int id, int fill, int text) {
      float w = glyph == null ? chromeTextWidth(label) : chromeIconWidth(label);
      com.turtmod.ui.kit.Kit.State st = com.turtmod.ui.kit.Kit.state(mx, my, x, y, w, 17, true);
      float fy = com.turtmod.ui.kit.PixelBox.pressable(ctx, x, y, w, 17, fill, fill == TurtMenuScreen.SURFACE ? TurtMenuScreen.LINE : 0, st);
      float tx = x + 8;
      if (glyph != null) {
         com.turtmod.ui.shell.ShellIcons.draw(ctx, glyph, x + 6, fy + 3.5f, 8, text);
         tx = x + 17;
      }
      Paint.text(ctx, this.field_22793, label, tx, fy + 4, text);
      this.chromeHits.add(new float[]{x, y, w, 17, id});
   }

   private float chromeIconWidth(String label) {
      return this.field_22793.method_1727(label) + 24;
   }

   private float chromeTextWidth(String label) {
      return this.field_22793.method_1727(label) + 16;
   }

   // ── OneClient-style icon bar under the HUD you hover / pick ──
   private static final float ICON = 13f, ICON_GAP = 1f, BAR_PAD = 2f;
   private HudEditorFeature.Anchor barFor;          // HUD the bar belongs to (picked, or hovered)
   private final float[] barRect = new float[4];   // last drawn bar, so the gap + bar count as "still hovering"
   private int tipId = -1;
   private long tipSince;

   /** One icon: glyph, action id, tooltip, highlighted (e.g. locked). */
   private record Icon(String[] glyph, int id, String tip, boolean on) {
   }

   /** The HUD under the mouse, kept while the mouse travels over the gap to its bar. */
   private HudEditorFeature.Anchor stickyHover(int mx, int my) {
      HudEditorFeature.Anchor h = this.hoveredAnchor(mx, my);
      if (h != null) return this.barFor = h;
      if (this.barFor != null) {
         int[] r = HudEditorFeature.rectOf(this.barFor, this.field_22787, this.cfg);
         if (r != null && this.barRect[2] > 0) {
            float x0 = Math.min(r[0], this.barRect[0]) - 4, x1 = Math.max(r[0] + r[2], this.barRect[0] + this.barRect[2]) + 4;
            float y0 = Math.min(r[1], this.barRect[1]) - 4, y1 = Math.max(r[1] + r[3], this.barRect[1] + this.barRect[3]) + 4;
            if (mx >= x0 && mx <= x1 && my >= y0 && my <= y1) return this.barFor;
         }
      }
      return this.barFor = null;
   }

   /**
    * Draws the icon bar centred under (or, without room, above) the box {ex,ey,ew,eh}, clamped to the screen.
    * {@code label} = optional text before the icons (multi-select count).
    */
   private void drawIconBar(class_332 ctx, int mx, int my, int ex, int ey, int ew, int eh, String label, List<Icon> icons) {
      var f = this.field_22793;
      int sw = this.field_22789, sh = this.field_22790;
      float labelW = label != null ? f.method_1727(label) + 10 : 0;
      float bw = BAR_PAD * 2 + labelW + icons.size() * ICON + Math.max(0, icons.size() - 1) * ICON_GAP, bh = ICON + BAR_PAD * 2;
      float bx = Math.max(4, Math.min(ex + ew / 2f - bw / 2f, sw - bw - 4));
      boolean chipAbove = ey - 17 >= 2;   // the name chip sits above the HUD unless the HUD hugs the top
      float below = ey + eh + 8, above = (chipAbove ? ey - 17 : ey) - 8 - bh;
      float by = below + bh <= sh - 32 || above < 4 ? below : above;
      by = Math.max(4, Math.min(by, sh - bh - 4));
      this.barRect[0] = bx;
      this.barRect[1] = by;
      this.barRect[2] = bw;
      this.barRect[3] = bh;
      // small kit bar: card face, 1 px line border, pixel corners (same look as the menu)
      com.turtmod.ui.kit.PixelBox.box(ctx, bx, by, bw, bh, Paint.alpha(TurtMenuScreen.SURFACE, 0.96f), TurtMenuScreen.LINE);
      float x = bx + BAR_PAD;
      if (label != null) {
         Paint.text(ctx, f, label, x + 4, by + bh / 2f - 4, TurtMenuScreen.TEXT);
         x += labelW;
      }
      int hovId = -1;
      float tipX = 0;
      String tip = null;
      for (Icon ic : icons) {
         float iy = by + BAR_PAD;
         boolean hov = mx >= x && mx < x + ICON && my >= iy && my < iy + ICON;
         int fill = ic.on() ? Paint.mix(TurtMenuScreen.SURFACE, TurtMenuScreen.ACCENT, 0.25f) : hov ? TurtMenuScreen.SURFACE_2 : 0;
         if (fill != 0) com.turtmod.ui.kit.PixelBox.shape(ctx, x, iy, ICON, ICON, 1, fill);
         int col = ic.on() ? TurtMenuScreen.ACCENT : hov ? TurtMenuScreen.TEXT : TurtMenuScreen.MUTED;
         com.turtmod.ui.shell.ShellIcons.draw(ctx, ic.glyph(), x + (ICON - 9) / 2f, iy + (ICON - 9) / 2f, 9, col);
         this.chromeHits.add(new float[]{x, iy, ICON, ICON, ic.id()});
         if (hov) {
            hovId = ic.id();
            tip = ic.tip();
            tipX = x + ICON / 2f;
         }
         x += ICON + ICON_GAP;
      }
      long now = System.currentTimeMillis();
      if (hovId != this.tipId) {
         this.tipId = hovId;
         this.tipSince = now;
      }
      if (tip != null && now - this.tipSince >= 300) {   // small tooltip over the icon after 300 ms
         float tw = f.method_1727(tip) * 0.8f + 10;
         float tx = Math.max(2, Math.min(tipX - tw / 2f, sw - tw - 2));
         float ty = by - 15 >= 2 ? by - 15 : by + bh + 3;
         com.turtmod.ui.kit.PixelBox.round(ctx, tx, ty, tw, 12, 4, 0xF5121519);
         Paint.textScaled(ctx, f, tip, tx + 5, ty + 3, 0.8f, TurtMenuScreen.TEXT);
      }
   }

   // ── right-click menu on a HUD: actions + typing an exact X / Y / size ──
   private float ctxX, ctxY;
   private List<Object[]> ctxItems;   // {label, id}; id 0 = separator

   private void openContextMenu(int mx, int my) {
      HudEditorFeature.Anchor sel = HudEditorFeature.getSelected();
      if (sel == null) return;
      boolean locked = HudEditorFeature.isLocked(sel, this.cfg);
      List<Object[]> it = new ArrayList<>();
      if (getAnchorModule(sel) != null) it.add(new Object[]{"Settings...", 13});
      it.add(new Object[]{"Hide", 15});
      it.add(new Object[]{locked ? "Unlock" : "Lock", 14});
      if (!locked) it.add(new Object[]{"Reset position and size", 12});
      it.add(new Object[]{"", 0});
      if (!locked) {
         it.add(new Object[]{"Set X...", 20});
         it.add(new Object[]{"Set Y...", 21});
         it.add(new Object[]{"Set size...", 22});
      }
      if (HudEditorFeature.getPicked().size() > 1) {
         it.add(new Object[]{"", 0});
         it.add(new Object[]{"Group", 16});
         it.add(new Object[]{"Ungroup", 17});
      }
      if (it.get(it.size() - 1)[1].equals(0)) it.remove(it.size() - 1);
      this.ctxItems = it;
      this.ctxX = mx;
      this.ctxY = my;
   }

   private float ctxW() {
      float w = 0;
      for (Object[] o : this.ctxItems) w = Math.max(w, this.field_22793.method_1727((String) o[0]));
      return w + 20;
   }

   private float ctxH() {
      float h = 6;
      for (Object[] o : this.ctxItems) h += (Integer) o[1] == 0 ? 5 : 14;
      return h;
   }

   private void renderContextMenu(class_332 ctx, int mx, int my) {
      if (this.ctxItems == null) return;
      var f = this.field_22793;
      float w = ctxW(), h = ctxH();
      this.ctxX = Math.max(2, Math.min(this.ctxX, this.field_22789 - w - 2));
      this.ctxY = Math.max(2, Math.min(this.ctxY, this.field_22790 - h - 2));
      Paint.shadow(ctx, this.ctxX, this.ctxY, w, h, 6, 6, 0xFF000000);
      com.turtmod.ui.kit.PixelBox.round(ctx, this.ctxX, this.ctxY, w, h, 6, 0xF8121519);
      float y = this.ctxY + 3;
      for (Object[] o : this.ctxItems) {
         int id = (Integer) o[1];
         if (id == 0) {
            Paint.rect(ctx, this.ctxX + 6, y + 2, w - 12, 1, TurtMenuScreen.LINE);
            y += 5;
            continue;
         }
         boolean hov = mx >= this.ctxX + 3 && mx < this.ctxX + w - 3 && my >= y && my < y + 14;
         if (hov) com.turtmod.ui.kit.PixelBox.round(ctx, this.ctxX + 3, y, w - 6, 14, 4, TurtMenuScreen.SURFACE_2);
         Paint.text(ctx, f, (String) o[0], this.ctxX + 10, y + 3, hov ? TurtMenuScreen.TEXT : 0xFFC9D0DA);
         y += 14;
      }
   }

   /** A click while the menu is open: runs the item under the mouse, closes the menu either way. */
   private boolean contextClick(double mx, double my) {
      if (this.ctxItems == null) return false;
      float w = ctxW(), y = this.ctxY + 3;
      List<Object[]> items = this.ctxItems;
      this.ctxItems = null;
      if (mx < this.ctxX || mx >= this.ctxX + w) return true;
      for (Object[] o : items) {
         int id = (Integer) o[1];
         float ih = id == 0 ? 5 : 14;
         if (id != 0 && my >= y && my < y + ih) {
            this.act(id);
            return true;
         }
         y += ih;
      }
      return true;
   }

   /** Top hint pill, bottom toolbar, and a small inspector chip for the selected HUD. */
   private void renderChrome(class_332 ctx, int mx, int my) {
      this.chromeHits.clear();
      var f = this.field_22793;
      int sw = this.field_22789, sh = this.field_22790;
      // shortcut helper: small, bottom-left, hidden while you drag (Lunar keeps its helper in a corner)
      // shown for a few seconds after opening, then fades so it never covers a HUD; comes back while hovered
      long age = System.currentTimeMillis() - this.hintSince;
      boolean overHint = mx < 170 && my > sh - 30;
      float hintA = overHint ? 1f : age < 5000 ? 1f : Math.max(0f, 1f - (age - 5000) / 600f);
      if (HudEditorFeature.getDragging() == null && hintA > 0.01f) {
         String h1 = "Drag to move \u00b7 Alt+drag = no snap \u00b7 box-select on empty space",
            h2 = "Hold Alt to measure \u00b7 G grid " + (this.cfg.hud.snapToGrid ? "on" : "off") + " \u00b7 F1 all shortcuts";
         if (hintA > 0.5f) {   // key caps, bottom-left (KeyHints)
            float hw = Math.min(sw - 8, 300);
            com.turtmod.ui.kit.PixelBox.box(ctx, 4, sh - 20, hw, 16, TurtMenuScreen.PANEL, TurtMenuScreen.LINE);
            com.turtmod.ui.kit.KeyHints.draw(ctx, f, 9, sh - 17, hw - 10, new String[][]{{"Drag", "Move"}, {"Alt", "Free / measure"},
               {"G", "Grid " + (this.cfg.hud.snapToGrid ? "on" : "off")}, {"Ctrl+Z", "Undo"}, {"F1", "All keys"}});
         }
      }

      boolean armed = this.armedReset && System.currentTimeMillis() - this.armedAt < 3000;
      String resetL = armed ? "Sure? Reset all" : "Reset all";
      String gridL = this.cfg.hud.snapToGrid ? "Grid on" : "Grid off";
      float bw = chromeTextWidth("Undo") + 3 + chromeTextWidth("Redo") + 9 + chromeTextWidth(gridL) + 9
         + chromeIconWidth("Mod menu") + 4 + chromeIconWidth(resetL) + 4 + chromeIconWidth("Done") + 12;
      float bx = (sw - bw) / 2f, by = sh - 30;
      // keep the toolbar off your HUD: if any element sits under it (e.g. the hotbar), move it to the top
      for (HudEditorFeature.Anchor a : HudEditorFeature.Anchor.ALL) {
         if (!HudEditorFeature.isEnabled(a, this.cfg)) continue;
         int ax = HudEditorFeature.getX(a, this.field_22787, this.cfg), ay = HudEditorFeature.getY(a, this.field_22787, this.cfg);
         int aw = HudEditorFeature.getWidth(a, this.field_22787, this.cfg), ah = HudEditorFeature.getHeight(a, this.field_22787, this.cfg);
         if (aw > 0 && ah > 0 && ax < bx + bw && ax + aw > bx && ay < by + 25 && ay + ah > by) {
            by = 30;
            break;
         }
      }
      // the island: Undo / Redo · Grid · Mod menu / Reset all / Done
      com.turtmod.ui.kit.PixelBox.box(ctx, bx, by, bw, 25, TurtMenuScreen.PANEL, TurtMenuScreen.LINE);
      float x = bx + 6;
      this.chromeIconButton(ctx, mx, my, x, by + 4, null, "Undo", 5, TurtMenuScreen.SURFACE, TurtMenuScreen.TEXT);
      x += chromeTextWidth("Undo") + 3;
      this.chromeIconButton(ctx, mx, my, x, by + 4, null, "Redo", 6, TurtMenuScreen.SURFACE, TurtMenuScreen.TEXT);
      x += chromeTextWidth("Redo") + 4;
      com.turtmod.ui.kit.PixelBox.shape(ctx, x, by + 6, 1, 13, 0, TurtMenuScreen.LINE);
      x += 5;
      this.chromeIconButton(ctx, mx, my, x, by + 4, null, gridL, 7, this.cfg.hud.snapToGrid ? TurtMenuScreen.SURFACE_2 : TurtMenuScreen.SURFACE, this.cfg.hud.snapToGrid ? TurtMenuScreen.ACCENT : TurtMenuScreen.MUTED);
      x += chromeTextWidth(gridL) + 4;
      com.turtmod.ui.kit.PixelBox.shape(ctx, x, by + 6, 1, 13, 0, TurtMenuScreen.LINE);
      x += 5;
      this.chromeIconButton(ctx, mx, my, x, by + 4, com.turtmod.ui.shell.ShellIcons.GEAR, "Mod menu", 1, TurtMenuScreen.SURFACE, TurtMenuScreen.TEXT);
      x += chromeIconWidth("Mod menu") + 4;
      this.chromeIconButton(ctx, mx, my, x, by + 4, com.turtmod.ui.shell.ShellIcons.RESET, resetL, armed ? 3 : 2, armed ? TurtMenuScreen.DANGER : TurtMenuScreen.SURFACE, armed ? 0xFFFFFFFF : TurtMenuScreen.DANGER);
      x += chromeIconWidth(resetL) + 4;
      this.chromeIconButton(ctx, mx, my, x, by + 4, com.turtmod.ui.shell.ShellIcons.CHECK, "Done", 4, TurtMenuScreen.ACCENT, TurtMenuScreen.ACCENT_INK);

      HudEditorFeature.Anchor sel = HudEditorFeature.getSelected();
      java.util.Set<HudEditorFeature.Anchor> picked = HudEditorFeature.getPicked();
      this.barRect[2] = 0;
      boolean busy = HudEditorFeature.getDragging() != null || HudEditorFeature.getMarquee() != null || this.ctxItems != null;
      if (this.editField != 0 && sel != null) {   // typing an exact value: a small field where the bar sits
         int[] r = HudEditorFeature.rectOf(sel, this.field_22787, this.cfg);
         if (r != null) {
            String what = this.editField == 1 ? "X" : this.editField == 2 ? "Y" : "Size %";
            String val = this.editBuf + (com.turtmod.ui.Motion.caretOn() ? "_" : " ");
            String hint = "Enter = apply \u00b7 Tab = next \u00b7 Esc";
            float fw = f.method_1727(what) + 54 + f.method_1727(hint) * 0.75f + 16, h = 22;
            float fx0 = Math.max(4, Math.min(r[0] + r[2] / 2f - fw / 2f, sw - fw - 4));
            float fy0 = r[1] + r[3] + 8 + h <= sh - 32 ? r[1] + r[3] + 8 : Math.max(4, r[1] - 8 - h - 14);
            Paint.shadow(ctx, fx0, fy0, fw, h, 8, 6, 0xFF000000);
            com.turtmod.ui.kit.PixelBox.round(ctx, fx0, fy0, fw, h, 8, 0xF0121519);
            Paint.text(ctx, f, what, fx0 + 8, fy0 + 7, TurtMenuScreen.MUTED);
            float fx = fx0 + 14 + f.method_1727(what);
            com.turtmod.ui.kit.PixelBox.round(ctx, fx, fy0 + 4, 40, 14, 4, TurtMenuScreen.SURFACE_2);
            Paint.text(ctx, f, val, fx + 5, fy0 + 7, TurtMenuScreen.ACCENT);
            Paint.textScaled(ctx, f, hint, fx + 48, fy0 + 8, 0.75f, TurtMenuScreen.MUTED);
         }
      } else if (picked.size() > 1 && !busy) {
         // several picked: one bar under their combined box
         int x0 = Integer.MAX_VALUE, y0 = Integer.MAX_VALUE, x1 = Integer.MIN_VALUE, y1 = Integer.MIN_VALUE;
         boolean anyGrouped = false;
         String firstGroup = null;
         boolean oneGroup = true;
         for (HudEditorFeature.Anchor a : picked) {
            int[] r = HudEditorFeature.rectOf(a, this.field_22787, this.cfg);
            if (r == null) continue;
            x0 = Math.min(x0, r[0]); y0 = Math.min(y0, r[1]); x1 = Math.max(x1, r[0] + r[2]); y1 = Math.max(y1, r[1] + r[3]);
            String g = HudEditorFeature.groupOf(a, this.cfg);
            anyGrouped |= g != null;
            if (firstGroup == null) firstGroup = g;
            if (g == null || !g.equals(firstGroup)) oneGroup = false;
         }
         if (x0 != Integer.MAX_VALUE) {
            List<Icon> icons = new ArrayList<>();
            if (!oneGroup) icons.add(new Icon(com.turtmod.ui.shell.ShellIcons.GROUP, 16, "Group (Ctrl+G)", false));
            if (anyGrouped) icons.add(new Icon(com.turtmod.ui.shell.ShellIcons.UNGROUP, 17, "Ungroup (Ctrl+Shift+G)", false));
            icons.add(new Icon(com.turtmod.ui.shell.ShellIcons.EYE_OFF, 15, "Hide all (H)", false));
            this.drawIconBar(ctx, mx, my, x0, y0, x1 - x0, y1 - y0, oneGroup ? "Group (" + picked.size() + ")" : picked.size() + " picked", icons);
         }
      } else if (!busy) {
         HudEditorFeature.Anchor t = sel != null ? sel : this.stickyHover(mx, my);
         if (sel != null) this.barFor = sel;
         int[] r = t == null ? null : HudEditorFeature.rectOf(t, this.field_22787, this.cfg);
         if (r != null) {
            boolean locked = HudEditorFeature.isLocked(t, this.cfg);
            List<Icon> icons = new ArrayList<>();
            if (getAnchorModule(t) != null) icons.add(new Icon(com.turtmod.ui.shell.ShellIcons.GEAR, 13, "Settings", false));
            icons.add(new Icon(com.turtmod.ui.shell.ShellIcons.EYE_OFF, 15, "Hide (H)", false));
            icons.add(new Icon(locked ? com.turtmod.ui.shell.ShellIcons.LOCK : com.turtmod.ui.shell.ShellIcons.UNLOCK, 14, locked ? "Unlock (L)" : "Lock (L)", locked));
            if (!locked) {
               icons.add(new Icon(com.turtmod.ui.shell.ShellIcons.RESET, 12, "Reset position and size", false));
               icons.add(new Icon(com.turtmod.ui.shell.ShellIcons.MINUS, 10, "Smaller (-)", false));
               icons.add(new Icon(com.turtmod.ui.shell.ShellIcons.PLUS, 11, "Bigger (+)", false));
            }
            this.drawIconBar(ctx, mx, my, r[0], r[1], r[2], r[3], null, icons);
         }
      } else {
         this.barFor = null;
      }
      this.renderContextMenu(ctx, mx, my);
   }

   // ── click-to-type X / Y / scale in the inspector (0 = none, 1 = X, 2 = Y, 3 = scale %) ──
   private int editField;
   private String editBuf = "";
   private boolean showHelp;

   private String fieldLabel(int field, String normal) {
      if (this.editField != field) return normal;
      String prefix = field == 1 ? "X " : field == 2 ? "Y " : "";
      boolean blink = com.turtmod.ui.Motion.caretOn();
      return prefix + this.editBuf + (blink ? "_" : " ") + (field == 3 ? "%" : "");
   }

   private void commitEdit() {
      HudEditorFeature.Anchor sel = HudEditorFeature.getSelected();
      int field = this.editField;
      this.editField = 0;
      if (sel == null || this.editBuf.isEmpty() || this.editBuf.equals("-")) return;
      int v;
      try {
         v = Integer.parseInt(this.editBuf);
      } catch (NumberFormatException e) {
         return;
      }
      var c = this.field_22787;
      if (field == 3) {
         HudEditorFeature.setScalePercent(sel, v, this.cfg);
      } else {
         int x = HudEditorFeature.getX(sel, c, this.cfg), y = HudEditorFeature.getY(sel, c, this.cfg);
         HudEditorFeature.setPosition(sel, field == 1 ? v : x, field == 2 ? v : y, c, this.cfg);
      }
   }

   public boolean method_25400(class_11905 input) {
      if (this.editField != 0) {
         char ch = (char) input.comp_4793();
         if (Character.isDigit(ch) && this.editBuf.length() < 5) this.editBuf += ch;
         else if (ch == '-' && this.editBuf.isEmpty() && this.editField != 3) this.editBuf = "-";
         return true;
      }
      return super.method_25400(input);
   }

   private boolean chromeClick(double mx, double my) {
      for (int i = this.chromeHits.size() - 1; i >= 0; i--) {
         float[] h = this.chromeHits.get(i);
         if (mx < h[0] || mx >= h[0] + h[2] || my < h[1] || my >= h[1] + h[3]) continue;
         int id = (int) h[4];
         if (id >= 10 && id <= 15 && this.barFor != null && !HudEditorFeature.isSelected(this.barFor)) HudEditorFeature.select(this.barFor);
         if (this.act(id)) return true;
      }
      return false;
   }

   /** Runs one editor action (toolbar, icon bar and right-click menu share these ids). */
   private boolean act(int id) {
      {
         switch (id) {
            case 1 -> { ConfigManager.save(this.cfg); this.field_22787.method_1507(new com.turtmod.ui.menu.TurtMenuScreen(this)); }
            case 2 -> { this.armedReset = true; this.armedAt = System.currentTimeMillis(); }
            case 3 -> { HudEditorFeature.resetAllPositions(this.cfg); this.armedReset = false; this.resetFlash = 1f; }
            case 4 -> this.method_25419();
            case 5 -> HudEditorFeature.undo(this.cfg);
            case 6 -> HudEditorFeature.redo(this.cfg);
            case 7 -> this.cfg.hud.snapToGrid = !this.cfg.hud.snapToGrid;
            case 10 -> { HudEditorFeature.beginEdit(this.cfg); HudEditorFeature.scaleSelectedBy(this.cfg, -5); }
            case 11 -> { HudEditorFeature.beginEdit(this.cfg); HudEditorFeature.scaleSelectedBy(this.cfg, 5); }
            case 12 -> {
               HudEditorFeature.Anchor s = HudEditorFeature.getSelected();
               if (s != null && !HudEditorFeature.isLocked(s, this.cfg)) {
                  HudEditorFeature.beginEdit(this.cfg);
                  HudEditorFeature.resetOne(s, this.field_22787, this.cfg);
                  HudEditorFeature.resetSelectedScale(this.cfg);
               }
            }
            case 14 -> HudEditorFeature.toggleLock(HudEditorFeature.getSelected(), this.cfg);
            case 15 -> HudEditorFeature.hidePicked(this.cfg);
            case 16 -> HudEditorFeature.groupPicked(this.cfg);
            case 17 -> HudEditorFeature.ungroupPicked(this.cfg);
            case 20, 21, 22 -> {
               int field = id - 19;
               if (this.editField == field) commitEdit();
               else { this.editField = field; this.editBuf = ""; }
            }
            case 13 -> {
               var kind = getAnchorModule(HudEditorFeature.getSelected());
               if (kind != null) {
                  ConfigManager.save(this.cfg);
                  this.field_22787.method_1507(com.turtmod.config.TurtModConfigScreenFactory.createForModule(this, kind));
               }
            }
            default -> {
               return false;
            }
         }
         return true;
      }
   }

   public void method_25394(class_332 ctx, int mx, int my, float delta) {
      com.turtmod.ui.shell.ShellTheme.refresh();   // kit theme colours
      long now = System.nanoTime();
      float dt = Math.min((now - lastFrameNs) / 1_000_000_000f, 0.1f);
      lastFrameNs = now;
      this.openFade = TurtUIUtils.lerp01(this.openFade, 1.0f, dt, 12f);
      this.resetFlash = TurtUIUtils.lerp01(this.resetFlash, 0f, dt, 3.5f);

      TurtUIUtils.update();

      // ── 1. No dim at all — you're positioning the REAL HUD, so it must be fully visible. The element
      // boxes + toolbar make it obvious you're in the editor without darkening the game/HUD.

      // ── 4. Per-element cards (group backgrounds + labels)
      renderTitleScreenPreviews(ctx);
      renderVanillaGhosts(ctx);
      renderElementCards(ctx, mx, my, dt);

      // ── 4a. Figma-style alignment guides + snap pulse + live position chip while dragging.
      drawDragGuides(ctx);
      for (int[] g : HudEditorFeature.getGapMarks()) drawMeasure(ctx, g, 0xFFE76FA8);
      if (altDown()) {   // hold Alt: distances from the hovered / selected element to its neighbours
         HudEditorFeature.Anchor t = HudEditorFeature.getDragging() != null ? HudEditorFeature.getDragging() : hoveredAnchor(mx, my);
         if (t == null) t = HudEditorFeature.getSelected();
         for (int[] g : HudEditorFeature.distanceMarks(t, this.field_22787, this.cfg)) drawMeasure(ctx, g, 0xFF7CC35A);
      }

      int[] mq = HudEditorFeature.getMarquee();   // rubber-band selection box
      if (mq != null) {
         int x0 = Math.min(mq[0], mq[2]), x1 = Math.max(mq[0], mq[2]), y0 = Math.min(mq[1], mq[3]), y1 = Math.max(mq[1], mq[3]);
         ctx.method_25294(x0, y0, x1, y1, Paint.alpha(TurtMenuScreen.ACCENT, 0.12f));
         ctx.method_73198(x0, y0, Math.max(1, x1 - x0), Math.max(1, y1 - y0), Paint.alpha(TurtMenuScreen.ACCENT, 0.8f));
      }

      renderChrome(ctx, mx, my);
      if (this.showHelp) renderHelp(ctx);
      if (this.tourStep >= 0) renderTour(ctx, mx, my);

      // Inline "reset" confirmation: a brief green wash over the screen (no toast).
      if (this.resetFlash > 0.02f) {
         ctx.method_25294(0, 0, this.field_22789, this.field_22790,
            ((int) (30 * this.resetFlash) << 24) | 0xFFFFFF);
      }

      // Smooth fade-in from black when the editor opens (~180ms)
      if (this.openFade < 0.99f) {
         int a = (int)((1.0f - this.openFade) * 255.0f) & 0xFF;
         ctx.method_25294(0, 0, this.field_22789, this.field_22790, a << 24);
      }

      super.method_25394(ctx, mx, my, delta);
   }

   /**
    * Title screen (no world loaded, so no player to draw HUDs from): show the HUDs that are ON as previews
    * at their saved spots. Keystrokes / CPS / FPS draw for real; the others show a labelled card.
    */
   private void renderTitleScreenPreviews(class_332 ctx) {
      if (this.field_22787.field_1724 != null) {
         return;   // in a world the real HUD is already drawn behind the editor
      }
      for (HudEditorFeature.Anchor a : HudEditorFeature.Anchor.ALL) {
         if (!HudEditorFeature.isEnabled(a, this.cfg)) continue;
         int x = HudEditorFeature.getX(a, this.field_22787, this.cfg);
         int y = HudEditorFeature.getY(a, this.field_22787, this.cfg);
         int w = HudEditorFeature.getWidth(a, this.field_22787, this.cfg);
         int h = HudEditorFeature.getHeight(a, this.field_22787, this.cfg);
         if (w <= 0 || h <= 0) continue;
         try {
            switch (a) {
               case KEYSTROKES -> { KeystrokesFeature.renderPreview(ctx, this.field_22787, this.cfg, x, y); continue; }
               case CPS_COUNTER -> { CpsCounterFeature.renderPreview(ctx, this.field_22787, this.cfg, x, y); continue; }
               case OVERLAY -> { FpsPingOverlayFeature.renderPreview(ctx, this.field_22787, this.cfg, x, y); continue; }
               default -> {
               }
            }
         } catch (RuntimeException ignored) {
         }
         String name = HudEditorFeature.displayName(a);
         ctx.method_25294(x, y, x + w, y + h, 0x88121519);
         ctx.method_73198(x, y, w, h, 0x557CC35A);
         int tw = this.field_22793.method_1727(name);
         if (tw < w - 4 && h >= 10) {
            ctx.method_51433(this.field_22793, name, x + (w - tw) / 2, y + (h - 8) / 2, 0xFFC9D0DA, false);
         }
      }
   }

   /** Draws alignment guides (vs other elements), a snap pulse, and a position chip for the drag. */
   private void drawDragGuides(class_332 ctx) {
      HudEditorFeature.Anchor d = HudEditorFeature.getDragging();
      if (d == null) {
         return;
      }
      class_310 c = this.field_22787;
      int sw = this.field_22789;
      int sh = this.field_22790;
      int dx = HudEditorFeature.getX(d, c, this.cfg);
      int dy = HudEditorFeature.getY(d, c, this.cfg);
      int dw = HudEditorFeature.getWidth(d, c, this.cfg);
      int dh = HudEditorFeature.getHeight(d, c, this.cfg);
      // Screen centre / edge snap guides (only while actually snapped).
      int gx = HudEditorFeature.getGuideX(), gy = HudEditorFeature.getGuideY();
      if (gx >= 0) ctx.method_25294(gx, 0, gx + 1, sh, 0xCC7CC35A);
      if (gy >= 0) ctx.method_25294(0, gy, sw, gy + 1, 0xCC7CC35A);

      // Live position chip near the dragged element.
      String pos = "X " + dx + " \u00b7 Y " + dy + " \u00b7 " + HudEditorFeature.selectedScalePercent(this.cfg) + "%";
      int pw = this.field_22793.method_1727(pos) + 10;
      int pxc = Math.max(2, Math.min(dx, sw - pw - 2));
      int pyc = (dy + dh + 13 <= sh) ? dy + dh + 2 : dy - 13;
      TurtUIUtils.drawRoundedRect(ctx, pxc, pyc, pw, 11, 3, new Color(0xCC10131A, true));
      TurtUIUtils.drawRoundedBorder(ctx, pxc, pyc, pw, 11, 3, new Color(0x55FFFFFF, true));
      ctx.method_51433(this.field_22793, pos, pxc + 5, pyc + 2, 0xFFFFFFFF, false);
   }

   private void renderElementCards(class_332 ctx, int mx, int my, float dt) {
      class_310 client = this.field_22787;
      HudEditorFeature.Anchor[] anchors = HudEditorFeature.Anchor.ALL;
      for (int i = 0; i < anchors.length; i++) {
         HudEditorFeature.Anchor anchor = anchors[i];
         if (!HudEditorFeature.isEnabled(anchor, this.cfg)) continue;
         int ex = HudEditorFeature.getX(anchor, client, this.cfg);
         int ey = HudEditorFeature.getY(anchor, client, this.cfg);
         int ew = HudEditorFeature.getWidth(anchor, client, this.cfg);
         int eh = HudEditorFeature.getHeight(anchor, client, this.cfg);
         // Skip anchors with no on-screen footprint (ZOOM/TOTEM/POTS): they aren't positionable HUDs and
         // otherwise show up as a stray zero-size chip+gear in the top-left corner of the editor.
         if (ew <= 0 || eh <= 0) continue;
         boolean hov = mx >= ex - 6 && mx <= ex + ew + 6 && my >= ey - 6 && my <= ey + eh + 6;
         boolean sel = HudEditorFeature.isSelected(anchor);

         // Animate per-element glow
         elemGlow[i] = TurtUIUtils.lerp01(elemGlow[i], (hov || sel) ? 1f : 0f, dt, 10f);
         float g = elemGlow[i];

         // Card background ONLY when hovered/selected, so an idle box never hides the real HUD behind it.
         // Clean look: never fill over the HUD, just a thin white outline (stronger when selected).
         if (sel) {
            TurtUIUtils.drawRoundedBorder(ctx, ex - 3, ey - 3, ew + 6, eh + 6, 3, new Color(0xCCFFFFFF, true));
         } else {
            // every element keeps a faint outline so you can see what can be moved; brighter on hover
            int a = Math.max(0x26, Math.round(0x66 * g));
            TurtUIUtils.drawRoundedBorder(ctx, ex - 3, ey - 3, ew + 6, eh + 6, 3, (a << 24) | 0xFFFFFF);
         }
         if (!hov && !sel) {   // no labels on idle elements: clean, the HUD itself shows what it is
            gearRects[i][0] = -1000;
            gearRects[i][1] = -1000;
            gearRects[i][2] = 0;
            gearRects[i][3] = 0;
            continue;
         }


         // Name label chip above the element — but flip BELOW it when the element is near the top, so a
         // top-anchored HUD's name isn't drawn off-screen. Keep the chip on-screen horizontally too.
         String name = getAnchorName(anchor);
         int chipW = client.field_1772.method_1727(name) + 8;
         int chipX = ex - 4 + (ew + 8) / 2 - chipW / 2;
         chipX = Math.max(2, Math.min(chipX, this.field_22789 - chipW - 2));
         int chipY = (ey - 17 >= 2) ? ey - 17 : ey + eh + 2;
         // Selected = dark chip with a green name (not a green chip with black text, which read as "black").
         int chipBg = Paint.alpha(TurtMenuScreen.SURFACE, sel ? 0.96f : hov ? 0.88f : 0.6f);
         com.turtmod.ui.kit.PixelBox.box(ctx, chipX, chipY, chipW, 11, chipBg, sel ? TurtMenuScreen.ACCENT : TurtMenuScreen.LINE);
         Paint.text(ctx, client.field_1772, name, chipX + chipW / 2f - client.field_1772.method_1727(name) / 2f, chipY + 2,
            TurtMenuScreen.TEXT);
         if (HudEditorFeature.isLocked(anchor, this.cfg)) drawPadlock(ctx, chipX - 11, chipY + 1, TurtMenuScreen.ACCENT);

         // Gear button beside the name chip — opens this HUD's settings page. Only while hovered/selected.
         com.turtmod.config.TurtModConfigScreenFactory.ModuleKind kind = getAnchorModule(anchor);
         if (kind != null && (hov || sel) && false) {   // settings moved to the icon bar (round 11)
            int gx = chipX + chipW + 3, gy = chipY;
            boolean gHov = mx >= gx && mx <= gx + 11 && my >= gy && my <= gy + 11;
            com.turtmod.ui.kit.PixelBox.round(ctx, gx, gy, 11, 11, 3, gHov ? TurtMenuScreen.ACCENT : 0xE0121519);
            drawGearIcon(ctx, gx, gy, gHov ? 0xFF101216 : 0xFFE6E6E6);
            gearRects[i][0] = gx;
            gearRects[i][1] = gy;
            gearRects[i][2] = 11;
            gearRects[i][3] = 11;
         } else {
            gearRects[i][0] = -1000;
            gearRects[i][1] = -1000;
            gearRects[i][2] = 0;
            gearRects[i][3] = 0;
         }
      }
      // Let HudEditorFeature draw the actual HUD widgets + selection handles
      HudEditorFeature.render(ctx, client, this.cfg, mx, my);
   }

   /** The settings page each draggable HUD belongs to, or null if it has no dedicated page. */
   private static com.turtmod.config.TurtModConfigScreenFactory.ModuleKind getAnchorModule(HudEditorFeature.Anchor a) {
      return switch (a) {
         case ARMOR         -> com.turtmod.config.TurtModConfigScreenFactory.ModuleKind.ARMOR_HUD;
         case POTION        -> com.turtmod.config.TurtModConfigScreenFactory.ModuleKind.POTION_HUD;
         case OVERLAY       -> com.turtmod.config.TurtModConfigScreenFactory.ModuleKind.FPS_PING;
         case DEBUG         -> com.turtmod.config.TurtModConfigScreenFactory.ModuleKind.CLEAN_F3;
         case REACH         -> com.turtmod.config.TurtModConfigScreenFactory.ModuleKind.REACH;
         case SPRINT        -> com.turtmod.config.TurtModConfigScreenFactory.ModuleKind.SPRINT_HUD;
         case KEYSTROKES    -> com.turtmod.config.TurtModConfigScreenFactory.ModuleKind.KEYSTROKES;
         case CPS_COUNTER   -> com.turtmod.config.TurtModConfigScreenFactory.ModuleKind.CPS_COUNTER;
         case INVENTORY     -> com.turtmod.config.TurtModConfigScreenFactory.ModuleKind.INVENTORY_HUD;
         case COORDINATES   -> com.turtmod.config.TurtModConfigScreenFactory.ModuleKind.COORDINATES_HUD;
         case ITEM_COUNTER  -> com.turtmod.config.TurtModConfigScreenFactory.ModuleKind.ITEM_COUNTER;
         case POTION_COUNTER -> com.turtmod.config.TurtModConfigScreenFactory.ModuleKind.POTION_COUNTER;
         case BOSS_BAR      -> com.turtmod.config.TurtModConfigScreenFactory.ModuleKind.BOSS_BAR;
         case TITLE, ACTION_BAR -> com.turtmod.config.TurtModConfigScreenFactory.ModuleKind.TITLES;
         case TOTEM, POP_LINE -> com.turtmod.config.TurtModConfigScreenFactory.ModuleKind.TOTEM_POPS;
         case HUD_HOTBAR -> com.turtmod.config.TurtModConfigScreenFactory.ModuleKind.HUD_TWEAKS;
         case BOW_BOOST -> com.turtmod.config.TurtModConfigScreenFactory.ModuleKind.BOW_BOOST;
         case ELYTRA -> com.turtmod.config.TurtModConfigScreenFactory.ModuleKind.ELYTRA_HUD;
         case MEDIA_PLAYER -> com.turtmod.config.TurtModConfigScreenFactory.ModuleKind.MEDIA_PLAYER;
         case LYRICS -> com.turtmod.config.TurtModConfigScreenFactory.ModuleKind.MEDIA_PLAYER;
         case COMBAT_INFO -> com.turtmod.config.TurtModConfigScreenFactory.ModuleKind.COMBAT_INFO;
         case COOLDOWNS -> com.turtmod.config.TurtModConfigScreenFactory.ModuleKind.COOLDOWNS;
         case ZOOM          -> com.turtmod.config.TurtModConfigScreenFactory.ModuleKind.ZOOM;
         default            -> null;
      };
   }

   /** Clean "settings sliders" glyph inside an 11px chip — reads better than a tiny cog. */
   private static void drawGearIcon(class_332 ctx, int x, int y, int color) {
      // Two horizontal tracks, each with an offset knob.
      ctx.method_25294(x + 2, y + 3, x + 9, y + 4, color);   // track 1
      ctx.method_25294(x + 3, y + 2, x + 5, y + 5, color);   // knob 1 (left)
      ctx.method_25294(x + 2, y + 7, x + 9, y + 8, color);   // track 2
      ctx.method_25294(x + 6, y + 6, x + 8, y + 9, color);   // knob 2 (right)
   }

   // ── Editor helpers (round 9) ───────────────────────────────────────────────────────────────────

   /** True while Alt is physically held (measure mode). */
   private static boolean altDown() {
      return (com.turtmod.config.TurtKeys.heldMods() & com.turtmod.config.TurtKeys.ALT) != 0;
   }

   /** The enabled, on-screen element under the mouse, or null. */
   private HudEditorFeature.Anchor hoveredAnchor(int mx, int my) {
      for (HudEditorFeature.Anchor a : HudEditorFeature.Anchor.ALL) {
         if (!HudEditorFeature.isEnabled(a, this.cfg)) continue;
         int w = HudEditorFeature.getWidth(a, this.field_22787, this.cfg), h = HudEditorFeature.getHeight(a, this.field_22787, this.cfg);
         if (w <= 0 || h <= 0) continue;
         int x = HudEditorFeature.getX(a, this.field_22787, this.cfg), y = HudEditorFeature.getY(a, this.field_22787, this.cfg);
         if (mx >= x && mx <= x + w && my >= y && my <= y + h) return a;
      }
      return null;
   }

   /** A measurement: line with end ticks + a small "12" badge. g = {horizontal?1:0, from, to, cross, gap}. */
   private void drawMeasure(class_332 ctx, int[] g, int color) {
      boolean hor = g[0] == 1;
      int from = Math.min(g[1], g[2]), to = Math.max(g[1], g[2]), c = g[3];
      if (to - from < 1) return;
      if (hor) {
         ctx.method_25294(from, c, to, c + 1, color);
         ctx.method_25294(from, c - 2, from + 1, c + 3, color);
         ctx.method_25294(to - 1, c - 2, to, c + 3, color);
      } else {
         ctx.method_25294(c, from, c + 1, to, color);
         ctx.method_25294(c - 2, from, c + 3, from + 1, color);
         ctx.method_25294(c - 2, to - 1, c + 3, to, color);
      }
      String label = String.valueOf(g[4]);
      var f = this.field_22793;
      float k = 0.75f;
      float lw = f.method_1727(label) * k + 6, lh = 9;
      float lx = hor ? (from + to) / 2f - lw / 2f : c + 4;
      float ly = hor ? c - lh - 2 : (from + to) / 2f - lh / 2f;
      com.turtmod.ui.kit.PixelBox.round(ctx, lx, ly, lw, lh, 3, 0xE6121519);
      Paint.textScaled(ctx, f, label, lx + 3, ly + 2, k, color);
   }

   /**
    * Faint dashed boxes where vanilla HUD parts sit, so you don't park a HUD on top of chat, the hotbar or the
    * boss bar. Only drawn for parts TurtMod isn't already moving (those are real elements in the editor).
    */
   private void renderVanillaGhosts(class_332 ctx) {
      // same boxes the snapping uses (HudEditorFeature.vanillaGhosts), so what you see is what it snaps to
      for (Object[] g : HudEditorFeature.vanillaGhosts(this.field_22787, this.cfg)) {
         int[] r = (int[]) g[0];
         ghost(ctx, r[0], r[1], r[2], r[3], (String) g[1]);
      }
   }

   private void ghost(class_332 ctx, int x, int y, int w, int h, String label) {
      if (w <= 0 || h <= 0) return;
      ctx.method_25294(x, y, x + w, y + h, 0x0DFFFFFF);   // 5% fill
      int c = 0x4DFFFFFF;                                  // 30% dashed outline
      for (int i = 0; i < w; i += 6) {
         int e = Math.min(i + 3, w);
         ctx.method_25294(x + i, y, x + e, y + 1, c);
         ctx.method_25294(x + i, y + h - 1, x + e, y + h, c);
      }
      for (int i = 0; i < h; i += 6) {
         int e = Math.min(i + 3, h);
         ctx.method_25294(x, y + i, x + 1, y + e, c);
         ctx.method_25294(x + w - 1, y + i, x + w, y + e, c);
      }
      Paint.textScaled(ctx, this.field_22793, label, x + 3, y + 3, 0.6f, 0x80FFFFFF);
   }

   /** F1: every editor shortcut in one calm panel. */
   private void renderHelp(class_332 ctx) {
      String[][] rows = {
         {"Drag", "Move (snaps to edges and HUDs)"},
         {"Alt + drag", "Move without snapping"},
         {"G", "Grid snapping on / off"},
         {"Shift / Ctrl + click", "Add to / toggle selection"},
         {"Drag on empty space", "Box-select"},
         {"Ctrl+A", "Select all"},
         {"Ctrl+G / Ctrl+Shift+G", "Group / ungroup"},
         {"Corner / scroll / + -", "Resize"},
         {"Arrows (Shift = 10 px)", "Nudge"},
         {"Hover a HUD", "Icon bar: settings, hide, lock, reset, size"},
         {"Right-click", "Menu: exact X / Y / size, reset, lock"},
         {"R", "Reset size"},
         {"L", "Lock / unlock"},
         {"H", "Hide the selected HUDs"},
         {"Set X / Y / size", "Type it, Enter applies (Tab = next)"},
         {"Hold Alt", "Measure distances"},
         {"Ctrl+Z / Ctrl+Y", "Undo / redo"},
         {"F1", "Show / hide this"},
         {"Esc", "Done"}};
      var f = this.field_22793;
      int sw = this.field_22789, sh = this.field_22790;
      int keyW = 0, valW = 0;
      for (String[] r : rows) {
         keyW = Math.max(keyW, f.method_1727(r[0]));
         valW = Math.max(valW, f.method_1727(r[1]));
      }
      // one column when it fits, else two; then scale the whole sheet down if the window is still too small
      int cols = rows.length * 13 + 30 > sh - 16 ? 2 : 1;
      int perCol = (rows.length + cols - 1) / cols;
      int colW = keyW + valW + 24;
      float pw = cols * colW + 12 + (cols - 1) * 12f, ph = perCol * 13 + 30;
      float k = Math.min(1f, Math.min((sw - 16) / pw, (sh - 16) / ph));
      pw *= k;
      ph *= k;
      float px = (sw - pw) / 2f, py = (sh - ph) / 2f;
      ctx.method_25294(0, 0, sw, sh, 0x66000000);
      Paint.shadow(ctx, px, py, pw, ph, 8, 8, 0xFF000000);
      com.turtmod.ui.kit.PixelBox.round(ctx, px, py, pw, ph, 8, 0xF2121519);
      Paint.textScaled(ctx, f, "HUD Editor shortcuts", px + 12 * k, py + 9 * k, k, TurtMenuScreen.TEXT);
      for (int i = 0; i < rows.length; i++) {
         int col = i / perCol, row = i % perCol;
         float cx = px + (12 + col * (colW + 12)) * k, y = py + (24 + row * 13) * k;
         Paint.textScaled(ctx, f, rows[i][0], cx, y, k, TurtMenuScreen.ACCENT);
         Paint.textScaled(ctx, f, rows[i][1], cx + (keyW + 12) * k, y, k, TurtMenuScreen.MUTED);
      }
   }

   /** Tiny pixel padlock (8x9) for locked elements. */
   private static void drawPadlock(class_332 ctx, int x, int y, int color) {
      ctx.method_25294(x + 2, y, x + 6, y + 1, color);       // shackle top
      ctx.method_25294(x + 1, y + 1, x + 2, y + 4, color);   // shackle left
      ctx.method_25294(x + 6, y + 1, x + 7, y + 4, color);   // shackle right
      ctx.method_25294(x, y + 4, x + 8, y + 9, color);       // body
      ctx.method_25294(x + 3, y + 5, x + 5, y + 7, 0xFF121519);   // keyhole
   }

   private static String getAnchorName(HudEditorFeature.Anchor a) {
      return switch (a) {
         case ARMOR         -> "Armor";
         case POTION        -> "Potions";
         case OVERLAY       -> "FPS/Ping";
         case DEBUG         -> "Clean F3";
         case REACH         -> "Reach";
         case SPRINT        -> "Sprint";
         case KEYSTROKES    -> "Keystrokes";
         case CPS_COUNTER   -> "CPS";
         case INVENTORY     -> "Inventory";
         case COORDINATES   -> "Coords";
         case ITEM_COUNTER  -> "Items";
         case POTION_COUNTER -> "Pots";
         case BOSS_BAR      -> "Boss Bar";
         case TITLE         -> "Title";
         case ACTION_BAR    -> "Action Bar";
         case TOTEM         -> "Totems";
         case POP_LINE      -> "Pops";
         case HUD_HOTBAR -> "Hotbar";
         case BOW_BOOST -> "Bow Boost";
         case ELYTRA -> "Elytra Pitch";
         case MEDIA_PLAYER -> "Media Player";
         case LYRICS -> "Lyrics";
         case COMBAT_INFO -> "Combat Info";
         case COOLDOWNS -> "Cooldowns";
         default            -> a.name();
      };
   }

   public boolean method_25402(class_11909 click, boolean bl) {
      double mx = click.comp_4798(), my = click.comp_4799();
      int button = click.method_74245();
      if (this.tourStep >= 0) { advanceTour(); return true; }   // any click moves the tour on
      if (this.showHelp) { this.showHelp = false; return true; }
      if (this.contextClick(mx, my)) return true;
      if (button == 1) {   // right click a HUD: its menu (reset, exact X / Y / size, ...)
         HudEditorFeature.Anchor a = this.hoveredAnchor((int) mx, (int) my);
         if (a != null) {
            if (this.editField != 0) commitEdit();
            if (!HudEditorFeature.isSelected(a)) HudEditorFeature.select(a);
            else if (HudEditorFeature.getSelected() != a && HudEditorFeature.getPicked().size() <= 1) HudEditorFeature.select(a);
            this.openContextMenu((int) mx, (int) my);
            return true;
         }
      }
      int wasEditing = this.editField;
      if (button == 0 && this.chromeClick(mx, my)) return true;
      if (wasEditing != 0) { commitEdit(); return true; }   // click outside the field applies it
      // Check UI buttons FIRST — otherwise clicking "Reset Scale"/"Reset All" would fall
      // through to HudEditorFeature.mouseClicked, which clears the current selection before
      // the button's handler runs (so Reset Scale would have nothing selected to reset). Done above.
      // Per-element gear buttons open that HUD's settings page (checked before drag handling).
      if (button == 0) {
         HudEditorFeature.Anchor[] anchors = HudEditorFeature.Anchor.ALL;
         for (int i = 0; i < anchors.length; i++) {
            int[] r = gearRects[i];
            if (r[2] > 0 && mx >= r[0] && mx <= r[0] + r[2] && my >= r[1] && my <= r[1] + r[3]) {
               var kind = getAnchorModule(anchors[i]);
               if (kind != null && this.field_22787 != null) {
                  ConfigManager.save(TurtModClient.getConfig());
                  this.field_22787.method_1507(
                     com.turtmod.config.TurtModConfigScreenFactory.createForModule(this, kind));
                  return true;
               }
            }
         }
      }
      if (HudEditorFeature.mouseClicked(mx, my, button, this.field_22787, TurtModClient.getConfig())) return true;
      return super.method_25402(click, bl);
   }

   public boolean method_25406(class_11909 click) {
      HudEditorFeature.mouseReleased(click.comp_4798(), click.comp_4799(), click.method_74245());
      return super.method_25406(click);
   }

   public boolean method_25403(class_11909 click, double dx, double dy) {
      HudEditorFeature.mouseDragged(click.comp_4798(), click.comp_4799(), click.method_74245(), dx, dy, this.field_22787, TurtModClient.getConfig());
      return super.method_25403(click, dx, dy);
   }

   public boolean method_25401(double mx, double my, double ha, double va) {
      return HudEditorFeature.mouseScrolled(mx, my, va, TurtModClient.getConfig()) || super.method_25401(mx, my, ha, va);
   }

   public boolean method_25404(class_11908 input) {
      int key = input.comp_4795();
      if (this.editField != 0) {   // typing an exact value
         if (key == 257 || key == 335) commitEdit();                       // Enter
         else if (key == 256) this.editField = 0;                           // Esc cancels
         else if (key == 259 && !this.editBuf.isEmpty()) this.editBuf = this.editBuf.substring(0, this.editBuf.length() - 1);
         else if (key == 258) { int next = this.editField % 3 + 1; commitEdit(); this.editField = next; this.editBuf = ""; }   // Tab
         return true;
      }
      if (this.tourStep >= 0) {   // tour: Esc skips, Enter / Space next
         if (key == 256) endTour();
         else if (key == 257 || key == 335 || key == 32) advanceTour();
         return true;
      }
      if (key == 256 && this.ctxItems != null) { this.ctxItems = null; return true; }
      if (key == 290) { this.showHelp = !this.showHelp; return true; }   // F1
      if (key == 256 && this.showHelp) { this.showHelp = false; return true; }
      if (key == 256) { this.method_25419(); return true; }
      return HudEditorFeature.keyPressed(input, TurtModClient.getConfig()) || super.method_25404(input);
   }

   public void method_25419() {
      HudEditorFeature.clearSelection();
      ConfigManager.save(TurtModClient.getConfig());
      if (this.field_22787 != null) this.field_22787.method_1507(this.parent);
   }

   public boolean method_25421() { return false; }

   /** No vanilla blur/darkening in a world: you're placing the REAL HUD, so the game must stay sharp. */
   @Override
   public void method_25420(class_332 ctx, int mouseX, int mouseY, float delta) {
      if (this.field_22787 == null || this.field_22787.field_1687 == null) {
         super.method_25420(ctx, mouseX, mouseY, delta);   // title screen: keep the normal background
      }
   }
}
