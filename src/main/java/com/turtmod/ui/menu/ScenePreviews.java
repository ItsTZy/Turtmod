package com.turtmod.ui.menu;

import com.turtmod.config.TurtModConfig;
import com.turtmod.config.TurtModConfigScreenFactory.ModuleKind;
import net.minecraft.class_1799;
import net.minecraft.class_2561;
import net.minecraft.class_2960;
import net.minecraft.class_310;
import net.minecraft.class_327;
import net.minecraft.class_332;

/**
 * Round 12 (redo): previews for world-effect modules, drawn INSIDE the menu box - no "world behind the menu".
 * Real things only: the real player model (vanilla GUI entity renderer) holding real item models with a real
 * nametag, real block / entity textures lit and tinted by your settings. Works in the main menu and in a world.
 */
public final class ScenePreviews {
   private ScenePreviews() {
   }

   public static boolean has(ModuleKind k) {
      return switch (k) {
         case FULLBRIGHT, OWN_NAMETAG, HEALTH_INDICATOR, LOW_SHIELD, HELD_ITEM, SMALL_TOTEM, FISHING_LINE, MOUNTS,
            XP_ORBS, OVERLAYS, LOCATOR_BAR, COLOR_FILTER, WORLD_COLORS -> true;
         default -> false;
      };
   }

   public static void render(class_332 ctx, class_310 mc, TurtModConfig c, ModuleKind k, float x, float y, float w, float h, float t) {
      switch (k) {
         case FULLBRIGHT -> fullbright(ctx, mc, c, x, y, w, h);
         case OWN_NAMETAG -> nametag(ctx, mc, c, x, y, w, h, t);
         case HEALTH_INDICATOR -> health(ctx, mc, c, x, y, w, h, t);
         case LOW_SHIELD -> shieldStates(ctx, mc, c, x, y, w, h, t);
         case HELD_ITEM -> heldItem(ctx, mc, c, x, y, w, h, t);
         case SMALL_TOTEM -> totem(ctx, mc, c, x, y, w, h, t);
         case FISHING_LINE -> fishing(ctx, mc, c, x, y, w, h, t);
         case MOUNTS -> mounts(ctx, mc, c, x, y, w, h, t);
         case XP_ORBS -> xpOrbs(ctx, mc, c, x, y, w, h, t);
         case OVERLAYS -> overlays(ctx, mc, c, x, y, w, h);
         case LOCATOR_BAR -> locator(ctx, mc, c, x, y, w, h, t);
         case COLOR_FILTER -> colorFilter(ctx, mc, c, x, y, w, h);
         case WORLD_COLORS -> worldColors(ctx, mc, c, x, y, w, h);
         default -> {
         }
      }
   }

   // ------------------------------------------------------------------ helpers

   private static final java.util.Map<String, class_1799> STACKS = new java.util.HashMap<>();

   static class_1799 st(String id) {
      return STACKS.computeIfAbsent(id, k -> net.minecraft.class_7923.field_41178.method_10223(class_2960.method_60656(k))
         .map(r -> new class_1799(r.comp_349())).orElse(class_1799.field_8037));
   }

   private static class_2960 tex(String path) {
      return class_2960.method_60656("textures/" + path + ".png");
   }

   /** One 16x16 texture tile, tinted (ARGB). */
   private static void tile(class_332 ctx, class_2960 t, float x, float y, float size, int argb) {
      int s = Math.round(size);
      ctx.method_25293(net.minecraft.class_10799.field_56883, t, Math.round(x), Math.round(y), 0f, 0f, s, s, 16, 16, 16, 16, argb);
   }

   private static void caption(class_332 ctx, class_327 f, String s, float x, float y, float w, float h) {
      float tw = f.method_1727(s) * 0.7f;
      com.turtmod.ui.kit.PixelBox.round(ctx, x + w - tw - 12, y + h - 13, tw + 8, 10, 3, 0xCC14171B);
      Paint.textScaled(ctx, f, s, x + w - tw - 8, y + h - 11.5f, 0.7f, TurtMenuScreen.MUTED);
   }

   private static void sky(class_332 ctx, float x, float y, float w, float h, int top, int bottom) {
      ctx.method_25296((int) x, (int) y, (int) (x + w), (int) (y + h), top, bottom);
   }

   private static int gray(float b) {
      int v = Math.max(0, Math.min(255, Math.round(b * 255)));
      return 0xFF000000 | v << 16 | v << 8 | v;
   }

