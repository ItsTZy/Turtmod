package com.turtmod.hud;

import com.turtmod.config.TurtModConfig;
import com.turtmod.media.LyricsManager;
import com.turtmod.media.MediaHelper;
import com.turtmod.media.lyrics.Lyrics;
import com.turtmod.media.lyrics.LyricsService;
import net.minecraft.class_310;
import net.minecraft.class_327;
import net.minecraft.class_332;
import net.minecraft.class_5481;
import net.minecraft.class_746;

/**
 * Synced lyrics, TurtMod style. The look is ported from the user's Resonance renderer (MIT): words fill left to right
 * in the album's colour as they're sung (an honest estimate when the song only has line timing), the sung word lifts
 * a touch, new lines rise in, the old line drifts up and fades, long lines split into two balanced rows, and three
 * dots fill up during instrumental breaks. No glow, no beat effects. Round 9 styles, all in the theme colours: Bar (capsule under the
 * boss bars, accent capsule under the sung word), Stage (big, lower third, outlined, no box), Side (small card). Old: Compact
 * (side card with an accent bar), Line (one small line). Hides in menus / F1 / F3 / Tab / when paused, and dims to
 * 30% for 3 s while you fight.
 */
public final class LyricsBar {
   private LyricsBar() {
   }

   private static final LyricsLayout LAYOUT = new LyricsLayout();
   private static LyricsService.State seen;
   private static Lyrics lyrics = Lyrics.NONE;
   private static int index = -1, previous = -1;
   private static long changedAt, combatUntil, lastFrame, positionMs, gapNextStart;
   private static boolean inGap;
   private static float visible;

   public static boolean enabled(TurtModConfig c) {
      return LyricsManager.active(c);
   }

   // ------------------------------------------------------------------ size / position (HUD editor anchor LYRICS)

   /** The chosen style (old saves: Line -> Bar, Compact -> Side via @SerializedName alternates). */
   private static TurtModConfig.LyricsStyle style(TurtModConfig c) {
      TurtModConfig.LyricsStyle s = c.hud.lyricsStyle;
      return s == null ? TurtModConfig.LyricsStyle.BAR : s;
   }

   private static float scale(TurtModConfig c) {
      return CustomThemeRenderer.getHudScale(c, c.hud.lyricsScalePercent);
   }

   /** Widest the Bar pill may get: 270 or 60% of the screen. The editor box uses this, so it never jumps. */
   private static int barMax(class_310 mc, TurtModConfig c) {
      return Math.max(120, Math.min(270, Math.round(mc.method_22683().method_4486() * 0.6f / scale(c))));
   }

   private static int baseW(class_310 mc, TurtModConfig c) {
      return switch (style(c)) {
         case BAR -> barMax(mc, c);
         case STAGE -> Math.max(160, Math.round(mc.method_22683().method_4486() * 0.7f / scale(c)));
         case SIDE -> Math.max(130, Math.min(210, Math.round(mc.method_22683().method_4486() * 0.36f / scale(c))));
      };
   }

   private static int baseH(TurtModConfig c) {
      return switch (style(c)) {
         case BAR -> 20;
         case STAGE -> c.hud.mediaLyricsNext ? 48 : 36;
         case SIDE -> c.hud.mediaLyricsNext ? 38 : 28;
      };
   }

   public static int getScaledWidth(TurtModConfig c) {
      return Math.round(baseW(class_310.method_1551(), c) * scale(c));
   }

   public static int getScaledHeight(TurtModConfig c) {
      return Math.round(baseH(c) * scale(c));
   }

   public static int x(class_310 mc, TurtModConfig c) {
      int w = getScaledWidth(c);
      if (c.hud.lyricsHudX >= 0) return HudEditorFeature.placeX(mc, c.hud.lyricsHudX, w);
      return style(c) == TurtModConfig.LyricsStyle.SIDE ? 6 : mc.method_22683().method_4486() / 2 - w / 2;
   }

   private static float glide = -1;

