package com.turtmod.ui.menu;

import com.turtmod.ui.kit.PixelBox;
import com.turtmod.ui.kit.Tokens;
import com.turtmod.ui.shell.ShellIcons;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.class_11909;
import net.minecraft.class_2561;
import net.minecraft.class_327;
import net.minecraft.class_332;
import net.minecraft.class_339;
import net.minecraft.class_364;
import net.minecraft.class_4185;
import net.minecraft.class_433;

/**
 * TurtMod pause screen: a left panel over your game (the world stays visible on the right). Vanilla's pause screen
 * stays alive underneath and does every action (Back to Game, Options, LAN, Disconnect, buttons other mods add);
 * this only shows them. F3+Esc (no menu) keeps vanilla's. Off = "Vanilla" in the setup wizard / Menus.
 */
public class TurtPauseScreen extends com.turtmod.ui.kit.ScaledScreen {
   public static boolean bypass;

   private final class_433 vanilla;
   private final List<class_4185> buttons = new ArrayList<>();
   private class_4185 back, quit;
   /** Other mods' buttons: labelled ones become rows, the rest (icon-only, sliders, custom widgets) draw as themselves. */
   private final List<class_4185> modRows = new ArrayList<>();
   private final List<net.minecraft.class_339> modWidgets = new ArrayList<>();
   private float open;
   private long lastNs = System.nanoTime();
   private final List<float[]> hitR = new ArrayList<>();
   private final List<Object> hitW = new ArrayList<>();

   public TurtPauseScreen(class_433 vanilla) {
      super(class_2561.method_43471("menu.game"));
      this.vanilla = vanilla;
   }

   @Override
   protected void method_25426() {
      this.vanilla.method_25423(this.field_22789, this.field_22790);
      this.buttons.clear();
      this.modRows.clear();
      this.modWidgets.clear();
      this.back = this.quit = null;
      String backText = class_2561.method_43471("menu.returnToGame").getString();
      String disc = class_2561.method_43471("menu.disconnect").getString();
      String save = class_2561.method_43471("menu.returnToMenu").getString();
      for (class_364 el : this.vanilla.method_25396()) {
         if (!(el instanceof class_4185 b) || !b.field_22764) continue;
         String l = b.method_25369().getString();
         if (l.equals(backText)) this.back = b;
         else if (l.equals(disc) || l.equals(save)) this.quit = b;
         else if (!l.isEmpty() && com.turtmod.ui.ForeignButtons.isVanilla(b, com.turtmod.ui.ForeignButtons.PAUSE)) this.buttons.add(b);
      }
      for (net.minecraft.class_339 w : com.turtmod.ui.ForeignButtons.collect(this.vanilla, com.turtmod.ui.ForeignButtons.PAUSE)) {
         if (w instanceof class_4185 b && !com.turtmod.ui.ForeignButtons.iconOnly(b)) this.modRows.add(b);
         else this.modWidgets.add(w);
      }
      if (this.back == null && this.buttons.isEmpty() && this.quit == null) {   // F3+Esc: no menu, keep vanilla's
         bypass = true;
         try {
            this.field_22787.method_1507(this.vanilla);
         } finally {
            bypass = false;
         }
      }
   }

   private void hit(float x, float y, float w, float h, Object what) {
      this.hitR.add(new float[]{x, y, w, h});
      this.hitW.add(what);
   }

   private static boolean in(int mx, int my, float x, float y, float w, float h) {
      return mx >= x && mx < x + w && my >= y && my < y + h;
   }

   @Override
   public void method_25420(class_332 ctx, int mx, int my, float delta) {
      // no blur: the game stays visible; the panel itself is the backdrop
   }

