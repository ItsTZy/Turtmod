package com.turtmod.hud;

import com.turtmod.config.TurtModConfig;
import com.turtmod.media.MediaHelper;
import net.minecraft.class_1011;
import net.minecraft.class_1043;
import net.minecraft.class_10799;
import net.minecraft.class_2960;
import net.minecraft.class_310;
import net.minecraft.class_327;
import net.minecraft.class_332;

/**
 * Media Player: what's playing on your PC (any app) as a small card — cover, title, artist, progress — with
 * play/pause, next and previous on keys, and as buttons under the card while chat is open (mouse is free there).
 */
public final class MediaPlayerHud {
   private MediaPlayerHud() {
   }

   private static final class_2960 ART_ID = class_2960.method_60655("turtmod", "media_art");
   private static final int W = 170, H = 40, ART = 32, PAD = 4, BTN_W = 18, BTN_H = 13;
   private static class_1043 texture;
   private static long loadedVersion = -1;
   private static boolean artReady;
   private static int artAccent;
   // button rects in screen space (only valid while chat is open)
   private static final float[][] BTN = new float[3][4];
   private static boolean buttonsShown;

   /** The cover's accent colour for the current song, or 0 when there is no cover (lyrics use it for the sweep). */
   public static int coverAccent() {
      MediaHelper.Now n = MediaHelper.now();
      return artReady && n != null && (n.title() + "|" + n.artist()).equals(MediaHelper.artKey()) ? artAccent : 0;
   }

   public static boolean enabled(TurtModConfig c) {
      return c != null && c.misc.enabled && c.hud.mediaPlayer;
   }

   /** Every client tick: keep the helper running only while the module is on, handle the keys. */
   public static void tick(class_310 mc, TurtModConfig c) {
      MediaHelper.setActive(enabled(c));
   }

   // ------------------------------------------------------------------ layout

   private static float scale(TurtModConfig c) {
      return CustomThemeRenderer.getHudScale(c, c.hud.mediaHudScalePercent);
   }

   /** Unscaled size of the chosen style: CARD 170x40, COMPACT 150x18, COVER 84x(cover+34), MINIMAL 170x12. */
   static int w(TurtModConfig c) {
      return switch (style(c)) {
         case COMPACT -> 150;
         case COVER -> 84;
         default -> W;
      };
   }

   static int h(TurtModConfig c) {
      return switch (style(c)) {
         case COMPACT -> 18;
         case COVER -> (c.hud.mediaShowArt ? 76 : 0) + 34;
         case MINIMAL -> 12;
         default -> H;
      };
   }

   static TurtModConfig.MediaStyle style(TurtModConfig c) {
      return c.hud.mediaStyle == null ? TurtModConfig.MediaStyle.CARD : c.hud.mediaStyle;
   }

   public static int getScaledWidth(TurtModConfig c) {
      return Math.round(w(c) * scale(c));
   }

   public static int getScaledHeight(TurtModConfig c) {
      return Math.round(h(c) * scale(c));
   }

   public static int x(class_310 mc, TurtModConfig c) {
      if (c.hud.mediaHudX < 0) return 4;
      return HudEditorFeature.placeX(mc, c.hud.mediaHudX, getScaledWidth(c));
   }

   public static int y(class_310 mc, TurtModConfig c) {
      if (c.hud.mediaHudY < 0) return mc.method_22683().method_4502() / 2 - getScaledHeight(c) / 2;
      return HudEditorFeature.placeY(mc, c.hud.mediaHudY, getScaledHeight(c));
   }

   // ------------------------------------------------------------------ render

