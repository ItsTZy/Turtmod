package com.turtmod.ui;

import com.turtmod.TurtModClient;
import com.turtmod.config.ConfigManager;
import com.turtmod.ui.config.model.ConfigColor;
import com.turtmod.ui.menu.Paint;
import com.turtmod.ui.menu.TurtMenuScreen;
import java.awt.Color;
import java.util.List;
import java.util.function.IntConsumer;
import net.minecraft.class_310;
import net.minecraft.class_327;
import net.minecraft.class_332;

/**
 * TurtMod colour picker (menu style). One calm panel: saturation/brightness square with a ring cursor, hue and
 * alpha sliders with round knobs, a big new-vs-original preview (click the original to go back), Hex + RGB/HSB
 * fields, copy/paste hex, preset + saved swatches, and Cancel / Done. Every change is applied live.
 * The host converts mouse coords to its logical space and forwards events; the panel centres itself.
 */
public final class TurtColorPicker {
   private float h, s, b;   // 0..1
   private int a;           // 0..255
   private final int originalArgb;
   private final String title;
   private final boolean allowAlpha;
   private final IntConsumer onChange;
   private final Runnable onDone;
   private boolean hsbMode;
   private long openedAt = System.currentTimeMillis();
   private String toast;
   private long toastAt;

   // ── gradient (round 9): for options that support it, the picker can switch between one colour and a
   // gradient of 2-5 stops; the stop you click is the one the picker edits. Saved to config.gradients[key].
   private String gradientKey;
   private int[] stops;      // null = solid colour
   private int active;
   private int gradX, gradY, gradW;
   private final int[] stopX = new int[5];

   /** A picker that can also make gradients (stored under {@code gradientKey} in the config). */
   public TurtColorPicker(int argb, String title, boolean allowAlpha, IntConsumer onChange, Runnable onDone, String gradientKey) {
      this(argb, title, allowAlpha, onChange, onDone);
      this.gradientKey = gradientKey;
      if (gradientKey != null) {
         com.turtmod.config.TurtModConfig.GradientDef d = TurtModClient.getConfig().gradients.get(gradientKey);
         if (d != null && d.isGradient()) {
            this.stops = java.util.Arrays.copyOf(d.stops, Math.min(5, d.stops.length));
            this.active = 0;
            this.loadStop();
         }
      }
   }

   private void loadStop() {
      int c = this.stops[this.active];
      float[] hsb = Color.RGBtoHSB((c >> 16) & 0xFF, (c >> 8) & 0xFF, c & 0xFF, null);
      this.h = hsb[0]; this.s = hsb[1]; this.b = hsb[2];
      this.a = this.allowAlpha ? ((c >>> 24) & 0xFF) : 255;
   }

   private void saveGradient() {
      var cfg = TurtModClient.getConfig();
      if (this.stops == null) cfg.gradients.remove(this.gradientKey);
      else cfg.gradients.put(this.gradientKey, new com.turtmod.config.TurtModConfig.GradientDef(this.stops.clone(), false, 1.0f));
      com.turtmod.config.ConfigManager.changed();
   }

   private int extraH() {
      return this.gradientKey != null ? 36 : 0;
   }

   public TurtColorPicker(int argb, String title, boolean allowAlpha, IntConsumer onChange, Runnable onDone) {
      this.originalArgb = argb;
      this.title = title;
      this.allowAlpha = allowAlpha;
      this.onChange = onChange;
      this.onDone = onDone;
      float[] hsb = Color.RGBtoHSB((argb >> 16) & 0xFF, (argb >> 8) & 0xFF, argb & 0xFF, null);
      this.h = hsb[0]; this.s = hsb[1]; this.b = hsb[2];
      this.a = allowAlpha ? ((argb >>> 24) & 0xFF) : 255;
   }

   public int argb() {
      return (this.a << 24) | (ConfigColor.HSBtoRGB(this.h, this.s, this.b) & 0xFFFFFF);
   }

   private void changed() {
      if (this.stops != null) {   // editing one stop of a gradient
         this.stops[this.active] = argb();
         this.saveGradient();
         if (this.onChange != null) this.onChange.accept(this.stops[0]);
         return;
      }
      if (this.onChange != null) this.onChange.accept(argb());
   }

   // ── layout (recomputed every frame) ──
   private int panelX, panelY, panelW, panelH;
   private int svX, svY, svW, svH;
   private int hueX, hueY, hueW, hueH;
   private int alphaX, alphaY, alphaW, alphaH;
   private int prevX, prevY, prevW, prevH;
   private int recentY, presetY, savedY, sw = 14, sgap = 4, swX0;
   private int savedAddX;
   private int dragMode = 0;   // 1 SV, 2 hue, 3 alpha
   private final int[] bx = new int[10], by = new int[10], bw = new int[10];   // buttons: 0 done 1 cancel 2 copy 3 paste 4 rgb 5 hsb
   private int btnH = 15;

