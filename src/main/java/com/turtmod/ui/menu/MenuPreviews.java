package com.turtmod.ui.menu;

import com.turtmod.config.TurtModConfig;
import com.turtmod.config.TurtModConfigScreenFactory.ModuleKind;
import com.turtmod.hud.HudPreview;
import com.turtmod.ui.TurtModuleIcons;
import java.util.Locale;
import net.minecraft.class_10017;
import net.minecraft.class_10042;
import net.minecraft.class_1799;
import net.minecraft.class_310;
import net.minecraft.class_327;
import net.minecraft.class_332;
import net.minecraft.class_897;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Live previews for module settings pages. Each preview ACTS OUT what the module does, on a loop, using the
 * player's current settings, so a change is visible the moment it is made.
 */
public final class MenuPreviews {
   private static final net.minecraft.class_2960 SHIELD_TEX = net.minecraft.class_2960.method_60656("textures/entity/shield_base_nopattern.png");

   private MenuPreviews() {
   }

   /** Modules whose effect is in the world: in a world the menu slides aside and the real game is the preview. */
   private static final java.util.Set<ModuleKind> LIVE = java.util.EnumSet.of(ModuleKind.FULLBRIGHT, ModuleKind.LOW_SHIELD,
      ModuleKind.HELD_ITEM, ModuleKind.ITEM_SCALE, ModuleKind.SMALL_TOTEM, ModuleKind.HEALTH_INDICATOR, ModuleKind.OWN_NAMETAG,
      ModuleKind.FISHING_LINE, ModuleKind.MOUNTS, ModuleKind.CUSTOM_HITBOXES, ModuleKind.HIT_COLOR, ModuleKind.BLOCK_OUTLINE,
      ModuleKind.TNT_TIMER, ModuleKind.WORLD_COLORS, ModuleKind.COLOR_FILTER, ModuleKind.LOW_FIRE, ModuleKind.CROSSHAIR,
      ModuleKind.XP_ORBS, ModuleKind.OVERLAYS, ModuleKind.LOCATOR_BAR);
   /** World-only effects with no honest main-menu render: a real world picture + "needs a world" instead of a drawing. */
   private static final java.util.Set<ModuleKind> NEEDS_WORLD = java.util.EnumSet.of(ModuleKind.SMALL_TOTEM, ModuleKind.HEALTH_INDICATOR,
      ModuleKind.OWN_NAMETAG, ModuleKind.FISHING_LINE, ModuleKind.MOUNTS, ModuleKind.OVERLAYS, ModuleKind.LOCATOR_BAR,
      ModuleKind.HELD_ITEM, ModuleKind.COLOR_FILTER, ModuleKind.WORLD_COLORS, ModuleKind.XP_ORBS);

   public static boolean liveKind(ModuleKind k) {
      return false;   // round 12 redo: previews always live INSIDE the box (user: no world-behind-the-menu mode)
   }

   private static final java.util.Set<ModuleKind> FAILED = java.util.EnumSet.noneOf(ModuleKind.class);

   public static boolean has(ModuleKind kind) {
      if (ClipPreviews.has(kind) || RealPreviews.has(kind) || ScenePreviews.has(kind)) return true;
      return switch (kind) {
         case FULLBRIGHT, CUSTOM_HITBOXES, HIT_COLOR, LOW_SHIELD, BLOCK_OUTLINE, TNT_TIMER, KEYSTROKES, CPS_COUNTER, FPS_PING,
            ARMOR_HUD, POTION_HUD, COORDINATES_HUD, REACH, SPRINT_HUD, INVENTORY_HUD, MENU_BACKGROUND,
            ITEM_SCALE, ZOOM, LOW_FIRE, CLEAN_F3, MODULE_TOASTS, HEALTH_INDICATOR,
            CROSSHAIR, WORLD_COLORS, XP_ORBS, SMALL_TOTEM, SHULKER_TOOLTIPS, TITLES, HUD_TWEAKS, SATURATION, TOTEM_POPS, BOW_BOOST, MEDIA_PLAYER, COMBAT_INFO, COOLDOWNS, TRUE_HEALTH, THEME_SETTINGS -> true;
         default -> false;
      };
   }

