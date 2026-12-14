package com.turtmod.ui;

import com.turtmod.TurtModClient;
import com.turtmod.config.ConfigManager;
import com.turtmod.config.TurtModConfig;
import com.turtmod.utils.TurtAsync;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import javax.imageio.ImageIO;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.class_1011;
import net.minecraft.class_1043;
import net.minecraft.class_10799;
import net.minecraft.class_156;
import net.minecraft.class_2960;
import net.minecraft.class_310;
import net.minecraft.class_332;

/**
 * Custom main-menu background (Lunar-style): pictures from config/turtmod/backgrounds and/or the screenshots
 * folder, drawn full-screen instead of the panorama, cropped to fill (never stretched) with an optional slow zoom.
 *
 * Performance: nothing touches the disk per frame. The folders are only re-listed (off-thread) when a folder's
 * modified time changes (checked every 2 s), the current file is cached, and images are decoded off-thread at
 * screen size with a bulk pixel copy. The old texture is freed when the picture changes.
 */
public final class MenuBackground {
   private static final class_2960 TEX = class_2960.method_60655("turtmod", "menu_background");
   /** Built-in picture shown when the user has no pictures of their own (1920x1080, in the jar). */
   private static final class_2960 DEFAULT_TEX = class_2960.method_60655("turtmod", "textures/gui/menu_background.png");
   private static final int DEFAULT_W = 1920, DEFAULT_H = 1080;
   private static final long START = System.nanoTime();

   // listing (written on the main thread only)
   private static File[] images = new File[0];
   private static long lastCheck;
   private static String dirStamp = "";
   private static volatile boolean scanning;
   private static boolean randomPicked;

   // current picture
   private static File current;
   private static String currentFor;   // cfg value + listing identity it was resolved from

   // texture
   private static File loadedFile;
   private static boolean loading;
   private static boolean ready;
   private static int texW, texH;

   private MenuBackground() {
   }

   public static Path folder() {
      return FabricLoader.getInstance().getConfigDir().resolve("turtmod").resolve("backgrounds");
   }

   private static File screenshotsDir() {
      return new File(class_310.method_1551().field_1697, "screenshots");
   }

   private static TurtModConfig.MenuBackgroundSource source(TurtModConfig cfg) {
      return cfg == null || cfg.misc.menuBackgroundSource == null ? TurtModConfig.MenuBackgroundSource.BOTH : cfg.misc.menuBackgroundSource;
   }

   /** Cached picture list. Cheap: at most two directory stats every 2 s; the real listing runs off-thread. */
   public static File[] images() {
      long now = System.currentTimeMillis();
      if (now - lastCheck >= 2000L && !scanning) {
         lastCheck = now;
         TurtModConfig cfg = TurtModClient.getConfig();
         TurtModConfig.MenuBackgroundSource src = source(cfg);
         File own = folder().toFile(), shots = screenshotsDir();
         String stamp = src + "|" + own.lastModified() + "|" + shots.lastModified();
         if (!stamp.equals(dirStamp)) {
            scanning = true;
            TurtAsync.IO.execute(() -> {
               File[] found = scan(src, own, shots);
               class_310.method_1551().execute(() -> {
                  images = found;
                  dirStamp = stamp;
                  currentFor = null;   // re-resolve the current picture
                  scanning = false;
               });
            });
         }
      }
      return images;
   }

   private static File[] list(File dir) {
      File[] files = dir.listFiles((d, n) -> {
         String l = n.toLowerCase(Locale.ROOT);
         return l.endsWith(".png") || l.endsWith(".jpg") || l.endsWith(".jpeg");
      });
      return files == null ? new File[0] : files;
   }

