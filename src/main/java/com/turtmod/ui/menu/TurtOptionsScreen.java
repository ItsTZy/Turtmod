package com.turtmod.ui.menu;

import com.turtmod.ui.kit.PixelBox;
import com.turtmod.ui.kit.Tokens;
import com.turtmod.ui.shell.ShellIcons;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.class_11909;
import net.minecraft.class_2561;
import net.minecraft.class_327;
import net.minecraft.class_332;
import net.minecraft.class_339;
import net.minecraft.class_353;
import net.minecraft.class_364;
import net.minecraft.class_4185;
import net.minecraft.class_429;
import net.minecraft.class_437;
import net.minecraft.class_4667;
import net.minecraft.class_6379;
import net.minecraft.class_7842;

/**
 * TurtMod Settings: the game's Options in the TurtMod layout. Vanilla's own Options screen stays alive underneath and
 * does all the work: its buttons (including ones other mods add) become the sidebar, and pages that are plain option
 * lists (Sound, Chat, Skin, Accessibility, Controls, Video, ...) are shown inside the panel as boxed two-column groups
 * of the real vanilla widgets. Anything else (a mod's own video screen, packs, language, credits) opens as it always
 * has. The "Vanilla" switch (Menus › Screens / setup wizard) turns this off.
 */
public class TurtOptionsScreen extends com.turtmod.ui.kit.ScaledScreen {
   /** While true, the next screen the game tries to open is captured here instead (to embed option pages). */
   public static boolean capturing;
   public static class_437 captured;
   /** The open TurtMod Settings, so a deeper vanilla screen closing back to an embedded page lands here again. */
   public static java.lang.ref.WeakReference<TurtOptionsScreen> current = new java.lang.ref.WeakReference<>(null);
   public static boolean bypass;

   private final class_429 vanilla;
   private final List<class_4185> nav = new ArrayList<>();
   private final List<class_339> generalWidgets = new ArrayList<>();
   private int page = -1;   // -1 = General (vanilla's header widgets), else index into nav
   private class_4667 embedded;
   /** The shown page is Sodium's video settings, drawn as our own rows (applied when you leave it). */
   private boolean sodiumPage;
   /** Rows of the shown page: a header (String) or a pair of widgets (class_339[2], second may be null). */
   private final List<Object> rows = new ArrayList<>();
   private float scroll, scrollTarget, maxScroll;
   private float open;
   private long lastNs = System.nanoTime();
   private final List<float[]> hitR = new ArrayList<>();
   private final List<Object> hitW = new ArrayList<>();

   public TurtOptionsScreen(class_429 vanilla) {
      super(class_2561.method_43471("options.title"));
      this.vanilla = vanilla;
   }

   public class_4667 embedded() {
      return this.embedded;
   }

   @Override
   protected void method_25426() {
      current = new java.lang.ref.WeakReference<>(this);
      // let vanilla build its screen at our size; we only borrow its widgets
      this.vanilla.method_25423(this.field_22789, this.field_22790);
      this.nav.clear();
      this.generalWidgets.clear();
      int headerBottom = 61, footerTop = this.field_22790 - 33;
      for (class_364 el : this.vanilla.method_25396()) {
         if (!(el instanceof class_339 w)) continue;
         String label = w.method_25369().getString();
         if (w.method_46427() >= footerTop) continue;   // Done
         if (w instanceof class_4185 b && w.method_46427() >= headerBottom) this.nav.add(b);
         else if (w.method_46427() < headerBottom && !(w instanceof net.minecraft.class_7842) && !label.isEmpty()) this.generalWidgets.add(w);
      }
      this.showPage(this.page);
      if (this.devPage != Integer.MIN_VALUE) {
         int p = this.devPage;
         this.devPage = Integer.MIN_VALUE;
         this.showPage(p);
      }
   }

   /** Dev smoke tests: open on a page. */
   public int devPage = Integer.MIN_VALUE;

   private void clearRows() {
      for (Object r : this.rows) {
         if (r instanceof class_339[] pair) {
            for (class_339 w : pair) if (w != null) this.method_37066(w);
         }
      }
      this.rows.clear();
   }