   private static final int F_HEX = 0, F_1 = 1, F_2 = 2, F_3 = 3, F_A = 4;
   private final int[] fx = new int[5], fy = new int[5], fw = new int[5], fh = new int[5];
   private int editingField = -1;
   private String buf = "";

   private static final int[] PRESETS = {
      0xFFFFFF, 0xA0A7B2, 0x1A1E25, 0xE5574D, 0xFF9B42, 0xFFD54A,
      0x7CC35A, 0x3FD1B8, 0x4F9DFF, 0x8E6BFF, 0xE36BD0, 0xFF6B8B
   };

   // fit-to-screen: the panel shrinks on small windows; input is mapped back into panel space
   private float fit = 1f, fitCx, fitCy;

   private double lx(double mx) { return (mx - this.fitCx) / this.fit + this.fitCx; }
   private double ly(double my) { return (my - this.fitCy) / this.fit + this.fitCy; }

   public void render(class_332 ctx, class_327 font, int screenW, int screenH, int mx, int my) {
      float open = Math.min(1f, (System.currentTimeMillis() - this.openedAt) / 140f);
      ctx.method_25294(-4000, -4000, screenW + 4000, screenH + 4000, Paint.alpha(0x99000000, 1f - (1f - open) * (1f - open)));
      int fullH = (this.allowAlpha ? 314 : 296) + this.extraH();
      this.fit = Math.min(1f, Math.min((screenH - 8) / (float) fullH, (screenW - 8) / 336f));
      this.fitCx = screenW / 2f;
      this.fitCy = screenH / 2f;
      ctx.method_51448().pushMatrix();
      ctx.method_51448().translate(this.fitCx, this.fitCy);
      ctx.method_51448().scale(this.fit, this.fit);
      ctx.method_51448().translate(-this.fitCx, -this.fitCy);
      this.renderInner(ctx, font, screenW, screenH, (int) Math.round(lx(mx)), (int) Math.round(ly(my)));
      ctx.method_51448().popMatrix();
   }