   /** Backgrounds folder (by name) then screenshots (newest first). Runs off-thread. */
   private static File[] scan(TurtModConfig.MenuBackgroundSource src, File own, File shots) {
      try {
         Files.createDirectories(own.toPath());
      } catch (Exception ignored) {
      }
      List<File> out = new ArrayList<>();
      if (src != TurtModConfig.MenuBackgroundSource.SCREENSHOTS) {
         File[] f = list(own);
         Arrays.sort(f, Comparator.comparing(File::getName));
         out.addAll(Arrays.asList(f));
      }
      if (src != TurtModConfig.MenuBackgroundSource.FOLDER) {
         File[] f = list(shots);
         long[] mod = new long[f.length];
         Integer[] idx = new Integer[f.length];
         for (int i = 0; i < f.length; i++) { mod[i] = f[i].lastModified(); idx[i] = i; }
         Arrays.sort(idx, (a, b) -> Long.compare(mod[b], mod[a]));
         for (Integer i : idx) out.add(f[i]);
      }
      return out.toArray(new File[0]);
   }

   private static File current(TurtModConfig cfg) {
      File[] all = images();
      if (all.length == 0) return null;
      if (cfg.misc.menuBackgroundRandom && !randomPicked) {
         randomPicked = true;   // once per game launch
         cfg.misc.menuBackgroundFile = all[new java.util.Random().nextInt(all.length)].getAbsolutePath();
         currentFor = null;
      }
      String want = cfg.misc.menuBackgroundFile + "#" + System.identityHashCode(all);
      if (want.equals(currentFor) && current != null) return current;
      currentFor = want;
      current = all[0];
      for (File f : all) {
         if (f.getAbsolutePath().equals(cfg.misc.menuBackgroundFile) || f.getName().equals(cfg.misc.menuBackgroundFile)) {
            current = f;
            break;
         }
      }
      return current;
   }

   /** Switches to the next picture. */
   public static void next() {
      TurtModConfig cfg = TurtModClient.getConfig();
      File[] all = images();
      if (cfg == null || all.length == 0) return;
      File cur = current(cfg);
      int idx = 0;
      for (int i = 0; i < all.length; i++) {
         if (all[i].equals(cur)) idx = i;
      }
      cfg.misc.menuBackgroundFile = all[(idx + 1) % all.length].getAbsolutePath();
      currentFor = null;
      ConfigManager.save(cfg);
   }

   /** Jumps to a random picture (never the same one twice in a row when there are 2+). */
   public static void random() {
      TurtModConfig cfg = TurtModClient.getConfig();
      File[] all = images();
      if (cfg == null || all.length == 0) return;
      File cur = current(cfg);
      File pick = cur;
      java.util.Random rnd = new java.util.Random();
      for (int i = 0; i < 8 && (pick == cur || pick == null) && all.length > 1; i++) pick = all[rnd.nextInt(all.length)];
      if (pick == null) pick = all[0];
      cfg.misc.menuBackgroundFile = pick.getAbsolutePath();
      currentFor = null;
      ConfigManager.save(cfg);
   }

   /** Called when the source option changes so the list refreshes right away. */
   public static void invalidate() {
      lastCheck = 0;
      dirStamp = "";
   }

   public static void openFolder() {
      try {
         Files.createDirectories(folder());
         class_156.method_668().method_672(folder().toFile());
      } catch (Exception ignored) {
      }
   }

   private static boolean ensureLoaded(File f) {
      if (f != loadedFile && !loading) load(f);
      return ready && f == loadedFile;
   }

   private static long slideAt;

