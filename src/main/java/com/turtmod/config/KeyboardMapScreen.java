package com.turtmod.config;

import com.turtmod.ui.menu.Paint;
import com.turtmod.ui.menu.TurtMenuScreen;
import java.util.List;
import net.minecraft.class_11908;
import net.minecraft.class_11909;
import net.minecraft.class_2561;
import net.minecraft.class_327;
import net.minecraft.class_332;
import net.minecraft.class_437;
import org.lwjgl.glfw.GLFW;

/**
 * Keys page "Keyboard": a drawn keyboard where every key you've bound lights up (accent = a TurtMod key, blue = a
 * vanilla key, red = more than one thing on it). Hover a key to see what's on it. Letter labels follow your keyboard
 * layout (glfwGetKeyName), so QWERTZ / AZERTY show their own letters.
 */
public class KeyboardMapScreen extends com.turtmod.ui.kit.ScaledScreen {
   private final class_437 parent;
   private TurtKeys.ComboIndex index = new TurtKeys.ComboIndex();
   /** Clicked key (glfw code) or -1; the search box filters actions (and dims keys not used by them). */
   private int selKey = -1;
   private String selLabel = "";
   private net.minecraft.class_342 search;
   private float listScroll;
   private final java.util.List<float[]> rowHits = new java.util.ArrayList<>();
   private final java.util.List<TurtKeys.Entry> rowEntries = new java.util.ArrayList<>();
   private final java.util.List<float[]> keyHits = new java.util.ArrayList<>();
   private final java.util.List<TurtKeys.Entry> xEntries = new java.util.ArrayList<>();
   private final java.util.List<float[]> xHits = new java.util.ArrayList<>();
   private float pw, px, py, ph, u, keyH;

   // {glfw code, width in units (1 = normal key)}; 0 code = gap
   private static final int[][][] ROWS = {
      {{GLFW.GLFW_KEY_ESCAPE, 4}, {0, 2}, {GLFW.GLFW_KEY_F1, 4}, {GLFW.GLFW_KEY_F2, 4}, {GLFW.GLFW_KEY_F3, 4}, {GLFW.GLFW_KEY_F4, 4}, {0, 2},
         {GLFW.GLFW_KEY_F5, 4}, {GLFW.GLFW_KEY_F6, 4}, {GLFW.GLFW_KEY_F7, 4}, {GLFW.GLFW_KEY_F8, 4}, {0, 2},
         {GLFW.GLFW_KEY_F9, 4}, {GLFW.GLFW_KEY_F10, 4}, {GLFW.GLFW_KEY_F11, 4}, {GLFW.GLFW_KEY_F12, 4}},
      {{GLFW.GLFW_KEY_GRAVE_ACCENT, 4}, {GLFW.GLFW_KEY_1, 4}, {GLFW.GLFW_KEY_2, 4}, {GLFW.GLFW_KEY_3, 4}, {GLFW.GLFW_KEY_4, 4}, {GLFW.GLFW_KEY_5, 4},
         {GLFW.GLFW_KEY_6, 4}, {GLFW.GLFW_KEY_7, 4}, {GLFW.GLFW_KEY_8, 4}, {GLFW.GLFW_KEY_9, 4}, {GLFW.GLFW_KEY_0, 4}, {GLFW.GLFW_KEY_MINUS, 4},
         {GLFW.GLFW_KEY_EQUAL, 4}, {GLFW.GLFW_KEY_BACKSPACE, 8}},
      {{GLFW.GLFW_KEY_TAB, 6}, {GLFW.GLFW_KEY_Q, 4}, {GLFW.GLFW_KEY_W, 4}, {GLFW.GLFW_KEY_E, 4}, {GLFW.GLFW_KEY_R, 4}, {GLFW.GLFW_KEY_T, 4},
         {GLFW.GLFW_KEY_Y, 4}, {GLFW.GLFW_KEY_U, 4}, {GLFW.GLFW_KEY_I, 4}, {GLFW.GLFW_KEY_O, 4}, {GLFW.GLFW_KEY_P, 4},
         {GLFW.GLFW_KEY_LEFT_BRACKET, 4}, {GLFW.GLFW_KEY_RIGHT_BRACKET, 4}, {GLFW.GLFW_KEY_BACKSLASH, 6}},
      {{GLFW.GLFW_KEY_CAPS_LOCK, 7}, {GLFW.GLFW_KEY_A, 4}, {GLFW.GLFW_KEY_S, 4}, {GLFW.GLFW_KEY_D, 4}, {GLFW.GLFW_KEY_F, 4}, {GLFW.GLFW_KEY_G, 4},
         {GLFW.GLFW_KEY_H, 4}, {GLFW.GLFW_KEY_J, 4}, {GLFW.GLFW_KEY_K, 4}, {GLFW.GLFW_KEY_L, 4}, {GLFW.GLFW_KEY_SEMICOLON, 4},
         {GLFW.GLFW_KEY_APOSTROPHE, 4}, {GLFW.GLFW_KEY_ENTER, 9}},
      {{GLFW.GLFW_KEY_LEFT_SHIFT, 9}, {GLFW.GLFW_KEY_Z, 4}, {GLFW.GLFW_KEY_X, 4}, {GLFW.GLFW_KEY_C, 4}, {GLFW.GLFW_KEY_V, 4}, {GLFW.GLFW_KEY_B, 4},
         {GLFW.GLFW_KEY_N, 4}, {GLFW.GLFW_KEY_M, 4}, {GLFW.GLFW_KEY_COMMA, 4}, {GLFW.GLFW_KEY_PERIOD, 4}, {GLFW.GLFW_KEY_SLASH, 4},
         {GLFW.GLFW_KEY_RIGHT_SHIFT, 11}},
      {{GLFW.GLFW_KEY_LEFT_CONTROL, 6}, {GLFW.GLFW_KEY_LEFT_SUPER, 5}, {GLFW.GLFW_KEY_LEFT_ALT, 5}, {GLFW.GLFW_KEY_SPACE, 25},
         {GLFW.GLFW_KEY_RIGHT_ALT, 5}, {GLFW.GLFW_KEY_RIGHT_CONTROL, 6}, {0, 2}, {GLFW.GLFW_KEY_LEFT, 4}, {GLFW.GLFW_KEY_UP, 4},
         {GLFW.GLFW_KEY_DOWN, 4}, {GLFW.GLFW_KEY_RIGHT, 4}}};

