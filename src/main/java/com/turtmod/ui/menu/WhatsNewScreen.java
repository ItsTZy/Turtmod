package com.turtmod.ui.menu;

import com.turtmod.TurtModClient;
import com.turtmod.config.ConfigManager;
import com.turtmod.config.TurtModConfig;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.class_11908;
import net.minecraft.class_11909;
import net.minecraft.class_2561;
import net.minecraft.class_327;
import net.minecraft.class_332;
import net.minecraft.class_437;
import net.minecraft.class_5481;

/**
 * "What's new" (round 9): release notes bundled in the jar (assets/turtmod/whatsnew.txt). Releases are listed on
 * the left; the ones newer than the last release you opened get a dot. Opening the page marks the newest as seen,
 * which clears the dot on the menu's footer link.
 */
public class WhatsNewScreen extends com.turtmod.ui.kit.ScaledScreen {
   private record Release(String name, List<String> lines) {
   }

   private static List<Release> releases;
   private final class_437 parent;
   private final List<Release> list;
   private final int firstUnseen;   // index of the first release you had already seen (= count of new ones)
   private int sel;
   private float scroll, scrollTarget, maxScroll;
   private final List<float[]> rowHits = new ArrayList<>();

   public WhatsNewScreen(class_437 parent) {
      super(class_2561.method_43470("What's new"));
      this.parent = parent;
      this.list = load();
      TurtModConfig c = TurtModClient.getConfig();
      String seen = c != null ? c.misc.lastSeenRelease : "";
      int n = this.list.size();
      for (int i = 0; i < this.list.size(); i++) {
         if (this.list.get(i).name().equals(seen)) { n = i; break; }
      }
      this.firstUnseen = seen == null || seen.isEmpty() ? Math.min(1, this.list.size()) : n;
      if (c != null && !this.list.isEmpty() && !this.list.get(0).name().equals(seen)) {
         c.misc.lastSeenRelease = this.list.get(0).name();
         ConfigManager.save(c);
      }
   }

   /** True when the bundled notes have a release newer than the last one opened. */
   public static boolean hasUnseen() {
      List<Release> l = load();
      TurtModConfig c = TurtModClient.getConfig();
      return !l.isEmpty() && c != null && !l.get(0).name().equals(c.misc.lastSeenRelease);
   }

   /** The first lines of the newest release notes (Home's News card). */
   public static List<String> latestLines(int n) {
      List<Release> l = load();
      if (l.isEmpty()) return List.of();
      List<String> out = new ArrayList<>();
      for (String s : l.get(0).lines()) {
         String t = s.trim();
         if (t.isEmpty() || t.startsWith("#")) continue;   // headings are for the full page
         out.add(t);
         if (out.size() >= n) break;
      }
      return out;
   }

   private static List<Release> load() {
      if (releases != null) return releases;
      List<Release> out = new ArrayList<>();
      try (InputStream in = WhatsNewScreen.class.getResourceAsStream("/assets/turtmod/whatsnew.txt")) {
         if (in != null) {
            Release cur = null;
            for (String line : new String(in.readAllBytes(), StandardCharsets.UTF_8).split("\\R")) {
               if (line.startsWith("# ") || line.isBlank()) continue;
               if (line.startsWith("## ")) {
                  cur = new Release(line.substring(3).trim(), new ArrayList<>());
                  out.add(cur);
               } else if (cur != null) {
                  cur.lines().add(line);
               }
            }
         }
      } catch (Exception ignored) {
      }
      releases = out;
      return out;
   }

