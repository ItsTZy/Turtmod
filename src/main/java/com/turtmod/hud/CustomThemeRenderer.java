package com.turtmod.hud;

import com.turtmod.config.TurtModConfig;
import com.turtmod.ui.TurtUIUtils;
import net.minecraft.class_2561;
import net.minecraft.class_2583;
import net.minecraft.class_327;
import net.minecraft.class_332;
import net.minecraft.class_5250;

public final class CustomThemeRenderer {
   private CustomThemeRenderer() {
   }

   /** ARGB int → awt Colour, so the shared {@link TurtUIUtils} rounded drawing helpers can be used. */
   private static java.awt.Color col(int argb) {
      return new java.awt.Color(argb, true);
   }

   /** The theme's corner radius, clamped so it can never exceed the box it's rounding. */
   private static int radiusFor(TurtModConfig config, int w, int h) {
      int r = Math.max(0, Math.min(8, config.theme.hudRoundness));
      return Math.max(0, Math.min(r, Math.min(w, h) / 2 - 1));
   }

   /**
    * The shared HUD panel (round 10 rewrite, layout idea from OneConfig's BasicHud: fill first, then an optional
    * border drawn OUTSIDE the box so it never eats the content). Corners are anti-aliased and drawn at real screen
    * pixels (not GUI pixels), so they stay smooth at every GUI scale / HUD size. Geometry (x/y/w/h) is unchanged
    * so HUD-editor hitboxes stay aligned.
    */
   public static void renderThemedBox(class_332 context, int x, int y, int w, int h, TurtModConfig config) {
      if (isTransparentTextMode(config) || w <= 0 || h <= 0) {
         return;
      }
      int bg = getBackground(config);
      TurtModConfig.GradientDef bgGrad = config.gradients.get(com.turtmod.config.GradientKeys.HUD_BG);
      boolean bgIsGrad = bgGrad != null && bgGrad.isGradient();
      int bgAlpha = bgIsGrad ? getEffectiveBackgroundAlpha(config) : bg >>> 24;
      boolean edge = config.theme.hudEdge;
      if (bgAlpha == 0 && !edge) {
         return;
      }
      float s = pixelScale(context);
      float r = Math.max(0, Math.min(8, config.theme.hudRoundness));
      r = Math.min(r, Math.min(w, h) / 2f);
      // Body = one plain GUI-space rect (the same kind of draw as before, so what the HUD draws on top stays on
      // top); only the rounded top/bottom bands and the edge are drawn at real screen pixels.
      int rg = (int) Math.ceil(r);
      boolean body = h - 2 * rg > 0;
      if (bgAlpha > 0 && !bgIsGrad && body) {
         context.method_25294(x, y + rg, x + w, y + h - rg, bg);
      }
      context.method_51448().pushMatrix();
      context.method_51448().scale(1f / s, 1f / s);
      GuiBatch.begin();
      try {
         int X = Math.round(x * s), Y = Math.round(y * s), W = Math.round((x + w) * s) - X, H = Math.round((y + h) * s) - Y;
         float R = Math.min(r * s, Math.min(W, H) / 2f);
         if (bgAlpha > 0) {
            if (bgIsGrad) {
               for (int j = 0; j < H; j++) {
                  float b = inset(R, H, j + 0.5f);
                  span(context, X + b, X + W - b, Y + j, (bgAlpha << 24) | (bgGrad.colorAt(H > 1 ? (float) j / (H - 1) : 0f) & 0xFFFFFF));
               }
            } else {
               // device rows not covered by the body rect: [0, top) and [bottom, H)
               int top = body ? Math.round((y + rg) * s) - Y : H;
               int bottom = body ? Math.round((y + h - rg) * s) - Y : H;
               for (int j = 0; j < top && j < H; j++) {
                  float b = inset(R, H, j + 0.5f);
                  span(context, X + b, X + W - b, Y + j, bg);
               }
               for (int j = Math.max(bottom, top); j < H; j++) {
                  float b = inset(R, H, j + 0.5f);
                  span(context, X + b, X + W - b, Y + j, bg);
               }
            }
         }
         if (edge) {
            drawEdge(context, X, Y, W, H, R, s, config);
         }
      } finally {
         GuiBatch.end(context);
         context.method_51448().popMatrix();
      }
   }

