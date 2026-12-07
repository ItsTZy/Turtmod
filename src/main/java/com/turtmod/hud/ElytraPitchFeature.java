package com.turtmod.hud;

import com.turtmod.config.TurtModConfig;
import net.minecraft.class_310;
import net.minecraft.class_332;
import net.minecraft.class_3532;

/**
 * Elytra Pitch HUD: your glide angle (and yaw if you want) in a small box in the TurtMod theme, shown while
 * gliding. Movable and resizable in the HUD editor like every other TurtMod HUD (not moved yet = under the crosshair).
 */
public final class ElytraPitchFeature {
   private ElytraPitchFeature() {
   }

   private static final int PAD = 5;

   public static boolean enabled(TurtModConfig c) {
      return c.misc.enabled && c.visual.elytraPitchHud;
   }

   private static String text(class_310 mc, TurtModConfig c) {
      float pitch = mc.field_1724 != null ? mc.field_1724.method_36455() : -12f;
      float yaw = mc.field_1724 != null ? class_3532.method_15393(mc.field_1724.method_36454()) : 84f;
      return text(c, pitch, yaw);
   }

   private static String text(TurtModConfig c, float pitch, float yaw) {
      String t = Math.round(pitch) + "°";
      if (c.visual.elytraPitchShowYaw) t += "  " + Math.round(yaw) + "°";
      return t;
   }

   /** Menu preview: the real box. Your own pitch/yaw in a world; a sample glide in the main menu. */
   public static void renderPreview(class_332 ctx, class_310 client, TurtModConfig config, int bx, int by, int bw, int bh, float time) {
      String t = client.field_1724 != null ? text(client, config) : text(config, (float) Math.sin(time * 0.8) * 35f, 84f + (float) Math.sin(time * 0.3) * 20f);
      int w = CustomThemeRenderer.textWidth(client.field_1772, t, config) + PAD * 2, h = rawH();
      float s = CustomThemeRenderer.getHudScale(config, config.visual.elytraHudScalePercent);
      ctx.method_51448().pushMatrix();
      ctx.method_51448().translate(bx + (bw - w * s) / 2f, by + (bh - h * s) / 2f);
      ctx.method_51448().scale(s, s);
      CustomThemeRenderer.renderThemedBox(ctx, 0, 0, w, h, config);
      CustomThemeRenderer.drawHudLabel(ctx, client.field_1772, t, PAD, PAD - 1, CustomThemeRenderer.getTextColor(config), config);
      ctx.method_51448().popMatrix();
   }

   private static int rawW(class_310 mc, TurtModConfig c) {
      return CustomThemeRenderer.textWidth(mc.field_1772, text(mc, c), c) + PAD * 2;
   }

   private static int rawH() {
      return 9 + PAD * 2 - 2;
   }

   public static int getScaledWidth(TurtModConfig c) {
      return Math.round(rawW(class_310.method_1551(), c) * CustomThemeRenderer.getHudScale(c, c.visual.elytraHudScalePercent));
   }

   public static int getScaledHeight(TurtModConfig c) {
      return Math.round(rawH() * CustomThemeRenderer.getHudScale(c, c.visual.elytraHudScalePercent));
   }

   public static int x(class_310 mc, TurtModConfig c) {
      int w = getScaledWidth(c);
      if (c.visual.elytraHudX < 0) return mc.method_22683().method_4486() / 2 - w / 2;
      return HudEditorFeature.placeX(mc, c.visual.elytraHudX, w);
   }

   public static int y(class_310 mc, TurtModConfig c) {
      int h = getScaledHeight(c);
      if (c.visual.elytraHudY < 0) return mc.method_22683().method_4502() / 2 + 14;
      return HudEditorFeature.placeY(mc, c.visual.elytraHudY, h);
   }

   public static void render(class_332 ctx, class_310 client, TurtModConfig config) {
      boolean editing = client.field_1755 instanceof HudEditorScreen;
      if (!enabled(config) || client.field_1724 == null || !(client.field_1724.method_6128() || editing)) return;
      String t = text(client, config);
      int w = rawW(client, config), h = rawH();
      float s = CustomThemeRenderer.getHudScale(config, config.visual.elytraHudScalePercent);
      int x = x(client, config), y = y(client, config);
      ctx.method_51448().pushMatrix();
      ctx.method_51448().translate(x, y);
      ctx.method_51448().scale(s, s);
      CustomThemeRenderer.renderThemedBox(ctx, 0, 0, w, h, config);
      CustomThemeRenderer.drawHudLabel(ctx, client.field_1772, t, PAD, PAD - 1, CustomThemeRenderer.getTextColor(config), config);
      ctx.method_51448().popMatrix();
   }
}