   private void closeEmbedded() {
      if (this.sodiumPage) {
         this.sodiumPage = false;
         SodiumPages.apply();
      }
      if (this.embedded == null) return;
      for (class_364 el : this.embedded.method_25396()) {
         if (el instanceof class_353 list) list.method_59869();   // apply sliders that only apply on release
      }
      this.embedded.method_25432();   // vanilla saves options / applies video changes here
      this.embedded = null;
   }

   private void showPage(int idx) {
      this.clearRows();
      if (idx != this.page) {
         this.closeEmbedded();
         this.scroll = this.scrollTarget = 0;
      }
      this.page = idx;
      if (idx < 0 || idx >= this.nav.size()) {
         this.page = -1;
         for (int i = 0; i < this.generalWidgets.size(); i += 2) {
            this.rows.add(new class_339[]{this.generalWidgets.get(i), i + 1 < this.generalWidgets.size() ? this.generalWidgets.get(i + 1) : null});
         }
      } else if (this.embedded == null) {
         // press vanilla's button, but catch the screen it opens
         class_4185 b = this.nav.get(idx);
         captured = null;
         capturing = true;
         try {
            b.method_25306(null);
         } finally {
            capturing = false;
         }
         class_437 s = captured;
         captured = null;
         List<Object> sodium = SodiumPages.isSodiumScreen(s) ? SodiumPages.rows() : null;
         if (sodium != null) {   // Sodium's video settings, inside the panel
            this.sodiumPage = true;
            this.rows.addAll(sodium);
         } else if (s instanceof class_4667 gos && gos.getClass().getName().startsWith("net.minecraft.")) {
            this.embedded = gos;
            gos.method_25423(this.field_22789, this.field_22790);
         } else if (s != null) {
            this.page = -1;
            this.field_22787.method_1507(s);   // not a plain option list: open it as it is
            return;
         }
      }
      if (this.embedded != null) {
         for (class_364 el : this.embedded.method_25396()) {
            if (!(el instanceof class_353 list)) continue;
            for (Object e : list.method_25396()) {
               if (!(e instanceof net.minecraft.class_364 entry)) continue;
               List<? extends class_6379> narr = e instanceof net.minecraft.class_4265.class_4266<?> en ? en.method_37025() : List.of();
               if (narr.size() == 1 && narr.get(0) instanceof class_7842 head) {
                  this.rows.add(head.method_25369().getString());
                  continue;
               }
               if (!(entry instanceof net.minecraft.class_4069 parent)) continue;
               List<class_339> ws = new ArrayList<>();
               for (class_364 c : parent.method_25396()) if (c instanceof class_339 w) ws.add(w);
               if (ws.isEmpty()) continue;
               this.rows.add(new class_339[]{ws.get(0), ws.size() > 1 ? ws.get(1) : null});
            }
         }
      }
      for (Object r : this.rows) {
         if (r instanceof class_339[] pair) {
            for (class_339 w : pair) if (w != null) this.method_37063(w);
         }
      }
   }

   private void hit(float x, float y, float w, float h, Object what) {
      this.hitR.add(new float[]{x, y, w, h});
      this.hitW.add(what);
   }

   private static boolean in(int mx, int my, float x, float y, float w, float h) {
      return mx >= x && mx < x + w && my >= y && my < y + h;
   }

   private String pageTitle() {
      if (this.page < 0) return "General";
      return this.nav.get(this.page).method_25369().getString().replace("...", "").replace("…", "").trim();
   }

