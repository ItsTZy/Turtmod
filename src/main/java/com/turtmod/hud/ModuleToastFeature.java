package com.turtmod.hud;

import com.turtmod.config.TurtModConfig;
import com.turtmod.ui.Palette;
import com.turtmod.ui.TurtUIUtils;
import java.awt.Color;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.class_310;
import net.minecraft.class_327;
import net.minecraft.class_332;

/**
 * Toast shown when a module toggles on/off in-game. Deliberately drawn as a copy of the mod menu's
 * module card (rounded card, 2px accent bar, accent label, sliding pill toggle with knob — see
 * {@code TurtUICheckbox}) so the in-game notification reads as the same UI. Slides in from the
 * configured corner, holds, then fades out.
 *
 * <p>The hold timer starts on the toast's first rendered frame, not when {@code notify} is called —
 * HUD rendering is suspended while a screen is open, so a module toggled inside the config menu still
 * shows its toast once the menu closes. Tick + render are both on the client thread, so no locking.
 */
public final class ModuleToastFeature {
   private static final long ENTER_MS = 220, EXIT_MS = 300;
   private static final int MAX_TOASTS = 8;   // hard cap; the visible count is configurable
   private static final List<Toast> TOASTS = new ArrayList<>();

   private ModuleToastFeature() {
   }

   private static final class Toast {
      final String label;
      boolean on;
      long shownAt;
      boolean started;

      Toast(String label, boolean on) {
         this.label = label;
         this.on = on;
      }
   }

   /**
    * Feedback for something the player did with a key: a toast when Module Toasts is on, otherwise a short
    * action-bar line, so a key press is never silent.
    */
   public static void notifyKey(String label, boolean on) {
      com.turtmod.config.TurtModConfig c = com.turtmod.TurtModClient.getConfig();
      if (c != null && c.hud.moduleToasts) {
         notify(label, on);
         return;
      }
      net.minecraft.class_310 mc = net.minecraft.class_310.method_1551();
      if (mc != null && mc.field_1724 != null) {
         mc.field_1724.method_7353(net.minecraft.class_2561.method_43470(label + " ").method_10852(
            net.minecraft.class_2561.method_43470(on ? "ON" : "OFF").method_27692(on ? net.minecraft.class_124.field_1060 : net.minecraft.class_124.field_1061)), true);
      }
   }

   /** Enqueue a toast for a module that just toggled. Re-toggling the same module refreshes its card. */
   public static void notify(String label, boolean on) {
      if (label == null || label.isEmpty()) {
         return;
      }
      com.turtmod.ui.shell.ShellToasts.remember(label + (on ? " on" : " off"), on ? 0 : 0xFF7C8E85);
      for (Toast t : TOASTS) {
         if (t.label.equals(label)) {
            t.on = on;
            t.started = false;   // replay the appear animation
            return;
         }
      }
      TOASTS.add(new Toast(label, on));
      while (TOASTS.size() > MAX_TOASTS) {
         TOASTS.remove(0);
      }
   }

   private static int argb(Color c, int a) {
      return (Math.max(0, Math.min(255, a)) << 24) | (c.getRGB() & 0xFFFFFF);
   }

   /** Same colour, its alpha scaled by the toast's current fade. */
   private static Color fade(Color c, int a) {
      return Palette.alpha(c, c.getAlpha() * Math.max(0, Math.min(255, a)) / 255);
   }

   private static float easeOut(float t) {
      return 1f - (float) Math.pow(1f - t, 3);
   }

   private static float easeIn(float t) {
      return t * t * t;
   }