   private void renderInner(class_332 ctx, class_327 font, int screenW, int screenH, int mx, int my) {
      float open = Math.min(1f, (System.currentTimeMillis() - this.openedAt) / 140f);
      float ease = 1f - (1f - open) * (1f - open);
      this.panelW = 336;
      this.panelH = (this.allowAlpha ? 314 : 296) + this.extraH();
      this.panelX = (screenW - this.panelW) / 2;
      this.panelY = Math.round((screenH - this.panelH) / 2f + (1f - ease) * 6f);
      Paint.shadow(ctx, panelX, panelY, panelW, panelH, 10, 10, 0xFF000000);
      com.turtmod.ui.kit.PixelBox.round(ctx, panelX, panelY, panelW, panelH, 10, 0xFC121519);

      int argb = argb();
      int rgb = argb & 0xFFFFFF;

      // header: swatch chip · title
      com.turtmod.ui.kit.PixelBox.round(ctx, panelX + 10, panelY + 8, 14, 14, 4, 0xFF000000 | rgb);
      Paint.uiText(ctx, font, Paint.uiFit(font, this.title, panelW - 60, 1f), panelX + 30, panelY + 11, TurtMenuScreen.TEXT);
      Paint.rect(ctx, panelX, panelY + 29, panelW, 1, TurtMenuScreen.LINE);

      // SV square
      this.svX = panelX + 12;
      this.svY = panelY + 38;
      this.svW = 170;
      this.svH = 118;
      int hueRgb = ConfigColor.HSBtoRGB(this.h, 1f, 1f);
      TurtUIUtils.drawHorizontalGradient(ctx, svX, svY, svW, svH, Color.WHITE, new Color(hueRgb));
      TurtUIUtils.drawGradientRectangle(ctx, svX, svY, svW, svH, new Color(0, 0, 0, 0), new Color(0, 0, 0, 255));
      this.corners(ctx, svX, svY, svW, svH);
      float cx = svX + this.s * svW, cy = svY + (1f - this.b) * svH;
      com.turtmod.ui.kit.PixelBox.round(ctx, cx - 6, cy - 6, 12, 12, 6, 0x66000000);
      com.turtmod.ui.kit.PixelBox.round(ctx, cx - 5, cy - 5, 10, 10, 5, 0xFFFFFFFF);
      com.turtmod.ui.kit.PixelBox.round(ctx, cx - 3.5f, cy - 3.5f, 7, 7, 3.5f, 0xFF000000 | rgb);

      // hue slider
      this.hueX = svX;
      this.hueW = svW;
      this.hueY = svY + svH + 12;
      this.hueH = 8;
      for (int i = 0; i < hueW; i++) {
         ctx.method_25294(hueX + i, hueY, hueX + i + 1, hueY + hueH, 0xFF000000 | ConfigColor.HSBtoRGB((float) i / hueW, 1f, 1f));
      }
      this.corners(ctx, hueX, hueY, hueW, hueH);
      this.knob(ctx, hueX + this.h * hueW, hueY + hueH / 2f, 0xFF000000 | hueRgb);

      // alpha slider
      if (this.allowAlpha) {
         this.alphaX = svX;
         this.alphaW = svW;
         this.alphaY = hueY + hueH + 12;
         this.alphaH = 8;
         drawChecker(ctx, alphaX, alphaY, alphaW, alphaH);
         TurtUIUtils.drawHorizontalGradient(ctx, alphaX, alphaY, alphaW, alphaH, new Color(rgb & 0xFFFFFF, true), new Color(0xFF000000 | rgb, true));
         this.corners(ctx, alphaX, alphaY, alphaW, alphaH);
         this.knob(ctx, alphaX + this.a / 255f * alphaW, alphaY + alphaH / 2f, argb);
      } else {
         this.alphaY = hueY;
         this.alphaH = hueH;
      }

      // right column
      int colX = svX + svW + 12, colW = panelX + panelW - 12 - colX;
      this.prevX = colX;
      this.prevY = svY;
      this.prevW = colW;
      this.prevH = 34;
      drawChecker(ctx, prevX, prevY, prevW, prevH);
      ctx.method_25294(prevX, prevY, prevX + prevW * 2 / 3, prevY + prevH, argb);
      ctx.method_25294(prevX + prevW * 2 / 3, prevY, prevX + prevW, prevY + prevH, this.originalArgb);
      this.corners(ctx, prevX, prevY, prevW, prevH);
      boolean revertHov = in(mx, my, prevX + prevW * 2 / 3, prevY, prevW - prevW * 2 / 3, prevH);
      Paint.uiTextScaled(ctx, font, "new", prevX + 4, prevY + prevH + 3, 0.75f, TurtMenuScreen.FAINT);
      Paint.uiTextScaled(ctx, font, revertHov ? "undo" : "was", prevX + prevW * 2 / 3 + 3, prevY + prevH + 3, 0.75f, revertHov ? TurtMenuScreen.ACCENT : TurtMenuScreen.FAINT);

      int y = prevY + prevH + 14;
      int fH = 15;
      String hex = String.format(this.allowAlpha ? "%08X" : "%06X", this.allowAlpha ? argb : rgb);
      this.field(ctx, font, F_HEX, colX, y, colW, fH, "#", hex);
      y += fH + 6;
      // RGB / HSB switch
      int half = (colW - 2) / 2;
      this.button(ctx, font, mx, my, 4, colX, y, half, "RGB", !this.hsbMode ? TurtMenuScreen.ACCENT : TurtMenuScreen.SURFACE, !this.hsbMode ? TurtMenuScreen.ACCENT_INK : TurtMenuScreen.MUTED);
      this.button(ctx, font, mx, my, 5, colX + half + 2, y, colW - half - 2, "HSB", this.hsbMode ? TurtMenuScreen.ACCENT : TurtMenuScreen.SURFACE, this.hsbMode ? TurtMenuScreen.ACCENT_INK : TurtMenuScreen.MUTED);
      y += btnH + 5;
      int third = (colW - 6) / 3;
      if (this.hsbMode) {
         this.field(ctx, font, F_1, colX, y, third, fH, "", String.valueOf(Math.round(this.h * 360f)));
         this.field(ctx, font, F_2, colX + third + 3, y, third, fH, "", String.valueOf(Math.round(this.s * 100f)));
         this.field(ctx, font, F_3, colX + (third + 3) * 2, y, third, fH, "", String.valueOf(Math.round(this.b * 100f)));
      } else {
         this.field(ctx, font, F_1, colX, y, third, fH, "", String.valueOf((rgb >> 16) & 0xFF));
         this.field(ctx, font, F_2, colX + third + 3, y, third, fH, "", String.valueOf((rgb >> 8) & 0xFF));
         this.field(ctx, font, F_3, colX + (third + 3) * 2, y, third, fH, "", String.valueOf(rgb & 0xFF));
      }
      String[] lab = this.hsbMode ? new String[]{"H°", "S%", "B%"} : new String[]{"R", "G", "B"};
      for (int i = 0; i < 3; i++) {
         Paint.uiTextScaled(ctx, font, lab[i], colX + i * (third + 3) + 2, y + fH + 2, 0.75f, TurtMenuScreen.FAINT);
      }
      y += fH + 12;
      if (this.allowAlpha) {
         this.field(ctx, font, F_A, colX, y, third, fH, "", String.valueOf(Math.round(this.a / 255f * 100f)));
         Paint.uiTextScaled(ctx, font, "opacity %", colX + third + 5, y + 5, 0.75f, TurtMenuScreen.FAINT);
         y += fH + 6;
      } else {
         this.fw[F_A] = 0;
      }
      this.button(ctx, font, mx, my, 2, colX, y, half, "Copy", TurtMenuScreen.SURFACE, TurtMenuScreen.TEXT);
      this.button(ctx, font, mx, my, 3, colX + half + 2, y, colW - half - 2, "Paste", TurtMenuScreen.SURFACE, TurtMenuScreen.TEXT);

      // swatches (full width)
      this.swX0 = panelX + 12;
      this.recentY = (this.allowAlpha ? alphaY + alphaH : hueY + hueH) + 18;
      List<Integer> recent = TurtModClient.getConfig().recentPickerColors;
      Paint.uiTextScaled(ctx, font, "Recent", swX0, recentY - 8, 0.75f, TurtMenuScreen.FAINT);
      if (recent.isEmpty()) {
         Paint.uiTextScaled(ctx, font, "colors you pick show up here", swX0 + 30, recentY - 8, 0.75f, TurtMenuScreen.FAINT);
      }
      for (int i = 0; i < recent.size() && i < 12; i++) {
         this.swatch(ctx, mx, my, swX0 + i * (sw + sgap), recentY, recent.get(i), recent.get(i) == argb);
      }
      this.presetY = recentY + sw + 14;
      Paint.uiTextScaled(ctx, font, "Presets", swX0, presetY - 8, 0.75f, TurtMenuScreen.FAINT);
      for (int i = 0; i < PRESETS.length; i++) {
         int px = swX0 + i * (sw + sgap);
         this.swatch(ctx, mx, my, px, presetY, 0xFF000000 | PRESETS[i], (rgb == PRESETS[i]));
      }
      List<Integer> saved = TurtModClient.getConfig().savedPickerColors;
      this.savedY = presetY + sw + 14;
      Paint.uiTextScaled(ctx, font, "Saved  ·  right-click to remove", swX0, savedY - 8, 0.75f, TurtMenuScreen.FAINT);
      int si = 0;
      for (; si < saved.size() && si < 12; si++) {
         int px = swX0 + si * (sw + sgap);
         this.swatch(ctx, mx, my, px, savedY, saved.get(si), saved.get(si) == argb);
      }
      this.savedAddX = swX0 + si * (sw + sgap);
      if (si < 12) {
         boolean ah = in(mx, my, savedAddX, savedY, sw, sw);
         com.turtmod.ui.kit.PixelBox.round(ctx, savedAddX, savedY, sw, sw, 4, ah ? TurtMenuScreen.SURFACE_2 : TurtMenuScreen.SURFACE);
         Paint.uiText(ctx, font, "+", savedAddX + 4, savedY + 3, TurtMenuScreen.ACCENT);
      }

      // gradient row: Solid | Gradient, the gradient bar with its stops (click one to edit it), + / -
      if (this.gradientKey != null) {
         int gy = savedY + sw + 12;
         Paint.rect(ctx, panelX, gy - 5, panelW, 1, TurtMenuScreen.LINE);
         boolean grad = this.stops != null;
         this.button(ctx, font, mx, my, 6, swX0, gy + 2, 40, "Solid", !grad ? TurtMenuScreen.ACCENT : TurtMenuScreen.SURFACE, !grad ? TurtMenuScreen.ACCENT_INK : TurtMenuScreen.MUTED);
         this.button(ctx, font, mx, my, 7, swX0 + 42, gy + 2, 56, "Gradient", grad ? TurtMenuScreen.ACCENT : TurtMenuScreen.SURFACE, grad ? TurtMenuScreen.ACCENT_INK : TurtMenuScreen.MUTED);
         if (grad) {
            this.gradX = swX0 + 106;
            this.gradW = panelX + panelW - 12 - 36 - this.gradX;
            this.gradY = gy + 2;
            for (int i = 0; i < this.gradW; i++) {   // the gradient itself
               float t = i / (float) Math.max(1, this.gradW - 1);
               ctx.method_25294(gradX + i, gradY, gradX + i + 1, gradY + 9, 0xFF000000 | (sample(t) & 0xFFFFFF));
            }
            this.corners(ctx, gradX, gradY, gradW, 9);
            for (int i = 0; i < this.stops.length; i++) {   // stop markers
               int sx = gradX + Math.round(i / (float) (this.stops.length - 1) * (gradW - 1));
               this.stopX[i] = sx;
               boolean act = i == this.active;
               com.turtmod.ui.kit.PixelBox.round(ctx, sx - 4, gradY + 10, 8, 8, 2, act ? 0xFFFFFFFF : 0x99FFFFFF);
               com.turtmod.ui.kit.PixelBox.round(ctx, sx - 3, gradY + 11, 6, 6, 1.5f, 0xFF000000 | (this.stops[i] & 0xFFFFFF));
            }
            this.button(ctx, font, mx, my, 8, panelX + panelW - 12 - 34, gy + 2, 16, "+", TurtMenuScreen.SURFACE, TurtMenuScreen.TEXT);
            this.button(ctx, font, mx, my, 9, panelX + panelW - 12 - 16, gy + 2, 16, "-", TurtMenuScreen.SURFACE, TurtMenuScreen.TEXT);
         } else {
            this.bw[8] = this.bw[9] = 0;
            Paint.uiTextScaled(ctx, font, "Gradient = 2 to 5 colours blended", swX0 + 106, gy + 6, 0.75f, TurtMenuScreen.FAINT);
         }
      }

      // footer
      int fy = panelY + panelH - 23;
      Paint.rect(ctx, panelX, fy - 6, panelW, 1, TurtMenuScreen.LINE);
      boolean showToast = this.toast != null && System.currentTimeMillis() - this.toastAt < 1600;
      Paint.uiText(ctx, font, showToast ? this.toast : "Arrows nudge · Enter = done", panelX + 12, fy + 4, showToast ? TurtMenuScreen.ACCENT : TurtMenuScreen.FAINT);
      int doneW = Paint.uiWidth(font, "Done") + 16, cancelW = Paint.uiWidth(font, "Cancel") + 16;
      this.button(ctx, font, mx, my, 0, panelX + panelW - 12 - doneW, fy, doneW, "Done", TurtMenuScreen.ACCENT, TurtMenuScreen.ACCENT_INK);
      this.button(ctx, font, mx, my, 1, panelX + panelW - 12 - doneW - 4 - cancelW, fy, cancelW, "Cancel", TurtMenuScreen.SURFACE, TurtMenuScreen.TEXT);
   }