   @Override
   protected void renderScaled(class_332 ctx, int mx, int my, float delta) {
      com.turtmod.ui.shell.ShellTheme.refresh();
      long now = System.nanoTime();
      float dt = Math.min((now - this.lastNs) / 1e9f, 0.1f);
      this.lastNs = now;
      this.open = Paint.approach(this.open, 1f, dt, 12f);
      this.scroll = Paint.approach(this.scroll, this.scrollTarget, dt, 18f);
      this.hitR.clear();
      this.hitW.clear();
      class_327 f = this.field_22793;
      Tokens t = Tokens.cur();
      int sw = this.field_22789, sh = this.field_22790;
      ctx.method_25294(0, 0, sw, sh, this.field_22787.field_1687 != null ? 0x90000000 : 0xC0000000);
      float pw = com.turtmod.ui.kit.PanelSize.w(sw), ph = com.turtmod.ui.kit.PanelSize.h(sh);
      float px = Math.round((sw - pw) / 2f), py = Math.round((sh - ph) / 2f + com.turtmod.ui.Motion.slide((1f - this.open) * 6f));
      Paint.shadow(ctx, px, py, pw, ph, 10, 10, 0xFF000000);
      PixelBox.box(ctx, px, py, pw, ph, t.bg, t.line);

      // sidebar: search-free, groups "Game" (vanilla's pages) and "TurtMod"
      float sbw = pw < 560 ? 40 : 176;
      PixelBox.shape(ctx, px + 1, py + 1, sbw - 1, ph - 2, 0, t.chrome);
      PixelBox.shape(ctx, px + sbw, py + 1, 1, ph - 2, 0, t.line);
      float ny = py + 10;
      boolean narrow = sbw < 100;
      if (!narrow) {
         PixelBox.scute(ctx, px + 12, ny + 1, 12, TurtMenuScreen.ACCENT);
         com.turtmod.ui.kit.Kit.drawHeading(ctx, f, "Settings", px + 30, ny, 2, TurtMenuScreen.TEXT);
      }
      ny += 30;
      if (!narrow) Paint.uiText(ctx, f, "Game", px + 12, ny, TurtMenuScreen.FAINT);
      ny += 14;
      ny = this.navItem(ctx, mx, my, px + 6, ny, sbw - 12, "General", ShellIcons.GEAR, this.page == -1, -1, narrow);
      for (int i = 0; i < this.nav.size(); i++) {
         class_4185 b = this.nav.get(i);
         String label = b.method_25369().getString().replace("...", "").replace("…", "").trim();
         ny = this.navItem(ctx, mx, my, px + 6, ny, sbw - 12, label, iconFor(label), this.page == i, b.field_22763 ? i : -2, narrow);
      }
      ny += 8;
      if (!narrow) Paint.uiText(ctx, f, "TurtMod", px + 12, ny, TurtMenuScreen.FAINT);
      ny += 14;
      this.navItem(ctx, mx, my, px + 6, ny, sbw - 12, "Mods & HUD", ShellIcons.PUZZLE, false, -3, narrow);

      // header
      float cx = px + sbw + 16, cw = pw - sbw - 32;
      float hy = py + 12;
      boolean backHov = in(mx, my, cx - 4, hy - 2, 16, 16);
      ShellIcons.draw(ctx, ShellIcons.CHEV_LEFT, cx - 2, hy, 12, backHov ? TurtMenuScreen.TEXT : TurtMenuScreen.MUTED);
      this.hit(cx - 4, hy - 2, 16, 16, "close");
      com.turtmod.ui.kit.Kit.drawHeading(ctx, f, this.pageTitle(), cx + 16, hy - 2, 2, TurtMenuScreen.TEXT);
      float closeX = px + pw - 22;
      boolean closeHov = in(mx, my, closeX, hy - 2, 16, 16);
      ShellIcons.draw(ctx, ShellIcons.CLOSE, closeX + 2, hy, 12, closeHov ? TurtMenuScreen.TEXT : TurtMenuScreen.MUTED);
      this.hit(closeX, hy - 2, 16, 16, "close");
      PixelBox.shape(ctx, px + sbw + 1, py + 36, pw - sbw - 2, 1, 0, t.line);

      // content: boxed groups of Setting Rows (one setting per row). The real vanilla widgets stay underneath and do
      // all the work (clicks, drags, keys); they are sized to the row (or the slider track) but drawn here our way.
      float top = py + 44, bottom = py + ph - 10;
      float y = top - this.scroll + 4;
      float gy = y;
      List<float[]> boxes = new ArrayList<>();
      List<String> heads = new ArrayList<>();
      List<Object[]> drawRows = new ArrayList<>();   // {widget, rowX, rowY, rowW}
      float boxStart = -1;
      float rx = cx + 1, rw = cw - 2;
      for (Object r : this.rows) {
         if (r instanceof String head) {
            if (boxStart >= 0) boxes.add(new float[]{boxStart, gy + 2});
            gy += boxStart >= 0 ? 14 : 0;
            heads.add(head);
            boxes.add(new float[]{-1, gy});   // marker: header at gy
            gy += 14;
            boxStart = -1;
            continue;
         }
         if (boxStart < 0) {
            boxStart = gy;
            gy += 2;
         }
         for (class_339 w : (class_339[]) r) {
            if (w == null) continue;
            String desc = tipText(w);
            int rowH = desc == null || desc.isBlank() ? 24 : 32;   // title + one plain sentence when there is one
            boolean vis = gy >= top - 2 && gy + rowH <= bottom + 2;
            if (w instanceof net.minecraft.class_357) {   // slider: the widget is exactly the track, so dragging maps 1:1
               w.method_25358(SLIDER_W + 8);
               w.method_48229(Math.round(rx + rw - 12 - VALUE_W - SLIDER_W - 4), Math.round(gy + (rowH - 20) / 2f));
            } else {
               w.method_25358(Math.round(rw));
               w.method_48229(Math.round(rx), Math.round(gy));
            }
            w.field_22764 = vis;
            if (vis) drawRows.add(new Object[]{w, rx, gy, rw, rowH, desc});
            gy += rowH;
         }
      }
      if (boxStart >= 0) boxes.add(new float[]{boxStart, gy + 2});
      this.maxScroll = Math.max(0, gy + this.scroll - y - (bottom - top) + 8);
      this.scrollTarget = Math.max(0, Math.min(this.scrollTarget, this.maxScroll));
      ctx.method_44379((int) (px + sbw + 1), (int) top, (int) (px + pw - 1), (int) bottom);
      int hi = 0;
      for (float[] bx : boxes) {
         if (bx[0] < 0) {
            String h = heads.get(hi++);
            Paint.uiText(ctx, f, Paint.uiFit(f, h, cw), cx, bx[1] + 2, TurtMenuScreen.MUTED);
         } else {
            PixelBox.box(ctx, cx, bx[0], cw, bx[1] - bx[0], t.card, t.line);
         }
      }
      if (this.rows.isEmpty()) {
         String msg = this.page == -1 ? "Nothing to set here right now." : "This page opens on its own.";
         Paint.uiText(ctx, f, msg, cx, top + 10, TurtMenuScreen.FAINT);
      }
      class_339 tipW = null;
      for (int i = 0; i < drawRows.size(); i++) {
         Object[] d = drawRows.get(i);
         class_339 w = (class_339) d[0];
         float x = (Float) d[1], ry = (Float) d[2], wdt = (Float) d[3];
         int rowH = (Integer) d[4];
         String desc = (String) d[5];
         boolean hov = w.field_22763 && in(mx, my, x, ry, wdt, rowH);
         if (hov) tipW = w;
         if (this.settingRow(ctx, f, t, w, x, ry, wdt, rowH, hov, mx, my, desc) && hov) tipW = w;
         else if (hov) tipW = null;   // the whole sentence already shows
         if (i + 1 < drawRows.size() && (Float) drawRows.get(i + 1)[2] == ry + rowH) PixelBox.shape(ctx, x + 10, ry + rowH - 1, wdt - 20, 1, 0, Paint.alpha(t.line, 0.6f));
      }
      ctx.method_44380();
      if (tipW != null) this.rowTip(ctx, f, tipW, mx, my);
      if (this.maxScroll > 0) {   // scrollbar
         float trackH = bottom - top, barH = Math.max(20, trackH * trackH / (trackH + this.maxScroll));
         float barY = top + (trackH - barH) * (this.scroll / this.maxScroll);
         PixelBox.shape(ctx, px + pw - 6, barY, 3, barH, 0, t.lineStrong);
      }
   }

