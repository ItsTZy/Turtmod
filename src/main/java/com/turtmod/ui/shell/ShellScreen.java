package com.turtmod.ui.shell;

import com.turtmod.ui.Motion;
import com.turtmod.ui.menu.Paint;
import com.turtmod.ui.menu.TurtMenuScreen;
import com.turtmod.utils.TurtLogger;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.class_11905;
import net.minecraft.class_11908;
import net.minecraft.class_11909;
import net.minecraft.class_2561;
import net.minecraft.class_310;
import net.minecraft.class_327;
import net.minecraft.class_332;
import net.minecraft.class_437;

/**
 * Base of TurtMod's full-screen menus (Home, Play, Worlds): background, the icon rail, Ctrl+K, toasts, a short fade
 * and slide in, and a safety net: if the screen throws while drawing or handling input, it is switched off for this
 * session and the vanilla screen opens instead, so a bug can never trap you in a broken menu.
 */
public abstract class ShellScreen extends class_437 {
   public record Hit(String kind, float x, float y, float w, float h, Object p) {
      public boolean in(double mx, double my) {
         return mx >= x && mx < x + w && my >= y && my < y + h;
      }
   }

   protected final List<Hit> hits = new ArrayList<>();
   protected final ShellRail rail = new ShellRail();
   protected float open, time, dt = 1f / 60f;
   private long lastNs = System.nanoTime();
   protected ShellPalette palette;
   private boolean crashed;
   /** Dev smoke tests only: the simple class name of a Shell screen that should throw once while drawing. */
   public static String devCrash;
   /** Dev smoke tests only: open Ctrl+K right away (key modifiers can't be faked from outside the game). */
   public static boolean devPalette;

   protected ShellScreen(String title) {
      super(class_2561.method_43470(title));
   }

   /** Rail item to highlight ("home", "play", "worlds"). */
   protected abstract String railActive();

   /** Draws the page into the area right of the rail. */
   protected abstract void drawContent(class_332 ctx, int mx, int my, float x, float y, float w, float h);

   /** A click on one of the page's own hits. */
   protected abstract boolean onHit(Hit h, int button, double mx, double my);

   /** The vanilla screen to fall back to when this one breaks. */
   protected abstract class_437 fallback();

   /** Remember that this screen broke (the swap leaves vanilla's screen alone until restart). */
   protected abstract void markFailed();

   /** Esc. Default: nothing (main-menu style). */
   protected void back() {
   }

   /** Extra Ctrl+K sources of this page (the rail's places are always there). */
   protected void paletteSources(List<ShellPalette.Source> out) {
   }

   protected class_327 font() {
      return this.field_22793;
   }

   protected void crash(String where, Throwable t) {
      if (this.crashed) return;
      this.crashed = true;
      markFailed();
      TurtLogger.error("TurtMod " + this.getClass().getSimpleName() + " failed in " + where + ", using vanilla's screen until restart: " + t);
      t.printStackTrace();
      class_310 mc = class_310.method_1551();
      mc.execute(() -> mc.method_1507(this.fallback()));
   }

   // ------------------------------------------------------------------ render

   @Override
   public void method_25420(class_332 ctx, int mx, int my, float delta) {
      // drawn in render (background + darkening)
   }

   @Override
   public void method_25394(class_332 ctx, int mx, int my, float delta) {
      if (this.crashed) return;
      try {
         ShellTheme.refresh();
         long now = System.nanoTime();
         this.dt = Math.min((now - this.lastNs) / 1e9f, 0.1f);
         this.lastNs = now;
         this.time += this.dt;
         this.open = Paint.approach(this.open, 1f, this.dt, 9f);
         this.hits.clear();
         int sw = this.field_22789, sh = this.field_22790;
         int pmx = this.palette != null ? -1000 : mx, pmy = this.palette != null ? -1000 : my;
         if (devCrash != null && devCrash.equals(this.getClass().getSimpleName())) {
            devCrash = null;
            throw new IllegalStateException("dev: forced crash");
         }
         this.drawBackground(ctx, sw, sh, delta);
         float x0 = ShellRail.W + 14;
         float slide = Motion.slide((1f - this.open) * 10f);
         this.drawContent(ctx, pmx, pmy, x0 + slide, 12, sw - x0 - 14, sh - 24);
         if (this.open < 0.99f) ctx.method_25294(0, 0, sw, sh, Paint.alpha(0xFF000000, (1f - this.open) * 0.6f));
         this.rail.render(ctx, this.font(), pmx, pmy, sh, this.railActive(), this.dt, this.hits);
         if (this.rail.quitDown >= 0 && System.currentTimeMillis() - this.rail.quitDown >= ShellRail.QUIT_HOLD_MS) {
            this.rail.quitDown = -1;
            this.field_22787.method_1592();
         }
         if (devPalette) {
            devPalette = false;
            this.openPalette();
         }
         ShellToasts.render(ctx, this.font(), sw / 2f, sh - 14);
         if (this.palette != null) {
            this.palette.render(ctx, this.font(), sw, sh, mx, my);
            if (this.palette.closed()) this.palette = null;
         }
         super.method_25394(ctx, mx, my, delta);
      } catch (Throwable t) {
         this.crash("render", t);
      }
   }