   @Override
   protected void renderScaled(class_332 ctx, int mx, int my, float delta) {
      com.turtmod.ui.shell.ShellTheme.refresh();
      long now = System.nanoTime();
      float dt = Math.min((now - this.lastNs) / 1e9f, 0.1f);
      this.lastNs = now;
      this.open = Paint.approach(this.open, 1f, dt, 12f);
      this.hitR.clear();
      this.hitW.clear();
      class_327 f = this.field_22793;
      Tokens t = Tokens.cur();
      int sw = this.field_22789, sh = this.field_22790;
      ctx.method_25294(0, 0, sw, sh, 0x50000000);
      float pw = Math.min(sw - 16, 232), px = Math.round(8 - com.turtmod.ui.Motion.slide((1f - this.open) * 16f)), py = 8, ph = sh - 16;
      // TurtPet hangs out over your game, right of the panel (small, mostly sits)
      com.turtmod.ui.pet.TurtPet pet = com.turtmod.ui.pet.TurtPet.INSTANCE;
      boolean petOn = false;
      if (sw - (px + pw) > 90) {
         pet.zone(px + pw + 30, sw - 30);
         pet.bubbleBounds(px + pw + 6, sw - 6);
         petOn = pet.update(mx, my, dt, sh - 10, px + pw + 10, sw - 10, Math.max(50f, sh * 0.3f) * 52f / 62f);
         if (petOn) pet.drawBack(ctx);
      }
      Paint.shadow(ctx, px, py, pw, ph, 10, 10, 0xFF000000);
      PixelBox.box(ctx, px, py, pw, ph, Paint.alpha(t.bg, Tokens.seeThrough() ? 0.8f : 0.97f), t.line);

      // brand
      float y = py + 12;
      PixelBox.logo(ctx, px + 12, y - 2, 18, 1f);
      com.turtmod.ui.kit.Kit.drawHeading(ctx, f, "TurtMod", px + 36, y, 2, TurtMenuScreen.ACCENT);
      y += 28;
      Paint.uiText(ctx, f, "Game paused", px + 14, y, TurtMenuScreen.FAINT);
      y += 14;

      // where you are
      String place = JoinPlace.name(), sub = JoinPlace.detail();
      PixelBox.box(ctx, px + 10, y, pw - 20, 34, t.card, t.line);
      Paint.uiText(ctx, f, Paint.uiFit(f, place, pw - 40), px + 18, y + 7, TurtMenuScreen.TEXT);
      Paint.uiText(ctx, f, Paint.uiFit(f, sub, pw - 40), px + 18, y + 19, TurtMenuScreen.MUTED);
      y += 44;

      // Back to game (primary)
      if (this.back != null) {
         boolean hov = in(mx, my, px + 10, y, pw - 20, 24);
         PixelBox.shape(ctx, px + 10, y, pw - 20, 24, 0, hov ? Paint.mix(TurtMenuScreen.ACCENT, 0xFFFFFFFF, 0.08f) : TurtMenuScreen.ACCENT);
         ShellIcons.draw(ctx, ShellIcons.PLAY, px + 18, y + 6, 12, TurtMenuScreen.ACCENT_INK);
         Paint.uiText(ctx, f, "Back to game", px + 36, y + 8, TurtMenuScreen.ACCENT_INK);
         this.hit(px + 10, y, pw - 20, 24, this.back);
         y += 32;
      }

      // TurtMod quick rows
      y = this.row(ctx, mx, my, px + 10, y, pw - 20, "TurtMod menu", ShellIcons.PUZZLE, "turtmod");
      y = this.row(ctx, mx, my, px + 10, y, pw - 20, "Edit HUD", ShellIcons.HUD, "hud");
      y = this.row(ctx, mx, my, px + 10, y, pw - 20, "360 background", ShellIcons.GLOBE, "pano");
      PixelBox.shape(ctx, px + 14, y + 3, pw - 28, 1, 0, t.line);
      y += 8;
      // room above Quit, shared fairly: other mods' buttons get their space first so they never vanish
      float limit = py + ph - 40;
      int tilesPerRow = Math.max(1, (int) ((pw - 20) / 24));
      int tileCount = 0;
      for (net.minecraft.class_339 w : this.modWidgets) if (com.turtmod.ui.ForeignButtons.iconOnly(w)) tileCount++;
      float modsH = this.modRows.isEmpty() && this.modWidgets.isEmpty() ? 0
         : 16 + this.modRows.size() * 24 + (this.modWidgets.size() - tileCount) * 24 + (tileCount > 0 ? ((tileCount + tilesPerRow - 1) / tilesPerRow) * 24 : 0);
      float rowsRoom = Math.max(24 * 2, limit - y - modsH);
      // vanilla's own buttons, in vanilla's order
      for (class_4185 b : this.buttons) {
         if (y + 24 > Math.min(limit, y + rowsRoom)) break;
         rowsRoom -= 24;
         String label = b.method_25369().getString().replace("...", "").replace("…", "").trim();
         y = this.row(ctx, mx, my, px + 10, y, pw - 20, label, iconFor(label), b.field_22763 ? b : null);
      }
      // other mods' buttons, in their own group
      if (modsH > 0 && y + 40 <= limit) {
         PixelBox.shape(ctx, px + 14, y + 3, pw - 28, 1, 0, t.line);
         Paint.uiText(ctx, f, "From your mods", px + 18, y + 7, TurtMenuScreen.FAINT);
         y += 18;
         for (class_4185 b : this.modRows) {
            if (y + 24 > limit) break;
            String label = com.turtmod.ui.ForeignButtons.label(b);
            y = this.row(ctx, mx, my, px + 10, y, pw - 20, label, iconFor(label), b.field_22763 ? b : null);
         }
         float tx = px + 12;
         int col = 0;
         float tileY = y;
         for (net.minecraft.class_339 w : new ArrayList<>(this.modWidgets)) {   // icon-only: a row of square tiles
            if (!com.turtmod.ui.ForeignButtons.iconOnly(w)) continue;
            if (tileY + 22 > limit) break;
            float bx = tx + col * 24;
            com.turtmod.ui.ForeignButtons.place(w, bx, tileY, 20, 20);
            com.turtmod.ui.ForeignButtons.draw(ctx, w, mx, my, delta, this.modWidgets);
            if (w.field_22763) this.hit(bx, tileY, 20, 20, w);
            if (++col >= tilesPerRow) { col = 0; tileY += 24; }
         }
         if (col > 0) tileY += 24;
         y = Math.max(y, tileY);
         for (net.minecraft.class_339 w : new ArrayList<>(this.modWidgets)) {   // sliders and other custom widgets: full width
            if (com.turtmod.ui.ForeignButtons.iconOnly(w)) continue;
            if (y + 22 > limit) break;
            com.turtmod.ui.ForeignButtons.place(w, px + 10, y, pw - 20, 20);
            com.turtmod.ui.ForeignButtons.draw(ctx, w, mx, my, delta, this.modWidgets);
            if (w.field_22763) this.hit(px + 10, y, pw - 20, 20, w);
            y += 24;
         }
      }

      // quit at the bottom
      if (this.quit != null) {
         float qy = py + ph - 34;
         boolean hov = in(mx, my, px + 10, qy, pw - 20, 24) && this.quit.field_22763;
         int red = 0xFFE5534B;
         PixelBox.box(ctx, px + 10, qy, pw - 20, 24, hov ? Paint.alpha(red, 0.18f) : 0, Paint.alpha(red, hov ? 0.9f : 0.5f));
         ShellIcons.draw(ctx, ShellIcons.POWER, px + 18, qy + 6, 12, red);
         String q = this.quit.method_25369().getString();
         Paint.uiText(ctx, f, Paint.uiFit(f, q, pw - 60), px + 36, qy + 8, this.quit.field_22763 ? red : TurtMenuScreen.FAINT);
         if (this.quit.field_22763) this.hit(px + 10, qy, pw - 20, 24, "quit360");
      }
      super.renderScaled(ctx, mx, my, delta);
      if (petOn) pet.drawFront(ctx);
   }

