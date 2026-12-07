package com.turtmod.chat;

import com.turtmod.TurtModClient;
import com.turtmod.config.TurtModConfig;
import com.turtmod.mixin.client.ChatHudAccessor;
import com.turtmod.ui.menu.Paint;
import com.turtmod.ui.menu.TurtMenuScreen;
import java.util.regex.Pattern;
import net.minecraft.class_1011;
import net.minecraft.class_303;
import net.minecraft.class_310;
import net.minecraft.class_327;
import net.minecraft.class_332;

/**
 * Chat Tweaks (round 9): chat tabs and "copy chat as image".
 * <ul>
 *   <li>Tabs All / Players / Server, as chips above the chat box. A tab only filters what's shown (the visible lines
 *       are rebuilt through ChatHud's own refresh); your history is untouched.</li>
 *   <li>Image: copies the visible chat area of the screen to the clipboard as a picture.</li>
 * </ul>
 */
public final class ChatTabs {
   private ChatTabs() {
   }

   public static final String[] TABS = {"All", "Players", "Server"};
   public static int current;
   private static final Pattern TIME = Pattern.compile("^(?:\\[\\d{1,2}[:.]\\d{2}(?:[:.]\\d{2})?(?:\\s?[AaPp][Mm])?\\] |\\[[^\\]]{1,40} head\\] )+");
   private static final Pattern NAME = Pattern.compile("^(?:<([A-Za-z0-9_]{2,16})> |(?:\\[[^\\]]{1,20}\\] ?)*([A-Za-z0-9_]{2,16}) ?(?::|»|>>|->) )");
   public static long lastAdd;

   /** The player's name if this chat line is a player talking, else null. */
   public static String senderName(String text) {
      java.util.regex.Matcher m = NAME.matcher(TIME.matcher(text).replaceFirst(""));
      if (!m.find()) return null;
      return m.group(1) != null ? m.group(1) : m.group(2);
   }

   /** Smooth chat: pixels to push the chat down right after a new line (slides up over 150 ms). */
   public static float smoothOffset() {
      TurtModConfig c = TurtModClient.getConfig();
      if (c == null || !c.misc.enabled || !c.hud.chatTweaksEnabled || !c.hud.chatSmooth || com.turtmod.ui.Motion.reduced()) return 0;
      long age = System.currentTimeMillis() - lastAdd;
      if (age >= 150 || age < 0) return 0;
      float t = age / 150f;
      t = 1 - (1 - t) * (1 - t);
      class_310 mc = class_310.method_1551();
      double spacing = (Double) mc.field_1690.method_42546().method_41753();
      double scale = (Double) mc.field_1690.method_42554().method_41753();
      return (float) ((int) (mc.field_1772.field_2000 * (spacing + 1.0)) * scale * (1 - t));
   }
   /** "<Name> hi", "[Rank] Name: hi", "Name » hi" ... a player talking. */
   private static final Pattern PLAYER = Pattern.compile("^(?:<[^<>]{1,40}> |(?:\\[[^\\]]{1,20}\\] ?)*[A-Za-z0-9_]{2,16} ?(?::|»|>>|->) )");
   private static final float[][] HITS = new float[TABS.length + 1][4];

   private static boolean on() {
      TurtModConfig c = TurtModClient.getConfig();
      return c != null && c.misc.enabled && c.hud.chatTweaksEnabled && c.hud.chatTabs;
   }

   /** Should this message show in the current tab? */
   public static boolean shows(class_303 msg) {
      if (current == 0 || !on() || msg == null) return true;
      String s = TIME.matcher(msg.comp_893().getString()).replaceFirst("");
      boolean player = PLAYER.matcher(s).find();
      return current == 1 ? player : !player;
   }

   private static void select(int tab) {
      if (tab == current) return;
      current = tab;
      ((ChatHudAccessor) class_310.method_1551().field_1705.method_1743()).turtmod$refresh();
   }