   public static void render(class_332 ctx, class_310 client, TurtModConfig cfg) {
      if (cfg == null || !cfg.misc.enabled || !cfg.hud.moduleToasts || TOASTS.isEmpty() || client.field_1772 == null) {
         return;
      }
      class_327 tr = client.field_1772;
      long now = System.currentTimeMillis();
      long hold = Math.max(1, cfg.hud.moduleToastSeconds) * 1000L;
      long total = ENTER_MS + hold + EXIT_MS;

      TurtModConfig.ScreenshotCorner corner = cfg.hud.moduleToastCorner;
      boolean right = corner == TurtModConfig.ScreenshotCorner.TOP_RIGHT || corner == TurtModConfig.ScreenshotCorner.BOTTOM_RIGHT;
      boolean top = corner == TurtModConfig.ScreenshotCorner.TOP_RIGHT || corner == TurtModConfig.ScreenshotCorner.TOP_LEFT;

      int sw = ctx.method_51421();
      int sh = ctx.method_51443();
      final int margin = 8, gap = 4, h = 22;
      final int pillH = 12, pillW = pillH * 2;

      int maxVisible = Math.max(1, Math.min(MAX_TOASTS, cfg.hud.moduleToastMaxVisible));
      int slot = 0;
      for (int idx = TOASTS.size() - 1; idx >= 0; idx--) {
         Toast t = TOASTS.get(idx);
         if (!t.started) {   // start the clock the first frame it's actually drawn
            t.started = true;
            t.shownAt = now;
         }
         long life = now - t.shownAt;
         if (life >= total) {
            TOASTS.remove(idx);
            continue;
         }

         if (slot >= maxVisible) {
            break;   // older toasts stay queued but off-screen
         }
         int labelW = tr.method_1727(t.label);
         int w = 8 + 18 + labelW + 12 + pillW + 8;

         float alpha = 1f, slideX = 0f;
         float slideSpan = w + margin + 20;
         if (life < ENTER_MS) {
            float p = easeOut((float) life / ENTER_MS);
            alpha = p;
            slideX = (1f - p) * slideSpan * (right ? 1 : -1);
         } else if (life > ENTER_MS + hold) {
            float p = easeIn((float) (life - ENTER_MS - hold) / EXIT_MS);
            alpha = 1f - p;
            slideX = p * slideSpan * (right ? 1 : -1);
         }

         slideX = com.turtmod.ui.Motion.slide(slideX);   // Reduced Motion: fade only
         int x = (right ? sw - margin - w : margin) + Math.round(slideX) + cfg.hud.moduleToastOffsetX;
         int y = (top ? margin + slot * (h + gap) : sh - margin - h - slot * (h + gap)) + cfg.hud.moduleToastOffsetY;

         // menu-style card: icon, name, and a switch sliding to its new state
         com.turtmod.ui.menu.Paint.round(ctx, x, y, w, h, 6, com.turtmod.ui.menu.Paint.alpha(0xF0121519, alpha));
         com.turtmod.ui.menu.Paint.round(ctx, x + 1, y + 1, 2, h - 2, 1, com.turtmod.ui.menu.Paint.alpha(t.on ? com.turtmod.ui.menu.TurtMenuScreen.ACCENT : com.turtmod.ui.menu.TurtMenuScreen.TRACK_OFF, alpha));
         if (alpha > 0.9f) {
            net.minecraft.class_1799 icon = com.turtmod.ui.TurtModuleIcons.forModule(t.label);
            if (icon != null && !icon.method_7960()) {
               ctx.method_51448().pushMatrix();
               ctx.method_51448().translate(x + 7, y + (h - 12) / 2f);
               ctx.method_51448().scale(0.75f, 0.75f);
               ctx.method_51427(icon, 0, 0);
               ctx.method_51448().popMatrix();
            }
         }
         com.turtmod.ui.menu.Paint.text(ctx, tr, t.label, x + 26, y + (h - 8) / 2f,
            com.turtmod.ui.menu.Paint.alpha(com.turtmod.ui.menu.TurtMenuScreen.TEXT, alpha));
         float sp = Math.min(1f, life / (float) ENTER_MS);            // the knob slides as the toast arrives
         float pos = t.on ? sp : 1f - sp;
         int px = x + w - pillW - 8, py = y + (h - pillH) / 2;
         int track = com.turtmod.ui.menu.Paint.mix(com.turtmod.ui.menu.TurtMenuScreen.TRACK_OFF, com.turtmod.ui.menu.TurtMenuScreen.ACCENT, pos);
         com.turtmod.ui.menu.Paint.round(ctx, px, py, pillW, pillH, pillH / 2f, com.turtmod.ui.menu.Paint.alpha(track, alpha));
         float knob = pillH - 2;
         com.turtmod.ui.menu.Paint.round(ctx, px + 1 + (pillW - knob - 2) * pos, py + 1, knob, knob, knob / 2f, com.turtmod.ui.menu.Paint.alpha(0xFFFFFFFF, alpha));

         slot++;
      }
   }
}