   public static void render(class_332 ctx, class_310 mc, TurtModConfig c) {
      buttonsShown = false;
      if (!enabled(c)) return;
      MediaHelper.Now n = MediaHelper.now();
      boolean sample = HudPanelsFeature.editing(mc) && n == null;   // editor/preview: the real song when one plays
      if (!sample && n == null) return;   // nothing playing: no card at all
      if (mc.field_1690 != null && mc.field_1690.field_1842 && !HudPanelsFeature.editing(mc)) return;   // F1
      updateArt(mc);

      String title, artist, time;
      float progress;
      boolean playing, showArt;
      if (sample) {
         title = "Song Title";
         artist = "Artist";
         progress = 0.42f;
         time = "1:23";
         playing = true;
         showArt = false;
      } else {
         title = n.title();
         artist = n.artist();
         long pos = n.position(), dur = n.durationMs();
         progress = dur > 0 ? Math.min(1f, pos / (float) dur) : 0;
         time = dur > 0 ? clock(pos) : "";
         playing = n.playing();
         showArt = artReady && artMatches(n);
      }
      boolean art = c.hud.mediaShowArt;
      int x = x(mc, c), y = y(mc, c);
      float s = scale(c);
      class_327 f = mc.field_1772;
      int text = CustomThemeRenderer.getTextColor(c), muted = CustomThemeRenderer.getMutedTextColor(c);
      int accent = showArt ? artAccent : (c.theme.accentFromAlbum ? (c.theme.hudAccentColor | 0xFF000000) : CustomThemeRenderer.getAccentColor(c));

      ctx.method_51448().pushMatrix();
      ctx.method_51448().translate((float) x, (float) y);
      ctx.method_51448().scale(s, s);
      TurtModConfig.MediaStyle st = style(c);
      if (st != TurtModConfig.MediaStyle.CARD) {
         renderStyle(ctx, f, c, st, title, artist, time, progress, playing || sample, art, showArt, n != null && !playing, text, muted, accent);
         ctx.method_51448().popMatrix();
         controls(ctx, mc, c, n, sample, x, y, s, w(c), h(c), text);
         return;
      }
      CustomThemeRenderer.renderThemedBox(ctx, 0, 0, W, H, c);
      int tx = PAD + 2;
      if (art) {
         if (showArt) {
            ctx.method_25290(class_10799.field_56883, ART_ID, PAD, PAD, 0f, 0f, ART, ART, ART, ART);
         } else {
            ctx.method_25294(PAD, PAD, PAD + ART, PAD + ART, 0x33FFFFFF);
            note(ctx, PAD + 11, PAD + 8, 0xAAFFFFFF);
         }
         if (!playing && n != null) {   // paused: small pause mark on the cover
            ctx.method_25294(PAD + ART - 9, PAD + ART - 9, PAD + ART - 1, PAD + ART - 1, 0xB0000000);
            ctx.method_25294(PAD + ART - 7, PAD + ART - 7, PAD + ART - 6, PAD + ART - 3, 0xFFFFFFFF);
            ctx.method_25294(PAD + ART - 4, PAD + ART - 7, PAD + ART - 3, PAD + ART - 3, 0xFFFFFFFF);
         }
         tx = PAD + ART + 6;
      }
      int tw = W - tx - PAD - 2;
      scroll(ctx, f, title, tx, PAD + 2, tw, playing || sample ? text : muted, c);
      int timeW = time.isEmpty() ? 0 : CustomThemeRenderer.textWidth(f, time, c) + 4;
      scroll(ctx, f, artist, tx, PAD + 13, tw - timeW, muted, c);
      if (timeW > 0) CustomThemeRenderer.drawHudLabel(ctx, f, time, W - PAD - 2 - timeW + 4, PAD + 13, muted, c);
      if (c.hud.mediaShowProgress) {
         int by = H - PAD - 5, bw = W - tx - PAD - 2;
         ctx.method_25294(tx, by, tx + bw, by + 2, 0x33FFFFFF);
         ctx.method_25294(tx, by, tx + Math.round(bw * progress), by + 2, accent | 0xFF000000);
      }
      ctx.method_51448().popMatrix();
      controls(ctx, mc, c, n, sample, x, y, s, W, H, text);
   }

   /** Play/pause/skip buttons under the HUD while chat is open (the mouse is free there). */
   private static void controls(class_332 ctx, class_310 mc, TurtModConfig c, MediaHelper.Now n, boolean sample, int x, int y, float s, int W, int H, int text) {
      if (!sample && n != null && mc.field_1755 instanceof net.minecraft.class_408) {
         buttonsShown = true;
         int total = BTN_W * 3 + 8;
         float bx = x + (W * s - total) / 2f, by = y + H * s + 3;
         for (int i = 0; i < 3; i++) {
            float x0 = bx + i * (BTN_W + 4);
            BTN[i][0] = x0;
            BTN[i][1] = by;
            BTN[i][2] = BTN_W;
            BTN[i][3] = BTN_H;
            CustomThemeRenderer.renderThemedBox(ctx, Math.round(x0), Math.round(by), BTN_W, BTN_H, c);
            int ix = Math.round(x0) + BTN_W / 2, iy = Math.round(by) + BTN_H / 2;
            if (i == 0) skipIcon(ctx, ix, iy, false, text);
            else if (i == 1) {
               if (n.playing()) pauseIcon(ctx, ix, iy, text);
               else playIcon(ctx, ix, iy, text);
            } else skipIcon(ctx, ix, iy, true, text);
         }
      }
   }

   private static void cover(class_332 ctx, boolean showArt, int x, int y, int size, boolean paused) {
      if (showArt) {
         ctx.method_25290(class_10799.field_56883, ART_ID, x, y, 0f, 0f, size, size, size, size);
      } else {
         ctx.method_25294(x, y, x + size, y + size, 0x33FFFFFF);
         if (size >= 20) note(ctx, x + size / 2 - 5, y + size / 2 - 8, 0xAAFFFFFF);
      }
      if (paused && size >= 14) {
         ctx.method_25294(x + size - 9, y + size - 9, x + size - 1, y + size - 1, 0xB0000000);
         ctx.method_25294(x + size - 7, y + size - 7, x + size - 6, y + size - 3, 0xFFFFFFFF);
         ctx.method_25294(x + size - 4, y + size - 7, x + size - 3, y + size - 3, 0xFFFFFFFF);
      }
   }