   public static void render(class_332 ctx, int screenW, int screenH, int mx, int my) {
      if (!on()) return;
      class_327 f = class_310.method_1551().field_1772;
      float x = 2, y = screenH - 14 - 15;
      for (int i = 0; i <= TABS.length; i++) {
         String l = i < TABS.length ? TABS[i] : "Copy as image";
         float w = f.method_1727(l) * 0.75f + 10;
         boolean act = i == current && i < TABS.length;
         boolean hov = mx >= x && mx < x + w && my >= y && my < y + 11;
         com.turtmod.ui.kit.PixelBox.round(ctx, x, y, w, 11, 4, act ? TurtMenuScreen.ACCENT : hov ? 0xE020252E : 0xC0121519);
         Paint.textScaled(ctx, f, l, x + 5, y + 2.5f, 0.75f, act ? TurtMenuScreen.ACCENT_INK : TurtMenuScreen.TEXT);
         HITS[i][0] = x; HITS[i][1] = y; HITS[i][2] = w; HITS[i][3] = 11;
         x += w + 3;
      }
   }

   /** True when a chip was clicked. */
   public static boolean click(double mx, double my) {
      if (!on()) return false;
      for (int i = 0; i <= TABS.length; i++) {
         float[] h = HITS[i];
         if (h[2] <= 0 || mx < h[0] || mx >= h[0] + h[2] || my < h[1] || my >= h[1] + h[3]) continue;
         if (i < TABS.length) select(i);
         else copyImage();
         return true;
      }
      return false;
   }

   /** Copies the part of the chat between two gui y positions (left edge to chat width) as an image. */
   public static void copyArea(double topGui, double bottomGui, String doneText) {
      class_310 mc = class_310.method_1551();
      double scale = (Double) mc.field_1690.method_42554().method_41753();
      int gs = Math.max(1, mc.method_22683().method_4495());
      int w = (int) Math.ceil((net.minecraft.class_338.method_1806((Double) mc.field_1690.method_42556().method_41753()) + 12) * scale);
      int y0 = (int) Math.max(0, Math.floor(topGui * gs)), pw = w * gs, ph = (int) Math.ceil((bottomGui - topGui) * gs) + gs;
      grab(mc, 0, y0, pw, ph, doneText);
   }

   /** Copies the visible chat lines (as drawn on screen) to the clipboard as an image. */
   private static void copyImage() {
      class_310 mc = class_310.method_1551();
      var chat = mc.field_1705.method_1743();
      int lines = Math.min(((ChatHudAccessor) chat).turtmod$visible().size(), chat.method_1813());
      if (lines <= 0) return;
      double scale = (Double) mc.field_1690.method_42554().method_41753();
      double spacing = (Double) mc.field_1690.method_42546().method_41753();
      int gs = Math.max(1, mc.method_22683().method_4495());
      int guiH = mc.method_22683().method_4502();
      double rowH = (int) (mc.field_1772.field_2000 * (spacing + 1.0)) * scale;
      int bottom = (int) ((guiH - 40) / scale) * 1;
      double top = bottom * scale - lines * rowH;
      int w = (int) Math.ceil((net.minecraft.class_338.method_1806((Double) mc.field_1690.method_42556().method_41753()) + 12) * scale);
      int x0 = 0, y0 = (int) Math.max(0, Math.floor(top * gs)), pw = w * gs, ph = (int) Math.ceil((bottom * scale - top) * gs) + 2 * gs;
      grab(mc, x0, y0, pw, ph, "Chat copied as image");
   }

   private static void grab(class_310 mc, int x0, int y0, int pw, int ph, String doneText) {
      net.minecraft.class_318.method_1663(mc.method_1522(), img -> {
         try (class_1011 src = img) {
            int cw = Math.min(pw, src.method_4307() - x0), ch = Math.min(ph, src.method_4323() - y0);
            if (cw <= 0 || ch <= 0) return;
            class_1011 out = new class_1011(cw, ch, false);
            for (int yy = 0; yy < ch; yy++) for (int xx = 0; xx < cw; xx++) out.method_61941(xx, yy, src.method_61940(x0 + xx, y0 + yy) | 0xFF000000);
            java.io.File tmp = java.io.File.createTempFile("turtmod-chat", ".png");
            tmp.deleteOnExit();
            out.method_4325(tmp);
            out.close();
            com.turtmod.utils.TurtAsync.IO.execute(() -> {
               boolean ok = com.turtmod.utils.ImageClipboardUtils.copyImageToClipboard(tmp);
               mc.execute(() -> com.turtmod.hud.ModuleToastFeature.notifyKey(ok ? doneText : "Could not copy the image", ok));
            });
         } catch (Exception e) {
            com.turtmod.utils.TurtLogger.error("Chat image failed: " + e);
         }
      });
   }
}
