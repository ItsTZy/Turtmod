package com.turtmod.utils;

import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import net.minecraft.class_2561;
import net.minecraft.class_310;
import net.minecraft.class_642;
import net.minecraft.class_644;

/**
 * Pings servers with vanilla's own pinger and records each answer in {@link PlayData}. Round 12 (ideas from Server
 * Pinger Fixer / PingFix / ServerPingFixer, own code):
 * <ul>
 * <li>one ping per address at a time, across every list (Refresh spam can't pile up pings);</li>
 * <li>a bounded pool (8 threads, idle threads exit) whose queue only ever holds one task per address; work queued by a
 * closed or refreshed list is skipped instead of run;</li>
 * <li>the address is looked up fresh on every ping (so a network/VPN change is picked up), and a host that can't be
 * resolved fails at once instead of waiting for the timeout;</li>
 * <li>no answer after 8 s = offline, then exactly one automatic retry (covers hosts whose first ping fails).</li>
 * </ul>
 * Call {@link #tick()} every tick and {@link #close()} when done.
 */
public final class ServerPing {
   private static final ThreadPoolExecutor POOL = new ThreadPoolExecutor(8, 8, 20, TimeUnit.SECONDS, new LinkedBlockingQueue<>(), r -> {
      Thread t = new Thread(r, "TurtMod server ping");
      t.setContextClassLoader(com.turtmod.TurtModClient.class.getClassLoader());   // knot loader: vanilla ServiceLoaders (address resolver) need it
      t.setDaemon(true);
      return t;
   });
   static {
      POOL.allowCoreThreadTimeOut(true);
   }
   /** Addresses with a worker task queued or running (shared by every ServerPing). */
   private static final Map<String, Boolean> IN_FLIGHT = new ConcurrentHashMap<>();
   private static final long TIMEOUT_MS = 8_000;

   /** Called on the client thread with the server and what changed (null when it didn't answer). */
   public interface Listener {
      void done(class_642 server, boolean online, PlayData.PingNews news);
   }

   private record Attempt(long started, boolean retry) {
   }

   private final class_644 pinger = new class_644();
   private final Map<class_642, Attempt> pending = new ConcurrentHashMap<>();
   private final Listener listener;
   private volatile int generation;

   public ServerPing(Listener listener) {
      this.listener = listener;
   }

   private static String key(class_642 s) {
      return s.field_3761.toLowerCase(Locale.ROOT).trim();
   }

   public boolean pinging(class_642 s) {
      return this.pending.containsKey(s);
   }

   public void ping(class_642 s) {
      this.ping(s, false);
   }

   private void ping(class_642 s, boolean retry) {
      if (s == null || s.field_3761 == null || this.pending.containsKey(s)) return;
      String key = key(s);
      for (class_642 o : this.pending.keySet()) if (key(o).equals(key)) return;   // same address already pending in this list
      this.pending.put(s, new Attempt(System.currentTimeMillis(), retry));
      s.method_55824(class_642.class_9083.field_47881);
      s.field_3757 = net.minecraft.class_5244.field_39003;
      s.field_3753 = net.minecraft.class_5244.field_39003;
      if (IN_FLIGHT.putIfAbsent(key, Boolean.TRUE) != null) return;   // a worker for this address is still busy: the timeout covers us
      int gen = this.generation;
      class_310 mc = class_310.method_1551();
      POOL.execute(() -> {
         try {
            if (gen != this.generation || !this.pending.containsKey(s)) return;   // list closed / refreshed while queued
            Optional<?> addr = net.minecraft.class_6370.field_33745.method_36907(net.minecraft.class_639.method_2950(s.field_3761));
            if (addr.isEmpty()) {   // fresh lookup failed: fail now, not after the timeout
               s.method_55824(class_642.class_9083.field_47882);
               s.field_3757 = class_2561.method_43470("Can't find this server's address");
               this.finish(s, false);
               return;
            }
            this.pinger.method_3003(s, () -> {
            }, () -> {
               s.method_55824(s.field_3756 == net.minecraft.class_155.method_16673().comp_4027()
                  ? class_642.class_9083.field_47884 : class_642.class_9083.field_47883);
               this.finish(s, true);
            }, net.minecraft.class_12239.method_75867(mc.field_1690.method_1639()));
         } catch (Exception e) {
            s.method_55824(class_642.class_9083.field_47882);
            s.field_3757 = class_2561.method_43470("Can't reach this server");
            this.finish(s, false);
         } finally {
            IN_FLIGHT.remove(key);
         }
      });
   }

   private void finish(class_642 s, boolean online) {
      Attempt a = this.pending.remove(s);
      if (a == null) return;
      if (!online && !a.retry()) {   // exactly one automatic retry
         int gen = this.generation;
         class_310.method_1551().execute(() -> {
            if (gen == this.generation) this.ping(s, true);
         });
         return;
      }
      String motd = online && s.field_3757 != null ? s.field_3757.getString() : null;
      String version = online && s.field_3760 != null ? s.field_3760.getString() : null;
      PlayData.PingNews news = PlayData.onPing(s.field_3761, online, s.field_3758, motd, version);
      class_310.method_1551().execute(() -> this.listener.done(s, online, news));
   }

   public void tick() {
      this.pinger.method_3000();
      long now = System.currentTimeMillis();
      for (Map.Entry<class_642, Attempt> e : this.pending.entrySet()) {
         if (now - e.getValue().started() > TIMEOUT_MS) {
            class_642 s = e.getKey();
            if (s.method_55825() == class_642.class_9083.field_47881) {
               s.method_55824(class_642.class_9083.field_47882);
               s.field_3757 = class_2561.method_43470("No answer from this server");
            }
            this.finish(s, false);
         }
      }
   }

   /** Refresh / close: forget everything in flight for this list; its queued work is skipped, not run. */
   public void close() {
      this.generation++;
      this.pinger.method_3004();
      this.pending.clear();
   }

   /** Debug: tasks waiting + running. */
   public static String poolState() {
      return "queued " + POOL.getQueue().size() + ", running " + POOL.getActiveCount() + ", in flight " + IN_FLIGHT.size();
   }
}