   public static void render(class_332 ctx, class_310 mc, TurtModConfig cfg, MenuModules.Module m,
                             float x, float y, float w, float h, float t, int mx, int my) {
      if (cfg == null || mc == null) return;
      ctx.method_44379((int) x, (int) y, (int) (x + w), (int) (y + h));
      try {
         if (ClipPreviews.has(m.kind())) {   // recorded clips for things a still picture can't show
            ClipPreviews.render(ctx, m.kind(), x, y, w, h, t);
            return;
         }
         if (ScenePreviews.has(m.kind())) {   // real models / textures inside the box, main menu and world alike
            ScenePreviews.render(ctx, mc, cfg, m.kind(), x, y, w, h, t);
            return;
         }
         if (RealPreviews.has(m.kind())) {   // round 12: drawn by the real renderers
            RealPreviews.render(ctx, mc, cfg, m.kind(), x, y, w, h, t);
            return;
         }
         switch (m.kind()) {
            case FULLBRIGHT -> fullbright(ctx, mc, cfg, x, y, w, h, t);
            case CUSTOM_HITBOXES -> hitboxes(ctx, mc, cfg, x, y, w, h, t);
            case HIT_COLOR -> hitColor(ctx, mc, cfg, x, y, w, h, t);
            case LOW_SHIELD -> shield(ctx, mc, cfg, x, y, w, h, t);
            case BLOCK_OUTLINE -> outline(ctx, mc, cfg, x, y, w, h, t);
            case TNT_TIMER -> tnt(ctx, mc, cfg, x, y, w, h, t);
            case MENU_BACKGROUND -> menuBackground(ctx, mc, x, y, w, h);
            case ITEM_SCALE -> itemScale(ctx, mc, cfg, x, y, w, h, t);
            case ZOOM -> zoom(ctx, mc, cfg, x, y, w, h, t);
            case LOW_FIRE -> lowFire(ctx, mc, cfg, x, y, w, h, t);
            case CLEAN_F3 -> cleanF3(ctx, mc, cfg, x, y, w, h);
            case MODULE_TOASTS -> toasts(ctx, mc, x, y, w, h, t);
            case THEME_SETTINGS -> theme(ctx, mc, cfg, x, y, w, h, t);
            case CROSSHAIR -> MorePreviews.crosshair(ctx, mc, cfg, x, y, w, h, t);
            case HUD_TWEAKS -> MorePreviews.hudTweaks(ctx, mc, cfg, x, y, w, h, t);
            case KEYSTROKES, CPS_COUNTER, FPS_PING, ARMOR_HUD, POTION_HUD, COORDINATES_HUD, REACH, SPRINT_HUD, INVENTORY_HUD, BOW_BOOST, MEDIA_PLAYER, COMBAT_INFO, COOLDOWNS, TRUE_HEALTH -> {
               HudPreview.render(ctx, mc, cfg, m.kind(), (int) x, (int) y, (int) w, (int) h);
            }
            default -> {
            }
         }
      } catch (RuntimeException e) {
         // a preview must never break the menu (logged once per module so a broken one can be found)
         if (FAILED.add(m.kind())) com.turtmod.utils.TurtLogger.info("preview " + m.kind() + " failed: " + e + " @ " + (e.getStackTrace().length > 0 ? e.getStackTrace()[0] : "?"));
      } finally {
         ctx.method_44380();
      }
   }

   /** The real background picture with a tiny title-screen mock on top (title + three buttons). */
   private static void menuBackground(class_332 ctx, class_310 mc, float x, float y, float w, float h) {
      String info = com.turtmod.ui.MenuBackground.renderPreview(ctx, (int) x, (int) y, (int) w, (int) h);
      boolean hasImage = info != null && (info.contains("/") || info.startsWith("Built-in"));
      if (hasImage) {
         class_327 f = mc.field_1772;
         String title = "MINECRAFT";
         Paint.textScaled(ctx, f, title, x + w / 2f - f.method_1727(title) * 0.9f / 2f, y + 16, 0.9f, 0xFFFFFFFF);
         float bw = Math.min(90, w * 0.4f);
         for (int i = 0; i < 3; i++) {
            com.turtmod.ui.kit.PixelBox.round(ctx, x + w / 2f - bw / 2f, y + 34 + i * 13, bw, 10, 2, 0x8C0B0E12);
         }
      }
      ctx.method_25294((int) x, (int) (y + h - 14), (int) (x + w), (int) (y + h), 0x99000000);
      caption(ctx, mc.field_1772, info == null ? "" : info, x, y, w, h);
   }

   private static void caption(class_332 ctx, class_327 f, String s, float x, float y, float w, float h) {
      String up = s.toUpperCase(Locale.ROOT);
      float sc = 0.7f;
      Paint.textScaled(ctx, f, up, x + w / 2f - f.method_1727(up) * sc / 2f, y + h - 10, sc, TurtMenuScreen.MUTED);
   }

   private static float smooth(float k) {
      k = Math.max(0f, Math.min(1f, k));
      return k * k * (3f - 2f * k);
   }

   // ---------------------------------------------------------------- Fullbright: a cave strip lighting up
   private static final net.minecraft.class_2960[] CAVE_TEX = {
      net.minecraft.class_2960.method_60656("textures/block/stone.png"),
      net.minecraft.class_2960.method_60656("textures/block/andesite.png"),
      net.minecraft.class_2960.method_60656("textures/block/coal_ore.png"),
      net.minecraft.class_2960.method_60656("textures/block/iron_ore.png"),
      net.minecraft.class_2960.method_60656("textures/block/deepslate.png"),
      net.minecraft.class_2960.method_60656("textures/block/gravel.png"),
   };
   private static final net.minecraft.class_2960 TORCH_TEX = net.minecraft.class_2960.method_60656("textures/block/torch.png");

   /** Vanilla lightmap curve for a light level 0..15 (lightmap.fsh get_brightness). */
   private static float lightCurve(float level) {
      float f = level / 15f;
      return f / (4f - 3f * f);
   }

   /** Vanilla gamma: mix(color, 1-(1-c)^4, brightness). */
   private static float applyGamma(float c, float brightness) {
      float n = 1f - c;
      float ng = 1f - n * n * n * n;
      return Math.max(0f, Math.min(1f, c + (ng - c) * brightness));
   }

   // ---------------------------------------------------------------- Fullbright: a real cave wall, vanilla lighting math
   private static void fullbright(class_332 ctx, class_310 mc, TurtModConfig cfg, float x, float y, float w, float h, float t) {
      needsWorld(ctx, mc, x, y, w, h);
      caption(ctx, mc.field_1772, !cfg.visual.fullbright.enabled ? "Off" : "On · " + cfg.visual.fullbrightPercent + "%", x, y, w, h);
   }

