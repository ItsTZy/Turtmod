package com.turtmod.ui.kit;

import com.turtmod.ui.menu.Paint;
import net.minecraft.class_327;
import net.minecraft.class_332;

/**
 * The on/off switch (30 x 14): a pixel track with a pressable knob, no letters. Off = dark track, grey knob on the
 * left; on = accent track, light knob on the right. The knob has a little grip and slides in {@link Tokens#HOVER_MS}.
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
      // knob: 12 px face with a 2 px bevel, rides inside the track
      int knobW = 12;
      int kx = Math.round(x + 1 + k * (w - 2 - knobW));
      int face = Paint.mix(t.light > 0.5f ? t.card : 0xFF9AA8A8, 0xFFF4F7F2, k);
      if (off) face = Paint.mix(face, t.card, 0.5f);
      PixelBox.pressable(ctx, kx, y + 1, knobW, h - 2, face, 0, st == Kit.State.PRESSED ? st : Kit.State.NORMAL);
      return new Kit.Hit(id, x, y, w, h);
   }

   public static Kit.Hit draw(class_332 ctx, class_327 font, String id, float x, float y, boolean on, boolean enabled,
                              double mx, double my) {
      return draw(ctx, font, id, x, y, on, Kit.state(mx, my, x, y, Tokens.TOGGLE_W, Tokens.TOGGLE_H, enabled));
   }
}