   public KeyboardMapScreen(class_437 parent) {
      super(class_2561.method_43470("Keyboard"));
      this.parent = parent;
   }

   private void layout() {
      int sw = this.sw(), sh = this.sh();   // menu px (own UI scale)
      float units = 0;   // the widest row decides the key unit, so no row runs past the panel
      for (int[][] row : ROWS) {
         float sum = 0;
         for (int[] k : row) sum += k[1];
         units = Math.max(units, sum);
      }
      this.pw = com.turtmod.ui.kit.PanelSize.w(sw);
      this.ph = com.turtmod.ui.kit.PanelSize.h(sh);
      this.u = (this.pw - 24) / units;
      this.keyH = Math.max(12, Math.min(this.u * 4 - 2, (this.ph - 44 - 118) / ROWS.length - 3));
      this.px = (sw - this.pw) / 2f;
      this.py = Math.max(4, (sh - this.ph) / 2f);
   }

   private float panelTop() {
      return this.py + 42 + ROWS.length * (this.keyH + 3) + 4;
   }

   @Override
   protected void method_25426() {
      this.layout();
      String q = this.search == null ? "" : this.search.method_1882();
      float half = (this.pw - 24) / 2f;
      this.search = new net.minecraft.class_342(this.field_22793, Math.round(this.px + 12 + half + 12 + 4), Math.round(this.panelTop() + 4), Math.round(half - 20), 12, class_2561.method_43470("Search"));
      this.search.method_1858(false);
      this.search.method_47404(class_2561.method_43470("Search actions or a module"));
      this.search.method_1852(q);
      this.search.method_1863(t -> this.listScroll = 0);
      this.method_37063(this.search);
   }

   private java.util.List<TurtKeys.Entry> matches() {
      String q = this.search == null ? "" : this.search.method_1882().trim().toLowerCase(java.util.Locale.ROOT);
      java.util.List<TurtKeys.Entry> out = new java.util.ArrayList<>();
      for (TurtKeys.Entry e : TurtKeys.everything()) {
         if (q.isEmpty() || e.name().toLowerCase(java.util.Locale.ROOT).contains(q) || e.group.toLowerCase(java.util.Locale.ROOT).contains(q)) out.add(e);
      }
      return out;
   }