   /**
    * Smooth rounded fill for every HUD part (keys, slots, cards): the middle is one plain GUI rect, only the
    * rounded top/bottom bands are drawn at real screen pixels with anti-aliased ends. Same look as the HUD boxes.
    */
   public static void smoothRound(class_332 context, float x, float y, float w, float h, float r, int color) {
      if (w <= 0 || h <= 0 || color >>> 24 == 0) return;
      r = Math.max(0, Math.min(r, Math.min(w, h) / 2f));
      if (r < 0.5f) {
         context.method_25294(Math.round(x), Math.round(y), Math.round(x + w), Math.round(y + h), color);
         return;
      }
      if (Math.min(w, h) < 24) {   // small parts (keys, slots, cells): crisp GUI-pixel corners, ~2 draws per corner row
         TurtUIUtils.drawRoundedRect(context, Math.round(x), Math.round(y), Math.round(w), Math.round(h), Math.round(r), color);
         return;
      }
      int rg = (int) Math.ceil(r);
      int ix = Math.round(x), iy = Math.round(y), iw = Math.round(x + w) - ix, ih = Math.round(y + h) - iy;
      boolean body = ih - 2 * rg > 0;
      if (body) context.method_25294(ix, iy + rg, ix + iw, iy + ih - rg, color);
      float s = pixelScale(context);
      context.method_51448().pushMatrix();
      context.method_51448().scale(1f / s, 1f / s);
      GuiBatch.begin();
      try {
         int X = Math.round(ix * s), Y = Math.round(iy * s), W = Math.round((ix + iw) * s) - X, H = Math.round((iy + ih) * s) - Y;
         float RR = Math.min(r * s, Math.min(W, H) / 2f);
         int top = body ? Math.round((iy + rg) * s) - Y : H;
         int bottom = body ? Math.round((iy + ih - rg) * s) - Y : H;
         for (int j = 0; j < top && j < H; j++) {
            float b = inset(RR, H, j + 0.5f);
            span(context, X + b, X + W - b, Y + j, color);
         }
         for (int j = Math.max(bottom, top); j < H; j++) {
            float b = inset(RR, H, j + 0.5f);
            span(context, X + b, X + W - b, Y + j, color);
         }
      } finally {
         GuiBatch.end(context);
         context.method_51448().popMatrix();
      }
   }

   /** Screen pixels per local unit: GUI scale times the current matrix scale (HUD size %, editor zoom...). */
   private static float pixelScale(class_332 context) {
      float gs = 1f;
      try {
         gs = (float) net.minecraft.class_310.method_1551().method_22683().method_4495();
      } catch (RuntimeException ignored) {
      }
      org.joml.Matrix3x2f m = context.method_51448();
      float ms = (float) Math.hypot(m.m00(), m.m01());
      return Math.max(1f, gs * (ms > 0.01f ? ms : 1f));
   }

   /** Horizontal inset of a rounded box's edge at row centre yc (box height H, radius R). */
   /** Corner insets per radius, worked out once (a handful of radii are ever used), so drawing does no sqrt. */
   private static final java.util.Map<Integer, float[]> INSET_TABLES = new java.util.HashMap<>();

   private static float lastR = Float.NaN;
   private static float[] lastTable;
   private static float lastR2 = Float.NaN;
   private static float[] lastTable2;

