package com.turtmod.hud;

import com.turtmod.config.TurtModConfig;
import com.turtmod.config.TurtModConfigScreenFactory.ModuleKind;
import net.minecraft.class_310;
import net.minecraft.class_332;

/**
 * Live "preview box" renderer for a module's settings page. Draws the actual HUD for a {@link ModuleKind}
 * inside a box using the CURRENT config, so edits (scale / colour / style / …) update the preview instantly.
 *
 * <p>It reuses each feature's real draw code via a small {@code renderPreview(ctx, client, cfg, x, y)} entry
 * point that draws at an explicit spot (no saved position / on-screen clamp), and temporarily forces the
 * module on so its sizing + content are correct even while the toggle is off.
 */
public final class HudPreview {
   private HudPreview() {
   }

   /** Whether this module has a visual HUD we can preview in a box. */
   public static boolean has(ModuleKind kind) {
      return kind == ModuleKind.KEYSTROKES
         || kind == ModuleKind.CPS_COUNTER
         || kind == ModuleKind.FPS_PING
         || anchorFor(kind) != null;
   }

   /** Render the HUD for {@code kind} centred inside the box, clipped to it, using the live config. */
   public static void render(class_332 ctx, class_310 client, TurtModConfig cfg, ModuleKind kind,
                             int x, int y, int w, int h) {
      if (ctx == null || client == null || cfg == null || !has(kind)) {
         return;
      }
      ctx.method_44379(x, y, x + w, y + h); // clip to the preview box
      HudPanelsFeature.previewing = true;   // sample armor / effects / coords when there is nothing real to show
      try {
         switch (kind) {
            case KEYSTROKES -> {
               boolean prev = cfg.hud.keystrokesHud;
               cfg.hud.keystrokesHud = true; // force on so sizing + the key cluster are correct
               try {
                  int hw = KeystrokesFeature.getScaledWidth(cfg);
                  int hh = KeystrokesFeature.getScaledHeight(cfg);
                  KeystrokesFeature.renderPreview(ctx, client, cfg, x + Math.max(2, (w - hw) / 2), y + Math.max(2, (h - hh) / 2));
               } finally {
                  cfg.hud.keystrokesHud = prev;
               }
            }
            case CPS_COUNTER -> {
               int hw = CpsCounterFeature.getScaledWidth(cfg);
               int hh = CpsCounterFeature.getScaledHeight(cfg);
               CpsCounterFeature.renderPreview(ctx, client, cfg, x + Math.max(2, (w - hw) / 2), y + Math.max(2, (h - hh) / 2));
            }
            case FPS_PING -> {
               int hw = FpsPingOverlayFeature.getScaledWidth(cfg);
               int hh = FpsPingOverlayFeature.getScaledHeight(cfg);
               FpsPingOverlayFeature.renderPreview(ctx, client, cfg, x + Math.max(2, (w - hw) / 2), y + Math.max(2, (h - hh) / 2));
            }
            case TRUE_HEALTH -> {
               if (client.field_1724 != null) {
                  realHud(ctx, client, cfg, kind, x, y, w, h);
               } else {
                  float t = (System.currentTimeMillis() % 100000L) / 1000f;
                  int hw = com.turtmod.combat.HealthNumberFeature.sampleWidth(client, cfg);
                  int hh = com.turtmod.combat.HealthNumberFeature.getScaledHeight(cfg);
                  com.turtmod.combat.HealthNumberFeature.renderSample(ctx, client, cfg, x + Math.max(2, (w - hw) / 2), y + Math.max(2, (h - hh) / 2), t);
               }
            }
            default -> realHud(ctx, client, cfg, kind, x, y, w, h);
         }
      } finally {
         HudPanelsFeature.previewing = false;
         ctx.method_44380();
      }
   }

