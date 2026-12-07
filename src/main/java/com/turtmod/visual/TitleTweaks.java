package com.turtmod.visual;

import com.turtmod.config.TurtModConfig;
import com.turtmod.hud.HudEditorFeature;
import com.turtmod.hud.HudEditorScreen;
import net.minecraft.class_310;
import net.minecraft.class_332;

/**
 * Titles module (like VanillaHUD): move / resize / hide the big title + subtitle and the action bar.
 * Vanilla draws the title around (w/2, h/2) (title x4 at y -10, subtitle x2 at y 5) and the action bar
 * around (w/2, h-68). Each gets a fixed editor box in vanilla units so its spot never jumps with text width:
 * title 240 x 68 (centre 120, 40 from the top), action bar 200 x 12 (centre 100, 5 from the top).
 * Position -1 = the vanilla spot until moved in the HUD editor.
 */
public final class TitleTweaks {
   public static final int TITLE_W = 240, TITLE_H = 68, TITLE_CX = 120, TITLE_CY = 40;
   public static final int BAR_W = 200, BAR_H = 12, BAR_CX = 100, BAR_CY = 5;

   private TitleTweaks() {
   }

   public static boolean active(TurtModConfig c) {
      return c != null && c.misc.enabled && c.visual.titleTweaks;
   }

   public static float titleScale(TurtModConfig c) {
      return Math.max(0.25f, Math.min(2f, c.visual.titleScalePercent / 100f));
   }

   public static float barScale(TurtModConfig c) {
      return Math.max(0.25f, Math.min(2f, c.visual.actionBarScalePercent / 100f));
   }

   private static int sw(class_310 mc) {
      return mc.method_22683().method_4486();
   }

   private static int sh(class_310 mc) {
      return mc.method_22683().method_4502();
   }

   public static int titleW(TurtModConfig c) {
      return Math.round(TITLE_W * titleScale(c));
   }

   public static int titleH(TurtModConfig c) {
      return Math.round(TITLE_H * titleScale(c));
   }

   public static int barW(TurtModConfig c) {
      return Math.round(BAR_W * barScale(c));
   }

   public static int barH(TurtModConfig c) {
      return Math.round(BAR_H * barScale(c));
   }

   public static int titleX(class_310 mc, TurtModConfig c) {
      if (c.visual.titleX < 0) return sw(mc) / 2 - Math.round(TITLE_CX * titleScale(c));
      return HudEditorFeature.placeX(mc, c.visual.titleX, titleW(c));
   }

   public static int titleY(class_310 mc, TurtModConfig c) {
      if (c.visual.titleY < 0) return sh(mc) / 2 - Math.round(TITLE_CY * titleScale(c));
      return HudEditorFeature.placeY(mc, c.visual.titleY, titleH(c));
   }

   public static int barX(class_310 mc, TurtModConfig c) {
      if (c.visual.actionBarX < 0) return sw(mc) / 2 - Math.round(BAR_CX * barScale(c));
      return HudEditorFeature.placeX(mc, c.visual.actionBarX, barW(c));
   }

   public static int barY(class_310 mc, TurtModConfig c) {
      if (c.visual.actionBarY < 0) return sh(mc) - 68 - Math.round(BAR_CY * barScale(c));
      return HudEditorFeature.placeY(mc, c.visual.actionBarY, barH(c));
   }

   /** Moves vanilla's title drawing (centred on w/2, h/2) into the editor box. Caller pops the matrix. */
   public static void pushTitle(class_332 ctx, class_310 mc, TurtModConfig c) {
      float s = titleScale(c);
      ctx.method_51448().pushMatrix();
      ctx.method_51448().translate(titleX(mc, c) + TITLE_CX * s, titleY(mc, c) + TITLE_CY * s);
      ctx.method_51448().scale(s, s);
      ctx.method_51448().translate(-ctx.method_51421() / 2f, -ctx.method_51443() / 2f);
   }

   /** Same for the action bar (centred on w/2, h-68). */
   public static void pushBar(class_332 ctx, class_310 mc, TurtModConfig c) {
      float s = barScale(c);
      ctx.method_51448().pushMatrix();
      ctx.method_51448().translate(barX(mc, c) + BAR_CX * s, barY(mc, c) + BAR_CY * s);
      ctx.method_51448().scale(s, s);
      ctx.method_51448().translate(-ctx.method_51421() / 2f, -(ctx.method_51443() - 68f));
   }

   /** In the HUD editor: faint sample text so the boxes have something to grab and show the real size. */
   public static void renderEditorSamples(class_332 ctx, class_310 mc, TurtModConfig c) {
      if (!active(c) || !(mc.field_1755 instanceof HudEditorScreen)) return;
      var f = mc.field_1772;
      int w = ctx.method_51421(), h = ctx.method_51443();
      if (!(c.visual.titleHide && c.visual.subtitleHide)) {
         pushTitle(ctx, mc, c);
         ctx.method_51448().pushMatrix();
         ctx.method_51448().translate(w / 2f, h / 2f);
         if (!c.visual.titleHide) {
            ctx.method_51448().pushMatrix();
            ctx.method_51448().scale(4f, 4f);
            ctx.method_51433(f, "Title", -f.method_1727("Title") / 2, -10, 0x99FFFFFF, true);
            ctx.method_51448().popMatrix();
         }
         if (!c.visual.subtitleHide) {
            ctx.method_51448().pushMatrix();
            ctx.method_51448().scale(2f, 2f);
            ctx.method_51433(f, "Subtitle", -f.method_1727("Subtitle") / 2, 5, 0x99FFFFFF, true);
            ctx.method_51448().popMatrix();
         }
         ctx.method_51448().popMatrix();
         ctx.method_51448().popMatrix();
      }
      if (!c.visual.actionBarHide) {
         pushBar(ctx, mc, c);
         ctx.method_51433(f, "Action bar", w / 2 - f.method_1727("Action bar") / 2, h - 68 - 4, 0x99FFFFFF, true);
         ctx.method_51448().popMatrix();
      }
   }
}
