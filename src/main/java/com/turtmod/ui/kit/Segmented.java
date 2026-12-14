package com.turtmod.ui.kit;

import com.turtmod.ui.menu.Paint;
import java.util.List;
import net.minecraft.class_327;
import net.minecraft.class_332;

/**
 * 2-4 option cells in one track, replacing cycle buttons. Selected = accent-tinted pressable cell with accent
 * text; others are muted and light up on hover. Cell hits are "{id}:{index}".
 */
public final class Segmented {
   private Segmented() {
   }

   public static void draw(class_332 ctx, class_327 font, String id, float fx, float fy, float fw, float fh,
                           String[] cells, int sel, boolean enabled, double mx, double my, List<Kit.Hit> out) {
      Tokens t = Tokens.cur();
      int x = Math.round(fx), y = Math.round(fy), w = Math.round(fw), h = Math.round(fh);
      PixelBox.box(ctx, x, y, w, h, t.light > 0.5f ? t.raised : t.well, t.line);
      int n = Math.max(1, cells.length);
      int inner = w - 2;
      // each cell as wide as its label (+ equal share of the spare room), so a long label isn't cut while short ones have space
      float[] edge = new float[n + 1];
      float textSum = 0;
      for (int i = 0; i < n; i++) textSum += Paint.uiWidth(font, cells[i]) + 8;
      float spare = Math.max(0, inner - textSum) / n, scale = textSum > inner ? inner / textSum : 1f;
      for (int i = 0; i < n; i++) edge[i + 1] = edge[i] + ((Paint.uiWidth(font, cells[i]) + 8) * scale + spare);
      for (int i = 0; i < n; i++) {
         int cx = x + 1 + Math.round(edge[i] * inner / Math.max(1f, edge[n])), cw = x + 1 + Math.round(edge[i + 1] * inner / Math.max(1f, edge[n])) - cx;
         int cy = y + 1, ch = h - 2;
         Kit.State st = Kit.state(mx, my, cx, cy, cw, ch, enabled);
         boolean on = i == sel;
         float faceY = cy;
         if (on) {
            int face = Paint.mix(t.light > 0.5f ? t.card : t.raised, t.accent, 0.22f);
            faceY = PixelBox.pressable(ctx, cx, cy, cw, ch, face, Paint.alpha(t.accent, 0.7f),
               st == Kit.State.DISABLED ? Kit.State.DISABLED : Kit.State.NORMAL);
         } else if (st.hover()) {
            faceY = PixelBox.pressable(ctx, cx, cy, cw, ch, t.light > 0.5f ? t.card : t.raised, 0, st);
         }
         int ink = !enabled ? t.faint : on ? t.accentText : st.hover() ? t.text : t.muted;
         String s = Paint.uiFit(font, cells[i], cw - 4);
         Paint.uiText(ctx, font, s, Math.round(cx + (cw - Paint.uiWidth(font, s)) / 2f),
            Math.round(faceY + (ch - Tokens.BEVEL - 8) / 2f), ink);
         if (out != null && enabled) out.add(new Kit.Hit(id + ":" + i, cx, cy, cw, ch));
      }
   }
}
