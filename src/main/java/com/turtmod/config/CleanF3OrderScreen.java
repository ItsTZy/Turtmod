package com.turtmod.config;

import com.turtmod.TurtModClient;
import com.turtmod.hud.CustomThemeRenderer;
import com.turtmod.ui.menu.Paint;
import com.turtmod.ui.menu.TurtMenuScreen;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.class_11909;
import net.minecraft.class_2561;
import net.minecraft.class_327;
import net.minecraft.class_332;
import net.minecraft.class_437;

/**
 * BetterF3-style line manager for Clean F3: one row per line with an On/Off toggle and up/down arrows that
 * reorder {@code cleanF3Order} and flip the per-line visibility flags. A live preview on the right shows
 * exactly what the F3 overlay will look like (order + which lines are on + the global colours).
 */
public class CleanF3OrderScreen extends class_437 {
   private final class_437 parent;

   public CleanF3OrderScreen(class_437 parent) {
      super(class_2561.method_43470("Clean F3 — Lines"));
      this.parent = parent;
   }

   private static String labelFor(String key) {
      return switch (key) {
         case "fps" -> "FPS";
         case "pos" -> "XYZ";
         case "block" -> "Block";
         case "chunk" -> "Chunk";
         case "light" -> "Light";
         case "facing" -> "Facing";
         case "speed" -> "Speed";
         case "biome" -> "Biome";
         case "dim" -> "Dimension";
         case "daytime" -> "Time";
         case "held" -> "Held";
         case "mem" -> "Mem";
         case "look" -> "Looking at";
         default -> key;
      };
   }

   /** A representative value for the preview (works even outside a world). */
   private static String sampleFor(String key) {
      return switch (key) {
         case "fps" -> "120 | Ping: 24ms";
         case "pos" -> "12.34 / 64.00 / -8.10";
         case "block" -> "12 64 -9";
         case "chunk" -> "0 -1 | Local 12 0 7";
         case "light" -> "15 block, 15 sky";
         case "facing" -> "NORTH (-12.4 / 3.1)";
         case "speed" -> "4.32 m/s";
         case "biome" -> "minecraft:plains";
         case "dim" -> "minecraft:overworld";
         case "daytime" -> "Day 42 | 08:15";
         case "held" -> "Netherite Sword";
         case "mem" -> "38% 1200MB/3072MB";
         case "look" -> "block 10 63 -4";
         default -> "…";
      };
   }

   private static boolean enabled(TurtModConfig c, String key) {
      return switch (key) {
         case "fps" -> c.hud.cleanF3ShowFpsPing;
         case "pos" -> c.hud.cleanF3ShowPosition;
         case "block" -> c.hud.cleanF3ShowBlock;
         case "chunk" -> c.hud.cleanF3ShowChunk;
         case "light" -> c.hud.cleanF3ShowLight;
         case "facing" -> c.hud.cleanF3ShowFacing;
         case "speed" -> c.hud.cleanF3ShowSpeed;
         case "biome" -> c.hud.cleanF3ShowBiome;
         case "dim" -> c.hud.cleanF3ShowDimension;
         case "daytime" -> c.hud.cleanF3ShowDayTime;
         case "held" -> c.hud.cleanF3ShowHeldItem;
         case "mem" -> c.hud.cleanF3ShowMemory;
         case "look" -> c.hud.cleanF3ShowLookingAt;
         default -> true;
      };
   }

   private static void setEnabled(TurtModConfig c, String key, boolean v) {
      switch (key) {
         case "fps" -> c.hud.cleanF3ShowFpsPing = v;
         case "pos" -> c.hud.cleanF3ShowPosition = v;
         case "block" -> c.hud.cleanF3ShowBlock = v;
         case "chunk" -> c.hud.cleanF3ShowChunk = v;
         case "light" -> c.hud.cleanF3ShowLight = v;
         case "facing" -> c.hud.cleanF3ShowFacing = v;
         case "speed" -> c.hud.cleanF3ShowSpeed = v;
         case "biome" -> c.hud.cleanF3ShowBiome = v;
         case "dim" -> c.hud.cleanF3ShowDimension = v;
         case "daytime" -> c.hud.cleanF3ShowDayTime = v;
         case "held" -> c.hud.cleanF3ShowHeldItem = v;
         case "mem" -> c.hud.cleanF3ShowMemory = v;
         case "look" -> c.hud.cleanF3ShowLookingAt = v;
         default -> { }
      }
   }

   private List<String> order() {
      TurtModConfig cfg = TurtModClient.getConfig();
      if (cfg.hud.cleanF3Order == null || cfg.hud.cleanF3Order.isEmpty()) {
         cfg.hud.cleanF3Order = TurtModConfig.Hud.defaultCleanF3Order();
      }
      return cfg.hud.cleanF3Order;
   }

