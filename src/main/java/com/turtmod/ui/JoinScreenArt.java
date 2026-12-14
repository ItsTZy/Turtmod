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

   /** "12m played" since you joined this place, or null. */
   public static String playedShort() {
      if (placeSince <= 0) return null;
      long m = (System.currentTimeMillis() - placeSince) / 60000L;
      return (m < 1 ? "just joined" : m < 60 ? m + "m played" : (m / 60) + "h " + (m % 60) + "m played");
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
         Paint.rect(ctx, 0, 0, w, h, 0xFF000000 | (com.turtmod.ui.kit.Tokens.cur().bg & 0xFFFFFF));
         class_2960 pic = null;
         try {
            pic = (class_2960) target()[0];   // fetched again: the one from when you joined may have left the image cache
         } catch (Throwable ignored) {
         }
         if (pic == null) pic = placePic;
         // only draw a picture that is still loaded (a freed one shows as the purple/black missing texture)
         if (pic != null && ShellImages.dims(pic) != null && !isIconOnly(pic)) ShellImages.drawCover(ctx, pic, 0, 0, w, h, 0x38FFFFFF);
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
      com.turtmod.ui.kit.Tokens tk = com.turtmod.ui.kit.Tokens.cur();
      float tw = Paint.uiWidth(f, s);
      float bx = Math.round(w / 2f - tw / 2f - 8);
      com.turtmod.ui.kit.PixelBox.box(ctx, bx, y - 4, tw + 16, 16, 0xE0000000 | (tk.bg & 0xFFFFFF), tk.line);
      Paint.uiText(ctx, f, s, bx + 8, y, TurtMenuScreen.MUTED);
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
         Paint.rect(ctx, 0, 0, w, h, 0xFF000000 | (com.turtmod.ui.kit.Tokens.cur().bg & 0xFFFFFF));
         class_2960 pic = (class_2960) target()[0];
         if (pic != null && ShellImages.dims(pic) != null && !isIconOnly(pic)) {
            int a = lastProgress < 0 ? 0x40 : 0x30 + Math.round(0x70 * Math.min(1f, lastProgress));   // brightens as it really loads
            ShellImages.drawCover(ctx, pic, 0, 0, w, h, (a << 24) | 0xFFFFFF);   // the place you're joining
         }
         ctx.method_25296(0, h / 2, w, h, 0, 0x8C05070A);   // same bottom fade as Home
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
      float k = com.turtmod.ui.kit.UiScale.factor();   // draw in menu px, like every TurtMod screen
      ctx.method_51448().pushMatrix();
      ctx.method_51448().scale(k, k);
      com.turtmod.ui.menu.Paint.pxOverride = com.turtmod.ui.kit.UiScale.px();
      try {
         return infoScaled(ctx, (int) Math.floor(w / k), (int) Math.floor(h / k), status, progress);
      } catch (Throwable t) {
         fail(t);
         return false;
      } finally {
         com.turtmod.ui.menu.Paint.pxOverride = 0f;
         ctx.method_51448().popMatrix();
      }
   }

   private static long petLastNs;

   private static boolean infoScaled(class_332 ctx, int w, int h, String status, float progress) {
      class_310 mc = class_310.method_1551();
      class_327 f = mc.field_1772;
      com.turtmod.ui.kit.Tokens tk = com.turtmod.ui.kit.Tokens.cur();
      int face = 0xF2000000 | (tk.bg & 0xFFFFFF);
      Object[] t = target();
      class_2960 pic = (class_2960) t[0];
      String name = (String) t[1], sub = (String) t[2];
      float cw = Math.min(340, w - 32), ch = 72, cx = Math.round((w - cw) / 2f), cy = Math.round(h / 2f - 96);
      if (cy < 8) cy = 8;
      com.turtmod.ui.kit.PixelBox.box(ctx, cx, cy, cw, ch, face, tk.line);
      float is = ch - 16;
      float tx = cx + 12;
      if (pic != null && ShellImages.dims(pic) != null) {
         float iw = isIconOnly(pic) ? is : Math.round(Math.min(cw * 0.35f, is * 16f / 9f));
         ShellImages.drawCover(ctx, pic, cx + 8, cy + 8, iw, is, -1);
         com.turtmod.ui.kit.PixelBox.box(ctx, cx + 8, cy + 8, iw, is, 0, tk.line);
         tx = cx + 8 + iw + 10;
      }
      float tw = cx + cw - 12 - tx;
      String nm = name == null ? "" : name;
      com.turtmod.ui.kit.Kit.drawHeading(ctx, f, Paint.uiFit(f, nm, tw / 2f), tx, cy + 10, 2, TurtMenuScreen.TEXT);
      Paint.uiText(ctx, f, Paint.uiFit(f, sub == null ? "" : sub, tw), tx, cy + 30, TurtMenuScreen.FAINT);
      lastProgress = progress;
      net.minecraft.class_642 si = mc.method_1576() == null ? mc.method_1558() : null;
      if (si != null && si.field_3757 != null && !si.field_3757.getString().isBlank()) {   // the server's own MOTD, in its colours
         float mw = Math.min(cw, f.method_27525(si.field_3757) + 16);
         com.turtmod.ui.kit.PixelBox.box(ctx, cx + (cw - mw) / 2f, cy + ch + 4, mw, 16, face, tk.line);
         ctx.method_51439(f, si.field_3757, Math.round(cx + (cw - Math.min(cw - 16, f.method_27525(si.field_3757))) / 2f), Math.round(cy + ch + 8), 0xFFFFFFFF, false);
      }
      if (si != null && si.field_3758 > 0) {   // last ping + players from the server list
         String pp = si.field_3758 + " ms" + (si.field_3753 != null ? "  \u00b7  " + si.field_3753.getString() + " online" : "");
         Paint.uiText(ctx, f, pp, cx + cw - 12 - Paint.uiWidth(f, pp), cy + 8, TurtMenuScreen.FAINT);
      }
      String st = status == null ? "" : status;
      if (progress >= 0) st += "  " + Math.round(Math.min(1f, progress) * 100) + "%";
      Paint.uiText(ctx, f, Paint.uiFit(f, st, tw), tx, cy + 42, TurtMenuScreen.MUTED);
      // bar: real percentage, or a moving stripe when vanilla has no number yet (never a made-up value)
      float by = cy + ch - 14, bw = tw;
      com.turtmod.ui.kit.PixelBox.shape(ctx, tx, by, bw, 4, 0, tk.well);
      if (progress >= 0) {
         float p = Math.max(0, Math.min(1, progress));
         if (p > 0) com.turtmod.ui.kit.PixelBox.shape(ctx, tx, by, Math.max(2, Math.round(bw * p)), 4, 0, TurtMenuScreen.ACCENT);
      } else {
         float seg = bw * 0.25f;
         float ph = (System.currentTimeMillis() % 1400) / 1400f;
         float sx = tx + (bw + seg) * ph - seg;
         float a = Math.max(tx, sx), b = Math.min(tx + bw, sx + seg);
         if (b > a) com.turtmod.ui.kit.PixelBox.shape(ctx, Math.round(a), by, Math.round(b - a), 4, 0, TurtMenuScreen.ACCENT);
      }
      // the turtle: at the real % when there is one, pacing back and forth when vanilla has no number
      float tp;
      if (progress >= 0) tp = Math.max(0, Math.min(1, progress));
      else {
         float ph = (System.currentTimeMillis() % 4000) / 4000f;
         tp = ph < 0.5f ? ph * 2f : 2f - ph * 2f;
      }
      com.turtmod.ui.pet.TurtPet pet = com.turtmod.ui.pet.TurtPet.INSTANCE;
      if (com.turtmod.ui.pet.TurtPet.enabled()) {   // TurtPet walks along the top of the card, keeping up with the real progress
         long nowNs = System.nanoTime();
         float pdt = petLastNs == 0 ? 0.016f : Math.min(0.05f, (nowNs - petLastNs) / 1e9f);
         petLastNs = nowNs;
         pet.zone(cx + 10, cx + cw - 10);
         pet.bubbleBounds(8, w - 8);
         pet.target(cx + 14 + (cw - 28) * tp);
         if (pet.update(-1000, -1000, pdt, cy, cx + 4, cx + cw - 4, 44f)) {
            pet.drawBack(ctx);
            pet.drawFront(ctx);
         }
      } else {
         turtle(ctx, Math.round(tx + (bw - 10) * tp), by - 6, TurtMenuScreen.ACCENT, 0xFFB8D99A);
      }
      if (System.currentTimeMillis() - shownAt < 2000) return true;   // short waits: no tip at all
      String tipText = "Tip: " + TIPS[tip];
      String fitTip = Paint.uiFit(f, tipText, w - 32);
      Paint.uiText(ctx, f, fitTip, Math.max(16, (w - Paint.uiWidth(f, fitTip)) / 2f), cy + ch + 28, TurtMenuScreen.FAINT);
      return true;
   }
}