   private static String label(int code) {
      String n = GLFW.glfwGetKeyName(code, 0);
      if (n != null && !n.isBlank()) return n.toUpperCase(java.util.Locale.ROOT);
      return switch (code) {
         case GLFW.GLFW_KEY_ESCAPE -> "Esc";
         case GLFW.GLFW_KEY_BACKSPACE -> "Back";
         case GLFW.GLFW_KEY_TAB -> "Tab";
         case GLFW.GLFW_KEY_CAPS_LOCK -> "Caps";
         case GLFW.GLFW_KEY_ENTER -> "Enter";
         case GLFW.GLFW_KEY_LEFT_SHIFT, GLFW.GLFW_KEY_RIGHT_SHIFT -> "Shift";
         case GLFW.GLFW_KEY_LEFT_CONTROL, GLFW.GLFW_KEY_RIGHT_CONTROL -> "Ctrl";
         case GLFW.GLFW_KEY_LEFT_ALT, GLFW.GLFW_KEY_RIGHT_ALT -> "Alt";
         case GLFW.GLFW_KEY_LEFT_SUPER -> "Win";
         case GLFW.GLFW_KEY_SPACE -> "Space";
         case GLFW.GLFW_KEY_LEFT -> "←";
         case GLFW.GLFW_KEY_RIGHT -> "→";
         case GLFW.GLFW_KEY_UP -> "↑";
         case GLFW.GLFW_KEY_DOWN -> "↓";
         default -> code >= GLFW.GLFW_KEY_F1 && code <= GLFW.GLFW_KEY_F12 ? "F" + (code - GLFW.GLFW_KEY_F1 + 1) : "?";
      };
   }