   private static float[] insetTable(float R) {
      if (R == lastR) return lastTable;   // round 12 (JFR): no boxed key + capturing lambda on every row
      if (R == lastR2) {   // the edge alternates inner/outer radius every row: keep both
         float[] t = lastTable2;
         lastTable2 = lastTable;
         lastR2 = lastR;
         lastTable = t;
         lastR = R;
         return t;
      }
      lastR2 = lastR;
      lastTable2 = lastTable;
      lastR = R;
      return lastTable = INSET_TABLES.computeIfAbsent(Float.floatToIntBits(R), k -> {
         float[] t = new float[(int) Math.ceil(R)];
         for (int i = 0; i < t.length; i++) {
            float d = R - (i + 0.5f);
            t[i] = d <= 0 ? 0 : R - (float) Math.sqrt(Math.max(0f, R * R - d * d));
         }
         return t;
      });
   }

   /** Horizontal inset of row centre yc (always row + 0.5) in a rounded box of height H, radius R. */
   private static float inset(float R, int H, float yc) {
      if (R <= 0) return 0;
      int j = (int) (yc - 0.5f);
      float[] t = insetTable(R);
      int k = j + 0.5f < R ? j : (j + 0.5f > H - R ? H - 1 - j : -1);
      return k >= 0 && k < t.length ? t[k] : 0;
   }

   /** One row from xa to xb with anti-aliased ends (partial pixels get partial alpha). */
   private static void span(class_332 c, float xa, float xb, int y, int argb) {
      if (xb <= xa) return;
      int a = argb >>> 24, rgb = argb & 0xFFFFFF;
      int fa = (int) Math.floor(xa), fb = (int) Math.floor(xb);
      if (fb == fa) {
         int al = Math.round(a * (xb - xa));
         if (al >= 8) GuiBatch.fill(c, fa, y, fa + 1, y + 1, al << 24 | rgb);
         return;
      }
      int left = Math.round(a * (1f - (xa - fa)));
      if (left >= 8) GuiBatch.fill(c, fa, y, fa + 1, y + 1, left << 24 | rgb);
      if (fb > fa + 1) GuiBatch.fill(c, fa + 1, y, fb, y + 1, argb);
      int right = Math.round(a * (xb - fb));
      if (right >= 8) GuiBatch.fill(c, fb, y, fb + 1, y + 1, right << 24 | rgb);
   }

   /**
    * Border OUTSIDE the box (like OneConfig): a ring between the box and a box grown by the thickness, with the
    * outer radius = inner radius + thickness so the ring has an even width all the way round the corners.
    * Straight parts are two rects per side; only the corner rows are drawn row by row. Gradient = top to bottom.
    */
   private static void drawEdge(class_332 c, int X, int Y, int W, int H, float R, float s, TurtModConfig config) {
      int a = Math.max(0, Math.min(255, config.theme.hudEdgeAlpha));
      int solid = applyHudOpacity(config, applyAlpha(config.theme.hudEdgeColor, a));
      if (solid >>> 24 == 0) return;
      TurtModConfig.GradientDef g = config.gradients.get(com.turtmod.config.GradientKeys.HUD_EDGE);
      boolean grad = g != null && g.isGradient();
      int alpha = solid >>> 24;
      int T = Math.max(1, Math.round(Math.max(1, Math.min(4, config.theme.hudEdgeThickness)) * s / 2f));
      int OX = X - T, OY = Y - T, OW = W + 2 * T, OH = H + 2 * T;
      float OR = R > 0 ? R + T : 0;
      int band = (int) Math.ceil(OR);
      for (int jo = 0; jo < OH; jo++) {
         boolean straight = jo >= band && jo < OH - band && jo >= T && jo < OH - T;
         int col = grad ? (alpha << 24) | (g.colorAt(OH > 1 ? (float) jo / (OH - 1) : 0f) & 0xFFFFFF) : solid;
         if (straight && !grad) {   // the straight middle part of both sides, in one go
            int end = OH - band;
            GuiBatch.fill(c, OX, OY + jo, X, OY + end, solid);
            GuiBatch.fill(c, X + W, OY + jo, OX + OW, OY + end, solid);
            jo = end - 1;
            continue;
         }
         float bo = inset(OR, OH, jo + 0.5f);
         int ji = jo - T;
         if (ji >= 0 && ji < H) {
            float bi = inset(R, H, ji + 0.5f);
            span(c, OX + bo, X + bi, OY + jo, col);
            span(c, X + W - bi, OX + OW - bo, OY + jo, col);
         } else {
            span(c, OX + bo, OX + OW - bo, OY + jo, col);
         }
      }
   }