   private static final int SLIDER_W = 96, VALUE_W = 70;
   private static final java.lang.reflect.Field SLIDER_VALUE = sliderField();

   private static java.lang.reflect.Field sliderField() {
      try {
         java.lang.reflect.Field fl = net.minecraft.class_357.class.getDeclaredField("field_22753");
         fl.setAccessible(true);
         return fl;
      } catch (ReflectiveOperationException e) {
         return null;
      }
   }

   /** "Name: Value" -> {name, value}; buttons that open something have no value. */
   private static String[] split(String msg) {
      int i = msg.indexOf(": ");
      return i > 0 ? new String[]{msg.substring(0, i), msg.substring(i + 2)} : new String[]{msg, null};
   }

   /** One Setting Row: name on the left; switch / slider / value picker / open arrow on the right. */
   private boolean settingRow(class_332 ctx, class_327 f, Tokens t, class_339 w, float x, float y, float rw, int rh, boolean hov, int mx, int my, String desc) {
      String[] nv = split(w.method_25369().getString());
      boolean on = w.field_22763;
      if (hov) PixelBox.shape(ctx, x, y, rw, rh - 1, 0, t.hover);
      int textCol = on ? TurtMenuScreen.TEXT : TurtMenuScreen.FAINT;
      boolean hasDesc = desc != null && !desc.isBlank();
      float ty = hasDesc ? y + 6 : y + (rh - 8) / 2f;
      boolean cut = false;
      if (hasDesc) {   // the one plain sentence under the title (first line of the game's own description)
         String line = desc.split("\\n", 2)[0].trim();
         float dw = w instanceof net.minecraft.class_357 sl0 ? sl0.method_46426() - x - 24 : rw * 0.55f;
         String fit = Paint.uiFit(f, line, dw);
         cut = !fit.equals(desc.trim());
         Paint.uiText(ctx, f, fit, x + 10, y + 18, TurtMenuScreen.FAINT);
      }
      float right = x + rw - 12;
      String onTxt = net.minecraft.class_5244.field_24332.getString(), offTxt = net.minecraft.class_5244.field_24333.getString();
      if (w instanceof net.minecraft.class_357 sl) {
         float tx = sl.method_46426() + 4, tw = SLIDER_W, trY = Math.round(y + rh / 2f - 2);
         float k = 0f;
         try {
            if (SLIDER_VALUE != null) k = (float) SLIDER_VALUE.getDouble(sl);
         } catch (IllegalAccessException ignored) {
         }
         k = Math.max(0, Math.min(1, k));
         Paint.uiText(ctx, f, Paint.uiFit(f, nv[0], tx - x - 24), x + 10, ty, textCol);
         PixelBox.shape(ctx, tx, trY, tw, 4, 1, t.light > 0.5f ? t.raised : t.well);
         PixelBox.shape(ctx, tx, trY, Math.max(2, tw * k), 4, 1, Paint.alpha(TurtMenuScreen.ACCENT, on ? 1f : 0.4f));
         float thx = Math.round(tx + tw * k - 3);
         boolean thHov = on && in(mx, my, sl.method_46426(), y, sl.method_25368(), rh);
         PixelBox.box(ctx, thx, trY - 3, 6, 10, thHov ? 0xFFFFFFFF : 0xFFE6ECEA, t.light > 0.5f ? t.text : 0xFF0A1012);
         String val = nv[1] == null ? "" : nv[1];
         Paint.uiText(ctx, f, Paint.uiFit(f, val, VALUE_W), right - Math.min(VALUE_W, Paint.uiWidth(f, val)), y + (rh - 8) / 2f, on ? TurtMenuScreen.MUTED : TurtMenuScreen.FAINT);
         return cut;
      }
      if (nv[1] != null && (nv[1].equals(onTxt) || nv[1].equals(offTxt))) {   // on / off: the switch
         Paint.uiText(ctx, f, Paint.uiFit(f, nv[0], rw - 70), x + 10, ty, textCol);
         com.turtmod.ui.kit.IOToggle.draw(ctx, f, nv[0], right - 30, Math.round(y + rh / 2f - 7), nv[1].equals(onTxt),
            on ? com.turtmod.ui.kit.Kit.state(mx, my, x, y, rw, rh, true) : com.turtmod.ui.kit.Kit.State.NORMAL);
         return cut;
      }
      if (nv[1] != null) {   // a choice: "< value >" (click cycles, like vanilla)
         float vw = Math.min(rw * 0.45f, Paint.uiWidth(f, nv[1]) + 30);
         float vx = right - vw;
         Paint.uiText(ctx, f, Paint.uiFit(f, nv[0], vx - x - 18), x + 10, ty, textCol);
         PixelBox.box(ctx, vx, y + rh / 2f - 8, vw, 16, hov ? t.hoverOf(t.raised) : t.raised, t.line);
         ShellIcons.draw(ctx, ShellIcons.CHEV_LEFT, vx + 3, y + rh / 2f - 4, 8, TurtMenuScreen.FAINT);
         ShellIcons.draw(ctx, ShellIcons.CHEV_RIGHT, vx + vw - 11, y + rh / 2f - 4, 8, TurtMenuScreen.FAINT);
         String v = Paint.uiFit(f, nv[1], vw - 28);
         Paint.uiText(ctx, f, v, vx + vw / 2f - Paint.uiWidth(f, v) / 2f, y + (rh - 8) / 2f, on ? TurtMenuScreen.TEXT : TurtMenuScreen.FAINT);
         return cut;
      }
      // a button that opens a page or does something: name + arrow
      Paint.uiText(ctx, f, Paint.uiFit(f, nv[0], rw - 40), x + 10, ty, textCol);
      ShellIcons.draw(ctx, ShellIcons.CHEV_RIGHT, right - 10, y + rh / 2f - 5, 10, hov ? TurtMenuScreen.TEXT : TurtMenuScreen.MUTED);
      return cut;
   }