   private static int tint(int rgb) {
      return 0xFF000000 | (rgb & 0xFFFFFF);
   }

   private static final class_2960 PANORAMA = class_2960.method_60656("textures/gui/title/background/panorama_0.png");

   /** One of your real world / server pictures (or the game's own title panorama), softly darkened. Never a drawn scene. */
   static void backdrop(class_332 ctx, float x, float y, float w, float h) {
      shot(ctx, DAY, x, y, w, h, -1);
   }

   public static final class_2960 DAY = class_2960.method_60655("turtmod", "textures/preview/day.png");
   static final class_2960 NIGHT_DARK = class_2960.method_60655("turtmod", "textures/preview/night_dark.png");
   static final class_2960 NIGHT_BRIGHT = class_2960.method_60655("turtmod", "textures/preview/night_bright.png");

   /** A real in-game screenshot (640x360), cropped to cover the box. */
   public static void shot(class_332 ctx, class_2960 id, float x, float y, float w, float h, int argb) {
      float ia = 640f / 360f, ta = w / Math.max(1f, h);
      int rw = 640, rh = 360;
      if (ia > ta) rw = Math.round(360 * ta);
      else rh = Math.round(640 / ta);
      float u = (640 - rw) / 2f, v = (360 - rh) / 2f;
      ctx.method_25293(net.minecraft.class_10799.field_56883, id, Math.round(x), Math.round(y), u, v, Math.round(w), Math.round(h), rw, rh, 640, 360, argb);
   }

   /** Ground of real grass block tops along the bottom of the box. */
   private static float ground(class_332 ctx, float x, float y, float w, float h, int grassTint) {
      float cell = 16, gy = y + h - cell - 2;
      for (float gx = x; gx < x + w; gx += cell) tile(ctx, tex("block/grass_block_top"), gx, gy, cell, grassTint);
      return gy;
   }

   private static void player(class_332 ctx, class_310 mc, float cx, float feet, float scale, float yaw, String main, String off, class_2561 label, boolean hurt) {
      MenuPreviews.drawPlayer(ctx, mc, cx, feet, scale, yaw, 0f, 0f, hurt, main == null ? class_1799.field_8037 : st(main),
         off == null ? class_1799.field_8037 : st(off), label);
   }

   /** Height the nametag needs above the head (its size + height settings), in GUI px. */
   private static float labelRoom(TurtModConfig c) {
      return 10f * Math.max(0.4f, c.visual.nametagSizePercent / 100f) + Math.max(0, c.visual.nametagHeight) * 1.5f;
   }

   private static float sway(float t) {
      return 200f + (float) Math.sin(t * 0.8f) * 25f;
   }

   // ------------------------------------------------------------------ fullbright: a real cave lit by your setting

   private static final String[] CAVE = {"stone", "coal_ore", "stone", "iron_ore", "deepslate", "stone", "copper_ore", "stone", "diamond_ore", "deepslate"};

   private static float fbShown = -1f;

   private static void fullbright(class_332 ctx, class_310 mc, TurtModConfig c, float x, float y, float w, float h) {
      boolean on = c.visual.fullbright.enabled;
      float gamma = mc.field_1690 == null ? 0.5f : mc.field_1690.method_42473().method_41753().floatValue();
      float target = on ? Math.min(1f, 0.35f + c.visual.fullbrightPercent / 1000f) : gamma * 0.3f;
      fbShown = fbShown < 0 ? target : Paint.approach(fbShown, target, 1f / 60f, 8f);   // eases when you move the slider
      shot(ctx, NIGHT_DARK, x, y, w, h, -1);
      int a = Math.round(255 * Math.max(0f, Math.min(1f, fbShown)));
      if (a > 0) shot(ctx, NIGHT_BRIGHT, x, y, w, h, (a << 24) | 0xFFFFFF);
      caption(ctx, mc.field_1772, on ? "Fullbright " + c.visual.fullbrightPercent + "%" : "Off: your normal night", x, y, w, h);
   }

   // ------------------------------------------------------------------ player + nametag previews

