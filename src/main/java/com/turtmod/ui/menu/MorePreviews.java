package com.turtmod.ui.menu;

import com.turtmod.combat.TotemPopCounter;
import com.turtmod.config.TurtModConfig;
import com.turtmod.visual.PixelCrosshair;
import java.util.Locale;
import net.minecraft.class_10799;
import net.minecraft.class_1799;
import net.minecraft.class_2960;
import net.minecraft.class_310;
import net.minecraft.class_327;
import net.minecraft.class_332;

/**
 * Live previews for the round-4/5 modules (crosshair, world colors, xp orbs, totem tweaks, shulker tooltips,
 * titles, HUD tweaks, saturation, pop counter). Same rules as {@link MenuPreviews}: act out the module with the
 * player's current settings, on a loop, and never touch the world.
 */
final class MorePreviews {
   private static final class_2960 SPR_HUD_ARMOR_FULL = class_2960.method_60656("hud/armor_full");
   private static final class_2960 SPR_HUD_FOOD_EMPTY = class_2960.method_60656("hud/food_empty");
   private static final class_2960 SPR_HUD_FOOD_FULL = class_2960.method_60656("hud/food_full");
   private static final class_2960 SPR_HUD_HEART_CONTAINER = class_2960.method_60656("hud/heart/container");
   private static final class_2960 SPR_HUD_HEART_FULL = class_2960.method_60656("hud/heart/full");
   private static final class_2960 SPR_HUD_HOTBAR = class_2960.method_60656("hud/hotbar");
   private static final class_2960 SPR_HUD_HOTBAR_SELECTION = class_2960.method_60656("hud/hotbar_selection");
   private MorePreviews() {
   }

   private static class_2960 tex(String path) {
      return class_2960.method_60656("textures/" + path + ".png");
   }

   private static void blit(class_332 ctx, class_2960 t, float x, float y, float size, int color) {
      int s = Math.round(size);
      ctx.method_25293(class_10799.field_56883, t, Math.round(x), Math.round(y), 0f, 0f, s, s, 16, 16, 16, 16, color);
   }

   private static void caption(class_332 ctx, class_327 f, String s, float x, float y, float w, float h) {
      ctx.method_25294((int) x, (int) (y + h - 14), (int) (x + w), (int) (y + h), 0x99000000);
      String up = s.toUpperCase(Locale.ROOT);
      Paint.textScaled(ctx, f, up, x + w / 2f - f.method_1727(up) * 0.7f / 2f, y + h - 10, 0.7f, TurtMenuScreen.MUTED);
   }

   private static int opaque(int rgb) {
      return 0xFF000000 | (rgb & 0xFFFFFF);
   }

   // ------------------------------------------------------------------ crosshair: cycle through the indicators
   static void crosshair(class_332 ctx, class_310 mc, TurtModConfig cfg, float x, float y, float w, float h, float t) {
      TurtModConfig.Visual v = cfg.visual;
      ctx.method_25296((int) x, (int) y, (int) (x + w), (int) (y + h), 0xFF5A7FB0, 0xFF2E4A2A);
      String[] phases = {"Crosshair", "Aiming at a player", "Arrow hit", "Shield up", "Shield broken", "Elytra + rocket boost"};
      int phase = (int) (t / 1.6f) % phases.length;
      float k = Math.max(1.5f, Math.min(3f, (h - 20) / 46f));   // room for the icons stacked under the crosshair
      float cx = x + w / 2f, cy = y + (h - 14) / 2f - 9 * k;
      ctx.method_51448().pushMatrix();
      ctx.method_51448().translate(Math.round(cx - PixelCrosshair.N * k / 2f), Math.round(cy - PixelCrosshair.N * k / 2f));
      ctx.method_51448().scale(k, k);
      boolean onPlayer = phase == 1;
      int color = onPlayer && v.crosshairTargetColorOn ? v.crosshairTargetColor : v.crosshairColor;
      PixelCrosshair.layer(ctx, PixelCrosshair.grid(cfg, PixelCrosshair.Layer.CROSSHAIR), opaque(color), false,
         v.crosshairOutline, v.crosshairOutlineColor);
      int cur = PixelCrosshair.stackStart(cfg, true);
      switch (phase) {
         case 1 -> PixelCrosshair.layer(ctx, PixelCrosshair.grid(cfg, PixelCrosshair.Layer.TARGET), opaque(v.crosshairColor), false, false, 0);
         case 2 -> PixelCrosshair.layer(ctx, PixelCrosshair.grid(cfg, PixelCrosshair.Layer.HITMARKER), opaque(v.crosshairHitColor), false, false, 0);
         case 3 -> PixelCrosshair.stack(ctx, PixelCrosshair.grid(cfg, PixelCrosshair.Layer.SHIELD), cur, v.crosshairShieldX, v.crosshairShieldY,
            opaque(v.crosshairColor), false, 0f);
         case 4 -> PixelCrosshair.stack(ctx, PixelCrosshair.breakFrame(PixelCrosshair.grid(cfg, PixelCrosshair.Layer.SHIELD_BREAK), (int) ((t % 1.6f) / 1.6f * 20)),
            cur, v.crosshairShieldX, v.crosshairShieldY, opaque(v.crosshairHitColor), false, 0f);
         case 5 -> {
            cur = PixelCrosshair.stack(ctx, PixelCrosshair.grid(cfg, PixelCrosshair.Layer.ELYTRA), cur, v.crosshairElytraX, v.crosshairElytraY,
               opaque(v.crosshairColor), false, 0f);
            float boost = 1f - (t % 1.6f) / 1.6f;
            PixelCrosshair.stack(ctx, PixelCrosshair.grid(cfg, PixelCrosshair.Layer.ROCKET), cur, v.crosshairRocketX, v.crosshairRocketY,
               opaque(v.crosshairColor), false, Math.max(0.01f, boost));
         }
         default -> {
         }
      }
      ctx.method_51448().popMatrix();
      caption(ctx, mc.field_1772, phases[phase], x, y, w, h);
   }