   /** The widget's own description (vanilla tooltip text) under the mouse, after a short hover. */
   private long tipSince;
   private class_339 tipOf;

   private void rowTip(class_332 ctx, class_327 f, class_339 w, int mx, int my) {
      if (w != this.tipOf) {
         this.tipOf = w;
         this.tipSince = System.currentTimeMillis();
         return;
      }
      if (System.currentTimeMillis() - this.tipSince < 500) return;
      String text = tipText(w);
      if (text == null || text.isBlank()) return;
      List<net.minecraft.class_5481> lines = f.method_1728(Paint.ui(text), 220);
      if (lines.isEmpty()) return;
      float bw = 0;
      for (net.minecraft.class_5481 l : lines) bw = Math.max(bw, f.method_30880(l));
      bw += 12;
      float bh = lines.size() * 10 + 8, bx = Math.min(mx + 10, this.field_22789 - bw - 4), by = Math.min(my + 12, this.field_22790 - bh - 4);
      Tokens t = Tokens.cur();
      PixelBox.box(ctx, bx, by, bw, bh, Paint.alpha(t.bg, 0.97f), t.lineStrong);
      for (int i = 0; i < lines.size(); i++) ctx.method_51430(f, lines.get(i), Math.round(bx + 6), Math.round(by + 5 + i * 10), TurtMenuScreen.MUTED, false);
   }