   private static void nametag(class_332 ctx, class_310 mc, TurtModConfig c, float x, float y, float w, float h, float t) {
      float gy = y + h - 8;
      float scale = (gy - y - 28 - labelRoom(c)) / 2.15f;   // room for the status chip at the top   // leave room for the nametag at your size
      class_2561 name = c.visual.showOwnNametag ? class_2561.method_43470(mc.method_1548().method_1676()) : null;
      player(ctx, mc, x + w / 2f, gy, scale, sway(t), null, null, name, false);
      caption(ctx, mc.field_1772, c.visual.showOwnNametag ? "Your nametag in third person" : "Own nametag off", x, y, w, h);
   }

   private static void health(class_332 ctx, class_310 mc, TurtModConfig c, float x, float y, float w, float h, float t) {
      float gy = y + h - 8;
      float scale = (gy - y - 28 - labelRoom(c)) / 2.15f;   // room for the status chip at the top
      float hp = 14f + (float) Math.sin(t * 0.7f) * 6f;
      class_2561 label = class_2561.method_43470("Alex ").method_10852(class_2561.method_43470(String.format(java.util.Locale.ROOT, "%.1f ❤", hp))
         .method_10862(net.minecraft.class_2583.field_24360.method_36139(0xFF5555)));
      player(ctx, mc, x + w / 2f, gy, scale, sway(t), "netherite_sword", null, label, (t % 2.4f) < 0.25f);
      caption(ctx, mc.field_1772, "Health above other players", x, y, w, h);
   }

   private static void holding(class_332 ctx, class_310 mc, float x, float y, float w, float h, float t, String main, String off, String cap) {
      backdrop(ctx, x, y, w, h);
      float gy = y + h - 8;
      float scale = (gy - y - 14) / 2.1f;
      player(ctx, mc, x + w * 0.38f, gy, scale, 200f + (float) Math.sin(t * 0.6f) * 40f, main, off, null, false);
      // the item itself, big, as the game draws it in your hand slot
      float k = Math.max(2f, Math.min(4f, h / 40f));
      ctx.method_51448().pushMatrix();
      ctx.method_51448().translate(x + w * 0.76f, y + (h - 12) / 2f);
      ctx.method_51448().scale(k, k);
      ctx.method_51427(st(off), -8, -8);
      ctx.method_51448().popMatrix();
      caption(ctx, mc.field_1772, cap, x, y, w, h);
   }

   private static void heldItem(class_332 ctx, class_310 mc, TurtModConfig c, float x, float y, float w, float h, float t) {
      // first-person view of your hands: the real items where the game holds them, with your size, position,
      // rotation and swing speed (no picture behind it)
      TurtModConfig.Visual v = c.visual;
      boolean on = v.heldItemTweaksEnabled;
      float base = Math.max(2f, Math.min(5f, h / 28f)) * (on ? Math.max(10, v.heldItemScalePercent) / 100f : 1f);
      // swing: one swing every 1.6 s, lasting 6 ticks at 100% swing speed
      float swingLen = 0.3f * 100f / Math.max(25, on ? v.heldItemSwingPercent : 100);
      float ph = t % 1.6f;
      float sw = ph < swingLen ? (float) Math.sin(ph / swingLen * Math.PI) : 0f;
      handItem(ctx, "netherite_sword", x + w * 0.74f, y + h * 0.70f, base, -30f - sw * 50f, sw * -w * 0.12f, sw * -h * 0.10f,
         on && v.customHeldItemSize, v.heldItemScaleX, v.heldItemScaleY, v.heldItemPosX, v.heldItemPosY, v.heldItemRotZ, w, h, false);
      handItem(ctx, "totem_of_undying", x + w * 0.26f, y + h * 0.72f, base * 0.9f, 20f, 0, 0,
         on && v.customOffhandHeldItemSize, v.offhandHeldItemScaleX, v.offhandHeldItemScaleY, v.offhandHeldItemPosX, v.offhandHeldItemPosY, v.offhandHeldItemRotZ, w, h, true);
      Paint.rect(ctx, x + w / 2f - 0.5f, y + h * 0.42f - 4, 1, 9, 0xCCFFFFFF);
      Paint.rect(ctx, x + w / 2f - 4.5f, y + h * 0.42f - 0.5f, 9, 1, 0xCCFFFFFF);
      caption(ctx, mc.field_1772, on ? "Your hands: " + v.heldItemScalePercent + "%, swing " + v.heldItemSwingPercent + "%" : "Vanilla hands", x, y, w, h);
   }

