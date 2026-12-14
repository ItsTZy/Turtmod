package com.turtmod.ui.shell;

import com.turtmod.ui.Motion;
import com.turtmod.ui.menu.Paint;
import com.turtmod.ui.menu.TurtMenuScreen;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.class_327;
import net.minecraft.class_332;

/**
 * Small message toasts drawn by TurtMod's own screens (game toasts never show over screens).
 * Push from anywhere on the client thread; the open TurtMod screen draws them.
 */
public final class ShellToasts {
   private ShellToasts() {
   }

   private static final long LIFE_MS = 2600, FADE_MS = 220;
   private static final int MAX = 4;

   private record Toast(String text, int color, long at) {
   }

   private static final List<Toast> TOASTS = new ArrayList<>();

   /** Everything shown lately (newest last), for the bell in the menu. */
   private static final List<Toast> HISTORY = new ArrayList<>();
   private static int unread;

   /** Keeps a line in the bell's history without showing a toast (e.g. module toggles shown by the HUD toast). */
   public static void remember(String text, int color) {
      if (text == null || text.isEmpty()) return;
      if (!HISTORY.isEmpty() && HISTORY.get(HISTORY.size() - 1).text().equals(text)) HISTORY.remove(HISTORY.size() - 1);
      else unread++;
      HISTORY.add(new Toast(text, color, System.currentTimeMillis()));
      while (HISTORY.size() > 30) HISTORY.remove(0);
   }

   public static int unread() {
      return unread;
   }

   public static void markRead() {
      unread = 0;
   }

   /** Newest first: {text, color, millis}. */
   public static List<Object[]> history() {
      List<Object[]> out = new ArrayList<>();
      for (int i = HISTORY.size() - 1; i >= 0; i--) out.add(new Object[]{HISTORY.get(i).text(), HISTORY.get(i).color(), HISTORY.get(i).at()});
      return out;
   }

   public static String ago(long at) {
      long s = (System.currentTimeMillis() - at) / 1000;
      return s < 45 ? "now" : s < 3600 ? (s / 60 + 1) + "m" : s < 86400 ? s / 3600 + "h" : s / 86400 + "d";
   }

   /** Shows {@code text} with a coloured dot ({@code color} = 0 uses the accent). */
   public static void push(String text, int color) {
      if (text == null || text.isEmpty()) return;
      TOASTS.removeIf(t -> t.text().equals(text));
      TOASTS.add(new Toast(text, color, System.currentTimeMillis()));
      remember(text, color);
      while (TOASTS.size() > MAX) TOASTS.remove(0);
   }

   /** Draws the toasts stacked upward, centred on {@code cx}, with the newest at {@code bottomY}. */
   public static void render(class_332 ctx, class_327 f, float cx, float bottomY) {
      if (TOASTS.isEmpty()) return;
      long now = System.currentTimeMillis();
      TOASTS.removeIf(t -> now - t.at() > LIFE_MS);
      float y = bottomY;
      for (int i = TOASTS.size() - 1; i >= 0; i--) {
         Toast t = TOASTS.get(i);
         long age = now - t.at();
         float a = Math.min(1f, Math.min(age / (float) FADE_MS, (LIFE_MS - age) / (float) FADE_MS));
         if (a <= 0f) continue;
         float w = Paint.uiWidth(f, t.text()) + 24, h = 16;
         float x = cx - w / 2f;
         float yy = y - h + Motion.slide((1f - a) * 6f);
         Paint.shadow(ctx, x, yy, w, h, 6, 6, Paint.alpha(0xFF000000, a));
         com.turtmod.ui.kit.PixelBox.box(ctx, x, yy, w, h, Paint.alpha(TurtMenuScreen.SURFACE_2, a), Paint.alpha(com.turtmod.ui.kit.Tokens.cur().line, a));
         int dot = t.color() == 0 ? TurtMenuScreen.ACCENT : t.color();
         com.turtmod.ui.kit.PixelBox.shape(ctx, x + 7, yy + 6, 4, 4, 0, Paint.alpha(dot, a));
         Paint.uiText(ctx, f, t.text(), x + 16, yy + 4, Paint.alpha(TurtMenuScreen.TEXT, a));
         y -= h + 4;
      }
   }
}
