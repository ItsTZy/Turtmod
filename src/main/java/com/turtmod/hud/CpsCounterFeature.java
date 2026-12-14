package com.turtmod.hud;

import com.turtmod.config.TurtModConfig;
import com.turtmod.utils.CPSTracker;
import java.util.Objects;
import net.minecraft.class_310;
import net.minecraft.class_332;

public final class CpsCounterFeature {
   private static final int PADDING = 4;

   private CpsCounterFeature() {
   }

   public static void tick(class_310 client, TurtModConfig config) {
   }

   public static void render(class_332 context, class_310 client, TurtModConfig config) {
      if (client.field_1724 != null && config.misc.enabled && config.hud.cpsCounterHud) {
         int x = HudEditorFeature.placeX(client, config.hud.cpsCounterX, getScaledWidth(config));
         int y = HudEditorFeature.placeY(client, config.hud.cpsCounterY, getScaledHeight(config));
         drawAt(context, client, config, x, y);
      }
   }

   /** Live-settings preview: draw the counter at (x,y) with the current settings (no config pos/clamp). */
   public static void renderPreview(class_332 context, class_310 client, TurtModConfig config, int x, int y) {
      drawAt(context, client, config, x, y);
   }

   private static int peakCps;
   private static long peakAt;

   private static void drawAt(class_332 context, class_310 client, TurtModConfig config, int x, int y) {
      {
         float scale = CustomThemeRenderer.getHudScale(config, config.hud.cpsCounterScalePercent);
         int leftCps = CPSTracker.getLeftCPS();
         int rightCps = CPSTracker.getRightCPS();
         String cpsText;
         if (config.hud.cpsShowBoth) {
            cpsText = leftCps + " | " + rightCps;
         } else if (config.hud.cpsShowRightClick) {
            cpsText = CustomThemeRenderer.num(rightCps);
         } else {
            cpsText = CustomThemeRenderer.num(leftCps);
         }
         if (config.hud.cpsShowMax) {
            int cur = Math.max(leftCps, rightCps);
            long now = System.currentTimeMillis();
            if (cur >= peakCps || now - peakAt > 5000L) {   // peak of the last few seconds
               peakCps = cur;
               peakAt = now;
            }
            cpsText = cpsText + " (" + peakCps + ")";
         }

         context.method_51448().pushMatrix();
         context.method_51448().translate((float)x, (float)y);
         context.method_51448().scale(scale, scale);
         context.method_51448().translate((float)(-x), (float)(-y));
         int textWidth = CustomThemeRenderer.textWidth(client.field_1772, cpsText, config);
         Objects.requireNonNull(client.field_1772);
         int textHeight = 9;
         int boxWidth = textWidth + 8;
         int boxHeight = textHeight + 8;
         if (config.hud.cpsShowBackground) {
            CustomThemeRenderer.renderThemedBox(context, x, y, boxWidth, boxHeight, config);
         }

         int textColor = config.hud.cpsRainbow
            ? (0xFF000000 | (java.awt.Color.HSBtoRGB((float) ((System.currentTimeMillis() % 3000L) / 3000.0), 0.8F, 1.0F) & 0xFFFFFF))
            : CustomThemeRenderer.getTextColor(config);
         CustomThemeRenderer.drawHudLabelCentered(context, client.field_1772, cpsText, x, y, boxWidth, boxHeight, textColor, config);
         context.method_51448().popMatrix();
      }
   }

   public static int getScaledWidth(TurtModConfig config) {
      class_310 client = class_310.method_1551();
      if (client != null && client.field_1772 != null) {
         int leftCps = CPSTracker.getLeftCPS();
         int rightCps = CPSTracker.getRightCPS();
         String cpsText;
         if (config.hud.cpsShowBoth) {
            cpsText = leftCps + " | " + rightCps;
         } else if (config.hud.cpsShowRightClick) {
            cpsText = CustomThemeRenderer.num(rightCps);
         } else {
            cpsText = CustomThemeRenderer.num(leftCps);
         }

         if (config.hud.cpsShowMax) cpsText = cpsText + " (" + Math.max(peakCps, 20) + ")";   // room for the peak
         int textWidth = CustomThemeRenderer.textWidth(client.field_1772, cpsText, config);
         float scale = CustomThemeRenderer.getHudScale(config, config.hud.cpsCounterScalePercent);
         return Math.round((textWidth + 8) * scale) + 2;
      } else {
         return 40;
      }
   }

   public static int getScaledHeight(TurtModConfig config) {
      return 20;
   }
}