   // menu-style layout; hits are rebuilt every frame ({x, y, w, h, kind, index})
   private final List<float[]> hits = new ArrayList<>();
   private float scroll, scrollTarget, maxScroll, open;
   private long lastNs = System.nanoTime();
   private static final int ROW = 20;

   @Override
   public void method_25394(class_332 ctx, int mx, int my, float delta) {
      com.turtmod.ui.shell.ShellTheme.refresh();   // kit theme colours
      long now = System.nanoTime();
      float dt = Math.min((now - this.lastNs) / 1e9f, 0.1f);
      this.lastNs = now;
      this.open = Paint.approach(this.open, 1f, dt, 14f);
      this.scroll = Paint.approach(this.scroll, this.scrollTarget, dt, 18f);
      this.hits.clear();
      TurtModConfig cfg = TurtModClient.getConfig();
      class_327 f = this.field_22793;
      List<String> order = order();

      int sw = this.field_22789, sh = this.field_22790;
      boolean showPreview = sw >= 420;
      float pw = Math.min(sw - 24, showPreview ? 470 : 260), ph = Math.min(sh - 24, 300);
      float px = (sw - pw) / 2f, py = (sh - ph) / 2f + (1f - this.open) * 6f;
      Paint.shadow(ctx, px, py, pw, ph, 10, 10, 0xFF000000);
      com.turtmod.ui.kit.PixelBox.round(ctx, px, py, pw, ph, 10, TurtMenuScreen.PANEL);
      Paint.uiText(ctx, f, "Clean F3 lines", px + 12, py + 11, TurtMenuScreen.TEXT);
      Paint.uiTextScaled(ctx, f, "switch lines on/off and move them up or down", px + 12 + Paint.uiWidth(f, "Clean F3 lines") + 8, py + 12.5f, 0.75f, TurtMenuScreen.FAINT);
      Paint.rect(ctx, px, py + 29, pw, 1, TurtMenuScreen.LINE);

      // list
      float lx = px + 8, ly = py + 34, lw = showPreview ? 240 : pw - 16, lh = ph - 34 - 30;
      ctx.method_44379((int) lx, (int) ly, (int) (lx + lw), (int) (ly + lh));
      for (int i = 0; i < order.size(); i++) {
         String key = order.get(i);
         float y = ly + i * ROW - this.scroll;
         if (y + ROW < ly || y > ly + lh) continue;
         boolean on = enabled(cfg, key);
         boolean hov = mx >= lx && mx < lx + lw && my >= Math.max(y, ly) && my < Math.min(y + ROW - 2, ly + lh);
         com.turtmod.ui.kit.PixelBox.round(ctx, lx, y, lw, ROW - 2, 5, hov ? TurtMenuScreen.ROW_HOVER : TurtMenuScreen.SURFACE);
         Paint.uiTextScaled(ctx, f, String.valueOf(i + 1), lx + 6, y + 6, 0.75f, TurtMenuScreen.FAINT);
         Paint.uiText(ctx, f, labelFor(key), lx + 20, y + 5, on ? TurtMenuScreen.TEXT : TurtMenuScreen.FAINT);
         // up / down
         float ax = lx + lw - 72;
         this.arrow(ctx, f, mx, my, ax, y + 2, "\u25b2", i > 0, i, 1, ly, lh);
         this.arrow(ctx, f, mx, my, ax + 16, y + 2, "\u25bc", i < order.size() - 1, i, 2, ly, lh);
         // switch (whole right strip toggles)
         float tx = lx + lw - 34;
         com.turtmod.ui.kit.IOToggle.draw(ctx, f, "f3:" + i, tx + 2, y + 2, on, com.turtmod.ui.kit.Kit.State.NORMAL);
         this.hit(tx, y, 34, ROW - 2, 0, i, ly, lh);
      }
      this.maxScroll = Math.max(0, order.size() * ROW - lh);
      this.scrollTarget = Math.max(0, Math.min(this.scrollTarget, this.maxScroll));
      ctx.method_44380();

      // live preview
      if (showPreview) {
         float vx = lx + lw + 10, vw = px + pw - 8 - vx;
         com.turtmod.ui.kit.PixelBox.round(ctx, vx, ly, vw, lh, 6, 0xFF0D1015);
         Paint.uiTextScaled(ctx, f, "PREVIEW", vx + 8, ly + 6, 0.7f, TurtMenuScreen.FAINT);
         int labelColor = cfg.hud.cleanF3ThemeColors ? CustomThemeRenderer.getAccentColor(cfg) : cfg.hud.cleanF3LabelColor;
         int valueColor = cfg.hud.cleanF3ThemeColors ? CustomThemeRenderer.getTextColor(cfg) : cfg.hud.cleanF3ValueColor;
         int bg = (Math.max(0, Math.min(255, cfg.hud.cleanF3BackgroundAlpha)) << 24) | 0x505050;
         ctx.method_44379((int) vx, (int) ly, (int) (vx + vw), (int) (ly + lh));
         int yy = (int) ly + 18;
         for (String key : order) {
            if (!enabled(cfg, key)) continue;
            String label = labelFor(key) + ": ";
            String val = sampleFor(key);
            int tx = (int) vx + 8;
            if (cfg.hud.cleanF3ShowBackground) {
               ctx.method_25294(tx - 1, yy - 1, tx + Paint.uiWidth(f, label + val) + 1, yy + 9, bg);
            }
            ctx.method_51433(f, label, tx, yy, labelColor, cfg.hud.cleanF3Shadow);
            ctx.method_51433(f, val, tx + Paint.uiWidth(f, label), yy, valueColor, cfg.hud.cleanF3Shadow);
            yy += 10;
         }
         ctx.method_44380();
      }

      // footer
      float fy = py + ph - 21;
      Paint.rect(ctx, px, fy - 5, pw, 1, TurtMenuScreen.LINE);
      int onCount = 0;
      for (String k : order) if (enabled(cfg, k)) onCount++;
      Paint.uiText(ctx, f, onCount + " of " + order.size() + " lines on", px + 12, fy + 4, TurtMenuScreen.MUTED);
      float bx = px + pw - 10;
      bx -= Paint.uiWidth(f, "Done") + 14;
      this.button(ctx, f, mx, my, bx, fy, "Done", 3, TurtMenuScreen.ACCENT, TurtMenuScreen.ACCENT_INK);
      bx -= Paint.uiWidth(f, "Reset order") + 14 + 4;
      this.button(ctx, f, mx, my, bx, fy, "Reset order", 4, TurtMenuScreen.SURFACE, TurtMenuScreen.TEXT);
   }

