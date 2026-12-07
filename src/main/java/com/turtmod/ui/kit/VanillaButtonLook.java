package com.turtmod.ui.kit;

import com.turtmod.ui.menu.Paint;
import net.minecraft.class_332;

/** The kit bevel button drawn behind vanilla buttons (TurtMod Buttons setting). Kept out of the mixin package. */
public final class VanillaButtonLook {
   private VanillaButtonLook() {
   }

   public static void draw(class_332 ctx, int x, int y, int w, int h, boolean active, boolean hover, boolean focused, float k, int accent) {
      Tokens t = Tokens.dark(accent);
      Tokens.force(t);
      try {
         if (!active) {
            PixelBox.box(ctx, x, y + 1, w, h - 1, Paint.alpha(t.card, 0.85f), Paint.alpha(t.line, 0.8f));
            return;
         }
         int face = Paint.mix(t.raised, Paint.mix(t.raised, accent, 0.18f), k);
         int border = focused ? accent : Paint.mix(t.line, Paint.mix(t.line, accent, 0.6f), k);
         Kit.State st = hover && Kit.mouseDown() ? Kit.State.PRESSED : Kit.State.NORMAL;
         PixelBox.pressable(ctx, x, y, w, h, face, border, st);
      } finally {
         Tokens.release();
      }
   }
}
