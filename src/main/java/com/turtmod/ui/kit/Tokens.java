package com.turtmod.ui.kit;

import com.turtmod.TurtModClient;
import com.turtmod.config.TurtModConfig;
import com.turtmod.ui.Motion;
import com.turtmod.ui.menu.Paint;
import com.turtmod.ui.shell.ShellTheme;

/**
 * Every colour, size and timing the "Turtle Pixel" kit uses. Four themes fill it: dark Midnight Turtle (default) and
 * Lily Night, light Lily Pad and Cloud. Screens never hard-code colours: they read {@link #cur()}.
 * Switching theme fades over {@link #THEME_FADE_MS} (instant with Reduced Motion).
 */
public final class Tokens {
   /** The two menu looks (General › Appearance › Menu Theme). */
   /** Saved as the ordinal in misc.uiTheme: 0 and 1 keep meaning "dark" and "light" for older configs. */
   public enum Theme { MIDNIGHT_TURTLE, LILY_PAD, LILY_NIGHT, CLOUD }

   // spacing / sizes (GUI px)
   public static final int S1 = 4, S2 = 8, S3 = 12, S4 = 16;
   public static final int BEVEL = 2, BEVEL_PRESSED = 1;
   public static final int TOGGLE_W = 30, TOGGLE_H = 14;
   // motion (ms)
   public static final int HOVER_MS = 120, PRESS_MS = 180, THEME_FADE_MS = 350;

   public final int bg, card, raised, line, text, muted, faint, well, danger, dangerInk, gold;
   /** Accent and friends: the player's colour (darkened on the light theme so text on it stays readable). */
   public final int accent, accentWeak, accentInk, accentText;
   /** 0 = dark, 1 = light (a blend in between while fading). */
   public final float light;

   private Tokens(float light, int bg, int card, int raised, int line, int text, int muted, int faint, int well,
                  int danger, int dangerInk, int gold, int accent, int accentWeak, int accentInk, int accentText) {
      this.light = light;
      this.bg = bg;
      this.card = card;
      this.raised = raised;
      this.line = line;
      this.text = text;
      this.muted = muted;
      this.faint = faint;
      this.well = well;
      this.danger = danger;
      this.dangerInk = dangerInk;
      this.gold = gold;
      this.accent = accent;
      this.accentWeak = accentWeak;
      this.accentInk = accentInk;
      this.accentText = accentText;
   }

   /** The default dark theme (Midnight Turtle) for the given accent (ARGB). */
   public static Tokens dark(int accent) {
      return of(0, accent);
   }

   /** The default light theme (Lily Pad). */
   public static Tokens paper(int accent) {
      return of(1, accent);
   }

   /** Dark themes made of the same parts: bg, card, raised, line, text, muted, faint, well. */
   private static Tokens darkSet(int accent, int bg, int card, int raised, int line, int text, int muted, int faint, int well) {
      return new Tokens(0f, bg, card, raised, line, text, muted, faint, well, 0xFFE0564F, 0xFFFFFFFF, 0xFFF2C14E,
         accent, Paint.alpha(accent, 0.16f), ink(accent), accent);
   }

   /** Light themes made of the same parts (accent darkened when it is too pale to read on white). */
   private static Tokens lightSet(int accent, int bg, int card, int raised, int line, int text, int muted, int faint, int well) {
      int a = ShellTheme.luminance(accent) > 0.5f ? Paint.mix(accent, 0xFF000000, 0.28f) : accent;
      return new Tokens(1f, bg, card, raised, line, text, muted, faint, well, 0xFFC4433C, 0xFFFFFFFF, 0xFFC9971F,
         a, Paint.alpha(a, 0.18f), ink(a), Paint.mix(a, 0xFF000000, 0.25f));
   }