   private static java.lang.reflect.Field HOLDER, MSG;

   /** The widget's tooltip text (class_339.field_41095 holder -> class_7919.field_41102), read by reflection. */
   private static String tipText(class_339 w) {
      try {
         if (HOLDER == null) {
            HOLDER = class_339.class.getDeclaredField("field_41095");
            HOLDER.setAccessible(true);
            MSG = net.minecraft.class_7919.class.getDeclaredField("field_41102");
            MSG.setAccessible(true);
         }
         Object holder = HOLDER.get(w);
         if (!(holder instanceof net.minecraft.class_9110 h)) return null;
         net.minecraft.class_7919 tip = h.method_56137();
         return tip == null ? null : ((net.minecraft.class_2561) MSG.get(tip)).getString();
      } catch (ReflectiveOperationException | RuntimeException e) {
         return null;
      }
   }

   private float navItem(class_332 ctx, int mx, int my, float x, float y, float w, String label, String[] icon,
                         boolean active, int id, boolean narrow) {
      class_327 f = this.field_22793;
      Tokens t = Tokens.cur();
      float h = 22;
      boolean hov = in(mx, my, x, y, w, h);
      boolean disabled = id == -2;
      if (active) PixelBox.shape(ctx, x, y, w, h, 0, TurtMenuScreen.ACCENT);
      else if (hov && !disabled) PixelBox.shape(ctx, x, y, w, h, 0, t.hover);
      int col = active ? TurtMenuScreen.ACCENT_INK : disabled ? TurtMenuScreen.FAINT : hov ? TurtMenuScreen.TEXT : TurtMenuScreen.MUTED;
      ShellIcons.draw(ctx, icon, x + 6, y + 5, 12, col);
      if (!narrow) Paint.uiText(ctx, f, Paint.uiFit(f, label, w - 30), x + 24, y + 7, col);
      if (!disabled) this.hit(x, y, w, h, id == -3 ? "turtmod" : (Object) Integer.valueOf(id));
      return y + h + 2;
   }