   @Override
   protected void renderScaled(class_332 ctx, int mx, int my, float delta) {
      com.turtmod.ui.shell.ShellTheme.refresh();   // kit theme colours
      class_327 f = this.field_22793;
      int sw = this.field_22789, sh = this.field_22790;
      float pw = com.turtmod.ui.kit.PanelSize.w(sw), ph = com.turtmod.ui.kit.PanelSize.h(sh);
      float px = (sw - pw) / 2f, py = (sh - ph) / 2f;
      Paint.shadow(ctx, px, py, pw, ph, 10, 10, 0xFF000000);
      com.turtmod.ui.kit.PixelBox.round(ctx, px, py, pw, ph, 10, TurtMenuScreen.PANEL);
      Paint.uiText(ctx, f, "What's new", px + 12, py + 11, TurtMenuScreen.TEXT);
      Paint.uiTextScaled(ctx, f, "Esc to go back", px + pw - 12 - Paint.uiWidth(f, "Esc to go back") * Paint.eff(0.7f), py + 12, 0.7f, TurtMenuScreen.FAINT);
      Paint.rect(ctx, px, py + 28, pw, 1, TurtMenuScreen.LINE);

      // left: releases
      float lw = Math.min(130, pw * 0.32f), ly = py + 34;
      this.rowHits.clear();
      for (int i = 0; i < this.list.size(); i++) {
         Release r = this.list.get(i);
         boolean hov = mx >= px + 6 && mx < px + lw && my >= ly && my < ly + 18;
         if (i == this.sel) com.turtmod.ui.kit.PixelBox.round(ctx, px + 6, ly, lw - 6, 17, 5, TurtMenuScreen.SURFACE_2);
         else if (hov) com.turtmod.ui.kit.PixelBox.round(ctx, px + 6, ly, lw - 6, 17, 5, TurtMenuScreen.ROW_HOVER);
         Paint.uiTextScaled(ctx, f, Paint.uiFit(f, r.name(), (lw - 30) / Paint.eff(0.8f), 1f), px + 12, ly + 5, 0.8f, i == this.sel ? TurtMenuScreen.TEXT : TurtMenuScreen.MUTED);
         if (i == 0) {
            Paint.uiTextScaled(ctx, f, "Installed", px + 12, ly + 18, 0.6f, TurtMenuScreen.ACCENT);
         }
         if (i < this.firstUnseen) com.turtmod.ui.kit.PixelBox.round(ctx, px + lw - 10, ly + 7, 4, 4, 2, TurtMenuScreen.ACCENT);
         this.rowHits.add(new float[]{px + 6, ly, lw - 6, i == 0 ? 26 : 18, i});
         ly += i == 0 ? 28 : 20;
      }
      Paint.rect(ctx, px + lw + 4, py + 32, 1, ph - 38, TurtMenuScreen.LINE);

      // right: notes of the picked release
      if (this.list.isEmpty()) return;
      Release r = this.list.get(this.sel);
      float cx = px + lw + 14, cw = pw - lw - 26, top = py + 34, bottom = py + ph - 8;
      this.scroll += (this.scrollTarget - this.scroll) * 0.35f;
      ctx.method_44379((int) cx, (int) top, (int) (cx + cw), (int) bottom);
      float y = top + 2 - this.scroll;
      Paint.uiText(ctx, f, r.name(), cx, y, TurtMenuScreen.TEXT);
      y += 14;
      for (String line : r.lines()) {
         if (line.startsWith("### ")) {
            y += 4;
            Paint.uiTextScaled(ctx, f, line.substring(4).toUpperCase(java.util.Locale.ROOT), cx, y, 0.7f, TurtMenuScreen.FAINT);
            y += 10;
            continue;
         }
         String text = line.startsWith("- ") ? line.substring(2) : line;
         List<class_5481> wrapped = f.method_1728(Paint.ui(text), (int) (cw - 10));
         com.turtmod.ui.kit.PixelBox.round(ctx, cx + 1, y + 3, 3, 3, 1.5f, TurtMenuScreen.ACCENT);
         for (class_5481 w : wrapped) {
            ctx.method_51448().pushMatrix();
            ctx.method_51448().translate(cx + 8, y);
            ctx.method_51430(f, w, 0, 0, TurtMenuScreen.MUTED, false);
            ctx.method_51448().popMatrix();
            y += 11;
         }
         y += 3;
      }
      ctx.method_44380();
      this.maxScroll = Math.max(0, y + this.scroll - bottom + 6);
      this.scrollTarget = Math.max(0, Math.min(this.scrollTarget, this.maxScroll));
   }

   @Override
   protected boolean clickScaled(class_11909 click, boolean doubled) {
      for (float[] h : this.rowHits) {
         if (click.comp_4798() >= h[0] && click.comp_4798() < h[0] + h[2] && click.comp_4799() >= h[1] && click.comp_4799() < h[1] + h[3]) {
            this.sel = (int) h[4];
            this.scroll = this.scrollTarget = 0;
            return true;
         }
      }
      return super.clickScaled(click, doubled);
   }

   @Override
   protected boolean scrollScaled(double mx, double my, double h, double v) {
      this.scrollTarget = (float) Math.max(0, Math.min(this.maxScroll, this.scrollTarget - v * 24));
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