   /** In a world: the panel has slid aside, the real game behind it is the preview. */
   private static void liveNote(class_332 ctx, class_310 mc, float x, float y, float w, float h) {
      net.minecraft.class_327 f = mc.field_1772;
      String a = "Live preview: the world behind this menu";
      String b = "Changes apply to the real world at once";
      Paint.textScaled(ctx, f, Paint.fit(f, a, (w - 16) / 0.85f, 1f), x + 8, y + h / 2f - 12, 0.85f, TurtMenuScreen.TEXT);
      Paint.textScaled(ctx, f, Paint.fit(f, b, (w - 16) / 0.75f, 1f), x + 8, y + h / 2f + 2, 0.75f, TurtMenuScreen.MUTED);
   }

   /** Main menu, world-only effect: one of your real world pictures, never a drawn scene. */
   private static void needsWorld(class_332 ctx, class_310 mc, float x, float y, float w, float h) {
      net.minecraft.class_327 f = mc.field_1772;
      net.minecraft.class_2960 pic = null;
      for (com.turtmod.utils.PlayData.Recent r : com.turtmod.utils.PlayData.recent()) {
         if (!r.isWorld()) continue;
         pic = com.turtmod.ui.shell.ShellImages.worldIcon(r.id);
         if (pic != null) break;
      }
      if (pic != null) {
         com.turtmod.ui.shell.ShellImages.drawCover(ctx, pic, x, y, w, h, -1);
         com.turtmod.ui.kit.PixelBox.round(ctx, x + 6, y + h - 17, f.method_1727("Live preview needs a world") * 0.7f + 10, 11, 4, 0xCC14171B);   // bottom-left: the "Off in game" badge sits top-left
         Paint.textScaled(ctx, f, "Live preview needs a world", x + 11, y + h - 14.5f, 0.7f, TurtMenuScreen.TEXT);
      } else {
         String a = "Live preview needs a world";
         Paint.textScaled(ctx, f, a, x + w / 2f - f.method_1727(a) * 0.8f / 2f, y + h / 2f - 4, 0.8f, TurtMenuScreen.MUTED);
      }
   }

   // ---------------------------------------------------------------- Hitboxes: real player model inside its box
   private static void hitboxes(class_332 ctx, class_310 mc, TurtModConfig cfg, float x, float y, float w, float h, float t) {
      int phase = (int) (t / 1.6f) % 3;
      int color = cfg.hud.hitboxColor;
      String key = com.turtmod.config.GradientKeys.HITBOX;
      String cap = "Normal";
      if (phase == 1 && cfg.hud.hitboxChangeTargetColor) {
         color = cfg.hud.hitboxTargetColor;
         key = com.turtmod.config.GradientKeys.HITBOX_TARGET;
         cap = "Looking at it";
      } else if (phase == 2 && cfg.hud.hitboxHurtColorEnabled) {
         color = cfg.hud.hitboxHurtColor;
         key = com.turtmod.config.GradientKeys.HITBOX_HURT;
         cap = "Taking damage";
      }
      TurtModConfig.GradientDef g = cfg.gradients.get(key);
      boolean grad = g != null && g.isGradient();
      float scale = (h - 16) / 2.05f;                       // pixels per block
      float cx = x + w / 2f, feetY = y + 6 + 1.9f * scale;
      float spin = (t * 40f) % 360f;
      double yaw = Math.toRadians(spin);
      float eyeY = feetY - 1.62f * scale;
      float look = cfg.hud.hitboxLookLength / 20f * 1.4f;   // 20 = vanilla length
      float lookX = (float) Math.sin(yaw) * look * scale;
      boolean facingViewer = Math.cos(yaw) > 0;
      if (!facingViewer && look > 0) Paint.line(ctx, cx, eyeY, cx + lookX, eyeY, 1.5f, 0xFF56B6FF);
      if (!cfg.hud.hitboxPlayers) {
         drawPlayer(ctx, mc, cx, feetY, scale, 180f + spin, false);
         caption(ctx, mc.field_1772, "Players off", x, y, w, h);
         return;
      }
      float hw = 0.3f * scale, top = feetY - 1.8f * scale;
      // fill (drawn under the model, like the in-game box faces)
      int fa = Math.max(0, Math.min(255, cfg.hud.hitboxFillAlpha));
      if (fa > 0) {
         if (grad) ctx.method_25296((int) (cx - hw), (int) top, (int) (cx + hw), (int) feetY, (fa << 24) | (g.colorAt(1f) & 0xFFFFFF), (fa << 24) | (g.colorAt(0f) & 0xFFFFFF));
         else ctx.method_25294((int) (cx - hw), (int) top, (int) (cx + hw), (int) feetY, (fa << 24) | (color & 0xFFFFFF));
      }
      drawPlayer(ctx, mc, cx, feetY, scale, 180f + spin, false);
      if (facingViewer && look > 0) Paint.line(ctx, cx, eyeY, cx + lookX, eyeY, 1.5f, 0xFF56B6FF);
      // outline: line width from the setting, gradient bottom -> top when the colour is a gradient
      float lw = Math.max(0.6f, cfg.hud.hitboxLineWidth / 20f);
      int cTop = grad ? 0xFF000000 | (g.colorAt(1f) & 0xFFFFFF) : color | 0xFF000000;
      int cBot = grad ? 0xFF000000 | (g.colorAt(0f) & 0xFFFFFF) : color | 0xFF000000;
      Paint.line(ctx, cx - hw, top, cx + hw, top, lw, cTop);
      Paint.line(ctx, cx - hw, feetY, cx + hw, feetY, lw, cBot);
      int steps = grad ? 12 : 1;
      for (int i = 0; i < steps; i++) {   // vertical edges in segments so the gradient shows
         float a0 = i / (float) steps, a1 = (i + 1) / (float) steps;
         int col = grad ? 0xFF000000 | (g.colorAt(1f - (a0 + a1) / 2f) & 0xFFFFFF) : cTop;
         float y0 = top + (feetY - top) * a0, y1 = top + (feetY - top) * a1;
         Paint.line(ctx, cx - hw, y0, cx - hw, y1, lw, col);
         Paint.line(ctx, cx + hw, y0, cx + hw, y1, lw, col);
      }
      if (cfg.hud.hitboxEyeLine) Paint.line(ctx, cx - hw, eyeY, cx + hw, eyeY, 1f, Paint.alpha(0xFFE5574D, 0.9f));
      caption(ctx, mc.field_1772, cap + (grad ? " (gradient)" : ""), x, y, w, h);
   }

