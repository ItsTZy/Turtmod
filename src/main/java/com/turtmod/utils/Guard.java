package com.turtmod.utils;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * One safety net for every TurtMod feature that runs each tick or frame.
 * <ul>
 *   <li>A feature that throws never breaks the game or the other features.</li>
 *   <li>Its error is logged ONCE (with a stack trace) when it starts failing, and once more when it recovers.</li>
 *   <li>If it keeps failing ({@link #TRIP_AFTER} calls in a row), Guard pauses just that feature until the game
 *       restarts and shows a small toast. Your saved settings are never changed.</li>
 *   <li>Each feature's cost is measured (moving average + recent peak) for the Performance page.</li>
 * </ul>
 * Out-of-memory is rethrown: pretending it didn't happen would only make things worse.
 */
public final class Guard {
   /** Consecutive failing calls before a feature is paused. ~4 s of frames at 60 FPS, ~10 s of ticks. */
   public static final int TRIP_AFTER = 200;

   public static final class Stat {
      public final String name;
      /** Exponential moving average of the cost in nanoseconds (about the last 100 calls). */
      public volatile double avgNs;
      /** Highest single call in the current 5 s window, nanoseconds. */
      public volatile long peakNs;
      public volatile long calls;
      volatile long peakWindowStart = System.nanoTime();
      volatile long windowPeak;
      volatile long windowSum, windowCount;
      volatile int failStreak;
      volatile boolean failing;
      volatile boolean tripped;
      public volatile long errors;

      Stat(String name) {
         this.name = name;
      }

      public boolean tripped() {
         return this.tripped;
      }
   }

   private static final Map<String, Stat> STATS = new ConcurrentHashMap<>();

   private Guard() {
   }

   /** Runs {@code r} safely under {@code name}. */
   public static void run(String name, Runnable r) {
      Stat s = STATS.computeIfAbsent(name, Stat::new);
      if (s.tripped) return;
      long t0 = System.nanoTime();
      try {
         r.run();
         if (s.failing) {
            s.failing = false;
            TurtLogger.info("Feature '" + name + "' is working again.");
         }
         s.failStreak = 0;
      } catch (OutOfMemoryError oom) {
         throw oom;
      } catch (Throwable t) {
         s.errors++;
         s.failStreak++;
         if (!s.failing) {
            s.failing = true;
            TurtLogger.error("Feature '" + name + "' threw (suppressed to protect the game): " + t);
            org.slf4j.LoggerFactory.getLogger("TurtMod").error("Stack trace for feature '" + name + "'", t);
         }
         if (s.failStreak >= TRIP_AFTER) trip(s);
      } finally {
         long dt = System.nanoTime() - t0;
         s.calls++;
         // average over the last 5 s window; the first 30 calls (class loading, first-frame setup) are not counted
         if (s.calls > 30) {
            s.windowSum += dt;
            s.windowCount++;
         }
         long now = t0 + dt;
         if (now - s.peakWindowStart > 5_000_000_000L) {
            s.peakNs = s.windowPeak;
            if (s.windowCount > 0) s.avgNs = s.windowSum / (double) s.windowCount;
            s.windowSum = 0;
            s.windowCount = 0;
            s.windowPeak = 0;
            s.peakWindowStart = now;
         }
         if (dt > s.windowPeak) s.windowPeak = dt;
         if (dt > s.peakNs) s.peakNs = dt;
      }
   }

   private static void trip(Stat s) {
      s.tripped = true;
      TurtLogger.error("Feature '" + s.name + "' kept failing and was paused until restart. Please report this with your log.");
      try {
         com.turtmod.hud.ModuleToastFeature.notify("Paused after errors: " + s.name, false);
      } catch (Throwable ignored) {
      }
   }

   /** All measured features, most expensive first (for the Performance page). */
   public static List<Stat> snapshot() {
      List<Stat> out = new ArrayList<>(STATS.values());
      out.sort((a, b) -> Double.compare(b.avgNs, a.avgNs));
      return out;
   }
}
