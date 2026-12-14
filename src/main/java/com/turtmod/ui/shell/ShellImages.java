package com.turtmod.ui.shell;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.class_1011;
import net.minecraft.class_1043;
import net.minecraft.class_2960;
import net.minecraft.class_310;

/**
 * Lazy image cache for Shell screens (server favicons, world icons). A texture is made the first time a card needs
 * it and kept in an LRU (160 pictures); evicted textures are released. Screens call {@link #releaseAll()} when
 * they close, so nothing stays in memory after you leave the menus.
 */
public final class ShellImages {
   private ShellImages() {
   }

   /**
    * Loaded pictures kept at once. Must stay well above what one screen draws (a server list shows an icon AND a
    * picture per server): at 48 a long list evicted its own icons every frame and re-made them, so icons glitched.
    */
   private static final int MAX = 160;
   /** "No picture" markers are free; only this many are kept. */
   private static final int MAX_NONE = 1024;
   private static int images;
   private static final Object NONE = new Object();
   /** key -> class_2960 or NONE (no image), oldest first. */
   private static final Map<String, Object> CACHE = new LinkedHashMap<>(64, 0.75f, true);
   private static int seq;

   private static final Map<class_2960, int[]> DIMS = new java.util.HashMap<>();

   /**
    * Draws an image from this cache filling {x,y,w,h}, cropped to keep its shape (like CSS "cover").
    * {@code tint} = ARGB multiplier (-1 = as is).
    */
   public static void drawCover(net.minecraft.class_332 ctx, class_2960 id, float x, float y, float w, float h, int tint) {
      int[] d = DIMS.getOrDefault(id, new int[]{64, 64});
      float ia = d[0] / (float) d[1], ta = w / Math.max(1f, h);
      // whole-pixel crop, inset half a texel so sampling never wraps to the opposite edge (the 1 px line)
      int rw = d[0], rh = d[1];
      if (ia > ta) rw = Math.max(1, Math.min(d[0], Math.round(d[1] * ta)));
      else rh = Math.max(1, Math.min(d[1], Math.round(d[0] / ta)));
      float u = (d[0] - rw) / 2 + 0.5f, v = (d[1] - rh) / 2 + 0.5f;
      // Place it on DEVICE pixels, rounded exactly like Paint.round / cornerMask. The old (int) GUI-unit truncation put
      // the picture up to one GUI unit (2-3 px) above/left of its rounded card -> the thin line above pictures.
      float s = com.turtmod.ui.menu.Paint.px();
      int X = Math.round(x * s), Y = Math.round(y * s), W = Math.round((x + w) * s) - X, H = Math.round((y + h) * s) - Y;
      if (W <= 0 || H <= 0) return;
      ctx.method_51448().pushMatrix();
      ctx.method_51448().scale(1f / s, 1f / s);
      ctx.method_25293(net.minecraft.class_10799.field_56883, id, X, Y, u, v, W, H, Math.max(1, rw - 1), Math.max(1, rh - 1), d[0], d[1], tint);
      ctx.method_51448().popMatrix();
   }

   /**
    * A picture as the FULL background of a card: fills the card (inset {@code inset} so the card's own colour frames
    * it), rounded with the card colour, and darkened left-to-right so text on the left stays readable.
    */
   public static void fullBackdrop(net.minecraft.class_332 ctx, class_2960 id, float x, float y, float w, float h, float inset, float radius, int bg, int tint) {
      if (id == null || w < 8 || h < 8) return;
      float ix = x + inset, iy = y + inset, iw = w - inset * 2, ih = h - inset * 2;
      drawCover(ctx, id, ix, iy, iw, ih, tint);
      int rgb = bg & 0x00FFFFFF;
      float lw = iw * 0.62f;
      // light theme: a pale scrim only behind the text, the picture's right side stays clear (no washed-out look)
      boolean light = com.turtmod.ui.kit.Tokens.cur().light > 0.5f;
      int edge = light ? 0x00000000 : 0x50000000;
      com.turtmod.ui.menu.Paint.hGradient(ctx, ix, iy, lw, ih, (light ? 0xC8000000 : 0xD8000000) | rgb, edge | rgb);
      if (!light) com.turtmod.ui.menu.Paint.rect(ctx, ix + lw, iy, iw - lw, ih, 0x50000000 | rgb);
      com.turtmod.ui.kit.PixelBox.cornerMask(ctx, ix, iy, iw, ih, radius, bg);
   }

