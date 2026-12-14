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
      if (mc.field_1724 == null) return text(c, -12f, 84f);
      var p = mc.field_1724;
      float pitch = p.method_36455();
      float yaw = class_3532.method_15393(p.method_36454());
      net.minecraft.class_243 v = p.method_18798();
      double speed = v.method_1033() * 20.0, hSpeed = Math.sqrt(v.field_1352 * v.field_1352 + v.field_1350 * v.field_1350) * 20.0;
      double vy = v.field_1351 * 20.0;
      StringBuilder b = new StringBuilder(text(c, pitch, yaw));
      if (c.visual.elytraShowSpeed) b.append("  ").append(Math.round(speed)).append(" b/s");
      if (c.visual.elytraShowHeight) b.append("  Y ").append((int) Math.floor(p.method_23318()));
      if (c.visual.elytraShowStatus) {
         String st = hSpeed < 4 && vy < 0 ? "STALL" : vy > 2 ? "CLIMB" : vy < -12 ? "DIVE" : "GLIDE";
         b.append("  ").append(st);
      }
      if (c.visual.elytraShowGroundTime && mc.field_1687 != null && vy < -0.5) {
         int ground = mc.field_1687.method_8624(net.minecraft.class_2902.class_2903.field_13197, (int) Math.floor(p.method_23317()), (int) Math.floor(p.method_23321()));
         double drop = p.method_23318() - ground;
         if (drop > 0) b.append("  ground ").append(com.turtmod.utils.Fmt.num(drop / -vy, 1)).append("s");
      }
      int dur = durabilityPercent(mc);
      if (c.visual.elytraShowDurability && dur >= 0) b.append("  ").append(dur).append("%");
      return b.toString();
   }

   /** Worn elytra durability left in %, or -1 without a damageable chest item. */
   private static int durabilityPercent(class_310 mc) {
      if (mc.field_1724 == null) return -1;
      net.minecraft.class_1799 chest = mc.field_1724.method_6118(net.minecraft.class_1304.field_6174);
      int max = chest.method_7936();
      if (max <= 0) return -1;
      return Math.round(100f * (max - chest.method_7919()) / max);
   }

   /** Text colour: red when the elytra is under the warning %. */
   private static int color(class_310 mc, TurtModConfig c) {
      int dur = durabilityPercent(mc);
      if (c.visual.elytraWarnPercent > 0 && dur >= 0 && dur <= c.visual.elytraWarnPercent) return CustomThemeRenderer.applyHudOpacity(c, 0xFFFF5050);
      return CustomThemeRenderer.getTextColor(c);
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
      CustomThemeRenderer.drawHudLabel(ctx, client.field_1772, t, PAD, PAD - 1, color(client, config), config);
      ctx.method_51448().popMatrix();
   }
}
