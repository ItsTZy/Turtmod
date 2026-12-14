package com.turtmod.hud;

import com.turtmod.config.TurtModConfig;
import com.turtmod.mixin.client.HungerManagerAccessor;
import net.minecraft.class_10799;
import net.minecraft.class_1309;
import net.minecraft.class_1702;
import net.minecraft.class_1799;
import net.minecraft.class_2960;
import net.minecraft.class_310;
import net.minecraft.class_332;
import net.minecraft.class_4174;
import net.minecraft.class_9334;

/**
 * Saturation HUD in the AppleSkin style (own code):
 *  - saturation drawn as a gold layer ON the drumsticks (half icon = half a point),
 *  - a faint exhaustion bar behind the food bar (how close you are to losing the next point),
 *  - holding food: the drumsticks (and saturation) it would give you flash.
 * Vanilla food bar: icon i at x = width/2 + 91 - i*8 - 9, y = height - 39 (sprites hud/food_*).
 */
public final class SaturationFeature {
   private static String satText;
   private static int satTextBits;

   private static final class_2960 FULL = class_2960.method_60656("hud/food_full");
   private static final class_2960 HALF = class_2960.method_60656("hud/food_half");
   private static final int GOLD = 0xFFD54A;
   private static final class_2960[] OUTLINE = {
      class_2960.method_60655("turtmod", "hud/saturation_1"), class_2960.method_60655("turtmod", "hud/saturation_2"),
      class_2960.method_60655("turtmod", "hud/saturation_3"), class_2960.method_60655("turtmod", "hud/saturation_4")};
   public static final boolean APPLESKIN = net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("appleskin");

   private SaturationFeature() {
   }

   private static void icon(class_332 ctx, boolean half, int x, int y, int argb) {
      ctx.method_52707(class_10799.field_56883, half ? HALF : FULL, x, y, 9, 9, argb);
   }

   public static void render(class_332 ctx, class_310 mc, TurtModConfig cfg) {
      if (!cfg.misc.enabled || !cfg.hud.saturationHud || mc.field_1724 == null || mc.field_1761 == null) return;
      if (APPLESKIN && !cfg.hud.saturationIgnoreAppleSkin) return;   // AppleSkin already draws this (option on the page overrides)
      if (!mc.field_1761.method_2908()) return;                          // creative / spectator: no food bar
      if (mc.field_1724.method_5854() instanceof class_1309) return;      // riding: mount hearts replace it
      boolean pushed = HudTweaks.push(ctx);   // follow a scaled / raised hotbar
      int part = HudTweaks.begin(ctx, HudTweaks.Part.FOOD);   // and a moved / resized / hidden food bar
      try {
         if (part >= 0) draw(ctx, mc, cfg);
      } finally {
         HudTweaks.end(ctx, part);
         HudTweaks.pop(ctx, pushed);
      }
   }

   private static void draw(class_332 ctx, class_310 mc, TurtModConfig cfg) {
      class_1702 food = mc.field_1724.method_7344();
      int sw = ctx.method_51421(), sh = ctx.method_51443();
      drawAt(ctx, mc, cfg, sw / 2 + 91, sh - 39, food.method_7586(), food.method_7589(), cfg.hud.saturationFoodPreview ? heldFood(mc) : null);
   }

   /** Menu preview: vanilla's food bar sprites + this module's real overlay, at right/y. */
   public static void renderPreview(class_332 ctx, class_310 mc, TurtModConfig cfg, int right, int y, int foodLevel, float sat, class_4174 held) {
      for (int i = 0; i < 10; i++) {
         int x = right - i * 8 - 9;
         ctx.method_52706(class_10799.field_56883, net.minecraft.class_2960.method_60656("hud/food_empty"), x, y, 9, 9);
         if (foodLevel > i * 2 + 1) ctx.method_52706(class_10799.field_56883, net.minecraft.class_2960.method_60656("hud/food_full"), x, y, 9, 9);
         else if (foodLevel == i * 2 + 1) ctx.method_52706(class_10799.field_56883, net.minecraft.class_2960.method_60656("hud/food_half"), x, y, 9, 9);
      }
      drawAt(ctx, mc, cfg, right, y, foodLevel, sat, held);
   }