   private void hit(float x, float y, float w, float h, int kind, int index, float clipY, float clipH) {
      float top = Math.max(y, clipY), bottom = Math.min(y + h, clipY + clipH);
      if (bottom - top >= 1) this.hits.add(new float[]{x, top, w, bottom - top, kind, index});
   }

   private void arrow(class_332 ctx, class_327 f, int mx, int my, float x, float y, String glyph, boolean enabled, int index, int kind, float clipY, float clipH) {
      boolean hov = enabled && mx >= x && mx < x + 14 && my >= y && my < y + 14;
      com.turtmod.ui.kit.PixelBox.round(ctx, x, y, 14, 14, 4, hov ? TurtMenuScreen.SURFACE_2 : 0);
      com.turtmod.ui.shell.ShellIcons.draw(ctx, com.turtmod.ui.kit.TurtButton.glyphFor(glyph.charAt(0)), x + 3, y + 3, 8, enabled ? (hov ? TurtMenuScreen.TEXT : TurtMenuScreen.MUTED) : 0x33FFFFFF);
      if (enabled) this.hit(x, y, 14, 14, kind, index, clipY, clipH);
   }

   private void button(class_332 ctx, class_327 f, int mx, int my, float x, float y, String label, int kind, int fill, int text) {
      float w = Paint.uiWidth(f, label) + 14;
      boolean hov = mx >= x && mx < x + w && my >= y && my < y + 15;
      com.turtmod.ui.kit.TurtButton.legacy(ctx, f, x, y, w, 15, label, fill, mx, my, 1f);
      this.hits.add(new float[]{x, y, w, 15, kind, -1});
   }

   @Override
   public boolean method_25402(class_11909 click, boolean doubled) {
      double mx = click.comp_4798(), my = click.comp_4799();
      TurtModConfig cfg = TurtModClient.getConfig();
      List<String> order = order();
      for (int i = this.hits.size() - 1; i >= 0; i--) {
         float[] h = this.hits.get(i);
         if (mx < h[0] || mx >= h[0] + h[2] || my < h[1] || my >= h[1] + h[3]) continue;
         int idx = (int) h[5];
         switch ((int) h[4]) {
            case 0 -> setEnabled(cfg, order.get(idx), !enabled(cfg, order.get(idx)));
            case 1 -> java.util.Collections.swap(order, idx, idx - 1);
            case 2 -> java.util.Collections.swap(order, idx, idx + 1);
            case 3 -> { this.method_25419(); return true; }
            case 4 -> cfg.hud.cleanF3Order = TurtModConfig.Hud.defaultCleanF3Order();
            default -> { continue; }
         }
         ConfigManager.save(cfg);
         return true;
      }
      return super.method_25402(click, doubled);
   }

   @Override
   public boolean method_25401(double mx, double my, double h, double v) {
      this.scrollTarget = (float) Math.max(0, Math.min(this.maxScroll, this.scrollTarget - v * 30));
      return true;
   }

   @Override
   public void method_25419() {
      ConfigManager.save(TurtModClient.getConfig());
      if (this.field_22787 != null) {
         this.field_22787.method_1507(this.parent);
      }
   }
}