   public static int y(class_310 mc, TurtModConfig c) {
      if (c.hud.lyricsHudY >= 0) return HudEditorFeature.placeY(mc, c.hud.lyricsHudY, getScaledHeight(c));
      int sh = mc.method_22683().method_4502();
      switch (style(c)) {
         case SIDE:
            return sh / 2 - getScaledHeight(c) / 2;
         case STAGE:
            return sh - 64 - getScaledHeight(c);   // lower third, above the hotbar
         default:
            int bars = 0;
            try {
               bars = ((com.turtmod.mixin.client.BossBarHudAccessor) mc.field_1705.method_1740()).turtmod$bars().size();
            } catch (RuntimeException ignored) {
            }
            float target = 5 + Math.min(bars, 4) * 19;   // under the boss bars, gliding when one appears
            if (MediaPlayerHud.enabled(c)) {   // never on top of the Media Player card: go under it when they'd touch
               int w = getScaledWidth(c), bx = mc.method_22683().method_4486() / 2 - w / 2;
               int mx = MediaPlayerHud.x(mc, c), my = MediaPlayerHud.y(mc, c), mw = MediaPlayerHud.getScaledWidth(c), mh = MediaPlayerHud.getScaledHeight(c);
               if (mx < bx + w && mx + mw > bx && my < target + getScaledHeight(c) && my + mh > target) target = Math.max(target, my + mh + 4);
            }
            if (glide < 0 || com.turtmod.ui.Motion.reduced()) glide = target;
            glide += (target - glide) * 0.2f;
            return Math.round(glide);
      }
   }

   // ------------------------------------------------------------------ timeline

   private static void update(class_310 mc) {
      LyricsService.State st = LyricsManager.state();
      if (st != seen) {
         boolean sameSong = seen != null && st != null && seen.generation() == st.generation() && index >= 0;
         seen = st;
         lyrics = st != null && st.status() == LyricsService.Status.FOUND && st.lyrics().synced() ? st.lyrics() : Lyrics.NONE;
         if (!sameSong) {
            index = -1;
            previous = -1;
         }
      }
      LAYOUT.update(lyrics, mc.field_1772);
      MediaHelper.Now n = MediaHelper.now();
      positionMs = n == null ? 0 : n.position() + LyricsManager.offset();
      int i = lyrics.lineAt(positionMs);
      if (i != index) {
         previous = index;
         index = i;
         changedAt = System.currentTimeMillis();
      }
      Lyrics.Line cur = i >= 0 && i < lyrics.lines().size() ? lyrics.lines().get(i) : null;
      inGap = cur == null || positionMs > cur.endMs() + 250;
      long nextStart = i + 1 < lyrics.lines().size() ? lyrics.lines().get(i + 1).startMs() : -1;
      gapNextStart = cur == null && !lyrics.lines().isEmpty() ? lyrics.lines().get(0).startMs() : nextStart;
   }

   // ------------------------------------------------------------------ render

   private static float calm = 1f, barW = -1, capX = -1, capW = 0;

   public static void render(class_332 ctx, class_310 mc, TurtModConfig c) {
      if (!enabled(c)) return;
      boolean sample = HudPanelsFeature.editing(mc);
      long now = System.currentTimeMillis();
      float dt = lastFrame == 0 ? 0f : Math.min(0.1f, (now - lastFrame) / 1000f);
      lastFrame = now;
      MediaHelper.Now n = MediaHelper.now();
      if (!sample) {
         update(mc);
         class_746 p = mc.field_1724;
         // calm in PvP: only when you're hurt or hit a player (not while mining)
         boolean hitPlayer = p != null && p.field_6252 && mc.field_1765 instanceof net.minecraft.class_3966 ehr
            && ehr.method_17782() instanceof net.minecraft.class_1657;
         if (p != null && (p.field_6235 > 0 || hitPlayer)) combatUntil = now + 3000;
      }
      // stays while chat is open; hides in other screens, F1, F3 and the player list
      boolean hiddenHere = (mc.field_1755 != null && !(mc.field_1755 instanceof net.minecraft.class_408)) || mc.field_1690.field_1842
         || mc.field_61504.method_72776() || mc.field_1690.field_1907.method_1434();
      boolean intro = n != null && now - LyricsManager.trackChangedAt() < 3500;
      boolean has = !LAYOUT.lines().isEmpty();
      boolean show = sample || (!hiddenHere && n != null && n.playing() && (has || intro));
      visible = approach(visible, show ? 1f : 0f, dt, show ? 5f : 3f);
      if (visible < 0.02f) return;
      calm = approach(calm, 1f, dt, 3f);   // fades, never snaps
      float alpha = visible * calm;

      int x = x(mc, c), y = y(mc, c);
      float s = scale(c);
      int w = baseW(mc, c), h = baseH(c);
      class_327 f = mc.field_1772;
      ctx.method_51448().pushMatrix();
      ctx.method_51448().translate((float) x, (float) y + com.turtmod.ui.Motion.slide((1f - visible) * -10f));
      ctx.method_51448().scale(s, s);
      switch (style(c)) {
         case BAR -> bar(ctx, f, c, w, h, alpha, sample, intro, n, dt);
         case STAGE -> stage(ctx, f, c, w, h, alpha, sample, intro, n);
         case SIDE -> side(ctx, f, c, w, h, alpha, sample, intro, n);
      }
      ctx.method_51448().popMatrix();
   }