   /** Colour at t (0..1) across the stops. */
   private int sample(float t) {
      if (this.stops.length == 1) return this.stops[0];
      float sc = t * (this.stops.length - 1);
      int i = Math.min(this.stops.length - 2, (int) Math.floor(sc));
      float f = sc - i;
      int a = this.stops[i], c = this.stops[i + 1];
      int r = Math.round(((a >> 16) & 255) + (((c >> 16) & 255) - ((a >> 16) & 255)) * f);
      int g = Math.round(((a >> 8) & 255) + (((c >> 8) & 255) - ((a >> 8) & 255)) * f);
      int bl = Math.round((a & 255) + ((c & 255) - (a & 255)) * f);
      return 0xFF000000 | (r << 16) | (g << 8) | bl;
   }

   private void corners(class_332 ctx, int x, int y, int w, int h) {
      // soft 1px frame so gradients sit cleanly on the panel
      Paint.rect(ctx, x, y, w, 1, 0x30FFFFFF);
      Paint.rect(ctx, x, y + h - 1, w, 1, 0x30000000);
      Paint.rect(ctx, x, y, 1, h, 0x20FFFFFF);
      Paint.rect(ctx, x + w - 1, y, 1, h, 0x20000000);
   }

   private void knob(class_332 ctx, float x, float y, int fill) {
      com.turtmod.ui.kit.PixelBox.round(ctx, x - 6, y - 6, 12, 12, 6, 0x66000000);
      com.turtmod.ui.kit.PixelBox.round(ctx, x - 5, y - 5, 10, 10, 5, 0xFFFFFFFF);
      com.turtmod.ui.kit.PixelBox.round(ctx, x - 3.5f, y - 3.5f, 7, 7, 3.5f, 0xFF000000 | (fill & 0xFFFFFF));
   }

