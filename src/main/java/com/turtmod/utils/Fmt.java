package com.turtmod.utils;

/**
 * Allocation-light number formatting for per-frame HUD text. String.format parses its pattern and builds a Formatter
 * on every call (it showed up as the top per-frame cost in the HUD code); this writes digits into a StringBuilder.
 * Output matches String.format(Locale.ROOT, "%.Nf") for the values HUDs show (half-up rounding).
 */
public final class Fmt {
   private static final long[] POW = {1, 10, 100, 1000, 10000};

   public static StringBuilder num(StringBuilder sb, double v, int decimals) {
      if (Double.isNaN(v) || Double.isInfinite(v)) return sb.append(v);
      long scale = POW[Math.max(0, Math.min(4, decimals))];
      long r = Math.round(Math.abs(v) * scale);
      if (v < 0 && r != 0) sb.append('-');
      sb.append(r / scale);
      if (decimals > 0) {
         sb.append('.');
         String frac = Long.toString(r % scale);
         for (int i = frac.length(); i < decimals; i++) sb.append('0');
         sb.append(frac);
      }
      return sb;
   }

   public static String num(double v, int decimals) {
      return num(new StringBuilder(12), v, decimals).toString();
   }

   /** "a / b / c" with the same decimals each. */
   public static String triple(double a, double b, double c, int decimals) {
      StringBuilder sb = new StringBuilder(32);
      num(sb, a, decimals).append(" / ");
      num(sb, b, decimals).append(" / ");
      return num(sb, c, decimals).toString();
   }

   public static StringBuilder two(StringBuilder sb, long v) {
      if (v < 10 && v >= 0) sb.append('0');
      return sb.append(v);
   }

   private Fmt() {}
}
