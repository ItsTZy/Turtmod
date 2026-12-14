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
      // plain fields: written by the thread that runs the feature (render/tick = same thread), read by the menu
      // on that same thread. Volatile cost a memory barrier per write, ~10 writes per feature per frame.
      /** Exponential moving average of the cost in nanoseconds (about the last 100 calls). */
      public double avgNs;
      /** Highest single call in the current 5 s window, nanoseconds. */
      public long peakNs;
      public long calls;
      long peakWindowStart = System.nanoTime();
      long windowPeak;
      long windowSum, windowCount;
      int failStreak;
      boolean failing;
      volatile boolean tripped;
      public long errors;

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
      Stat s = STATS.get(name);   // plain read first: computeIfAbsent only the first time
      if (s == null) s = STATS.computeIfAbsent(name, Stat::new);
      run(s, r);
   }

   /** The stat for {@code name}, to keep and pass to {@link #run(Stat, Runnable)} (skips the map lookup). */
   public static Stat handle(String name) {
      return STATS.computeIfAbsent(name, Stat::new);
   }

   public static void run(Stat s, Runnable r) {
      String name = s.name;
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

   /** Dev: appends a ranked cost table to {@code turtmod_perf.txt} in the game dir. */
   public static void dump(String label, int fps) {
      StringBuilder sb = new StringBuilder("== ").append(label).append("  fps=").append(fps).append("  ").append(java.time.LocalTime.now()).append('\n');
      double total = 0;
      for (Stat st : snapshot()) {
         total += st.avgNs;
         sb.append(String.format(java.util.Locale.ROOT, "%-24s avg %8.2f us  peak %9.2f us  calls %d%n", st.name, st.avgNs / 1000.0, st.peakNs / 1000.0, st.calls));
      }
      sb.append(String.format(java.util.Locale.ROOT, "TOTAL avg per call-sum %.2f us%n%n", total / 1000.0));
      try {
         java.nio.file.Path f = net.fabricmc.loader.api.FabricLoader.getInstance().getGameDir().resolve("turtmod_perf.txt");
         java.nio.file.Files.writeString(f, sb, java.nio.file.StandardOpenOption.CREATE, java.nio.file.StandardOpenOption.APPEND);
      } catch (Exception e) {
         TurtLogger.error("perfdump: " + e);
      }
   }
}
