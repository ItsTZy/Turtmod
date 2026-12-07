package com.turtmod.ui.kit;

import java.util.List;
import net.minecraft.class_327;
import net.minecraft.class_332;

/**
 * Dark preview box for editing pages, with an optional context switch along its top ("Hand / Ground / Slot").
 * Returns the inner area {x, y, w, h} to draw the preview into. Cell hits are "{id}:{index}".
 */
public final class PreviewPane {
   private PreviewPane() {
   }

   public static float[] draw(class_332 ctx, class_327 f, String id, float x, float y, float w, float h, String[] contexts,
                              int sel, double mx, double my, List<Kit.Hit> out) {
      Tokens t = Tokens.cur();
      PixelBox.box(ctx, x, y, w, h, t.well, t.line);
      // soft vignette: darker toward the bottom
      ctx.method_25296(Math.round(x + 2), Math.round(y + h * 0.55f), Math.round(x + w - 2), Math.round(y + h - 2), 0x00000000, 0x40000000);
      float iy = y + 2;
      if (contexts != null && contexts.length > 1) {
         float sw = Math.min(w - 12, contexts.length * 46f);
         Segmented.draw(ctx, f, id, x + (w - sw) / 2f, y + 5, sw, 15, contexts, sel, true, mx, my, out);
         iy = y + 24;
      }
      return new float[]{x + 2, iy, w - 4, y + h - 2 - iy};
   }
}