   private void swatch(class_332 ctx, int mx, int my, int x, int y, int color, boolean current) {
      boolean hov = in(mx, my, x, y, sw, sw);
      if (current || hov) com.turtmod.ui.kit.PixelBox.round(ctx, x - 1.5f, y - 1.5f, sw + 3, sw + 3, 5, current ? TurtMenuScreen.ACCENT : 0x80FFFFFF);
      drawChecker(ctx, x, y, sw, sw);
      com.turtmod.ui.kit.PixelBox.round(ctx, x, y, sw, sw, 4, color);
   }

   private void button(class_332 ctx, class_327 font, int mx, int my, int id, int x, int y, int w, String label, int fill, int text) {
      this.bx[id] = x; this.by[id] = y; this.bw[id] = w;
      boolean hov = in(mx, my, x, y, w, btnH);
      com.turtmod.ui.kit.TurtButton.legacy(ctx, font, x, y, w, btnH, label, fill, mx, my, 1f);
   }

   private void field(class_332 ctx, class_327 font, int id, int x, int y, int w, int h, String prefix, String value) {
      this.fx[id] = x; this.fy[id] = y; this.fw[id] = w; this.fh[id] = h;
      boolean editing = this.editingField == id;
      com.turtmod.ui.kit.PixelBox.round(ctx, x, y, w, h, 4, editing ? Paint.mix(TurtMenuScreen.SURFACE, TurtMenuScreen.ACCENT, 0.2f) : TurtMenuScreen.SURFACE);
      int tx = x + 5;
      if (!prefix.isEmpty()) {
         Paint.uiText(ctx, font, prefix, tx, y + (h - 8) / 2f, TurtMenuScreen.FAINT);
         tx += Paint.uiWidth(font, prefix) + 2;
      }
      String shown = editing ? this.buf : value;
      Paint.uiText(ctx, font, shown, tx, y + (h - 8) / 2f, TurtMenuScreen.TEXT);
      if (editing && System.currentTimeMillis() / 500L % 2L == 0L) {
         int cx = tx + Paint.uiWidth(font, shown);
         ctx.method_25294(cx, y + 3, cx + 1, y + h - 3, TurtMenuScreen.ACCENT);
      }
   }

