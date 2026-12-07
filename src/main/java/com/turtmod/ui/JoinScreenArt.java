package com.turtmod.ui;

import com.turtmod.TurtModClient;
import com.turtmod.config.TurtModConfig;
import com.turtmod.ui.menu.Paint;
import com.turtmod.ui.menu.TurtMenuScreen;
import com.turtmod.ui.shell.ShellImages;
import com.turtmod.utils.TurtLogger;
import net.minecraft.class_2960;
import net.minecraft.class_310;
import net.minecraft.class_327;
import net.minecraft.class_332;

/**
 * Round 12: TurtMod's join screen, drawn into vanilla's own Connect (class_412) and Level Loading (class_3928) screens.
 * Vanilla keeps the logic: its status text and real progress are shown as they are, and its Cancel button stays.
 * Background = the world's / server's own picture (or the dark menu colour), then a card with the picture, the name,
 * the real stage, a bar (only when vanilla has a real percentage, otherwise an indeterminate stripe) and a tip.
 * Any error turns it off for the session and vanilla's screen draws as normal.
 */
public final class JoinScreenArt {
   public static final String[] TIPS = {
      "Right Shift opens the TurtMod menu",
      "Ctrl + K opens quick search anywhere in the menus",
      "Every module has a live preview in the menu",
      "Profiles save your whole setup and share it as a code",
      "Hover a chat message to copy it, as text or as a picture",
      "Ctrl + F in chat searches your chat history",
      "Star servers in Play to keep them at the top"
   };

   /** The server being joined (set when vanilla's connect starts). */
   public static String joiningAddress, joiningName;
   private static boolean broken;
   private static long shownAt;
   private static int tip = (int) (System.nanoTime() & 0x7FFFFFFF) % TIPS.length;

   private JoinScreenArt() {
   }

   /** The place you are in (for the saving / disconnected screens) and when you got there. */
   private static class_2960 placePic;
   private static String placeName, placeAddress;
   private static long placeSince;
   /** Last real progress the join card saw (0..1, -1 = unknown): the background brightens with it. */
   private static float lastProgress = -1f;

   /** Called once you are in a world or on a server (UtilityTweaks.onJoin). */
   public static void onPlayStart() {
      try {
         Object[] t = target();
         placePic = (class_2960) t[0];
         placeName = (String) t[1];
         class_310 mc = class_310.method_1551();
         placeAddress = mc.method_1576() == null && mc.method_1558() != null ? mc.method_1558().field_3761 : null;
         placeSince = System.currentTimeMillis();
      } catch (Throwable ignored) {
      }
      lastProgress = -1f;
   }

   public static String placeAddress() {
      return placeAddress;
   }

   public static String placeName() {
      return placeName;
   }

   private static String played() {
      if (placeSince <= 0) return null;
      long m = (System.currentTimeMillis() - placeSince) / 60000L;
      String t = m < 1 ? "less than a minute" : m < 60 ? m + "m" : (m / 60) + "h " + (m % 60) + "m";
      return "You played " + t + (placeName != null ? " on " + placeName : "");
   }

   /** Saving-world / disconnected screens: the picture of the place you just left, and how long you played. */
   public static boolean leavingBackground(class_332 ctx, int w, int h) {
      if (!on() || placeSince <= 0) return false;
      try {
         Paint.rect(ctx, 0, 0, w, h, 0xFF0F1216);
         if (placePic != null && !isIconOnly(placePic)) ShellImages.drawCover(ctx, placePic, 0, 0, w, h, 0x38FFFFFF);
         ctx.method_25296(0, h / 2, w, h, 0x000F1216, 0xCC0F1216);
         return true;
      } catch (Throwable t) {
         fail(t);
         return false;
      }
   }

   /** The recap line under vanilla's text on the saving / disconnected screens. */
   public static void leavingRecap(class_332 ctx, int w, int y) {
      if (!on()) return;
      String s = played();
      if (s == null) return;
      class_327 f = class_310.method_1551().field_1772;
      float tw = f.method_1727(s) * 0.8f;
      com.turtmod.ui.kit.PixelBox.round(ctx, w / 2f - tw / 2f - 8, y - 4, tw + 16, 14, 7, 0xC0141820);
      Paint.textScaled(ctx, f, s, w / 2f - tw / 2f, y, 0.8f, TurtMenuScreen.MUTED);
   }