   private static int textCol(TurtModConfig c) {
      return CustomThemeRenderer.getTextColor(c) | 0xFF000000;
   }

   private static boolean panel(TurtModConfig c) {
      return c.hud.mediaLyricsBg && !CustomThemeRenderer.isTransparentTextMode(c);
   }

   /** Bar: a content-hugging capsule in the theme colours, with the accent capsule gliding under the sung word. */
   private static void bar(class_332 ctx, class_327 f, TurtModConfig c, int w, int h, float a, boolean sample, boolean intro, MediaHelper.Now n, float dt) {
      int text = textCol(c), hi = highlight(c);
      LyricsLayout.Line ll = !sample && !intro && !inGap && index >= 0 && index < LAYOUT.lines().size() ? LAYOUT.lines().get(index) : null;
      String plain = sample ? "Lyrics show here" : intro ? n.title() + (n.artist().isEmpty() ? "" : "  ·  " + n.artist()) : null;
      float contentW = ll != null ? ll.width : plain != null ? f.method_1727(plain) : 24;
      TurtModConfig.LyricsIcon icon = c.hud.lyricsIcon == null ? TurtModConfig.LyricsIcon.BOTH : c.hud.lyricsIcon;
      float padL = icon == TurtModConfig.LyricsIcon.OFF ? 10 : 20, padR = icon == TurtModConfig.LyricsIcon.BOTH ? 20 : padL == 20 ? 8 : 10;
      float target = Math.min(w, Math.max(60, contentW + padL + padR + 8));
      if (barW < 0 || com.turtmod.ui.Motion.reduced()) barW = target;   // smooth, no wobble
      else barW += (target - barW) * Math.min(1f, dt * 15f);
      float bw = barW, bx = (w - bw) / 2f;
      if (panel(c)) {
         int bg = CustomThemeRenderer.getBackground(c);
         float bga = ((bg >>> 24) & 255) / 255f;
         com.turtmod.ui.menu.Paint.hudShadow(ctx, bx, 0, bw, h, h / 2f, 4, withAlpha(0xFF000000, a * 0.6f * bga));
         com.turtmod.ui.menu.Paint.round(ctx, bx, 0, bw, h, h / 2f, withAlpha(mix(bg | 0xFF000000, 0xFFFFFFFF, 0.12f), a * bga));
         com.turtmod.ui.menu.Paint.round(ctx, bx + 1, 1, bw - 2, h - 2, (h - 2) / 2f, withAlpha(bg | 0xFF000000, a * bga));
      }
      if (icon != TurtModConfig.LyricsIcon.OFF) noteBadge(ctx, f, bx + 5, h, a, hi);                   // round accent note
      if (icon == TurtModConfig.LyricsIcon.BOTH) noteBadge(ctx, f, bx + bw - 15, h, a, hi);         // matching one on the right
      float tx0 = bx + padL, maxW = bw - padL - padR;
      if (plain != null) {
         String t = fit(f, plain, (int) maxW);
         drawPlain(ctx, text(t), tx0 + (maxW - f.method_1727(t)) / 2f, h / 2f - 4, 1f, withAlpha(text, a), f);
      } else if (ll == null) {
         gapDots(ctx, bx + bw / 2f + 4, h / 2f, 0.9f, a, hi);
      } else {
         float sc = ll.width > maxW ? maxW / ll.width : 1f;
         float lx = tx0 + (maxW - ll.width * sc) / 2f;
         LyricsLayout.Word cur = null;
         int left = Integer.MAX_VALUE;
         for (LyricsLayout.Word wd : ll.words) left = Math.min(left, wd.x);
         for (LyricsLayout.Word wd : ll.words) if (positionMs >= wd.startMs && positionMs < wd.endMs) cur = wd;
         if (cur != null && c.hud.lyricsCapsule) {   // the accent capsule chases the word being sung
            float tx = lx + (cur.x - left) * sc - 3, tw = cur.width * sc + 6;
            if (capX < 0 || com.turtmod.ui.Motion.reduced()) { capX = tx; capW = tw; }
            capX += (tx - capX) * Math.min(1f, dt * 18f);
            capW += (tw - capW) * Math.min(1f, dt * 18f);
            com.turtmod.ui.menu.Paint.round(ctx, capX, h / 2f - 6, capW, 12, 6, withAlpha(hi, a * 0.32f));
         }
         float e = ease(Math.min(1f, (System.currentTimeMillis() - changedAt) / 180f));
         words(ctx, f, c, ll, 0, ll.words.size(), lx, h / 2f - 4 * sc, sc, a * e, hi, text);
      }
      if (c.hud.lyricsProgress && n != null && n.durationMs() > 0 && !sample) {   // thin progress line inside the pill
         float k = Math.max(0, Math.min(1, n.position() / (float) n.durationMs()));
         com.turtmod.ui.menu.Paint.round(ctx, bx + h / 2f, h - 2.5f, (bw - h) * k, 1, 0.5f, withAlpha(hi, a * 0.8f));
      }
   }