   /** Theme by index (config misc.uiTheme = Theme ordinal). */
   public static Tokens of(int theme, int accent) {
      return switch (theme) {
         // Lily Pad: light and cartoony, dark 1px outlines and key bevels, turtle green (inspired by the Punchy look)
         case 1 -> lightSet(accent, 0xFFEDF3EC, 0xFFFAFDF9, 0xFFE4EDE2, 0xFF3F4D43, 0xFF1D2A21, 0xFF5F7065, 0xFFA3B2A7, 0xFF1C2620);
         // Lily Night: Lily Pad's dark twin, deep green with clearly visible outlines
         case 2 -> darkSet(accent, 0xFF101713, 0xFF17201A, 0xFF1F2A23, 0xFF3B4C40, 0xFFE6F0E7, 0xFF93A697, 0xFF5B6E60, 0xFF0A0F0C);
         // Cloud: clean neutral light, soft grey hairlines
         case 3 -> lightSet(accent, 0xFFF4F5F7, 0xFFFFFFFF, 0xFFECEEF1, 0xFFDDE0E5, 0xFF16181D, 0xFF6B7180, 0xFFB0B5BF, 0xFF1A1D22);
         // Midnight Turtle (default): near-black with a hint of green
         default -> darkSet(accent, 0xFF090B0A, 0xFF101412, 0xFF171C19, 0xFF222A25, 0xFFEEF2EF, 0xFF8F9D94, 0xFF56635A, 0xFF050706);
      };
   }

   private static int ink(int accent) {
      return ShellTheme.luminance(accent) > 0.45f ? Paint.mix(accent, 0xFF000000, 0.86f) : 0xFFFFFFFF;
   }

   private static Tokens lerp(Tokens a, Tokens b, float t) {
      return new Tokens(t, Paint.mix(a.bg, b.bg, t), Paint.mix(a.card, b.card, t), Paint.mix(a.raised, b.raised, t),
         Paint.mix(a.line, b.line, t), Paint.mix(a.text, b.text, t), Paint.mix(a.muted, b.muted, t),
         Paint.mix(a.faint, b.faint, t), Paint.mix(a.well, b.well, t), Paint.mix(a.danger, b.danger, t),
         Paint.mix(a.dangerInk, b.dangerInk, t), Paint.mix(a.gold, b.gold, t), Paint.mix(a.accent, b.accent, t),
         Paint.mix(a.accentWeak, b.accentWeak, t), t < 0.5f ? a.accentInk : b.accentInk,
         Paint.mix(a.accentText, b.accentText, t));
   }

   // ---- current theme -------------------------------------------------------------------------------------------

   private static Tokens cached, from, target;
   private static int targetTheme = -1, cachedAccent;
   private static long fadeStart;
   /** Set while a screen draws one region in a fixed theme (the Style guide shows both side by side). */
   private static Tokens forced;

   /** The theme to draw with this frame. Cheap: rebuilt only while fading or after the accent changed. */
   public static Tokens cur() {
      if (forced != null) return forced;
      TurtModConfig c = TurtModClient.getConfig();
      int theme = c == null ? 0 : Math.max(0, Math.min(Theme.values().length - 1, c.misc.uiTheme));
      int accent = ShellTheme.rawAccent();
      long now = System.nanoTime();
      if (target == null || theme != targetTheme || accent != cachedAccent) {
         Tokens next = of(theme, accent);
         // fade from what is on screen now (instant on first use, with Reduced Motion or for an accent change)
         from = target == null || Motion.reduced() || theme == targetTheme ? next : cached;
         target = next;
         targetTheme = theme;
         cachedAccent = accent;
         fadeStart = now;
      }
      float t = from == target ? 1f : Math.min(1f, (now - fadeStart) / 1e6f / THEME_FADE_MS);
      if (t >= 1f) from = target;
      float e = t * t * (3f - 2f * t);
      cached = t >= 1f ? target : lerp(from, target, e);
      return cached;
   }

   /** Draw with {@code t} until {@link #release()} (null = back to the player's theme). */
   public static void force(Tokens t) {
      forced = t;
   }

   public static void release() {
      forced = null;
   }

   /** Category colour for the module-card chip (Visual / HUD / Combat / Utility). */
   public static int category(String tab) {
      return switch (tab == null ? "" : tab) {
         case "Visual" -> 0xFF5AB8C4;
         case "HUD" -> 0xFFE3B65A;
         case "Combat" -> 0xFFE0675C;
         case "Utility" -> 0xFF8FB3CF;
         default -> 0xFF9AA5A0;
      };
   }

   // ---- derived colours -----------------------------------------------------------------------------------------

   /** The darker strip under a pressable face. */
   public int bevelOf(int face) {
      return Paint.mix(face, this.light > 0.5f ? 0xFF6E6248 : 0xFF000000, this.light > 0.5f ? 0.35f : 0.42f);
   }

   /** A face lit up for hover. */
   public int hoverOf(int face) {
      return Paint.mix(face, this.light > 0.5f ? 0xFF000000 : 0xFFFFFFFF, this.light > 0.5f ? 0.05f : 0.07f);
   }
}