   private static void hitColor(class_332 ctx, class_310 mc, TurtModConfig cfg, float x, float y, float w, float h, float t) {
      float scale = (h - 16) / 2.05f;
      float cx = x + w / 2f, feetY = y + 6 + 1.9f * scale;
      boolean hurt = (t % 1.3f) < 0.45f;
      drawPlayer(ctx, mc, cx, feetY, scale, 200f, hurt);
      caption(ctx, mc.field_1772, hurt ? "Hit!" : "Normal", x, y, w, h);
   }

   /** Draws the local player (real skin + armor) facing {@code bodyYaw}, feet at (cx, feetY). */
   @SuppressWarnings({"rawtypes", "unchecked"})
   static void drawPlayer(class_332 ctx, class_310 mc, float cx, float feetY, float scale, float bodyYaw, boolean hurt) {
      drawPlayer(ctx, mc, cx, feetY, scale, bodyYaw, 0f, 0f, hurt);
   }

   /** Same, with the head turned (yaw relative to the body) and tilted (pitch), e.g. to look at the mouse. */
   public static void drawPlayer(class_332 ctx, class_310 mc, float cx, float feetY, float scale, float bodyYaw, float headYaw, float pitch, boolean hurt) {
      drawPlayer(ctx, mc, cx, feetY, scale, bodyYaw, headYaw, pitch, hurt, null, null, null);
   }

   /** Light of a block at {@code level} (0-15) with vanilla's gamma curve, lifted by Fullbright when it is on. */
   static float lightAt(int level, float boost, boolean fullbright) {
      float base = level / 15f;
      base = base / (4f - 3f * base);   // vanilla light curve shape
      float g = Math.min(1f, Math.max(0f, fullbright ? 1f : boost));
      float lifted = 1f - (float) Math.pow(1f - base, 4);
      float b = base * (1f - g) + lifted * g;
      if (fullbright) b = b + (1f - b) * Math.min(1f, boost / 10f);
      return Math.max(0.04f, Math.min(1f, b));
   }

   /** The real player model (vanilla GUI entity renderer) holding real item models, with an optional real nametag. */
   public static void drawPlayer(class_332 ctx, class_310 mc, float cx, float feetY, float scale, float bodyYaw, float headYaw, float pitch, boolean hurt,
                                 class_1799 main, class_1799 off, net.minecraft.class_2561 label) {
      class_10017 state;
      if (mc.field_1724 != null) {
         // in a world: the real player (skin, armor, held items)
         class_897 renderer = mc.method_1561().method_3953(mc.field_1724);
         state = (class_10017) renderer.method_62425(mc.field_1724, 1.0F);
      } else {
         // title screen: build a player state from the logged-in account's skin
         net.minecraft.class_10055 ps = new net.minecraft.class_10055();
         ps.field_53520 = accountSkin(mc);
         ps.field_53329 = 0.6F;
         ps.field_53330 = 1.8F;
         state = ps;
      }
      state.field_61823.clear();        // no shadow
      state.field_61821 = 0;            // no outline
      state.field_61820 = 15728880;     // full bright
      state.field_53337 = label;        // nametag text (null = none)
      state.field_53338 = label == null ? null : new net.minecraft.class_243(0.0, state.field_53330 + 0.5, 0.0);
      if ((main != null || off != null) && state instanceof net.minecraft.class_10426 armed) {
         var items = mc.method_65386();
         armed.field_55303 = net.minecraft.class_1306.field_6183;
         items.method_65598(armed.field_55305, main == null ? class_1799.field_8037 : main, net.minecraft.class_811.field_4320, null, null, 0);
         items.method_65598(armed.field_55307, off == null ? class_1799.field_8037 : off, net.minecraft.class_811.field_4323, null, null, 0);
      }
      if (state instanceof class_10042 living) {
         living.field_53453 = 1.0F;      // model scale
         living.field_53454 = 1.0F;
         living.field_53446 = bodyYaw;
         living.field_53447 = headYaw;   // head yaw is relative to the body
         living.field_53448 = pitch;
         living.field_53460 = hurt;      // hurt flag -> the (TurtMod-recolored) damage overlay
      }
      float hh = 2.0f * scale;
      int x1 = Math.round(cx - scale * 1.4f), x2 = Math.round(cx + scale * 1.4f);
      int y1 = Math.round(feetY - hh), y2 = Math.round(feetY);
      Vector3f pos = new Vector3f(0.0F, 1.0F + 0.0625F, 0.0F);
      Quaternionf rot = new Quaternionf().rotateZ((float) Math.PI);
      com.turtmod.ui.menu.Paint.entity(ctx, state, scale, pos, rot, null, x1, y1, x2, y2);
      if (label != null) {   // the GUI entity renderer skips nametags: draw it above the head like the game does
         TurtModConfig c = com.turtmod.TurtModClient.getConfig();
         float k = c == null ? 1f : Math.max(0.4f, c.visual.nametagSizePercent / 100f);
         float lift = c == null ? 0f : c.visual.nametagHeight * scale * 0.1f;
         int bga = c == null || c.visual.nametagBackgroundPercent < 0 ? 0x40 : Math.round(c.visual.nametagBackgroundPercent * 2.55f);
         net.minecraft.class_327 f = mc.field_1772;
         float tw = f.method_27525(label) * k;
         float ty = feetY - scale * 2.05f - 9 * k - lift;
         ctx.method_51448().pushMatrix();
         ctx.method_51448().translate(cx - tw / 2f, ty);
         ctx.method_51448().scale(k, k);
         if (bga > 0) ctx.method_25294(-1, -1, f.method_27525(label) + 1, 9, bga << 24);
         ctx.method_51439(f, label, 0, 0, 0xFFFFFFFF, false);
         ctx.method_51448().popMatrix();
      }
   }