   private void flash(String msg) {
      this.toast = msg;
      this.toastAt = System.currentTimeMillis();
   }

   // ── input (host passes logical coords) ──
   public boolean mouseClicked(double rawX, double rawY, int button) {
      double mx = lx(rawX), my = ly(rawY);
      if (this.stops != null) {   // click a stop marker (or the bar) to edit that stop
         for (int i = 0; i < this.stops.length; i++) {
            if (in(mx, my, this.stopX[i] - 5, this.gradY - 1, 10, 21)) {
               this.active = i;
               this.loadStop();
               return true;
            }
         }
      }
      for (int id = 0; id < 10; id++) {
         if (this.bw[id] > 0 && in(mx, my, this.bx[id], this.by[id], this.bw[id], btnH)) {
            commitField();
            switch (id) {
               case 0 -> { this.remember(); if (this.onDone != null) this.onDone.run(); }
               case 1 -> { setArgb(this.originalArgb); if (this.onDone != null) this.onDone.run(); }
               case 2 -> {
                  class_310.method_1551().field_1774.method_1455("#" + String.format(this.allowAlpha ? "%08X" : "%06X", this.allowAlpha ? argb() : argb() & 0xFFFFFF));
                  flash("Copied");
               }
               case 3 -> {
                  String clip = class_310.method_1551().field_1774.method_1460();
                  if (clip != null && applyHex(clip.trim())) flash("Pasted"); else flash("No color in clipboard");
               }
               case 4 -> this.hsbMode = false;
               case 5 -> this.hsbMode = true;
               case 6 -> {   // back to one colour (the stop you're on)
                  if (this.stops != null) {
                     int keep = this.stops[this.active];
                     this.stops = null;
                     this.saveGradient();
                     setArgb(keep);
                  }
               }
               case 7 -> {   // start a gradient: this colour -> a lighter/shifted second colour
                  if (this.stops == null) {
                     int c = argb();
                     int second = (c & 0xFF000000) | (ConfigColor.HSBtoRGB((this.h + 0.12f) % 1f, Math.max(0.35f, this.s), Math.min(1f, this.b + 0.2f)) & 0xFFFFFF);
                     this.stops = new int[]{c, second};
                     this.active = 1;
                     this.loadStop();
                     this.saveGradient();
                     flash("Click a stop to change it");
                  }
               }
               case 8 -> {   // add a stop at the end
                  if (this.stops != null && this.stops.length < 5) {
                     this.stops = java.util.Arrays.copyOf(this.stops, this.stops.length + 1);
                     this.stops[this.stops.length - 1] = this.stops[this.stops.length - 2];
                     this.active = this.stops.length - 1;
                     this.loadStop();
                     this.saveGradient();
                  }
               }
               case 9 -> {   // remove the selected stop (at least 2 stay)
                  if (this.stops != null && this.stops.length > 2) {
                     int[] n = new int[this.stops.length - 1];
                     for (int i = 0, j = 0; i < this.stops.length; i++) if (i != this.active) n[j++] = this.stops[i];
                     this.stops = n;
                     this.active = Math.min(this.active, n.length - 1);
                     this.loadStop();
                     this.saveGradient();
                  }
               }
            }
            return true;
         }
      }
      for (int id = 0; id < 5; id++) {
         if (this.fw[id] <= 0) continue;
         if (in(mx, my, this.fx[id], this.fy[id], this.fw[id], this.fh[id])) { beginEdit(id); return true; }
      }
      commitField();
      if (in(mx, my, svX - 3, svY - 3, svW + 6, svH + 6)) { this.dragMode = 1; updateSV(mx, my); return true; }
      if (in(mx, my, hueX - 4, hueY - 5, hueW + 8, hueH + 10)) { this.dragMode = 2; updateHue(mx); return true; }
      if (this.allowAlpha && in(mx, my, alphaX - 4, alphaY - 5, alphaW + 8, alphaH + 10)) { this.dragMode = 3; updateAlpha(mx); return true; }
      if (in(mx, my, prevX + prevW * 2 / 3, prevY, prevW - prevW * 2 / 3, prevH)) { setArgb(this.originalArgb); flash("Back to the old color"); return true; }
      List<Integer> recent = TurtModClient.getConfig().recentPickerColors;
      for (int i = 0; i < recent.size() && i < 12; i++) {
         if (in(mx, my, swX0 + i * (sw + sgap), recentY, sw, sw)) { setArgb(recent.get(i)); return true; }
      }
      for (int i = 0; i < PRESETS.length; i++) {
         int px = swX0 + i * (sw + sgap);
         if (in(mx, my, px, presetY, sw, sw)) { setRgbKeepAlpha(PRESETS[i]); return true; }
      }
      List<Integer> saved = TurtModClient.getConfig().savedPickerColors;
      for (int i = 0; i < saved.size() && i < 12; i++) {
         int px = swX0 + i * (sw + sgap);
         if (in(mx, my, px, savedY, sw, sw)) {
            if (button == 1) { saved.remove(i); ConfigManager.save(TurtModClient.getConfig()); }
            else setArgb(saved.get(i));
            return true;
         }
      }
      if (saved.size() < 12 && in(mx, my, savedAddX, savedY, sw, sw)) {
         if (!saved.contains(argb())) saved.add(argb());
         ConfigManager.save(TurtModClient.getConfig());
         flash("Saved");
         return true;
      }
      return in(mx, my, panelX, panelY, panelW, panelH);
   }