   private static void bar(class_332 ctx, int x, int y, int w, int h, float p, int accent) {
      ctx.method_25294(x, y, x + w, y + h, 0x33FFFFFF);
      ctx.method_25294(x, y, x + Math.round(w * p), y + h, accent | 0xFF000000);
   }

   /** COMPACT pill, COVER vertical card and MINIMAL text line. */
   private static void renderStyle(class_332 ctx, class_327 f, TurtModConfig c, TurtModConfig.MediaStyle st, String title, String artist,
                                   String time, float progress, boolean bright, boolean art, boolean showArt, boolean paused,
                                   int text, int muted, int accent) {
      int w = w(c), h = h(c);
      switch (st) {
         case COMPACT -> {
            CustomThemeRenderer.renderThemedBox(ctx, 0, 0, w, h, c);
            int tx = 4;
            if (art) {
               cover(ctx, showArt, 2, 2, 14, paused);
               tx = 20;
            }
            int timeW = time.isEmpty() ? 0 : CustomThemeRenderer.textWidth(f, time, c) + 4;
            String line = artist == null || artist.isEmpty() ? title : title + " \u00B7 " + artist;
            scroll(ctx, f, line, tx, 5, w - tx - 4 - timeW, bright ? text : muted, c);
            if (timeW > 0) CustomThemeRenderer.drawHudLabel(ctx, f, time, w - timeW, 5, muted, c);
            if (c.hud.mediaShowProgress) bar(ctx, tx, h - 3, w - tx - 3, 1, progress, accent);
         }
         case COVER -> {
            CustomThemeRenderer.renderThemedBox(ctx, 0, 0, w, h, c);
            int ty = 5;
            if (art) {
               cover(ctx, showArt, 4, 4, w - 8, paused);
               ty = w - 8 + 8;
            }
            centred(ctx, f, title, w, ty, bright ? text : muted, c);
            centred(ctx, f, artist, w, ty + 11, muted, c);
            if (c.hud.mediaShowProgress) bar(ctx, 6, h - 6, w - 12, 2, progress, accent);
         }
         default -> {   // MINIMAL: no box, one line, accent underline as progress
            String line = "\u266A " + (artist == null || artist.isEmpty() ? title : title + " \u2014 " + artist);
            int timeW = time.isEmpty() ? 0 : CustomThemeRenderer.textWidth(f, time, c) + 6;
            scroll(ctx, f, line, 0, 1, w - timeW, bright ? text : muted, c);
            if (timeW > 0) CustomThemeRenderer.drawHudLabel(ctx, f, time, w - timeW + 6, 1, muted, c);
            if (c.hud.mediaShowProgress) bar(ctx, 0, h - 1, w, 1, progress, accent);
         }
      }
   }

   /** Chat-screen click: true when one of the buttons was pressed. */
   public static boolean click(double mx, double my) {
      if (!buttonsShown) return false;
      for (int i = 0; i < 3; i++) {
         float[] r = BTN[i];
         if (mx >= r[0] && mx <= r[0] + r[2] && my >= r[1] && my <= r[1] + r[3]) {
            if (i == 0) MediaHelper.previous();
            else if (i == 1) MediaHelper.togglePlayPause();
            else MediaHelper.next();
            return true;
         }
      }
      return false;
   }

   /**
    * Is the loaded cover for this song? Matched on the title only (trimmed, any case): players like Spotify often
    * update the artist line a moment after the cover arrives, and an exact "title|artist" match then never matched
    * again, so the cover sometimes didn't show.
    */
   private static boolean artMatches(MediaHelper.Now n) {
      String key = MediaHelper.artKey();
      if (key == null) return false;
      int bar = key.indexOf('|');
      String keyTitle = (bar >= 0 ? key.substring(0, bar) : key).trim();
      return !keyTitle.isEmpty() && keyTitle.equalsIgnoreCase(n.title().trim());
   }

