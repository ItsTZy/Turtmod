package com.turtmod.utils;

/**
 * Server TPS estimate from how often the world-time packet arrives (every 20 server ticks). Median of the last 5
 * gaps, capped at 20, so one late packet doesn't make it jump. -1 until there's enough data.
 */
public final class Tps {
   private static final long[] GAPS = new long[5];
   private static int n;
   private static long last;

   private Tps() {
   }

   /** Called on the network thread when a time packet arrives. */
   public static synchronized void onTimePacket() {
      long now = System.currentTimeMillis();
      if (last != 0) {
         long gap = now - last;
         if (gap > 200 && gap < 20_000) GAPS[n++ % GAPS.length] = gap;
      }
      last = now;
   }

   public static synchronized float tps() {
      if (n < 3 || System.currentTimeMillis() - last > 10_000) return -1;
      long[] g = java.util.Arrays.copyOf(GAPS, Math.min(n, GAPS.length));
      java.util.Arrays.sort(g);
      long median = g[g.length / 2];
      return Math.min(20f, 20f * 1000f / median);
   }

   public static synchronized void reset() {
      n = 0;
      last = 0;
   }
}