   private static void drawAt(class_332 ctx, class_310 mc, TurtModConfig cfg, int right, int y, int foodLevel, float sat, class_4174 heldFood) {
      float pulse = 0.5f + 0.5f * (float) Math.sin(System.currentTimeMillis() / 150.0);

      // 1) exhaustion is drawn BEHIND the drumsticks (renderExhaustion, called before vanilla's food bar)

      // 2) held food preview: what eating it would give you
      int newFood = foodLevel;
      float newSat = sat;
      if (heldFood != null) {
         class_4174 fc = heldFood;
         if (fc != null) {
            newFood = Math.min(20, foodLevel + fc.comp_2491());
            newSat = Math.min(newFood, sat + fc.comp_2492());
            int a = Math.round(255 * 0.65f * pulse);
            for (int i = 0; i < 10; i++) {
               int pts = i * 2;
               if (newFood <= pts || foodLevel >= pts + 2) continue;   // only icons that would change
               icon(ctx, newFood == pts + 1, right - i * 8 - 9, y, (a << 24) | 0xFFFFFF);
            }
         }
      }

      int rgb = cfg.hud.saturationColor & 0xFFFFFF;
      // 3) saturation: AppleSkin-style gold outline per drumstick, 4 partial states, right to left
      TurtModConfig.GradientDef sg = cfg.gradients.get(com.turtmod.config.GradientKeys.SATURATION);
      boolean sgrad = sg != null && sg.isGradient();
      for (int i = 0; i < 10; i++) {
         int x = right - i * 8 - 9;
         if (sgrad) rgb = sg.colorAt((9 - i) / 9f) & 0xFFFFFF;   // gradient runs left -> right across the bar
         int have = outlineState(sat / 2f - i);
         int would = outlineState(newSat / 2f - i);
         if (have > 0) ctx.method_52707(class_10799.field_56883, OUTLINE[have - 1], x, y, 9, 9, 0xFF000000 | rgb);
         if (would > have) {
            int a = Math.round(255 * 0.65f * pulse);
            ctx.method_52707(class_10799.field_56883, OUTLINE[would - 1], x, y, 9, 9, (a << 24) | rgb);
         }
      }

      if (cfg.hud.saturationShowNumber) {
         if (Float.floatToIntBits(sat) != satTextBits || satText == null) {   // only rebuild when the value changes
            satText = String.format(java.util.Locale.ROOT, "%.1f", sat);
            satTextBits = Float.floatToIntBits(sat);
         }
         String s = satText;
         int col = sat >= 10f ? 0xFF55FF55 : sat >= 5f ? 0xFFFFD54A : sat > 0f ? 0xFFFFAA00 : 0xFFFF5555;
         ctx.method_51433(mc.field_1772, s, right - mc.field_1772.method_1727(s), y - 10, col, true);
      }
   }

   /** 0 = nothing, 1..4 = quarter / half / three-quarter / full outline (AppleSkin thresholds). */
   private static int outlineState(float v) {
      if (v <= 0f) return 0;
      if (v >= 1f) return 4;
      if (v > 0.5f) return 3;
      if (v > 0.25f) return 2;
      return 1;
   }

   /**
    * AppleSkin-style exhaustion underlay: called from HudTweaksMixin right before vanilla draws the food icons
    * (so the icons sit on top and only the bar's edges show). right / y = vanilla's food bar anchor.
    */
   public static void renderExhaustion(class_332 ctx, class_310 mc, TurtModConfig cfg, int right, int y) {
      if (cfg == null || !cfg.misc.enabled || !cfg.hud.saturationHud || !cfg.hud.saturationShowExhaustion) return;
      if (APPLESKIN && !cfg.hud.saturationIgnoreAppleSkin) return;
      if (mc.field_1724 == null || !mc.method_1496()) return;   // servers never sync exhaustion
      float exh = Math.max(0f, Math.min(4f, exhaustion(mc, mc.field_1724.method_7344())));
      int w = Math.round(81 * exh / 4f);
      if (w <= 0) return;
      ctx.method_25294(right - w, y, right, y + 9, 0xB0BDBDBD);          // grey bar
      ctx.method_25294(right - w, y, right, y + 1, 0xB0E8E8E8);          // light top edge
      ctx.method_25294(right - w, y + 8, right, y + 9, 0xB0858585);      // darker bottom edge
   }

   /** Exhaustion from the integrated server's copy of us (the client copy is never updated). */
   private static float exhaustion(class_310 mc, class_1702 clientFood) {
      try {
         net.minecraft.class_1132 srv = mc.method_1576();
         if (srv != null) {
            net.minecraft.class_3222 sp = srv.method_3760().method_14602(mc.field_1724.method_5667());
            if (sp != null) return ((HungerManagerAccessor) sp.method_7344()).turtmod$getExhaustion();
         }
      } catch (Throwable ignored) {
      }
      return ((HungerManagerAccessor) clientFood).turtmod$getExhaustion();
   }

   public static class_4174 heldFood(class_310 mc) {
      class_1799 main = mc.field_1724.method_6047(), off = mc.field_1724.method_6079();
      class_4174 fc = main.method_7960() ? null : main.method_58694(class_9334.field_50075);
      if (fc == null && !off.method_7960()) fc = off.method_58694(class_9334.field_50075);
      return fc;
   }
}
