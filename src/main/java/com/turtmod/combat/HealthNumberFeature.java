package com.turtmod.combat;

import com.turtmod.config.TurtModConfig;
import com.turtmod.hud.CustomThemeRenderer;
import net.minecraft.class_2561;
import net.minecraft.class_310;
import net.minecraft.class_332;

public final class HealthNumberFeature {
   private HealthNumberFeature() {
   }

   /** Live top-left X of the widget (screen-centre + configured offset). Used by the HUD editor. */
   public static int getX(class_310 client, TurtModConfig config) {
      return client.method_22683().method_4486() / 2 + config.combat.healthOffsetX;
   }

   /** Live top-left Y of the widget. healthOffsetY is normally negative (anchored to the bottom). */
   public static int getY(class_310 client, TurtModConfig config) {
      return client.method_22683().method_4502() + config.combat.healthOffsetY;
   }

   /** Convert an absolute editor position back into the stored centre/bottom-relative offsets. */
   public static void setPosition(class_310 client, TurtModConfig config, int x, int y) {
      config.combat.healthOffsetX = x - client.method_22683().method_4486() / 2;
      config.combat.healthOffsetY = y - client.method_22683().method_4502();
   }

   /** Same text + width as render() draws (the editor box used to measure different strings). */
   public static int getScaledWidth(TurtModConfig config) {
      float scale = com.turtmod.hud.CustomThemeRenderer.getHudScale(config, config.combat.healthScalePercent);
      class_310 client = class_310.method_1551();
      int base = 80;
      if (client != null && client.field_1724 != null && client.field_1772 != null) {
         ensureText(client.field_1724.method_6032(), client.field_1724.method_6063(), client.field_1724.method_6067(), config);
         base = boxWidth(client, config);
      }
      return Math.round((float)base * scale);
   }

   private static int boxWidth(class_310 client, TurtModConfig config) {
      if (config.combat.healthNumberOnly) return CustomThemeRenderer.textWidth(client.field_1772, cValue, config) + 12;
      int heartsWidth = CustomThemeRenderer.textWidth(client.field_1772, cHearts + cAbsText, config);
      int valueWidth = CustomThemeRenderer.textWidth(client.field_1772, cValue, config);
      return Math.max(heartsWidth, valueWidth) + 12;
   }

   /** Rebuilds the cached strings only when health changes. */
   private static void ensureText(float hp, float maxHp, float absorption, TurtModConfig config) {
      int key = ((config.combat.healthDecimals * 31 + config.combat.healthAbsorptionMode) * 2 + (config.combat.healthNumberOnly ? 1 : 0)) * 2 + (config.combat.healthHideMax ? 1 : 0);   // no boxing per frame
      if (hp == cHp && maxHp == cMax && absorption == cAbs && cValue != null && key == cKey) return;
      cHp = hp;
      cMax = maxHp;
      cAbs = absorption;
      cKey = key;
      int fullHearts = (int)(hp / 2.0F);
      boolean halfHeart = hp % 2.0F >= 1.0F;
      int absHearts = (int)Math.ceil(absorption / 2.0F);
      cHearts = "❤".repeat(Math.min(fullHearts, 20)) + (halfHeart ? "½" : "");
      cAbsText = absHearts > 0 ? " " + "❤".repeat(Math.min(absHearts, 20)) : "";
      // True Health style: 0-2 decimals; absorption as a gold "+4", added to the total, or only as hearts
      String fmt = "%." + Math.max(0, Math.min(2, config.combat.healthDecimals)) + "f";
      int mode = config.combat.healthAbsorptionMode;
      float shown = mode == 2 ? hp + absorption : hp;
      cValue = (config.combat.healthHideMax ? String.format(java.util.Locale.ROOT, fmt, shown) : String.format(java.util.Locale.ROOT, fmt + " / " + fmt, shown, maxHp))
         + (mode == 1 && absorption > 0 ? String.format(java.util.Locale.ROOT, " +" + fmt, absorption) : "");
   }

   public static int getScaledHeight(TurtModConfig config) {
      return Math.round((config.combat.healthNumberOnly ? 14.0F : 28.0F) * com.turtmod.hud.CustomThemeRenderer.getHudScale(config, config.combat.healthScalePercent));
   }