   // ---------------------------------------------------------------- Shield: cycles through its states
   private static void shield(class_332 ctx, class_310 mc, TurtModConfig cfg, float x, float y, float w, float h, float t) {
      // the real shield item model (vanilla item renderer + TurtMod's shield mixins), big and slowly bobbing
      float k = Math.max(2f, Math.min(6f, (h - 20) / 16f));
      ctx.method_51448().pushMatrix();
      ctx.method_51448().translate(x + w / 2f, y + (h - 12) / 2f + (float) Math.sin(t * 1.2f) * 2f);
      ctx.method_51448().scale(k, k);
      ctx.method_51427(stackOf("minecraft:shield"), -8, -8);
      ctx.method_51448().popMatrix();
      caption(ctx, mc.field_1772, "Shield colours show in a world", x, y, w, h);
   }

   // ---------------------------------------------------------------- Block outline: a grass block with the outline
   private static void outline(class_332 ctx, class_310 mc, TurtModConfig cfg, float x, float y, float w, float h, float t) {
      float s = (h - 18) / 16f;
      float bx = x + w / 2f - 8 * s, by = y + 4;
      class_1799 grass = TurtModuleIcons.forModule("Gamemode Switcher");
      ctx.method_51448().pushMatrix();
      ctx.method_51448().translate(bx, by);
      ctx.method_51448().scale(s, s);
      ctx.method_51427(grass, 0, 0);
      ctx.method_51448().popMatrix();
      int rgb;
      if (cfg.visual.blockOutlineRainbow) {
         float speed = Math.max(0.1f, cfg.visual.blockOutlineRainbowSpeed);
         rgb = java.awt.Color.HSBtoRGB((t * speed * 0.03f) % 1f, 0.8f, 1f) & 0xFFFFFF;
      } else {
         rgb = cfg.visual.blockOutlineColor & 0xFFFFFF;
      }
      int col = (Math.max(40, cfg.visual.blockOutlineAlpha) << 24) | rgb;
      float lw = Math.max(1f, Math.min(4f, cfg.visual.blockOutlineWidth * 0.6f));
      // GUI item cube silhouette (16x16 item space)
      float[][] p = {{8, 0.6f}, {15.4f, 4.3f}, {15.4f, 12.2f}, {8, 15.9f}, {0.6f, 12.2f}, {0.6f, 4.3f}, {8, 8}};
      int[][] edges = {{0, 1}, {1, 2}, {2, 3}, {3, 4}, {4, 5}, {5, 0}, {6, 1}, {6, 3}, {6, 5}};
      TurtModConfig.GradientDef og = cfg.visual.blockOutlineRainbow ? null : cfg.gradients.get(com.turtmod.config.GradientKeys.BLOCK_OUTLINE);
      boolean grad = og != null && og.isGradient();
      // fill faces (top, left, right), filled with thin scan lines in the fill colour / gradient
      if (cfg.visual.blockOutlineFill) {
         TurtModConfig.GradientDef fg = cfg.visual.blockOutlineRainbow ? null
            : cfg.gradients.get(cfg.visual.blockOutlineFillOwnColor ? com.turtmod.config.GradientKeys.BLOCK_OUTLINE_FILL : com.turtmod.config.GradientKeys.BLOCK_OUTLINE);
         int frgb = cfg.visual.blockOutlineRainbow ? rgb : (cfg.visual.blockOutlineFillOwnColor ? cfg.visual.blockOutlineFillColor : cfg.visual.blockOutlineColor) & 0xFFFFFF;
         int fa = Math.max(0, Math.min(255, cfg.visual.blockOutlineFillAlpha));
         int[][] faces = {{5, 0, 1, 6}, {5, 6, 3, 4}, {6, 1, 2, 3}};
         for (int[] fc : faces) {
            for (int i = 0; i <= 24; i++) {
               float k = i / 24f;
               float ax = p[fc[0]][0] + (p[fc[3]][0] - p[fc[0]][0]) * k, ay = p[fc[0]][1] + (p[fc[3]][1] - p[fc[0]][1]) * k;
               float bx2 = p[fc[1]][0] + (p[fc[2]][0] - p[fc[1]][0]) * k, by2 = p[fc[1]][1] + (p[fc[2]][1] - p[fc[1]][1]) * k;
               int fcol = fg != null && fg.isGradient() ? (fa << 24) | (fg.colorAt(1f - (ay + by2) / 32f) & 0xFFFFFF) : (fa << 24) | frgb;
               Paint.line(ctx, bx + ax * s, by + ay * s, bx + bx2 * s, by + by2 * s, Math.max(1f, s * 0.7f), fcol);
            }
         }
      }
      for (int[] e : edges) {
         if (!grad) {
            Paint.line(ctx, bx + p[e[0]][0] * s, by + p[e[0]][1] * s, bx + p[e[1]][0] * s, by + p[e[1]][1] * s, lw, col);
            continue;
         }
         for (int i = 0; i < 6; i++) {   // segments so the bottom -> top gradient shows on every edge
            float a0 = i / 6f, a1 = (i + 1) / 6f;
            float x0 = p[e[0]][0] + (p[e[1]][0] - p[e[0]][0]) * a0, y0 = p[e[0]][1] + (p[e[1]][1] - p[e[0]][1]) * a0;
            float x1 = p[e[0]][0] + (p[e[1]][0] - p[e[0]][0]) * a1, y1 = p[e[0]][1] + (p[e[1]][1] - p[e[0]][1]) * a1;
            int c = (col & 0xFF000000) | (og.colorAt(1f - (y0 + y1) / 32f) & 0xFFFFFF);
            Paint.line(ctx, bx + x0 * s, by + y0 * s, bx + x1 * s, by + y1 * s, lw, c);
         }
      }
      caption(ctx, mc.field_1772, "Looking at a block", x, y, w, h);
   }