   private static void updateArt(class_310 mc) {
      long v = MediaHelper.artVersion();
      if (v == loadedVersion) return;
      loadedVersion = v;
      byte[] png = MediaHelper.art();
      if (png == null || png.length == 0) {
         artReady = false;
         return;
      }
      try {
         class_1011 img = class_1011.method_49277(png);
         // accent = average of the brighter, more colourful pixels of the cover
         long r = 0, g = 0, b = 0, cnt = 0;
         int w = img.method_4307(), h = img.method_4323();
         for (int yy = 0; yy < 16; yy++) {
            for (int xx = 0; xx < 16; xx++) {
               int argb = img.method_61940(xx * w / 16, yy * h / 16);
               int pr = (argb >> 16) & 0xFF, pg = (argb >> 8) & 0xFF, pb = argb & 0xFF;
               int max = Math.max(pr, Math.max(pg, pb)), min = Math.min(pr, Math.min(pg, pb));
               if (max < 60 || max - min < 40) continue;
               r += pr;
               g += pg;
               b += pb;
               cnt++;
            }
         }
         artAccent = cnt == 0 ? 0xFFDDDDDD : 0xFF000000 | (int) (r / cnt) << 16 | (int) (g / cnt) << 8 | (int) (b / cnt);
         texture = new class_1043(() -> "turtmod_media_art", img);
         mc.method_1531().method_4616(ART_ID, texture);   // replaces (and closes) the previous cover
         artReady = true;
      } catch (Exception e) {
         artReady = false;
      }
   }

   // ------------------------------------------------------------------ tiny pixel icons

   private static void playIcon(class_332 ctx, int cx, int cy, int col) {
      for (int i = 0; i < 4; i++) ctx.method_25294(cx - 2 + i, cy - 3 + i, cx - 1 + i, cy + 4 - i, col);
   }

   private static void pauseIcon(class_332 ctx, int cx, int cy, int col) {
      ctx.method_25294(cx - 3, cy - 3, cx - 1, cy + 4, col);
      ctx.method_25294(cx + 1, cy - 3, cx + 3, cy + 4, col);
   }

   private static void skipIcon(class_332 ctx, int cx, int cy, boolean forward, int col) {
      for (int i = 0; i < 4; i++) {
         int xx = forward ? cx - 3 + i : cx + 2 - i;
         ctx.method_25294(xx, cy - 3 + i, xx + 1, cy + 4 - i, col);
      }
      int bar = forward ? cx + 2 : cx - 3;
      ctx.method_25294(bar, cy - 3, bar + 1, cy + 4, col);
   }

   private static void note(class_332 ctx, int x, int y, int col) {
      ctx.method_25294(x + 6, y, x + 7, y + 12, col);      // stem
      ctx.method_25294(x + 7, y, x + 11, y + 2, col);      // flag
      ctx.method_25294(x + 2, y + 10, x + 7, y + 15, col); // head
   }

   private static String clock(long ms) {
      long sec = ms / 1000;
      long m = sec / 60, sx = sec % 60;
      if (m >= 60) return m / 60 + ":" + (m % 60 < 10 ? "0" : "") + m % 60 + ":" + (sx < 10 ? "0" : "") + sx;
      return m + ":" + (sx < 10 ? "0" : "") + sx;
   }

   private static void centred(class_332 ctx, class_327 f, String s, int w, int y, int color, TurtModConfig c) {
      int tw = s == null ? 0 : CustomThemeRenderer.textWidth(f, s, c);
      if (tw <= w - 8) CustomThemeRenderer.drawHudLabel(ctx, f, s, (w - tw) / 2, y, color, c);
      else scroll(ctx, f, s, 4, y, w - 8, color, c);
   }

   /** Text that fits is drawn as is. Longer text scrolls sideways inside its slot (marquee): waits 1.5 s at the
    *  start, glides left until the whole name has passed, then loops round with a gap. "..." only with Reduced Motion. */
   private static void scroll(class_332 ctx, class_327 f, String s, int x, int y, int w, int color, TurtModConfig c) {
      if (s == null || s.isEmpty() || w <= 4) return;
      int tw = CustomThemeRenderer.textWidth(f, s, c);
      if (tw <= w || com.turtmod.ui.Motion.reduced()) {
         CustomThemeRenderer.drawHudLabel(ctx, f, fit(f, s, w, c), x, y, color, c);
         return;
      }
      final int gap = 24;
      final float speed = 22f;   // px per second
      final long pause = 1500L;
      long loop = pause + Math.round((tw + gap) * 1000f / speed);
      long t = System.currentTimeMillis() % loop;
      int off = t < pause ? 0 : Math.round((t - pause) * speed / 1000f);
      ctx.method_44379(x, y - 1, x + w, y + 10);
      CustomThemeRenderer.drawHudLabel(ctx, f, s, x - off, y, color, c);
      CustomThemeRenderer.drawHudLabel(ctx, f, s, x - off + tw + gap, y, color, c);
      ctx.method_44380();
   }

   private static String fit(class_327 f, String s, int w, TurtModConfig c) {
      if (s == null) return "";
      if (CustomThemeRenderer.textWidth(f, s, c) <= w) return s;
      while (s.length() > 1 && CustomThemeRenderer.textWidth(f, s + "..", c) > w) s = s.substring(0, s.length() - 1);
      return s + "..";
   }
}