   /** Baseline Y that vertically centres one 8px text line inside a box of height {@code boxH}. */
   public static int centeredTextY(int boxY, int boxH) {
      return boxY + Math.max(0, (boxH - 8) / 2);
   }

   /** Left X that horizontally centres {@code text} inside a box of width {@code boxW}. */
   public static int centeredTextX(class_327 tr, String text, int boxX, int boxW, TurtModConfig config) {
      return boxX + Math.max(0, (boxW - textWidth(tr, text, config)) / 2);
   }

   /** Draw a HUD label centred both ways inside its panel. */
   public static void drawHudLabelCentered(class_332 context, class_327 tr, String text, int boxX, int boxY, int boxW, int boxH, int color, TurtModConfig config) {
      drawHudLabel(context, tr, text, centeredTextX(tr, text, boxX, boxW, config), centeredTextY(boxY, boxH), color, config);
   }

   public static void renderThemedText(class_332 context, class_327 textRenderer, class_2561 text, int x, int y, TurtModConfig config) {
      drawText(context, textRenderer, text, x, y, getTextColor(config), config);
   }

   public static int getTextColor(TurtModConfig config) {
      return applyHudOpacity(config, applyAlpha(config.theme.hudTextColor, 255));
   }

   public static int getMutedTextColor(TurtModConfig config) {
      return applyHudOpacity(config, applyAlpha(mix(config.theme.hudTextColor, 8030099, 0.38F), 255));
   }

   public static int getAccentColor(TurtModConfig config) {
      if (config.theme.accentFromAlbum) {
         int cover = MediaPlayerHud.coverAccent();
         if (cover != 0) return applyHudOpacity(config, -16777216 | cover);
      }
      return applyHudOpacity(config, -16777216 | config.theme.hudAccentColor);
   }

   public static int getBackground(TurtModConfig config) {
      return applyHudOpacity(config, applyAlpha(config.theme.hudBackgroundColor, config.theme.hudBackgroundAlpha));
   }

   public static int getBorder(TurtModConfig config) {
      int border = isTransparentTextMode(config) ? mix(config.theme.hudTextColor, config.theme.hudAccentColor, 0.35F) : mix(config.theme.hudBorderColor, config.theme.hudAccentColor, 0.18F);
      int alpha = isTransparentTextMode(config) ? 110 : 120;   // subtle hairline, like the menu cards
      return applyHudOpacity(config, applyAlpha(border, alpha));
   }

   public static int getSlotBackground(TurtModConfig config, boolean active) {
      int effectiveAlpha = getEffectiveBackgroundAlpha(config);
      if (effectiveAlpha <= 0) {
         return 0;
      } else {
         // Clean mode (no background): idle slots draw nothing; only a pressed/active slot gets a subtle fill.
         int idleAlpha = isTransparentTextMode(config) ? 0 : 54;
         int activeAlpha = isTransparentTextMode(config) ? 60 : 94;
         int color = active ? mix(config.theme.hudBackgroundColor, config.theme.hudAccentColor, 0.26F) : mix(config.theme.hudBackgroundColor, 16777215, 0.05F);
         return applyHudOpacity(config, applyAlpha(color, active ? activeAlpha : idleAlpha));
      }
   }

   public static int getKeyBackground(TurtModConfig config, boolean active) {
      return getSlotBackground(config, active);
   }

   public static int getKeyTextColor(TurtModConfig config, boolean active) {
      return active ? applyHudOpacity(config, applyAlpha(mix(config.theme.hudTextColor, 16777215, 0.3F), 255)) : getTextColor(config);
   }

