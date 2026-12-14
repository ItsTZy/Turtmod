package com.turtmod.chat;

import com.turtmod.TurtModClient;
import com.turtmod.config.TurtModConfig;
import com.turtmod.mixin.client.ChatHudAccessor;
import com.turtmod.ui.menu.Paint;
import com.turtmod.ui.menu.TurtMenuScreen;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.class_303;
import net.minecraft.class_310;
import net.minecraft.class_327;
import net.minecraft.class_332;

/**
 * Chat hover buttons (round 10, ideas from Chat Patches' copy menu and ChatShot; own code). With chat open, hover a
 * message and small chips appear right of it: Copy (plain text), Image (that message as a picture) and Link (only when
 * the message has a link). Ctrl + click on a message stays as the quick shortcut.
 * Row maths = chat's own layout (class_338, 1.21.11): bottom = (screen height - 40) / chat scale, row height = font
 * height * (line spacing + 1), plus the scroll.
 */
public final class ChatHover {
   private ChatHover() {
   }

   private static final Pattern URL = Pattern.compile("(?i)\\b(?:https?://|www\\.)[^\\s<>\"]+");
   private static final String[] LABELS = {"Copy", "Image", "Link"};
   private static final float[][] HITS = new float[3][4];
   /** Hovered message: first and last line index (inclusive, newest-first list), its row span, its text. */
   private static int hStart = -1, hEnd = -1;
   private static String hText = "", hLink = null;
   private static double hTopGui, hBottomGui;

   private static boolean on() {
      TurtModConfig c = TurtModClient.getConfig();
      return c != null && c.misc.enabled && c.hud.chatTweaksEnabled && c.hud.chatHoverButtons;
   }

   /** Line indexes {start, end exclusive} of the message under gui point (mx, my), or null. */
   public static int[] messageAt(double mx, double my, boolean allowRightOfChat) {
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
      double chatW = chatBoxUnits();
      if (rowH <= 0 || cx < 0 || cx > chatW + (allowRightOfChat ? 80 / scale : 0)) return null;
      int row = (int) Math.floor((bottom - cy) / rowH);
      int idx = row + acc.turtmod$scroll();
      if (row < 0 || idx < 0 || idx >= lines.size() || row >= chat.method_1813()) return null;
      int start = idx;
      while (start > 0 && !lines.get(start).comp_898()) start--;
      int end = start + 1;
      while (end < lines.size() && !lines.get(end).comp_898()) end++;
      return new int[]{start, end};
   }

   /** Plain text of lines [start, end) (the list is newest first, so read it backwards). */
   public static String text(int start, int end) {
      List<class_303.class_7590> lines = ((ChatHudAccessor) class_310.method_1551().field_1705.method_1743()).turtmod$visible();
      StringBuilder sb = new StringBuilder();
      for (int i = Math.min(end, lines.size()) - 1; i >= start; i--) {
         lines.get(i).comp_896().accept((index, style, cp) -> {
            sb.appendCodePoint(cp);
            return true;
         });
      }
      return sb.toString().trim();
   }

   // the button strip drawn last frame: while the mouse is on it, keep the same message (with a small chat the
   // 10 px buttons cover several rows, so re-picking the message under the mouse made them jump away)
   private static float stripX0, stripY0, stripX1, stripY1;
   private static int[] lastM;


   /** Chat box width in chat units, exactly like vanilla 1.21.11 (class_338.method_1805: ceil(width / scale) + 12). */
   public static double chatBoxUnits() {
      class_310 mc = class_310.method_1551();
      double scale = (Double) mc.field_1690.method_42554().method_41753();
      int w = net.minecraft.class_338.method_1806((Double) mc.field_1690.method_42556().method_41753());
      return Math.ceil(w / Math.max(0.01, scale)) + 12;
   }

   public static void render(class_332 ctx, int mx, int my) {
      int prevStart = hStart;
      hStart = -1;
      if (!on()) return;
      int[] m = null;
      if (prevStart >= 0 && lastM != null && mx >= stripX0 && mx < stripX1 && my >= stripY0 - 1 && my < stripY1 + 1) {
         int n = ((ChatHudAccessor) class_310.method_1551().field_1705.method_1743()).turtmod$visible().size();
         if (lastM[1] <= n) m = lastM;
      }
      if (m == null) m = messageAt(mx, my, true);
      if (m == null) return;
      lastM = m;
      class_310 mc = class_310.method_1551();
      ChatHudAccessor acc = (ChatHudAccessor) mc.field_1705.method_1743();
      double scale = (Double) mc.field_1690.method_42554().method_41753();
      double spacing = (Double) mc.field_1690.method_42546().method_41753();
      int rowH = (int) (mc.field_1772.field_2000 * (spacing + 1.0));
      int bottom = (int) Math.floor((mc.method_22683().method_4502() - 40) / scale);
      int scroll = acc.turtmod$scroll();
      int rowLow = m[0] - scroll, rowHigh = m[1] - 1 - scroll;   // bottom row and top row of the message
      hTopGui = Math.max(0, (bottom - (rowHigh + 1) * rowH) * scale);
      hBottomGui = (bottom - rowLow * rowH) * scale;
      hStart = m[0];
      hEnd = m[1];
      hText = text(m[0], m[1]);
      Matcher u = URL.matcher(hText);
      hLink = u.find() ? u.group() : null;
      double chatW = chatBoxUnits() * scale;
      class_327 f = mc.field_1772;
      // subtle highlight behind the hovered message
      ctx.method_25294(0, (int) Math.floor(hTopGui), (int) Math.ceil(chatW), (int) Math.ceil(hBottomGui), 0x22FFFFFF);
      float x = (float) chatW + 3, y = (float) (hBottomGui - 10);
      stripX0 = x;
      stripY0 = y;
      stripY1 = y + 10;
      for (int i = 0; i < LABELS.length; i++) {
         HITS[i][2] = 0;
         if (i == 2 && hLink == null) continue;
         float w = f.method_1727(LABELS[i]) * 0.75f + 8;
         boolean hov = mx >= x && mx < x + w && my >= y && my < y + 10;
         com.turtmod.ui.kit.PixelBox.round(ctx, x, y, w, 10, 3, hov ? TurtMenuScreen.ACCENT : 0xD0121519);
         Paint.textScaled(ctx, f, LABELS[i], x + 4, y + 2, 0.75f, hov ? TurtMenuScreen.ACCENT_INK : TurtMenuScreen.TEXT);
         HITS[i][0] = x;
         HITS[i][1] = y;
         HITS[i][2] = w;
         HITS[i][3] = 10;
         x += w + 2;
      }
      stripX1 = x;
   }

   /** True when a chip was clicked (and handled). */
   public static boolean click(double mx, double my) {
      if (!on() || hStart < 0) return false;
      for (int i = 0; i < LABELS.length; i++) {
         float[] h = HITS[i];
         if (h[2] <= 0 || mx < h[0] || mx >= h[0] + h[2] || my < h[1] || my >= h[1] + h[3]) continue;
         class_310 mc = class_310.method_1551();
         switch (i) {
            case 0 -> {
               if (hText.isEmpty()) return true;
               mc.field_1774.method_1455(hText);
               com.turtmod.hud.ModuleToastFeature.notifyKey("Copied message", true);
            }
            case 1 -> ChatTabs.copyArea(hTopGui, hBottomGui, "Message copied as image");
            default -> {
               if (hLink == null) return true;
               mc.field_1774.method_1455(hLink);
               com.turtmod.hud.ModuleToastFeature.notifyKey("Copied link", true);
            }
         }
         return true;
      }
      return false;
   }
}