   /** Draws the background; returns false (panorama stays) when off or no image is available. */
   public static boolean render(class_332 ctx, int screenW, int screenH) {
      TurtModConfig cfg = TurtModClient.getConfig();
      if (cfg != null && cfg.misc.menuBackground360 && Panorama360.render(ctx, screenW, screenH)) return true;   // your own spinning 360 view
      if (cfg == null || !cfg.misc.menuBackgroundEnabled) return false;
      File f = current(cfg);
      if (f == null) {
         drawZoomed(ctx, cfg, screenW, screenH, DEFAULT_TEX, DEFAULT_W, DEFAULT_H);
         return true;
      }
      if (cfg.misc.menuBackgroundSlideSeconds > 0) {   // slideshow
         long now = System.currentTimeMillis();
         if (slideAt == 0L) slideAt = now;
         else if (now - slideAt > cfg.misc.menuBackgroundSlideSeconds * 1000L && !loading) {
            if (fadeOutAt == 0L) fadeOutAt = now;   // fade to dark first, then switch
            if (now - fadeOutAt >= FADE_MS) {
               fadeOutAt = 0L;
               slideAt = now;
               fadeInAt = -1L;   // starts once the new picture is ready
               next();
               f = current(cfg);
            }
         }
      }
      if (!ensureLoaded(f) && !ready) {
         ctx.method_25294(0, 0, screenW, screenH, 0xFF0B0E12);   // dark while the first image decodes
         return true;
      }
      drawZoomed(ctx, cfg, screenW, screenH, TEX, texW, texH);
      long now2 = System.currentTimeMillis();
      float dark = 0f;
      if (fadeOutAt != 0L) dark = Math.min(1f, (now2 - fadeOutAt) / (float) FADE_MS);
      if (fadeInAt == -1L && !loading) fadeInAt = now2;
      if (fadeInAt > 0L) {
         float k = (now2 - fadeInAt) / (float) (FADE_MS * 2);
         if (k >= 1f) fadeInAt = 0L;
         else dark = Math.max(dark, 1f - k);
      }
      if (fadeInAt == -1L) dark = 1f;
      if (dark > 0.003f) ctx.method_25294(0, 0, screenW, screenH, ((int) (dark * 235) << 24) | 0x0B0E12);
      return true;
   }

   private static final long FADE_MS = 450L;
   private static long fadeOutAt, fadeInAt;

   private static void drawZoomed(class_332 ctx, TurtModConfig cfg, int screenW, int screenH, class_2960 tex, int tw, int th) {
      float zoom = 1f, pan = 0f;
      if (cfg.misc.menuBackgroundZoom) {
         double t = (System.nanoTime() - START) / 1e9;
         zoom = 1.04f + 0.03f * (float) Math.sin(t * 2 * Math.PI / 40.0);   // 40 s breathing zoom
         pan = (float) Math.sin(t * 2 * Math.PI / 90.0) * screenW * 0.015f;   // and a slow 90 s side drift (stays inside the zoom margin)
      }
      ctx.method_51448().pushMatrix();
      ctx.method_51448().translate(screenW / 2f + pan, screenH / 2f);
      ctx.method_51448().scale(zoom, zoom);
      ctx.method_51448().translate(-screenW / 2f, -screenH / 2f);
      blitCover(ctx, tex, tw, th, 0, 0, screenW, screenH);
      ctx.method_51448().popMatrix();
      ctx.method_25296(0, screenH / 2, screenW, screenH, 0x00000000, 0x66000000);   // keep buttons readable
      int dark = Math.max(0, Math.min(80, cfg.misc.menuBackgroundDarkenPercent));
      if (dark > 0) ctx.method_25294(0, 0, screenW, screenH, Math.round(dark * 2.55f) << 24);
   }

   private static void blitCover(class_332 ctx, int x, int y, int w, int h) {
      blitCover(ctx, TEX, texW, texH, x, y, w, h);
   }

   private static void blitCover(class_332 ctx, class_2960 tex, int texW, int texH, int x, int y, int w, int h) {
      float imgAspect = texW / (float) texH, boxAspect = w / (float) h;
      int rw = texW, rh = texH, u = 0, v = 0;
      if (imgAspect > boxAspect) {
         rw = Math.round(texH * boxAspect);
         u = (texW - rw) / 2;
      } else {
         rh = Math.round(texW / boxAspect);
         v = (texH - rh) / 2;
      }
      ctx.method_25302(class_10799.field_56883, tex, x, y, u, v, w, h, rw, rh, texW, texH);
   }