   public static void renderSlotCell(class_332 context, int x, int y, int w, int h, TurtModConfig config, boolean active) {
      int fill = getSlotBackground(config, active);
      // Slots are by far the most numerous HUD element (keystroke keys, armour/potion cells), so they
      // stay on plain fills unless they're big enough for rounding to actually be visible. This keeps
      // the per-frame draw count down - the rounded path costs ~45 fills per cell, a plain one costs 2.
      int r = Math.max(0, Math.min(Math.min(3, config.theme.hudRoundness), Math.min(w, h) / 2 - 1));
      if (fill >>> 24 > 0) {
         smoothRound(context, x, y, w, h, r, fill);
      }

      if (config.theme.slotOutlines && config.theme.hudShowBorders) {
         int outline = active ? getAccentColor(config) : getBorder(config);
         if (r > 0) {
            TurtUIUtils.drawRoundedBorder(context, x, y, w, h, r, outline);
         } else {
            context.method_73198(x, y, w, h, outline);
         }
      }
   }

   /** Rounded fill honouring a caller-supplied ARGB colour, using the same corner radius as slot cells.
    *  Lets the keystrokes keys round their corners like every other HUD while still applying the user's
    *  custom pressed colour. Draws nothing for a fully-transparent fill. */
   public static void renderKeyCell(class_332 context, int x, int y, int w, int h, TurtModConfig config, int fillArgb) {
      if (fillArgb >>> 24 == 0) {
         return;
      }
      int r = Math.max(0, Math.min(Math.min(3, config.theme.hudRoundness), Math.min(w, h) / 2 - 1));
      smoothRound(context, x, y, w, h, r, fillArgb);
   }

   public static void renderBar(class_332 context, int x, int y, int w, int h, float progress, int fillColor, TurtModConfig config) {
      int clampedWidth = Math.max(1, w);
      context.method_25294(x, y, x + clampedWidth, y + h, applyHudOpacity(config, applyAlpha(0, 64)));
      int filled = Math.max(0, Math.min(clampedWidth, Math.round((float)clampedWidth * Math.max(0.0F, Math.min(1.0F, progress)))));
      if (filled > 0) {
         context.method_25294(x, y, x + filled, y + h, applyHudOpacity(config, fillColor));
      }

      // No hairline border in clean/no-background mode (it read as a stray line on every bar).
      if (!isTransparentTextMode(config)) {
         context.method_73198(x, y, clampedWidth, h, getBorder(config));
      }
   }

   public static float getHudScale(TurtModConfig config, int localPercent) {
      return (float)Math.max(50, Math.min(300, localPercent)) / 100.0F * getGlobalHudScale(config);
   }

   public static float getGlobalHudScale(TurtModConfig config) {
      return (float)Math.max(50, Math.min(300, config.hud.globalHudScalePercent)) / 100.0F;
   }

   public static boolean isTransparentTextMode(TurtModConfig config) {
      return getEffectiveBackgroundAlpha(config) <= 28;
   }

   public static int getEffectiveBackgroundAlpha(TurtModConfig config) {
      int alpha = Math.max(0, Math.min(255, config.theme.hudBackgroundAlpha));
      alpha = alpha * Math.max(0, Math.min(100, config.theme.themeAlphaPercent)) / 100;
      alpha = alpha * Math.max(5, Math.min(100, config.hud.globalHudOpacityPercent)) / 100;
      return alpha;
   }

   public static int getBracketColor(TurtModConfig config) {
      return applyHudOpacity(config, applyAlpha(mix(config.theme.hudAccentColor, config.theme.hudTextColor, 0.12F), 255));
   }

   // Bold-aware text width. When "Bold Text" is enabled, drawText() applies the bold style, which is
   // ~1px wider per glyph. Layout/box math must measure with that same style or bold text overflows
   // its box and overlaps neighbouring HUD elements. Use this everywhere a width drives layout.
   public static int textWidth(class_327 textRenderer, String content, TurtModConfig config) {
      if (config != null && config.theme.hudTextBold) {
         Integer w = BOLD_WIDTH.get(content);   // HUDs measure the same strings every frame: cache it
         if (w == null) {
            w = textRenderer.method_27525(boldText(content));
            BOLD_WIDTH.put(content, w);
         }
         return w;
      }
      Integer w = PLAIN_WIDTH.get(content);   // same: measured once per string, not every frame
      if (w == null) {
         w = textRenderer.method_1727(content);
         PLAIN_WIDTH.put(content, w);
      }
      return w;
   }