   private float row(class_332 ctx, int mx, int my, float x, float y, float w, String label, String[] icon, Object action) {
      class_327 f = this.field_22793;
      Tokens t = Tokens.cur();
      boolean enabled = action != null;
      boolean hov = enabled && in(mx, my, x, y, w, 22);
      if (hov) PixelBox.shape(ctx, x, y, w, 22, 0, t.hover);
      int col = !enabled ? TurtMenuScreen.FAINT : hov ? TurtMenuScreen.TEXT : TurtMenuScreen.MUTED;
      ShellIcons.draw(ctx, icon, x + 8, y + 5, 12, col);
      Paint.uiText(ctx, f, Paint.uiFit(f, label, w - 36), x + 26, y + 7, col);
      if (enabled) this.hit(x, y, w, 22, action);
      return y + 24;
   }

   private static String[] iconFor(String label) {
      String l = label.toLowerCase(java.util.Locale.ROOT);
      if (l.contains("advancement")) return ShellIcons.STAR_OUT;
      if (l.contains("statistic")) return ShellIcons.BARS;
      if (l.contains("option") || l.contains("setting")) return ShellIcons.GEAR;
      if (l.contains("lan")) return ShellIcons.GLOBE;
      if (l.contains("feedback") || l.contains("bug")) return ShellIcons.INFO;
      if (l.contains("report")) return ShellIcons.EYE;
      if (l.contains("link")) return ShellIcons.PLUG;
      if (l.contains("mod")) return ShellIcons.PUZZLE;
      return ShellIcons.DOTS;
   }

