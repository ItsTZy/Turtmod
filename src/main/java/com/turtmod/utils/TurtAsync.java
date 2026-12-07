package com.turtmod.utils;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Shared background workers for TurtMod (instead of raw {@code new Thread} everywhere).
 * Daemon threads, so they never keep the game process alive on exit.
 */
public final class TurtAsync {
   private static final AtomicInteger IDS = new AtomicInteger();

   /** Disk / image decoding work. Never touch textures or the world from here. */
   public static final ExecutorService IO = Executors.newFixedThreadPool(2, r -> {
      Thread t = new Thread(r, "TurtMod-IO-" + IDS.incrementAndGet());
      t.setContextClassLoader(com.turtmod.TurtModClient.class.getClassLoader());   // knot loader: vanilla ServiceLoaders (address resolver) need it
      t.setDaemon(true);
      t.setPriority(Thread.NORM_PRIORITY - 1);
      return t;
   });

   /** Network calls (update check, capes, skins, Discord). Separate from IO so a slow connection can't
    *  hold up disk/image work like the menu background or gallery thumbnails. */
   public static final ExecutorService NET = Executors.newFixedThreadPool(2, r -> {
      Thread t = new Thread(r, "TurtMod-Net-" + IDS.incrementAndGet());
      t.setContextClassLoader(com.turtmod.TurtModClient.class.getClassLoader());   // knot loader: vanilla ServiceLoaders (address resolver) need it
      t.setDaemon(true);
      t.setPriority(Thread.NORM_PRIORITY - 1);
      return t;
   });

   /** One shared HTTP client with sane timeouts (the old code made a new client per request, no timeout). */
   public static final HttpClient HTTP = HttpClient.newBuilder()
      .connectTimeout(Duration.ofSeconds(8))
      .followRedirects(HttpClient.Redirect.NORMAL)
      // Own cached pool, NOT NET: callers block in send() on NET threads, and if the client also needed a
      // NET thread to finish the response, two waiting calls deadlocked the pool ("Loading your capes…" forever).
      .executor(Executors.newCachedThreadPool(r -> {
         Thread t = new Thread(r, "TurtMod-Http-" + IDS.incrementAndGet());
         t.setContextClassLoader(com.turtmod.TurtModClient.class.getClassLoader());
         t.setDaemon(true);
         return t;
      }))
      .build();

   /** Per-request timeout to use with {@link java.net.http.HttpRequest.Builder#timeout}. */
   public static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(15);

   private TurtAsync() {
   }
}