   private static final java.util.Map<String, Integer> PLAIN_WIDTH = lru(1024);
   private static final java.util.Map<String, net.minecraft.class_5481> SEQ_PLAIN = lru(1024);
   private static final java.util.Map<String, net.minecraft.class_5481> SEQ_BOLD = lru(512);

   // Small bounded caches (render thread only): the same few HUD strings are drawn every frame.
   private static final java.util.Map<String, Integer> BOLD_WIDTH = lru(512);
   private static final java.util.Map<String, class_2561> BOLD_TEXT = lru(512);

   private static <V> java.util.Map<String, V> lru(int max) {
      return new java.util.LinkedHashMap<>(64, 0.75f, true) {
         @Override
         protected boolean removeEldestEntry(java.util.Map.Entry<String, V> e) {
            return size() > max;
         }
      };
   }

   private static class_2561 boldText(String s) {
      class_2561 t = BOLD_TEXT.get(s);
      if (t == null) {
         t = class_2561.method_43470(s).method_27696(class_2583.field_24360.method_10982(true));
         BOLD_TEXT.put(s, t);
      }
      return t;
   }

   /** Plain-string draw path (no Text objects): gradient, bold (cached Text) or a direct string draw. */
   private static void drawString(class_332 context, class_327 tr, String s, int x, int y, int color, TurtModConfig config) {
      int rgb = color & 0xFFFFFF;
      TurtModConfig.GradientDef g = null;
      if (rgb == (config.theme.hudTextColor & 0xFFFFFF)) {
         g = config.gradients.get(com.turtmod.config.GradientKeys.HUD_TEXT);
      } else if (rgb == (config.theme.hudAccentColor & 0xFFFFFF)) {
         g = config.gradients.get(com.turtmod.config.GradientKeys.HUD_ACCENT);
      }
      if (g != null && g.isGradient()) {
         drawGradientString(context, tr, s, x, y, color, g, config);
      } else {
         // Prepared once per string (the game re-runs its text reordering for every string, every frame otherwise).
         // HUD values change at most once a tick, so this hits almost every frame.
         boolean bold = config.theme.hudTextBold;
         java.util.Map<String, net.minecraft.class_5481> m = bold ? SEQ_BOLD : SEQ_PLAIN;
         net.minecraft.class_5481 seq = m.get(s);
         if (seq == null) {
            seq = bold ? boldText(s).method_30937() : net.minecraft.class_2477.method_10517().method_30934(net.minecraft.class_5348.method_29430(s));
            m.put(s, seq);
         }
         context.method_51430(tr, seq, x, y, color, config.theme.enableShadows);
      }
   }

   // Frameless (no-box) HUDs render plain text — no [ ] brackets — per user preference. The width
   // helper therefore reports just the content width so layouts stay aligned.
   public static int getBracketedTextWidth(class_327 textRenderer, String content) {
      return textRenderer.method_1727(content);
   }

   // Bold-aware overload — prefer this in layout code so bold text doesn't overflow.
   public static int getBracketedTextWidth(class_327 textRenderer, String content, TurtModConfig config) {
      return textWidth(textRenderer, content, config);
   }

   public static int renderBracketedText(class_332 context, class_327 textRenderer, String content, int x, int y, int contentColor, TurtModConfig config) {
      drawString(context, textRenderer, content, x, y, contentColor, config);
      // Advance by the bold-aware width so the next inline element doesn't overlap when bold is on.
      return x + textWidth(textRenderer, content, config);
   }