   private static void handItem(class_332 ctx, String id, float cx, float cy, float k, float rot, float dx, float dy, boolean custom,
                                float sx, float sy, float px, float py, float rz, float w, float h, boolean off) {
      ctx.method_51448().pushMatrix();
      float ox = custom ? (off ? -px : px) * w * 0.25f : 0f, oy = custom ? -py * h * 0.25f : 0f;
      ctx.method_51448().translate(cx + dx + ox, cy + dy + oy);
      ctx.method_51448().rotate((float) Math.toRadians(rot + (custom ? (off ? -rz : rz) : 0f)));
      ctx.method_51448().scale(k * (custom ? Math.max(0.1f, sx) : 1f), k * (custom ? Math.max(0.1f, sy) : 1f));
      ctx.method_51427(st(id), -8, -8);
      ctx.method_51448().popMatrix();
   }

   private static void totem(class_332 ctx, class_310 mc, TurtModConfig c, float x, float y, float w, float h, float t) {
      // the pop as the game plays it, with your settings: size, offset, spin, hide, particle amount + colours
      TurtModConfig.Visual v = c.visual;
      float cyc = 2.2f, p = (t % cyc) / cyc;
      boolean tweaks = v.totemPopTweaks;
      float pop = tweaks ? Math.max(10, v.totemPopScalePercent) / 100f : 1f;
      float cx = x + w / 2f + (tweaks ? v.totemPopOffsetX / 100f * w * 0.5f : 0f);
      float cy = y + h * 0.45f - (tweaks ? v.totemPopOffsetY / 100f * h * 0.5f : 0f);
      // particles burst out around the screen centre
      int n = Math.round(28 * Math.max(0, v.totemPopParticlesPercent) / 100f);
      float life = Math.max(0.2f, v.totemPopParticleLife / 100f);
      float pp = Math.min(1f, p / (0.7f * life));
      if (pp < 1f) {
         for (int i = 0; i < n; i++) {
            double a = i * 2.399963 + 0.4;
            float r = (0.25f + (i % 7) / 10f) * Math.min(w, h) * 0.55f * pp;
            float sz = Math.max(1f, 2.5f * v.totemPopParticleSize / 100f * (1f - pp * 0.6f));
            int col;
            if (v.totemRecolor) {
               col = switch (v.totemRecolorMode) {
                  case ONE_COLOR -> v.totemRecolorColor1;
                  case TWO_COLORS -> i % 2 == 0 ? v.totemRecolorColor1 : v.totemRecolorColor2;
                  case RAINBOW -> java.awt.Color.HSBtoRGB((i / (float) Math.max(1, n) + t * 0.2f) % 1f, 0.8f, 1f);
               };
            } else {
               col = i % 3 == 0 ? 0xF2D42A : 0x6FCF3C;   // vanilla totem particles: yellow-green
            }
            int alpha = Math.round(255 * (1f - pp));
            Paint.rect(ctx, x + w / 2f + (float) Math.cos(a) * r, y + h * 0.45f + (float) Math.sin(a) * r * 0.8f + pp * 6, sz, sz, alpha << 24 | (col & 0xFFFFFF));
         }
      }
      if (!v.totemPopHideAnimation) {
         // vanilla: comes up from below, overshoots, holds, then flies off; spins unless rotation is off
         float grow = p < 0.15f ? p / 0.15f : (p < 0.75f ? 1f : Math.max(0f, 1f - (p - 0.75f) / 0.25f));
         float rise = (1f - Math.min(1f, p / 0.15f)) * h * 0.4f;
         float spin = (tweaks && v.disableTotemPopRotation) ? 0f : p * 360f * 1.5f;
         float k = Math.max(1.5f, h / 22f) * pop * (0.4f + 0.6f * grow);
         if (grow > 0f) {
            ctx.method_51448().pushMatrix();
            ctx.method_51448().translate(cx, cy + rise);
            ctx.method_51448().rotate((float) Math.toRadians(Math.sin(Math.toRadians(spin)) * 25f));
            ctx.method_51448().scale(k * (float) Math.max(0.15f, Math.abs(Math.cos(Math.toRadians(spin)))), k);
            ctx.method_51427(st("totem_of_undying"), -8, -8);
            ctx.method_51448().popMatrix();
         }
      }
      // the held totem, small when Small Totem is on
      float hk = Math.max(1.5f, h / 30f) * (v.enableSmallTotem ? 0.6f : 1f);
      handItem(ctx, "totem_of_undying", x + w * 0.2f, y + h * 0.78f, hk, 20f, 0, 0, false, 1, 1, 0, 0, 0, w, h, true);
      caption(ctx, mc.field_1772, v.totemPopHideAnimation ? "Pop animation hidden" : (tweaks ? "Pop " + v.totemPopScalePercent + "%" : "Vanilla pop"), x, y, w, h);
   }

