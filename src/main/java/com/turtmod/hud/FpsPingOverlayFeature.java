package com.turtmod.hud;

import com.turtmod.config.TurtModConfig;
import net.minecraft.class_310;
import net.minecraft.class_332;
import net.minecraft.class_640;

/**
 * FPS and Ping are TWO SEPARATE, independently-placeable HUDs (Lunar-style): the FPS HUD draws "Fps N" at its
 * own position, the Ping HUD draws "Ping Nms" at its own position, each with its own enable + scale, and each
 * is its own draggable box in the HUD editor.
 */
public final class FpsPingOverlayFeature {
   private FpsPingOverlayFeature() {
   }

   /** FPS HUD. */
   public static void render(class_332 context, class_310 client, TurtModConfig config) {
      if (config.hud.fpsShowLows && config.hud.minimalFpsPingOverlay) com.turtmod.utils.FrameTimes.frame();   // only tracked while shown
      if (client.field_1724 != null && config.misc.enabled && config.hud.minimalFpsPingOverlay) {
         int x = HudEditorFeature.placeX(client, config.hud.minimalOverlayX, getScaledWidth(config));
         int y = HudEditorFeature.placeY(client, config.hud.minimalOverlayY, getScaledHeight(config));
         drawAt(context, client, config, x, y, true, config.hud.overlayScalePercent);
      }
   }

   /** Ping HUD (separate). */
   public static void renderPing(class_332 context, class_310 client, TurtModConfig config) {
      if (client.field_1724 != null && config.misc.enabled && config.hud.pingHudEnabled) {
         int x = HudEditorFeature.placeX(client, config.hud.pingHudX, getPingScaledWidth(config));
         int y = HudEditorFeature.placeY(client, config.hud.pingHudY, getPingScaledHeight(config));
         drawAt(context, client, config, x, y, false, config.hud.pingHudScalePercent);
      }
   }

   /** Live-settings preview (FPS). */
   public static void renderPreview(class_332 context, class_310 client, TurtModConfig config, int x, int y) {
      drawAt(context, client, config, x, y, true, config.hud.overlayScalePercent);
   }

   private static int currentPing(class_310 client) {
      if (client.method_1562() != null && client.field_1724 != null) {
         class_640 entry = client.method_1562().method_2871(client.field_1724.method_5667());
         if (entry != null) {
            return entry.method_2959();
         }
      }
      return -1;
   }

   private static String fpsText;
   private static String pingText, pingTextFmt;
   private static int pingTextPing = Integer.MIN_VALUE;
   private static int fpsTextFps = Integer.MIN_VALUE, fpsTextLow = Integer.MIN_VALUE;

   private static void drawAt(class_332 context, class_310 client, TurtModConfig config, int x, int y, boolean isFps, int scalePercent) {
      int textColor = CustomThemeRenderer.getTextColor(config);
      String text;
      int color;
      if (isFps) {
         int fps = client.method_47599();
         // "1% low": the FPS of your slowest frames (stutters show up here)
         int low = config.hud.fpsShowLows ? com.turtmod.utils.FrameTimes.low1() : -1;
         if (fps != fpsTextFps || low != fpsTextLow || fpsText == null) {   // the numbers change about once a second
            fpsText = low >= 0 ? "Fps " + fps + "  1% " + low : "Fps " + fps;
            fpsTextFps = fps;
            fpsTextLow = low;
         }
         text = fpsText;
         color = config.hud.fpsColorCoded ? fpsColor(fps) : textColor;
      } else {
         int ping = currentPing(client);
         String fmt = config.hud.pingHudFormat == null || config.hud.pingHudFormat.isBlank() ? "Ping %dms" : config.hud.pingHudFormat;
         if (ping != pingTextPing || !fmt.equals(pingTextFmt) || pingText == null) {   // ping changes ~once a second
            pingText = ping >= 0 ? (fmt.contains("%d") ? fmt.replace("%d", String.valueOf(ping)) : fmt + " " + ping) : fmt.replace("%d", "--");
            pingTextPing = ping;
            pingTextFmt = fmt;
         }
         text = pingText;
         color = textColor;
         if (config.hud.pingSpikeFlash && ping >= 0) {   // flash red for a moment when ping jumps
            if (lastPing > 0 && ping > lastPing * 1.5 && ping - lastPing > 40) spikeAt = System.currentTimeMillis();
            lastPing = ping;
            if (System.currentTimeMillis() - spikeAt < 800) color = 0xFFFF5555;
         }
      }
      float scale = CustomThemeRenderer.getHudScale(config, scalePercent);
      boolean transparentText = CustomThemeRenderer.isTransparentTextMode(config) || !config.hud.fpsPingShowBackground;
      context.method_51448().pushMatrix();
      context.method_51448().translate((float) x, (float) y);
      context.method_51448().scale(scale, scale);
      context.method_51448().translate((float) (-x), (float) (-y));
      if (transparentText) {
         CustomThemeRenderer.renderBracketedText(context, client.field_1772, text, x, y, color, config);
      } else {
         int w = getBaseWidth(client, config, isFps);
         CustomThemeRenderer.renderThemedBox(context, x, y, w, getBaseHeight(), config);
         int tw = CustomThemeRenderer.textWidth(client.field_1772, text, config);
         int tx = x + Math.max(0, (w - tw) / 2);
         int ty = CustomThemeRenderer.centeredTextY(y, getBaseHeight());
         CustomThemeRenderer.drawHudLabel(context, client.field_1772, text, tx, ty, color, config);
         if (!isFps && config.hud.pingBars) pingBars(context, tx + tw + 3, ty, currentPing(client));
      }
      context.method_51448().popMatrix();
   }