   public static int applyHudOpacity(TurtModConfig config, int argbColor) {
      int hudPercent = Math.max(5, Math.min(100, config.hud.globalHudOpacityPercent));
      int themePercent = Math.max(0, Math.min(100, config.theme.themeAlphaPercent));
      int alpha = argbColor >>> 24 & 255;
      alpha = alpha * themePercent / 100;
      alpha = alpha * hudPercent / 100;
      if (config.hud.autoHud) alpha = Math.round(alpha * AutoHud.factor(config));
      return alpha << 24 | argbColor & 16777215;
   }

   /** Draw a string one character at a time along a gradient (left -> right). Falls back to {@code color}. */
   public static void drawGradientString(class_332 ctx, class_327 f, String s, int x, int y, int color, TurtModConfig config, String key, boolean shadow) {
      TurtModConfig.GradientDef g = config == null ? null : config.gradients.get(key);
      if (g == null || !g.isGradient() || s.length() < 2) {
         ctx.method_51433(f, s, x, y, color, shadow);
         return;
      }
      GradKey k = new GradKey(s, java.util.Arrays.hashCode(g.stops), g.stops.length, 0, -1);
      net.minecraft.class_5481 seq = GRAD_SEQ.get(k);
      if (seq == null) {
         int n = s.length();
         net.minecraft.class_2583[] styles = new net.minecraft.class_2583[n];
         for (int i = 0; i < n; i++) styles[i] = net.minecraft.class_2583.field_24360.method_36139(g.colorAt(i / (float) (n - 1)) & 0xFFFFFF);
         seq = sequence(s, styles);
         GRAD_SEQ.put(k, seq);
      }
      ctx.method_51430(f, seq, x, y, (color & 0xFF000000) | 0xFFFFFF, shadow);
   }

   public static int applyAlpha(int color, int alpha) {
      return alpha << 24 | color & 16777215;
   }

   /**
    * Respect the alpha the user picked in the colour picker. Old configs stored colours as pure RGB
    * (alpha byte 0); treat that as fully opaque so nothing silently vanishes, but honour any real
    * picked alpha (1–255) so the picker's alpha slider actually affects the rendered colour.
    */
   public static int pickedArgb(int color) {
      int a = color >>> 24 & 255;
      return (a == 0 ? 0xFF000000 : a << 24) | color & 16777215;
   }

   public static int mix(int a, int b, float t) {
      float c = Math.max(0.0F, Math.min(1.0F, t));
      int ar = a >> 16 & 255;
      int ag = a >> 8 & 255;
      int ab = a & 255;
      int br = b >> 16 & 255;
      int bg = b >> 8 & 255;
      int bb = b & 255;
      return Math.round((float)ar + (float)(br - ar) * c) << 16 | Math.round((float)ag + (float)(bg - ag) * c) << 8 | Math.round((float)ab + (float)(bb - ab) * c);
   }

   private static void drawText(class_332 context, class_327 textRenderer, class_2561 text, int x, int y, int color, TurtModConfig config) {
      // Clean gradients: text drawn in the theme's Text colour (or Accent colour) renders as a per-glyph
      // multi-stop gradient when that colour has a gradient in the store. Other colours stay flat.
      int rgb = color & 0xFFFFFF;
      TurtModConfig.GradientDef g = null;
      if (rgb == (config.theme.hudTextColor & 0xFFFFFF)) {
         g = config.gradients.get(com.turtmod.config.GradientKeys.HUD_TEXT);
      } else if (rgb == (config.theme.hudAccentColor & 0xFFFFFF)) {
         g = config.gradients.get(com.turtmod.config.GradientKeys.HUD_ACCENT);
      }
      if (g != null && g.isGradient()) {
         drawGradientString(context, textRenderer, text.getString(), x, y, color, g, config);
         return;
      }

      class_5250 drawn = text.method_27661();
      if (config.theme.hudTextBold) {
         drawn.method_10862(drawn.method_10866().method_10982(true));
      }

      if (config.theme.enableShadows) {
         context.method_27535(textRenderer, drawn, x, y, color);
      } else {
         context.method_51439(textRenderer, drawn, x, y, color, false);
      }

   }