   /**
    * HUD editor on the title screen (no world): draws the sample of an element right where it sits, like in game.
    * Returns false when there is no sample for it (the editor then shows its name card).
    */
   public static boolean renderInPlace(class_332 ctx, class_310 client, TurtModConfig cfg, HudEditorFeature.Anchor a, int x, int y, int w, int h) {
      ModuleKind kind = switch (a) {
         case ARMOR -> ModuleKind.ARMOR_HUD;
         case POTION -> ModuleKind.POTION_HUD;
         case COORDINATES -> ModuleKind.COORDINATES_HUD;
         case REACH -> ModuleKind.REACH;
         case SPRINT -> ModuleKind.SPRINT_HUD;
         case INVENTORY -> ModuleKind.INVENTORY_HUD;
         case BOW_BOOST -> ModuleKind.BOW_BOOST;
         case MEDIA_PLAYER -> ModuleKind.MEDIA_PLAYER;
         case COMBAT_INFO -> ModuleKind.COMBAT_INFO;
         case COOLDOWNS -> ModuleKind.COOLDOWNS;
         default -> null;
      };
      HudPanelsFeature.previewing = true;
      try {
         if (kind != null) {   // the real HUD code at its real spot (scale 1, no move)
            ctx.method_51448().pushMatrix();
            try {
               float s = 1f;
               int ex = HudEditorFeature.getX(a, client, cfg), ey = HudEditorFeature.getY(a, client, cfg);
               ctx.method_51448().translate(x - ex * s, y - ey * s);
               drawReal(ctx, client, cfg, kind);
            } finally {
               ctx.method_51448().popMatrix();
            }
            return true;
         }
         switch (a) {
            case HEALTH -> {
               float t = (System.currentTimeMillis() % 100000L) / 1000f;
               com.turtmod.combat.HealthNumberFeature.renderSample(ctx, client, cfg, x, y, t);
               return true;
            }
            case ITEM_COUNTER -> { ItemCounterFeature.renderPreview(ctx, client, cfg, x, y, w, h); return true; }
            case POTION_COUNTER -> { PotionCounterFeature.renderPreview(ctx, client, cfg, x, y, w, h); return true; }
            case ELYTRA -> { ElytraPitchFeature.renderPreview(ctx, client, cfg, x, y, w, h, (System.currentTimeMillis() % 100000L) / 1000f); return true; }
            default -> {
               return false;
            }
         }
      } finally {
         HudPanelsFeature.previewing = false;
      }
   }

   /** The module's real HUD, forced on for the moment (same switch as the menu preview). */
   private static void drawReal(class_332 ctx, class_310 client, TurtModConfig cfg, ModuleKind kind) {
      boolean[] saved = {cfg.hud.movableArmorHud, cfg.hud.movablePotionHud, cfg.hud.coordinatesHud, cfg.hud.reachDisplay,
         cfg.hud.toggleSprintHud, cfg.hud.inventoryHudEnabled, cfg.hud.bowBoostTrainer, cfg.hud.mediaPlayer, cfg.hud.combatInfo, cfg.hud.cooldownsHud};
      try {
         switch (kind) {
            case ARMOR_HUD -> { cfg.hud.movableArmorHud = true; HudPanelsFeature.renderArmorHud(ctx, client, cfg); }
            case POTION_HUD -> { cfg.hud.movablePotionHud = true; HudPanelsFeature.renderPotionHud(ctx, client, cfg); }
            case COORDINATES_HUD -> { cfg.hud.coordinatesHud = true; CoordinatesHudFeature.render(ctx, client, cfg); }
            case REACH -> { cfg.hud.reachDisplay = true; ReachDisplayFeature.render(ctx, client, cfg); }
            case SPRINT_HUD -> { cfg.hud.toggleSprintHud = true; ToggleSprintFeature.render(ctx, client, cfg); }
            case INVENTORY_HUD -> { cfg.hud.inventoryHudEnabled = true; InventoryHudFeature.render(ctx, client, cfg); }
            case BOW_BOOST -> { cfg.hud.bowBoostTrainer = true; BowBoostTrainer.render(ctx, client, cfg); }
            case MEDIA_PLAYER -> { cfg.hud.mediaPlayer = true; MediaPlayerHud.render(ctx, client, cfg); }
            case COMBAT_INFO -> { cfg.hud.combatInfo = true; CombatInfo.render(ctx, client, cfg); }
            case COOLDOWNS -> { cfg.hud.cooldownsHud = true; CooldownsHud.render(ctx, client, cfg); }
            default -> { }
         }
      } finally {
         cfg.hud.movableArmorHud = saved[0];
         cfg.hud.movablePotionHud = saved[1];
         cfg.hud.coordinatesHud = saved[2];
         cfg.hud.reachDisplay = saved[3];
         cfg.hud.toggleSprintHud = saved[4];
         cfg.hud.inventoryHudEnabled = saved[5];
         cfg.hud.bowBoostTrainer = saved[6];
         cfg.hud.mediaPlayer = saved[7];
         cfg.hud.combatInfo = saved[8];
         cfg.hud.cooldownsHud = saved[9];
      }
   }

   /** HUD editor element for modules whose real HUD we draw by moving it into the preview box. */
   private static HudEditorFeature.Anchor anchorFor(ModuleKind kind) {
      return switch (kind) {
         case ARMOR_HUD -> HudEditorFeature.Anchor.ARMOR;
         case POTION_HUD -> HudEditorFeature.Anchor.POTION;
         case COORDINATES_HUD -> HudEditorFeature.Anchor.COORDINATES;
         case REACH -> HudEditorFeature.Anchor.REACH;
         case SPRINT_HUD -> HudEditorFeature.Anchor.SPRINT;
         case INVENTORY_HUD -> HudEditorFeature.Anchor.INVENTORY;
         case BOW_BOOST -> HudEditorFeature.Anchor.BOW_BOOST;
         case MEDIA_PLAYER -> HudEditorFeature.Anchor.MEDIA_PLAYER;
         case COMBAT_INFO -> HudEditorFeature.Anchor.COMBAT_INFO;
         case COOLDOWNS -> HudEditorFeature.Anchor.COOLDOWNS;
         case TRUE_HEALTH -> HudEditorFeature.Anchor.HEALTH;
         default -> null;
      };
   }