   private static final class_2960 SHIELD_BASE = class_2960.method_60656("textures/entity/shield_base_nopattern.png");

   /** Shield Tweaks: the three shield states side by side in your colours (cooldown bar on the broken one). */
   private static void shieldStates(class_332 ctx, class_310 mc, TurtModConfig c, float x, float y, float w, float h, float t) {
      TurtModConfig.Visual v = c.visual;
      boolean recolor = v.shieldTweaksEnabled && v.shieldStatusRecolor;
      String[] names = {"Ready", "Blocking", "Broken"};
      boolean[] use = {v.shieldUseUsableColor, v.shieldUseUsingColor, v.shieldUseBrokenColor};
      int[] cols = {v.shieldUsableColor, v.shieldUsingColor, v.shieldBrokenColor};
      float scale = v.shieldTweaksEnabled && v.customShieldSize ? Math.max(0.3f, v.selfShieldScale) : 1f;
      float k = Math.max(1.5f, Math.min(4f, (h - 34) / 22f)) * Math.min(1.3f, scale);
      float slot = w / 3f;
      class_327 f = mc.field_1772;
      for (int i = 0; i < 3; i++) {
         float cx = x + slot * i + slot / 2f;
         float sw = 12 * k, sh = 22 * k;
         float sx = cx - sw / 2f, sy = y + 6 + (float) (i == 1 ? Math.sin(t * 3) * 1.5f : 0f);
         int tint = recolor && use[i] ? 0xFF000000 | (cols[i] & 0xFFFFFF) : 0xFFFFFFFF;
         // front face of the real shield texture (12x22 at 1,1 in the 64x64 sheet), tinted like the game does
         ctx.method_25293(net.minecraft.class_10799.field_56883, SHIELD_BASE, Math.round(sx), Math.round(sy), 1f, 1f,
            Math.round(sw), Math.round(sh), 12, 22, 64, 64, tint);
         if (i == 2) {   // broken: 5 s (100 tick) cooldown draining under it
            float frac = 1f - (t % 5f) / 5f;
            Paint.rect(ctx, sx, sy + sh + 3, sw, 2, 0x80000000);
            Paint.rect(ctx, sx, sy + sh + 3, sw * frac, 2, 0xFF000000 | (recolor && use[2] ? cols[2] & 0xFFFFFF : 0xFFFFFF));
         }
         float tw = f.method_1727(names[i]) * 0.75f;
         Paint.textScaled(ctx, f, names[i], cx - tw / 2f, sy + sh + 8, 0.75f, TurtMenuScreen.MUTED);
      }
      caption(ctx, f, recolor ? "Your shield colours" : "Recolor off", x, y, w, h);
   }

   private static void fishing(class_332 ctx, class_310 mc, TurtModConfig c, float x, float y, float w, float h, float t) {
      float wy = y + h - 8;
      float scale = (wy - y - 10) / 2.1f;
      float px = x + w * 0.2f;
      player(ctx, mc, px, wy, scale, 160f, "fishing_rod", null, null, false);
      // the line, in your colour (and gradient), from the rod tip to the real bobber texture
      int col = c.visual.fishingRodOverlay ? (Math.round(Math.max(0f, Math.min(1f, c.visual.fishingRodOverlayAlpha)) * 255) << 24) | (c.visual.fishingRodOverlayColor & 0xFFFFFF) : 0xFF5A5A5A;   // vanilla black line, lifted so it shows on the dark panel
      if ((col >>> 24) == 0) col |= 0x40000000;
      TurtModConfig.GradientDef g = c.gradients.get(com.turtmod.config.GradientKeys.FISHING_LINE);
      float sx = px + scale * 0.55f, sy = wy - scale * 1.55f, ex = x + w * 0.75f, ey = wy + 2 + (float) Math.sin(t * 2) * 1.2f;
      for (int i = 0; i <= 60; i++) {
         float k = i / 60f;
         float lx = sx + (ex - sx) * k, ly = sy + (ey - sy) * k * k;
         int cc = g != null && g.isGradient() && c.visual.fishingRodOverlay ? (col & 0xFF000000) | (g.colorAt(k) & 0xFFFFFF) : col;
         Paint.rect(ctx, lx, ly, 1f, 1f, cc);
      }
      ctx.method_25293(net.minecraft.class_10799.field_56883, tex("entity/fishing_hook"), Math.round(ex - 4), Math.round(ey - 6), 0f, 0f, 8, 8, 8, 8, 8, 8, 0xFFFFFFFF);
      caption(ctx, mc.field_1772, c.visual.fishingRodOverlay ? "Your line colour" : "Vanilla line", x, y, w, h);
   }

