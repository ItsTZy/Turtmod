package com.turtmod.utils;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.class_1011;
import net.minecraft.class_1043;
import net.minecraft.class_2960;
import net.minecraft.class_310;
import net.minecraft.class_332;

/**
 * Small web image cache for menus (pack icons, gallery shots): downloads on the IO pool only when first drawn,
 * decodes any common format, shrinks it to at most {@code maxSide} px (so a 4K gallery shot costs a thumbnail's
 * memory), registers a texture, and frees the oldest when more than {@link #MAX} are held. Same pattern as the chat
 * image preview.
 */
public final class WebImages {
   private WebImages() {
   }

   private static final int MAX = 64;
   private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8)).followRedirects(HttpClient.Redirect.NORMAL).build();
   private record Img(class_2960 id, int w, int h) {
   }
   private static final Map<String, Object> CACHE = new LinkedHashMap<>(32, 0.75f, true);   // url -> Img / "loading" / "failed"
   private static int next;

   /** Draws the image fitted (cover) into the box; returns false while it is still loading / failed. */
   public static boolean draw(class_332 ctx, String url, int x, int y, int w, int h, int maxSide) {
      if (url == null || url.isBlank()) return false;
      Object st = CACHE.get(url);
      if (st == null) {
         CACHE.put(url, "loading");
         TurtAsync.IO.execute(() -> load(url, maxSide));
         return false;
      }
      if (!(st instanceof Img img)) return false;
      // cover: crop the longer side so the picture fills the box without stretching
      float sx = img.w() / (float) w, sy = img.h() / (float) h, s = Math.min(sx, sy);
      int cw = Math.round(w * s), ch = Math.round(h * s);
      int u = (img.w() - cw) / 2, v = (img.h() - ch) / 2;
      ctx.method_25293(net.minecraft.class_10799.field_56883, img.id(), x, y, u, v, w, h, cw, ch, img.w(), img.h(), -1);
      return true;
   }

   private static void load(String url, int maxSide) {
      try {
         HttpRequest req = HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(10)).header("User-Agent", "TurtMod").GET().build();
         HttpResponse<InputStream> res = HTTP.send(req, HttpResponse.BodyHandlers.ofInputStream());
         if (res.statusCode() / 100 != 2) throw new IllegalStateException("http " + res.statusCode());
         byte[] data;
         try (InputStream in = res.body()) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n, total = 0;
            while ((n = in.read(buf)) > 0) {
               total += n;
               if (total > 8_000_000) throw new IllegalStateException("too big");
               out.write(buf, 0, n);
            }
            data = out.toByteArray();
         }
         java.awt.image.BufferedImage bi = javax.imageio.ImageIO.read(new java.io.ByteArrayInputStream(data));
         if (bi == null) throw new IllegalStateException("not an image");
         int w = bi.getWidth(), h = bi.getHeight();
         float k = Math.min(1f, maxSide / (float) Math.max(w, h));
         if (k < 1f) {   // shrink big images once, here, so they never cost more than a thumbnail
            int nw = Math.max(1, Math.round(w * k)), nh = Math.max(1, Math.round(h * k));
            java.awt.image.BufferedImage sm = new java.awt.image.BufferedImage(nw, nh, java.awt.image.BufferedImage.TYPE_INT_ARGB);
            java.awt.Graphics2D g = sm.createGraphics();
            g.setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION, java.awt.RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g.drawImage(bi, 0, 0, nw, nh, null);
            g.dispose();
            bi = sm;
         }
         ByteArrayOutputStream png = new ByteArrayOutputStream();
         javax.imageio.ImageIO.write(bi, "png", png);
         byte[] bytes = png.toByteArray();
         class_310.method_1551().execute(() -> {
            try {
               class_1011 img = class_1011.method_49277(bytes);
               class_2960 id = class_2960.method_60655("turtmod", "web/" + (next++));
               class_310.method_1551().method_1531().method_4616(id, new class_1043(() -> "turtmod web image", img));
               CACHE.put(url, new Img(id, img.method_4307(), img.method_4323()));
               while (CACHE.size() > MAX) {
                  String oldest = CACHE.keySet().iterator().next();
                  Object o = CACHE.remove(oldest);
                  if (o instanceof Img old) class_310.method_1551().method_1531().method_4615(old.id());
               }
            } catch (Exception e) {
               CACHE.put(url, "failed");
            }
         });
      } catch (Exception e) {
         class_310.method_1551().execute(() -> CACHE.put(url, "failed"));
      }
   }
}
