package com.turtmod.ui.shell;

import com.turtmod.TurtModClient;
import com.turtmod.config.TurtModConfig;
import com.turtmod.ui.menu.Paint;
import com.turtmod.ui.menu.TurtMenuScreen;

/**
 * The one set of design values every TurtMod Shell screen uses: spacing, radii, text sizes and the accent.
 * The accent is the player's own colour (General › Appearance › Menu Accent Colour). {@link #refresh()} pushes
 * it into {@link TurtMenuScreen#ACCENT} so every TurtMod screen follows it; it is cheap and only re-derives
 * when the colour actually changed.
 */
public final class ShellTheme {
   private ShellTheme() {
   }

   // spacing scale
   public static final int S1 = 4, S2 = 8, S3 = 12, S4 = 16;
   public static final float CARD_R = 10f;
   // text sizes
   public static final float TITLE = 1.3f, BODY = 1f, CAPTION = 0.75f;

   public static final int DEFAULT_ACCENT = 0x36C46A;   // turtle green
   private static int lastRgb = Integer.MIN_VALUE;

   /** Re-reads the accent from the config and pushes the current kit theme into the menu colours (cheap). */
   public static void refresh() {
      refreshAccent();
      if (syncing) return;
      syncing = true;
      try {
         TurtMenuScreen.syncTokens(com.turtmod.ui.kit.Tokens.cur());
      } finally {
         syncing = false;
      }
   }

   private static boolean syncing;

   /** The player's accent straight from the config (ARGB), never theme-adjusted. */
   public static int rawAccent() {
      TurtModConfig c = TurtModClient.getConfig();
      return 0xFF000000 | ((c == null ? DEFAULT_ACCENT : c.misc.shellAccent) & 0xFFFFFF);
   }

   private static void refreshAccent() {
      TurtModConfig c = TurtModClient.getConfig();
      int rgb = (c == null ? DEFAULT_ACCENT : c.misc.shellAccent) & 0xFFFFFF;
      if (rgb == lastRgb) return;
      lastRgb = rgb;
      int argb = 0xFF000000 | rgb;
      TurtMenuScreen.ACCENT = argb;
      TurtMenuScreen.ACCENT_WEAK = 0x24000000 | rgb;
      TurtMenuScreen.ACCENT_INK = luminance(argb) > 0.45f ? Paint.mix(argb, 0xFF000000, 0.86f) : 0xFFFFFFFF;
   }

   public static int accent() {
      refresh();
      return TurtMenuScreen.ACCENT;
   }

   /** Relative brightness 0..1 of an ARGB colour. */
   public static float luminance(int argb) {
      float r = ((argb >> 16) & 255) / 255f, g = ((argb >> 8) & 255) / 255f, b = (argb & 255) / 255f;
      return 0.2126f * r + 0.7152f * g + 0.0722f * b;
   }
}