   private static void mounts(class_332 ctx, class_310 mc, TurtModConfig c, float x, float y, float w, float h, float t) {
      backdrop(ctx, x, y, w, h);
      float gy = y + h - 8;
      float k = Math.max(2f, Math.min(4f, h / 40f));
      ctx.method_51448().pushMatrix();
      ctx.method_51448().translate(x + w * 0.7f, gy - 8 * k);
      ctx.method_51448().scale(k, k);
      ctx.method_51427(st("saddle"), -8, -8);
      ctx.method_51448().popMatrix();
      if (c.visual.mountInfo) {
         class_327 f = mc.field_1772;
         int bx = (int) (x + 8), by = (int) (y + 8);
         com.turtmod.hud.CustomThemeRenderer.renderThemedBox(ctx, bx, by, 90, 34, c);
         int col = com.turtmod.hud.CustomThemeRenderer.getTextColor(c);
         com.turtmod.hud.CustomThemeRenderer.drawHudLabel(ctx, f, "Speed 13.2 b/s", bx + 5, by + 4, col, c);
         com.turtmod.hud.CustomThemeRenderer.drawHudLabel(ctx, f, "Jump 4.1 blocks", bx + 5, by + 14, col, c);
         com.turtmod.hud.CustomThemeRenderer.drawHudLabel(ctx, f, "Health 26/30", bx + 5, by + 24, col, c);
      }
      caption(ctx, mc.field_1772, c.visual.hideMountFirstPerson ? "Mount see-through in first person" : "Mount info", x, y, w, h);
   }

   // ------------------------------------------------------------------ textures recoloured by your settings

   private static void xpOrbs(class_332 ctx, class_310 mc, TurtModConfig c, float x, float y, float w, float h, float t) {
      float gy = y + h - 8;
      TurtModConfig.Visual v = c.visual;
      if (v.xpOrbsHide && v.xpOrbsEnabled) {
         caption(ctx, mc.field_1772, "XP orbs hidden", x, y, w, h);
         return;
      }
      float size = 12f * Math.max(25, v.xpOrbScalePercent) / 100f * (v.xpOrbsEnabled ? 1f : 100f / Math.max(25, v.xpOrbScalePercent));
      for (int i = 0; i < 6; i++) {
         float ox = x + w * (0.12f + i * 0.15f), oy = gy - size - 2 - (float) Math.abs(Math.sin(t * 2 + i)) * 6;
         int col = 0xFFFFFFFF;
         if (v.xpOrbsEnabled) {
            float ph = (t * Math.max(10, v.xpOrbPulseSpeedPercent) / 100f + i * 0.3f) % 1f;
            col = switch (v.xpOrbColorMode) {
               case VANILLA -> 0xFFFFFFFF;
               case ONE_COLOR -> tint(v.xpOrbColor1);
               case PULSE -> tint(Paint.mix(v.xpOrbColor1, v.xpOrbColor2, 0.5f + 0.5f * (float) Math.sin(ph * Math.PI * 2)));
               case RAINBOW -> 0xFF000000 | java.awt.Color.HSBtoRGB(ph, 0.8f, 1f);
            };
            col = (Math.round(255 * Math.max(10, v.xpOrbOpacityPercent) / 100f) << 24) | (col & 0xFFFFFF);
         }
         // the real orb sprite sheet (4x4 frames of 16 px in a 64 px texture)
         int frame = i % 10, u = (frame % 4) * 16, vv = (frame / 4) * 16;
         int s = Math.round(size);
         ctx.method_25293(net.minecraft.class_10799.field_56883, tex("entity/experience_orb"), Math.round(ox), Math.round(oy), u, vv, s, s, 16, 16, 64, 64, col);
      }
      caption(ctx, mc.field_1772, v.xpOrbsEnabled ? "Your orb colours" : "Vanilla orbs", x, y, w, h);
   }

