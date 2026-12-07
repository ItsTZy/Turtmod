package com.turtmod.ui;

import java.awt.Color;

/**
 * Single source of truth for TurtMod's UI colours.
 *
 * <p>Historically the same colours were re-declared (as raw decimal {@code new Color(...)} literals)
 * in several older screens and
 * screens. That made re-theming a magic-number hunt across many files. Everything visual should now
 * reference these constants so a palette change happens in exactly one place.
 *
 * <p>Matches the TurtMod menu (ui/menu): dark neutral surfaces, hairline borders, one green accent.
 * (The old PANEL/BTN/SEARCH values were built without an alpha byte, so they were fully transparent.)
 */
public final class Palette {
   private Palette() {
   }

   // ── Brand accents (opaque) ────────────────────────────────────────────────
   /** Primary accent — turtle green. */
   public static final Color GREEN = new Color(0xFF7CC35A, true);
   /** Secondary accent — pink. */
   public static final Color PINK = new Color(0xFFA6D98A, true);   // softer second green (single-accent look)
   /** Primary readable text. */
   public static final Color TEXT = new Color(0xFFE9EDF1, true);

   // ── Surfaces ──────────────────────────────────────────────────────────────
   /** Panel / card background. */
   public static final Color PANEL_BG = new Color(0xF0121519, true);
   /** Panel / card border. */
   public static final Color PANEL_BORDER = new Color(0x24FFFFFF, true);
   /** Default button fill. */
   public static final Color BTN_BG = new Color(0xFF1A1E25, true);
   /** Button / row hover fill. */
   public static final Color BTN_HOVER = new Color(0xFF232A34, true);

   // ── Inputs ──────────────────────────────────────────────────────────────-─
   /** Search / text-field background. */
   public static final Color SEARCH_BG = new Color(0xFF1A1E25, true);
   /** Search / text-field idle border. */
   public static final Color SEARCH_BORDER = new Color(0x33FFFFFF, true);

   // ── Cards / rows ─────────────────────────────────────────────────────────-─
   /** Clean module-card surface (idle). */
   public static final Color CARD_BG = new Color(0xFF1A1E25, true);
   /** Module-card surface on hover. */
   public static final Color CARD_HOVER = new Color(0xFF232A34, true);
   /** Hairline card border. */
   public static final Color CARD_BORDER = new Color(255, 255, 255, 20);
   /** Dimmed label text (module is off). */
   public static final Color TEXT_MUTED = new Color(0xFF8D97A6, true);
   /** Toggle-switch track when off. */
   public static final Color TOGGLE_OFF = new Color(255, 255, 255, 38);
   /** Toggle-switch knob. */
   public static final Color TOGGLE_KNOB = new Color(245, 245, 248);

   // ── Helpers ────────────────────────────────────────────────────────────────
   /** Same colour at a new alpha (0-255). */
   public static Color alpha(Color c, int a) {
      return new Color(c.getRed(), c.getGreen(), c.getBlue(), Math.max(0, Math.min(255, a)));
   }

   /** A {@link TurtUITheme} built from the standard panel/accent colours. */
   public static TurtUITheme panelTheme() {
      return new TurtUITheme(PANEL_BG, PANEL_BORDER, TEXT, BTN_HOVER, GREEN);
   }

   /** A {@link TurtUITheme} for buttons (pink highlight). */
   public static TurtUITheme buttonTheme() {
      return new TurtUITheme(BTN_BG, PANEL_BORDER, TEXT, BTN_HOVER, GREEN);
   }
}