   // ---------------------------------------------------------------- TNT timer: counting down above TNT
   private static void tnt(class_332 ctx, class_310 mc, TurtModConfig cfg, float x, float y, float w, float h, float t) {
      float s = (h - 30) / 16f;
      float bx = x + w / 2f - 8 * s, by = y + 20;
      class_1799 tnt = TurtModuleIcons.forModule("TNT Timer");
      ctx.method_51448().pushMatrix();
      ctx.method_51448().translate(bx, by);
      ctx.method_51448().scale(s, s);
      ctx.method_51427(tnt, 0, 0);
      ctx.method_51448().popMatrix();
      float secs = 4f - (t % 4.5f);
      if (secs < 0) secs = 0;
      int dec = Math.max(0, Math.min(2, cfg.visual.tntTimerDecimals));
      String txt = String.format(Locale.ROOT, "%." + dec + "fs", secs);
      int color = secs > 2f ? 0xFF55FF55 : (secs > 1f ? 0xFFFFDD55 : 0xFFFF5555);
      class_327 f = mc.field_1772;
      float tw = f.method_1727(txt);
      com.turtmod.ui.kit.PixelBox.round(ctx, x + w / 2f - tw / 2f - 4, y + 5, tw + 8, 12, 3, 0x66000000);
      Paint.text(ctx, f, txt, x + w / 2f - tw / 2f, y + 7, color);
   }

   // ================================================================ round 2 previews

   private static final net.minecraft.class_2960 FIRE_TEX = net.minecraft.class_2960.method_60656("textures/block/fire_0.png");
   private static final net.minecraft.class_2960 BRICKS_TEX = net.minecraft.class_2960.method_60656("textures/block/bricks.png");
   private static final net.minecraft.class_2960 PLANKS_TEX = net.minecraft.class_2960.method_60656("textures/block/oak_planks.png");
   private static final net.minecraft.class_2960 STONEBRICK_TEX = net.minecraft.class_2960.method_60656("textures/block/stone_bricks.png");

   private static void item(class_332 ctx, class_1799 stack, float cx, float cy, float scale) {
      if (stack == null || stack.method_7960()) return;
      ctx.method_51448().pushMatrix();
      ctx.method_51448().translate(cx, cy);
      ctx.method_51448().scale(scale, scale);
      ctx.method_51427(stack, -8, -8);
      ctx.method_51448().popMatrix();
   }

   private static class_1799 stackOf(String id) {
      net.minecraft.class_2960 rid = net.minecraft.class_2960.method_12829(id);
      if (rid == null) return class_1799.field_8037;
      return net.minecraft.class_7923.field_41178.method_10223(rid).map(r -> new class_1799(r.comp_349())).orElse(class_1799.field_8037);
   }

   // Item Scale: a thrown pearl flying across (with the real grow-in math) + a golden apple lying on the ground
   private static void itemScale(class_332 ctx, class_310 mc, TurtModConfig cfg, float x, float y, float w, float h, float t) {
      ctx.method_25296((int) x, (int) y, (int) (x + w), (int) (y + h), 0xFF3B6EA8, 0xFF9CC6EE);
      int cell = 16;
      for (float gy = y + h - cell - 12; gy < y + h; gy += cell) {   // ground all the way down
         for (float gx = x; gx < x + w; gx += cell) {
            ctx.method_25293(net.minecraft.class_10799.field_56883, CAVE_TEX[0], (int) gx, (int) gy, 0f, 0f, cell, cell, 16, 16, 16, 16, 0xFFFFFFFF);
         }
      }
      float cyc = 2.2f, k = (t % cyc) / cyc;
      float age = (t % cyc) * 20f;   // ticks since thrown
      float px = x + 14 + (w - 28) * k;
      float py = y + h * 0.6f - (float) Math.sin(k * Math.PI) * h * 0.45f;
      // your settings, even while the module is off (so you see the result before turning it on)
      float pearlTarget = cfg.visual.thrownItemScale.getOrDefault("ender_pearl", 1f);
      float grow = cfg.visual.itemScaleGrow ? Math.min(1f, age / Math.max(1, cfg.visual.itemScaleGrowTicks)) : 1f;
      grow = 1f - (1f - grow) * (1f - grow) * (1f - grow);
      float pearl = 1f + (pearlTarget - 1f) * grow;
      item(ctx, stackOf("minecraft:ender_pearl"), px, py, 0.9f * pearl);
      float apple = cfg.visual.droppedItemScale.getOrDefault("golden_apple", 1f);
      float bob = (float) Math.sin(t * 2.4f) * 1.5f;
      item(ctx, stackOf("minecraft:golden_apple"), x + w * 0.8f, y + h - 12 - cell - 8 * apple + bob, 0.9f * apple);
      ctx.method_25294((int) x, (int) (y + h - 14), (int) (x + w), (int) (y + h), 0x99000000);
      caption(ctx, mc.field_1772, "Pearl " + Math.round(pearl * 100) + "%  \u00b7  Gapple " + Math.round(apple * 100) + "%", x, y, w, h);
   }