   /** Stage: big text in the lower third, no box, just a soft outline; previous line above, next below. */
   private static void stage(class_332 ctx, class_327 f, TurtModConfig c, int w, int h, float a, boolean sample, boolean intro, MediaHelper.Now n) {
      int text = textCol(c), hi = highlight(c);
      float big = 1.55f;
      float mid = c.hud.mediaLyricsNext ? 20 : 18;
      long since = System.currentTimeMillis() - changedAt;
      if (sample) {
         drawOutlined(ctx, f, text("Lyrics show here"), w / 2f, mid - 6, big, withAlpha(text, a));
         if (c.hud.mediaLyricsNext) drawOutlined(ctx, f, text("the next line"), w / 2f, mid + 12, 0.8f, withAlpha(text, a * 0.4f));
         return;
      }
      if (intro) introChip(ctx, f, c, n, w / 2f, mid - 18, a);
      if (previous >= 0 && previous < LAYOUT.lines().size() && since < 450) {   // previous line drifts up and fades
         float e = ease(since / 450f);
         LyricsLayout.Line pl = LAYOUT.lines().get(previous);
         drawOutlined(ctx, f, pl.text, w / 2f, mid - 12 - e * 8, 0.9f, withAlpha(text, a * (1 - e) * 0.5f));
      }
      if (inGap || index < 0 || index >= LAYOUT.lines().size()) {
         gapDots(ctx, w / 2f, mid, 1.2f, a, hi);
      } else {
         LyricsLayout.Line ll = LAYOUT.lines().get(index);
         float e = ease(Math.min(1f, since / 380f));
         float rise = com.turtmod.ui.Motion.slide((1 - e) * 9);
         float maxW = w - 8, sc = big;
         if (ll.width * sc > maxW && ll.words.size() >= 4) {
            int k = split(ll);
            float w1 = range(ll, 0, k), w2 = range(ll, k, ll.words.size());
            float s2 = Math.min(sc, maxW / Math.max(w1, w2));
            words(ctx, f, c, ll, 0, k, w / 2f - w1 * s2 / 2f, mid - 10 * s2 + rise, s2, a * e, hi, text);
            words(ctx, f, c, ll, k, ll.words.size(), w / 2f - w2 * s2 / 2f, mid + rise, s2, a * e, hi, text);
         } else {
            if (ll.width * sc > maxW) sc = maxW / ll.width;
            words(ctx, f, c, ll, 0, ll.words.size(), w / 2f - ll.width * sc / 2f, mid - 5 * sc + rise, sc, a * e, hi, text);
         }
      }
      if (c.hud.mediaLyricsNext && index + 1 < LAYOUT.lines().size()) {
         LyricsLayout.Line nl = LAYOUT.lines().get(index + 1);
         float ns = Math.min(0.85f, (w - 8f) / Math.max(1, nl.width));
         drawOutlined(ctx, f, nl.text, w / 2f, mid + 14, ns, withAlpha(text, a * 0.4f));
      }
   }