   /** TurtMod's own turtle logo, small: walks along a bar to the REAL progress, or paces when there is no number yet. */
   public static void turtle(class_332 ctx, float x, float y, int shell, int skin) {
      float bob = ((System.currentTimeMillis() / 160) % 2 == 0) ? 0f : -1f;   // a little step while it walks
      com.turtmod.ui.BrandingRenderer.drawLogo(ctx, Math.round(x - 1), Math.round(y - 7 + bob), 14, 14);
   }


   public static boolean on() {
      if (broken) return false;
      TurtModConfig c = TurtModClient.getConfig();
      return c != null && c.misc.enabled && c.misc.turtJoinScreen;
   }

   public static void onConnectStart(String address, String name) {
      joiningAddress = address;
      joiningName = com.turtmod.utils.ServerNames.display(name, address);
      shownAt = System.currentTimeMillis();
      tip = (tip + 1) % TIPS.length;
   }

   private static void fail(Throwable t) {
      broken = true;
      TurtLogger.error("TurtMod join screen failed, using vanilla's (only logged once): " + t);
   }

   /** What is being joined: picture + name. */
   private static Object[] target() {
      class_310 mc = class_310.method_1551();
      if (mc.method_1576() != null) {   // singleplayer
         try {
            net.minecraft.server.MinecraftServer srv = mc.method_1576();
            java.nio.file.Path p = srv.method_27050(net.minecraft.class_5218.field_24188).normalize().getFileName();
            String folder = p == null ? null : p.toString();
            return new Object[]{folder == null ? null : ShellImages.worldIcon(folder), srv.method_27728().method_150(), "Singleplayer"};
         } catch (Throwable ignored) {
            return new Object[]{null, "Singleplayer world", "Singleplayer"};
         }
      }
      String addr = joiningAddress;
      if (addr == null && mc.method_1558() != null) addr = mc.method_1558().field_3761;
      if (addr == null) return new Object[]{null, "Server", ""};
      class_2960 pic = ShellImages.serverPicture(addr);
      if (pic == null) {
         net.minecraft.class_642 info = mc.method_1558();
         if (info != null && addr.equalsIgnoreCase(info.field_3761)) pic = ShellImages.serverIcon(addr, info.method_49306());
      }
      return new Object[]{pic, joiningName != null ? joiningName : com.turtmod.utils.ServerNames.fromAddress(addr), addr};
   }

   /** Replaces vanilla's background for the join screens. Returns false to let vanilla draw. */
   public static boolean background(class_332 ctx, int w, int h) {
      if (!on()) return false;
      try {
         Paint.rect(ctx, 0, 0, w, h, 0xFF0F1216);
         class_2960 pic = (class_2960) target()[0];
         if (pic != null && !isIconOnly(pic)) {
            int a = lastProgress < 0 ? 0x40 : 0x30 + Math.round(0x70 * Math.min(1f, lastProgress));   // brightens as it really loads
            ShellImages.drawCover(ctx, pic, 0, 0, w, h, (a << 24) | 0xFFFFFF);   // the place you're joining
         }
         Paint.rect(ctx, 0, h * 0.55f, w, h * 0.45f, 0x660F1216);
         return true;
      } catch (Throwable t) {
         fail(t);
         return false;
      }
   }

   private static boolean isIconOnly(class_2960 id) {
      int[] d = ShellImages.dims(id);
      return d != null && d[0] == d[1] && d[0] <= 128;   // a 64x64 favicon blown up full-screen looks bad
   }