   /**
    * Draws the module's REAL HUD (the same code that draws it in game), forced on for the moment, and
    * translated/scaled from its on-screen position into the preview box.
    */
   private static void realHud(class_332 ctx, class_310 client, TurtModConfig cfg, ModuleKind kind, int x, int y, int w, int h) {
      HudEditorFeature.Anchor a = anchorFor(kind);
      if (a == null) {
         return;
      }
      boolean[] saved = {cfg.hud.movableArmorHud, cfg.hud.movablePotionHud, cfg.hud.coordinatesHud, cfg.hud.reachDisplay,
         cfg.hud.toggleSprintHud, cfg.hud.inventoryHudEnabled, cfg.hud.bowBoostTrainer, cfg.hud.mediaPlayer, cfg.hud.combatInfo, cfg.hud.cooldownsHud, cfg.combat.showExactHealthNumber};
      try {
         switch (kind) {
            case ARMOR_HUD -> cfg.hud.movableArmorHud = true;
            case POTION_HUD -> cfg.hud.movablePotionHud = true;
            case COORDINATES_HUD -> cfg.hud.coordinatesHud = true;
            case REACH -> cfg.hud.reachDisplay = true;
            case SPRINT_HUD -> cfg.hud.toggleSprintHud = true;
            case INVENTORY_HUD -> cfg.hud.inventoryHudEnabled = true;
            case BOW_BOOST -> cfg.hud.bowBoostTrainer = true;
            case MEDIA_PLAYER -> cfg.hud.mediaPlayer = true;
            case COMBAT_INFO -> cfg.hud.combatInfo = true;
            case COOLDOWNS -> cfg.hud.cooldownsHud = true;
            case TRUE_HEALTH -> cfg.combat.showExactHealthNumber = true;
            default -> {
            }
         }
         int ex = HudEditorFeature.getX(a, client, cfg), ey = HudEditorFeature.getY(a, client, cfg);
         int ew = Math.max(1, HudEditorFeature.getWidth(a, client, cfg)), eh = Math.max(1, HudEditorFeature.getHeight(a, client, cfg));
         float s = Math.min(1.6f, Math.min((w - 12) / (float) ew, (h - 16) / (float) eh));
         ctx.method_51448().pushMatrix();
         ctx.method_51448().translate(x + (w - ew * s) / 2f, y + (h - 10 - eh * s) / 2f);
         ctx.method_51448().scale(s, s);
         ctx.method_51448().translate(-ex, -ey);
         try {
            switch (kind) {
               case ARMOR_HUD -> HudPanelsFeature.renderArmorHud(ctx, client, cfg);
               case POTION_HUD -> {
                  HudPanelsFeature.renderPotionHud(ctx, client, cfg);
               }
               case COORDINATES_HUD -> CoordinatesHudFeature.render(ctx, client, cfg);
               case REACH -> ReachDisplayFeature.render(ctx, client, cfg);
               case SPRINT_HUD -> ToggleSprintFeature.render(ctx, client, cfg);
               case INVENTORY_HUD -> InventoryHudFeature.render(ctx, client, cfg);
               case BOW_BOOST -> BowBoostTrainer.render(ctx, client, cfg);
               case MEDIA_PLAYER -> MediaPlayerHud.render(ctx, client, cfg);
               case COMBAT_INFO -> CombatInfo.render(ctx, client, cfg);
               case COOLDOWNS -> CooldownsHud.render(ctx, client, cfg);
               case TRUE_HEALTH -> com.turtmod.combat.HealthNumberFeature.render(ctx, client, cfg);
               default -> {
               }
            }
         } finally {
            ctx.method_51448().popMatrix();
         }
      } finally {
         cfg.hud.movableArmorHud = saved[0];
         cfg.hud.movablePotionHud = saved[1];
         cfg.hud.coordinatesHud = saved[2];
         cfg.hud.reachDisplay = saved[3];
         cfg.hud.toggleSprintHud = saved[4];
         cfg.hud.inventoryHudEnabled = saved[5];
         cfg.hud.bowBoostTrainer = saved[6];
         cfg.hud.mediaPlayer = saved[7];
         cfg.hud.combatInfo = saved[8];
         cfg.hud.cooldownsHud = saved[9];
         cfg.combat.showExactHealthNumber = saved[10];
      }
   }
}
