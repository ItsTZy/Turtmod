package com.turtmod.ui.kit;

import com.turtmod.TurtModClient;
import com.turtmod.config.TurtModConfig;
import com.turtmod.ui.Motion;
import com.turtmod.ui.menu.Paint;
import com.turtmod.ui.shell.ShellTheme;

/**
 * Every colour, size and timing of the "Turtle Flat" design system (see .claude/skills/turtmod-designer). Three
 * themes fill the same roles: Dark (default), Light and Glass (see-through: the game stays visible behind menus).
 * Neutrals carry a slight green-teal tint; the accent is the player's colour and means on / selected / primary only.
 * Screens never hard-code colours: they read {@link #cur()}.
 * Switching theme fades over {@link #THEME_FADE_MS} (instant with Reduced Motion).
 */
public final class Tokens {
   /** Menu look (General › Appearance › Menu Theme), saved as the ordinal in misc.uiTheme (old 5-theme values are migrated in ConfigManager). */
   public enum Theme {
      DARK("Dark"), LIGHT("Light"), GLASS("Glass");

      private final String label;

      Theme(String label) {
         this.label = label;
      }

      @Override
      public String toString() {
         return this.label;
      }
   }

   /** Menu style: how everything is drawn (the colours come from the Theme). */
   public enum UiStyle {
      PIXEL("Pixel"), SMOOTH("Smooth");

      private final String label;

      UiStyle(String label) {
         this.label = label;
      }

      @Override
      public String toString() {
         return this.label;
      }
   }

   /** Pixel style: pixel font, square corners, no shadows (the blocky, vanilla-menu look). */
   public static boolean pixel() {
      TurtModConfig c = TurtModClient.getConfig();
      return c == null || c.misc.uiStyle == 0;
   }

   /** The See-Through theme: clear glass panels, no blur, the game stays visible behind every TurtMod menu. */
   public static boolean seeThrough() {
      TurtModConfig c = TurtModClient.getConfig();
      return c != null && c.misc.uiTheme == Theme.GLASS.ordinal();
   }

   // spacing / sizes (GUI px)
   public static final int S1 = 4, S2 = 8, S3 = 12, S4 = 16, S6 = 24, S8 = 32;
   /** Flat design: no bevel under pressable things (kept as a constant so older layout maths still adds up). */
   public static final int BEVEL = 0, BEVEL_PRESSED = 0;
   public static final int TOGGLE_W = 30, TOGGLE_H = 14;
   // motion (ms)
   public static final int HOVER_MS = com.turtmod.ui.Motion.HOVER_MS, PRESS_MS = 0, OPEN_MS = com.turtmod.ui.Motion.OPEN_MS, CLOSE_MS = com.turtmod.ui.Motion.CLOSE_MS, TOAST_MS = com.turtmod.ui.Motion.TOAST_MS, THEME_FADE_MS = 300;

   /**
    * Turtle Flat v2 layers (darkest to lightest on Dark): bg = page, {@link #chrome} = sidebar / title strips, card =
    * surface (tiles, groups), raised = control (buttons, fields), well = input / inset. line = text at 10 % (structure),
    * {@link #lineStrong} = text at 42 % (control outlines), {@link #hover} / {@link #press} = text washes 8 % / 14 %.
    */
   public final int bg, card, raised, line, text, muted, faint, well, danger, dangerInk, gold;
   public final int chrome, lineStrong, hover, press;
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
      this.chrome = Paint.mix(bg, card, 0.5f) | (Math.max(bg >>> 24, card >>> 24) << 24);
      this.lineStrong = (text & 0xFFFFFF) | (0x6B << 24);
      this.hover = (text & 0xFFFFFF) | (0x14 << 24);
      this.press = (text & 0xFFFFFF) | (0x24 << 24);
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
         //                       page        surface     control     line(10%)   text        muted       faint       well
         case 1 -> lightSet(accent, 0xFFE9EFEC, 0xFFFFFFFF, 0xFFF4F7F5, 0x2215201B, 0xFF15201B, 0xFF4A5A53, 0xFF73827B, 0xFFE1E8E4);
         // Glass: Dark made of clear glass, brighter text so it reads over the game
         case 2 -> darkSet(accent, 0x8C0E1412, 0x66161E1B, 0x801A2420, 0x18FFFFFF, 0xFFFFFFFF, 0xFFCCD7D1, 0xFF9DAAA3, 0x991D2622);
         default -> darkSet(accent, 0xFF0F1513, 0xFF161E1B, 0xFF19221E, 0x1AD6EFE3, 0xFFD6EFE3, 0xFFA3B6AC, 0xFF7C8E85, 0xFF1D2622);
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
      return Paint.mix(face, this.text | 0xFF000000, 0.08f) & 0xFFFFFF | (face & 0xFF000000);
   }
}