   private static final String[] NUMS = new String[2048];

   /** Number text for HUD labels without a new String every frame (0..2047 made once). */
   public static String num(int n) {
      if (n < 0 || n >= NUMS.length) return String.valueOf(n);
      String t = NUMS[n];
      if (t == null) NUMS[n] = t = String.valueOf(n);
      return t;
   }

   private static final String[] ASCII = new String[128];

   static {
      for (int i = 0; i < 128; i++) ASCII[i] = String.valueOf((char) i);
   }

   /** Draw a string as a per-glyph horizontal multi-stop gradient (keeping the base colour's alpha). */
   private static void drawGradientString(class_332 context, class_327 tr, String s, int x, int y, int baseColor,
                                          TurtModConfig.GradientDef grad, TurtModConfig config) {
      int alpha = baseColor >>> 24 & 255;
      float phase = 0f;
      if (grad.animate) {
         float period = Math.max(500f, 6000f / Math.max(0.1f, grad.speed));
         phase = (System.currentTimeMillis() % (long) period) / period;
      }
      boolean bold = config.theme.hudTextBold;
      boolean shadow = config.theme.enableShadows;
      // The finished per-letter sequence is immutable, so it is cached (string + colours + bold + animation step)
      // and only re-submitted each frame. Animated gradients step 240 times per period (smaller than one colour step).
      int step = grad.animate ? Math.round(phase * 240f) : -1;
      if (grad.animate) phase = step / 240f;
      GradKey key = new GradKey(s, java.util.Arrays.hashCode(grad.stops), grad.stops.length, bold ? 2 : 1, step);
      net.minecraft.class_5481 cached = GRAD_SEQ.get(key);
      if (cached != null) {
         context.method_51430(tr, cached, x, y, (alpha << 24) | 0xFFFFFF, shadow);
         return;
      }
      // One draw call for the whole string, each letter carrying its own colour in its style (exactly how coloured
      // chat is drawn). Same glyphs, same per-letter colours and positions as drawing letter by letter, without
      // building a separate text job per letter every frame.
      int total = Math.max(1, tr.method_1727(s));   // only on a cache miss
      int n = s.length();
      net.minecraft.class_2583[] styles = new net.minecraft.class_2583[n];   // own array: the GUI draws text later in the frame
      int cx = 0;
      for (int i = 0; i < n; i++) {
         char c = s.charAt(i);
         float t = (float) cx / total + phase;
         net.minecraft.class_2583 st = net.minecraft.class_2583.field_24360.method_36139(grad.colorAt(t) & 0xFFFFFF);
         styles[i] = bold ? st.method_10982(true) : st;
         cx += textWidth(tr, c < 128 ? ASCII[c] : String.valueOf(c), config);
      }
      net.minecraft.class_5481 seq = sequence(s, styles);
      GRAD_SEQ.put(key, seq);
      context.method_51430(tr, seq, x, y, (alpha << 24) | 0xFFFFFF, shadow);
   }

   private record GradKey(String s, int stopsHash, int stopsLen, int mode, int step) {
   }

   /** Render thread only. Values are immutable per-letter sequences, safe to reuse across frames. */
   private static final java.util.Map<GradKey, net.minecraft.class_5481> GRAD_SEQ = new java.util.LinkedHashMap<>(128, 0.75f, true) {
      @Override
      protected boolean removeEldestEntry(java.util.Map.Entry<GradKey, net.minecraft.class_5481> e) {
         return size() > 384;
      }
   };

   private static net.minecraft.class_5481 sequence(String str, net.minecraft.class_2583[] styles) {
      return visitor -> {
         for (int i = 0; i < str.length(); i++) {
            if (!visitor.accept(i, styles[i], str.charAt(i))) return false;
         }
         return true;
      };
   }

   public static void drawHudLabel(class_332 context, class_327 textRenderer, String content, int x, int y, int color, TurtModConfig config) {
      drawString(context, textRenderer, content, x, y, color, config);
   }
}
