package com.turtmod.ui.kit;

import com.turtmod.ui.menu.Paint;
import java.util.List;
import net.minecraft.class_327;
import net.minecraft.class_332;

/**
 * Editor footer: status on the left ("Not saved yet" / "Saved" / "No changes"), Cancel and Save on the right.
 * Hits: "{id}:cancel", "{id}:save". Height {@link #H}.
 */
public final class SaveFooter {
   private SaveFooter() {
   }

   public static final int H = 24;

   public static void draw(class_332 ctx, class_327 f, String id, float x, float y, float w, boolean dirty, long savedAt,
                           double mx, double my, List<Kit.Hit> out) {
      Tokens t = Tokens.cur();
      PixelBox.shape(ctx, x, y, w, 1, 0, t.line);
      float by = y + 4;
      String save = "Save", cancel = "Cancel";
      float sw = f.method_1727(save) + 20, cw = f.method_1727(cancel) + 16;
      float sx = x + w - 8 - sw, cx = sx - 4 - cw;
      out.add(TurtButton.draw(ctx, f, id + ":save", sx, by, sw, 17, save, TurtButton.Variant.PRIMARY, Kit.state(mx, my, sx, by, sw, 17, true)));
      out.add(TurtButton.draw(ctx, f, id + ":cancel", cx, by, cw, 17, cancel, TurtButton.Variant.SECONDARY, Kit.state(mx, my, cx, by, cw, 17, true)));
      boolean justSaved = !dirty && System.currentTimeMillis() - savedAt < 2500;
      String status = dirty ? "Not saved yet" : justSaved ? "Saved" : "No changes";
      int col = dirty ? t.gold : justSaved ? t.accentText : t.faint;
      if (dirty) PixelBox.shape(ctx, x + 8, by + 6, 4, 4, 0, t.gold);
      Paint.text(ctx, f, Paint.fit(f, status, cx - x - 24, 1f), x + (dirty ? 16 : 8), by + 5, col);
   }
}