   /** Side: a small TurtMod card with the accent bar on its edge, two rows, then the next line. */
   private static void side(class_332 ctx, class_327 f, TurtModConfig c, int w, int h, float a, boolean sample, boolean intro, MediaHelper.Now n) {
      int text = textCol(c), hi = highlight(c);
      if (panel(c)) {
         com.turtmod.ui.menu.Paint.hudShadow(ctx, 0, 0, w, h, 3, 4, withAlpha(0xFF000000, a * 0.5f));
         com.turtmod.ui.menu.Paint.round(ctx, 0, 0, w, h, 3, withAlpha(CustomThemeRenderer.getBackground(c), a));
      }
      com.turtmod.ui.menu.Paint.round(ctx, 0, 3, 2, h - 6, 1, withAlpha(hi, a * 0.9f));
      int tx = 8, ty = 6;
      float maxW = w - tx - 6;
      long since = System.currentTimeMillis() - changedAt;
      if (sample || intro) {
         String t1 = sample ? "Lyrics show here" : n.title(), t2 = sample ? "the next line" : n.artist();
         drawPlain(ctx, text(fit(f, t1, (int) maxW)), tx, ty, 1f, withAlpha(text, a), f);
         if (!t2.isEmpty()) drawPlain(ctx, text(fit(f, t2, (int) (maxW / 0.75f))), tx, ty + 12, 0.75f, withAlpha(text, a * 0.55f), f);
         return;
      }
      if (inGap || index < 0 || index >= LAYOUT.lines().size()) {
         gapDots(ctx, tx + 9, ty + 5, 0.85f, a, hi);
         return;
      }
      LyricsLayout.Line ll = LAYOUT.lines().get(index);
      float e = ease(Math.min(1f, since / 300f));
      float drop = com.turtmod.ui.Motion.slide((1 - e) * 4);
      if (ll.width > maxW && ll.words.size() >= 4) {   // two rows instead of shrinking
         int k = split(ll);
         float w1 = range(ll, 0, k), w2 = range(ll, k, ll.words.size());
         float s2 = Math.min(1f, maxW / Math.max(w1, w2));
         words(ctx, f, c, ll, 0, k, tx, ty + drop, s2, a * e, hi, text);
         words(ctx, f, c, ll, k, ll.words.size(), tx, ty + 10 * s2 + drop, s2, a * e, hi, text);
      } else {
         float sc = ll.width > maxW ? maxW / ll.width : 1f;
         words(ctx, f, c, ll, 0, ll.words.size(), tx, ty + drop + 4, Math.max(0.6f, sc), a * e, hi, text);
      }
      if (c.hud.mediaLyricsNext && index + 1 < LAYOUT.lines().size()) {
         LyricsLayout.Line nl = LAYOUT.lines().get(index + 1);
         float ns = Math.min(0.72f, maxW / Math.max(1, nl.width));
         drawPlain(ctx, nl.text, tx, h - 10, ns, withAlpha(text, a * 0.4f), f);
      }
   }

   private static void noteBadge(class_332 ctx, class_327 f, float x, int h, float a, int hi) {
      com.turtmod.ui.menu.Paint.round(ctx, x, h / 2f - 5, 10, 10, 5, withAlpha(hi, a * 0.9f));
      drawPlain(ctx, text("♪"), x + 2f, h / 2f - 4, 0.85f, withAlpha(0xFF101216, a), f);
   }

   /** "title · artist" chip that fades in above the first line when a song starts. */
   private static void introChip(class_332 ctx, class_327 f, TurtModConfig c, MediaHelper.Now n, float cx, float y, float a) {
      String s = fit(f, n.title() + (n.artist().isEmpty() ? "" : "  ·  " + n.artist()), 260);
      float k = 0.8f, w = f.method_1727(s) * k + 12;
      com.turtmod.ui.menu.Paint.round(ctx, cx - w / 2f, y, w, 11, 5.5f, withAlpha(CustomThemeRenderer.getBackground(c), a));
      drawPlain(ctx, text(s), cx - w / 2f + 6, y + 2, k, withAlpha(textCol(c), a), f);
   }

   /** Text with a soft dark outline, so it reads over bright sky without a box. */
   private static void drawOutlined(class_332 ctx, class_327 f, class_5481 t, float cx, float y, float scale, int color) {
      if ((color >>> 24) < 5) return;
      float x = cx - f.method_30880(t) * scale / 2f;
      int sh = withAlpha(0xFF000000, ((color >>> 24) / 255f) * 0.45f);
      ctx.method_51448().pushMatrix();
      ctx.method_51448().translate(x, y);
      ctx.method_51448().scale(scale, scale);
      for (int[] o : new int[][]{{-1, 0}, {1, 0}, {0, -1}, {0, 1}}) ctx.method_51430(f, t, o[0], o[1], sh, false);
      ctx.method_51430(f, t, 0, 0, color, false);
      ctx.method_51448().popMatrix();
   }

