package com.turtmod.ui.kit;

import com.turtmod.ui.menu.Paint;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.class_11908;
import net.minecraft.class_11909;
import net.minecraft.class_2561;
import net.minecraft.class_327;
import net.minecraft.class_332;
import net.minecraft.class_437;

/**
 * Dev-only "Style guide" (Turtle Flat living reference): every kit widget in every state, Dark on the left and Light on the right.
 * Toggles and segmented controls in the "live" rows react to the mouse. Opened by the dev hook "style".
 */
public final class StyleGuideScreen extends class_437 {
   private final class_437 parent;
   private final List<Kit.Hit> hits = new ArrayList<>();
   private boolean liveOn = true;
   private int liveSeg = 1, tab;
   private float scroll;

   public StyleGuideScreen(class_437 parent) {
      super(class_2561.method_43470("Style guide"));
      this.parent = parent;
   }

   @Override
   public void method_25394(class_332 ctx, int mx, int my, float delta) {
      this.hits.clear();
      int sw = this.field_22789, sh = this.field_22790;
      int half = sw / 2;
      int accent = com.turtmod.ui.shell.ShellTheme.rawAccent();
      this.column(ctx, Tokens.dark(accent), 0, half, sh, mx, my, "dark");
      this.column(ctx, Tokens.paper(accent), half, sw - half, sh, mx, my, "paper");
   }

   private void column(class_332 ctx, Tokens t, int x0, int w, int sh, int mx, int my, String tag) {
      Tokens.force(t);
      try {
         class_327 f = this.field_22793;
         ctx.method_25294(x0, 0, x0 + w, sh, t.bg);
         float x = x0 + 10, y = 8 - this.scroll, cw = w - 20;
         y += PageHeader.draw(ctx, f, tag + ":tab", x, y, cw, "Style guide",
            "Every widget, every state. Esc to close.", new String[]{"Widgets", "Cards", "Type"}, this.tab, mx, my,
            this.hits) + 8;
         String[] states = {"Normal", "Hover", "Pressed", "Off"};
         Kit.State[] st = {Kit.State.NORMAL, Kit.State.HOVER, Kit.State.PRESSED, Kit.State.DISABLED};

         PageHeader.section(ctx, f, "Buttons", x, y);
         y += 10;
         TurtButton.Variant[] vs = TurtButton.Variant.values();
         float bw = Math.min(56, (cw - 3 * 4) / 4);
         for (int s = 0; s < st.length; s++) {
            for (int v = 0; v < vs.length; v++) {
               String label = switch (vs[v]) {
                  case PRIMARY -> "Save";
                  case SECONDARY -> "Cancel";
                  case GHOST -> "More";
                  case DANGER -> "Delete";
               };
               TurtButton.draw(ctx, f, "-", x + v * (bw + 4), y, bw, 16, label, vs[v], st[s]);
            }
            Paint.uiText(ctx, f, states[s], Math.round(x + 4 * (bw + 4)), Math.round(y + 4), t.faint);
            y += 19;
         }

         y += 4;
         PageHeader.section(ctx, f, "Toggles", x, y);
         y += 10;
         for (int s = 0; s < st.length; s++) {
            float tx = x + s * 46;
            IOToggle.draw(ctx, f, tag + "on" + s, tx, y, true, st[s]);
            IOToggle.draw(ctx, f, tag + "off" + s, tx, y + 17, false, st[s]);
            Paint.uiText(ctx, f, states[s], tx, y + 34, t.faint);
         }
         this.hits.add(IOToggle.draw(ctx, f, "live", x + 4 * 46, y + 8, this.liveOn, true, mx, my));
         Paint.uiText(ctx, f, "Live", x + 4 * 46, y + 34, t.faint);
         y += 46;

         PageHeader.section(ctx, f, "Segmented", x, y);
         y += 10;
         Segmented.draw(ctx, f, "seg", x, y, Math.min(cw, 180), 16, new String[]{"Hand", "Ground", "Slot"},
            this.liveSeg, true, mx, my, this.hits);
         y += 20;
         Segmented.draw(ctx, f, "-", x, y, Math.min(cw, 180), 16, new String[]{"Hand", "Ground", "Slot"}, 0, false,
            mx, my, null);
         y += 24;

         PageHeader.section(ctx, f, "Card + scute", x, y);
         y += 10;
         PixelBox.box(ctx, x, y, Math.min(cw, 180), 40, t.card, t.line);
         PixelBox.scute(ctx, x + 8, y + 8, 12, t.accent);
         Paint.uiText(ctx, f, "Hit color", Math.round(x + 26), Math.round(y + 8), t.text);
         Paint.uiText(ctx, f, Paint.uiFit(f, "Tints players when you hit them.", Math.min(cw, 180) - 32), Math.round(x + 26), Math.round(y + 20), t.muted);
         PixelBox.spinner(ctx, x + Math.min(cw, 180) + 8, y + 14, 8, t.accent);
         PixelBox.scute(ctx, x + Math.min(cw, 180) + 8, y - 2, 16, t.gold);
         y += 48;

         PageHeader.section(ctx, f, "Type", x, y);
         y += 10;
         Kit.drawTitle(ctx, f, "Toggle sprint", x, y, t);
         y += 20;
         Paint.uiText(ctx, f, "Setting title", x, y, t.text);
         Paint.uiText(ctx, f, "One line that says what it does, in plain words.", x, y + 10, t.muted);
         Paint.uiText(ctx, f, "Disabled or placeholder text", x, y + 20, t.faint);
         Paint.uiText(ctx, f, "0123456789  FPS 144  -> 98%", x, y + 30, t.accentText);
         y += 44;

         PageHeader.section(ctx, f, "Swatches", x, y);
         y += 10;
         int[] sw = {t.bg, t.card, t.raised, t.line, t.text, t.muted, t.faint, t.well, t.accent, t.danger, t.gold};
         for (int i = 0; i < sw.length; i++) PixelBox.box(ctx, x + i * 15, y, 13, 13, sw[i], t.line);
      } finally {
         Tokens.release();
      }
   }

   @Override
   public boolean method_25402(class_11909 click, boolean doubled) {
      for (Kit.Hit h : this.hits) {
         if (!h.in(click.comp_4798(), click.comp_4799())) continue;
         String id = h.id();
         if (id.equals("live")) this.liveOn = !this.liveOn;
         else if (id.startsWith("seg:")) this.liveSeg = Integer.parseInt(id.substring(4));
         else if (id.contains(":tab:")) this.tab = Integer.parseInt(id.substring(id.lastIndexOf(':') + 1));
         else continue;
         return true;
      }
      return super.method_25402(click, doubled);
   }

   @Override
   public boolean method_25401(double mx, double my, double h, double v) {
      this.scroll = Math.max(0, this.scroll - (float) v * 20);
      return true;
   }

   @Override
   public boolean method_25404(class_11908 input) {
      if (input.comp_4795() == 256) {
         this.method_25419();
         return true;
      }
      return super.method_25404(input);
   }

   @Override
   public void method_25419() {
      this.field_22787.method_1507(this.parent);
   }

}
