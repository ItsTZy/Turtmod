package com.turtmod.utils;

import java.util.ArrayDeque;

/**
 * GPU texture uploads from background work (capes, gallery thumbnails), spread out: at most one per client tick,
 * and in a world only while {@link Calm#now()} (a fight never gets a hitch from a cape loading). A job waiting more
 * than 5 s runs anyway so nothing is stuck forever. Render thread only (add from anywhere: it hops over).
 */
public final class UploadQueue {
   private static final ArrayDeque<Object[]> JOBS = new ArrayDeque<>();   // {Runnable, Long queuedAt}

   private UploadQueue() {
   }

   public static void add(Runnable upload) {
      net.minecraft.class_310 mc = net.minecraft.class_310.method_1551();
      if (mc == null) return;
      mc.execute(() -> JOBS.add(new Object[]{upload, System.currentTimeMillis()}));
   }

   /** Called once per client tick. */
   public static void tick() {
      Object[] j = JOBS.peek();
      if (j == null) return;
      if (!Calm.now() && System.currentTimeMillis() - (Long) j[1] < 5000L) return;
      JOBS.poll();
      Guard.run("uploads", (Runnable) j[0]);
   }
}