   private static float cHp = -1, cMax = -1, cAbs = -1;
   private static int cKey;
   private static String cHearts, cAbsText, cValue;

   public static void render(class_332 context, class_310 client, TurtModConfig config) {
      if (client.field_1724 != null && config.misc.enabled && config.combat.showExactHealthNumber) {
         int sw = client.method_22683().method_4486();
         int sh = client.method_22683().method_4502();
         draw(context, client, config, client.field_1724.method_6032(), client.field_1724.method_6063(), client.field_1724.method_6067(),
            sw / 2 + config.combat.healthOffsetX, sh + config.combat.healthOffsetY, true);
      }
   }

   /** Menu preview with sample health (works on the title screen, where there is no player). */
   public static void renderSample(class_332 context, class_310 client, TurtModConfig config, int x, int y, float t) {
      float hp = 14.5f + (float) Math.sin(t * 0.7f) * 5f;
      draw(context, client, config, hp, 20f, 4f, x, y, false);
      cHp = -1;   // the real HUD rebuilds its text next frame
   }

   /** Preview box size for the sample (unscaled box * scale). */
   public static int sampleWidth(class_310 client, TurtModConfig config) {
      ensureText(14.5f, 20f, 4f, config);
      return Math.round(boxWidth(client, config) * CustomThemeRenderer.getHudScale(config, config.combat.healthScalePercent));
   }

   private static void draw(class_332 context, class_310 client, TurtModConfig config, float hp, float maxHp, float absorption, int x, int y, boolean clamp) {
      {
         float scale = CustomThemeRenderer.getHudScale(config, config.combat.healthScalePercent);
         ensureText(hp, maxHp, absorption, config);
         String hearts = cHearts, absText = cAbsText, value = cValue;
         int width = boxWidth(client, config);
         int boxH = config.combat.healthNumberOnly ? 14 : 28;
         if (clamp) {   // keep it on screen at any window size / GUI scale (display only; saved offsets untouched)
            int sw = client.method_22683().method_4486();
            int sh = client.method_22683().method_4502();
            x = Math.max(0, Math.min(x, sw - Math.round(width * scale)));
            y = Math.max(0, Math.min(y, sh - Math.round(boxH * scale)));
         }
         context.method_51448().pushMatrix();
         context.method_51448().translate((float)x, (float)y);
         context.method_51448().scale(scale, scale);
         context.method_51448().translate((float)(-x), (float)(-y));
         // colour by health: green when full, through yellow, to red when low
         int valueColor = CustomThemeRenderer.getTextColor(config);
         if (config.combat.healthColorByHealth) {
            float f = maxHp > 0 ? Math.max(0f, Math.min(1f, hp / maxHp)) : 1f;
            int r = f > 0.5f ? Math.round(255 * (1f - f) * 2f) : 255, g = f > 0.5f ? 230 : Math.round(230 * f * 2f);
            valueColor = 0xFF000000 | (Math.min(255, r) << 16) | (Math.min(255, g) << 8) | 0x40;
         }
         if (config.combat.healthNumberOnly) {
            CustomThemeRenderer.renderThemedBox(context, x, y, width, 14, config);
            CustomThemeRenderer.drawHudLabel(context, client.field_1772, value, x + 6, y + 3, valueColor, config);
            context.method_51448().popMatrix();
            return;
         }
         CustomThemeRenderer.renderThemedBox(context, x, y, width, 28, config);
         CustomThemeRenderer.drawHudLabel(context, client.field_1772, hearts, x + 6, y + 5, -43691, config);
         if (!absText.isEmpty()) {
            int hw = CustomThemeRenderer.textWidth(client.field_1772, hearts, config);
            CustomThemeRenderer.drawHudLabel(context, client.field_1772, absText, x + 6 + hw, y + 5, 0xFFFFD84A, config);
         }
         CustomThemeRenderer.drawHudLabel(context, client.field_1772, value, x + 6, y + 17, valueColor, config);
         context.method_51448().popMatrix();
      }
   }
}
