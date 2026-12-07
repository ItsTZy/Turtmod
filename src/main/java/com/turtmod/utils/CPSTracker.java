package com.turtmod.utils;

/**
 * Clicks-per-second over an exact sliding 1-second window. Uses small primitive ring buffers
 * (no boxing / list churn per click) and prunes on read, so the value is precise every frame.
 */
public final class CPSTracker {
   private static final long WINDOW_MS = 1000L;
   private static final Ring LEFT = new Ring();
   private static final Ring RIGHT = new Ring();

   private CPSTracker() {
   }

   public static void onLeftClick() {
      LEFT.add(System.currentTimeMillis());
   }

   public static void onRightClick() {
      RIGHT.add(System.currentTimeMillis());
   }

   /** Kept for the tick loop; pruning now happens on read. */
   public static void tick() {
   }

   public static int getLeftCPS() {
      return LEFT.count(System.currentTimeMillis());
   }

   public static int getRightCPS() {
      return RIGHT.count(System.currentTimeMillis());
   }

   public static int getCombinedCPS() {
      long now = System.currentTimeMillis();
      return LEFT.count(now) + RIGHT.count(now);
   }

   private static final class Ring {
      private final long[] times = new long[128];
      private int head;   // next write index
      private int size;

      synchronized void add(long t) {
         times[head] = t;
         head = (head + 1) % times.length;
         if (size < times.length) {
            size++;
         }
      }

      synchronized int count(long now) {
         // drop entries older than the window (oldest are at the tail)
         while (size > 0) {
            int tail = (head - size + times.length) % times.length;
            if (now - times[tail] >= WINDOW_MS) {
               size--;
            } else {
               break;
            }
         }
         return size;
      }
   }
}