   /** Menu preview: the current picture cover-fitted into the card; returns the caption text. */
   public static String renderPreview(class_332 ctx, int x, int y, int w, int h) {
      TurtModConfig cfg = TurtModClient.getConfig();
      File[] all = images();
      if (cfg == null || all.length == 0) {
         if (scanning) return "Looking for pictures...";
         blitCover(ctx, DEFAULT_TEX, DEFAULT_W, DEFAULT_H, x, y, w, h);
         return "Built-in picture  \u00b7  add your own in the folder";
      }
      File f = current(cfg);
      if (!ensureLoaded(f)) return "Loading...";
      blitCover(ctx, x, y, w, h);
      int idx = 0;
      for (int i = 0; i < all.length; i++) if (all[i] == f) idx = i;
      return (idx + 1) + " / " + all.length + "  ·  " + f.getName();
   }

   /** Downscale so the width is at most maxW (keeps aspect); returns the same image when already small enough. */
   private static class_1011 shrinkTo(class_1011 src, int maxW) {
      if (src == null || src.method_4307() <= maxW) return src;
      int sw = src.method_4307(), sh = src.method_4323();
      int dw = maxW, dh = Math.max(1, Math.round(sh * (maxW / (float) sw)));
      class_1011 dst = new class_1011(dw, dh, false);
      for (int y = 0; y < dh; y++) {
         int sy = Math.min(sh - 1, (int) ((long) y * sh / dh));
         for (int x = 0; x < dw; x++) {
            int sx = Math.min(sw - 1, (int) ((long) x * sw / dw));
            dst.method_61941(x, y, src.method_61940(sx, sy) | 0xFF000000);
         }
      }
      src.close();
      return dst;
   }

   private static void load(File f) {
      loading = true;
      int targetW = Math.max(640, Math.min(2560, class_310.method_1551().method_22683().method_4489()));
      TurtAsync.IO.execute(() -> {
         class_1011 img = null;
         try {
            if (f.getName().toLowerCase(java.util.Locale.ROOT).endsWith(".png")) {
               // PNG: Minecraft's own fast decoder (no AWT), then a nearest-pixel downscale to screen width
               try (java.io.InputStream in = new java.io.FileInputStream(f)) {
                  class_1011 full = class_1011.method_4309(in);
                  img = shrinkTo(full, targetW);
               }
            } else {
            BufferedImage src = ImageIO.read(f);
            if (src != null) {
               float s = Math.min(1f, targetW / (float) src.getWidth());
               int tw = Math.max(1, Math.round(src.getWidth() * s)), th = Math.max(1, Math.round(src.getHeight() * s));
               BufferedImage scaled = new BufferedImage(tw, th, BufferedImage.TYPE_INT_RGB);
               Graphics2D g = scaled.createGraphics();
               g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
               g.drawImage(src, 0, 0, tw, th, null);
               g.dispose();
               int[] px = scaled.getRGB(0, 0, tw, th, null, 0, tw);   // one bulk copy
               img = new class_1011(tw, th, false);
               for (int y = 0, i = 0; y < th; y++) {
                  for (int x = 0; x < tw; x++, i++) img.method_61941(x, y, px[i] | 0xFF000000);
               }
            }
            }
         } catch (Throwable e) {
            if (img != null) img.close();
            img = null;
         }
         final class_1011 done = img;
         class_310.method_1551().execute(() -> {
            loading = false;
            loadedFile = f;
            if (done == null) {
               return;   // keep showing the previous picture if there was one
            }
            var tm = class_310.method_1551().method_1531();
            try {
               if (ready) tm.method_4615(TEX);   // free the old picture
            } catch (Throwable ignored) {
            }
            texW = done.method_4307();
            texH = done.method_4323();
            tm.method_4616(TEX, new class_1043(() -> "turtmod:menu_background", done));
            ready = true;
         });
      });
   }
}
