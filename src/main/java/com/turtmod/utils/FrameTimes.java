package com.turtmod.utils;

/**
 * Frame-time tracking (round 9): a ring buffer of the last ~10 s of frame times. Lows are worked out every 500 ms
 * and only while something asks for them (the FPS HUD with "1% Lows" on), so it costs nothing otherwise.
 * 1% low = the FPS of the slowest 1% of frames (1000 / 99th-percentile frame time).
 */
public final class FrameTimes {
   private static final int CAP = 4096;
   private static final float[] MS = new float[CAP];
   private static final long[] AT = new long[CAP];
   private static int head, size;
   private static long lastNs, lastCalc;
   private static int low1 = -1, low01 = -1;

   private FrameTimes() {
   }

   /** Call once per rendered frame. */
   public static void frame() {
      long now = System.nanoTime();
      if (lastNs != 0) {
         float ms = (now - lastNs) / 1e6f;
         if (ms > 0 && ms < 2000) {
            MS[head] = ms;
            AT[head] = now;
            head = (head + 1) % CAP;
            if (size < CAP) size++;
         }
      }
      lastNs = now;
   }

   /** FPS of the slowest 1% of frames in the last 10 s (-1 until there is enough data). */
   public static int low1() {
      update();
      return low1;
   }

   /** FPS of the slowest 0.1% of frames in the last 10 s. */
   public static int low01() {
      update();
      return low01;
   }

   private static void update() {
      long now = System.nanoTime();
      if (now - lastCalc < 500_000_000L) return;
      lastCalc = now;
      int n = 0;
      float[] window = new float[size];
      for (int i = 0; i < size; i++) {
         int idx = (head - 1 - i + CAP) % CAP;
         if (now - AT[idx] > 10_000_000_000L) break;
         window[n++] = MS[idx];
      }
      if (n < 30) {
         low1 = low01 = -1;
         return;
      }
      java.util.Arrays.sort(window, 0, n);   // ascending: slowest frames at the end
      float p99 = window[Math.min(n - 1, (int) Math.floor(n * 0.99))];
      float p999 = window[Math.min(n - 1, (int) Math.floor(n * 0.999))];
      low1 = Math.round(1000f / Math.max(0.01f, p99));
      low01 = Math.round(1000f / Math.max(0.01f, p999));
   }
}