   // ------------------------------------------------------------------ words (karaoke sweep)

   /** Words [from, to) as one row: sung = white, upcoming = 50%, the current word fills left to right in the accent
    *  colour and lifts a little; backing vocals (in brackets) are smaller and softer. */
   private static void words(class_332 ctx, class_327 f, TurtModConfig c, LyricsLayout.Line ll, int from, int to, float x, float y, float scale, float a, int hi, int text) {
      if (a <= 0.02f || from >= to) return;
      ctx.method_51448().pushMatrix();
      ctx.method_51448().translate(x, y);
      ctx.method_51448().scale(scale, scale);
      int left = Integer.MAX_VALUE;
      for (int i = from; i < to; i++) left = Math.min(left, ll.words.get(i).x);
      long pos = positionMs;
      for (int i = from; i < to; i++) {
         LyricsLayout.Word wd = ll.words.get(i);
         int wx = wd.x - left;
         float ba = wd.backing ? 0.6f : 1f;
         // theme text colour; the highlight follows the theme accent gradient across the line when one is set
         int hiBase = hi;
         if (!c.hud.lyricsCoverHighlight) {
            TurtModConfig.GradientDef gd = c.gradients.get(com.turtmod.config.GradientKeys.HUD_ACCENT);
            if (gd != null && gd.isGradient()) hiBase = gd.colorAt(ll.width <= 0 ? 0f : (wd.x + wd.width / 2f) / (float) ll.width);
         }
         int dim = withAlpha(text, a * 0.5f * ba), sung = withAlpha(text, a * ba), hiCol = withAlpha(hiBase | 0xFF000000, a * ba);
         boolean current = pos >= wd.startMs && pos < wd.endMs;
         ctx.method_51448().pushMatrix();
         if (wd.backing || current) {
            float cx = wx + wd.width / 2f;
            // the sung word grows 5% and lifts 1.5 px; long held notes (over 650 ms) swell up to +10%
            float grow = 0f;
            if (current && !com.turtmod.ui.Motion.reduced()) {
               float in = ease(Math.min(1f, (pos - wd.startMs) / 120f));
               long held = wd.endMs - wd.startMs;
               grow = 0.05f * in + (held > 650 ? 0.05f * Math.min(1f, (pos - wd.startMs) / (float) held) : 0f);
            }
            float sc = wd.backing ? 0.85f : 1f + grow;
            float lift = current ? -1.5f * ease(Math.min(1f, (pos - wd.startMs) / 120f)) : 0f;
            ctx.method_51448().translate(cx, 4 + lift);
            ctx.method_51448().scale(sc, sc);
            ctx.method_51448().translate(-cx, -4);
         }
         if (pos >= wd.endMs) {
            ctx.method_51430(f, wd.text, wx, 0, ll.realWords ? sung : mix(sung, hiCol, 0.15f), true);
         } else if (pos < wd.startMs) {
            ctx.method_51430(f, wd.text, wx, 0, dim, true);
         } else {
            ctx.method_51430(f, wd.text, wx, 0, dim, true);
            float k = (pos - wd.startMs) / (float) Math.max(1, wd.endMs - wd.startMs);
            int cut = (int) Math.ceil(wd.width * Math.min(1f, k));
            if (cut > 0) {
               if (ll.rtl) ctx.method_44379(wx + wd.width - cut, -4, wx + wd.width + 2, 13);
               else ctx.method_44379(wx - 1, -4, wx + cut, 13);
               ctx.method_51430(f, wd.text, wx, 0, wd.estimated ? mix(dim, hiCol, 0.8f) : hiCol, true);
               ctx.method_44380();
            }
         }
         ctx.method_51448().popMatrix();
      }
      ctx.method_51448().popMatrix();
   }

