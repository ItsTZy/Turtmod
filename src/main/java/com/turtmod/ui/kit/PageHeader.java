package com.turtmod.ui.kit;

import com.turtmod.ui.menu.Paint;
import java.util.List;
import net.minecraft.class_327;
import net.minecraft.class_332;

/**
 * Page title in the pixel heading font (with the scute mark), one plain sentence under it, optional tabs, then a
 * 1 px rule. Tab hits are "{id}:{index}". Returns the height it used.
 */
public final class PageHeader {
   private PageHeader() {
   }

   public static float draw(class_332 ctx, class_327 font, String id, float x, float y, float w, String title,
                            String desc, String[] tabs, int sel, double mx, double my, List<Kit.Hit> out) {
      Tokens t = Tokens.cur();
      PixelBox.scute(ctx, x, y + 2, 10, t.accent);
      Kit.drawHeading(ctx, font, title, x + 15, y, 2, t.text);
      float cy = y + 19;
      if (desc != null && !desc.isEmpty()) {
         Paint.uiText(ctx, font, Paint.uiFit(font, desc, w), Math.round(x), Math.round(cy), t.muted);
         cy += 13;
      }
      if (tabs != null && tabs.length > 0) {
         cy += 2;
         float tx = x;
         for (int i = 0; i < tabs.length; i++) {
            float tw = Paint.uiWidth(font, tabs[i]) + 12;
            boolean on = i == sel;
            boolean hov = mx >= tx && mx < tx + tw && my >= cy && my < cy + 14;
            int ink = on ? t.accentText : hov ? t.text : t.muted;
            Paint.uiText(ctx, font, tabs[i], Math.round(tx + 6), Math.round(cy + 2), ink);
            if (on) PixelBox.shape(ctx, tx + 2, cy + 12, tw - 4, 2, 0, t.accent);
            if (out != null) out.add(new Kit.Hit(id + ":" + i, tx, cy, tw, 14));
            tx += tw + 2;
         }
         cy += 14;
      }
      PixelBox.shape(ctx, x, cy, w, 1, 0, t.line);
      return cy + 1 - y;
   }

   /** A small section label ("LOOK", "WHEN") in the pixel font. */
   public static void section(class_332 ctx, class_327 font, String label, float x, float y) {
      Kit.drawHeading(ctx, font, label, x, y, 1, Tokens.cur().muted);
   }
}