   @Override
   protected void renderScaled(class_332 ctx, int mx, int my, float delta) {
      com.turtmod.ui.shell.ShellTheme.refresh();   // kit theme colours
      class_327 f = this.field_22793;
      this.layout();
      float pw = this.pw, u = this.u, keyH = this.keyH, ph = this.ph, px = this.px, py = this.py;
      this.keyHits.clear();
      java.util.List<TurtKeys.Entry> found = this.matches();
      boolean filtering = this.search != null && !this.search.method_1882().isBlank();
      java.util.Set<Integer> used = new java.util.HashSet<>();
      for (TurtKeys.Entry e : found) if (e.get().bound() && !e.get().mouse()) used.add(e.get().code());
      Paint.shadow(ctx, px, py, pw, ph, 10, 10, 0xFF000000);
      com.turtmod.ui.kit.PixelBox.round(ctx, px, py, pw, ph, 10, TurtMenuScreen.PANEL);
      Paint.uiText(ctx, f, "Keyboard", px + 12, py + 11, TurtMenuScreen.TEXT);
      Paint.uiTextScaled(ctx, f, "Esc to go back", px + pw - 12 - Paint.uiWidth(f, "Esc to go back") * Paint.eff(0.7f), py + 12, 0.7f, TurtMenuScreen.FAINT);
      float lx = px + 12, ly = py + 26;   // legend
      for (Object[] lg : new Object[][]{{TurtMenuScreen.ACCENT, "TurtMod"}, {0xFF4F9DFF, "Vanilla"}, {0xFFE5574D, "More than one"}}) {
         com.turtmod.ui.kit.PixelBox.round(ctx, lx, ly + 1, 7, 7, 2, (Integer) lg[0]);
         Paint.uiTextScaled(ctx, f, (String) lg[1], lx + 10, ly + 1.5f, 0.7f, TurtMenuScreen.MUTED);
         lx += 10 + Paint.uiWidth(f, (String) lg[1]) * Paint.eff(0.7f) + 12;
      }
      List<Object[]> hover = null;
      String hoverKey = null;
      float y = py + 42;
      for (int[][] row : ROWS) {
         float x = px + 12;
         for (int[] k : row) {
            float w = k[1] * u - 2;
            if (k[0] != 0) {
               List<Object[]> on = this.index.onKey(k[0]);
               boolean turt = false, van = false;
               for (Object[] o : on) { if ((Boolean) o[1]) turt = true; else van = true; }
               int fill = on.size() > 1 ? TurtMenuScreen.DANGER : turt ? TurtMenuScreen.ACCENT : van ? 0xFF4F9DFF : TurtMenuScreen.SURFACE;
               boolean hov = mx >= x && mx < x + w && my >= y && my < y + keyH;
               if (filtering && !used.contains(k[0])) fill = Paint.mix(fill, TurtMenuScreen.PANEL, 0.75f);
               // a key cap: pressable face with the bottom bevel (pressed while selected)
               if (k[0] == this.selKey) com.turtmod.ui.kit.PixelBox.shape(ctx, x - 1, y - 1, w + 2, keyH + 2, 2, TurtMenuScreen.TEXT);
               com.turtmod.ui.kit.Kit.State kst = k[0] == this.selKey ? com.turtmod.ui.kit.Kit.State.PRESSED : hov ? com.turtmod.ui.kit.Kit.State.HOVER : com.turtmod.ui.kit.Kit.State.NORMAL;
               float fy = com.turtmod.ui.kit.PixelBox.pressable(ctx, x, y, w, keyH, fill, fill == TurtMenuScreen.SURFACE ? TurtMenuScreen.LINE : 0, kst);
               this.keyHits.add(new float[]{x, y, w, keyH, k[0]});
               String lab = label(k[0]);
               float k2 = Math.min(0.8f, (w - 4) / Math.max(1, Paint.uiWidth(f, lab)));
               int tc = on.isEmpty() ? TurtMenuScreen.MUTED : (fill == TurtMenuScreen.ACCENT ? TurtMenuScreen.ACCENT_INK : 0xFFFFFFFF);
               Paint.uiTextScaled(ctx, f, lab, x + w / 2f - Paint.uiWidth(f, lab) * k2 / 2f, fy + (keyH - 2) / 2f - 3.5f * k2, k2, tc);
               if (hov) { hover = on; hoverKey = lab; }
            }
            x += k[1] * u;
         }
         y += keyH + 3;
      }
      // bottom: left = the clicked (or hovered) key, right = every action, click one to put it on the key
      float top = this.panelTop(), half = (pw - 24) / 2f, bot = py + ph - 10;
      float lx0 = px + 12, rx0 = px + 12 + half + 12;
      com.turtmod.ui.kit.PixelBox.round(ctx, lx0, top, half, bot - top, 8, TurtMenuScreen.SURFACE);
      com.turtmod.ui.kit.PixelBox.round(ctx, rx0, top, half - 12, bot - top, 8, TurtMenuScreen.SURFACE);
      com.turtmod.ui.kit.PixelBox.round(ctx, rx0 + 2, top + 2, half - 16, 16, 5, TurtMenuScreen.SURFACE_2);
      this.xHits.clear();
      this.xEntries.clear();
      float iy = top + 7;
      if (this.selKey >= 0) {
         Paint.uiText(ctx, f, "Key " + this.selLabel, lx0 + 8, iy, TurtMenuScreen.TEXT);
         iy += 13;
         java.util.List<Object[]> on = this.index.onKey(this.selKey);
         if (on.isEmpty()) Paint.uiTextScaled(ctx, f, "Nothing on this key. Pick an action on the right.", lx0 + 8, iy, 0.75f, TurtMenuScreen.FAINT);
         for (TurtKeys.Entry e : TurtKeys.everything()) {
            if (iy > bot - 12) break;
            TurtKeys.Combo c = e.get();
            if (!c.bound() || c.mouse() || c.code() != this.selKey) continue;
            String t = Paint.uiFit(f, (c.mods() != 0 ? c.label() + "  " : "") + e.name(), (half - 30) / 0.8f, 1f);
            Paint.uiTextScaled(ctx, f, t, lx0 + 8, iy + 1, 0.8f, TurtMenuScreen.TEXT);
            float xx = lx0 + half - 18;
            boolean xh = mx >= xx && mx < xx + 12 && my >= iy - 1 && my < iy + 10;
            com.turtmod.ui.kit.PixelBox.round(ctx, xx, iy - 1, 12, 11, 3, xh ? TurtMenuScreen.DANGER : TurtMenuScreen.SURFACE_2);
            com.turtmod.ui.shell.ShellIcons.draw(ctx, com.turtmod.ui.shell.ShellIcons.CLOSE, (xx + 3.5f) - 1, (iy + 1) - 0.5f, 7, 0xFFFFFFFF);
            this.xHits.add(new float[]{xx, iy - 1, 12, 11});
            this.xEntries.add(e);
            iy += 12;
         }
      } else if (hover != null) {
         Paint.uiText(ctx, f, "Key " + hoverKey, lx0 + 8, iy, TurtMenuScreen.TEXT);
         iy += 13;
         if (hover.isEmpty()) Paint.uiTextScaled(ctx, f, "Free", lx0 + 8, iy, 0.8f, TurtMenuScreen.MUTED);
         for (Object[] o : hover) {
            if (iy > bot - 12) break;
            Paint.uiTextScaled(ctx, f, Paint.uiFit(f, (String) o[0], (half - 16) / Paint.eff(0.8f), 1f), lx0 + 8, iy, 0.8f, TurtMenuScreen.TEXT);
            iy += 11;
         }
      } else {
         Paint.uiTextScaled(ctx, f, "Click a key to change what's on it.", lx0 + 8, iy, 0.8f, TurtMenuScreen.MUTED);
         Paint.uiTextScaled(ctx, f, Paint.uiFit(f, "Type a module name on the right to see only its keys.", half - 16, 0.75f), lx0 + 8, iy + 12, 0.75f, TurtMenuScreen.FAINT);
      }
      // action list
      this.rowHits.clear();
      this.rowEntries.clear();
      float ly0 = top + 22, rowH = 12;
      int maxRows = Math.max(1, (int) ((bot - 4 - ly0) / rowH));
      int start = Math.max(0, Math.min((int) this.listScroll, Math.max(0, found.size() - maxRows)));
      this.listScroll = start;
      for (int i = start; i < found.size() && i < start + maxRows; i++) {
         TurtKeys.Entry e = found.get(i);
         float ry = ly0 + (i - start) * rowH;
         boolean rh = mx >= rx0 + 2 && mx < rx0 + half - 14 && my >= ry && my < ry + rowH;
         if (rh) com.turtmod.ui.kit.PixelBox.round(ctx, rx0 + 2, ry, half - 16, rowH, 3, TurtMenuScreen.ROW_HOVER);
         String key = e.get().bound() ? e.get().label() : "-";
         float kw = Math.min(70, Paint.uiWidth(f, key) * Paint.eff(0.7f));
         Paint.uiTextScaled(ctx, f, Paint.uiFit(f, e.name(), (half - 30 - kw) / Paint.eff(0.75f), 1f), rx0 + 6, ry + 2.5f, 0.75f, TurtMenuScreen.TEXT);
         Paint.uiTextScaled(ctx, f, Paint.uiFit(f, key, 70 / Paint.eff(0.7f), 1f), rx0 + half - 18 - kw, ry + 3, 0.7f, TurtMenuScreen.FAINT);
         this.rowHits.add(new float[]{rx0 + 2, ry, half - 16, rowH});
         this.rowEntries.add(e);
      }
      if (found.isEmpty()) Paint.uiTextScaled(ctx, f, "No actions match.", rx0 + 6, ly0 + 2, 0.75f, TurtMenuScreen.FAINT);
      super.renderScaled(ctx, mx, my, delta);
   }

