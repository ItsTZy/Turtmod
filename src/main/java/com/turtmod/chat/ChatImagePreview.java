package com.turtmod.chat;

import com.turtmod.TurtModClient;
import com.turtmod.config.TurtModConfig;
import com.turtmod.mixin.client.ChatHudAccessor;
import com.turtmod.ui.menu.Paint;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.class_1011;
import net.minecraft.class_1043;
import net.minecraft.class_2960;
import net.minecraft.class_303;
import net.minecraft.class_310;
import net.minecraft.class_332;

/**
 * Chat Tweaks "Image Preview" (round 9, idea from ChatTweaks, made safer): hover a chat message with an image link
 * (or a "Saved screenshot as ....png" line) to see the picture; hold Shift for a bigger one.
 * Safety: only known image hosts unless "any host" is on, 5 MB download cap, 4096 px cap, 8 s timeout, at most 8
 * images kept (older ones are freed). Off by default: turning it on means images are downloaded from those links.
 */
public final class ChatImagePreview {
   private ChatImagePreview() {
   }

   private static final Pattern URL = Pattern.compile("https?://[^\\s<>\"]+");
   private static final Pattern SHOT = Pattern.compile("Saved screenshot as (\\S+\\.png)");
   private static final String[] HOSTS = {"i.imgur.com", "imgur.com", "cdn.discordapp.com", "media.discordapp.net", "i.redd.it",
      "i.gyazo.com", "media.tenor.com", "media.giphy.com", "i.giphy.com"};
   private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8)).followRedirects(HttpClient.Redirect.NORMAL).build();

   private record Img(class_2960 id, int w, int h) {
   }

   private static final Map<String, Object> CACHE = new LinkedHashMap<>(16, 0.75f, true);   // key -> Img, "loading" or "failed"
   private static int next;

   private static boolean on() {
      TurtModConfig c = TurtModClient.getConfig();
      return c != null && c.misc.enabled && c.hud.chatTweaksEnabled && c.hud.chatImagePreview;
   }

   /** Draws the preview for the chat line under the mouse (called after the chat screen renders). */
   public static void render(class_332 ctx, int sw, int sh, int mx, int my) {
      if (!on()) return;
      String line = hoveredText(mx, my);
      if (line == null) return;
      String key = null;
      Matcher shot = SHOT.matcher(line);
      if (shot.find()) key = "file:" + shot.group(1);
      else {
         Matcher m = URL.matcher(line);
         while (m.find()) {
            String u = m.group().replaceAll("[).,]+$", "");
            if (allowed(u)) { key = u; break; }
         }
      }
      if (key == null) return;
      Object st = CACHE.get(key);
      if (st == null) {
         CACHE.put(key, "loading");
         final String k = key;
         com.turtmod.utils.TurtAsync.IO.execute(() -> load(k));
         return;
      }
      if (!(st instanceof Img img)) {
         if ("loading".equals(st)) Paint.textScaled(ctx, class_310.method_1551().field_1772, "Loading image...", mx + 10, my - 14, 0.75f, 0xFFB7C0CC);
         return;
      }
      boolean big = (com.turtmod.config.TurtKeys.heldMods() & com.turtmod.config.TurtKeys.SHIFT) != 0;
      float maxW = big ? Math.min(320, sw - 20) : 140, maxH = big ? Math.min(220, sh - 20) : 100;
      float k = Math.min(maxW / img.w(), maxH / img.h());
      int w = Math.max(8, Math.round(img.w() * k)), h = Math.max(8, Math.round(img.h() * k));
      int x = Math.min(mx + 12, sw - w - 6), y = Math.max(6, my - h - 8);
      com.turtmod.ui.kit.PixelBox.round(ctx, x - 3, y - 3, w + 6, h + 6, 4, 0xF0121519);
      ctx.method_25293(net.minecraft.class_10799.field_56883, img.id(), x, y, 0, 0, w, h, img.w(), img.h(), img.w(), img.h(), -1);
   }

   private static boolean allowed(String url) {
      TurtModConfig c = TurtModClient.getConfig();
      String lower = url.toLowerCase(java.util.Locale.ROOT);
      boolean imageExt = lower.matches(".*\\.(png|jpe?g|gif)(\\?.*)?$");
      if (c != null && c.hud.chatImageAnyHost) return imageExt;
      try {
         String host = URI.create(url).getHost();
         if (host == null) return false;
         for (String h : HOSTS) if (host.equalsIgnoreCase(h)) return true;
      } catch (IllegalArgumentException ignored) {
      }
      return false;
   }

   private static void load(String key) {
      try {
         byte[] data;
         if (key.startsWith("file:")) {
            java.nio.file.Path p = class_310.method_1551().field_1697.toPath().resolve("screenshots").resolve(key.substring(5)).normalize();
            if (!p.startsWith(class_310.method_1551().field_1697.toPath().resolve("screenshots")) || java.nio.file.Files.size(p) > 20_000_000) throw new IllegalArgumentException("bad file");
            data = java.nio.file.Files.readAllBytes(p);
         } else {
            HttpRequest req = HttpRequest.newBuilder(URI.create(key)).timeout(Duration.ofSeconds(8)).header("User-Agent", "TurtMod").GET().build();
            HttpResponse<InputStream> res = HTTP.send(req, HttpResponse.BodyHandlers.ofInputStream());
            if (res.statusCode() / 100 != 2) throw new IllegalStateException("http " + res.statusCode());
            try (InputStream in = res.body()) {
               ByteArrayOutputStream out = new ByteArrayOutputStream();
               byte[] buf = new byte[8192];
               int n, total = 0;
               while ((n = in.read(buf)) > 0) {
                  total += n;
                  if (total > 5_000_000) throw new IllegalStateException("too big");
                  out.write(buf, 0, n);
               }
               data = out.toByteArray();
            }
         }
         // decode any common format with ImageIO (first frame of a GIF), cap the size, then hand PNG bytes to the game
         java.awt.image.BufferedImage bi = javax.imageio.ImageIO.read(new java.io.ByteArrayInputStream(data));
         if (bi == null || bi.getWidth() > 4096 || bi.getHeight() > 4096) throw new IllegalStateException("not an image");
         ByteArrayOutputStream png = new ByteArrayOutputStream();
         javax.imageio.ImageIO.write(bi, "png", png);
         byte[] bytes = png.toByteArray();
         class_310.method_1551().execute(() -> {
            try {
               class_1011 img = class_1011.method_49277(bytes);
               class_2960 id = class_2960.method_60655("turtmod", "chat_preview/" + (next++));
               class_310.method_1551().method_1531().method_4616(id, new class_1043(() -> "turtmod chat preview", img));
               CACHE.put(key, new Img(id, img.method_4307(), img.method_4323()));
               while (CACHE.size() > 8) {   // free the oldest
                  String oldest = CACHE.keySet().iterator().next();
                  Object o = CACHE.remove(oldest);
                  if (o instanceof Img old) class_310.method_1551().method_1531().method_4615(old.id());
               }
            } catch (Exception e) {
               CACHE.put(key, "failed");
            }
         });
      } catch (Exception e) {
         class_310.method_1551().execute(() -> CACHE.put(key, "failed"));
      }
   }

   /** Plain text of the chat message under the mouse (same layout maths as Ctrl+click copy), or null. */
   static String hoveredText(double mx, double my) {
      class_310 mc = class_310.method_1551();
      var chat = mc.field_1705.method_1743();
      ChatHudAccessor acc = (ChatHudAccessor) chat;
      List<class_303.class_7590> lines = acc.turtmod$visible();
      if (lines.isEmpty()) return null;
      double scale = (Double) mc.field_1690.method_42554().method_41753();
      double spacing = (Double) mc.field_1690.method_42546().method_41753();
      int rowH = (int) (mc.field_1772.field_2000 * (spacing + 1.0));
      int bottom = (int) Math.floor((mc.method_22683().method_4502() - 40) / scale);
      double cy = my / scale, cx = mx / scale;
      if (rowH <= 0 || cx < 0 || cx > net.minecraft.class_338.method_1806((Double) mc.field_1690.method_42556().method_41753()) + 12) return null;
      int row = (int) Math.floor((bottom - cy) / rowH);
      int idx = row + acc.turtmod$scroll();
      if (row < 0 || idx < 0 || idx >= lines.size() || row >= chat.method_1813()) return null;
      int start = idx;
      while (start > 0 && !lines.get(start).comp_898()) start--;
      int end = start + 1;
      while (end < lines.size() && !lines.get(end).comp_898()) end++;
      StringBuilder sb = new StringBuilder();
      for (int i = end - 1; i >= start; i--) lines.get(i).comp_896().accept((index, style, cp) -> { sb.appendCodePoint(cp); return true; });
      return sb.toString();
   }
}