   @Override
   protected boolean clickScaled(class_11909 click, boolean doubled) {
      double mx = click.comp_4798(), my = click.comp_4799();
      if (com.turtmod.ui.pet.TurtPet.INSTANCE.wantsFirst(mx, my) && com.turtmod.ui.pet.TurtPet.INSTANCE.mouseDown(mx, my, click.method_74245())) return true;
      for (int i = this.hitR.size() - 1; i >= 0; i--) {
         float[] r = this.hitR.get(i);
         if (mx < r[0] || mx >= r[0] + r[2] || my < r[1] || my >= r[1] + r[3]) continue;
         Object w = this.hitW.get(i);
         com.turtmod.ui.TurtSounds.click();
         if ("turtmod".equals(w)) this.field_22787.method_1507(new TurtMenuScreen(this));
         else if ("hud".equals(w)) this.field_22787.method_1507(new com.turtmod.hud.HudEditorScreen(this));
         else if ("pano".equals(w)) {   // close the menu, then take the 6 pictures around you
            this.field_22787.method_1507(null);
            com.turtmod.ui.Panorama360.requestCapture();
         }
         else if ("quit360".equals(w)) {   // leaving: silently keep this place as the 360 background, then leave
            com.turtmod.config.TurtModConfig c = com.turtmod.TurtModClient.getConfig();
            if (c != null && c.misc.menuBackground360Auto) {
               try {
                  com.turtmod.ui.Panorama360.onLeave(this.field_22787);   // keeps the session's best view
               } catch (Throwable ignored) {
               }
            }
            this.quit.method_25306(null);
         }
         else if (w instanceof class_4185 b) b.method_25306(null);   // vanilla does exactly what its button does
         else if (w instanceof net.minecraft.class_339 cw) com.turtmod.ui.ForeignButtons.press(cw, click, doubled);
         return true;
      }
      if (com.turtmod.ui.pet.TurtPet.INSTANCE.mouseDown(mx, my, click.method_74245())) return true;
      return super.clickScaled(click, doubled);
   }

   @Override
   protected boolean dragScaled(class_11909 click, double dx, double dy) {
      if (com.turtmod.ui.pet.TurtPet.INSTANCE.mouseDrag(click.comp_4798(), click.comp_4799())) return true;
      return super.dragScaled(click, dx, dy);
   }

   @Override
   protected boolean releaseScaled(class_11909 click) {
      if (com.turtmod.ui.pet.TurtPet.INSTANCE.mouseUp(click.comp_4798(), click.comp_4799())) return true;
      return super.releaseScaled(click);
   }

   @Override
   public boolean method_25421() {
      return this.vanilla.method_25421();
   }

   @Override
   public void method_25419() {
      if (this.back != null) this.back.method_25306(null);
      else this.field_22787.method_1507(null);
   }

   /** Where you are: server / world name and a short detail line. */
   static final class JoinPlace {
      static String name() {
         net.minecraft.class_310 mc = net.minecraft.class_310.method_1551();
         if (mc.method_1576() != null) return mc.method_1576().method_27728().method_150();
         net.minecraft.class_642 s = mc.method_1558();
         if (s != null) return com.turtmod.utils.ServerNames.display(s.field_3752, s.field_3761);
         return "Your world";
      }

      static String detail() {
         net.minecraft.class_310 mc = net.minecraft.class_310.method_1551();
         String played = com.turtmod.ui.JoinScreenArt.playedShort();
         if (mc.method_1576() != null) return "Singleplayer" + (played != null ? "  ·  " + played : "");
         net.minecraft.class_642 s = mc.method_1558();
         int players = mc.method_1562() != null ? mc.method_1562().method_2880().size() : 0;
         String ping = "";
         if (mc.method_1562() != null && mc.field_1724 != null) {
            net.minecraft.class_640 me = mc.method_1562().method_2871(mc.field_1724.method_5667());
            if (me != null) ping = me.method_2959() + " ms  ·  ";
         }
         return ping + players + " online" + (played != null ? "  ·  " + played : "");
      }
   }
}
