package com.turtmod.ui.shell;

import com.turtmod.ui.Motion;
import com.turtmod.ui.menu.Paint;
import com.turtmod.ui.menu.TurtMenuScreen;
import java.util.List;
import net.minecraft.class_327;
import net.minecraft.class_332;

/**
 * The icon rail on the left of every Shell screen: 44 px of icons that widens to 140 px with labels while hovered.
 * Quit sits at the bottom behind a hold-to-quit ring, and "More" opens Options / Realms / Language / Accessibility.
 */
public final class ShellRail {
   public static final float W = 44f, W_OPEN = 140f;
   private static final float ITEM = 26f;
   static final long QUIT_HOLD_MS = 650;

   /** {kind, label, glyph}. */
   static final java.util.Map<String, String> RAIL_ITEMS = java.util.Map.of("home", "red_bed", "play", "diamond_sword",
      "worlds", "grass_block", "wardrobe", "leather_chestplate", "gallery", "painting", "mods", "chest", "settings", "turtle_scute");
   static final Object[][] ITEMS = {
      {"home", "Home", ShellIcons.HOME},
      {"play", "Play", ShellIcons.GLOBE},
      {"worlds", "Worlds", ShellIcons.CUBE},
      {"wardrobe", "Wardrobe", ShellIcons.HANGER},
      {"gallery", "Gallery", ShellIcons.IMAGE},
      {"mods", "Mods", ShellIcons.PUZZLE},
      {"settings", "TurtMod", ShellIcons.GEAR}};
   static final String[][] MORE = {{"options", "Options"}, {"realms", "Realms"}, {"lang", "Language"}, {"access", "Accessibility"}};

   private float expand;
   private float step = ITEM;
   boolean moreOpen;
   long quitDown = -1;

   /** Draws the rail; adds "rail:<kind>" hits. Returns the drawn width. */
   float render(class_332 ctx, class_327 f, int mx, int my, int sh, String active, float dt, List<ShellScreen.Hit> hits) {
      float w = W + (W_OPEN - W) * ease(this.expand);
      boolean hov = mx >= 0 && mx < w && my >= 0 && my < sh;
      this.expand = Motion.reduced() ? (hov ? 1f : 0f) : Paint.approach(this.expand, hov ? 1f : 0f, dt, 10f);
      w = W + (W_OPEN - W) * ease(this.expand);
      Paint.rect(ctx, 0, 0, w, sh, Paint.alpha(com.turtmod.ui.kit.Tokens.cur().bg, 0.94f));
      Paint.rect(ctx, w - 1, 0, 1, sh, TurtMenuScreen.LINE);
      com.turtmod.ui.BrandingRenderer.drawLogo(ctx, 11, 10, 22, 22);
      float labelA = Math.max(0f, (this.expand - 0.35f) / 0.65f);
      if (labelA > 0.02f) com.turtmod.ui.kit.Kit.drawHeading(ctx, f, "TurtMod", 40, 17, 1, Paint.alpha(TurtMenuScreen.TEXT, labelA));
      // items shrink on short windows so More / Quit always stay on screen
      float step = Math.max(17f, Math.min(ITEM, (sh - 40 - 8) / (ITEMS.length + 2.4f)));
      this.step = step;
      float y = 40;
      for (Object[] it : ITEMS) {
         this.item(ctx, f, mx, my, w, y, (String) it[0], (String) it[1], (String[]) it[2], it[0].equals(active), labelA, hits);
         y += step;
      }
      // bottom: More, Quit (hold)
      float qy = sh - step - 6, my2 = qy - step;
      this.item(ctx, f, mx, my, w, my2, "more", "More", ShellIcons.DOTS, this.moreOpen, labelA, hits);
      float prog = this.quitDown < 0 ? 0f : Math.min(1f, (System.currentTimeMillis() - this.quitDown) / (float) QUIT_HOLD_MS);
      this.item(ctx, f, mx, my, w, qy, "quit", prog > 0 ? "Keep holding..." : "Quit (hold)", ShellIcons.POWER, false, labelA, hits);
      if (prog > 0) {   // ring around the power icon fills while you hold
         float cx = 22, cy = qy + (this.step - 4) / 2f, r = Math.min(10, (this.step - 4) / 2f + 1);
         int seg = 28, n = Math.round(seg * prog);
         for (int i = 0; i < n; i++) {
            double a0 = -Math.PI / 2 + i * 2 * Math.PI / seg, a1 = -Math.PI / 2 + (i + 1) * 2 * Math.PI / seg;
            Paint.line(ctx, cx + (float) Math.cos(a0) * r, cy + (float) Math.sin(a0) * r, cx + (float) Math.cos(a1) * r, cy + (float) Math.sin(a1) * r, 1.6f, TurtMenuScreen.DANGER);
         }
      }
      if (this.moreOpen) {
         float pw = 110, ph = MORE.length * 16 + 8, px = w + 6, py = Math.max(4, my2 - ph + step);
         Paint.shadow(ctx, px, py, pw, ph, 8, 8, 0xFF000000);
         com.turtmod.ui.kit.PixelBox.round(ctx, px, py, pw, ph, 8, TurtMenuScreen.PANEL);
         float iy = py + 4;
         for (String[] m : MORE) {
            boolean h = mx >= px + 3 && mx < px + pw - 3 && my >= iy && my < iy + 16;
            if (h) com.turtmod.ui.kit.PixelBox.round(ctx, px + 3, iy, pw - 6, 16, 5, TurtMenuScreen.SURFACE_2);
            Paint.text(ctx, f, m[1], px + 10, iy + 4, h ? TurtMenuScreen.TEXT : Paint.mix(TurtMenuScreen.MUTED, TurtMenuScreen.TEXT, 0.6f));
            hits.add(new ShellScreen.Hit("rail:" + m[0], px + 3, iy, pw - 6, 16, null));
            iy += 16;
         }
      }
      return w;
   }

   private void item(class_332 ctx, class_327 f, int mx, int my, float w, float y, String kind, String label, String[] glyph,
                     boolean active, float labelA, List<ShellScreen.Hit> hits) {
      float x = 6, iw = w - 12, ih = this.step - 4;
      boolean hov = mx >= x && mx < x + iw && my >= y && my < y + ih;
      if (active || hov) com.turtmod.ui.kit.PixelBox.round(ctx, x, y, iw, ih, 7, active ? TurtMenuScreen.SURFACE_2 : TurtMenuScreen.ROW_HOVER);
      int col = active ? TurtMenuScreen.ACCENT : hov ? TurtMenuScreen.TEXT : TurtMenuScreen.MUTED;
      String itemId = RAIL_ITEMS.get(kind);
      if (itemId != null) {   // real Minecraft items, drawn pixel-exact
         float box = Math.min(16, ih - 4);
         com.turtmod.ui.kit.ItemIcon.draw(ctx, itemId, 22 - box / 2f, y + (ih - box) / 2f, box);
      } else {
         float gs = Math.min(12, ih - 6);
         ShellIcons.draw(ctx, glyph, 22 - gs / 2f, y + (ih - gs) / 2f, gs, col);
      }
      if (labelA > 0.02f) Paint.text(ctx, f, label, 40, y + ih / 2f - 4, Paint.alpha(active ? TurtMenuScreen.TEXT : Paint.mix(TurtMenuScreen.MUTED, TurtMenuScreen.TEXT, 0.6f), labelA));
      hits.add(new ShellScreen.Hit("rail:" + kind, x, y, iw, ih, null));
   }

   private static float ease(float t) {
      return t * t * (3 - 2 * t);
   }
}
