package com.turtmod.config;

/**
 * Stable ids for colour fields that support gradients (keys into {@link TurtModConfig#gradients}). Keep these
 * constant across versions so saved gradients keep matching their colour after updates.
 */
public final class GradientKeys {
   private GradientKeys() {
   }

   // Theme (drive the whole HUD).
   public static final String HUD_TEXT = "theme.hudTextColor";
   public static final String HUD_ACCENT = "theme.hudAccentColor";
   public static final String HUD_BG = "theme.hudBackgroundColor";
   public static final String HUD_EDGE = "theme.hudEdgeColor";
   public static final String SCOREBOARD_BG = "visual.scoreboardBgColor";

   // Combat / visual entity colours.
   public static final String HIT_COLOR = "visual.hitColor";
   public static final String HITBOX = "hud.hitboxColor";
   public static final String HITBOX_TARGET = "hud.hitboxTargetColor";
   public static final String HITBOX_HURT = "hud.hitboxHurtColor";
   public static final String BLOCK_OUTLINE = "visual.blockOutlineColor";
   public static final String BLOCK_OUTLINE_FILL = "visual.blockOutlineFillColor";
   public static final String CROSSHAIR = "visual.crosshairColor";
   public static final String CROSSHAIR_OUTLINE = "visual.crosshairOutlineColor";
   public static final String CROSSHAIR_PLAYER = "visual.crosshairTargetColor";
   public static final String CROSSHAIR_HIT = "visual.crosshairHitColor";
   public static final String CROSSHAIR_TARGET_IND = "visual.crosshairTargetIndColor";
   public static final String CROSSHAIR_SHIELD = "visual.crosshairShieldColor";
   public static final String CROSSHAIR_SHIELD_BREAK = "visual.crosshairShieldBreakColor";
   public static final String CROSSHAIR_ELYTRA = "visual.crosshairElytraColor";
   public static final String CROSSHAIR_ROCKET = "visual.crosshairRocketColor";
   public static final String HITBOX_IN_RANGE = "hud.hitboxInRangeColor";
   /** Per-entity hitbox colour gradients: this prefix + the entity id (e.g. "minecraft:zombie"). */
   public static final String HITBOX_ENTITY = "hud.hitboxEntity.";

   // HUD element colours.
   public static final String KEYSTROKES_PRESSED = "hud.keystrokesPressedColor";
   public static final String KEYSTROKES_PRESSED_TEXT = "hud.keystrokesPressedTextColor";
   public static final String CLEAN_F3_LABEL = "hud.cleanF3LabelColor";
   public static final String CLEAN_F3_VALUE = "hud.cleanF3ValueColor";
   public static final String FISHING_LINE = "visual.fishingRodOverlayColor";
   public static final String PING_TAB = "hud.pingTabColor";
   public static final String SATURATION = "hud.saturationColor";
   public static final String CROSSHAIR_CRIT = "visual.crosshairCritColor";
   public static final String CROSSHAIR_COOLDOWN = "visual.crosshairCooldownColor";
   public static final String CROSSHAIR_LOW_HP = "visual.crosshairLowHealthColor";
   public static final String TAB_BG = "hud.tabBgColor";
   public static final String TAB_ROW = "hud.tabRowColor";
   public static final String TAB_HEADER = "hud.tabHeaderColor";
   public static final String TAB_FOOTER = "hud.tabFooterColor";
   public static final String EFFECT_TIMER = "hud.effectTimerColor";
}