   /** Your menu background picture (if on), else the vanilla panorama; then a soft dark wash for readable text. */
   protected void drawBackground(class_332 ctx, int sw, int sh, float delta) {
      if (!com.turtmod.ui.MenuBackground.render(ctx, sw, sh)) this.method_57728(ctx, delta);
      com.turtmod.ui.kit.Tokens t = com.turtmod.ui.kit.Tokens.cur();
      if (t.light > 0f) ctx.method_25294(0, 0, sw, sh, Paint.alpha(t.bg, 0.86f * t.light));   // Paper Sand: a sand wash so dark text reads
      if (t.light < 1f) {
         float d = 1f - t.light;
         ctx.method_25294(0, 0, sw, sh, Paint.alpha(0x55070A0E, d));
         Paint.hGradient(ctx, 0, 0, sw * 0.6f, sh, Paint.alpha(0x7305070A, d), 0x0005070A);   // one smooth left-to-right darkening
      }
   }

   // ------------------------------------------------------------------ helpers for pages

   protected boolean hover(int mx, int my, float x, float y, float w, float h) {
      return mx >= x && mx < x + w && my >= y && my < y + h;
   }

   /** Card colours: solid, so nothing behind shows through as lines and inner pictures can be rounded cleanly. */
   public static int CARD = 0xFF141820, CARD_HOVER = 0xFF1C222B;   // follow the kit theme (TurtMenuScreen.syncTokens)

   /** A flat pixel-cornered card (no shadow, no bevel: cards aren't buttons); the border brightens on hover. */
   protected void card(class_332 ctx, float x, float y, float w, float h, boolean hov) {
      int line = TurtMenuScreen.LINE;
      com.turtmod.ui.kit.PixelBox.box(ctx, x, y, w, h, hov ? CARD_HOVER : CARD, hov ? Paint.mix(line, TurtMenuScreen.ACCENT, 0.45f) : line);
   }

   /** Small caps caption. */
   protected void caption(class_332 ctx, String s, float x, float y) {
      com.turtmod.ui.kit.Kit.drawHeading(ctx, this.font(), s, x, y - 1, 1, TurtMenuScreen.FAINT);   // pixel font, uppercase
   }

   /** A kit bevel button (primary when {@code accent}); adds a hit. Returns its width. */
   protected float pill(class_332 ctx, int mx, int my, float x, float y, String label, String kind, Object p, boolean accent) {
      class_327 f = this.font();
      float w = f.method_1727(label) + 18, h = 17;
      com.turtmod.ui.kit.TurtButton.draw(ctx, f, kind, x, y, w, h, label,
         accent ? com.turtmod.ui.kit.TurtButton.Variant.PRIMARY : com.turtmod.ui.kit.TurtButton.Variant.SECONDARY,
         com.turtmod.ui.kit.Kit.state(mx, my, x, y, w, h, true));
      this.hits.add(new Hit(kind, x, y, w, h, p));
      return w;
   }

   public static String ago(long t) {
      if (t <= 0) return "";
      long m = Math.max(0, (System.currentTimeMillis() - t) / 60000L);
      return m < 1 ? "just now" : m < 60 ? m + "m ago" : m < 1440 ? (m / 60) + "h ago" : (m / 1440) + "d ago";
   }

   // ------------------------------------------------------------------ rail + palette