   /**
    * The card. status = vanilla's own status line; progress in 0..1 when vanilla has a real number, otherwise < 0.
    * Returns false to let vanilla draw its text.
    */
   public static boolean info(class_332 ctx, int w, int h, String status, float progress) {
      if (!on()) return false;
      try {
         class_310 mc = class_310.method_1551();
         class_327 f = mc.field_1772;
         Object[] t = target();
         class_2960 pic = (class_2960) t[0];
         String name = (String) t[1], sub = (String) t[2];
         float cw = Math.min(320, w - 32), ch = 64, cx = (w - cw) / 2f, cy = h / 2f - 92;
         if (cy < 8) cy = 8;
         Paint.shadow(ctx, cx, cy, cw, ch, 10, 8, 0x55000000);
         com.turtmod.ui.kit.PixelBox.round(ctx, cx, cy, cw, ch, 10, 0xF0141820);
         float is = ch - 16;
         float tx = cx + 12;
         if (pic != null) {
            float iw = isIconOnly(pic) ? is : Math.min(cw * 0.35f, is * 16f / 9f);
            ShellImages.drawCover(ctx, pic, cx + 8, cy + 8, iw, is, -1);
            Paint.cornerMask(ctx, cx + 8, cy + 8, iw, is, 6, 0xF0141820);
            tx = cx + 8 + iw + 10;
         }
         float tw = cx + cw - 12 - tx;
         Paint.textScaled(ctx, f, Paint.fit(f, name == null ? "" : name, tw / 1.2f, 1f), tx, cy + 12, 1.2f, TurtMenuScreen.TEXT);
         Paint.textScaled(ctx, f, Paint.fit(f, sub, tw / 0.7f, 1f), tx, cy + 25, 0.7f, TurtMenuScreen.FAINT);
         lastProgress = progress;
         net.minecraft.class_642 si = mc.method_1576() == null ? mc.method_1558() : null;
         if (si != null && si.field_3757 != null && !si.field_3757.getString().isBlank()) {   // the server's own MOTD, in its colours
            ctx.method_51448().pushMatrix();
            ctx.method_51448().translate(cx, cy + ch + 4);
            float mw = Math.min(cw, f.method_27525(si.field_3757) * 0.75f + 16);
            com.turtmod.ui.kit.PixelBox.round(ctx, (cw - mw) / 2f, 0, mw, 12, 6, 0xC0141820);
            ctx.method_51448().translate(cw / 2f - Math.min(cw - 16, f.method_27525(si.field_3757) * 0.75f) / 2f, 2.5f);
            ctx.method_51448().scale(0.75f, 0.75f);
            ctx.method_51439(f, si.field_3757, 0, 0, 0xFFFFFFFF, false);
            ctx.method_51448().popMatrix();
         }
         if (si != null && si.field_3758 > 0) {   // last ping + players from the server list
            String pp = si.field_3758 + " ms" + (si.field_3753 != null ? "  \u00b7  " + si.field_3753.getString() + " online" : "");
            Paint.textScaled(ctx, f, pp, cx + cw - 12 - f.method_1727(pp) * 0.65f, cy + 12, 0.65f, TurtMenuScreen.FAINT);
         }
         String st = status == null ? "" : status;
         if (progress >= 0) st += "  " + Math.round(Math.min(1f, progress) * 100) + "%";
         Paint.textScaled(ctx, f, Paint.fit(f, st, tw / 0.8f, 1f), tx, cy + 37, 0.8f, TurtMenuScreen.MUTED);
         // bar: real percentage, or a moving stripe when vanilla has no number yet (never a made-up value)
         float by = cy + ch - 12, bw = tw;
         com.turtmod.ui.kit.PixelBox.round(ctx, tx, by, bw, 3, 1.5f, 0xFF262C35);
         if (progress >= 0) {
            float p = Math.max(0, Math.min(1, progress));
            if (p > 0) com.turtmod.ui.kit.PixelBox.round(ctx, tx, by, Math.max(3, bw * p), 3, 1.5f, TurtMenuScreen.ACCENT);
         } else {
            float seg = bw * 0.25f;
            float ph = (System.currentTimeMillis() % 1400) / 1400f;
            float sx = tx + (bw + seg) * ph - seg;
            float a = Math.max(tx, sx), b = Math.min(tx + bw, sx + seg);
            if (b > a) com.turtmod.ui.kit.PixelBox.round(ctx, a, by, b - a, 3, 1.5f, TurtMenuScreen.ACCENT);
         }
         // the turtle: at the real % when there is one, pacing back and forth when vanilla has no number
         float tp;
         if (progress >= 0) tp = Math.max(0, Math.min(1, progress));
         else {
            float ph = (System.currentTimeMillis() % 4000) / 4000f;
            tp = ph < 0.5f ? ph * 2f : 2f - ph * 2f;
         }
         turtle(ctx, tx + (bw - 10) * tp, by - 5, TurtMenuScreen.ACCENT, 0xFFB8D99A);
         if (System.currentTimeMillis() - shownAt < 2000) return true;   // short waits: no tip at all
         String tipText = "Tip: " + TIPS[tip];
         float tipW = f.method_1727(tipText) * 0.75f;
         Paint.textScaled(ctx, f, Paint.fit(f, tipText, (w - 32) / 0.75f, 1f), Math.max(16, (w - tipW) / 2f), cy + ch + 22, 0.75f, TurtMenuScreen.FAINT);
         return true;
      } catch (Throwable t) {
         fail(t);
         return false;
      }
   }
}