   // Zoom: a real block wall zooming in and out with your animation style, speed and zoom level
   private static void zoom(class_332 ctx, class_310 mc, TurtModConfig cfg, float x, float y, float w, float h, float t) {
      float dur = Math.max(0.05f, cfg.visual.zoomTransitionMs / 1000f);
      float hold = 0.9f, cyc = 2 * hold + 2 * dur, tt = t % cyc;
      float p;
      if (tt < hold) p = 0f;
      else if (tt < hold + dur) p = (tt - hold) / dur;
      else if (tt < 2 * hold + dur) p = 1f;
      else p = 1f - (tt - 2 * hold - dur) / dur;
      float e = switch (cfg.visual.zoomTransition) {
         case LINEAR -> p;
         case SNAPPY -> 1f - (float) Math.pow(1f - p, 4);
         default -> 0.5f - 0.5f * (float) Math.cos(p * Math.PI);
      };
      float maxZoom = 1f + Math.max(1, Math.min(10, cfg.visual.zoomLevel)) * 0.35f;
      float zf = 1f + (maxZoom - 1f) * e;
      float cx = x + w / 2f, cy = y + (h - 14) / 2f;
      ctx.method_51448().pushMatrix();
      ctx.method_51448().translate(cx, cy);
      ctx.method_51448().scale(zf, zf);
      ctx.method_51448().translate(-cx, -cy);
      int cell = 16;
      for (float gy = y - cell * 2; gy < y + h + cell; gy += cell) {
         int row = Math.round((gy - y) / cell);
         for (float gx = x - cell * 2; gx < x + w + cell * 2; gx += cell) {
            net.minecraft.class_2960 tex = row < 1 ? PLANKS_TEX : (row < 3 ? BRICKS_TEX : STONEBRICK_TEX);
            ctx.method_25293(net.minecraft.class_10799.field_56883, tex, Math.round(gx), Math.round(gy), 0f, 0f, cell, cell, 16, 16, 16, 16, 0xFFFFFFFF);
         }
      }
      item(ctx, stackOf("minecraft:target"), cx, cy, 1f);
      ctx.method_51448().popMatrix();
      if (cfg.visual.zoomHideHud && e > 0.5f) {
         // hint that the HUD hides while zoomed
         Paint.textScaled(ctx, mc.field_1772, "HUD HIDDEN", x + 6, y + 5, 0.7f, 0xCCFFFFFF);
      }
      ctx.method_25294((int) x, (int) (y + h - 14), (int) (x + w), (int) (y + h), 0x99000000);
      caption(ctx, mc.field_1772, p <= 0f ? "Normal" : (p >= 1f ? "Zoomed  x" + String.format(Locale.ROOT, "%.1f", maxZoom) : cfg.visual.zoomTransition.name().toLowerCase(Locale.ROOT)), x, y, w, h);
   }

   // Low Fire: the real animated fire overlay, vanilla height vs yours (offset + opacity)
   private static void lowFire(class_332 ctx, class_310 mc, TurtModConfig cfg, float x, float y, float w, float h, float t) {
      int cell = 16;
      for (float gy = y; gy < y + h; gy += cell) {
         for (float gx = x; gx < x + w; gx += cell) {
            ctx.method_25293(net.minecraft.class_10799.field_56883, CAVE_TEX[0], (int) gx, (int) gy, 0f, 0f, cell, cell, 16, 16, 16, 16, 0xFF7A7A7A);
         }
      }
      boolean yours = ((int) (t / 2.2f)) % 2 == 1;
      float offset = yours ? cfg.visual.fireYOffset / 100f : 0f;            // fraction of the overlay height
      float alpha = yours ? Math.max(0, Math.min(100, cfg.visual.fireOpacity)) / 100f : 0.9f;
      int frame = (int) (t * 20f) % 32;
      float fh = h * 0.95f, fw = fh;                                         // each side is a square
      float fy = y + h - fh * 0.62f - offset * fh;                           // vanilla shows ~60% of it
      int col = ((int) (alpha * 255) << 24) | 0xFFFFFF;
      ctx.method_25293(net.minecraft.class_10799.field_56883, FIRE_TEX, Math.round(x + w * 0.5f - fw - 2), Math.round(fy), 0f, frame * 16f, Math.round(fw), Math.round(fh), 16, 16, 16, 512, col);
      ctx.method_25293(net.minecraft.class_10799.field_56883, FIRE_TEX, Math.round(x + w * 0.5f + 2), Math.round(fy), 0f, frame * 16f, Math.round(fw), Math.round(fh), 16, 16, 16, 512, col);
      ctx.method_25294((int) x, (int) (y + h - 14), (int) (x + w), (int) (y + h), 0x99000000);
      caption(ctx, mc.field_1772, yours ? "Your fire" : "Vanilla fire", x, y, w, h);
   }

