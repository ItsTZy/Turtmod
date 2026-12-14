package com.turtmod.ui.kit;

import com.turtmod.ui.menu.Paint;
import net.minecraft.class_327;
import net.minecraft.class_332;

/**
 * The on/off switch (30 x 14), Turtle Flat: square track with a 1 px border and a flat square knob. Off = dark well,
 * grey knob on the left; on = accent track, ink knob on the right. The knob slides in {@link Tokens#HOVER_MS}.
 */
public final class IOToggle {
   private IOToggle() {
   }

   public static Kit.Hit draw(class_332 ctx, class_327 font, String id, float fx, float fy, boolean on, Kit.State st) {
      Tokens t = Tokens.cur();
      int x = Math.round(fx), y = Math.round(fy), w = Tokens.TOGGLE_W, h = Tokens.TOGGLE_H;
      boolean off = st == Kit.State.DISABLED;
      float k = Kit.anim("io:" + id, on ? 1f : 0f, Tokens.HOVER_MS);
      int trackOff = t.light > 0.5f ? t.raised : t.well;
      int track = Paint.mix(trackOff, t.accent, k);
      int border = Paint.mix(t.line, Paint.mix(t.accent, 0xFF000000, 0.25f), k);
      if (st.hover() && !off) border = Paint.mix(border, t.text, 0.25f);
      if (off) {
         track = Paint.mix(track, t.card, 0.6f);
         border = Paint.mix(border, t.card, 0.5f);
      }
      PixelBox.box(ctx, x, y, w, h, track, border);
      // knob: flat square that rides inside the track (position says on/off, not only colour)
      int knobW = h - 4;
      int kx = Math.round(x + 2 + k * (w - 4 - knobW));
      int face = Paint.mix(t.muted, t.accentInk == 0xFFFFFFFF ? 0xFFFFFFFF : Paint.mix(t.accent, 0xFF000000, 0.75f), k);
      if (off) face = Paint.mix(face, t.card, 0.5f);
      PixelBox.box(ctx, kx, y + 2 + (st == Kit.State.PRESSED ? 1 : 0), knobW, h - 4 - (st == Kit.State.PRESSED ? 1 : 0), face, 0);
      return new Kit.Hit(id, x, y, w, h);
   }

   public static Kit.Hit draw(class_332 ctx, class_327 font, String id, float x, float y, boolean on, boolean enabled,
                              double mx, double my) {
      return draw(ctx, font, id, x, y, on, Kit.state(mx, my, x, y, Tokens.TOGGLE_W, Tokens.TOGGLE_H, enabled));
   }
}
