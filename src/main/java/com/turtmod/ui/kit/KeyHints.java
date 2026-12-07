package com.turtmod.ui.kit;

import com.turtmod.ui.menu.Paint;
import net.minecraft.class_327;
import net.minecraft.class_332;

/** Slim status line of key caps: {@code {"Esc", "Close"}, {"Ctrl+Z", "Undo"}}. Drops pairs that don't fit. */
public final class KeyHints {
   private KeyHints() {
   }

   public static void draw(class_332 ctx, class_327 f, float x, float y, float w, String[][] pairs) {
      Tokens t = Tokens.cur();
      float cx = x;
      for (String[] p : pairs) {
         float kw = f.method_1727(p[0]) * 0.75f + 8;
         float lw = f.method_1727(p[1]) * 0.75f;
         if (cx + kw + 4 + lw > x + w) break;
         int face = t.light > 0.5f ? t.card : t.raised;
         PixelBox.shape(ctx, cx, y, kw, 11, 1, t.bevelOf(face));   // key cap: face + 1 px bevel
         PixelBox.box(ctx, cx, y, kw, 10, face, t.line);
         Paint.textScaled(ctx, f, p[0], cx + 4, y + 2, 0.75f, t.text);
         Paint.textScaled(ctx, f, p[1], cx + kw + 4, y + 2.5f, 0.75f, t.muted);
         cx += kw + 4 + lw + 10;
      }
   }
}
