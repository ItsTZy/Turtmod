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

   /** Drawn over everything (full-bleed pages), after the top bar; hits added here win. */
   protected void drawOverlay(class_332 ctx, int mx, int my, float w, float h) {
   }

   /** The vanilla screen to fall back to when this one breaks. */
   protected abstract class_437 fallback();

   /** Remember that this screen broke (the swap leaves vanilla's screen alone until restart). */
   protected abstract void markFailed();

   /**
    * Full-bleed pages (Home): no rail, the background fills the screen, a thin top bar carries the places, and the
    * page draws at TurtMod's own menu scale (UiScale) into (0, 0, w, h) menu px.
    */
   protected boolean fullBleed() {
      return false;
   }

   /**
    * Full-bleed list pages (Servers, Worlds): the content sits in one panel under the top bar instead of filling the
    * whole screen like Home does.
    */
   /** Does this page host the TurtPet (gets mouse first when the pointer is on it)? */
   protected boolean petActive() {
      return false;
   }

   protected boolean panelPage() {
      return false;
   }

   /** GUI units per menu px while a full-bleed page draws (mouse input is divided by it). */
   protected float uiK = 1f;

   /** Height of the full-bleed top bar, in menu px. */
   protected static final float TOP_H = 28f;

   /** When the quit button was clicked once (a second click within 3 s quits). */
   private static long quitArmedAt;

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
         if (this.fullBleed()) {
            float k = this.uiK = com.turtmod.ui.kit.UiScale.factor();
            int w = (int) Math.floor(sw / k), h = (int) Math.floor(sh / k);
            int smx = (int) Math.floor(pmx / k), smy = (int) Math.floor(pmy / k);
            ctx.method_51448().pushMatrix();
            ctx.method_51448().scale(k, k);
            Paint.pxOverride = com.turtmod.ui.kit.UiScale.px();
            this.field_22789 = w;   // pages and their widgets lay out in menu px
            this.field_22790 = h;
            try {
               float slide = Motion.slide((1f - this.open) * 6f);
               if (this.panelPage()) {
                  com.turtmod.ui.kit.Tokens tk = com.turtmod.ui.kit.Tokens.cur();
                  float pw = Math.min(w - 24, 980), px = Math.round((w - pw) / 2f), py = TOP_H + 8 + com.turtmod.ui.kit.PanelSize.petRoom(), ph = h - py - 12;
                  com.turtmod.ui.kit.PanelSize.mark(w, h, px, pw, py);   // the pet sits on this panel's top edge
                  com.turtmod.ui.kit.PixelBox.box(ctx, px, py + slide, pw, ph, Paint.alpha(tk.bg, 0.93f), tk.line);
                  this.drawContent(ctx, smx, smy, px + 12, py + 10 + slide, pw - 24, ph - 20);
               } else {
                  this.drawContent(ctx, smx, smy, 0, slide, w, h);
               }
               this.drawTopBar(ctx, smx, smy, w);
               this.drawOverlay(ctx, smx, smy, w, h);   // above the bar: tour tips
               if (this.open < 0.99f) ctx.method_25294(0, 0, w, h, Paint.alpha(0xFF000000, (1f - this.open) * 0.6f));
               ShellToasts.render(ctx, this.font(), w / 2f, h - 24);
               super.method_25394(ctx, smx, smy, delta);   // vanilla widgets (search boxes), in menu px too
               if (this.palette != null) {
                  this.palette.render(ctx, this.font(), w, h, (int) Math.floor(mx / k), (int) Math.floor(my / k));
                  if (this.palette.closed()) this.palette = null;
               }
            } finally {
               this.field_22789 = sw;
               this.field_22790 = sh;
               Paint.pxOverride = 0f;
               ctx.method_51448().popMatrix();
            }
            if (this.rail.quitDown >= 0 && System.currentTimeMillis() - this.rail.quitDown >= ShellRail.QUIT_HOLD_MS) {
               this.rail.quitDown = -1;
               this.field_22787.method_1592();
            }
            if (devPalette) {
               devPalette = false;
               this.openPalette();
            }
            return;
         }
         this.uiK = 1f;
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
      if (this.fullBleed()) {   // the world is the page: only a soft shade at the bottom so the cards sit on something
         ctx.method_25296(0, sh / 2, sw, sh, 0x00000000, 0x8C05070A);
         if (this.petActive() && com.turtmod.ui.pet.TurtPet.enabled()) {   // soft dark edges: the eye goes to the middle, where TurtPet lives
            Paint.hGradient(ctx, 0, 0, sw * 0.28f, sh, 0x66000000, 0x00000000);
            Paint.hGradient(ctx, sw * 0.72f, 0, sw * 0.28f + 1, sh, 0x00000000, 0x66000000);
         }
         return;
      }
      com.turtmod.ui.kit.Tokens t = com.turtmod.ui.kit.Tokens.cur();
      if (t.light > 0f) ctx.method_25294(0, 0, sw, sh, Paint.alpha(t.bg, 0.86f * t.light));   // Paper Sand: a sand wash so dark text reads
      if (t.light < 1f) {
         float d = 1f - t.light;
         ctx.method_25294(0, 0, sw, sh, Paint.alpha(0x55070A0E, d));
         Paint.hGradient(ctx, 0, 0, sw * 0.6f, sh, Paint.alpha(0x7305070A, d), 0x0005070A);   // one smooth left-to-right darkening
      }
   }

   /**
    * The full-bleed top bar (menu px): wordmark, places as underlined text tabs, then Mods / TurtMod / More icon
    * buttons, your name + head, and Quit (hold). Adds the same "rail:<kind>" hits the rail does.
    */
   protected void drawTopBar(class_332 ctx, int mx, int my, float w) {
      class_327 f = this.font();
      com.turtmod.ui.kit.Tokens t = com.turtmod.ui.kit.Tokens.cur();
      Paint.rect(ctx, 0, 0, w, TOP_H, Paint.alpha(t.bg, 0.82f));
      Paint.rect(ctx, 0, TOP_H - 1, w, 1, t.line);
      com.turtmod.ui.kit.PixelBox.scute(ctx, 12, 6, 16, Paint.mix(t.well, TurtMenuScreen.ACCENT, 0.25f));
      com.turtmod.ui.kit.Kit.drawHeading(ctx, f, "TurtMod", 34, 7, 2, TurtMenuScreen.ACCENT);
      // places, centred
      String[][] tabs = {{"home", "Home"}, {"play", "Servers"}, {"worlds", "Worlds"}, {"wardrobe", "Wardrobe"}, {"gallery", "Gallery"}};
      float total = 0;
      for (String[] tb : tabs) total += Paint.uiWidth(f, tb[1]) + 20;
      float tx = Math.round((w - total) / 2f);
      String active = this.railActive();
      for (String[] tb : tabs) {
         float lw = Paint.uiWidth(f, tb[1]);
         boolean on = tb[0].equals(active);
         boolean hov = this.hover(mx, my, tx, 0, lw + 20, TOP_H - 1);
         Paint.uiText(ctx, f, tb[1], tx + 10, 11, on ? TurtMenuScreen.TEXT : hov ? Paint.mix(TurtMenuScreen.MUTED, TurtMenuScreen.TEXT, 0.6f) : TurtMenuScreen.MUTED);
         if (on) Paint.rect(ctx, tx + 8, TOP_H - 3, lw + 4, 2, TurtMenuScreen.ACCENT);
         this.hits.add(new Hit("rail:" + tb[0], tx, 0, lw + 20, TOP_H - 1, null));
         tx += lw + 20;
      }
      // right: quit, account, more, TurtMod, mods
      float rx = w - 10 - 18;
      float prog = this.rail.quitDown < 0 ? 0f : Math.min(1f, (System.currentTimeMillis() - this.rail.quitDown) / (float) ShellRail.QUIT_HOLD_MS);
      this.topIcon(ctx, mx, my, rx, 5, ShellIcons.POWER, "rail:quit", prog > 0 ? TurtMenuScreen.DANGER : 0);
      if (prog > 0) Paint.rect(ctx, rx, 22, 18 * prog, 2, TurtMenuScreen.DANGER);
      rx -= 8;
      String name;
      try {
         name = this.field_22787.method_1548().method_1676();
      } catch (RuntimeException e) {
         name = "Player";
      }
      float nw = Paint.uiWidth(f, name);
      rx -= nw + 24;
      boolean ah = this.hover(mx, my, rx - 2, 4, nw + 26, 20);
      if (ah) com.turtmod.ui.kit.PixelBox.shape(ctx, rx - 2, 4, nw + 26, 20, 0, t.hover);
      try {
         net.minecraft.class_8685 skin = com.turtmod.cosmetics.SkinPreviewButton.currentSkin();
         if (skin != null) net.minecraft.class_7532.method_44445(ctx, skin.comp_1626().comp_3627(), Math.round(rx + 2), 6, 16, true, false, -1);
      } catch (RuntimeException ignored) {
      }
      Paint.uiText(ctx, f, name, rx + 22, 11, TurtMenuScreen.TEXT);
      this.hits.add(new Hit("rail:wardrobe", rx - 2, 4, nw + 26, 20, null));
      rx -= 10;
      Paint.rect(ctx, rx + 3, 8, 1, 12, t.line);
      rx -= 22;
      this.topIcon(ctx, mx, my, rx, 5, ShellIcons.DOTS, "rail:more", this.rail.moreOpen ? t.hover : 0);
      float moreX = rx;
      rx -= 22;
      this.topIcon(ctx, mx, my, rx, 5, ShellIcons.GEAR, "rail:settings", 0);
      rx -= 22;
      this.topIcon(ctx, mx, my, rx, 5, ShellIcons.PUZZLE, "rail:mods", 0);
      if (this.rail.moreOpen) {   // Options / Realms / Language / Accessibility
         float mw = 120, mh = ShellRail.MORE.length * 16 + 6;
         float mxx = Math.min(moreX, w - mw - 6), myy = TOP_H + 2;
         com.turtmod.ui.kit.PixelBox.box(ctx, mxx, myy, mw, mh, Paint.alpha(t.bg, 0.98f), t.lineStrong);
         float iy = myy + 3;
         for (String[] m : ShellRail.MORE) {
            boolean h = this.hover(mx, my, mxx + 3, iy, mw - 6, 16);
            if (h) com.turtmod.ui.kit.PixelBox.shape(ctx, mxx + 3, iy, mw - 6, 16, 0, TurtMenuScreen.ACCENT);
            Paint.uiText(ctx, f, m[1], mxx + 10, iy + 4, h ? TurtMenuScreen.ACCENT_INK : TurtMenuScreen.TEXT);
            this.hits.add(new Hit("rail:" + m[0], mxx + 3, iy, mw - 6, 16, null));
            iy += 16;
         }
      }
   }

   /** An 18x18 ghost icon button in the top bar. */
   private void topIcon(class_332 ctx, int mx, int my, float x, float y, String[] glyph, String kind, int fill) {
      com.turtmod.ui.kit.Tokens t = com.turtmod.ui.kit.Tokens.cur();
      boolean hov = this.hover(mx, my, x, y, 18, 18);
      int face = fill != 0 ? fill : hov ? t.hover : 0;
      if (face != 0) com.turtmod.ui.kit.PixelBox.shape(ctx, x, y, 18, 18, 0, face);
      ShellIcons.draw(ctx, glyph, x + 3, y + 3, 12, hov ? TurtMenuScreen.TEXT : TurtMenuScreen.MUTED);
      this.hits.add(new Hit(kind, x, y, 18, 18, null));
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
      float w = Paint.uiWidth(f, label) + 18, h = 17;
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
         case "quit" -> {   // click twice (or hold) to quit, so a stray click never closes the game
            long now = System.currentTimeMillis();
            if (now - quitArmedAt < 3000) {
               quitArmedAt = 0;
               mc.method_1592();
            } else {
               quitArmedAt = now;
               this.rail.quitDown = now;
               ShellToasts.push("Click again to quit", 0);
            }
         }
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
         double mx = click.comp_4798() / this.uiK, my = click.comp_4799() / this.uiK;   // full-bleed pages: menu px
         int button = click.method_74245();
         if (this.palette != null) {
            this.palette.click(mx, my);
            if (this.palette.closed()) this.palette = null;
            return true;
         }
         if (this.petActive() && com.turtmod.ui.pet.TurtPet.INSTANCE.wantsFirst(mx, my) && com.turtmod.ui.pet.TurtPet.INSTANCE.mouseDown(mx, my, button)) return true;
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
         if (this.petActive() && com.turtmod.ui.pet.TurtPet.INSTANCE.mouseDown(mx, my, button)) return true;   // cards in front win
         this.rail.moreOpen = false;
         return super.method_25402(this.scaled(click), doubled);
      } catch (Throwable t) {
         this.crash("click", t);
         return true;
      }
   }

   /** A mouse event in menu px (full-bleed pages draw scaled). */
   protected class_11909 scaled(class_11909 c) {
      return this.uiK == 1f ? c : new class_11909(c.comp_4798() / this.uiK, c.comp_4799() / this.uiK, c.comp_4800());
   }

   @Override
   public boolean method_25403(class_11909 click, double dx, double dy) {
      if (this.petActive() && com.turtmod.ui.pet.TurtPet.INSTANCE.mouseDrag(click.comp_4798() / this.uiK, click.comp_4799() / this.uiK)) return true;
      return super.method_25403(this.scaled(click), dx / this.uiK, dy / this.uiK);
   }

   @Override
   public boolean method_25406(class_11909 click) {
      this.rail.quitDown = -1;   // let go before the ring filled: no quit
      try {
         if (this.petActive() && com.turtmod.ui.pet.TurtPet.INSTANCE.mouseUp(click.comp_4798() / this.uiK, click.comp_4799() / this.uiK)) return true;
         return super.method_25406(this.scaled(click));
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