   // Clean F3: your real F3 lines (or sample lines on the title screen) with your colors / background / shadow
   private static void cleanF3(class_332 ctx, class_310 mc, TurtModConfig cfg, float x, float y, float w, float h) {
      java.util.List<String[]> lines = null;
      try {
         lines = com.turtmod.hud.CleanF3Feature.buildLines(mc, cfg);
      } catch (RuntimeException ignored) {
      }
      if (lines == null || lines.isEmpty()) {
         lines = java.util.List.of(new String[]{"FPS", "144 | Ping: 24ms"}, new String[]{"XYZ", "12.34 / 64.00 / -8.10"},
            new String[]{"Facing", "North (-12.4 / 3.1)"}, new String[]{"Biome", "minecraft:plains"}, new String[]{"Light", "15 block, 15 sky"});
      }
      class_327 f = mc.field_1772;
      int labelColor = cfg.hud.cleanF3ThemeColors ? com.turtmod.hud.CustomThemeRenderer.getAccentColor(cfg) : cfg.hud.cleanF3LabelColor;
      int valueColor = cfg.hud.cleanF3ThemeColors ? com.turtmod.hud.CustomThemeRenderer.getTextColor(cfg) : cfg.hud.cleanF3ValueColor;
      int bg = (Math.max(0, Math.min(255, cfg.hud.cleanF3BackgroundAlpha)) << 24) | 0x505050;
      int yy = (int) y + 18;   // below the "Off in game" tag
      for (String[] line : lines) {
         if (yy > y + h - 12) break;
         String label = line[0] + ": ";
         int tx = (int) x + 8;
         if (cfg.hud.cleanF3ShowBackground) ctx.method_25294(tx - 1, yy - 1, tx + f.method_1727(label + line[1]) + 1, yy + 9, bg);
         ctx.method_51433(f, label, tx, yy, labelColor, cfg.hud.cleanF3Shadow);
         ctx.method_51433(f, line[1], tx + f.method_1727(label), yy, valueColor, cfg.hud.cleanF3Shadow);
         yy += 10;
      }
   }

   // Module notifications: the real toast look, sliding in and switching on / off
   /** Theme: three sample HUD boxes drawn by the real theme renderer, so every theme option shows live. */
   private static void theme(class_332 ctx, class_310 mc, TurtModConfig cfg, float x, float y, float w, float h, float t) {
      class_327 f = mc.field_1772;
      String[] lines = {"Fps 144", "Ping 32ms", "CPS 12 | 4"};
      int bx = Math.round(x + w / 2f - 34), by = Math.round(y + h / 2f - 30);
      for (int i = 0; i < lines.length; i++) {
         int yy = by + i * 20;
         com.turtmod.hud.CustomThemeRenderer.renderThemedBox(ctx, bx, yy, 68, 16, cfg);
         int col = i == 2 ? com.turtmod.hud.CustomThemeRenderer.getAccentColor(cfg) : com.turtmod.hud.CustomThemeRenderer.getTextColor(cfg);
         com.turtmod.hud.CustomThemeRenderer.drawHudLabelCentered(ctx, f, lines[i], bx, yy, 68, 16, col, cfg);
      }
   }

   private static void toasts(class_332 ctx, class_310 mc, float x, float y, float w, float h, float t) {
      class_327 f = mc.field_1772;
      float cyc = 2.4f, tt = t % cyc;
      boolean on = ((int) (t / cyc)) % 2 == 0;
      float in = Math.min(1f, tt / 0.25f), out = tt > cyc - 0.35f ? (cyc - tt) / 0.35f : 1f;
      float a = Math.max(0f, Math.min(in, out));
      String label = "Zoom";
      int tw = f.method_1727(label);
      float bw = 8 + 18 + tw + 12 + 24 + 8, bh = 22;
      float bx = x + w - 10 - bw + (1f - a) * (bw + 12), by = y + 10;
      com.turtmod.ui.kit.PixelBox.round(ctx, bx, by, bw, bh, 6, Paint.alpha(0xF0121519, a));
      com.turtmod.ui.kit.PixelBox.round(ctx, bx + 1, by + 1, 2, bh - 2, 1, Paint.alpha(on ? TurtMenuScreen.ACCENT : TurtMenuScreen.TRACK_OFF, a));
      if (a > 0.9f) {
         ctx.method_51448().pushMatrix();
         ctx.method_51448().translate(bx + 7, by + 5);
         ctx.method_51448().scale(0.75f, 0.75f);
         ctx.method_51427(stackOf("minecraft:spyglass"), 0, 0);
         ctx.method_51448().popMatrix();
      }
      Paint.text(ctx, f, label, bx + 26, by + 7, Paint.alpha(TurtMenuScreen.TEXT, a));
      float sp = Math.min(1f, tt / 0.25f), pos = on ? sp : 1f - sp;
      float px = bx + bw - 24 - 8, py = by + 5;
      com.turtmod.ui.kit.PixelBox.round(ctx, px, py, 24, 12, 6, Paint.alpha(Paint.mix(TurtMenuScreen.TRACK_OFF, TurtMenuScreen.ACCENT, pos), a));
      com.turtmod.ui.kit.PixelBox.round(ctx, px + 1 + 12 * pos, py + 1, 10, 10, 5, Paint.alpha(0xFFFFFFFF, a));
      caption(ctx, f, on ? "Turned on" : "Turned off", x, y, w, h);
   }

   private static java.util.function.Supplier<net.minecraft.class_8685> skinSupplier;

   /** The logged-in account's skin (falls back to the default skin until it has downloaded). */
   private static net.minecraft.class_8685 accountSkin(class_310 mc) {
      try {
         if (skinSupplier == null) {
            skinSupplier = mc.method_1582().method_73544(mc.method_53462(), true);
         }
         net.minecraft.class_8685 s = skinSupplier.get();
         if (s != null) return s;
      } catch (RuntimeException ignored) {
      }
      return net.minecraft.class_1068.method_52854(mc.method_53462());
   }
}