   private static int lastPing = -1;
   private static long spikeAt;

   /** Four signal bars after the ping text: green (<80), yellow (<150), orange (<250), red. */
   private static void pingBars(class_332 ctx, int x, int y, int ping) {
      int bars = ping < 0 ? 0 : ping < 80 ? 4 : ping < 150 ? 3 : ping < 250 ? 2 : 1;
      int col = bars >= 4 ? 0xFF55E08A : bars == 3 ? 0xFFE0C24E : bars == 2 ? 0xFFFF9B42 : 0xFFFF5555;
      for (int i = 0; i < 4; i++) {
         int h = 2 + i * 2;
         ctx.method_25294(x + i * 3, y + 8 - h, x + i * 3 + 2, y + 8, i < bars ? col : 0x55FFFFFF);
      }
   }

   // ── FPS HUD sizing ──
   public static int getScaledWidth(TurtModConfig config) {
      class_310 client = class_310.method_1551();
      return Math.round((float) getBaseWidth(client, config, true) * CustomThemeRenderer.getHudScale(config, config.hud.overlayScalePercent));
   }

   public static int getScaledHeight(TurtModConfig config) {
      return Math.round((float) getBaseHeight() * CustomThemeRenderer.getHudScale(config, config.hud.overlayScalePercent));
   }

   // ── Ping HUD sizing ──
   public static int getPingScaledWidth(TurtModConfig config) {
      class_310 client = class_310.method_1551();
      return Math.round((float) getBaseWidth(client, config, false) * CustomThemeRenderer.getHudScale(config, config.hud.pingHudScalePercent));
   }

   public static int getPingScaledHeight(TurtModConfig config) {
      return Math.round((float) getBaseHeight() * CustomThemeRenderer.getHudScale(config, config.hud.pingHudScalePercent));
   }

   private static int getBaseWidth(class_310 client, TurtModConfig config, boolean isFps) {
      if (client != null && client.field_1772 != null) {
         String compactStr = isFps ? (config.hud.fpsShowLows ? "Fps 999  1% 999" : "Fps 999") : (config.hud.pingBars ? "Ping 999ms   " : "Ping 999ms");
         int compact = CustomThemeRenderer.textWidth(client.field_1772, compactStr, config);
         int transparent = CustomThemeRenderer.getBracketedTextWidth(client.field_1772, compactStr, config);
         return Math.max(compact, transparent) + 12;
      }
      return isFps ? 70 : 96;
   }

   private static int getBaseHeight() {
      return 14;
   }

   /** Green ≥120, lime ≥60, yellow ≥30, red below — a quick visual FPS-health cue. */
   private static int fpsColor(int fps) {
      if (fps >= 120) return 0xFF55E08A;
      if (fps >= 60)  return 0xFF8CE05B;
      if (fps >= 30)  return 0xFFE0C24E;
      return 0xFFE0556B;
   }
}