   public boolean mouseDragged(double rawX, double rawY) {
      double mx = lx(rawX), my = ly(rawY);
      switch (this.dragMode) {
         case 1 -> { updateSV(mx, my); return true; }
         case 2 -> { updateHue(mx); return true; }
         case 3 -> { updateAlpha(mx); return true; }
         default -> { return false; }
      }
   }

   public void mouseReleased() { this.dragMode = 0; }

   public boolean isOutside(double mx, double my) {
      return !in(lx(mx), ly(my), panelX, panelY, panelW, panelH);
   }

   public boolean charTyped(char c) {
      if (this.editingField < 0) return false;
      boolean hexField = this.editingField == F_HEX;
      boolean ok = hexField ? (Character.digit(c, 16) >= 0 || c == '#') : (c >= '0' && c <= '9');
      if (ok && this.buf.length() < (hexField ? 9 : 3)) this.buf += c;
      return true;
   }

   /** @return true if handled; caller should treat Escape specially via {@link #isEditingField()}. */
   public boolean keyPressed(int key) {
      if (this.editingField < 0) {
         switch (key) {
            case 262 -> { this.s = clamp01(this.s + 0.02f); changed(); return true; }   // right: more saturated
            case 263 -> { this.s = clamp01(this.s - 0.02f); changed(); return true; }   // left
            case 265 -> { this.b = clamp01(this.b + 0.02f); changed(); return true; }   // up: brighter
            case 264 -> { this.b = clamp01(this.b - 0.02f); changed(); return true; }   // down
            case 266 -> { this.h = (this.h + 0.01f) % 1f; changed(); return true; }     // page up: hue
            case 267 -> { this.h = (this.h + 0.99f) % 1f; changed(); return true; }     // page down
            case 257, 335 -> { this.remember(); if (this.onDone != null) this.onDone.run(); return true; }
            default -> { return false; }
         }
      }
      if (key == 259) { if (!this.buf.isEmpty()) this.buf = this.buf.substring(0, this.buf.length() - 1); return true; }
      if (key == 257 || key == 335) { commitField(); return true; }
      if (key == 258) {   // Tab: next field
         int next = this.editingField + 1;
         if (next == F_A && !this.allowAlpha) next = F_HEX;
         if (next > F_A) next = F_HEX;
         beginEdit(next);
         return true;
      }
      if (key == 256) { this.editingField = -1; this.buf = ""; return true; }
      return true;
   }

   public boolean isEditingField() { return this.editingField >= 0; }