   @Override
   public boolean method_25404(class_11908 input) {
      if (input.comp_4795() == 256) {
         this.method_25419();
         return true;
      }
      return super.method_25404(input);
   }

   @Override
   protected boolean clickScaled(class_11909 click, boolean doubled) {
      double mx = click.comp_4798(), my = click.comp_4799();
      for (float[] k : this.keyHits) {
         if (mx >= k[0] && mx < k[0] + k[2] && my >= k[1] && my < k[1] + k[3]) {
            int code = (int) k[4];
            this.selKey = this.selKey == code ? -1 : code;
            this.selLabel = label(code);
            com.turtmod.ui.TurtSounds.click();
            return true;
         }
      }
      for (int i = 0; i < this.xHits.size(); i++) {
         float[] h = this.xHits.get(i);
         if (mx >= h[0] && mx < h[0] + h[2] && my >= h[1] && my < h[1] + h[3]) {
            this.xEntries.get(i).set(TurtKeys.Combo.NONE);
            this.index = new TurtKeys.ComboIndex();
            return true;
         }
      }
      for (int i = 0; i < this.rowHits.size(); i++) {
         float[] h = this.rowHits.get(i);
         if (mx >= h[0] && mx < h[0] + h[2] && my >= h[1] && my < h[1] + h[3]) {
            if (this.selKey < 0) return true;   // pick a key first
            this.rowEntries.get(i).set(new TurtKeys.Combo(this.selKey, false, 0));
            this.index = new TurtKeys.ComboIndex();
            com.turtmod.ui.TurtSounds.click();
            return true;
         }
      }
      return super.clickScaled(click, doubled);
   }

   @Override
   protected boolean scrollScaled(double mx, double my, double h, double v) {
      this.listScroll = Math.max(0, this.listScroll - (float) Math.signum(v) * 3);
      return true;
   }

   @Override
   public void method_25419() {
      this.field_22787.method_1507(this.parent);
   }
}