   // ------------------------------------------------------------------ world colors: a tiny scene
   static void hudTweaks(class_332 ctx, class_310 mc, TurtModConfig cfg, float x, float y, float w, float h, float t) {
      TurtModConfig.Hud hud = cfg.hud;
      ctx.method_25296((int) x, (int) y, (int) (x + w), (int) (y + h), 0xFF5A7FB0, 0xFF3B5A2E);
      float s = hud.hudHotbarScale / 100f * Math.min(1f, (w - 10) / 190f);
      float bx = x + w / 2f, by = y + h - 4 - hud.hudHotbarRaise * 0.4f;
      ctx.method_51448().pushMatrix();
      ctx.method_51448().translate(bx, by);
      ctx.method_51448().scale(s, s);
      int a = Math.round(255 * Math.max(0, Math.min(100, hud.hudHotbarOpacity)) / 100f);
      if (a > 0) ctx.method_52707(class_10799.field_56883, SPR_HUD_HOTBAR, -91, -22, 182, 22, (a << 24) | 0xFFFFFF);
      int sel = (int) (t / 0.8f) % 9;
      if (hud.hudSelectionTint) ctx.method_52707(class_10799.field_56883, SPR_HUD_HOTBAR_SELECTION, -92 + sel * 20, -23, 24, 23, opaque(hud.hudSelectionColor));
      else ctx.method_52706(class_10799.field_56883, SPR_HUD_HOTBAR_SELECTION, -92 + sel * 20, -23, 24, 23);
      String[] items = {"netherite_sword", "end_crystal", "obsidian", "totem_of_undying", "golden_apple", "ender_pearl", "respawn_anchor", "glowstone", "experience_bottle"};
      for (int i = 0; i < 9; i++) ctx.method_51427(stack(items[i]), -88 + i * 20, -19);
      for (int i = 0; i < 10; i++) {
         ctx.method_52706(class_10799.field_56883, SPR_HUD_HEART_CONTAINER, -91 + i * 8, -39, 9, 9);
         ctx.method_52706(class_10799.field_56883, SPR_HUD_HEART_FULL, -91 + i * 8, -39, 9, 9);
         ctx.method_52706(class_10799.field_56883, SPR_HUD_FOOD_EMPTY, 82 - i * 8, -39, 9, 9);
         ctx.method_52706(class_10799.field_56883, SPR_HUD_FOOD_FULL, 82 - i * 8, -39, 9, 9);
         if (!hud.hudHideArmor) ctx.method_52706(class_10799.field_56883, SPR_HUD_ARMOR_FULL, -91 + i * 8, -49, 9, 9);
      }
      class_327 f = mc.field_1772;
      String lvl = "30";
      ctx.method_51433(f, lvl, -f.method_1727(lvl) / 2, -33, hud.hudXpTextTint ? opaque(hud.hudXpTextColor) : 0xFF80FF20, true);
      if (hud.hudHealthNumbers) ctx.method_51433(f, "20/20", -95 - f.method_1727("20/20"), -38, 0xFFFFFFFF, true);
      ctx.method_51448().popMatrix();
   }


   private static class_1799 stack(String id) {
      return net.minecraft.class_7923.field_41178.method_10223(class_2960.method_60656(id))
         .map(r -> new class_1799(r.comp_349())).orElse(class_1799.field_8037);
   }
}