   private static class_2960 put(String key, class_1011 img) {
      class_2960 id = class_2960.method_60655("turtmod", "shell/" + Integer.toHexString(key.hashCode()) + "_" + (seq++));
      DIMS.put(id, new int[]{img.method_4307(), img.method_4323()});
      class_310.method_1551().method_1531().method_4616(id, new class_1043(() -> "turtmod shell image", img));
      Object prev = CACHE.put(key, id);
      if (prev instanceof class_2960 pid && !pid.equals(id)) {
         class_310.method_1551().method_1531().method_4615(pid);
         DIMS.remove(pid);
      } else {
         images++;
      }
      java.util.Iterator<Map.Entry<String, Object>> it = CACHE.entrySet().iterator();
      while ((images > MAX || CACHE.size() - images > MAX_NONE) && it.hasNext()) {   // oldest first
         Map.Entry<String, Object> old = it.next();
         boolean isImg = old.getValue() instanceof class_2960;
         if (isImg ? images <= MAX : CACHE.size() - images <= MAX_NONE) continue;
         if (old.getKey().equals(key)) continue;
         if (old.getValue() instanceof class_2960 oid) {
            class_310.method_1551().method_1531().method_4615(oid);
            DIMS.remove(oid);
            images--;
         }
         it.remove();
      }
      return id;
   }

   /** A server's favicon from the saved server list (servers.dat), or null. */
   public static class_2960 serverIcon(String address, byte[] favicon) {
      if (address == null) return null;
      String key = "srv:" + address.toLowerCase(Locale.ROOT) + ":" + (favicon == null ? 0 : java.util.Arrays.hashCode(favicon));
      Object o = CACHE.get(key);
      if (o != null) return o instanceof class_2960 id ? id : null;
      if (favicon == null) {
         CACHE.put(key, NONE);
         return null;
      }
      try {
         return put(key, class_1011.method_49277(favicon));
      } catch (Exception e) {
         CACHE.put(key, NONE);
         return null;
      }
   }

   /** A world's picture: TurtMod's thumbnail if there is one, else the world's own icon.png, else null. */
   public static class_2960 worldIcon(String folder) {
      if (folder == null) return null;
      String key = "world:" + folder;
      Object o = CACHE.get(key);
      if (o != null) return o instanceof class_2960 id ? id : null;
      Path dir = FabricLoader.getInstance().getGameDir().resolve("saves").resolve(folder);
      for (String name : new String[]{"turtmod_thumb.png", "icon.png"}) {
         Path p = dir.resolve(name);
         if (!Files.isRegularFile(p)) continue;
         try (InputStream in = Files.newInputStream(p)) {
            return put(key, class_1011.method_4309(in));
         } catch (Exception ignored) {
         }
      }
      CACHE.put(key, NONE);
      return null;
   }

   /**
    * A picture as a soft backdrop on the right of a card: drawn at low opacity, faded into the card colour on its left
    * and rounded with the card colour (bg must be the colour actually under it).
    */
   public static void backdrop(net.minecraft.class_332 ctx, class_2960 id, float x, float y, float w, float h, float radius, int bg, int tint) {
      if (id == null || w < 8 || h < 8) return;
      drawCover(ctx, id, x, y, w, h, tint);
      com.turtmod.ui.menu.Paint.hGradient(ctx, x, y, Math.min(w, Math.max(24, w * 0.6f)), h, bg, bg & 0x00FFFFFF);
      com.turtmod.ui.kit.PixelBox.cornerMask(ctx, x, y, w, h, radius, bg);
   }

   /** A server's TurtMod picture (config/turtmod/server-pictures), or null. */
   public static class_2960 serverPicture(String address) {
      if (address == null) return null;
      com.turtmod.config.TurtModConfig c = com.turtmod.TurtModClient.getConfig();
      if (c == null || !c.misc.serverPictures) return null;
      String addr = address.toLowerCase(Locale.ROOT).trim();
      String key = "serverpic:" + addr;
      Object o = CACHE.get(key);
      if (o != null) return o instanceof class_2960 id ? id : null;
      Path p = com.turtmod.utils.WorldThumbs.serverDir().resolve(com.turtmod.utils.WorldThumbs.serverFile(addr));
      if (Files.isRegularFile(p)) {
         try (InputStream in = Files.newInputStream(p)) {
            return put(key, class_1011.method_4309(in));
         } catch (Exception ignored) {
         }
      }
      CACHE.put(key, NONE);
      return null;
   }

   /** Pixel size of a loaded image, or null. */
   public static int[] dims(class_2960 id) {
      return DIMS.get(id);
   }

   public static void invalidatePrefix(String prefix) {
      for (String k : new java.util.ArrayList<>(CACHE.keySet())) if (k.startsWith(prefix)) invalidate(k);
   }

   /** Forget one entry (e.g. after a new thumbnail was written). */
   public static void invalidate(String key) {
      Object o = CACHE.remove(key);
      if (o instanceof class_2960 id) {
         images--;
         class_310.method_1551().method_1531().method_4615(id);
         DIMS.remove(id);
      }
   }

   public static void releaseAll() {
      for (Object o : CACHE.values()) if (o instanceof class_2960 id) class_310.method_1551().method_1531().method_4615(id);
      CACHE.clear();
      images = 0;
      DIMS.clear();
   }
}
