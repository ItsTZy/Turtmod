package com.turtmod.ui.kit;

import com.turtmod.ui.menu.Paint;
import net.minecraft.class_327;
import net.minecraft.class_332;

/** Flat button (Turtle Flat). Primary = accent fill with dark/light ink; secondary = raised; ghost = text only; danger = red. */
public final class TurtButton {
   private TurtButton() {
   }

   public enum Variant { PRIMARY, SECONDARY, GHOST, DANGER }

   public static Kit.Hit draw(class_332 ctx, class_327 font, String id, float x, float y, float w, float h, String label,
                              Variant v, Kit.State st) {
      Tokens t = Tokens.cur();
      boolean off = st == Kit.State.DISABLED;
      int ink;
      float faceY;
      if (v == Variant.GHOST) {
         if (st.hover()) PixelBox.shape(ctx, x, y, w, h, 0, t.accentWeak);
         faceY = st == Kit.State.PRESSED ? y + 1 : y;
         ink = off ? t.faint : t.accentText;
      } else {
         int face = switch (v) {
            case PRIMARY -> t.accent;
            case DANGER -> t.danger;
            default -> t.raised;
         };
         int border = v == Variant.SECONDARY ? t.line : 0;
         if (off) face = Paint.mix(face, t.card, 0.65f);
         faceY = PixelBox.pressable(ctx, x, y, w, h, face, border, st);
         ink = off ? t.faint : switch (v) {
            case PRIMARY -> t.accentInk;
            case DANGER -> t.dangerInk;
            default -> t.text;
         };
      }
      float faceH = h - Tokens.BEVEL;
      String[] glyph = label.isEmpty() ? null : glyphFor(label.charAt(0));
      if (glyph != null) {   // symbols become drawn pixel icons (font symbols looked like emojis)
         String rest = label.substring(1).trim();
         float gs = 8, gap = rest.isEmpty() ? 0 : 3;
         String r = rest.isEmpty() ? "" : Paint.uiFit(font, rest, w - 8 - gs - gap);
         float total = gs + gap + Paint.uiWidth(font, r);
         float gx = Math.round(x + (w - total) / 2f), gy = Math.round(faceY + (faceH - gs) / 2f);
         com.turtmod.ui.shell.ShellIcons.draw(ctx, glyph, gx, gy, gs, glyph == com.turtmod.ui.shell.ShellIcons.STAR ? t.gold : ink);
         if (!r.isEmpty()) Paint.uiText(ctx, font, r, gx + gs + gap, Math.round(faceY + (faceH - 8) / 2f), ink);
         return new Kit.Hit(id, x, y, w, h);
      }
      String s = Paint.uiFit(font, label, w - 8);
      Paint.uiText(ctx, font, s, Math.round(x + (w - Paint.uiWidth(font, s)) / 2f), Math.round(faceY + (faceH - 8) / 2f), ink);
      return new Kit.Hit(id, x, y, w, h);
   }

   /**
    * For older screens that pass a fill colour: accent fill = primary, danger = danger, anything else = secondary.
    * {@code scale} shrinks the label (some toolbars use 0.8 text).
    */
   public static void legacy(class_332 ctx, class_327 font, float x, float y, float w, float h, String label, int fill,
                             double mx, double my, float scale) {
      Tokens t = Tokens.cur();
      int rgb = fill & 0xFFFFFF;
      Variant v = rgb == (t.accent & 0xFFFFFF) || rgb == (com.turtmod.ui.menu.TurtMenuScreen.ACCENT & 0xFFFFFF) ? Variant.PRIMARY
         : rgb == (t.danger & 0xFFFFFF) || rgb == (com.turtmod.ui.menu.TurtMenuScreen.DANGER & 0xFFFFFF) ? Variant.DANGER : Variant.SECONDARY;
      Kit.State st = Kit.state(mx, my, x, y, w, h, true);
      if (scale >= 0.99f) {
         draw(ctx, font, "", x, y, w, h, label, v, st);
         return;
      }
      float faceY = PixelBox.pressable(ctx, x, y, w, h, v == Variant.PRIMARY ? t.accent : v == Variant.DANGER ? t.danger : t.raised,
         v == Variant.SECONDARY ? t.line : 0, st);
      int ink = v == Variant.PRIMARY ? t.accentInk : v == Variant.DANGER ? t.dangerInk : t.text;
      float tw = Paint.uiWidth(font, label) * scale;
      Paint.uiTextScaled(ctx, font, label, Math.round(x + (w - tw) / 2f), faceY + (h - Tokens.BEVEL - 8 * scale) / 2f, scale, ink);
   }

   /** A flat filter chip: selected = soft accent fill + accent border, else card + line border. */
   public static void chip(class_332 ctx, class_327 font, float x, float y, float w, float h, String label, boolean on,
                           double mx, double my, float scale) {
      Tokens t = Tokens.cur();
      boolean hov = mx >= x && mx < x + w && my >= y && my < y + h;
      int fill = on ? Paint.mix(t.card, t.accent, 0.22f) : hov ? t.hoverOf(t.card) : t.card;
      PixelBox.box(ctx, x, y, w, h, fill, on ? t.accent : hov ? Paint.mix(t.line, t.text, 0.25f) : t.line);
      float tw = Paint.uiWidth(font, label) * scale;
      Paint.uiTextScaled(ctx, font, label, Math.round(x + (w - tw) / 2f), y + (h - 8 * scale) / 2f, scale, on ? t.accentText : hov ? t.text : t.muted);
   }

   /** Pixel icon for a leading symbol character, or null. */
   public static String[] glyphFor(char c) {
      return switch (c) {
         case '×', '✕', '✖' -> com.turtmod.ui.shell.ShellIcons.CLOSE;
         case '★' -> com.turtmod.ui.shell.ShellIcons.STAR;
         case '☆' -> com.turtmod.ui.shell.ShellIcons.STAR_OUT;
         case '‹' -> com.turtmod.ui.shell.ShellIcons.CHEV_LEFT;
         case '›' -> com.turtmod.ui.shell.ShellIcons.CHEV_RIGHT;
         case '▲', '↑' -> com.turtmod.ui.shell.ShellIcons.UP;
         case '▼', '↓' -> com.turtmod.ui.shell.ShellIcons.DOWN;
         case '✓', '✔' -> com.turtmod.ui.shell.ShellIcons.CHECK;
         default -> null;
      };
   }

   /** Same, with the state taken from the real mouse. */
   public static Kit.Hit draw(class_332 ctx, class_327 font, String id, float x, float y, float w, float h, String label,
                              Variant v, boolean enabled, double mx, double my) {
      return draw(ctx, font, id, x, y, w, h, label, v, Kit.state(mx, my, x, y, w, h, enabled));
   }
}