   private static void overlays(class_332 ctx, class_310 mc, TurtModConfig c, float x, float y, float w, float h) {
      shot(ctx, DAY, x, y, w, h, -1);
      boolean hide = c.visual.overlaysEnabled && c.visual.disablePumpkinBlur;
      if (!hide) ctx.method_25293(net.minecraft.class_10799.field_56883, tex("misc/pumpkinblur"), (int) x, (int) y, 0f, 0f, (int) w, (int) h, 256, 256, 256, 256, 0xFFFFFFFF);
      caption(ctx, mc.field_1772, hide ? "Pumpkin view off" : "Wearing a pumpkin", x, y, w, h);
   }

   private static void locator(class_332 ctx, class_310 mc, TurtModConfig c, float x, float y, float w, float h, float t) {
      backdrop(ctx, x, y, w, h);
      float bw = Math.min(182, w - 20), bx = x + w / 2 - bw / 2, by = y + h / 2f;
      ctx.method_52706(net.minecraft.class_10799.field_56883, class_2960.method_60656("hud/locator_bar_background"), Math.round(bx), Math.round(by), Math.round(bw), 5);
      String[] names = {"Steve", "Alex", mc.method_1548().method_1676()};
      int[] dist = {24, 87, 310};
      int[] colors = {0xFF4F9DFF, 0xFFE5574D, 0xFF5AD16B};
      for (int i = 0; i < 3; i++) {
         float px = bx + bw * (0.25f + i * 0.25f) + (float) Math.sin(t * 0.6 + i) * 10;
         if (c.visual.locatorHeads) {
            var skin = net.minecraft.class_1068.method_4648(java.util.UUID.nameUUIDFromBytes(names[i].getBytes()));
            ctx.method_25294(Math.round(px) - 1, Math.round(by) - 4, Math.round(px) + 9, Math.round(by) + 6, colors[i]);
            net.minecraft.class_7532.method_44445(ctx, skin.comp_1626().comp_3627(), Math.round(px), Math.round(by) - 3, 8, true, false, -1);
            String l = (c.visual.locatorNames ? names[i] : "") + (c.visual.locatorDistance ? (c.visual.locatorNames ? " " : "") + dist[i] + "m" : "");
            if (!l.isEmpty()) Paint.textScaled(ctx, mc.field_1772, l, px + 4f - mc.field_1772.method_1727(l) * 0.3f, by + 8, 0.6f, 0xFFFFFFFF);
         } else {
            ctx.method_52707(net.minecraft.class_10799.field_56883, class_2960.method_60656("hud/locator_bar_dot/default_0"), Math.round(px), Math.round(by) - 2, 9, 9, colors[i]);
         }
      }
      caption(ctx, mc.field_1772, c.visual.locatorHeads ? "Faces on the locator bar" : "Vanilla dots", x, y, w, h);
   }

   private static final String[] SWATCH_NAMES = {"Sky", "Grass", "Leaves", "Water", "Sand", "Lava"};
   private static final int[] SWATCHES = {0xFF7BA4F2, 0xFF7CBD6B, 0xFF59AE30, 0xFF3F76E4, 0xFFDBD3A0, 0xFFE0661B};

   /** A row of labelled colour cards (real block textures, tinted) on the backdrop. */
   private static void cards(class_332 ctx, class_310 mc, float x, float y, float w, float h, String[] names, int[] top, int[] bottom) {
      int n = names.length;
      float gap = 4, cw = Math.min(46, (w - 12 - gap * (n - 1)) / n), total = n * cw + (n - 1) * gap;
      float cx = x + (w - total) / 2f, cy = y + (h - 12) / 2f - cw / 2f - 4;
      String[] texs = {"block/white_concrete", "block/grass_block_top", "block/oak_leaves", "block/water_still", "block/sand", "block/lava_still"};
      for (int i = 0; i < n; i++) {
         float bx = cx + i * (cw + gap);
         com.turtmod.ui.kit.PixelBox.round(ctx, bx - 2, cy - 2, cw + 4, cw * (bottom == null ? 1f : 1.6f) + 14, 4, 0xCC14171B);
         ctx.method_25293(net.minecraft.class_10799.field_56883, tex(texs[i % texs.length]), Math.round(bx), Math.round(cy), 0f, 0f, Math.round(cw), Math.round(cw * (bottom == null ? 1f : 0.8f)), 16, 16, 16, 16, top[i]);
         if (bottom != null)
            ctx.method_25293(net.minecraft.class_10799.field_56883, tex(texs[i % texs.length]), Math.round(bx), Math.round(cy + cw * 0.8f), 0f, 0f, Math.round(cw), Math.round(cw * 0.8f), 16, 16, 16, 16, bottom[i]);
         float ly = cy + cw * (bottom == null ? 1f : 1.6f) + 3;
         Paint.textScaled(ctx, mc.field_1772, names[i], bx + cw / 2f - mc.field_1772.method_1727(names[i]) * 0.3f, ly, 0.6f, TurtMenuScreen.TEXT);
      }
   }

