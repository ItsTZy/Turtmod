package com.turtmod.cosmetics;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.class_1011;
import net.minecraft.class_1043;
import net.minecraft.class_2960;
import net.minecraft.class_310;

/**
 * Downloads cape texture PNGs (by URL) off-thread and registers them as GUI textures once ready, so the
 * cape grid can blit them. Mirrors {@link com.turtmod.cosmetics.skin.SkinLoader}: register only after the
 * image is fully decoded, on the render thread, so we never hand the renderer a half-loaded texture.
 */
public final class CapeTextureCache {

   /** A single cape's texture + its native dimensions (capes are 64x32, HD ones can be 64x64). */
   public static final class Entry {
      public volatile class_2960 id;
      public volatile int texW = 64;
      public volatile int texH = 32;
      volatile boolean loading;
      volatile boolean done;
      volatile long failedAt;
      volatile int fails;   // back off: 5 s, 10 s, 20 s ... up to 10 min between retries   // a failed download is retried after a few seconds instead of staying blank
   }

   private static final Map<String, Entry> CACHE = new ConcurrentHashMap<>();

   private CapeTextureCache() {
   }

   /** The texture entry for a cape URL; kicks off a download on first request. Never null. */
   public static Entry get(String url) {
      Entry e = CACHE.computeIfAbsent(url, u -> new Entry());
      if (e.done && e.id == null && !e.loading && System.currentTimeMillis() - e.failedAt > Math.min(600_000L, 5000L << Math.min(7, e.fails))) e.done = false;   // retry
      if (!e.done && !e.loading && url != null && !url.isEmpty()) {
         e.loading = true;
         com.turtmod.utils.TurtAsync.NET.execute(() -> download(url, e));
      }
      return e;
   }

   private static void download(String url, Entry e) {
      byte[] bytes = null;
      try {
         HttpResponse<byte[]> res = com.turtmod.utils.TurtAsync.HTTP.send(
            HttpRequest.newBuilder(URI.create(url)).timeout(com.turtmod.utils.TurtAsync.REQUEST_TIMEOUT).header("User-Agent", "TurtMod").GET().build(),
            HttpResponse.BodyHandlers.ofByteArray());
         if (res.statusCode() / 100 == 2) {
            bytes = res.body();
         }
      } catch (Exception ignored) {
      }
      final byte[] data = bytes;
      class_310 client = class_310.method_1551();
      if (client == null || data == null) {
         e.failedAt = System.currentTimeMillis();
         e.fails++;
         e.done = true;
         e.loading = false;
         return;
      }
      class_1011 decoded = null;
      try (java.io.ByteArrayInputStream in = new java.io.ByteArrayInputStream(data)) {   // decode here, off the render thread
         decoded = class_1011.method_4309(in);
      } catch (Exception ignored) {
      }
      if (decoded == null) {
         e.failedAt = System.currentTimeMillis();
         e.fails++;
         e.done = true;
         e.loading = false;
         return;
      }
      final class_1011 img = decoded;
      com.turtmod.utils.UploadQueue.add(() -> {   // GPU upload: one per tick, never mid-fight
         try {
            e.texW = img.method_4307();
            e.texH = img.method_4323();
            class_2960 id = class_2960.method_60655("turtmod", "cape/" + Math.abs(url.hashCode()));
            client.method_1531().method_4616(id, new class_1043(() -> "turtmod:cape", img));
            e.id = id;
            e.fails = 0;
         } catch (Exception ignored) {
            img.close();
            e.failedAt = System.currentTimeMillis();
            e.fails++;
         } finally {
            e.done = true;
            e.loading = false;
         }
      });
   }
}