   /** Three dots that fill up as singing comes back (instrumental breaks). */
   private static void gapDots(class_332 ctx, float cx, float cy, float scale, float a, int hi) {
      if (gapNextStart < 0) return;
      long until = gapNextStart - positionMs;
      if (until > 30_000 || until < -500) return;
      float len = Math.max(1500, gapNextStart - (index >= 0 && index < lyrics.lines().size() ? lyrics.lines().get(index).endMs() : 0));
      float progress = 1 - Math.max(0, Math.min(1, until / len));
      // three music notes (♪ ♫ ♪) that bob in a little wave and light up one by one as the singing comes back
      class_327 f = net.minecraft.class_310.method_1551().field_1772;
      boolean still = com.turtmod.ui.Motion.reduced();
      double t = System.currentTimeMillis() / 1000.0;
      String[] notes = {"♪", "♫", "♪"};
      for (int k = 0; k < 3; k++) {
         float fill = Math.max(0, Math.min(1, progress * 3 - k));
         float bob = still ? 0f : (float) Math.sin(t * 3.2 - k * 0.9) * 1.6f * scale;
         float sc = scale * (0.9f + 0.15f * fill);
         float x = cx + (k - 1) * 9 * scale - f.method_1727(notes[k]) * sc / 2f;
         int col = withAlpha(mix(0xFFFFFFFF, hi, fill), a * (0.35f + 0.65f * fill));
         drawPlain(ctx, text(notes[k]), x, cy - 4 * sc + bob, sc, col, f);
      }
   }

   // ------------------------------------------------------------------ helpers

   /** The sweep colour: the album cover's colour (made bright enough to read), else the theme accent. */
   private static int highlight(TurtModConfig c) {
      int base = c.hud.lyricsCoverHighlight ? MediaPlayerHud.coverAccent() : 0;
      if (base == 0) return CustomThemeRenderer.getAccentColor(c) | 0xFF000000;
      return mix(base | 0xFF000000, 0xFFFFFFFF, 0.25f);
   }

   private static float range(LyricsLayout.Line ll, int from, int to) {
      float w = 0;
      for (int i = from; i < to; i++) w += ll.words.get(i).width;
      return w;
   }

   private static int split(LyricsLayout.Line ll) {
      float total = range(ll, 0, ll.words.size()), acc = 0;
      for (int i = 0; i < ll.words.size(); i++) {
         acc += ll.words.get(i).width;
         if (acc >= total / 2) return Math.max(1, Math.min(ll.words.size() - 1, i + 1));
      }
      return ll.words.size() / 2;
   }

   private static class_5481 text(String s) {
      return net.minecraft.class_2561.method_43470(s).method_30937();
   }

   private static void drawCentered(class_332 ctx, class_327 f, String s, float cx, float y, float scale, int color) {
      class_5481 t = text(s);
      drawPlain(ctx, t, cx - f.method_30880(t) * scale / 2f, y, scale, color, f);
   }

   private static void drawPlain(class_332 ctx, class_5481 t, float x, float y, float scale, int color, class_327 f) {
      if ((color >>> 24) < 5) return;
      ctx.method_51448().pushMatrix();
      ctx.method_51448().translate(x, y);
      ctx.method_51448().scale(scale, scale);
      ctx.method_51430(f, t, 0, 0, color, true);
      ctx.method_51448().popMatrix();
   }

   private static String fit(class_327 f, String s, int w) {
      if (f.method_1727(s) <= w) return s;
      while (s.length() > 1 && f.method_1727(s + "..") > w) s = s.substring(0, s.length() - 1);
      return s + "..";
   }

   private static int withAlpha(int argb, float k) {
      int al = Math.max(0, Math.min(255, (int) (((argb >>> 24) & 255) * k)));
      if (al < 5) al = 0;
      return (al << 24) | (argb & 0xFFFFFF);
   }

   private static int mix(int a, int b, float t) {
      int aa = a >>> 24, ar = (a >> 16) & 255, ag = (a >> 8) & 255, ab = a & 255;
      int ba = b >>> 24, br = (b >> 16) & 255, bg = (b >> 8) & 255, bb = b & 255;
      return ((int) (aa + (ba - aa) * t) << 24) | ((int) (ar + (br - ar) * t) << 16) | ((int) (ag + (bg - ag) * t) << 8) | (int) (ab + (bb - ab) * t);
   }

   private static float ease(float t) {
      t = Math.max(0, Math.min(1, t));
      return 1 - (1 - t) * (1 - t) * (1 - t);
   }

   private static float approach(float v, float target, float dt, float speed) {
      float d = target - v;
      return Math.abs(d) < 0.001f ? target : v + d * Math.min(1f, dt * speed * 2f);
   }
}