   private static String[] iconFor(String label) {
      String l = label.toLowerCase(java.util.Locale.ROOT);
      if (l.contains("skin")) return ShellIcons.HANGER;
      if (l.contains("sound") || l.contains("music")) return ShellIcons.PLAY;
      if (l.contains("video") || l.contains("graphic")) return ShellIcons.WINDOW;
      if (l.contains("control")) return ShellIcons.KEYBOARD;
      if (l.contains("language")) return ShellIcons.GLOBE;
      if (l.contains("chat")) return ShellIcons.BARS;
      if (l.contains("pack")) return ShellIcons.CUBE;
      if (l.contains("access")) return ShellIcons.EYE;
      if (l.contains("telemetry")) return ShellIcons.INFO;
      if (l.contains("credit")) return ShellIcons.STAR_OUT;
      if (l.contains("mod")) return ShellIcons.PUZZLE;
      return ShellIcons.DOTS;
   }

   @Override
   protected boolean clickScaled(class_11909 click, boolean doubled) {
      double mx = click.comp_4798(), my = click.comp_4799();
      for (int i = this.hitR.size() - 1; i >= 0; i--) {
         float[] r = this.hitR.get(i);
         if (mx < r[0] || mx >= r[0] + r[2] || my < r[1] || my >= r[1] + r[3]) continue;
         Object w = this.hitW.get(i);
         com.turtmod.ui.TurtSounds.click();
         if ("close".equals(w)) {
            this.method_25419();
         } else if ("turtmod".equals(w)) {
            this.field_22787.method_1507(new TurtMenuScreen(this));
         } else if (w instanceof Integer idx) {
            this.showPage(idx);
         }
         return true;
      }
      return super.clickScaled(click, doubled);
   }

   @Override
   protected boolean scrollScaled(double mx, double my, double h, double v) {
      if (super.scrollScaled(mx, my, h, v)) return true;
      this.scrollTarget = (float) Math.max(0, Math.min(this.maxScroll, this.scrollTarget - v * 24));
      return true;
   }

   @Override
   public void method_25419() {
      this.closeEmbedded();
      this.clearRows();
      current = new java.lang.ref.WeakReference<>(null);
      bypass = true;   // vanilla's close saves the options and goes back to where you came from
      try {
         this.vanilla.method_25419();
      } finally {
         bypass = false;
      }
   }

   @Override
   public void method_25432() {
      // leaving to another screen (a page that opens on its own, the TurtMod menu): keep the embedded page alive
   }

   @Override
   public boolean method_25421() {
      return this.field_22787.field_1687 != null && this.vanilla.method_25421();
   }

   /** Called when a deeper vanilla screen closes back to the page we embedded: show Settings again on that page. */
   public static class_437 redirect(class_437 screen) {
      TurtOptionsScreen cur = current.get();
      if (cur != null && screen != null && screen == cur.embedded) return cur;
      return screen;
   }
}