   /** Adds the current colour to Recent (newest first, no duplicates, max 12). Also called by hosts on close. */
   public void remember() {
      List<Integer> recent = TurtModClient.getConfig().recentPickerColors;
      int c = argb();
      if (c == this.originalArgb && recent.contains(c)) return;
      recent.remove((Integer) c);
      recent.add(0, c);
      while (recent.size() > 12) recent.remove(recent.size() - 1);
      ConfigManager.save(TurtModClient.getConfig());
   }

   private void beginEdit(int id) {
      commitField();
      this.editingField = id;
      this.buf = "";
   }

   private boolean applyHex(String txt) {
      String t = txt.replace("#", "").replace("0x", "").trim();
      if (!(t.length() == 6 || t.length() == 8) || !t.chars().allMatch(ch -> Character.digit(ch, 16) >= 0)) return false;
      long v = Long.parseLong(t, 16);
      if (t.length() == 6) setRgbKeepAlpha((int) (v & 0xFFFFFF)); else setArgb((int) v);
      return true;
   }

   private void commitField() {
      if (this.editingField < 0) return;
      int id = this.editingField;
      String txt = this.buf.replace("#", "").trim();
      this.editingField = -1;
      this.buf = "";
      if (txt.isEmpty()) return;
      try {
         int rgb = ConfigColor.HSBtoRGB(this.h, this.s, this.b) & 0xFFFFFF;
         int v = id == F_HEX ? 0 : Integer.parseInt(txt);
         switch (id) {
            case F_HEX -> {
               if (txt.length() <= 6) setRgbKeepAlpha((int) (Long.parseLong(txt, 16) & 0xFFFFFF));
               else setArgb((int) Long.parseLong(txt, 16));
            }
            case F_1 -> { if (this.hsbMode) { this.h = clamp(v, 0, 360) / 360f; changed(); } else setRgbKeepAlpha((clamp(v, 0, 255) << 16) | (rgb & 0x00FFFF)); }
            case F_2 -> { if (this.hsbMode) { this.s = clamp(v, 0, 100) / 100f; changed(); } else setRgbKeepAlpha((rgb & 0xFF00FF) | (clamp(v, 0, 255) << 8)); }
            case F_3 -> { if (this.hsbMode) { this.b = clamp(v, 0, 100) / 100f; changed(); } else setRgbKeepAlpha((rgb & 0xFFFF00) | clamp(v, 0, 255)); }
            case F_A -> { this.a = Math.round(clamp(v, 0, 100) / 100f * 255f); changed(); }
         }
      } catch (NumberFormatException ignored) {
      }
   }

   private void setArgb(int argb) {
      float[] hsb = Color.RGBtoHSB((argb >> 16) & 0xFF, (argb >> 8) & 0xFF, argb & 0xFF, null);
      this.h = hsb[0]; this.s = hsb[1]; this.b = hsb[2];
      if (this.allowAlpha) this.a = (argb >>> 24) & 0xFF;
      changed();
   }

   private void setRgbKeepAlpha(int rgb) {
      float[] hsb = Color.RGBtoHSB((rgb >> 16) & 0xFF, (rgb >> 8) & 0xFF, rgb & 0xFF, null);
      // keep the hue when picking a grey, so the square doesn't jump to red
      if (hsb[1] > 0.001f) this.h = hsb[0];
      this.s = hsb[1]; this.b = hsb[2];
      changed();
   }

   private void updateSV(double mx, double my) {
      this.s = clamp01((float) (mx - svX) / svW);
      this.b = 1f - clamp01((float) (my - svY) / svH);
      changed();
   }
   private void updateHue(double mx) { this.h = Math.min(0.999f, clamp01((float) (mx - hueX) / hueW)); changed(); }
   private void updateAlpha(double mx) { this.a = Math.round(clamp01((float) (mx - alphaX) / alphaW) * 255f); changed(); }

   private static int clamp(int v, int lo, int hi) { return Math.max(lo, Math.min(hi, v)); }
   private static float clamp01(float v) { return Math.max(0f, Math.min(1f, v)); }
   private static boolean in(double mx, double my, int x, int y, int w, int h) { return mx >= x && mx < x + w && my >= y && my < y + h; }

   private static void drawChecker(class_332 ctx, int x, int y, int w, int h) {
      int cell = 4;
      for (int yy = 0; yy < h; yy += cell) {
         for (int xx = 0; xx < w; xx += cell) {
            boolean dark = ((xx / cell) + (yy / cell)) % 2 == 0;
            ctx.method_25294(x + xx, y + yy, Math.min(x + xx + cell, x + w), Math.min(y + yy + cell, y + h), dark ? 0xFF3A3F48 : 0xFF5A606B);
         }
      }
   }
}