   private static void colorFilter(class_332 ctx, class_310 mc, TurtModConfig c, float x, float y, float w, float h) {
      TurtModConfig.ColorFilter fl = c.visual.colorFilter == null ? TurtModConfig.ColorFilter.OFF : c.visual.colorFilter;
      shot(ctx, DAY, x, y, w, h, -1);
      ctx.method_44379((int) (x + w / 2), (int) y, (int) (x + w), (int) (y + h));
      shot(ctx, DAY, x, y, w, h, filter(0xFFFFFFFF, fl) | 0xFF000000);   // warm / cool / bright tint the picture
      float grey = switch (fl) {
         case GRAYSCALE -> 0.85f;
         case MUTED -> 0.4f;
         default -> 0f;
      };
      if (grey > 0) ctx.method_25294((int) x, (int) y, (int) (x + w), (int) (y + h), (Math.round(grey * 150) << 24) | 0x808080);
      ctx.method_44380();
      ctx.method_25294((int) (x + w / 2), (int) y, (int) (x + w / 2) + 1, (int) (y + h), 0xCCFFFFFF);
      caption(ctx, mc.field_1772, "Off  |  " + fl.name().toLowerCase(java.util.Locale.ROOT), x, y, w, h);
   }

   private static int filter(int argb, TurtModConfig.ColorFilter fl) {
      float r = (argb >> 16 & 255) / 255f, g = (argb >> 8 & 255) / 255f, b = (argb & 255) / 255f;
      float sat = 1, con = 1, bri = 1, tr = 1, tb = 1;
      switch (fl) {
         case VIVID -> { sat = 1.45f; con = 1.08f; }
         case MUTED -> sat = 0.6f;
         case GRAYSCALE -> sat = 0f;
         case WARM -> { tr = 1.1f; tb = 0.88f; }
         case COOL -> { tr = 0.9f; tb = 1.12f; }
         case CONTRAST -> con = 1.3f;
         case BRIGHT -> bri = 1.2f;
         default -> {
         }
      }
      float l = r * 0.299f + g * 0.587f + b * 0.114f;
      r = ((l + (r - l) * sat) - 0.5f) * con + 0.5f;
      g = ((l + (g - l) * sat) - 0.5f) * con + 0.5f;
      b = ((l + (b - l) * sat) - 0.5f) * con + 0.5f;
      int R = Math.round(Math.max(0, Math.min(1, r * tr * bri)) * 255), G = Math.round(Math.max(0, Math.min(1, g * bri)) * 255), B = Math.round(Math.max(0, Math.min(1, b * tb * bri)) * 255);
      return (argb & 0xFF000000) | R << 16 | G << 8 | B;
   }

   private static void worldColors(class_332 ctx, class_310 mc, TurtModConfig c, float x, float y, float w, float h) {
      TurtModConfig.Visual v = c.visual;
      backdrop(ctx, x, y, w, h);
      String[] names = {"Sky", "Grass", "Leaves", "Water", "Clouds", "Lava"};
      int[] cols = {
         v.worldSkyOn ? tint(v.worldSkyColor) : SWATCHES[0],
         v.worldGrassOn ? tint(v.worldGrassColor) : SWATCHES[1],
         v.worldPlantsOn ? tint(v.worldPlantsColor) : SWATCHES[2],
         v.worldWaterOn ? tint(v.worldWaterColor) : SWATCHES[3],
         v.worldCloudOn ? tint(v.worldCloudColor) : 0xFFFFFFFF,
         v.worldLavaOn ? tint(v.worldLavaColor) : 0xFFFFFFFF};
      cards(ctx, mc, x, y, w, h, names, cols, null);
      caption(ctx, mc.field_1772, v.worldColorsEnabled ? "Your world colours" : "Off: these show once it's on", x, y, w, h);
   }
}