   private boolean railAction(String kind) {
      class_310 mc = this.field_22787;
      if (!kind.equals("more")) this.rail.moreOpen = false;
      switch (kind) {
         case "home" -> {
            if (!(this instanceof com.turtmod.ui.shell.home.HomeScreen)) mc.method_1507(new com.turtmod.ui.shell.home.HomeScreen());
         }
         case "play" -> {
            if (!(this instanceof com.turtmod.ui.menu.TurtServersScreen)) mc.method_1507(new net.minecraft.class_500(this));
         }
         case "worlds" -> {
            if (!(this instanceof com.turtmod.ui.shell.worlds.WorldsScreen)) mc.method_1507(new net.minecraft.class_526(this));
         }
         case "wardrobe" -> mc.method_1507(new com.turtmod.ui.menu.SkinsScreen(this));
         case "gallery" -> mc.method_1507(new com.turtmod.ui.menu.GalleryScreen(this));
         case "mods" -> mc.method_1507(new com.turtmod.ui.menu.ModsScreen(this));
         case "settings" -> mc.method_1507(new TurtMenuScreen(this));
         case "more" -> this.rail.moreOpen = !this.rail.moreOpen;
         case "options" -> mc.method_1507(new net.minecraft.class_429(this, mc.field_1690));
         case "realms" -> mc.method_1507(new net.minecraft.class_4325(this));
         case "lang" -> mc.method_1507(new net.minecraft.class_426(this, mc.field_1690, mc.method_1526()));
         case "access" -> mc.method_1507(new net.minecraft.class_4189(this, mc.field_1690));
         case "quit" -> this.rail.quitDown = System.currentTimeMillis();
         default -> {
            return false;
         }
      }
      return true;
   }

   protected void openPalette() {
      List<ShellPalette.Source> src = new ArrayList<>();
      src.add((q, out) -> {
         for (int i = 0; i < ShellRail.ITEMS.length; i++) {
            Object[] it = ShellRail.ITEMS[i];
            String label = (String) it[1];
            float sc;
            if (q.isEmpty()) sc = -i;
            else {
               com.turtmod.ui.menu.MenuSearch.Result r = com.turtmod.ui.menu.MenuSearch.score(
                  new com.turtmod.ui.menu.MenuSearch.Entry(label, (String) it[0], "open go to " + it[0], List.of()), q);
               if (r == null) continue;
               sc = r.score();
            }
            String kind = (String) it[0];
            out.add(new ShellPalette.Item("Go to", label, "", (String[]) it[2], sc, () -> this.railAction(kind)));
         }
      });
      this.paletteSources(src);
      ShellCommands.addAll(src, this, true);
      this.palette = new ShellPalette(src);
   }

   // ------------------------------------------------------------------ input (all guarded)

   @Override
   public boolean method_25402(class_11909 click, boolean doubled) {
      try {
         double mx = click.comp_4798(), my = click.comp_4799();
         int button = click.method_74245();
         if (this.palette != null) {
            this.palette.click(mx, my);
            if (this.palette.closed()) this.palette = null;
            return true;
         }
         for (int i = this.hits.size() - 1; i >= 0; i--) {
            Hit h = this.hits.get(i);
            if (!h.in(mx, my)) continue;
            if (h.kind().startsWith("rail:")) {
               if (button != 0) return true;
               com.turtmod.ui.TurtSounds.click();
               return this.railAction(h.kind().substring(5));
            }
            if (this.rail.moreOpen) this.rail.moreOpen = false;
            if (this.onHit(h, button, mx, my)) {
               com.turtmod.ui.TurtSounds.click();
               return true;
            }
         }
         this.rail.moreOpen = false;
         return super.method_25402(click, doubled);
      } catch (Throwable t) {
         this.crash("click", t);
         return true;
      }
   }

   @Override
   public boolean method_25406(class_11909 click) {
      this.rail.quitDown = -1;   // let go before the ring filled: no quit
      try {
         return super.method_25406(click);
      } catch (Throwable t) {
         this.crash("release", t);
         return true;
      }
   }

   @Override
   public boolean method_25404(class_11908 input) {
      try {
         int key = input.comp_4795();
         if (this.palette != null) {
            this.palette.key(key);
            if (this.palette.closed()) this.palette = null;
            return true;
         }
         if (key == 75 && (input.comp_4797() & 2) != 0) {   // Ctrl+K
            this.openPalette();
            return true;
         }
         if (key == 256) {
            if (this.rail.moreOpen) this.rail.moreOpen = false;
            else this.back();
            return true;
         }
         return super.method_25404(input);
      } catch (Throwable t) {
         this.crash("key", t);
         return true;
      }
   }

   @Override
   public boolean method_25400(class_11905 input) {
      try {
         if (this.palette != null) {
            this.palette.chr((char) input.comp_4793());
            return true;
         }
         return super.method_25400(input);
      } catch (Throwable t) {
         this.crash("type", t);
         return true;
      }
   }

   @Override
   public boolean method_25422() {
      return false;   // Esc goes through back()
   }

   @Override
   public void method_25432() {
      super.method_25432();
      ShellImages.releaseAll();
   }
}
