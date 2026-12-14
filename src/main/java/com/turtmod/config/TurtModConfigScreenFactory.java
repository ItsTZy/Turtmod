package com.turtmod.config;

import com.turtmod.TurtModClient;
import com.turtmod.event.OverlayReloadListener;
import com.turtmod.hud.HudEditorScreen;
import java.nio.file.Path;
import java.util.function.Consumer;
import java.util.function.Supplier;
import com.turtmod.ui.config.model.Category;
import com.turtmod.ui.config.model.ConfigColor;
import com.turtmod.ui.config.model.Option;
import com.turtmod.ui.config.model.OptionDescription;
import com.turtmod.ui.config.model.OptionGroup;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.class_310;
import net.minecraft.class_437;

public final class TurtModConfigScreenFactory {
   private TurtModConfigScreenFactory() {
   }

   public static class_437 create(class_437 parent) {
      return new com.turtmod.ui.menu.TurtMenuScreen(parent);
   }

   /** Opens the TurtMod menu on one module. Coming back from a sub-screen reuses the same menu. */
   public static class_437 createForModule(class_437 parent, ModuleKind kind) {
      if (parent instanceof com.turtmod.ui.menu.TurtMenuScreen menu) {
         if (kind != null) menu.reopen(kind);
         return menu;
      }
      return kind == null ? new com.turtmod.ui.menu.TurtMenuScreen(parent) : new com.turtmod.ui.menu.TurtMenuScreen(parent, kind);
   }

   public static String getModuleDisplayName(ModuleKind kind) {
      return switch (kind) {
         case FULLBRIGHT -> "Fullbright";
         case FREELOOK -> "Freelook";
         case HIT_COLOR -> "Hit Color";
         case LOW_FIRE -> "Low Fire";
         case LOW_SHIELD -> "Shield Tweaks";
         case FOG_CONTROLS -> "Fog Tweaks";
         case OVERLAYS -> "Overlays";
         case CAMERA_SETTINGS -> "Hurt Cam";
         case BLOCK_OUTLINE -> "Block Outline";
         case SMALL_TOTEM -> "Totem Tweaks";
         case DISCORD_RPC -> "Discord RPC";
         case HELD_ITEM -> "Held Item Tweaks";
         case ARMOR_HUD -> "Armor HUD";
         case POTION_HUD -> "Potion HUD";
         case FPS_PING -> "FPS/Ping";
         case REACH -> "Reach Display";
         case BOW_BOOST -> "Bow Boost Trainer";
         case MEDIA_PLAYER -> "Media Player";
         case SLOT_LOCK -> "Slot Lock";
         case COMBAT_INFO -> "Combat Info";
         case COOLDOWNS -> "Cooldowns";
         case ENCHANT_GLINT -> "Enchant Glint";
         case OLD_ANIMATIONS -> "Old Animations";
         case KEYSTROKES -> "Keystrokes";
         case CPS_COUNTER -> "CPS Counter";
         case SPRINT_HUD -> "Sprint Display";
         case INVENTORY_HUD -> "Inventory HUD";
         case CUSTOM_HITBOXES -> "Hitboxes";
         case SCOREBOARD -> "Scoreboard Tweaks";
         case BETTER_SCREENSHOT -> "Screenshot Tools";
         case CLEAN_F3 -> "Clean F3";
         case HEALTH_INDICATOR -> "Health Indicator";
         case TRUE_HEALTH -> "True Health";
         case SERVER_TOOLS -> "Server Tools";
         case RESOURCE_PACKS -> "Resource Packs";
         case GAME_WINDOW -> "FPS & Window";
         case COLOR_FILTER -> "Colour Filter";
         case MOUNTS -> "Mounts";
         case INVENTORY_MENUS -> "Inventory & Menus";
         case LOCATOR_BAR -> "Locator Bar";
         case EFFECT_TIMERS -> "Effect Timers";
         case ZOOM -> "Zoom";
         case THEME_SETTINGS -> "Theme Settings";
         case ELYTRA_HUD -> "Elytra Pitch HUD";
         case OWN_NAMETAG -> "Own Nametag";
         case EMOJI_TYPE -> "Emoji Type";
         case HIGHLIGHTER -> "Highlighter";
         case COORDINATES_HUD -> "Coordinates HUD";
         case PING_DISPLAY -> "Ping Display";
         case DEATH_COORDS -> "Death Coords";
         case MUTE_SOUNDS -> "Mute Sounds";
         case HIDE_PARTICLES -> "Particle Tweaks";
         case CLEAR_VIEW -> "Clear View";
         case CHAT_TWEAKS -> "Chat Tweaks";
         case COMMAND_KEYS -> "Command Keys";
         case KIT_LOADER -> "Kit Loader";
         case GAMEMODE_SWITCHER -> "Gamemode Switcher";
         case MODULE_TOASTS -> "Module Notifications";
         case FISHING_LINE -> "Fishing Line";
         case TNT_TIMER -> "TNT Timer";
         case ITEM_SCALE -> "Item Scale";
         case PROFILES -> "Profiles";
         case MENU_BACKGROUND -> "Menu Background";
         case TURT_BUTTONS -> "TurtMod Buttons";
         case TOTEM_POPS -> "Totem Pop Counter";
         case ITEM_COUNTER -> "Item Counter";
         case POTION_COUNTER -> "Potion Counter";
         case CALCULATOR -> "Calculator";
         case SATURATION -> "Saturation";
         case NICK_HIDER -> "Nick Hider";
         case BOSS_BAR -> "Boss Bar";
         case TITLES -> "Titles";
         case XP_ORBS -> "XP Orbs";
         case WORLD_COLORS -> "World Colors";
         case CROSSHAIR -> "Crosshair";
         case SHULKER_TOOLTIPS -> "Shulker Tooltips";
         case HUD_TWEAKS -> "HUD & Screen Tweaks";
         case TAB_TWEAKS -> "Tab Tweaks";
      };
   }





   private static void resetThemeDefaults(TurtModConfig cfg) {
      TurtModConfig.CustomTheme d = new TurtModConfig.CustomTheme();
      cfg.theme.hudBackgroundColor = d.hudBackgroundColor;
      cfg.theme.hudBackgroundAlpha = d.hudBackgroundAlpha;
      cfg.theme.hudBorderColor = d.hudBorderColor;
      cfg.theme.hudBorderThickness = d.hudBorderThickness;
      cfg.theme.hudShowBorders = d.hudShowBorders;
      cfg.theme.slotOutlines = d.slotOutlines;
      cfg.theme.hudTextColor = d.hudTextColor;
      cfg.theme.hudAccentColor = d.hudAccentColor;
      cfg.theme.enableShadows = d.enableShadows;
      cfg.theme.hudTextBold = d.hudTextBold;
      cfg.theme.cornerRadius = d.cornerRadius;
      cfg.theme.hudGlass = d.hudGlass;
      cfg.theme.hudAccentBar = d.hudAccentBar;
      cfg.theme.themeAlphaPercent = d.themeAlphaPercent;
      cfg.theme.hudRoundness = d.hudRoundness;
      cfg.theme.hudEdge = d.hudEdge;
      cfg.theme.hudEdgeColor = d.hudEdgeColor;
      cfg.theme.hudEdgeAlpha = d.hudEdgeAlpha;
      cfg.theme.hudEdgeThickness = d.hudEdgeThickness;
      cfg.gradients.remove(GradientKeys.HUD_EDGE);
      cfg.gradients.remove(GradientKeys.HUD_TEXT);
      cfg.gradients.remove(GradientKeys.HUD_ACCENT);
      cfg.gradients.remove(GradientKeys.HUD_BG);
      ConfigManager.save(cfg);
   }

   /** Restore just one module's settings to their defaults. Reuses the dedicated reset helpers
    *  where they exist, and resets the relevant fields (from fresh default instances) otherwise. */
   /** Reset to Defaults: the old per-module reset (also covers hidden fields like HUD positions), then every
    *  setting shown on the page is copied from the real bundled defaults, so nothing is missed or wrong. */
   private static void resetModuleDefaults(ModuleKind kind, TurtModConfig cfg) {
      try {
         legacyResetModuleDefaults(kind, cfg);
      } catch (RuntimeException ignored) {
      }
      if (kind == ModuleKind.COMMAND_KEYS) {
         cfg.misc.ensureCommandKeys();
         for (TurtModConfig.CommandKey k : cfg.misc.commandKeyMacros) {
            if (k == null) continue;
            k.messages.clear();
            k.mode = "SEND";
            k.typeInChat = false;
         }
         java.util.Arrays.fill(cfg.misc.commandKeys, "");
      }
      TurtModConfig def = ConfigManager.bundledDefaultsShared();
      try {
         java.util.List<Option<?>> live = new java.util.ArrayList<>(), dflt = new java.util.ArrayList<>();
         buildModuleCategory(kind, null, cfg).optionGroups().forEach(g -> live.addAll(g.getOptions()));
         buildModuleCategory(kind, null, def).optionGroups().forEach(g -> dflt.addAll(g.getOptions()));
         for (int i = 0; i < live.size() && i < dflt.size(); i++) {
            Option<?> o = live.get(i), d = dflt.get(i);
            if (!o.getName().equals(d.getName()) || o.getType() == Runnable.class) continue;
            Object v = d.getValue();
            if (v != null) o.setValue(v);
         }
      } catch (RuntimeException ignored) {
      }
      ConfigManager.save(cfg);
   }

   private static void legacyResetModuleDefaults(ModuleKind kind, TurtModConfig cfg) {
      TurtModConfig.Visual dv = new TurtModConfig.Visual();
      TurtModConfig.Hud dh = new TurtModConfig.Hud();
      TurtModConfig.Combat dc = new TurtModConfig.Combat();
      TurtModConfig.CustomTheme dtheme = new TurtModConfig.CustomTheme();
      TurtModConfig.DiscordRpc drpc = new TurtModConfig.DiscordRpc();
      TurtModConfig.Misc dm = new TurtModConfig.Misc();
      switch (kind) {
         case FULLBRIGHT -> {
            cfg.visual.fullbright.enabled = dv.fullbright.enabled;
            cfg.visual.fullbright.value = dv.fullbright.value;
            cfg.visual.fullbrightPercent = dv.fullbrightPercent;
            cfg.visual.fullbrightSmooth = dv.fullbrightSmooth;
            cfg.visual.fullbrightFadeMs = dv.fullbrightFadeMs;
            cfg.visual.fullbrightRemoveDarkness = dv.fullbrightRemoveDarkness;
         }
         case FREELOOK -> {
            cfg.visual.freelookEnabled = dv.freelookEnabled;
            cfg.visual.freelookSensitivityPercent = dv.freelookSensitivityPercent;
         }
         case HIT_COLOR -> resetHitColorDefaults(cfg);
         case LOW_FIRE -> {
            cfg.visual.disableFireOverlay = dv.disableFireOverlay;
            cfg.visual.fireYOffset = dv.fireYOffset;
            cfg.visual.fireOpacity = dv.fireOpacity;
            cfg.visual.fireOnlyWithFireRes = dv.fireOnlyWithFireRes;
         }
         case LOW_SHIELD -> resetShieldDefaults(cfg);
         case FOG_CONTROLS -> {
            cfg.visual.fogSameAllDims = true;
            cfg.visual.fogDistOverworld = cfg.visual.fogDistNether = cfg.visual.fogDistEnd = cfg.visual.fogDistOther = 0;
            cfg.visual.fogStartOverworld = cfg.visual.fogStartNether = cfg.visual.fogStartEnd = cfg.visual.fogStartOther = 100;
            cfg.visual.fogCloudPercent = 100;
            cfg.visual.fogWater = cfg.visual.fogLava = cfg.visual.fogPowderSnow = cfg.visual.fogBlindness = cfg.visual.fogDarkness = 0;
            cfg.visual.fogTweaksEnabled = dv.fogTweaksEnabled;
            cfg.visual.disableAllFog = dv.disableAllFog;
            cfg.visual.disableAtmosphericFog = dv.disableAtmosphericFog;
            cfg.visual.disableWaterFog = dv.disableWaterFog;
            cfg.visual.disableLavaFog = dv.disableLavaFog;
            cfg.visual.disableNetherFog = dv.disableNetherFog;
            cfg.visual.disablePowderSnowFog = dv.disablePowderSnowFog;
            cfg.visual.disableBlindnessFog = dv.disableBlindnessFog;
            cfg.visual.fogDensityPercent = dv.fogDensityPercent;
         }
         case OVERLAYS -> {
            cfg.visual.disablePumpkinBlur = dv.disablePumpkinBlur;
            cfg.visual.disablePowderSnowOverlay = dv.disablePowderSnowOverlay;
            cfg.visual.disableDarknessOverlay = dv.disableDarknessOverlay;
            cfg.visual.hidePortalOverlay = dv.hidePortalOverlay;
         }
         case CAMERA_SETTINGS -> {
            cfg.visual.hurtCamEnabled = dv.hurtCamEnabled;
            cfg.visual.hurtCamMode = dv.hurtCamMode;
            cfg.visual.hurtCameraShakePercent = dv.hurtCameraShakePercent;
         }
         case BLOCK_OUTLINE -> {
            cfg.visual.recolorBlockOutline = dv.recolorBlockOutline;
            cfg.visual.blockOutlineColor = dv.blockOutlineColor;
            cfg.visual.blockOutlineWidth = dv.blockOutlineWidth;
            cfg.visual.blockOutlineAlpha = dv.blockOutlineAlpha;
            cfg.visual.blockOutlineRainbow = dv.blockOutlineRainbow;
         }
         case SMALL_TOTEM -> {
            cfg.visual.enableSmallTotem = dv.enableSmallTotem;
            cfg.visual.totemScale = dv.totemScale;
            cfg.visual.totemOffsetX = dv.totemOffsetX;
            cfg.visual.totemOffsetY = dv.totemOffsetY;
            cfg.visual.totemOffsetZ = dv.totemOffsetZ;
            cfg.visual.totemPopTweaks = dv.totemPopTweaks;
            cfg.visual.totemPopScalePercent = dv.totemPopScalePercent;
            cfg.visual.totemPopOffsetX = dv.totemPopOffsetX;
            cfg.visual.totemPopOffsetY = dv.totemPopOffsetY;
            cfg.visual.totemPopOffsetZ = dv.totemPopOffsetZ;
            cfg.visual.disableTotemPopRotation = dv.disableTotemPopRotation;
         }
         case DISCORD_RPC -> {
            cfg.misc.discordRpc.enabled = drpc.enabled;
            cfg.misc.discordRpc.showUsername = drpc.showUsername;
            cfg.misc.discordRpc.showServerName = drpc.showServerName;
            cfg.misc.discordRpc.showDimension = drpc.showDimension;
         }
         case HELD_ITEM -> resetHeldItemDefaults(cfg);
         case ARMOR_HUD -> resetArmorHudDefaults(cfg);
         case LOCATOR_BAR -> {
            cfg.visual.locatorNames = dv.locatorNames;
            cfg.visual.locatorDistance = dv.locatorDistance;
         }
         case EFFECT_TIMERS -> {
            cfg.hud.effectTimerLevel = dh.effectTimerLevel;
            cfg.hud.effectTimerSizePercent = dh.effectTimerSizePercent;
            cfg.hud.effectTimerColor = dh.effectTimerColor;
            cfg.hud.effectTimerWarn = dh.effectTimerWarn;
            cfg.hud.effectTimerBar = dh.effectTimerBar;
            cfg.hud.effectTimerInside = dh.effectTimerInside;
         }
         case POTION_HUD -> {
            cfg.hud.movablePotionHud = dh.movablePotionHud;
            cfg.hud.potionHudStyle = dh.potionHudStyle;
            cfg.hud.potionSortMode = dh.potionSortMode;
            cfg.hud.potionHudColumns = dh.potionHudColumns;
            cfg.hud.potionHudHorizontal = dh.potionHudHorizontal;
            cfg.hud.potionHudScalePercent = dh.potionHudScalePercent;
         }
         case FPS_PING -> {
            cfg.hud.minimalFpsPingOverlay = dh.minimalFpsPingOverlay;
            cfg.hud.pingHudEnabled = dh.pingHudEnabled;
            cfg.hud.fpsShowLows = dh.fpsShowLows;
            cfg.hud.pingHudScalePercent = dh.pingHudScalePercent;
            cfg.hud.overlayScalePercent = dh.overlayScalePercent;
         }
         case COMBAT_INFO -> {
            cfg.hud.combatInfo = dh.combatInfo;
            cfg.hud.combatFallMeter = dh.combatFallMeter;
            cfg.hud.combatTargetDistance = dh.combatTargetDistance;
            cfg.hud.combatSpear = dh.combatSpear;
            cfg.hud.combatInfoScalePercent = dh.combatInfoScalePercent;
         }
         case OLD_ANIMATIONS -> {
            cfg.visual.oldAnimEnabled = dv.oldAnimEnabled;
            com.turtmod.visual.OldAnimations.applyPreset(cfg.visual, TurtModConfig.OldAnimPreset.VANILLA);
            cfg.visual.oldBlockHitAir = false;
         }
         case ENCHANT_GLINT -> {
            cfg.visual.glintColorOn = dv.glintColorOn;
            cfg.visual.glintColor = dv.glintColor;
            cfg.visual.oldGlint = dv.oldGlint;
            cfg.visual.potionGlint = dv.potionGlint;
            cfg.visual.glintCustomColor = dv.glintCustomColor;
         }
         case COOLDOWNS -> {
            cfg.hud.cooldownsHud = dh.cooldownsHud;
            cfg.hud.cooldownsScalePercent = dh.cooldownsScalePercent;
         }
         case SLOT_LOCK -> {
            cfg.hud.slotLockEnabled = dh.slotLockEnabled;
            cfg.hud.slotLockAltClick = dh.slotLockAltClick;
            cfg.hud.slotLockHotbarIcon = dh.slotLockHotbarIcon;
            cfg.hud.slotLockSound = dh.slotLockSound;
         }
         case MEDIA_PLAYER -> {
            cfg.hud.mediaPlayer = dh.mediaPlayer;
            cfg.hud.mediaShowArt = dh.mediaShowArt;
            cfg.hud.mediaShowProgress = dh.mediaShowProgress;
            cfg.hud.mediaHideIdle = dh.mediaHideIdle;
            cfg.hud.mediaHudScalePercent = dh.mediaHudScalePercent;
            cfg.hud.mediaLyrics = dh.mediaLyrics;
            cfg.hud.mediaLyricsNext = dh.mediaLyricsNext;
            cfg.hud.mediaLyricsBg = dh.mediaLyricsBg;
            cfg.hud.lyricsStyle = dh.lyricsStyle;
         }
         case BOW_BOOST -> {
            cfg.hud.bowBoostTrainer = dh.bowBoostTrainer;
            cfg.hud.bowBoostCrosshairGuide = dh.bowBoostCrosshairGuide;
            cfg.hud.bowBoostGrades = dh.bowBoostGrades;
            cfg.hud.bowBoostStats = dh.bowBoostStats;
            cfg.hud.bowBoostSound = dh.bowBoostSound;
            cfg.hud.bowBoostHudScalePercent = dh.bowBoostHudScalePercent;
         }
         case REACH -> {
            cfg.hud.reachDisplay = dh.reachDisplay;
            cfg.hud.reachShowTypeTag = dh.reachShowTypeTag;
            cfg.hud.reachShowEntityName = dh.reachShowEntityName;
            cfg.hud.reachDecimals = dh.reachDecimals;
         }
         case KEYSTROKES -> {
            cfg.hud.keystrokesHud = dh.keystrokesHud;
            cfg.hud.keystrokesShowCps = dh.keystrokesShowCps;
            cfg.hud.keystrokesShowWasd = dh.keystrokesShowWasd;
            cfg.hud.keystrokesShowSpace = dh.keystrokesShowSpace;
            cfg.hud.keystrokesShowMouse = dh.keystrokesShowMouse;
            cfg.hud.keystrokesUsePressedColor = dh.keystrokesUsePressedColor;
            cfg.hud.keystrokesPressedColor = dh.keystrokesPressedColor;
            cfg.hud.keystrokesPressedTextColor = dh.keystrokesPressedTextColor;
            cfg.hud.keystrokesHudScalePercent = dh.keystrokesHudScalePercent;
         }
         case CPS_COUNTER -> {
            cfg.hud.cpsCounterHud = dh.cpsCounterHud;
            cfg.hud.cpsShowBoth = dh.cpsShowBoth;
            cfg.hud.cpsShowBackground = dh.cpsShowBackground;
            cfg.hud.cpsCounterScalePercent = dh.cpsCounterScalePercent;
         }
         case INVENTORY_HUD -> {
            cfg.hud.inventoryHudEnabled = dh.inventoryHudEnabled;
            cfg.hud.inventoryHudBackground = dh.inventoryHudBackground;
            cfg.hud.inventoryHudScalePercent = dh.inventoryHudScalePercent;
         }
         case CUSTOM_HITBOXES -> {
            cfg.hud.customHitboxes = dh.customHitboxes;
            cfg.hud.cleanDebugHitboxes = dh.cleanDebugHitboxes;
            cfg.hud.hitboxPlayers = dh.hitboxPlayers;
            cfg.hud.hitboxHostile = dh.hitboxHostile;
            cfg.hud.hitboxPassive = dh.hitboxPassive;
            cfg.hud.hitboxOthers = dh.hitboxOthers;
            cfg.hud.hitboxSelf = dh.hitboxSelf;
            cfg.hud.hitboxMaxDistance = dh.hitboxMaxDistance;
            cfg.hud.hitboxColor = dh.hitboxColor;
            cfg.hud.hitboxChangeTargetColor = dh.hitboxChangeTargetColor;
            cfg.hud.hitboxTargetColor = dh.hitboxTargetColor;
            cfg.hud.hitboxHurtColorEnabled = dh.hitboxHurtColorEnabled;
            cfg.hud.hitboxHurtColor = dh.hitboxHurtColor;
            cfg.hud.hitboxHideFireworks = dh.hitboxHideFireworks;
            cfg.hud.hitboxShowInvisible = dh.hitboxShowInvisible;
            cfg.hud.hitboxLineWidth = dh.hitboxLineWidth;
         }
         case SCOREBOARD -> {
            cfg.visual.hideScoreboard = dv.hideScoreboard;
            cfg.visual.scoreboardHideNumbers = dv.scoreboardHideNumbers;
            cfg.visual.scoreboardHideOnlySequential = dv.scoreboardHideOnlySequential;
            cfg.visual.scoreboardHideWithF3 = dv.scoreboardHideWithF3;
            cfg.visual.scoreboardHideBackground = dv.scoreboardHideBackground;
            cfg.visual.scoreboardScalePercent = dv.scoreboardScalePercent;
            cfg.visual.scoreboardOffsetX = dv.scoreboardOffsetX;
            cfg.visual.scoreboardOffsetY = dv.scoreboardOffsetY;
         }
         case BETTER_SCREENSHOT -> {
            cfg.hud.betterScreenshotActions = dh.betterScreenshotActions;
            cfg.hud.screenshotPreview = dh.screenshotPreview;
            cfg.hud.screenshotPreviewCorner = dh.screenshotPreviewCorner;
            cfg.hud.screenshotPreviewSeconds = dh.screenshotPreviewSeconds;
            cfg.hud.screenshotPreviewScalePercent = dh.screenshotPreviewScalePercent;
            cfg.hud.screenshotShutterSound = dh.screenshotShutterSound;
            cfg.hud.screenshotFlash = dh.screenshotFlash;
            cfg.hud.screenshotMenuButton = dh.screenshotMenuButton;
         }
         case MODULE_TOASTS -> {
            cfg.hud.moduleToasts = dh.moduleToasts;
            cfg.hud.moduleToastCorner = dh.moduleToastCorner;
            cfg.hud.moduleToastSeconds = dh.moduleToastSeconds;
            cfg.hud.moduleToastMaxVisible = dh.moduleToastMaxVisible;
            cfg.hud.moduleToastOffsetX = dh.moduleToastOffsetX;
            cfg.hud.moduleToastOffsetY = dh.moduleToastOffsetY;
         }
         case CLEAN_F3 -> resetCleanF3Defaults(cfg);
         case HEALTH_INDICATOR -> resetHealthIndicatorDefaults(cfg);
         case TRUE_HEALTH -> {
            cfg.combat.healthOffsetX = dc.healthOffsetX;
            cfg.combat.healthOffsetY = dc.healthOffsetY;
            cfg.combat.healthScalePercent = dc.healthScalePercent;
         }
         case ZOOM -> resetZoomDefaults(cfg);
         case THEME_SETTINGS -> resetThemeDefaults(cfg);
         case ELYTRA_HUD -> {
            cfg.visual.elytraPitchHud = dv.elytraPitchHud;
            cfg.visual.elytraPitchShowYaw = dv.elytraPitchShowYaw;
         }
         case OWN_NAMETAG -> cfg.visual.showOwnNametag = dv.showOwnNametag;
         case EMOJI_TYPE -> cfg.misc.emojiType = true;
         case POTION_COUNTER -> {
            cfg.hud.potionCounterUpgrades = dh.potionCounterUpgrades;
            cfg.hud.potionCounterScalePercent = dh.potionCounterScalePercent;
            cfg.hud.potionCounterHidden.clear();
         }
         case HIGHLIGHTER -> {
            cfg.visual.highlighterHotbar = false;
            cfg.visual.highlighterBorder = false;
            cfg.visual.highlighterOpacity = 100;
            java.util.Arrays.fill(cfg.visual.highlighterOn, true);
            cfg.visual.highlighterColors = com.turtmod.visual.Highlighter.DEFAULTS.clone();
            for (String k : com.turtmod.visual.Highlighter.KEYS) cfg.gradients.remove("highlighter." + k);
         }
         case COORDINATES_HUD -> {
            cfg.hud.coordinatesHud = dh.coordinatesHud;
            cfg.hud.coordinatesHudMode = dh.coordinatesHudMode;
            cfg.hud.coordinatesHudScalePercent = dh.coordinatesHudScalePercent;
            cfg.hud.coordsShowBackground = dh.coordsShowBackground;
            cfg.hud.coordsShowChunk = dh.coordsShowChunk;
            cfg.hud.coordsShowDirection = dh.coordsShowDirection;
            cfg.hud.coordsShowBiome = dh.coordsShowBiome;
            cfg.hud.coordsShowDimension = dh.coordsShowDimension;
            cfg.hud.coordsShowDay = dh.coordsShowDay;
            cfg.hud.coordsShowSpeed = dh.coordsShowSpeed;
            cfg.hud.coordsShowLight = dh.coordsShowLight;
            cfg.hud.coordsShowClock = dh.coordsShowClock;
            cfg.hud.coordsShowSession = dh.coordsShowSession;
            cfg.hud.coordsShowServer = dh.coordsShowServer;
            cfg.hud.coordsShowMemory = dh.coordsShowMemory;
         }
         case PING_DISPLAY -> {
            cfg.hud.pingInTab = dh.pingInTab;
            cfg.hud.pingTabAutoColor = dh.pingTabAutoColor;
            cfg.hud.pingTabFormat = dh.pingTabFormat;
            cfg.hud.pingTabColor = dh.pingTabColor;
            cfg.visual.pingOnNametag = dv.pingOnNametag;
            cfg.visual.pingNametagAutoColor = dv.pingNametagAutoColor;
            cfg.visual.pingNametagFormat = dv.pingNametagFormat;
            cfg.visual.pingNametagPosition = dv.pingNametagPosition;
         }
         case SPRINT_HUD -> {
            cfg.hud.toggleSprintHud = dh.toggleSprintHud;
            cfg.hud.sprintDisplayStyle = dh.sprintDisplayStyle;
            cfg.hud.sprintShowSneaking = dh.sprintShowSneaking;
            cfg.hud.sprintShowSwimming = dh.sprintShowSwimming;
            cfg.hud.toggleSprintHudScalePercent = dh.toggleSprintHudScalePercent;
            cfg.misc.sprintFix = dm.sprintFix;
            cfg.misc.sprintFixSneak = dm.sprintFixSneak;
            cfg.misc.sprintNoDoubleTap = dm.sprintNoDoubleTap;
            cfg.misc.sprintUnsneakFlying = dm.sprintUnsneakFlying;
            cfg.misc.sprintFlyBoost = dm.sprintFlyBoost;
         }
         case DEATH_COORDS -> cfg.misc.deathCoords = dm.deathCoords;
         case GAMEMODE_SWITCHER -> cfg.misc.noOpGamemodeSwitcher = dm.noOpGamemodeSwitcher;
         case MUTE_SOUNDS -> {
            cfg.misc.muteSoundsEnabled = dm.muteSoundsEnabled;
            cfg.misc.muteAnvil = dm.muteAnvil;
            cfg.misc.muteNoteBlocks = dm.muteNoteBlocks;
            cfg.misc.muteTotemPop = dm.muteTotemPop;
            cfg.misc.muteXpOrb = dm.muteXpOrb;
            cfg.misc.mutedSoundIds.clear();
         }
         case HIDE_PARTICLES -> {
            cfg.misc.hideParticlesEnabled = dm.hideParticlesEnabled;
            cfg.misc.hideParticles = dm.hideParticles;
            cfg.misc.particlesFast = dm.particlesFast;
            cfg.misc.particleLifePercent = dm.particleLifePercent;
            cfg.misc.hiddenParticleIds.clear();
         }
         case CLEAR_VIEW -> {
            cfg.misc.clearViewEnabled = dm.clearViewEnabled;
            cfg.misc.clearViewHidePotionParticles = dm.clearViewHidePotionParticles;
            cfg.misc.clearViewReduceEatingParticles = dm.clearViewReduceEatingParticles;
            cfg.misc.clearViewHideEatingParticles = dm.clearViewHideEatingParticles;
            cfg.misc.clearViewHideCritParticles = dm.clearViewHideCritParticles;
            cfg.misc.clearViewHideEnchantHitParticles = dm.clearViewHideEnchantHitParticles;
         }
         case CHAT_TWEAKS -> {
            cfg.hud.chatTweaksEnabled = dh.chatTweaksEnabled;
            cfg.hud.chatHistoryLength = dh.chatHistoryLength;
            cfg.hud.compactChat = dh.compactChat;
            cfg.hud.compactChatDistance = dh.compactChatDistance;
            cfg.hud.compactChatCheckStyle = dh.compactChatCheckStyle;
            cfg.hud.chatTimestamps = dh.chatTimestamps;
         }
         case COMMAND_KEYS -> {
            cfg.misc.commandKeysEnabled = dm.commandKeysEnabled;
            cfg.misc.commandKeys = new String[]{"", "", "", "", ""};
         }
         case FISHING_LINE -> {
            cfg.visual.fishingRodOverlay = dv.fishingRodOverlay;
            cfg.visual.fishingRodOverlayColor = dv.fishingRodOverlayColor;
            cfg.visual.fishingRodOverlayAlpha = dv.fishingRodOverlayAlpha;
         }
      }
      ConfigManager.save(cfg);
   }



   private static Category buildModuleCategory(ModuleKind kind, class_437 parent) {
      return buildModuleCategory(kind, parent, TurtModClient.getConfig());
   }

   /** Builds a module's settings page bound to {@code cfg} (the live config, or a defaults copy for reset). */
   public static Category buildModuleCategory(ModuleKind kind, class_437 parent, TurtModConfig cfg) {
      OptionGroup.Builder group = OptionGroup.createBuilder("Settings");

      switch (kind) {
         case FULLBRIGHT -> group
            .addOption(bool("Enabled", () -> cfg.visual.fullbright.enabled, v -> cfg.visual.fullbright.enabled = v))
            .addOption(bool("Night Vision Method", () -> cfg.visual.fullbrightNightVision, v -> cfg.visual.fullbrightNightVision = v))
            .addOption(intOpt("Brightness %", () -> cfg.visual.fullbrightPercent, v -> cfg.visual.fullbrightPercent = v, 0, 2000, 1))
            .addOption(bool("Smooth Fade", () -> cfg.visual.fullbrightSmooth, v -> cfg.visual.fullbrightSmooth = v))
            .addOption(intOpt("Fade Time (ms)", () -> cfg.visual.fullbrightFadeMs, v -> cfg.visual.fullbrightFadeMs = v, 0, 2000, 50))
            .addOption(bool("Remove Darkness Effect", () -> cfg.visual.fullbrightRemoveDarkness, v -> cfg.visual.fullbrightRemoveDarkness = v));
         case FREELOOK -> group
            .addOption(bool("Enabled", () -> cfg.visual.freelookEnabled, v -> cfg.visual.freelookEnabled = v))
            .addOption(intOpt("Sensitivity %", () -> cfg.visual.freelookSensitivityPercent, v -> cfg.visual.freelookSensitivityPercent = v, 25, 200, 1))
            .addOption(bool("Toggle Mode", () -> cfg.visual.freelookToggleMode, v -> cfg.visual.freelookToggleMode = v))
            .addOption(bool("Invert Up/Down", () -> cfg.visual.freelookInvertY, v -> cfg.visual.freelookInvertY = v))
            .addOption(intOpt("Head Turn Limit (degrees, 0 = none)", () -> cfg.visual.freelookYawLimit, v -> cfg.visual.freelookYawLimit = v, 0, 180, 1))
            .addOption(bool("Scroll To Change Distance", () -> cfg.visual.freelookScrollDistance, v -> cfg.visual.freelookScrollDistance = v))
            .addOption(bool("Look From The Front (F5 flips front/back while held)", () -> cfg.visual.freelookFrontView, v -> cfg.visual.freelookFrontView = v));
         case HIT_COLOR -> group
            .addOption(bool("Enabled", () -> cfg.visual.hitColor.enabled, v -> cfg.visual.hitColor.enabled = v))
            .addOption(color("Color", () -> cfg.visual.hitColor.color, v -> cfg.visual.hitColor.setColor(v)))
            .addOption(intOpt("Alpha", () -> cfg.visual.hitColor.alpha, v -> cfg.visual.hitColor.setAlpha(v), 0, 255, 1))
            .addOption(bool("Rainbow", () -> cfg.visual.hitColor.rainbow, v -> cfg.visual.hitColor.rainbow = v))
            .addOption(bool("Armor Damage Tint", () -> cfg.visual.armorDamageTint, v -> cfg.visual.armorDamageTint = v))
            .addOption(bool("Armor Trim Tint", () -> cfg.visual.armorDamageTintTrim, v -> cfg.visual.armorDamageTintTrim = v));
         case LOW_FIRE -> group
            .addOption(bool("Disable Fire Overlay", () -> cfg.visual.disableFireOverlay, v -> cfg.visual.disableFireOverlay = v))
            .addOption(intOpt("Fire Offset Y", () -> cfg.visual.fireYOffset, v -> cfg.visual.fireYOffset = v, -100, 100, 1))
            .addOption(intOpt("Flames Apart %", () -> cfg.visual.fireSpreadPercent, v -> cfg.visual.fireSpreadPercent = v, 0, 200, 1))
            .addOption(intOpt("Fire Opacity", () -> cfg.visual.fireOpacity, v -> cfg.visual.fireOpacity = v, 0, 100, 1))
            .addOption(bool("Only With Fire Resistance", () -> cfg.visual.fireOnlyWithFireRes, v -> cfg.visual.fireOnlyWithFireRes = v))
            .addOption(bool("Hide Fire Completely", () -> cfg.visual.hideFireOverlay, v -> cfg.visual.hideFireOverlay = v))
            .addOption(bool("Small \"On Fire\" Warning", () -> cfg.visual.fireHiddenWarning, v -> cfg.visual.fireHiddenWarning = v));
         case LOW_SHIELD -> {
            group.addOption(bool("Enabled", () -> cfg.visual.shieldTweaksEnabled, v -> cfg.visual.shieldTweaksEnabled = v));
            addShieldOptions(group, cfg);
         }
         case FOG_CONTROLS -> {
            com.turtmod.visual.FogTweaks.migrate(cfg);
            group
            .addOption(bool("Enabled", () -> cfg.visual.fogTweaksEnabled, v -> cfg.visual.fogTweaksEnabled = v))
            .addOption(bool("Same For All Dimensions", () -> cfg.visual.fogSameAllDims, v -> cfg.visual.fogSameAllDims = v))
            .addOption(intOpt("Fog Distance (chunks)", () -> cfg.visual.fogDistOverworld, v -> cfg.visual.fogDistOverworld = v, -1, 32, 1))
            .addOption(intOpt("Fog Start %", () -> cfg.visual.fogStartOverworld, v -> cfg.visual.fogStartOverworld = v, 0, 100, 1))
            .addOption(intOpt("Nether Fog (chunks)", () -> cfg.visual.fogDistNether, v -> cfg.visual.fogDistNether = v, -1, 32, 1))
            .addOption(intOpt("Nether Fog Start %", () -> cfg.visual.fogStartNether, v -> cfg.visual.fogStartNether = v, 0, 100, 1))
            .addOption(intOpt("End Fog (chunks)", () -> cfg.visual.fogDistEnd, v -> cfg.visual.fogDistEnd = v, -1, 32, 1))
            .addOption(intOpt("End Fog Start %", () -> cfg.visual.fogStartEnd, v -> cfg.visual.fogStartEnd = v, 0, 100, 1))
            .addOption(intOpt("Other Dimensions Fog (chunks)", () -> cfg.visual.fogDistOther, v -> cfg.visual.fogDistOther = v, -1, 32, 1))
            .addOption(intOpt("Cloud Fog %", () -> cfg.visual.fogCloudPercent, v -> cfg.visual.fogCloudPercent = v, 0, 100, 1))
            .addOption(intOpt("Water Fog (blocks)", () -> cfg.visual.fogWater, v -> cfg.visual.fogWater = v, -1, 256, 1))
            .addOption(intOpt("Lava Fog (blocks)", () -> cfg.visual.fogLava, v -> cfg.visual.fogLava = v, -1, 64, 1))
            .addOption(intOpt("Powder Snow Fog (blocks)", () -> cfg.visual.fogPowderSnow, v -> cfg.visual.fogPowderSnow = v, -1, 64, 1))
            .addOption(intOpt("Blindness Fog (blocks)", () -> cfg.visual.fogBlindness, v -> cfg.visual.fogBlindness = v, -1, 64, 1))
            .addOption(intOpt("Darkness Fog (blocks)", () -> cfg.visual.fogDarkness, v -> cfg.visual.fogDarkness = v, -1, 64, 1));
         }
         case OVERLAYS -> group
            .addOption(bool("No Death Animation", () -> cfg.visual.noDeathAnimation, v -> cfg.visual.noDeathAnimation = v))
            .addOption(button("Quick Set: Frozen Body, Short Red Flash, Poof", () -> {
               cfg.visual.noDeathAnimation = true;
               cfg.visual.noDeathFreezePose = true;
               cfg.visual.noDeathPoof = true;
               cfg.visual.noDeathRedTicks = 12;
               cfg.visual.noDeathBodyTicks = 20;
               ConfigManager.save(cfg);
            }))
            .addOption(bool("Freeze Body In Last Pose", () -> cfg.visual.noDeathFreezePose, v -> cfg.visual.noDeathFreezePose = v))
            .addOption(bool("Poof When Body Vanishes Early", () -> cfg.visual.noDeathPoof, v -> cfg.visual.noDeathPoof = v))
            .addOption(button("Death Animation: Only These Mobs... (none = all)", () -> openPicker("No Death Animation", "Only these mobs skip the fall-over. Pick none for every mob.",
               registryIds(net.minecraft.class_7923.field_41177), cfg.visual.noDeathAnimMobs, RegistryPickerScreen.PreviewType.NONE)))
            .addOption(intOpt("Death Red Flash (ticks, 20 = vanilla)", () -> cfg.visual.noDeathRedTicks, v -> cfg.visual.noDeathRedTicks = v, 0, 20, 1))
            .addOption(intOpt("Body Vanishes After (ticks, 20 = vanilla)", () -> cfg.visual.noDeathBodyTicks, v -> cfg.visual.noDeathBodyTicks = v, 1, 20, 1))
            .addOption(bool("Enabled", () -> cfg.visual.overlaysEnabled, v -> cfg.visual.overlaysEnabled = v))
            .addOption(bool("Disable Pumpkin Blur", () -> cfg.visual.disablePumpkinBlur, v -> cfg.visual.disablePumpkinBlur = v))
            .addOption(intOpt("Pumpkin Overlay Opacity %", () -> cfg.visual.pumpkinOverlayOpacity, v -> cfg.visual.pumpkinOverlayOpacity = v, 0, 100, 1))
            .addOption(bool("Disable Powder Snow", () -> cfg.visual.disablePowderSnowOverlay, v -> cfg.visual.disablePowderSnowOverlay = v))
            .addOption(intOpt("Powder Snow Overlay Opacity %", () -> cfg.visual.powderSnowOverlayOpacity, v -> cfg.visual.powderSnowOverlayOpacity = v, 0, 100, 1))
            .addOption(intOpt("Spyglass Overlay Opacity %", () -> cfg.visual.spyglassOverlayOpacity, v -> cfg.visual.spyglassOverlayOpacity = v, 0, 100, 1))
            .addOption(bool("Hide Elder Guardian Curse", () -> cfg.visual.hideElderGuardian, v -> cfg.visual.hideElderGuardian = v))
            .addOption(bool("No Hand Sway When Turning", () -> cfg.visual.noHandSway, v -> cfg.visual.noHandSway = v))
            .addOption(bool("Disable Darkness", () -> cfg.visual.disableDarknessOverlay, v -> cfg.visual.disableDarknessOverlay = v))
            .addOption(bool("Hide Portal Overlay", () -> cfg.visual.hidePortalOverlay, v -> cfg.visual.hidePortalOverlay = v))
            .addOption(bool("No Nausea Wobble", () -> cfg.visual.disableNauseaDistortion, v -> cfg.visual.disableNauseaDistortion = v))
            .addOption(bool("Disable View Bobbing", () -> cfg.visual.disableScreenShake, v -> cfg.visual.disableScreenShake = v))
            .addOption(bool("No Hand Bobbing", () -> cfg.visual.camNoHandBob, v -> cfg.visual.camNoHandBob = v))
            .addOption(bool("Hide Spyglass Overlay", () -> cfg.visual.disableSpyglassOverlay, v -> cfg.visual.disableSpyglassOverlay = v))
            .addOption(bool("Hide Vignette", () -> cfg.visual.disableVignette, v -> cfg.visual.disableVignette = v))
            .addOption(bool("Hide Water Overlay", () -> cfg.visual.hideWaterOverlay, v -> cfg.visual.hideWaterOverlay = v))
            .addOption(bool("No Underwater Zoom", () -> cfg.visual.noUnderwaterFov, v -> cfg.visual.noUnderwaterFov = v))
            .addOption(bool("Low Health Warning", () -> cfg.visual.lowHealthWarning, v -> cfg.visual.lowHealthWarning = v))
            .addOption(intOpt("Warn Below (hearts)", () -> cfg.visual.lowHealthHearts, v -> cfg.visual.lowHealthHearts = v, 1, 10, 1))
            .addOption(bool("Heartbeat Sound", () -> cfg.visual.lowHealthSound, v -> cfg.visual.lowHealthSound = v));
         case CAMERA_SETTINGS -> group
            .addOption(bool("Enabled", () -> cfg.visual.hurtCamEnabled, v -> cfg.visual.hurtCamEnabled = v))
            .addOption(enumOpt("Mode", () -> cfg.visual.hurtCamMode, v -> cfg.visual.hurtCamMode = v, TurtModConfig.HurtCamMode.class))
            .addOption(intOpt("Shake %", () -> cfg.visual.hurtCameraShakePercent, v -> cfg.visual.hurtCameraShakePercent = v, 0, 200, 1))
            .addOption(bool("Scale Death Camera Roll Too", () -> cfg.visual.hurtCamDeathRoll, v -> cfg.visual.hurtCamDeathRoll = v))
            .addOption(bool("No Screen Damage Tilt", () -> cfg.visual.camNoScreenTilt, v -> cfg.visual.camNoScreenTilt = v))
            .addOption(bool("No Hand Damage Tilt", () -> cfg.visual.camNoHandTilt, v -> cfg.visual.camNoHandTilt = v));
         case BLOCK_OUTLINE -> group
            .addOption(bool("Fill Faces", () -> cfg.visual.blockOutlineFill, v -> cfg.visual.blockOutlineFill = v))
            .addOption(intOpt("Fill Strength", () -> cfg.visual.blockOutlineFillAlpha, v -> cfg.visual.blockOutlineFillAlpha = v, 10, 200, 1))
            .addOption(bool("Different Fill Color", () -> cfg.visual.blockOutlineFillOwnColor, v -> cfg.visual.blockOutlineFillOwnColor = v))
            .addOption(color("Fill Color", () -> cfg.visual.blockOutlineFillColor, v -> cfg.visual.blockOutlineFillColor = v, GradientKeys.BLOCK_OUTLINE_FILL))
            .addOption(enumOpt("Fill Which Faces", () -> cfg.visual.blockOutlineFillFaces, v -> cfg.visual.blockOutlineFillFaces = v, TurtModConfig.FillFaces.class))
            .addOption(bool("Enabled", () -> cfg.visual.recolorBlockOutline, v -> cfg.visual.recolorBlockOutline = v))
            .addOption(color("Color", () -> cfg.visual.blockOutlineColor, v -> cfg.visual.blockOutlineColor = v, GradientKeys.BLOCK_OUTLINE))
            .addOption(numOpt("Width", () -> cfg.visual.blockOutlineWidth, v -> cfg.visual.blockOutlineWidth = v, 0.5f, 10f, 0.1f))
            .addOption(enumOpt("Show", () -> cfg.visual.blockOutlineDepth, v -> cfg.visual.blockOutlineDepth = v, TurtModConfig.OutlineDepth.class))
            .addOption(intOpt("Corners Only (length %, 0 = off)", () -> cfg.visual.blockOutlineCornerPercent, v -> cfg.visual.blockOutlineCornerPercent = v, 0, 50, 1))
            .addOption(intOpt("Taper (middle width %)", () -> cfg.visual.blockOutlineTaperPercent, v -> cfg.visual.blockOutlineTaperPercent = v, 10, 100, 1))
            .addOption(intOpt("Opacity", () -> cfg.visual.blockOutlineAlpha, v -> cfg.visual.blockOutlineAlpha = v, 0, 255, 1))
            .addOption(bool("Rainbow", () -> cfg.visual.blockOutlineRainbow, v -> cfg.visual.blockOutlineRainbow = v))
            .addOption(numOpt("Rainbow Speed", () -> cfg.visual.blockOutlineRainbowSpeed, v -> cfg.visual.blockOutlineRainbowSpeed = v, 0.5F, 20.0F, 0.5F));
         case SMALL_TOTEM -> group
            .addOption(bool("Enabled", () -> cfg.visual.enableSmallTotem, v -> cfg.visual.enableSmallTotem = v))
            .addOption(intOpt("Totem Scale %", () -> Math.round(cfg.visual.totemScale * 100.0F), v -> cfg.visual.totemScale = (float)v / 100.0F, 25, 150, 1))
            .addOption(intOpt("Totem Offset X", () -> Math.round(cfg.visual.totemOffsetX * 100.0F), v -> cfg.visual.totemOffsetX = (float)v / 100.0F, -100, 100, 1))
            .addOption(intOpt("Totem Offset Y", () -> Math.round(cfg.visual.totemOffsetY * 100.0F), v -> cfg.visual.totemOffsetY = (float)v / 100.0F, -100, 100, 1))
            .addOption(intOpt("Totem Offset Z", () -> Math.round(cfg.visual.totemOffsetZ * 100.0F), v -> cfg.visual.totemOffsetZ = (float)v / 100.0F, -100, 100, 1))
            .addOption(bool("Pop Animation Tweaks", () -> cfg.visual.totemPopTweaks, v -> cfg.visual.totemPopTweaks = v))
            .addOption(intOpt("Totem Pop Scale %", () -> cfg.visual.totemPopScalePercent, v -> cfg.visual.totemPopScalePercent = v, 25, 200, 1))
            .addOption(intOpt("Totem Pop Offset X", () -> cfg.visual.totemPopOffsetX, v -> cfg.visual.totemPopOffsetX = v, -100, 100, 1))
            .addOption(intOpt("Totem Pop Offset Y", () -> cfg.visual.totemPopOffsetY, v -> cfg.visual.totemPopOffsetY = v, -100, 100, 1))
            .addOption(intOpt("Totem Pop Offset Z", () -> cfg.visual.totemPopOffsetZ, v -> cfg.visual.totemPopOffsetZ = v, -100, 100, 1))
            .addOption(bool("Disable Pop Rotation", () -> cfg.visual.disableTotemPopRotation, v -> cfg.visual.disableTotemPopRotation = v))
            .addOption(bool("Hide Pop Animation", () -> cfg.visual.totemPopHideAnimation, v -> cfg.visual.totemPopHideAnimation = v))
            .addOption(intOpt("Pop Particles %", () -> cfg.visual.totemPopParticlesPercent, v -> cfg.visual.totemPopParticlesPercent = v, 0, 100, 1))
            .addOption(intOpt("Pop Particle Size %", () -> cfg.visual.totemPopParticleSize, v -> cfg.visual.totemPopParticleSize = v, 10, 200, 1))
            .addOption(intOpt("Pop Particle Lifetime %", () -> cfg.visual.totemPopParticleLife, v -> cfg.visual.totemPopParticleLife = v, 10, 200, 1))
            .addOption(bool("Recolor Pop Particles", () -> cfg.visual.totemRecolor, v -> cfg.visual.totemRecolor = v))
            .addOption(enumOpt("Particle Colors", () -> cfg.visual.totemRecolorMode, v -> cfg.visual.totemRecolorMode = v, TurtModConfig.TotemColorMode.class))
            .addOption(color("Particle Color 1", () -> cfg.visual.totemRecolorColor1, v -> cfg.visual.totemRecolorColor1 = v))
            .addOption(color("Particle Color 2", () -> cfg.visual.totemRecolorColor2, v -> cfg.visual.totemRecolorColor2 = v))
            .addOption(bool("Recolor My Pops", () -> cfg.visual.totemRecolorSelf, v -> cfg.visual.totemRecolorSelf = v))
            .addOption(bool("Recolor Others' Pops", () -> cfg.visual.totemRecolorOthers, v -> cfg.visual.totemRecolorOthers = v));
         case DISCORD_RPC -> group
            .addOption(bool("Enabled", () -> cfg.misc.discordRpc.enabled, v -> cfg.misc.discordRpc.enabled = v))
            .addOption(bool("Show Username", () -> cfg.misc.discordRpc.showUsername, v -> cfg.misc.discordRpc.showUsername = v))
            .addOption(bool("Show Server Name", () -> cfg.misc.discordRpc.showServerName, v -> cfg.misc.discordRpc.showServerName = v))
            .addOption(bool("Show Dimension", () -> cfg.misc.discordRpc.showDimension, v -> cfg.misc.discordRpc.showDimension = v))
            .addOption(textOpt("Top Line (empty = Playing {server})", () -> cfg.misc.discordRpc.customDetails, v -> cfg.misc.discordRpc.customDetails = v))
            .addOption(textOpt("Bottom Line ({server} {version} {name})", () -> cfg.misc.discordRpc.customState, v -> cfg.misc.discordRpc.customState = v));
         case HELD_ITEM -> group
            .addOption(bool("Held Item Tweaks", () -> cfg.visual.heldItemTweaksEnabled, v -> cfg.visual.heldItemTweaksEnabled = v))
            .addOption(intOpt("Held Item Scale %", () -> cfg.visual.heldItemScalePercent, v -> cfg.visual.heldItemScalePercent = v, 50, 150, 1))
            .addOption(bool("No Re-Equip Bob", () -> cfg.visual.heldItemNoEquipBob, v -> cfg.visual.heldItemNoEquipBob = v))
            .addOption(intOpt("Swing Speed %", () -> cfg.visual.heldItemSwingPercent, v -> cfg.visual.heldItemSwingPercent = v, 25, 300, 1))
            .addOption(bool("Custom Main Hand XYZ", () -> cfg.visual.customHeldItemSize, v -> cfg.visual.customHeldItemSize = v))
            .addOption(numOpt("Main Scale X", () -> cfg.visual.heldItemScaleX, v -> cfg.visual.heldItemScaleX = v, 0.1F, 3.0F, 0.1F))
            .addOption(numOpt("Main Scale Y", () -> cfg.visual.heldItemScaleY, v -> cfg.visual.heldItemScaleY = v, 0.1F, 3.0F, 0.1F))
            .addOption(numOpt("Main Scale Z", () -> cfg.visual.heldItemScaleZ, v -> cfg.visual.heldItemScaleZ = v, 0.1F, 3.0F, 0.1F))
            .addOption(numOpt("Main Pos X", () -> cfg.visual.heldItemPosX, v -> cfg.visual.heldItemPosX = v, -1.0F, 1.0F, 0.05F))
            .addOption(numOpt("Main Pos Y", () -> cfg.visual.heldItemPosY, v -> cfg.visual.heldItemPosY = v, -1.0F, 1.0F, 0.05F))
            .addOption(numOpt("Main Pos Z", () -> cfg.visual.heldItemPosZ, v -> cfg.visual.heldItemPosZ = v, -1.0F, 1.0F, 0.05F))
            .addOption(numOpt("Main Rotate X", () -> cfg.visual.heldItemRotX, v -> cfg.visual.heldItemRotX = v, -180.0F, 180.0F, 5.0F))
            .addOption(numOpt("Main Rotate Y", () -> cfg.visual.heldItemRotY, v -> cfg.visual.heldItemRotY = v, -180.0F, 180.0F, 5.0F))
            .addOption(numOpt("Main Rotate Z", () -> cfg.visual.heldItemRotZ, v -> cfg.visual.heldItemRotZ = v, -180.0F, 180.0F, 5.0F))
            .addOption(bool("Custom Offhand XYZ", () -> cfg.visual.customOffhandHeldItemSize, v -> cfg.visual.customOffhandHeldItemSize = v))
            .addOption(numOpt("Offhand Scale X", () -> cfg.visual.offhandHeldItemScaleX, v -> cfg.visual.offhandHeldItemScaleX = v, 0.1F, 3.0F, 0.1F))
            .addOption(numOpt("Offhand Scale Y", () -> cfg.visual.offhandHeldItemScaleY, v -> cfg.visual.offhandHeldItemScaleY = v, 0.1F, 3.0F, 0.1F))
            .addOption(numOpt("Offhand Scale Z", () -> cfg.visual.offhandHeldItemScaleZ, v -> cfg.visual.offhandHeldItemScaleZ = v, 0.1F, 3.0F, 0.1F))
            .addOption(numOpt("Offhand Pos X", () -> cfg.visual.offhandHeldItemPosX, v -> cfg.visual.offhandHeldItemPosX = v, -1.0F, 1.0F, 0.05F))
            .addOption(numOpt("Offhand Pos Y", () -> cfg.visual.offhandHeldItemPosY, v -> cfg.visual.offhandHeldItemPosY = v, -1.0F, 1.0F, 0.05F))
            .addOption(numOpt("Offhand Pos Z", () -> cfg.visual.offhandHeldItemPosZ, v -> cfg.visual.offhandHeldItemPosZ = v, -1.0F, 1.0F, 0.05F))
            .addOption(numOpt("Offhand Rotate X", () -> cfg.visual.offhandHeldItemRotX, v -> cfg.visual.offhandHeldItemRotX = v, -180.0F, 180.0F, 5.0F))
            .addOption(numOpt("Offhand Rotate Y", () -> cfg.visual.offhandHeldItemRotY, v -> cfg.visual.offhandHeldItemRotY = v, -180.0F, 180.0F, 5.0F))
            .addOption(numOpt("Offhand Rotate Z", () -> cfg.visual.offhandHeldItemRotZ, v -> cfg.visual.offhandHeldItemRotZ = v, -180.0F, 180.0F, 5.0F));
         case ARMOR_HUD -> group
            .addOption(bool("Enabled", () -> cfg.hud.movableArmorHud, v -> cfg.hud.movableArmorHud = v))
            .addOption(bool("Vertical", () -> cfg.hud.armorHudVertical, v -> cfg.hud.armorHudVertical = v))
            .addOption(enumOpt("Style", () -> cfg.hud.armorHudStyle, v -> {
               cfg.hud.armorHudStyle = v;
               cfg.hud.armorHudHotbarStyle = v == TurtModConfig.ArmorHudStyle.HOTBAR;
            }, TurtModConfig.ArmorHudStyle.class))
            .addOption(enumOpt("Side", () -> cfg.hud.armorHudSide, v -> cfg.hud.armorHudSide = v, TurtModConfig.ArmorHudSide.class))
            .addOption(bool("Split Around Hotbar", () -> cfg.hud.armorHudSplit, v -> cfg.hud.armorHudSplit = v))
            .addOption(bool("Arrow Count", () -> cfg.hud.armorHudArrowCount, v -> cfg.hud.armorHudArrowCount = v))
            .addOption(bool("Free Inventory Slots", () -> cfg.hud.armorHudFreeSlots, v -> cfg.hud.armorHudFreeSlots = v))
            .addOption(bool("Show Helmet", () -> cfg.hud.armorHudShowHelmet, v -> cfg.hud.armorHudShowHelmet = v))
            .addOption(bool("Show Chestplate", () -> cfg.hud.armorHudShowChest, v -> cfg.hud.armorHudShowChest = v))
            .addOption(bool("Show Leggings", () -> cfg.hud.armorHudShowLegs, v -> cfg.hud.armorHudShowLegs = v))
            .addOption(bool("Show Boots", () -> cfg.hud.armorHudShowBoots, v -> cfg.hud.armorHudShowBoots = v))
            .addOption(intOpt("Gap Between Pieces", () -> cfg.hud.armorHudGap, v -> cfg.hud.armorHudGap = v, -1, 12, 1))
            .addOption(bool("Reverse Order", () -> cfg.hud.armorHudReverse, v -> cfg.hud.armorHudReverse = v))
            .addOption(enumOpt("Durability Mode", () -> cfg.hud.armorHudDurabilityMode, v -> {
               cfg.hud.armorHudDurabilityMode = v;
               cfg.hud.armorHudShowDurability = v != TurtModConfig.ArmorHudDurabilityMode.OFF;
            }, TurtModConfig.ArmorHudDurabilityMode.class))
            .addOption(bool("Show Main Hand", () -> cfg.hud.armorHudShowMainHand, v -> cfg.hud.armorHudShowMainHand = v))
            .addOption(bool("Show Offhand", () -> cfg.hud.armorHudShowOffhand, v -> cfg.hud.armorHudShowOffhand = v))
            .addOption(bool("Low Durability Warning", () -> cfg.hud.armorHudWarnings, v -> cfg.hud.armorHudWarnings = v))
            .addOption(bool("Text Color at Full Durability", () -> cfg.hud.armorHudFullDurabilityTextColor, v -> cfg.hud.armorHudFullDurabilityTextColor = v))
            .addOption(intOpt("Warning Threshold %", () -> cfg.hud.armorHudWarningThresholdPercent, v -> cfg.hud.armorHudWarningThresholdPercent = v, 1, 100, 1))
            .addOption(intOpt("Scale %", () -> cfg.hud.armorHudScalePercent, v -> cfg.hud.armorHudScalePercent = v, 50, 300, 1))
            .addOption(bool("Keep Offhand Space", () -> cfg.hud.armorHudReserveOffhandSpace, v -> cfg.hud.armorHudReserveOffhandSpace = v))
            .addOption(bool("Hide When No Armor", () -> cfg.hud.armorHudHideNoArmor, v -> cfg.hud.armorHudHideNoArmor = v))
            .addOption(bool("Hide Empty Slots (pieces you aren't wearing)", () -> cfg.hud.armorHudHideEmptySlots, v -> cfg.hud.armorHudHideEmptySlots = v))
            .addOption(bool("Warning Sound", () -> cfg.hud.armorHudWarnSound, v -> cfg.hud.armorHudWarnSound = v))
            .addOption(intOpt("Warning Volume %", () -> cfg.hud.armorHudWarnVolume, v -> cfg.hud.armorHudWarnVolume = v, 0, 100, 1))
            .addOption(intOpt("Warning Icon Shake", () -> cfg.hud.armorHudShake, v -> cfg.hud.armorHudShake = v, 0, 6, 1));
         case LOCATOR_BAR -> group
            .addOption(bool("Enabled", () -> cfg.visual.locatorHeads, v -> cfg.visual.locatorHeads = v))
            .addOption(bool("Show Names", () -> cfg.visual.locatorNames, v -> cfg.visual.locatorNames = v))
            .addOption(bool("Show Distance", () -> cfg.visual.locatorDistance, v -> cfg.visual.locatorDistance = v))
            .addOption(bool("Fade Far Players", () -> cfg.visual.locatorFadeFar, v -> cfg.visual.locatorFadeFar = v));
         case EFFECT_TIMERS -> group
            .addOption(bool("Enabled", () -> cfg.hud.vanillaEffectTimers, v -> cfg.hud.vanillaEffectTimers = v))
            .addOption(bool("Show Level (II, III)", () -> cfg.hud.effectTimerLevel, v -> cfg.hud.effectTimerLevel = v))
            .addOption(intOpt("Text Size %", () -> cfg.hud.effectTimerSizePercent, v -> cfg.hud.effectTimerSizePercent = v, 40, 100, 1))
            .addOption(color("Text Color", () -> cfg.hud.effectTimerColor, v -> cfg.hud.effectTimerColor = v, GradientKeys.EFFECT_TIMER))
            .addOption(bool("Red When Ending (under 10s)", () -> cfg.hud.effectTimerWarn, v -> cfg.hud.effectTimerWarn = v))
            .addOption(bool("Time Left Bar", () -> cfg.hud.effectTimerBar, v -> cfg.hud.effectTimerBar = v))
            .addOption(bool("Time Inside The Icon", () -> cfg.hud.effectTimerInside, v -> cfg.hud.effectTimerInside = v))
            .addOption(bool("Bar At The Top", () -> cfg.hud.effectTimerBarTop, v -> cfg.hud.effectTimerBarTop = v))
            .addOption(bool("Bar: Own Colour", () -> cfg.hud.effectTimerBarOwnColor, v -> cfg.hud.effectTimerBarOwnColor = v))
            .addOption(color("Bar Colour", () -> cfg.hud.effectTimerBarColor, v -> cfg.hud.effectTimerBarColor = v))
            .addOption(bool("No Timer On Beacon / Infinite Effects", () -> cfg.hud.effectTimerHideAmbient, v -> cfg.hud.effectTimerHideAmbient = v));
         case POTION_HUD -> group
            .addOption(bool("Blink When Ending", () -> cfg.hud.potionBlinkWhenEnding, v -> cfg.hud.potionBlinkWhenEnding = v))
            .addOption(bool("Time Left Bar", () -> cfg.hud.potionTimeBar, v -> cfg.hud.potionTimeBar = v))
            .addOption(bool("Enabled", () -> cfg.hud.movablePotionHud, v -> cfg.hud.movablePotionHud = v))
            .addOption(enumOpt("Style", () -> cfg.hud.potionHudStyle, v -> cfg.hud.potionHudStyle = v, TurtModConfig.PotionHudStyle.class))
            .addOption(enumOpt("Sort By", () -> cfg.hud.potionSortMode, v -> cfg.hud.potionSortMode = v, TurtModConfig.PotionSortMode.class))
            .addOption(bool("Horizontal Layout", () -> cfg.hud.potionHudHorizontal, v -> cfg.hud.potionHudHorizontal = v))
            .addOption(intOpt("Columns", () -> cfg.hud.potionHudColumns, v -> cfg.hud.potionHudColumns = v, 1, 4, 1))
            .addOption(intOpt("Gap Between Effects", () -> cfg.hud.potionGap, v -> cfg.hud.potionGap = v, -2, 16, 1))
            .addOption(bool("Show Flags", () -> cfg.hud.potionShowFlags, v -> cfg.hud.potionShowFlags = v))
            .addOption(bool("Compact Timer", () -> cfg.hud.potionTimerCompact, v -> cfg.hud.potionTimerCompact = v))
            .addOption(bool("Clock Timer (1:30)", () -> cfg.hud.potionTimerClock, v -> cfg.hud.potionTimerClock = v))
            .addOption(intOpt("Scale %", () -> cfg.hud.potionHudScalePercent, v -> cfg.hud.potionHudScalePercent = v, 50, 300, 1))
            .addOption(bool("Hide Beacon / Infinite Effects", () -> cfg.hud.potionHideAmbient, v -> cfg.hud.potionHideAmbient = v))
            .addOption(enumOpt("Vanilla: Frame", () -> cfg.hud.potionFrame, v -> cfg.hud.potionFrame = v, TurtModConfig.PotionFrame.class))
            .addOption(enumOpt("Vanilla: Level Position", () -> cfg.hud.potionLevelPos, v -> cfg.hud.potionLevelPos = v, TurtModConfig.PotionLabelPos.class))
            .addOption(enumOpt("Vanilla: Timer Position", () -> cfg.hud.potionTimerPos, v -> cfg.hud.potionTimerPos = v, TurtModConfig.PotionLabelPos.class))
            .addOption(intOpt("Vanilla: Label Size %", () -> cfg.hud.potionLabelScale, v -> cfg.hud.potionLabelScale = v, 40, 100, 1))
            .addOption(color("Vanilla: Label Color", () -> cfg.hud.potionLabelColor, v -> cfg.hud.potionLabelColor = v))
            .addOption(bool("Vanilla: Label Shadow", () -> cfg.hud.potionLabelShadow, v -> cfg.hud.potionLabelShadow = v))
            .addOption(bool("Vanilla: Label Background", () -> cfg.hud.potionLabelBackground, v -> cfg.hud.potionLabelBackground = v))
            .addOption(intOpt("Warn Below (seconds)", () -> cfg.hud.potionWarnSeconds, v -> cfg.hud.potionWarnSeconds = v, 0, 120, 1))
            .addOption(color("Warn Color", () -> cfg.hud.potionWarnColor, v -> cfg.hud.potionWarnColor = v))
            .addOption(bool("Beacon Effect Timers", () -> cfg.hud.potionBeaconTimers, v -> cfg.hud.potionBeaconTimers = v))
            .addOption(enumOpt("Bar Color", () -> cfg.hud.potionBarColorMode, v -> cfg.hud.potionBarColorMode = v, TurtModConfig.PotionBarColor.class))
            .addOption(enumOpt("Bar Direction", () -> cfg.hud.potionBarDirection, v -> cfg.hud.potionBarDirection = v, TurtModConfig.PotionBarDirection.class));
         case FPS_PING -> group
            .addOption(bool("FPS HUD", () -> cfg.hud.minimalFpsPingOverlay, v -> cfg.hud.minimalFpsPingOverlay = v))
            .addOption(bool("Ping HUD", () -> cfg.hud.pingHudEnabled, v -> cfg.hud.pingHudEnabled = v))
            .addOption(bool("Color-Coded FPS", () -> cfg.hud.fpsColorCoded, v -> cfg.hud.fpsColorCoded = v))
            .addOption(bool("Show 1% Lows", () -> cfg.hud.fpsShowLows, v -> cfg.hud.fpsShowLows = v))
            .addOption(bool("Ping Signal Bars", () -> cfg.hud.pingBars, v -> cfg.hud.pingBars = v))
            .addOption(textOpt("Text (%d = ping)", () -> cfg.hud.pingHudFormat, v -> cfg.hud.pingHudFormat = v))
            .addOption(bool("Ping Spike Flash", () -> cfg.hud.pingSpikeFlash, v -> cfg.hud.pingSpikeFlash = v))
            .addOption(intOpt("FPS Scale %", () -> cfg.hud.overlayScalePercent, v -> cfg.hud.overlayScalePercent = v, 50, 300, 1))
            .addOption(intOpt("Ping Scale %", () -> cfg.hud.pingHudScalePercent, v -> cfg.hud.pingHudScalePercent = v, 50, 300, 1))
            .addOption(bool("Background", () -> cfg.hud.fpsPingShowBackground, v -> cfg.hud.fpsPingShowBackground = v));
         case COMBAT_INFO -> group
            .addOption(bool("Combo Counter", () -> cfg.hud.combatCombo, v -> cfg.hud.combatCombo = v))
            .addOption(bool("Mace: Estimated Hit + POP Marker", () -> cfg.hud.combatMaceEstimate, v -> cfg.hud.combatMaceEstimate = v))
            .addOption(bool("Axe Then Mace Hint (shield down, swap now)", () -> cfg.visual.axeMaceHint, v -> cfg.visual.axeMaceHint = v))
            .addOption(bool("Session Stats (hits, accuracy, damage)", () -> cfg.hud.combatStats, v -> cfg.hud.combatStats = v))
            .addOption(bool("Hit & Kill Sounds", () -> cfg.combat.hitSounds, v -> cfg.combat.hitSounds = v))
            .addOption(button("Reset Session Stats", com.turtmod.combat.PvpTracker::reset))
            .addOption(bool("Enabled", () -> cfg.hud.combatInfo, v -> cfg.hud.combatInfo = v))
            .addOption(bool("Fall Meter (Mace)", () -> cfg.hud.combatFallMeter, v -> cfg.hud.combatFallMeter = v))
            .addOption(bool("Target Distance", () -> cfg.hud.combatTargetDistance, v -> cfg.hud.combatTargetDistance = v))
            .addOption(bool("Spear Charge", () -> cfg.hud.combatSpear, v -> cfg.hud.combatSpear = v))
            .addOption(intOpt("Size %", () -> cfg.hud.combatInfoScalePercent, v -> cfg.hud.combatInfoScalePercent = v, 50, 300, 1));
         case OLD_ANIMATIONS -> group
            .addOption(bool("Enabled", () -> cfg.visual.oldAnimEnabled, v -> cfg.visual.oldAnimEnabled = v))
            .addOption(enumOpt("Preset", () -> cfg.visual.oldAnimPreset, v -> com.turtmod.visual.OldAnimations.applyPreset(cfg.visual, v), TurtModConfig.OldAnimPreset.class))
            .addOption(bool("Block-Hit (swing while using an item)", () -> cfg.visual.oldBlockHit, v -> { cfg.visual.oldBlockHit = v; cfg.visual.oldAnimPreset = TurtModConfig.OldAnimPreset.CUSTOM; }))
            .addOption(bool("Block-Hit: Keep Swinging While Held (not just on blocks)", () -> cfg.visual.oldBlockHitAir, v -> { cfg.visual.oldBlockHitAir = v; cfg.visual.oldAnimPreset = TurtModConfig.OldAnimPreset.CUSTOM; }))
            .addOption(bool("Old Sword Block Pose (servers with sword blocking)", () -> cfg.visual.oldSwordBlock, v -> { cfg.visual.oldSwordBlock = v; cfg.visual.oldAnimPreset = TurtModConfig.OldAnimPreset.CUSTOM; }))
            .addOption(bool("Shield + Sword Shows The Sword Block (hides the shield)", () -> cfg.visual.oldShieldSword, v -> { cfg.visual.oldShieldSword = v; cfg.visual.oldAnimPreset = TurtModConfig.OldAnimPreset.CUSTOM; }))
            .addOption(bool("Sword Block Without A Shield (looks only)", () -> cfg.visual.oldFakeSwordBlock, v -> { cfg.visual.oldFakeSwordBlock = v; cfg.visual.oldAnimPreset = TurtModConfig.OldAnimPreset.CUSTOM; }))
            .addOption(bool("1.7 Item Positions", () -> cfg.visual.oldItemPositions, v -> { cfg.visual.oldItemPositions = v; cfg.visual.oldAnimPreset = TurtModConfig.OldAnimPreset.CUSTOM; }))
            .addOption(enumOpt("Sneak Camera", () -> cfg.visual.oldSneak, v -> { cfg.visual.oldSneak = v; cfg.visual.oldAnimPreset = TurtModConfig.OldAnimPreset.CUSTOM; }, TurtModConfig.OldVersion.class))
            .addOption(enumOpt("Equip Animation", () -> cfg.visual.oldEquip, v -> { cfg.visual.oldEquip = v; cfg.visual.oldAnimPreset = TurtModConfig.OldAnimPreset.CUSTOM; }, TurtModConfig.OldVersion.class))
            .addOption(bool("Swing On Missed Clicks", () -> cfg.visual.oldMissSwing, v -> { cfg.visual.oldMissSwing = v; cfg.visual.oldAnimPreset = TurtModConfig.OldAnimPreset.CUSTOM; }))
            .addOption(bool("No Swing When Using Items", () -> cfg.visual.oldNoUseSwing, v -> { cfg.visual.oldNoUseSwing = v; cfg.visual.oldAnimPreset = TurtModConfig.OldAnimPreset.CUSTOM; }))
            .addOption(bool("No Swing When Dropping", () -> cfg.visual.oldNoDropSwing, v -> { cfg.visual.oldNoDropSwing = v; cfg.visual.oldAnimPreset = TurtModConfig.OldAnimPreset.CUSTOM; }))
            .addOption(bool("Old Glint Speed", () -> cfg.visual.oldGlintSpeed, v -> { cfg.visual.oldGlintSpeed = v; cfg.visual.oldAnimPreset = TurtModConfig.OldAnimPreset.CUSTOM; }))
            .addOption(bool("Old Backwards Walking (body turns sideways)", () -> cfg.visual.oldBackwardsWalk, v -> { cfg.visual.oldBackwardsWalk = v; cfg.visual.oldAnimPreset = TurtModConfig.OldAnimPreset.CUSTOM; }))
            .addOption(bool("Head Snap On Other Players", () -> cfg.visual.oldHeadSnap, v -> { cfg.visual.oldHeadSnap = v; cfg.visual.oldAnimPreset = TurtModConfig.OldAnimPreset.CUSTOM; }))
            .addOption(bool("Free Head While Blocking", () -> cfg.visual.oldBlockingHead, v -> { cfg.visual.oldBlockingHead = v; cfg.visual.oldAnimPreset = TurtModConfig.OldAnimPreset.CUSTOM; }))
            .addOption(enumOpt("Blocking Arm (third person)", () -> cfg.visual.oldBlockingArm, v -> { cfg.visual.oldBlockingArm = v; cfg.visual.oldAnimPreset = TurtModConfig.OldAnimPreset.CUSTOM; }, TurtModConfig.OldVersion.class))
            .addOption(bool("Old Hurt Tilt Timing", () -> cfg.visual.oldHurtTilt, v -> { cfg.visual.oldHurtTilt = v; cfg.visual.oldAnimPreset = TurtModConfig.OldAnimPreset.CUSTOM; }))
            .addOption(bool("Camera Tilt When Falling (view bobbing)", () -> cfg.visual.oldFallTilt, v -> { cfg.visual.oldFallTilt = v; cfg.visual.oldAnimPreset = TurtModConfig.OldAnimPreset.CUSTOM; }))
            .addOption(bool("2D Dropped Items", () -> cfg.visual.oldFlatDrops, v -> { cfg.visual.oldFlatDrops = v; cfg.visual.oldAnimPreset = TurtModConfig.OldAnimPreset.CUSTOM; }))
            .addOption(bool("Old Cape Movement", () -> cfg.visual.oldCape, v -> { cfg.visual.oldCape = v; cfg.visual.oldAnimPreset = TurtModConfig.OldAnimPreset.CUSTOM; }))
            .addOption(bool("1.7 Third-Person Items", () -> cfg.visual.oldItemPositions3P, v -> { cfg.visual.oldItemPositions3P = v; cfg.visual.oldAnimPreset = TurtModConfig.OldAnimPreset.CUSTOM; }));
         case ENCHANT_GLINT -> group
            .addOption(bool("Enabled", () -> cfg.visual.glintColorOn, v -> cfg.visual.glintColorOn = v))
            .addOption(bool("Old Armour Glint (before 1.19.4)", () -> cfg.visual.oldGlint, v -> {
               if (cfg.visual.oldGlint == v) return;
               cfg.visual.oldGlint = v;
               if (ConfigManager.isMuted()) return;   // the menu's switch probe on a copy: no reload
               net.minecraft.class_310 mc = net.minecraft.class_310.method_1551();
               if (mc != null && mc.field_1687 != null || mc != null && mc.field_1755 != null) mc.method_1521();   // textures reload to apply
            }))
            .addOption(bool("Potion Glint", () -> cfg.visual.potionGlint, v -> cfg.visual.potionGlint = v))
            .addOption(bool("Old Potion Colours (before 1.19.4)", () -> cfg.visual.oldPotionColors, v -> cfg.visual.oldPotionColors = v))
            .addOption(bool("Custom Colour", () -> cfg.visual.glintCustomColor, v -> cfg.visual.glintCustomColor = v))
            .addOption(color("Glint Color", () -> cfg.visual.glintColor, v -> cfg.visual.glintColor = v))
            .addOption(enumOpt("Style", () -> cfg.visual.glintPattern, v -> cfg.visual.glintPattern = v, TurtModConfig.GlintPattern.class))
            .addOption(color("Second Colour (Two Colours)", () -> cfg.visual.glintColor2, v -> cfg.visual.glintColor2 = v))
            .addOption(button("Glint speed and strength are in vanilla Options > Accessibility.", () -> { }));
         case COOLDOWNS -> group
            .addOption(bool("Enabled", () -> cfg.hud.cooldownsHud, v -> cfg.hud.cooldownsHud = v))
            .addOption(bool("Edge Style (time runs round the border)", () -> cfg.hud.cooldownsCircle, v -> cfg.hud.cooldownsCircle = v))
            .addOption(intOpt("Size %", () -> cfg.hud.cooldownsScalePercent, v -> cfg.hud.cooldownsScalePercent = v, 50, 300, 1));
         case SLOT_LOCK -> group
            .addOption(bool("Enabled", () -> cfg.hud.slotLockEnabled, v -> cfg.hud.slotLockEnabled = v))
            .addOption(bool("Lock With Alt + Click", () -> cfg.hud.slotLockAltClick, v -> cfg.hud.slotLockAltClick = v))
            .addOption(bool("Lock Icon On Hotbar", () -> cfg.hud.slotLockHotbarIcon, v -> cfg.hud.slotLockHotbarIcon = v))
            .addOption(bool("Lock Sound", () -> cfg.hud.slotLockSound, v -> cfg.hud.slotLockSound = v))
            .addOption(button("Unlock All Slots (This Server)", () -> {
               cfg.visual.lockedSlots.remove(net.minecraft.class_310.method_1551().method_1558() != null
                  && net.minecraft.class_310.method_1551().method_1558().field_3761 != null
                  ? net.minecraft.class_310.method_1551().method_1558().field_3761.toLowerCase(java.util.Locale.ROOT) : "singleplayer");
               ConfigManager.save(cfg);
            }));
         case MEDIA_PLAYER -> group
            .addOption(bool("Enabled", () -> cfg.hud.mediaPlayer, v -> cfg.hud.mediaPlayer = v))
            .addOption(enumOpt("Style", () -> cfg.hud.mediaStyle, v -> cfg.hud.mediaStyle = v, TurtModConfig.MediaStyle.class))
            .addOption(bool("Album Art", () -> cfg.hud.mediaShowArt, v -> cfg.hud.mediaShowArt = v))
            .addOption(bool("Show Which App Is Playing", () -> cfg.hud.mediaShowApp, v -> cfg.hud.mediaShowApp = v))
            .addOption(textOpt("Ignore Apps (comma separated, e.g. chrome, edge)", () -> cfg.hud.mediaIgnoreApps, v -> cfg.hud.mediaIgnoreApps = v))
            .addOption(bool("Progress Bar", () -> cfg.hud.mediaShowProgress, v -> cfg.hud.mediaShowProgress = v))
            .addOption(intOpt("Size %", () -> cfg.hud.mediaHudScalePercent, v -> cfg.hud.mediaHudScalePercent = v, 50, 300, 1))
            .addOption(bool("Lyrics", () -> cfg.hud.mediaLyrics, v -> cfg.hud.mediaLyrics = v))
            .addOption(enumOpt("Lyrics Style", () -> cfg.hud.lyricsStyle, v -> cfg.hud.lyricsStyle = v, TurtModConfig.LyricsStyle.class))
            .addOption(bool("Next Line", () -> cfg.hud.mediaLyricsNext, v -> cfg.hud.mediaLyricsNext = v))
            .addOption(bool("Highlight In Album Colour", () -> cfg.hud.lyricsCoverHighlight, v -> cfg.hud.lyricsCoverHighlight = v))
            .addOption(bool("Bar: Capsule Under Sung Word", () -> cfg.hud.lyricsCapsule, v -> cfg.hud.lyricsCapsule = v))
            .addOption(bool("Bar: Progress Line", () -> cfg.hud.lyricsProgress, v -> cfg.hud.lyricsProgress = v))
            .addOption(enumOpt("Bar: Icon", () -> cfg.hud.lyricsIcon, v -> cfg.hud.lyricsIcon = v, TurtModConfig.LyricsIcon.class))
            .addOption(bool("Background", () -> cfg.hud.mediaLyricsBg, v -> cfg.hud.mediaLyricsBg = v))
            .addOption(intOpt("Lyrics Timing (ms)", com.turtmod.media.LyricsManager::offset, com.turtmod.media.LyricsManager::setOffset, -3000, 3000, 100));
         case BOW_BOOST -> group
            .addOption(bool("Enabled", () -> cfg.hud.bowBoostTrainer, v -> cfg.hud.bowBoostTrainer = v))
            .addOption(bool("Crosshair Cue", () -> cfg.hud.bowBoostCrosshairGuide, v -> cfg.hud.bowBoostCrosshairGuide = v))
            .addOption(bool("Sound", () -> cfg.hud.bowBoostSound, v -> cfg.hud.bowBoostSound = v))
            .addOption(bool("Show Result", () -> cfg.hud.bowBoostGrades, v -> cfg.hud.bowBoostGrades = v))
            .addOption(intOpt("Size %", () -> cfg.hud.bowBoostHudScalePercent, v -> cfg.hud.bowBoostHudScalePercent = v, 50, 300, 1));
         case REACH -> group
            .addOption(bool("Enabled", () -> cfg.hud.reachDisplay, v -> cfg.hud.reachDisplay = v))
            .addOption(bool("Reach Type Tag", () -> cfg.hud.reachShowTypeTag, v -> cfg.hud.reachShowTypeTag = v))
            .addOption(bool("Reach Entity Name", () -> cfg.hud.reachShowEntityName, v -> cfg.hud.reachShowEntityName = v))
            .addOption(intOpt("Reach Decimals", () -> cfg.hud.reachDecimals, v -> cfg.hud.reachDecimals = v, 0, 3, 1))
            .addOption(enumOpt("Format", () -> cfg.hud.reachFormat, v -> cfg.hud.reachFormat = v, TurtModConfig.ReachFormat.class))
            .addOption(bool("Colour By Distance", () -> cfg.hud.reachColorByDistance, v -> cfg.hud.reachColorByDistance = v))
            .addOption(bool("Keep Last Distance", () -> cfg.hud.reachKeepLast, v -> cfg.hud.reachKeepLast = v))
            .addOption(bool("Background", () -> cfg.hud.reachShowBackground, v -> cfg.hud.reachShowBackground = v))
            .addOption(bool("Track Nearest Player", () -> cfg.hud.reachTrackNearestPlayer, v -> cfg.hud.reachTrackNearestPlayer = v))
            .addOption(intOpt("Search Distance", () -> cfg.hud.reachMaxSearchDistance, v -> cfg.hud.reachMaxSearchDistance = v, 3, 16, 1))
            .addOption(intOpt("Show For (ticks)", () -> cfg.hud.reachDisplayTicks, v -> cfg.hud.reachDisplayTicks = v, 10, 200, 1))
            .addOption(bool("Show Average", () -> cfg.hud.reachShowAverage, v -> cfg.hud.reachShowAverage = v));
         case KEYSTROKES -> group
            .addOption(bool("Smooth Press", () -> cfg.hud.keystrokesSmoothPress, v -> cfg.hud.keystrokesSmoothPress = v))
            .addOption(intOpt("Release Fade (ms)", () -> cfg.hud.keystrokesFadeMs, v -> cfg.hud.keystrokesFadeMs = v, 10, 500, 1))
            .addOption(bool("Arrows Instead Of WASD", () -> cfg.hud.keystrokesArrows, v -> cfg.hud.keystrokesArrows = v))
            .addOption(intOpt("Gap Between Keys", () -> cfg.hud.keystrokesGap, v -> cfg.hud.keystrokesGap = v, 0, 8, 1))
            .addOption(bool("Show WASD", () -> cfg.hud.keystrokesShowWasd, v -> cfg.hud.keystrokesShowWasd = v))
            .addOption(bool("Show Space Bar", () -> cfg.hud.keystrokesShowSpace, v -> cfg.hud.keystrokesShowSpace = v))
            .addOption(bool("Show Mouse Buttons", () -> cfg.hud.keystrokesShowMouse, v -> cfg.hud.keystrokesShowMouse = v))
            .addOption(bool("Show Sneak Key", () -> cfg.hud.keystrokesShowSneak, v -> cfg.hud.keystrokesShowSneak = v))
            .addOption(enumOpt("Extra Key", () -> cfg.hud.keystrokesExtraKey, v -> cfg.hud.keystrokesExtraKey = v, TurtModConfig.KeystrokeExtra.class))
            .addOption(bool("Enabled", () -> cfg.hud.keystrokesHud, v -> cfg.hud.keystrokesHud = v))
            .addOption(bool("Show CPS", () -> cfg.hud.keystrokesShowCps, v -> cfg.hud.keystrokesShowCps = v))
            .addOption(bool("Custom Pressed Color", () -> cfg.hud.keystrokesUsePressedColor, v -> cfg.hud.keystrokesUsePressedColor = v))
            .addOption(color("Pressed Color", () -> cfg.hud.keystrokesPressedColor, v -> cfg.hud.keystrokesPressedColor = v, GradientKeys.KEYSTROKES_PRESSED))
            .addOption(color("Pressed Text Color", () -> cfg.hud.keystrokesPressedTextColor, v -> cfg.hud.keystrokesPressedTextColor = v, GradientKeys.KEYSTROKES_PRESSED_TEXT))
            .addOption(intOpt("Scale %", () -> cfg.hud.keystrokesHudScalePercent, v -> cfg.hud.keystrokesHudScalePercent = v, 50, 300, 1));
         case CPS_COUNTER -> group
            .addOption(bool("Enabled", () -> cfg.hud.cpsCounterHud, v -> cfg.hud.cpsCounterHud = v))
            .addOption(bool("Show Both", () -> cfg.hud.cpsShowBoth, v -> cfg.hud.cpsShowBoth = v))
            .addOption(bool("Show Background", () -> cfg.hud.cpsShowBackground, v -> cfg.hud.cpsShowBackground = v))
            .addOption(bool("Rainbow Text", () -> cfg.hud.cpsRainbow, v -> cfg.hud.cpsRainbow = v))
            .addOption(intOpt("Scale %", () -> cfg.hud.cpsCounterScalePercent, v -> cfg.hud.cpsCounterScalePercent = v, 50, 300, 1))
            .addOption(bool("Right Click Only", () -> cfg.hud.cpsShowRightClick, v -> cfg.hud.cpsShowRightClick = v))
            .addOption(bool("Show Peak CPS", () -> cfg.hud.cpsShowMax, v -> cfg.hud.cpsShowMax = v));
         case SPRINT_HUD -> group
            .addOption(bool("Enabled", () -> cfg.hud.toggleSprintHud, v -> cfg.hud.toggleSprintHud = v))
            .addOption(enumOpt("Style", () -> cfg.hud.sprintDisplayStyle, v -> cfg.hud.sprintDisplayStyle = v, TurtModConfig.SprintDisplayStyle.class))
            .addOption(bool("Show Sneaking", () -> cfg.hud.sprintShowSneaking, v -> cfg.hud.sprintShowSneaking = v))
            .addOption(textOpt("Text While Sprinting (empty = default)", () -> cfg.hud.sprintTextSprinting, v -> cfg.hud.sprintTextSprinting = v))
            .addOption(textOpt("Text While Not Sprinting", () -> cfg.hud.sprintTextIdle, v -> cfg.hud.sprintTextIdle = v))
            .addOption(textOpt("Text While Sneaking", () -> cfg.hud.sprintTextSneak, v -> cfg.hud.sprintTextSneak = v))
            .addOption(textOpt("Text While Swimming", () -> cfg.hud.sprintTextSwim, v -> cfg.hud.sprintTextSwim = v))
            .addOption(bool("Show Swimming", () -> cfg.hud.sprintShowSwimming, v -> cfg.hud.sprintShowSwimming = v))
            .addOption(intOpt("Scale %", () -> cfg.hud.toggleSprintHudScalePercent, v -> cfg.hud.toggleSprintHudScalePercent = v, 50, 300, 1))
            .addOption(bool("Background", () -> cfg.hud.sprintShowBackground, v -> cfg.hud.sprintShowBackground = v))
            .addOption(bool("Keep Toggle Sprint After Respawn", () -> cfg.misc.sprintFix, v -> cfg.misc.sprintFix = v))
            .addOption(bool("Keep Toggle Sneak Too", () -> cfg.misc.sprintFixSneak, v -> cfg.misc.sprintFixSneak = v))
            .addOption(bool("No Double-Tap W Sprint", () -> cfg.misc.sprintNoDoubleTap, v -> cfg.misc.sprintNoDoubleTap = v))
            .addOption(bool("Stop Sneaking When Flying", () -> cfg.misc.sprintUnsneakFlying, v -> cfg.misc.sprintUnsneakFlying = v))
            .addOption(intOpt("Creative Fly Boost %", () -> cfg.misc.sprintFlyBoost, v -> cfg.misc.sprintFlyBoost = v, 100, 400, 1));
         case INVENTORY_HUD -> group
            .addOption(bool("Enabled", () -> cfg.hud.inventoryHudEnabled, v -> cfg.hud.inventoryHudEnabled = v))
            .addOption(bool("Show Background", () -> cfg.hud.inventoryHudBackground, v -> cfg.hud.inventoryHudBackground = v))
            .addOption(bool("Hide When Empty", () -> cfg.hud.inventoryHudHideEmpty, v -> cfg.hud.inventoryHudHideEmpty = v))
            .addOption(intOpt("Scale %", () -> cfg.hud.inventoryHudScalePercent, v -> cfg.hud.inventoryHudScalePercent = v, 50, 150, 1));
         case CUSTOM_HITBOXES -> addHitboxOptions(group, cfg);
         case SCOREBOARD -> group
            .addOption(bool("Enabled", () -> cfg.visual.scoreboardTweaksEnabled, v -> cfg.visual.scoreboardTweaksEnabled = v))
            .addOption(bool("Hide Scoreboard", () -> cfg.visual.hideScoreboard, v -> cfg.visual.hideScoreboard = v))
            .addOption(bool("Hide Numbers", () -> cfg.visual.scoreboardHideNumbers, v -> cfg.visual.scoreboardHideNumbers = v))
            .addOption(bool("Only When Just 1, 2, 3...", () -> cfg.visual.scoreboardHideOnlySequential, v -> cfg.visual.scoreboardHideOnlySequential = v))
            .addOption(bool("Hide While F3 Is Open", () -> cfg.visual.scoreboardHideWithF3, v -> cfg.visual.scoreboardHideWithF3 = v))
            .addOption(bool("Hide Title", () -> cfg.visual.scoreboardHideTitle, v -> cfg.visual.scoreboardHideTitle = v))
            .addOption(bool("Own Title Background", () -> cfg.visual.scoreboardTitleBgOn, v -> cfg.visual.scoreboardTitleBgOn = v))
            .addOption(color("Title Background Colour", () -> cfg.visual.scoreboardTitleBgColor, v -> cfg.visual.scoreboardTitleBgColor = v))
            .addOption(intOpt("Show Only After A Change (s, 0 = always; Tab shows it)", () -> cfg.visual.scoreboardShowSeconds, v -> cfg.visual.scoreboardShowSeconds = v, 0, 30, 1))
            .addOption(bool("Hide Background", () -> cfg.visual.scoreboardHideBackground, v -> cfg.visual.scoreboardHideBackground = v))
            .addOption(bool("Own Background Color", () -> cfg.visual.scoreboardCustomBg, v -> cfg.visual.scoreboardCustomBg = v))
            .addOption(color("Background Color", () -> cfg.visual.scoreboardBgColor, v -> cfg.visual.scoreboardBgColor = v, GradientKeys.SCOREBOARD_BG))
            .addOption(bool("Number Color", () -> cfg.visual.scoreboardNumberColorOn, v -> cfg.visual.scoreboardNumberColorOn = v))
            .addOption(color("Numbers", () -> cfg.visual.scoreboardNumberColor, v -> cfg.visual.scoreboardNumberColor = v))
            .addOption(bool("No Text Shadow", () -> cfg.visual.scoreboardNoShadow, v -> cfg.visual.scoreboardNoShadow = v))
            .addOption(intOpt("Scale %", () -> cfg.visual.scoreboardScalePercent, v -> cfg.visual.scoreboardScalePercent = v, 30, 200, 1))
            .addOption(intOpt("Offset X", () -> cfg.visual.scoreboardOffsetX, v -> cfg.visual.scoreboardOffsetX = v, -400, 200, 2))
            .addOption(intOpt("Offset Y", () -> cfg.visual.scoreboardOffsetY, v -> cfg.visual.scoreboardOffsetY = v, -200, 200, 2));
         case BETTER_SCREENSHOT -> group
            .addOption(bool("F1 Keeps Your Hand", () -> cfg.hud.f1KeepHand, v -> cfg.hud.f1KeepHand = v))
            .addOption(bool("Chat Actions", () -> cfg.hud.betterScreenshotActions, v -> cfg.hud.betterScreenshotActions = v))
            .addOption(bool("Corner Preview", () -> cfg.hud.screenshotPreview, v -> cfg.hud.screenshotPreview = v))
            .addOption(enumOpt("Preview Corner", () -> cfg.hud.screenshotPreviewCorner, v -> cfg.hud.screenshotPreviewCorner = v, TurtModConfig.ScreenshotCorner.class))
            .addOption(intOpt("Preview Seconds", () -> cfg.hud.screenshotPreviewSeconds, v -> cfg.hud.screenshotPreviewSeconds = v, 1, 15, 1))
            .addOption(intOpt("Preview Size %", () -> cfg.hud.screenshotPreviewScalePercent, v -> cfg.hud.screenshotPreviewScalePercent = v, 40, 200, 1))
            .addOption(bool("Shutter Sound", () -> cfg.hud.screenshotShutterSound, v -> cfg.hud.screenshotShutterSound = v))
            .addOption(bool("Camera Flash", () -> cfg.hud.screenshotFlash, v -> cfg.hud.screenshotFlash = v))
            .addOption(bool("Copy Automatically", () -> cfg.hud.screenshotAutoCopy, v -> cfg.hud.screenshotAutoCopy = v))
            .addOption(bool("Pause-Menu Gallery Button", () -> cfg.hud.screenshotMenuButton, v -> cfg.hud.screenshotMenuButton = v));
         case MODULE_TOASTS -> group
            .addOption(bool("Enabled", () -> cfg.hud.moduleToasts, v -> cfg.hud.moduleToasts = v))
            .addOption(enumOpt("Corner", () -> cfg.hud.moduleToastCorner, v -> cfg.hud.moduleToastCorner = v, TurtModConfig.ScreenshotCorner.class))
            .addOption(intOpt("Duration (seconds)", () -> cfg.hud.moduleToastSeconds, v -> cfg.hud.moduleToastSeconds = v, 1, 10, 1))
            .addOption(intOpt("Max Visible", () -> cfg.hud.moduleToastMaxVisible, v -> cfg.hud.moduleToastMaxVisible = v, 1, 8, 1))
            .addOption(intOpt("Offset X", () -> cfg.hud.moduleToastOffsetX, v -> cfg.hud.moduleToastOffsetX = v, -200, 200, 2))
            .addOption(intOpt("Offset Y", () -> cfg.hud.moduleToastOffsetY, v -> cfg.hud.moduleToastOffsetY = v, -200, 200, 2));
         case CLEAN_F3 -> group
            .addOption(intOpt("Background Strength", () -> cfg.hud.cleanF3BackgroundAlpha, v -> cfg.hud.cleanF3BackgroundAlpha = v, 0, 255, 1))
            .addOption(bool("Text Shadow", () -> cfg.hud.cleanF3Shadow, v -> cfg.hud.cleanF3Shadow = v))
            .addOption(bool("All Vanilla Lines", () -> cfg.hud.cleanF3AllLines, v -> cfg.hud.cleanF3AllLines = v))
            .addOption(bool("Sections (Performance, Position, World...)", () -> cfg.hud.cleanF3Sections, v -> cfg.hud.cleanF3Sections = v))
            .addOption(bool("Slide In", () -> cfg.hud.cleanF3Animate, v -> cfg.hud.cleanF3Animate = v))
            .addOption(bool("Enabled", () -> cfg.hud.cleanF3Mode, v -> cfg.hud.cleanF3Mode = v))
            .addOption(intOpt("Scale %", () -> cfg.hud.cleanF3ScalePercent, v -> cfg.hud.cleanF3ScalePercent = v, 50, 300, 1))
            .addOption(bool("Background", () -> cfg.hud.cleanF3ShowBackground, v -> cfg.hud.cleanF3ShowBackground = v))
            .addOption(bool("Right Column (system info)", () -> cfg.hud.cleanF3RightColumn, v -> cfg.hud.cleanF3RightColumn = v))
            .addOption(bool("Theme Colours", () -> cfg.hud.cleanF3ThemeColors, v -> cfg.hud.cleanF3ThemeColors = v))
            .addOption(color("Label Color", () -> cfg.hud.cleanF3LabelColor, v -> cfg.hud.cleanF3LabelColor = v, GradientKeys.CLEAN_F3_LABEL))
            .addOption(color("Value Color", () -> cfg.hud.cleanF3ValueColor, v -> cfg.hud.cleanF3ValueColor = v, GradientKeys.CLEAN_F3_VALUE))
            .addOption(button("Reorder Lines", () -> {
               class_310 mc = class_310.method_1551();
               if (mc != null) {
                  mc.method_1507(new CleanF3OrderScreen(mc.field_1755));
               }
            }))
            .addOption(bool("Show FPS/Ping", () -> cfg.hud.cleanF3ShowFpsPing, v -> cfg.hud.cleanF3ShowFpsPing = v))
            .addOption(bool("Show FPS Min/Max", () -> cfg.hud.cleanF3ShowFpsExtremes, v -> cfg.hud.cleanF3ShowFpsExtremes = v))
            .addOption(bool("Show Position", () -> cfg.hud.cleanF3ShowPosition, v -> cfg.hud.cleanF3ShowPosition = v))
            .addOption(bool("Show Chunk", () -> cfg.hud.cleanF3ShowChunk, v -> cfg.hud.cleanF3ShowChunk = v))
            .addOption(bool("Show Light", () -> cfg.hud.cleanF3ShowLight, v -> cfg.hud.cleanF3ShowLight = v))
            .addOption(bool("Show Facing", () -> cfg.hud.cleanF3ShowFacing, v -> cfg.hud.cleanF3ShowFacing = v))
            .addOption(bool("Show Speed", () -> cfg.hud.cleanF3ShowSpeed, v -> cfg.hud.cleanF3ShowSpeed = v))
            .addOption(bool("Show Biome", () -> cfg.hud.cleanF3ShowBiome, v -> cfg.hud.cleanF3ShowBiome = v))
            .addOption(bool("Show Dimension", () -> cfg.hud.cleanF3ShowDimension, v -> cfg.hud.cleanF3ShowDimension = v))
            .addOption(bool("Show Day/Time", () -> cfg.hud.cleanF3ShowDayTime, v -> cfg.hud.cleanF3ShowDayTime = v))
            .addOption(bool("Show Held Item", () -> cfg.hud.cleanF3ShowHeldItem, v -> cfg.hud.cleanF3ShowHeldItem = v))
            .addOption(bool("Show Memory", () -> cfg.hud.cleanF3ShowMemory, v -> cfg.hud.cleanF3ShowMemory = v))
            .addOption(bool("Show Looking At", () -> cfg.hud.cleanF3ShowLookingAt, v -> cfg.hud.cleanF3ShowLookingAt = v));
         case HEALTH_INDICATOR -> group
            .addOption(bool("Floating Damage Numbers", () -> cfg.visual.damageNumbers, v -> cfg.visual.damageNumbers = v))
            .addOption(bool("Damage Numbers: Show Healing", () -> cfg.visual.damageNumbersHeal, v -> cfg.visual.damageNumbersHeal = v))
            .addOption(bool("Damage Numbers: On Yourself", () -> cfg.visual.damageNumbersSelf, v -> cfg.visual.damageNumbersSelf = v))
            .addOption(bool("Enabled", () -> cfg.combat.playerHealthIndicator, v -> cfg.combat.playerHealthIndicator = v))
            .addOption(bool("Show Invisible Armored Players", () -> cfg.combat.playerHealthIndicatorArmorOnly, v -> cfg.combat.playerHealthIndicatorArmorOnly = v))
            .addOption(enumOpt("Style", () -> cfg.combat.playerHealthIndicatorStyle, v -> cfg.combat.playerHealthIndicatorStyle = v, TurtModConfig.PlayerHealthIndicatorStyle.class))
            .addOption(intOpt("Max Hearts", () -> cfg.combat.playerHealthIndicatorMaxHearts, v -> cfg.combat.playerHealthIndicatorMaxHearts = v, 1, 40, 1))
            .addOption(intOpt("Max Distance (0 = any)", () -> cfg.combat.healthIndicatorMaxDistance, v -> cfg.combat.healthIndicatorMaxDistance = v, 0, 64, 2))
            .addOption(bool("Only When Hurt", () -> cfg.combat.healthIndicatorOnlyDamaged, v -> cfg.combat.healthIndicatorOnlyDamaged = v))
            .addOption(bool("Only The Player You Look At", () -> cfg.combat.healthIndicatorLookAtOnly, v -> cfg.combat.healthIndicatorLookAtOnly = v))
            .addOption(numOpt("Vertical Offset", () -> cfg.combat.playerHealthIndicatorYOffset, v -> cfg.combat.playerHealthIndicatorYOffset = v, -2.0F, 3.0F, 0.1F))
            .addOption(intOpt("Sprite Scale %", () -> cfg.combat.playerHealthIndicatorSpriteScalePercent, v -> cfg.combat.playerHealthIndicatorSpriteScalePercent = v, 25, 300, 1));
         case TRUE_HEALTH -> group
            .addOption(bool("Enabled", () -> cfg.combat.showExactHealthNumber, v -> cfg.combat.showExactHealthNumber = v))
            .addOption(bool("Hide Max Health", () -> cfg.combat.healthHideMax, v -> cfg.combat.healthHideMax = v))
            .addOption(intOpt("Widget Offset X", () -> cfg.combat.healthOffsetX, v -> cfg.combat.healthOffsetX = v, -400, 400, 1))
            .addOption(intOpt("Widget Offset Y", () -> cfg.combat.healthOffsetY, v -> cfg.combat.healthOffsetY = v, -400, 400, 1))
            .addOption(intOpt("Widget Scale %", () -> cfg.combat.healthScalePercent, v -> cfg.combat.healthScalePercent = v, 50, 300, 1))
            .addOption(intOpt("Decimal Places", () -> cfg.combat.healthDecimals, v -> cfg.combat.healthDecimals = v, 0, 2, 1))
            .addOption(intOpt("Absorption: 0 Hearts / 1 +N / 2 Added", () -> cfg.combat.healthAbsorptionMode, v -> cfg.combat.healthAbsorptionMode = v, 0, 2, 1))
            .addOption(bool("Color By Health", () -> cfg.combat.healthColorByHealth, v -> cfg.combat.healthColorByHealth = v))
            .addOption(bool("Number Only", () -> cfg.combat.healthNumberOnly, v -> cfg.combat.healthNumberOnly = v))
            .addOption(bool("No Heart Blink (your hearts)", () -> cfg.visual.disableHeartBlink, v -> cfg.visual.disableHeartBlink = v));
         case ZOOM -> group
            .addOption(bool("Enabled", () -> cfg.visual.zoomEnabled, v -> cfg.visual.zoomEnabled = v))
            .addOption(bool("Toggle Mode", () -> cfg.visual.zoomToggleMode, v -> cfg.visual.zoomToggleMode = v))
            .addOption(numOpt("Zoom Level", () -> cfg.visual.zoomBaseLevel, v -> cfg.visual.zoomBaseLevel = v, 1.0F, 10.0F, 0.1F))
            .addOption(bool("Smooth Zoom", () -> cfg.visual.zoomSmoothInOut, v -> cfg.visual.zoomSmoothInOut = v))
            .addOption(enumOpt("Zoom Animation", () -> cfg.visual.zoomTransition, v -> cfg.visual.zoomTransition = v, TurtModConfig.ZoomTransition.class))
            .addOption(intOpt("Zoom In Time (ms)", () -> cfg.visual.zoomTransitionMs, v -> cfg.visual.zoomTransitionMs = v, 40, 600, 1))
            .addOption(intOpt("Zoom Out Time (ms)", () -> cfg.visual.zoomOutTransitionMs, v -> cfg.visual.zoomOutTransitionMs = v, 40, 600, 1))
            .addOption(bool("Hide HUD While Zooming", () -> cfg.visual.zoomHideHud, v -> cfg.visual.zoomHideHud = v))
            .addOption(bool("Hide Crosshair While Zooming", () -> cfg.visual.zoomHideCrosshair, v -> cfg.visual.zoomHideCrosshair = v))
            .addOption(bool("No View Bobbing While Zoomed", () -> cfg.visual.zoomNoBob, v -> cfg.visual.zoomNoBob = v))
            .addOption(bool("Spyglass Overlay While Zooming", () -> cfg.visual.zoomSpyglassOverlay, v -> cfg.visual.zoomSpyglassOverlay = v))
            .addOption(bool("Hide Arms", () -> cfg.visual.zoomHideArms, v -> cfg.visual.zoomHideArms = v))
            .addOption(bool("Slow/Precise Aim", () -> cfg.visual.zoomNormalizeSensitivity, v -> cfg.visual.zoomNormalizeSensitivity = v))
            .addOption(bool("Smooth Camera", () -> cfg.visual.zoomSmoothCamera, v -> cfg.visual.zoomSmoothCamera = v))
            .addOption(numOpt("Scroll Zoom In Step", () -> cfg.visual.zoomInPerScroll, v -> cfg.visual.zoomInPerScroll = v, 0.1F, 3.0F, 0.1F))
            .addOption(numOpt("Scroll Zoom Out Step", () -> cfg.visual.zoomOutPerScroll, v -> cfg.visual.zoomOutPerScroll = v, 0.1F, 3.0F, 0.1F))
            .addOption(bool("Reset Scroll Zoom On Release", () -> cfg.visual.zoomResetOnStop, v -> cfg.visual.zoomResetOnStop = v));
         case THEME_SETTINGS -> group
            .addOption(color("Background Color", () -> cfg.theme.hudBackgroundColor, v -> cfg.theme.hudBackgroundColor = v, GradientKeys.HUD_BG))
            .addOption(intOpt("Background Opacity", () -> cfg.theme.hudBackgroundAlpha, v -> cfg.theme.hudBackgroundAlpha = v, 0, 255, 1))
            .addOption(intOpt("Corner Roundness", () -> cfg.theme.hudRoundness, v -> cfg.theme.hudRoundness = v, 0, 8, 1))
            .addOption(bool("Edge", () -> cfg.theme.hudEdge, v -> cfg.theme.hudEdge = v))
            .addOption(color("Edge Color", () -> cfg.theme.hudEdgeColor, v -> cfg.theme.hudEdgeColor = v, GradientKeys.HUD_EDGE))
            .addOption(intOpt("Edge Opacity", () -> cfg.theme.hudEdgeAlpha, v -> cfg.theme.hudEdgeAlpha = v, 10, 255, 1))
            .addOption(intOpt("Edge Thickness", () -> cfg.theme.hudEdgeThickness, v -> cfg.theme.hudEdgeThickness = v, 1, 4, 1))
            .addOption(color("Text Color", () -> cfg.theme.hudTextColor, v -> cfg.theme.hudTextColor = v, GradientKeys.HUD_TEXT))
            .addOption(color("Accent Color", () -> cfg.theme.hudAccentColor, v -> cfg.theme.hudAccentColor = v, GradientKeys.HUD_ACCENT))
            .addOption(bool("Accent From Song Cover (Media Player)", () -> cfg.theme.accentFromAlbum, v -> cfg.theme.accentFromAlbum = v))
            .addOption(bool("Text Shadow", () -> cfg.theme.enableShadows, v -> cfg.theme.enableShadows = v))
            .addOption(intOpt("All HUDs Size %", () -> cfg.hud.globalHudScalePercent, v -> cfg.hud.globalHudScalePercent = v, 50, 200, 1))
            .addOption(intOpt("All HUDs Opacity %", () -> cfg.hud.globalHudOpacityPercent, v -> cfg.hud.globalHudOpacityPercent = v, 10, 100, 1))
            .addOption(bool("Auto HUD (fade while nothing happens)", () -> cfg.hud.autoHud, v -> cfg.hud.autoHud = v))
            .addOption(intOpt("Auto HUD: Fade After (seconds)", () -> cfg.hud.autoHudSeconds, v -> cfg.hud.autoHudSeconds = v, 2, 30, 1))
            .addOption(intOpt("Auto HUD: Idle Opacity %", () -> cfg.hud.autoHudIdlePercent, v -> cfg.hud.autoHudIdlePercent = v, 0, 90, 1))
            .addOption(bool("Reduced Motion", () -> cfg.misc.reducedMotion, v -> cfg.misc.reducedMotion = v));
         case ELYTRA_HUD -> group
            .addOption(bool("Enabled", () -> cfg.visual.elytraPitchHud, v -> cfg.visual.elytraPitchHud = v))
            .addOption(bool("Show Yaw", () -> cfg.visual.elytraPitchShowYaw, v -> cfg.visual.elytraPitchShowYaw = v))
            .addOption(bool("Show Speed", () -> cfg.visual.elytraShowSpeed, v -> cfg.visual.elytraShowSpeed = v))
            .addOption(bool("Show Height (Y)", () -> cfg.visual.elytraShowHeight, v -> cfg.visual.elytraShowHeight = v))
            .addOption(bool("Show Flight Status (climb / glide / dive / stall)", () -> cfg.visual.elytraShowStatus, v -> cfg.visual.elytraShowStatus = v))
            .addOption(bool("Show Time To Ground", () -> cfg.visual.elytraShowGroundTime, v -> cfg.visual.elytraShowGroundTime = v))
            .addOption(bool("Show Elytra Durability", () -> cfg.visual.elytraShowDurability, v -> cfg.visual.elytraShowDurability = v))
            .addOption(intOpt("Warn Below Durability % (0 = off)", () -> cfg.visual.elytraWarnPercent, v -> cfg.visual.elytraWarnPercent = v, 0, 50, 1))
            .addOption(intOpt("Size %", () -> cfg.visual.elytraHudScalePercent, v -> cfg.visual.elytraHudScalePercent = v, 50, 200, 1))
            .addOption(button("Move In HUD Editor...", () -> {
               class_310 mc = class_310.method_1551();
               if (mc != null) mc.method_1507(new com.turtmod.hud.HudEditorScreen(mc.field_1755));
            }));
         case HIGHLIGHTER -> {
            group.addOption(bool("Enabled", () -> cfg.visual.highlighter, v -> cfg.visual.highlighter = v));
            group.addOption(bool("Hotbar + Offhand Too", () -> cfg.visual.highlighterHotbar, v -> cfg.visual.highlighterHotbar = v));
            group.addOption(bool("Border Instead Of Fill", () -> cfg.visual.highlighterBorder, v -> cfg.visual.highlighterBorder = v));
            group.addOption(button("Your Items + Enchant Combos (e.g. Mace + Density)...", () -> {
               class_310 mc = class_310.method_1551();
               if (mc != null) mc.method_1507(new com.turtmod.ui.menu.HighlighterItemsScreen(mc.field_1755, false));
            }));
            group.addOption(intOpt("Opacity %", () -> cfg.visual.highlighterOpacity, v -> cfg.visual.highlighterOpacity = v, 10, 100, 1));
            for (int i = 0; i < com.turtmod.visual.Highlighter.KEYS.length; i++) {
               final int k = i;
               String n = com.turtmod.visual.Highlighter.NAMES[k];
               group.addOption(bool(n, () -> cfg.visual.highlighterOn[k], v -> cfg.visual.highlighterOn[k] = v));
               group.addOption(color(n + " Colour", () -> cfg.visual.highlighterColors[k], v -> cfg.visual.highlighterColors[k] = v,
                  "highlighter." + com.turtmod.visual.Highlighter.KEYS[k]));
            }
         }
         case EMOJI_TYPE -> group
            .addOption(bool("Enabled", () -> cfg.misc.emojiType, v -> cfg.misc.emojiType = v))
            .addOption(bool("Symbols Pack (swords, hearts, arrows)", () -> cfg.misc.emojiSymbols, v -> cfg.misc.emojiSymbols = v))
            .addOption(bool("Faces Pack", () -> cfg.misc.emojiFaces, v -> cfg.misc.emojiFaces = v))
            .addOption(bool("Kaomoji Pack (shrug, tableflip)", () -> cfg.misc.emojiKaomoji, v -> cfg.misc.emojiKaomoji = v))
            .addOption(button("Open custom emoji file", com.turtmod.config.TurtModConfigScreenFactory::openEmojiFile));
         case OWN_NAMETAG -> group.addOption(bool("Show Own Nametag", () -> cfg.visual.showOwnNametag, v -> cfg.visual.showOwnNametag = v))
            .addOption(intOpt("Nametag Height (tenths of a block)", () -> cfg.visual.nametagHeight, v -> cfg.visual.nametagHeight = v, -10, 20, 1))
            .addOption(intOpt("Nametag Size %", () -> cfg.visual.nametagSizePercent, v -> cfg.visual.nametagSizePercent = v, 25, 300, 1))
            .addOption(intOpt("Nametag Background % (-1 = vanilla)", () -> cfg.visual.nametagBackgroundPercent, v -> cfg.visual.nametagBackgroundPercent = v, -1, 100, 1));
         case COORDINATES_HUD -> group
            .addOption(bool("Enabled", () -> cfg.hud.coordinatesHud, v -> cfg.hud.coordinatesHud = v))
            .addOption(enumOpt("Display Mode", () -> cfg.hud.coordinatesHudMode, v -> cfg.hud.coordinatesHudMode = v, TurtModConfig.CoordinatesHudMode.class))
            .addOption(bool("Nether / Overworld Coords", () -> cfg.hud.coordsShowNetherConversion, v -> cfg.hud.coordsShowNetherConversion = v))
            .addOption(intOpt("Scale %", () -> cfg.hud.coordinatesHudScalePercent, v -> cfg.hud.coordinatesHudScalePercent = v, 50, 300, 1))
            .addOption(bool("Show Background", () -> cfg.hud.coordsShowBackground, v -> cfg.hud.coordsShowBackground = v))
            .addOption(bool("Show Chunk", () -> cfg.hud.coordsShowChunk, v -> cfg.hud.coordsShowChunk = v))
            .addOption(bool("Show Direction", () -> cfg.hud.coordsShowDirection, v -> cfg.hud.coordsShowDirection = v))
            .addOption(bool("Show Biome", () -> cfg.hud.coordsShowBiome, v -> cfg.hud.coordsShowBiome = v))
            .addOption(bool("Show Dimension", () -> cfg.hud.coordsShowDimension, v -> cfg.hud.coordsShowDimension = v))
            .addOption(bool("Show Day", () -> cfg.hud.coordsShowDay, v -> cfg.hud.coordsShowDay = v))
            .addOption(bool("Biome Name In Its Colour", () -> cfg.hud.coordsBiomeColor, v -> cfg.hud.coordsBiomeColor = v))
            .addOption(bool("Own Colours For X / Y / Z", () -> cfg.hud.coordsAxisColors, v -> cfg.hud.coordsAxisColors = v))
            .addOption(color("X Colour", () -> cfg.hud.coordsXColor, v -> cfg.hud.coordsXColor = v))
            .addOption(color("Y Colour", () -> cfg.hud.coordsYColor, v -> cfg.hud.coordsYColor = v))
            .addOption(color("Z Colour", () -> cfg.hud.coordsZColor, v -> cfg.hud.coordsZColor = v))
            .addOption(bool("Show Speed", () -> cfg.hud.coordsShowSpeed, v -> cfg.hud.coordsShowSpeed = v))
            .addOption(bool("Show Light Level", () -> cfg.hud.coordsShowLight, v -> cfg.hud.coordsShowLight = v))
            .addOption(bool("Show Clock", () -> cfg.hud.coordsShowClock, v -> cfg.hud.coordsShowClock = v))
            .addOption(bool("Show Session Time", () -> cfg.hud.coordsShowSession, v -> cfg.hud.coordsShowSession = v))
            .addOption(bool("Show Server", () -> cfg.hud.coordsShowServer, v -> cfg.hud.coordsShowServer = v))
            .addOption(bool("Show Memory", () -> cfg.hud.coordsShowMemory, v -> cfg.hud.coordsShowMemory = v))
            .addOption(bool("Show Server TPS", () -> cfg.hud.coordsShowTps, v -> cfg.hud.coordsShowTps = v))
            .addOption(bool("Show Compass Strip", () -> cfg.hud.coordsShowCompass, v -> cfg.hud.coordsShowCompass = v));
         case PING_DISPLAY -> group
            .addOption(bool("Show In Tab List", () -> cfg.hud.pingInTab, v -> cfg.hud.pingInTab = v))
            .addOption(bool("Tab Auto Color", () -> cfg.hud.pingTabAutoColor, v -> cfg.hud.pingTabAutoColor = v))
            .addOption(color("Tab Ping Color", () -> cfg.hud.pingTabColor, v -> cfg.hud.pingTabColor = v, GradientKeys.PING_TAB))
            .addOption(bool("Show On Nametag", () -> cfg.visual.pingOnNametag, v -> cfg.visual.pingOnNametag = v))
            .addOption(bool("Nametag Auto Color", () -> cfg.visual.pingNametagAutoColor, v -> cfg.visual.pingNametagAutoColor = v))
            .addOption(enumOpt("Nametag Position", () -> cfg.visual.pingNametagPosition, v -> cfg.visual.pingNametagPosition = v, TurtModConfig.PingTextPosition.class));
         case DEATH_COORDS -> group
            .addOption(bool("Show Death Coordinates", () -> cfg.misc.deathCoords, v -> cfg.misc.deathCoords = v))
            .addOption(bool("Way Back Arrow", () -> cfg.misc.deathCompass, v -> cfg.misc.deathCompass = v));
         case MUTE_SOUNDS -> group
            .addOption(bool("Enabled", () -> cfg.misc.muteSoundsEnabled, v -> cfg.misc.muteSoundsEnabled = v))
            .addOption(intOpt("Muted Volume %", () -> cfg.misc.muteVolumePercent, v -> cfg.misc.muteVolumePercent = v, 0, 100, 1))
            .addOption(bool("Mute Anvil", () -> cfg.misc.muteAnvil, v -> cfg.misc.muteAnvil = v))
            .addOption(bool("Mute Note Blocks", () -> cfg.misc.muteNoteBlocks, v -> cfg.misc.muteNoteBlocks = v))
            .addOption(bool("Mute Totem Pop", () -> cfg.misc.muteTotemPop, v -> cfg.misc.muteTotemPop = v))
            .addOption(bool("Mute XP Orb Pickup", () -> cfg.misc.muteXpOrb, v -> cfg.misc.muteXpOrb = v))
            .addOption(button("Pick Sounds to Mute...", () -> openPicker(
               "Mute Sounds", "Click a sound to mute/unmute (plays a preview)",
               registryIds(net.minecraft.class_7923.field_41172), cfg.misc.mutedSoundIds,
               RegistryPickerScreen.PreviewType.SOUND)))
            .addOption(button("Pick From Recent Sounds...", () -> openPicker(
               "Recent Sounds", "Sounds you heard lately, newest first. Click to mute/unmute",
               com.turtmod.utils.RecentSounds.newestFirst(), cfg.misc.mutedSoundIds,
               RegistryPickerScreen.PreviewType.SOUND)));
         case HIDE_PARTICLES -> group
            .addOption(intOpt("Hit Particle Multiplier", () -> cfg.misc.hitParticleMultiplier, v -> cfg.misc.hitParticleMultiplier = v, 1, 5, 1))
            .addOption(bool("Enabled", () -> cfg.misc.hideParticlesEnabled, v -> cfg.misc.hideParticlesEnabled = v))
            .addOption(bool("Hide All Particles", () -> cfg.misc.hideParticles, v -> cfg.misc.hideParticles = v))
            .addOption(bool("Fast Particles", () -> cfg.misc.particlesFast, v -> cfg.misc.particlesFast = v))
            .addOption(intOpt("Particle Lifetime %", () -> cfg.misc.particleLifePercent, v -> cfg.misc.particleLifePercent = v, 0, 100, 1))
            .addOption(intOpt("Keep % Of Particles", () -> cfg.misc.particleKeepPercent, v -> cfg.misc.particleKeepPercent = v, 5, 100, 1))
            .addOption(intOpt("Particle Size %", () -> cfg.misc.particleSizePercent, v -> cfg.misc.particleSizePercent = v, 10, 300, 1))
            .addOption(button("Pick Particles to Hide...", () -> openPicker(
               "Hide Particles", "Click a particle to hide/show (spawns a preview)",
               registryIds(net.minecraft.class_7923.field_41180), cfg.misc.hiddenParticleIds,
               RegistryPickerScreen.PreviewType.PARTICLE)))
            .addOption(bool("Recolor Particles", () -> cfg.misc.particleRecolor, v -> cfg.misc.particleRecolor = v))
            .addOption(enumOpt("Recolor Mode", () -> cfg.misc.particleRecolorMode, v -> cfg.misc.particleRecolorMode = v, TurtModConfig.TotemColorMode.class))
            .addOption(color("Recolor Color 1", () -> cfg.misc.particleRecolorColor1, v -> cfg.misc.particleRecolorColor1 = v))
            .addOption(color("Recolor Color 2", () -> cfg.misc.particleRecolorColor2, v -> cfg.misc.particleRecolorColor2 = v))
            .addOption(button("Pick Particles to Recolor...", () -> openPicker(
               "Recolor Particles", "Click a particle to recolor it or not (spawns a preview)",
               registryIds(net.minecraft.class_7923.field_41180), cfg.misc.particleRecolorIds,
               RegistryPickerScreen.PreviewType.PARTICLE)));
         case CLEAR_VIEW -> group
            .addOption(bool("Enabled", () -> cfg.misc.clearViewEnabled, v -> cfg.misc.clearViewEnabled = v))
            .addOption(bool("Hide Own Potion Particles", () -> cfg.misc.clearViewHidePotionParticles, v -> cfg.misc.clearViewHidePotionParticles = v))
            .addOption(bool("Shrink Eating Particles", () -> cfg.misc.clearViewReduceEatingParticles, v -> cfg.misc.clearViewReduceEatingParticles = v))
            .addOption(bool("Hide Eating Particles", () -> cfg.misc.clearViewHideEatingParticles, v -> cfg.misc.clearViewHideEatingParticles = v))
            .addOption(bool("Hide Crit Particles", () -> cfg.misc.clearViewHideCritParticles, v -> cfg.misc.clearViewHideCritParticles = v))
            .addOption(bool("Hide Enchant Hit Particles", () -> cfg.misc.clearViewHideEnchantHitParticles, v -> cfg.misc.clearViewHideEnchantHitParticles = v))
            .addOption(intOpt("Crit Particles x", () -> cfg.misc.critMultiplier, v -> cfg.misc.critMultiplier = v, 1, 10, 1))
            .addOption(bool("Crit Sparks On Every Hit", () -> cfg.misc.critAlways, v -> cfg.misc.critAlways = v));
         case CHAT_TWEAKS -> group
            .addOption(bool("Enabled", () -> cfg.hud.chatTweaksEnabled, v -> cfg.hud.chatTweaksEnabled = v))
            .addOption(intOpt("Chat History", () -> cfg.hud.chatHistoryLength, v -> cfg.hud.chatHistoryLength = v, 100, 5000, 50))
            .addOption(bool("Keep Chat When Leaving", () -> cfg.hud.chatKeepOnLeave, v -> cfg.hud.chatKeepOnLeave = v))
            .addOption(bool("Save Chat Between Sessions", () -> cfg.hud.chatSaveHistory, v -> cfg.hud.chatSaveHistory = v))
            .addOption(bool("Hover Buttons (Copy, Image, Link)", () -> cfg.hud.chatHoverButtons, v -> cfg.hud.chatHoverButtons = v))
            .addOption(bool("Only Show Chat While It's Open (T)", () -> cfg.hud.chatOnlyWhenOpen, v -> cfg.hud.chatOnlyWhenOpen = v))
            .addOption(bool("Ctrl + Click To Copy A Message", () -> cfg.hud.chatCopy, v -> cfg.hud.chatCopy = v))
            .addOption(bool("Chat Tabs + Copy As Image", () -> cfg.hud.chatTabs, v -> cfg.hud.chatTabs = v))
            .addOption(bool("Player Heads In Chat", () -> cfg.hud.chatHeads, v -> cfg.hud.chatHeads = v))
            .addOption(bool("Smooth Chat (new lines slide in)", () -> cfg.hud.chatSmooth, v -> cfg.hud.chatSmooth = v))
            .addOption(bool("Image Preview On Hover (downloads the image)", () -> cfg.hud.chatImagePreview, v -> cfg.hud.chatImagePreview = v))
            .addOption(bool("Image Preview: Any Website", () -> cfg.hud.chatImageAnyHost, v -> cfg.hud.chatImageAnyHost = v))
            .addOption(bool("Stack Duplicate Messages", () -> cfg.hud.compactChat, v -> cfg.hud.compactChat = v))
            .addOption(intOpt("Stack Look-back (0 = all)", () -> cfg.hud.compactChatDistance, v -> cfg.hud.compactChatDistance = v, 0, 20, 1))
            .addOption(bool("Stack Only Same Style", () -> cfg.hud.compactChatCheckStyle, v -> cfg.hud.compactChatCheckStyle = v))
            .addOption(bool("Timestamps", () -> cfg.hud.chatTimestamps, v -> cfg.hud.chatTimestamps = v))
            .addOption(textOpt("Timestamp Format (HH:mm, h:mm a, HH:mm:ss)", () -> cfg.hud.chatTimestampFormat, v -> cfg.hud.chatTimestampFormat = v))
            .addOption(color("Timestamp Colour", () -> cfg.hud.chatTimestampColor, v -> cfg.hud.chatTimestampColor = v))
            .addOption(bool("Keep Messages Servers Delete", () -> cfg.hud.chatKeepDeleted, v -> cfg.hud.chatKeepDeleted = v))
            .addOption(bool("Divider Line When You Join", () -> cfg.hud.chatRejoinDivider, v -> cfg.hud.chatRejoinDivider = v));
         case COMMAND_KEYS -> group
            .addOption(bool("Enabled", () -> cfg.misc.commandKeysEnabled, v -> cfg.misc.commandKeysEnabled = v))
            .addOption(button("Edit Command Keys...", () -> {
               class_310 mc = class_310.method_1551();
               if (mc != null) {
                  mc.method_1507(new CommandKeysScreen(mc.field_1755));
               }
            }));
         case KIT_LOADER -> group
            .addOption(button("Open Kit Manager...", () -> {
               class_310 mc = class_310.method_1551();
               if (mc != null) {
                  mc.method_1507(new com.turtmod.kit.KitManagerScreen(mc.field_1755));
               }
            }))
            .addOption(button("Save/equip inventories. Needs creative or /gamemode perms.", () -> {}));
         case GAMEMODE_SWITCHER -> group
            .addOption(bool("Enabled", () -> cfg.misc.noOpGamemodeSwitcher, v -> cfg.misc.noOpGamemodeSwitcher = v))
            .addOption(button("F3+F4 opens the switcher even without local op.", () -> {}))
            .addOption(button("Applies via /gamemode — you still need server permission.", () -> {}));
         case PROFILES -> {
            ProfileManager.Profile act = ProfileManager.active();
            group.addOption(button("Open Profiles (" + (act != null ? act.name : "Default") + ")...", () ->
               net.minecraft.class_310.method_1551().method_1507(new com.turtmod.ui.menu.ProfilesScreen(net.minecraft.class_310.method_1551().field_1755))));
            group.addOption(button("Copy Settings Code", () -> {
               boolean ok = ProfileManager.exportToClipboard();
               com.turtmod.hud.ModuleToastFeature.notify(ok ? "Settings code copied" : "Could not copy", ok);
            }));
            group.addOption(button("Paste Settings Code", () -> {
               boolean ok = ProfileManager.importFromClipboard();
               com.turtmod.hud.ModuleToastFeature.notify(ok ? "Settings applied" : "No settings code on clipboard", ok);
            }));
         }
         case CALCULATOR -> group
            .addOption(bool("Enabled", () -> cfg.misc.calculator, v -> cfg.misc.calculator = v))
            .addOption(button("Type /calc 3*64+5 in chat. /calc help lists units (stack, sb, dub), shortcuts and custom functions.", () -> { }))
            .addOption(button("Forget Custom Functions", () -> {
               cfg.misc.calcFunctions.clear();
               ConfigManager.save(cfg);
            }));
         case POTION_COUNTER -> group
            .addOption(bool("Enabled", () -> cfg.hud.potionCounter, v -> cfg.hud.potionCounter = v))
            .addOption(bool("Keep Upgrades Apart (Healing / Healing II)", () -> cfg.hud.potionCounterUpgrades, v -> cfg.hud.potionCounterUpgrades = v))
            .addOption(button("Hide Effects...", () -> openPicker("Hide Effects", "Splash potions with these effects aren't counted.",
               registryIds(net.minecraft.class_7923.field_41174), cfg.hud.potionCounterHidden, RegistryPickerScreen.PreviewType.NONE)))
            .addOption(intOpt("Scale %", () -> cfg.hud.potionCounterScalePercent, v -> cfg.hud.potionCounterScalePercent = v, 25, 400, 1))
            .addOption(button("Move In HUD Editor...", () -> {
               class_310 mc = class_310.method_1551();
               if (mc != null) mc.method_1507(new com.turtmod.hud.HudEditorScreen(mc.field_1755));
            }));
         case ITEM_COUNTER -> group
            .addOption(bool("Pickup Toasts (+12 Ender Pearl)", () -> cfg.hud.pickupToasts, v -> cfg.hud.pickupToasts = v))
            .addOption(bool("Enabled", () -> cfg.hud.itemCounter, v -> cfg.hud.itemCounter = v))
            .addOption(bool("Horizontal Row", () -> cfg.hud.itemCounterHorizontal, v -> cfg.hud.itemCounterHorizontal = v))
            .addOption(bool("Show Items You Have 0 Of", () -> cfg.hud.itemCounterShowZero, v -> cfg.hud.itemCounterShowZero = v))
            .addOption(bool("Show Cooldowns", () -> cfg.hud.itemCounterCooldowns, v -> cfg.hud.itemCounterCooldowns = v))
            .addOption(intOpt("Yellow When At Or Below", () -> cfg.hud.itemCounterLowAt, v -> cfg.hud.itemCounterLowAt = v, 0, 16, 1))
            .addOption(bool("Sound When One Runs Out", () -> cfg.hud.itemCounterSound, v -> cfg.hud.itemCounterSound = v))
            .addOption(bool("Totems", () -> cfg.hud.itemCounterTotems, v -> cfg.hud.itemCounterTotems = v))
            .addOption(bool("Crystals", () -> cfg.hud.itemCounterCrystals, v -> cfg.hud.itemCounterCrystals = v))
            .addOption(bool("Obsidian", () -> cfg.hud.itemCounterObsidian, v -> cfg.hud.itemCounterObsidian = v))
            .addOption(bool("Respawn Anchors", () -> cfg.hud.itemCounterAnchors, v -> cfg.hud.itemCounterAnchors = v))
            .addOption(bool("Glowstone", () -> cfg.hud.itemCounterGlowstone, v -> cfg.hud.itemCounterGlowstone = v))
            .addOption(bool("Golden Apples", () -> cfg.hud.itemCounterGapples, v -> cfg.hud.itemCounterGapples = v))
            .addOption(bool("Ender Pearls", () -> cfg.hud.itemCounterPearls, v -> cfg.hud.itemCounterPearls = v))
            .addOption(bool("Wind Charges", () -> cfg.hud.itemCounterWindCharges, v -> cfg.hud.itemCounterWindCharges = v))
            .addOption(bool("Cobwebs", () -> cfg.hud.itemCounterCobwebs, v -> cfg.hud.itemCounterCobwebs = v))
            .addOption(bool("Splash Potions", () -> cfg.hud.itemCounterPotions, v -> cfg.hud.itemCounterPotions = v))
            .addOption(bool("XP Bottles", () -> cfg.hud.itemCounterXpBottles, v -> cfg.hud.itemCounterXpBottles = v))
            .addOption(bool("Arrows", () -> cfg.hud.itemCounterArrows, v -> cfg.hud.itemCounterArrows = v))
            .addOption(button("Move / Resize In HUD Editor...", () -> {
               class_310 mc = class_310.method_1551();
               if (mc != null) mc.method_1507(new com.turtmod.hud.HudEditorScreen(mc.field_1755));
            }));
         case SATURATION -> {
            group.addOption(bool("Enabled", () -> cfg.hud.saturationHud, v -> cfg.hud.saturationHud = v));
            group.addOption(bool("Food Values In Tooltips", () -> cfg.hud.saturationFoodTooltip, v -> cfg.hud.saturationFoodTooltip = v));
            if (com.turtmod.hud.SaturationFeature.APPLESKIN)
               group.addOption(bool("Use TurtMod's Anyway (AppleSkin Found)", () -> cfg.hud.saturationIgnoreAppleSkin, v -> cfg.hud.saturationIgnoreAppleSkin = v));
            group
            .addOption(color("Saturation Color", () -> cfg.hud.saturationColor, v -> cfg.hud.saturationColor = v, GradientKeys.SATURATION))
            .addOption(bool("Exhaustion Bar", () -> cfg.hud.saturationShowExhaustion, v -> cfg.hud.saturationShowExhaustion = v))
            .addOption(bool("Preview Held Food", () -> cfg.hud.saturationFoodPreview, v -> cfg.hud.saturationFoodPreview = v))
            .addOption(bool("Show Number", () -> cfg.hud.saturationShowNumber, v -> cfg.hud.saturationShowNumber = v));
         }
         case NICK_HIDER -> group
            .addOption(bool("Enabled", () -> cfg.misc.nickHider, v -> cfg.misc.nickHider = v))
            .addOption(button("Set Nickname...", () -> {
               class_310 mc = class_310.method_1551();
               if (mc != null) mc.method_1507(new NickNameScreen(mc.field_1755));
            }))
            .addOption(button("Set Server Nickname...", () -> {
               class_310 mc = class_310.method_1551();
               if (mc != null) mc.method_1507(new NickNameScreen(mc.field_1755, true));
            }))
            .addOption(bool("Use Default Skin", () -> cfg.misc.nickHiderSkin, v -> cfg.misc.nickHiderSkin = v))
            .addOption(bool("Hide Other Players' Names Too", () -> cfg.misc.nickHiderOthers, v -> cfg.misc.nickHiderOthers = v));
         case BOSS_BAR -> group
            .addOption(bool("Enabled", () -> cfg.visual.bossBarTweaks, v -> cfg.visual.bossBarTweaks = v))
            .addOption(bool("Hide Boss Bars", () -> cfg.visual.bossBarHide, v -> cfg.visual.bossBarHide = v))
            .addOption(bool("Hide Title Text", () -> cfg.visual.bossBarHideText, v -> cfg.visual.bossBarHideText = v))
            .addOption(bool("Hide Bar (Text Only)", () -> cfg.visual.bossBarHideBar, v -> cfg.visual.bossBarHideBar = v))
            .addOption(bool("Own Bar Colour", () -> cfg.visual.bossBarOwnColor, v -> cfg.visual.bossBarOwnColor = v))
            .addOption(color("Bar Colour", () -> cfg.visual.bossBarColor, v -> cfg.visual.bossBarColor = v))
            .addOption(intOpt("Max Bars (0 = all)", () -> cfg.visual.bossBarMax, v -> cfg.visual.bossBarMax = v, 0, 10, 1))
            .addOption(intOpt("Size %", () -> cfg.visual.bossBarScalePercent, v -> cfg.visual.bossBarScalePercent = v, 30, 200, 1))
            .addOption(button("Move / Resize In HUD Editor...", () -> {
               class_310 mc = class_310.method_1551();
               if (mc != null) mc.method_1507(new com.turtmod.hud.HudEditorScreen(mc.field_1755));
            }));
         case HUD_TWEAKS -> {
            group
            .addOption(bool("Enabled", () -> cfg.hud.hudTweaks, v -> cfg.hud.hudTweaks = v))
            .addOption(bool("Smooth Hotbar Selection", () -> cfg.hud.hudSmoothSelection, v -> cfg.hud.hudSmoothSelection = v))
            .addOption(intOpt("Durability Numbers (0 off, 1 uses, 2 %)", () -> cfg.hud.durabilityNumbers, v -> cfg.hud.durabilityNumbers = v, 0, 2, 1))
            .addOption(bool("Show Enchants When Switching Items", () -> cfg.hud.heldItemEnchants, v -> cfg.hud.heldItemEnchants = v))
            .addOption(bool("Smooth Hotbar Slide", () -> cfg.visual.smoothHotbar, v -> cfg.visual.smoothHotbar = v));
            group.addOption(button("Move / Resize Hotbar In HUD Editor...", () -> {
               class_310 mc = class_310.method_1551();
               if (mc != null) mc.method_1507(new com.turtmod.hud.HudEditorScreen(mc.field_1755));
            }));
         }
         case SERVER_TOOLS -> group
            .addOption(bool("Home: Continue + Recent", () -> cfg.misc.menuShowContinue, v -> cfg.misc.menuShowContinue = v))
            .addOption(bool("Home: You Card (Skin + Profile)", () -> cfg.misc.menuShowIsland, v -> cfg.misc.menuShowIsland = v))
            .addOption(bool("TurtPet (Your Skin Lives On Home)", () -> cfg.misc.turtPet, v -> cfg.misc.turtPet = v))
            .addOption(intOpt("TurtPet Size (1 Small, 2 Normal, 3 Big)", () -> cfg.misc.turtPetSize, v -> cfg.misc.turtPetSize = v, 1, 3, 1))
            .addOption(bool("TurtPet Speech Bubbles", () -> cfg.misc.turtPetBubbles, v -> cfg.misc.turtPetBubbles = v))
            .addOption(bool("TurtPet Sounds (Very Soft)", () -> cfg.misc.turtPetSounds, v -> cfg.misc.turtPetSounds = v))
            .addOption(bool("Last 5 Servers (Title Screen)", () -> cfg.misc.lastServerButton, v -> cfg.misc.lastServerButton = v))
            .addOption(bool("Server List Search", () -> cfg.misc.serverSearch, v -> cfg.misc.serverSearch = v))
            .addOption(bool("Server Cards + Favourite Stars (vanilla list)", () -> cfg.misc.serverCards, v -> cfg.misc.serverCards = v))
            .addOption(bool("World Cards + Favourites + Sort", () -> cfg.misc.worldCards, v -> cfg.misc.worldCards = v))
            .addOption(bool("Reconnect Button", () -> cfg.misc.reconnectButton, v -> cfg.misc.reconnectButton = v))
            .addOption(intOpt("Auto Reconnect After (s, 0 = off)", () -> cfg.misc.autoReconnectSeconds, v -> cfg.misc.autoReconnectSeconds = v, 0, 60, 1))
            .addOption(bool("Wait Longer Each Try", () -> cfg.misc.autoReconnectBackoff, v -> cfg.misc.autoReconnectBackoff = v))
            .addOption(textOpt("Command After Reconnect", () -> cfg.misc.reconnectCommand, v -> cfg.misc.reconnectCommand = v));
         case RESOURCE_PACKS -> group
            .addOption(bool("Background Reload (keep playing during F3+T / pack changes)", () -> cfg.misc.backgroundReload, v -> cfg.misc.backgroundReload = v))
            .addOption(enumOpt("Reload Progress", () -> cfg.misc.backgroundReloadStyle, v -> cfg.misc.backgroundReloadStyle = v, TurtModConfig.BackgroundReloadStyle.class))
            .addOption(intOpt("Reload Bar Fade (ms)", () -> cfg.misc.backgroundReloadFadeMs, v -> cfg.misc.backgroundReloadFadeMs = v, 0, 2000, 50))
            .addOption(bool("Resource Packs In Sub-Folders", () -> cfg.misc.packFolders, v -> cfg.misc.packFolders = v));
         case GAME_WINDOW -> group
            .addOption(intOpt("Background FPS (0 = off)", () -> cfg.misc.backgroundFps, v -> cfg.misc.backgroundFps = v, 0, 120, 1))
            .addOption(intOpt("Menu FPS (0 = off)", () -> cfg.misc.menuFps, v -> cfg.misc.menuFps = v, 0, 240, 1))
            .addOption(bool("Borderless Fullscreen", () -> cfg.misc.borderlessFullscreen, v -> cfg.misc.borderlessFullscreen = v))
            .addOption(bool("Ignore Click That Focuses The Game", () -> cfg.misc.ignoreFocusClick, v -> cfg.misc.ignoreFocusClick = v))
            .addOption(bool("Hide Realms Button", () -> cfg.misc.hideRealmsButton, v -> cfg.misc.hideRealmsButton = v))
            .addOption(bool("Hide Feedback / Report Bugs Buttons", () -> cfg.misc.hideFeedbackButtons, v -> cfg.misc.hideFeedbackButtons = v))
            .addOption(bool("Hide Player Reporting Button", () -> cfg.misc.hideReportingButton, v -> cfg.misc.hideReportingButton = v))
            .addOption(bool("Hide Open To LAN Button", () -> cfg.misc.hideLanButton, v -> cfg.misc.hideLanButton = v))
            .addOption(bool("Hide \"Saved Screenshot\" Chat Line", () -> cfg.misc.hideScreenshotMessage, v -> cfg.misc.hideScreenshotMessage = v))
            .addOption(intOpt("Volume When Tabbed Out %", () -> cfg.misc.unfocusedVolumePercent, v -> cfg.misc.unfocusedVolumePercent = v, 0, 100, 1))
            .addOption(textOpt("Window Title (empty = normal, {default} = normal title)", () -> cfg.misc.windowTitle, v -> { cfg.misc.windowTitle = v; net.minecraft.class_310.method_1551().method_24288(); }));
         case COLOR_FILTER -> group
            .addOption(numOpt("Hue Shift (degrees)", () -> cfg.visual.colorHueDeg, v -> cfg.visual.colorHueDeg = v, 0f, 360f, 1f))
            .addOption(numOpt("Saturation %", () -> cfg.visual.colorSaturationPct, v -> cfg.visual.colorSaturationPct = v, 0f, 200f, 1f))
            .addOption(numOpt("Brightness %", () -> cfg.visual.colorBrightnessPct, v -> cfg.visual.colorBrightnessPct = v, 0f, 200f, 1f))
            .addOption(numOpt("Contrast %", () -> cfg.visual.colorContrastPct, v -> cfg.visual.colorContrastPct = v, 0f, 200f, 1f))
            .addOption(bool("Grayscale", () -> cfg.visual.colorGrayscale, v -> cfg.visual.colorGrayscale = v))
            .addOption(button("Reset", () -> {
               cfg.visual.colorHueDeg = 0f;
               cfg.visual.colorSaturationPct = cfg.visual.colorBrightnessPct = cfg.visual.colorContrastPct = 100f;
               cfg.visual.colorGrayscale = false;
               ConfigManager.save(cfg);
            }));
         case MOUNTS -> group
            .addOption(bool("See Through Your Mount (first person)", () -> cfg.visual.hideMountFirstPerson, v -> cfg.visual.hideMountFirstPerson = v))
            .addOption(bool("Horse Stats While Riding", () -> cfg.visual.mountInfo, v -> cfg.visual.mountInfo = v))
            .addOption(bool("Horse Stats In Inventory", () -> cfg.visual.mountStatsInventory, v -> cfg.visual.mountStatsInventory = v))
            .addOption(bool("Sneak + Look At Mount Shows Stats", () -> cfg.visual.mountStatsLook, v -> cfg.visual.mountStatsLook = v))
            .addOption(bool("Colour By Quality", () -> cfg.visual.mountStatsColors, v -> cfg.visual.mountStatsColors = v))
            .addOption(bool("Inventory: % Score Instead Of Values", () -> cfg.visual.mountStatsPercent, v -> cfg.visual.mountStatsPercent = v))
            .addOption(bool("Count Effects / Modifiers", () -> cfg.visual.mountStatsModifiers, v -> cfg.visual.mountStatsModifiers = v))
            .addOption(bool("Better Mount HUD (keep food bar, hearts above it)", () -> cfg.visual.betterMountHud, v -> cfg.visual.betterMountHud = v))
            .addOption(enumOpt("Jump Bar", () -> cfg.visual.mountJumpBar, v -> cfg.visual.mountJumpBar = v, TurtModConfig.MountJumpBar.class));
         case INVENTORY_MENUS -> {
            group.addOption(bool("Enabled", () -> cfg.visual.screenTweaks, v -> cfg.visual.screenTweaks = v));
            group.addOption(bool("Scroll Long Tooltips", () -> cfg.hud.tooltipScroll, v -> cfg.hud.tooltipScroll = v));
            group.addOption(bool("Confirm Disconnect", () -> cfg.visual.screenConfirmDisconnect, v -> cfg.visual.screenConfirmDisconnect = v));
            group.addOption(intOpt("Inventory Size", () -> cfg.hud.inventoryGuiScale, v -> cfg.hud.inventoryGuiScale = v, 0, 4, 1));
            group.addOption(bool("Click Outside To Close", () -> cfg.visual.screenClickOut, v -> cfg.visual.screenClickOut = v));
            group.addOption(bool("Keep Cursor Position", () -> cfg.visual.screenKeepCursor, v -> cfg.visual.screenKeepCursor = v));
            group.addOption(bool("Keep Chat Open", () -> cfg.visual.screenKeepChat, v -> cfg.visual.screenKeepChat = v));
            group.addOption(intOpt("Background Dim %", () -> cfg.visual.screenDimPercent, v -> cfg.visual.screenDimPercent = v, 0, 100, 1));
            group.addOption(bool("Darkness: All Menus (not just containers)", () -> cfg.visual.screenDimAllMenus, v -> cfg.visual.screenDimAllMenus = v));
            group.addOption(bool("Hide Recipe Book Button", () -> cfg.visual.screenHideRecipeBook, v -> cfg.visual.screenHideRecipeBook = v));
            group.addOption(bool("Enchant Levels As Numbers", () -> cfg.visual.screenEnchantNumbers, v -> cfg.visual.screenEnchantNumbers = v));
         }
         case TAB_TWEAKS -> group
            .addOption(bool("Enabled", () -> cfg.hud.tabTweaks, v -> cfg.hud.tabTweaks = v))
            .addOption(bool("Ping As Number", () -> cfg.hud.tabPingNumbers, v -> cfg.hud.tabPingNumbers = v))
            .addOption(bool("Hide Ping", () -> cfg.hud.tabHidePing, v -> cfg.hud.tabHidePing = v))
            .addOption(bool("Hide Player Heads", () -> cfg.hud.tabHideHeads, v -> cfg.hud.tabHideHeads = v))
            .addOption(bool("Me On Top", () -> cfg.hud.tabSelfOnTop, v -> cfg.hud.tabSelfOnTop = v))
            .addOption(enumOpt("Sort Players", () -> cfg.hud.tabSort, v -> cfg.hud.tabSort = v, TurtModConfig.TabSort.class))
            .addOption(bool("Hide Header", () -> cfg.hud.tabHideHeader, v -> cfg.hud.tabHideHeader = v))
            .addOption(bool("Hide Footer", () -> cfg.hud.tabHideFooter, v -> cfg.hud.tabHideFooter = v))
            .addOption(intOpt("Max Players", () -> cfg.hud.tabMaxPlayers, v -> cfg.hud.tabMaxPlayers = v, 5, 80, 1))
            .addOption(color("Background Color", () -> cfg.hud.tabBgColor, v -> cfg.hud.tabBgColor = v, GradientKeys.TAB_BG))
            .addOption(color("Row Color", () -> cfg.hud.tabRowColor, v -> cfg.hud.tabRowColor = v, GradientKeys.TAB_ROW))
            .addOption(color("Header Color", () -> cfg.hud.tabHeaderColor, v -> cfg.hud.tabHeaderColor = v, GradientKeys.TAB_HEADER))
            .addOption(color("Footer Color", () -> cfg.hud.tabFooterColor, v -> cfg.hud.tabFooterColor = v, GradientKeys.TAB_FOOTER))
            .addOption(intOpt("Tab Size %", () -> cfg.hud.tabScalePercent, v -> cfg.hud.tabScalePercent = v, 50, 150, 1))
            .addOption(intOpt("Move Tab X", () -> cfg.hud.tabOffsetX, v -> cfg.hud.tabOffsetX = v, -300, 300, 2))
            .addOption(intOpt("Move Tab Down", () -> cfg.hud.tabOffsetY, v -> cfg.hud.tabOffsetY = v, 0, 200, 2))
            .addOption(bool("Hide Fake Ping (0 ms)", () -> cfg.hud.tabHideFakePing, v -> cfg.hud.tabHideFakePing = v))
            .addOption(color("Ping 0-75", () -> cfg.hud.tabPingColors[0], v -> cfg.hud.tabPingColors[0] = v))
            .addOption(color("Ping 75-145", () -> cfg.hud.tabPingColors[1], v -> cfg.hud.tabPingColors[1] = v))
            .addOption(color("Ping 145-200", () -> cfg.hud.tabPingColors[2], v -> cfg.hud.tabPingColors[2] = v))
            .addOption(color("Ping 200-300", () -> cfg.hud.tabPingColors[3], v -> cfg.hud.tabPingColors[3] = v))
            .addOption(color("Ping 300-400", () -> cfg.hud.tabPingColors[4], v -> cfg.hud.tabPingColors[4] = v))
            .addOption(color("Ping 400+", () -> cfg.hud.tabPingColors[5], v -> cfg.hud.tabPingColors[5] = v));
         case SHULKER_TOOLTIPS -> group
            .addOption(bool("Enabled", () -> cfg.visual.shulkerTooltips, v -> cfg.visual.shulkerTooltips = v))
            .addOption(bool("Compact List", () -> cfg.visual.shulkerCompact, v -> cfg.visual.shulkerCompact = v))
            .addOption(bool("Box Color Background", () -> cfg.visual.shulkerTint, v -> cfg.visual.shulkerTint = v))
            .addOption(bool("Hide Item Text", () -> cfg.visual.shulkerHideText, v -> cfg.visual.shulkerHideText = v))
            .addOption(bool("Ender Chest Preview", () -> cfg.visual.shulkerEnderChest, v -> cfg.visual.shulkerEnderChest = v))
            .addOption(bool("Only While Holding Alt", () -> cfg.visual.shulkerNeedAlt, v -> cfg.visual.shulkerNeedAlt = v))
            .addOption(bool("Short Counts (1.2k)", () -> cfg.visual.shulkerShortCounts, v -> cfg.visual.shulkerShortCounts = v));
         case CROSSHAIR -> group
            .addOption(bool("Enabled", () -> cfg.visual.crosshairEnabled, v -> cfg.visual.crosshairEnabled = v))
            .addOption(button("Draw Crosshair...", () -> class_310.method_1551().method_1507(new com.turtmod.visual.CrosshairEditorScreen(class_310.method_1551().field_1755))))
            .addOption(bool("Use My Crosshair", () -> cfg.visual.crosshairCustom, v -> cfg.visual.crosshairCustom = v))
            .addOption(intOpt("Pixel Size", () -> cfg.visual.crosshairPixelSize, v -> cfg.visual.crosshairPixelSize = v, 0, 6, 1))
            .addOption(bool("Blend Like Vanilla", () -> cfg.visual.crosshairBlend, v -> cfg.visual.crosshairBlend = v))
            .addOption(color("Crosshair Color", () -> cfg.visual.crosshairColor, v -> cfg.visual.crosshairColor = v, GradientKeys.CROSSHAIR))
            .addOption(bool("Outline", () -> cfg.visual.crosshairOutline, v -> cfg.visual.crosshairOutline = v))
            .addOption(color("Outline Color", () -> cfg.visual.crosshairOutlineColor, v -> cfg.visual.crosshairOutlineColor = v, GradientKeys.CROSSHAIR_OUTLINE))
            .addOption(bool("Color On Player", () -> cfg.visual.crosshairTargetColorOn, v -> cfg.visual.crosshairTargetColorOn = v))
            .addOption(color("Player Color", () -> cfg.visual.crosshairTargetColor, v -> cfg.visual.crosshairTargetColor = v, GradientKeys.CROSSHAIR_PLAYER))
            .addOption(bool("Color When Crit Ready", () -> cfg.visual.crosshairCritColorOn, v -> cfg.visual.crosshairCritColorOn = v))
            .addOption(color("Crit Color", () -> cfg.visual.crosshairCritColor, v -> cfg.visual.crosshairCritColor = v, GradientKeys.CROSSHAIR_CRIT))
            .addOption(bool("Item Cooldown Ring", () -> cfg.visual.crosshairCooldownRing, v -> cfg.visual.crosshairCooldownRing = v))
            .addOption(color("Cooldown Ring Color", () -> cfg.visual.crosshairCooldownColor, v -> cfg.visual.crosshairCooldownColor = v, GradientKeys.CROSSHAIR_COOLDOWN))
            .addOption(bool("Red When Low Health", () -> cfg.visual.crosshairLowHealth, v -> cfg.visual.crosshairLowHealth = v))
            .addOption(color("Low Health Color", () -> cfg.visual.crosshairLowHealthColor, v -> cfg.visual.crosshairLowHealthColor = v, GradientKeys.CROSSHAIR_LOW_HP))
            .addOption(bool("Target Indicator", () -> cfg.visual.crosshairTargetIndicator, v -> cfg.visual.crosshairTargetIndicator = v))
            .addOption(color("Target Indicator Color", () -> cfg.visual.crosshairTargetIndColor, v -> cfg.visual.crosshairTargetIndColor = v, GradientKeys.CROSSHAIR_TARGET_IND))
            .addOption(bool("Target Any Mob", () -> cfg.visual.crosshairTargetAll, v -> cfg.visual.crosshairTargetAll = v))
            .addOption(bool("Hitmarker", () -> cfg.visual.crosshairHitmarker, v -> cfg.visual.crosshairHitmarker = v))
            .addOption(intOpt("Hitmarker Time (ticks)", () -> cfg.visual.crosshairHitmarkerTicks, v -> cfg.visual.crosshairHitmarkerTicks = v, 2, 20, 1))
            .addOption(color("Hitmarker Color", () -> cfg.visual.crosshairHitColor, v -> cfg.visual.crosshairHitColor = v, GradientKeys.CROSSHAIR_HIT))
            .addOption(bool("Shield Indicator", () -> cfg.visual.crosshairShieldIndicator, v -> cfg.visual.crosshairShieldIndicator = v))
            .addOption(color("Shield Indicator Color", () -> cfg.visual.crosshairShieldColor, v -> cfg.visual.crosshairShieldColor = v, GradientKeys.CROSSHAIR_SHIELD))
            .addOption(bool("Shield Break Indicator", () -> cfg.visual.crosshairShieldBreak, v -> cfg.visual.crosshairShieldBreak = v))
            .addOption(color("Shield Break Color", () -> cfg.visual.crosshairShieldBreakColor, v -> cfg.visual.crosshairShieldBreakColor = v, GradientKeys.CROSSHAIR_SHIELD_BREAK))
            .addOption(bool("Elytra Indicator", () -> cfg.visual.crosshairElytra, v -> cfg.visual.crosshairElytra = v))
            .addOption(color("Elytra Indicator Color", () -> cfg.visual.crosshairElytraColor, v -> cfg.visual.crosshairElytraColor = v, GradientKeys.CROSSHAIR_ELYTRA))
            .addOption(bool("Rocket Boost Bar", () -> cfg.visual.crosshairRocketBar, v -> cfg.visual.crosshairRocketBar = v))
            .addOption(color("Rocket Bar Color", () -> cfg.visual.crosshairRocketColor, v -> cfg.visual.crosshairRocketColor = v, GradientKeys.CROSSHAIR_ROCKET))
            .addOption(bool("Elytra Only While Gliding", () -> cfg.visual.crosshairElytraOnlyGliding, v -> cfg.visual.crosshairElytraOnlyGliding = v))
            .addOption(intOpt("Icon Gap Under Crosshair", () -> cfg.visual.crosshairIndicatorGap, v -> cfg.visual.crosshairIndicatorGap = v, 0, 10, 1))
            .addOption(bool("Move Attack Indicator Below Icons", () -> cfg.visual.crosshairPushAttackIndicator, v -> cfg.visual.crosshairPushAttackIndicator = v))
            .addOption(bool("Hitmarker Fade Out", () -> cfg.visual.crosshairHitmarkerFade, v -> cfg.visual.crosshairHitmarkerFade = v))
            .addOption(button("Target / Shield Entities...", () -> openPicker(
               "Target Entities", "Players always count. Click entity types to add / remove them",
               registryIds(net.minecraft.class_7923.field_41177), cfg.visual.crosshairTargetIds, RegistryPickerScreen.PreviewType.NONE)))
            .addOption(intOpt("Target Icon X", () -> cfg.visual.crosshairTargetX, v -> cfg.visual.crosshairTargetX = v, -20, 20, 1))
            .addOption(intOpt("Target Icon Y", () -> cfg.visual.crosshairTargetY, v -> cfg.visual.crosshairTargetY = v, -20, 20, 1))
            .addOption(intOpt("Hitmarker X", () -> cfg.visual.crosshairHitX, v -> cfg.visual.crosshairHitX = v, -20, 20, 1))
            .addOption(intOpt("Hitmarker Y", () -> cfg.visual.crosshairHitY, v -> cfg.visual.crosshairHitY = v, -20, 20, 1))
            .addOption(intOpt("Shield Icon X", () -> cfg.visual.crosshairShieldX, v -> cfg.visual.crosshairShieldX = v, -30, 30, 1))
            .addOption(intOpt("Shield Icon Y", () -> cfg.visual.crosshairShieldY, v -> cfg.visual.crosshairShieldY = v, -30, 30, 1))
            .addOption(intOpt("Elytra Icon X", () -> cfg.visual.crosshairElytraX, v -> cfg.visual.crosshairElytraX = v, -30, 30, 1))
            .addOption(intOpt("Elytra Icon Y", () -> cfg.visual.crosshairElytraY, v -> cfg.visual.crosshairElytraY = v, -30, 30, 1))
            .addOption(intOpt("Rocket Bar X", () -> cfg.visual.crosshairRocketX, v -> cfg.visual.crosshairRocketX = v, -30, 30, 1))
            .addOption(intOpt("Rocket Bar Y", () -> cfg.visual.crosshairRocketY, v -> cfg.visual.crosshairRocketY = v, -30, 30, 1))
            .addOption(bool("Show In Third Person", () -> cfg.visual.crosshairThirdPerson, v -> cfg.visual.crosshairThirdPerson = v))
            .addOption(bool("Hide While A Menu Is Open", () -> cfg.visual.hideCrosshairInMenus, v -> cfg.visual.hideCrosshairInMenus = v));
         case WORLD_COLORS -> group
            .addOption(bool("Enabled", () -> cfg.visual.worldColorsEnabled, v -> cfg.visual.worldColorsEnabled = v))
            .addOption(bool("Sky Color", () -> cfg.visual.worldSkyOn, v -> cfg.visual.worldSkyOn = v))
            .addOption(color("Sky", () -> cfg.visual.worldSkyColor, v -> cfg.visual.worldSkyColor = v))
            .addOption(bool("Fog Color", () -> cfg.visual.worldFogOn, v -> cfg.visual.worldFogOn = v))
            .addOption(color("Fog", () -> cfg.visual.worldFogColor, v -> cfg.visual.worldFogColor = v))
            .addOption(bool("World Border Colour", () -> cfg.visual.worldBorderOn, v -> cfg.visual.worldBorderOn = v))
            .addOption(color("Border Colour", () -> cfg.visual.worldBorderColor, v -> cfg.visual.worldBorderColor = v))
            .addOption(bool("Cloud Color", () -> cfg.visual.worldCloudOn, v -> cfg.visual.worldCloudOn = v))
            .addOption(color("Clouds", () -> cfg.visual.worldCloudColor, v -> cfg.visual.worldCloudColor = v))
            .addOption(bool("Water Color", () -> cfg.visual.worldWaterOn, v -> cfg.visual.worldWaterOn = v))
            .addOption(color("Water", () -> cfg.visual.worldWaterColor, v -> cfg.visual.worldWaterColor = v))
            .addOption(bool("Grass Block Color", () -> cfg.visual.worldGrassOn, v -> cfg.visual.worldGrassOn = v))
            .addOption(color("Grass Blocks", () -> cfg.visual.worldGrassColor, v -> cfg.visual.worldGrassColor = v))
            .addOption(bool("Grass Plant Color", () -> cfg.visual.worldGrassPlantsOn, v -> cfg.visual.worldGrassPlantsOn = v))
            .addOption(color("Grass Plants", () -> cfg.visual.worldGrassPlantsColor, v -> cfg.visual.worldGrassPlantsColor = v))
            .addOption(bool("Other Plant Color", () -> cfg.visual.worldPlantsOn, v -> cfg.visual.worldPlantsOn = v))
            .addOption(color("Other Plants", () -> cfg.visual.worldPlantsColor, v -> cfg.visual.worldPlantsColor = v))
            .addOption(bool("Fire Color", () -> cfg.visual.worldFireOn, v -> cfg.visual.worldFireOn = v))
            .addOption(color("Fire", () -> cfg.visual.worldFireColor, v -> cfg.visual.worldFireColor = v))
            .addOption(bool("Lava Color", () -> cfg.visual.worldLavaOn, v -> cfg.visual.worldLavaOn = v))
            .addOption(color("Lava", () -> cfg.visual.worldLavaColor, v -> cfg.visual.worldLavaColor = v))
            .addOption(bool("Moss Color", () -> cfg.visual.worldMossOn, v -> cfg.visual.worldMossOn = v))
            .addOption(color("Moss", () -> cfg.visual.worldMossColor, v -> cfg.visual.worldMossColor = v))
            .addOption(bool("Picked Blocks Color", () -> cfg.visual.worldPickedOn, v -> cfg.visual.worldPickedOn = v))
            .addOption(color("Picked Blocks", () -> cfg.visual.worldPickedColor, v -> cfg.visual.worldPickedColor = v))
            .addOption(button("Pick Blocks to Recolor...", () -> openPicker(
               "Recolor Blocks", "Click blocks to recolor them (then Apply below)",
               registryIds(net.minecraft.class_7923.field_41175), cfg.visual.worldPickedBlocks,
               RegistryPickerScreen.PreviewType.NONE)))
            .addOption(bool("Every Block", () -> cfg.visual.worldAllBlocksOn, v -> cfg.visual.worldAllBlocksOn = v))
            .addOption(color("Every Block Color", () -> cfg.visual.worldAllColor, v -> cfg.visual.worldAllColor = v))
            .addOption(intOpt("Every Block Strength %", () -> cfg.visual.worldAllStrength, v -> cfg.visual.worldAllStrength = v, 10, 100, 1))
            .addOption(bool("Every Block: One Color (Mono)", () -> cfg.visual.worldAllMono, v -> cfg.visual.worldAllMono = v))
            .addOption(button("Apply Now (also applies by itself when you close the menu)", () -> {
               ConfigManager.save(cfg);
               class_310 mc = class_310.method_1551();
               if (mc != null) mc.method_1521();
            }))
            .addOption(bool("Leaves Color", () -> cfg.visual.worldLeavesOn, v -> cfg.visual.worldLeavesOn = v))
            .addOption(color("Leaves", () -> cfg.visual.worldLeavesColor, v -> cfg.visual.worldLeavesColor = v))
            .addOption(bool("Custom Time", () -> cfg.visual.worldCustomTime, v -> cfg.visual.worldCustomTime = v))
            .addOption(intOpt("Time Of Day", () -> cfg.visual.worldTime, v -> cfg.visual.worldTime = v, 0, 24000, 250))
            .addOption(button("Day", () -> { cfg.visual.worldTime = 1000; ConfigManager.save(cfg); }))
            .addOption(button("Noon", () -> { cfg.visual.worldTime = 6000; ConfigManager.save(cfg); }))
            .addOption(button("Sunset", () -> { cfg.visual.worldTime = 12500; ConfigManager.save(cfg); }))
            .addOption(button("Night", () -> { cfg.visual.worldTime = 18000; ConfigManager.save(cfg); }))
            .addOption(enumOpt("Weather", () -> cfg.visual.worldWeather, v -> cfg.visual.worldWeather = v, TurtModConfig.WorldWeather.class));
         case XP_ORBS -> group
            .addOption(bool("Enabled", () -> cfg.visual.xpOrbsEnabled, v -> cfg.visual.xpOrbsEnabled = v))
            .addOption(bool("Hide XP Orbs", () -> cfg.visual.xpOrbsHide, v -> cfg.visual.xpOrbsHide = v))
            .addOption(intOpt("Orb Size %", () -> cfg.visual.xpOrbScalePercent, v -> cfg.visual.xpOrbScalePercent = v, 10, 300, 1))
            .addOption(enumOpt("Orb Colors", () -> cfg.visual.xpOrbColorMode, v -> cfg.visual.xpOrbColorMode = v, TurtModConfig.XpOrbColorMode.class))
            .addOption(color("Orb Color 1", () -> cfg.visual.xpOrbColor1, v -> cfg.visual.xpOrbColor1 = v))
            .addOption(color("Orb Color 2", () -> cfg.visual.xpOrbColor2, v -> cfg.visual.xpOrbColor2 = v))
            .addOption(intOpt("Orb Opacity %", () -> cfg.visual.xpOrbOpacityPercent, v -> cfg.visual.xpOrbOpacityPercent = v, 10, 100, 1))
            .addOption(intOpt("Pulse Speed %", () -> cfg.visual.xpOrbPulseSpeedPercent, v -> cfg.visual.xpOrbPulseSpeedPercent = v, 0, 300, 1))
            .addOption(bool("Glow In The Dark", () -> cfg.visual.xpOrbGlow, v -> cfg.visual.xpOrbGlow = v));
         case TITLES -> group
            .addOption(intOpt("Subtitles Size %", () -> cfg.visual.subtitleScalePercent, v -> cfg.visual.subtitleScalePercent = v, 50, 200, 1))
            .addOption(intOpt("Subtitles Move Left/Right", () -> cfg.visual.subtitleOffsetX, v -> cfg.visual.subtitleOffsetX = v, -400, 0, 2))
            .addOption(intOpt("Subtitles Move Up/Down", () -> cfg.visual.subtitleOffsetY, v -> cfg.visual.subtitleOffsetY = v, -300, 0, 2))
            .addOption(bool("Subtitles: Own Colour", () -> cfg.visual.subtitleColorOn, v -> cfg.visual.subtitleColorOn = v))
            .addOption(color("Subtitles Colour", () -> cfg.visual.subtitleColor, v -> cfg.visual.subtitleColor = v))
            .addOption(bool("Enabled", () -> cfg.visual.titleTweaks, v -> cfg.visual.titleTweaks = v))
            .addOption(bool("Hide Titles", () -> cfg.visual.titleHide, v -> cfg.visual.titleHide = v))
            .addOption(bool("Hide Subtitles", () -> cfg.visual.subtitleHide, v -> cfg.visual.subtitleHide = v))
            .addOption(bool("Hide Action Bar", () -> cfg.visual.actionBarHide, v -> cfg.visual.actionBarHide = v))
            .addOption(intOpt("Title Size %", () -> cfg.visual.titleScalePercent, v -> cfg.visual.titleScalePercent = v, 25, 200, 1))
            .addOption(intOpt("Action Bar Size %", () -> cfg.visual.actionBarScalePercent, v -> cfg.visual.actionBarScalePercent = v, 25, 200, 1))
            .addOption(intOpt("Title Opacity %", () -> cfg.visual.titleOpacity, v -> cfg.visual.titleOpacity = v, 10, 100, 1))
            .addOption(bool("No Title Shadow", () -> cfg.visual.titleNoShadow, v -> cfg.visual.titleNoShadow = v))
            .addOption(bool("Shrink Titles That Run Off Screen", () -> cfg.visual.titleShrinkLong, v -> cfg.visual.titleShrinkLong = v))
            .addOption(bool("No Rainbow \"Now Playing\" Text", () -> cfg.visual.noRainbowNowPlaying, v -> cfg.visual.noRainbowNowPlaying = v))
            .addOption(button("Move / Resize In HUD Editor...", () -> {
               class_310 mc = class_310.method_1551();
               if (mc != null) mc.method_1507(new com.turtmod.hud.HudEditorScreen(mc.field_1755));
            }));
         case TOTEM_POPS -> group
            .addOption(bool("Pop Ghost (fading outline where they popped)", () -> cfg.visual.totemPopGhost, v -> cfg.visual.totemPopGhost = v))
            .addOption(bool("Warn: No Totem In Offhand", () -> cfg.combat.noTotemWarning, v -> cfg.combat.noTotemWarning = v))
            .addOption(bool("Enabled", () -> cfg.combat.totemPopCounter, v -> cfg.combat.totemPopCounter = v))
            .addOption(bool("Chat Message On Pop", () -> cfg.combat.totemPopChat, v -> cfg.combat.totemPopChat = v))
            .addOption(bool("Show \" | \" Before Count", () -> cfg.combat.totemPopSeparator, v -> cfg.combat.totemPopSeparator = v))
            .addOption(bool("Show In Tab List", () -> cfg.combat.totemPopInTab, v -> cfg.combat.totemPopInTab = v))
            .addOption(bool("Target Pops HUD", () -> cfg.combat.totemPopTargetLine, v -> cfg.combat.totemPopTargetLine = v))
            .addOption(intOpt("Target Pops HUD Size %", () -> cfg.hud.totemPopLineScalePercent, v -> cfg.hud.totemPopLineScalePercent = v, 50, 300, 1))
            .addOption(bool("Ignore My Own Pops", () -> cfg.combat.totemPopIgnoreSelf, v -> cfg.combat.totemPopIgnoreSelf = v))
            .addOption(bool("Update One Line Per Player", () -> cfg.combat.totemPopEditChat, v -> cfg.combat.totemPopEditChat = v))
            .addOption(enumOpt("Reset Counts", () -> cfg.combat.totemPopReset, v -> cfg.combat.totemPopReset = v, TurtModConfig.PopReset.class))
            .addOption(intOpt("Message Range (0 = any)", () -> cfg.combat.totemPopRange, v -> cfg.combat.totemPopRange = v, 0, 128, 4))
            .addOption(bool("Sound When Someone Pops", () -> cfg.combat.totemPopSound, v -> cfg.combat.totemPopSound = v))
            .addOption(bool("Warn: No Totem In Hand", () -> cfg.combat.totemOffhandWarning, v -> cfg.combat.totemOffhandWarning = v))
            .addOption(bool("Warn: Last Totem", () -> cfg.combat.totemLowAlert, v -> cfg.combat.totemLowAlert = v))
            .addOption(bool("Totems Left HUD", () -> cfg.combat.totemCounterHud, v -> cfg.combat.totemCounterHud = v))
            .addOption(bool("Show At 0", () -> cfg.combat.totemHudShowZero, v -> cfg.combat.totemHudShowZero = v))
            .addOption(bool("Show My Pops Instead", () -> cfg.combat.totemHudShowPops, v -> cfg.combat.totemHudShowPops = v))
            .addOption(bool("Color XP Bar When Low", () -> cfg.combat.totemHudXpBar, v -> cfg.combat.totemHudXpBar = v))
            .addOption(button("Move / Resize In HUD Editor...", () -> {
               class_310 mc = class_310.method_1551();
               if (mc != null) mc.method_1507(new com.turtmod.hud.HudEditorScreen(mc.field_1755));
            }))
            .addOption(button("Reset Counts Now", com.turtmod.combat.TotemPopCounter::reset));
         case TURT_BUTTONS -> group
            .addOption(button("Styles every game button (title screen, pause menu, options) in the TurtMod look.", () -> {}))
            .addOption(bool("Skin Preview On Menus", () -> cfg.hud.skinChangerMenuButton, v -> cfg.hud.skinChangerMenuButton = v));
         case MENU_BACKGROUND -> group
            .addOption(bool("Enabled", () -> cfg.misc.menuBackgroundEnabled, v -> cfg.misc.menuBackgroundEnabled = v))
            .addOption(enumOpt("Pictures From", () -> cfg.misc.menuBackgroundSource, v -> { cfg.misc.menuBackgroundSource = v; com.turtmod.ui.MenuBackground.invalidate(); }, TurtModConfig.MenuBackgroundSource.class))
            .addOption(bool("Random On Launch", () -> cfg.misc.menuBackgroundRandom, v -> cfg.misc.menuBackgroundRandom = v))
            .addOption(bool("Slow Zoom", () -> cfg.misc.menuBackgroundZoom, v -> cfg.misc.menuBackgroundZoom = v))
            .addOption(bool("360 Background (Your Last Place, Spinning)", () -> cfg.misc.menuBackground360, v -> cfg.misc.menuBackground360 = v))
            .addOption(bool("360 Background: Update When You Leave a World/Server", () -> cfg.misc.menuBackground360Auto, v -> cfg.misc.menuBackground360Auto = v))
            .addOption(intOpt("Darken %", () -> cfg.misc.menuBackgroundDarkenPercent, v -> cfg.misc.menuBackgroundDarkenPercent = v, 0, 80, 1))
            .addOption(intOpt("Slideshow Seconds (0 = off)", () -> cfg.misc.menuBackgroundSlideSeconds, v -> cfg.misc.menuBackgroundSlideSeconds = v, 0, 120, 1))
            .addOption(button("Next Background", com.turtmod.ui.MenuBackground::next))
            .addOption(button("Random Picture", com.turtmod.ui.MenuBackground::random))
            .addOption(button("Open Backgrounds Folder", com.turtmod.ui.MenuBackground::openFolder))
            .addOption(button("Uses your screenshots and any PNG or JPG you drop in the backgrounds folder.", () -> {}));
         case TNT_TIMER -> group
            .addOption(bool("Enabled", () -> cfg.visual.tntTimer, v -> cfg.visual.tntTimer = v))
            .addOption(intOpt("Decimals", () -> cfg.visual.tntTimerDecimals, v -> cfg.visual.tntTimerDecimals = v, 0, 2, 1))
            .addOption(intOpt("Max Distance", () -> cfg.visual.tntTimerMaxDistance, v -> cfg.visual.tntTimerMaxDistance = v, 8, 128, 4))
            .addOption(intOpt("Max TNT Shown (0 = all)", () -> cfg.visual.tntTimerMaxShown, v -> cfg.visual.tntTimerMaxShown = v, 0, 50, 1))
            .addOption(intOpt("Size %", () -> cfg.visual.tntTimerScalePercent, v -> cfg.visual.tntTimerScalePercent = v, 50, 300, 1))
            .addOption(bool("Background", () -> cfg.visual.tntTimerBackground, v -> cfg.visual.tntTimerBackground = v));
         case ITEM_SCALE -> {
            group.addOption(bool("Grow When Thrown", () -> cfg.visual.itemScaleGrow, v -> cfg.visual.itemScaleGrow = v));
            group.addOption(bool("Dropped Items Don't Bob", () -> cfg.visual.droppedNoBob, v -> cfg.visual.droppedNoBob = v));
            group.addOption(bool("Dropped Items Don't Spin", () -> cfg.visual.droppedNoSpin, v -> cfg.visual.droppedNoSpin = v));
            group.addOption(bool("Dropped Items Lie Flat", () -> cfg.visual.droppedFlat, v -> cfg.visual.droppedFlat = v));
            group.addOption(bool("End Crystals: No Bob Or Spin", () -> cfg.visual.crystalStill, v -> cfg.visual.crystalStill = v));
            group.addOption(intOpt("End Crystal Size %", () -> cfg.visual.crystalScalePercent, v -> cfg.visual.crystalScalePercent = v, 25, 200, 1));
            group.addOption(intOpt("Grow Time (ticks)", () -> cfg.visual.itemScaleGrowTicks, v -> cfg.visual.itemScaleGrowTicks = v, 1, 20, 1));
            String[][] thrown = {{"ender_pearl", "Thrown Pearl"}, {"wind_charge", "Thrown Wind Charge"}, {"experience_bottle", "Thrown XP Bottle"},
               {"splash_potion", "Thrown Splash Potion"}, {"lingering_potion", "Thrown Lingering Potion"}, {"snowball", "Thrown Snowball"}, {"egg", "Thrown Egg"}};
            for (String[] t : thrown) {
               group.addOption(numOpt(t[1], () -> cfg.visual.thrownItemScale.getOrDefault(t[0], 1.0F), v -> cfg.visual.thrownItemScale.put(t[0], v), 0.25F, 4.0F, 0.05F));
            }
            String[][] dropped = {{"ender_pearl", "Dropped Pearl"}, {"golden_apple", "Dropped Golden Apple"}, {"enchanted_golden_apple", "Dropped Enchanted Gapple"},
               {"wind_charge", "Dropped Wind Charge"}, {"experience_bottle", "Dropped XP Bottle"}, {"splash_potion", "Dropped Splash Potion"}, {"totem_of_undying", "Dropped Totem"}};
            for (String[] t : dropped) {
               group.addOption(numOpt(t[1], () -> cfg.visual.droppedItemScale.getOrDefault(t[0], 1.0F), v -> cfg.visual.droppedItemScale.put(t[0], v), 0.25F, 4.0F, 0.05F));
            }
         }
         case FISHING_LINE -> group
            .addOption(bool("Enabled", () -> cfg.visual.fishingRodOverlay, v -> cfg.visual.fishingRodOverlay = v))
            .addOption(color("Line Color", () -> cfg.visual.fishingRodOverlayColor, v -> cfg.visual.fishingRodOverlayColor = v, GradientKeys.FISHING_LINE))
            .addOption(bool("Gradient Line", () -> cfg.visual.fishingLineGradient, v -> cfg.visual.fishingLineGradient = v))
            .addOption(color("Second Colour (bobber end)", () -> cfg.visual.fishingLineColor2, v -> cfg.visual.fishingLineColor2 = v))
            .addOption(numOpt("Line Opacity", () -> cfg.visual.fishingRodOverlayAlpha, v -> cfg.visual.fishingRodOverlayAlpha = v, 0.1F, 1.0F, 0.05F))
            .addOption(bool("Hide Own Bobber", () -> cfg.visual.hideFishingBobber, v -> cfg.visual.hideFishingBobber = v));
      }

      // Key rows: the module's own keys (also in MC Controls) and its on/off toggle key.
      addKeyRows(group, kind, parent);

      // Every module page gets a "Reset to Defaults" button that restores just that module's settings.
      group.addOption(button("Reset to Defaults", () -> resetModuleDefaults(kind, TurtModClient.getConfig())));

      Category.Builder cat = Category.createBuilder(getModuleDisplayName(kind)).group(group.build());
      if (kind == ModuleKind.FPS_PING) {   // what each TurtMod feature costs per call (measured by Guard), most expensive first
         OptionGroup.Builder cost = OptionGroup.createBuilder("TurtMod cost (per frame or tick)");
         int n = 0;
         for (com.turtmod.utils.Guard.Stat s : com.turtmod.utils.Guard.snapshot()) {
            if (n++ >= 8) break;
            cost.addOption(button(String.format(java.util.Locale.ROOT, "%s: %.3f ms average, %.2f ms peak%s.", s.name, s.avgNs / 1e6, s.peakNs / 1e6,
               s.tripped() ? " (paused after errors)" : ""), () -> { }));
         }
         if (n == 0) cost.addOption(button("Nothing measured yet. Join a world and open this page again.", () -> { }));
         cat.group(cost.build());
      }
      return cat.build();
   }

   private static void addHitboxOptions(OptionGroup.Builder group, TurtModConfig cfg) {
      group
         .addOption(bool("Enabled", () -> cfg.hud.customHitboxes, v -> cfg.hud.customHitboxes = v))
         .addOption(bool("Clean Debug Hitboxes", () -> cfg.hud.cleanDebugHitboxes, v -> cfg.hud.cleanDebugHitboxes = v))
         .addOption(bool("Players", () -> cfg.hud.hitboxPlayers, v -> cfg.hud.hitboxPlayers = v))
         .addOption(bool("Hostile", () -> cfg.hud.hitboxHostile, v -> cfg.hud.hitboxHostile = v))
         .addOption(bool("Passive", () -> cfg.hud.hitboxPassive, v -> cfg.hud.hitboxPassive = v))
         .addOption(bool("Others", () -> cfg.hud.hitboxOthers, v -> cfg.hud.hitboxOthers = v))
         .addOption(bool("Self", () -> cfg.hud.hitboxSelf, v -> cfg.hud.hitboxSelf = v))
         .addOption(intOpt("Max Distance", () -> cfg.hud.hitboxMaxDistance, v -> cfg.hud.hitboxMaxDistance = v, 8, 256, 1))
         .addOption(bool("Always Show (no F3+B)", () -> cfg.hud.hitboxAlwaysShow, v -> cfg.hud.hitboxAlwaysShow = v))
         .addOption(bool("Only While Holding A Weapon", () -> cfg.hud.hitboxWeaponOnly, v -> cfg.hud.hitboxWeaponOnly = v))
         .addOption(intOpt("Fill Opacity", () -> cfg.hud.hitboxFillAlpha, v -> cfg.hud.hitboxFillAlpha = v, 0, 160, 1))
         .addOption(intOpt("Hurt Fill Opacity (-1 = same)", () -> cfg.hud.hitboxFillHurt, v -> cfg.hud.hitboxFillHurt = v, -1, 160, 1))
         .addOption(intOpt("Target Fill Opacity (-1 = same)", () -> cfg.hud.hitboxFillTarget, v -> cfg.hud.hitboxFillTarget = v, -1, 160, 1))
         .addOption(intOpt("In Range Fill Opacity (-1 = same)", () -> cfg.hud.hitboxFillInRange, v -> cfg.hud.hitboxFillInRange = v, -1, 160, 1))
         .addOption(bool("Eye Height Line", () -> cfg.hud.hitboxEyeLine, v -> cfg.hud.hitboxEyeLine = v))
         .addOption(intOpt("Look Line Length (tenths, 20 = vanilla)", () -> cfg.hud.hitboxLookLength, v -> cfg.hud.hitboxLookLength = v, 0, 60, 1))
         .addOption(color("Hitbox Color (click: colour or gradient)", () -> cfg.hud.hitboxColor, v -> cfg.hud.hitboxColor = v, GradientKeys.HITBOX))
         .addOption(button("Entity Colors...", () -> class_310.method_1551().method_1507(new com.turtmod.hud.HitboxColorsScreen(class_310.method_1551().field_1755))))
         .addOption(bool("Target Color", () -> cfg.hud.hitboxChangeTargetColor, v -> cfg.hud.hitboxChangeTargetColor = v))
         .addOption(color("Target Hitbox Color", () -> cfg.hud.hitboxTargetColor, v -> cfg.hud.hitboxTargetColor = v, GradientKeys.HITBOX_TARGET))
         .addOption(bool("In Range Color", () -> cfg.hud.hitboxInRangeOn, v -> cfg.hud.hitboxInRangeOn = v))
         .addOption(color("In Range Hitbox Color", () -> cfg.hud.hitboxInRangeColor, v -> cfg.hud.hitboxInRangeColor = v, GradientKeys.HITBOX_IN_RANGE))
         .addOption(bool("Hurt Color", () -> cfg.hud.hitboxHurtColorEnabled, v -> cfg.hud.hitboxHurtColorEnabled = v))
         .addOption(color("Hurt Hitbox Color", () -> cfg.hud.hitboxHurtColor, v -> cfg.hud.hitboxHurtColor = v, GradientKeys.HITBOX_HURT))
         .addOption(bool("Show Invisible Armored Players", () -> cfg.hud.hitboxShowInvisible, v -> cfg.hud.hitboxShowInvisible = v))
         .addOption(intOpt("Line Width", () -> cfg.hud.hitboxLineWidth, v -> cfg.hud.hitboxLineWidth = v, 5, 80, 1))
         .addOption(intOpt("Corners Only (length %, 0 = off)", () -> cfg.hud.hitboxCornerPercent, v -> cfg.hud.hitboxCornerPercent = v, 0, 50, 1))
         .addOption(intOpt("Taper (middle width %)", () -> cfg.hud.hitboxTaperPercent, v -> cfg.hud.hitboxTaperPercent = v, 10, 100, 1))
         .addOption(bool("Fade With Distance", () -> cfg.hud.hitboxDistanceFade, v -> cfg.hud.hitboxDistanceFade = v))
         .addOption(bool("Hide Fireworks", () -> cfg.hud.hitboxHideFireworks, v -> cfg.hud.hitboxHideFireworks = v));
   }

   private static void addShieldOptions(OptionGroup.Builder group, TurtModConfig cfg) {
      group
         .addOption(intOpt("Shield Offset Y", () -> cfg.visual.shieldYOffset, v -> cfg.visual.shieldYOffset = v, -100, 100, 1))
         .addOption(bool("Shield Status Recolor", () -> cfg.visual.shieldStatusRecolor, v -> cfg.visual.shieldStatusRecolor = v))
         .addOption(bool("Use Usable Color", () -> cfg.visual.shieldUseUsableColor, v -> cfg.visual.shieldUseUsableColor = v))
         .addOption(color("Usable Color", () -> cfg.visual.shieldUsableColor, v -> cfg.visual.shieldUsableColor = v))
         .addOption(bool("Use Broken Color", () -> cfg.visual.shieldUseBrokenColor, v -> cfg.visual.shieldUseBrokenColor = v))
         .addOption(color("Broken Color", () -> cfg.visual.shieldBrokenColor, v -> cfg.visual.shieldBrokenColor = v))
         .addOption(bool("Use Blocking Color", () -> cfg.visual.shieldUseUsingColor, v -> cfg.visual.shieldUseUsingColor = v))
         .addOption(color("Blocking Color", () -> cfg.visual.shieldUsingColor, v -> cfg.visual.shieldUsingColor = v))
         .addOption(bool("Self Only", () -> cfg.visual.shieldSelfOnly, v -> cfg.visual.shieldSelfOnly = v))
         .addOption(bool("Custom Shield Size", () -> cfg.visual.customShieldSize, v -> cfg.visual.customShieldSize = v))
         .addOption(numOpt("Self Shield Scale", () -> cfg.visual.selfShieldScale, v -> cfg.visual.selfShieldScale = v, 0.5F, 2.0F, 0.05F))
         .addOption(numOpt("Others Shield Scale", () -> cfg.visual.othersShieldScale, v -> cfg.visual.othersShieldScale = v, 0.5F, 2.0F, 0.05F))
         .addOption(bool("Fix Blocking Animation", () -> cfg.visual.shieldFixBlockingAnim, v -> cfg.visual.shieldFixBlockingAnim = v))
         .addOption(bool("Shield Sounds", () -> cfg.visual.shieldFixSounds, v -> cfg.visual.shieldFixSounds = v))
         .addOption(bool("Factor 5-Tick Delay", () -> cfg.visual.shieldFix5TickDelay, v -> cfg.visual.shieldFix5TickDelay = v))
         .addOption(bool("Smooth Color Change", () -> cfg.visual.shieldColorInterpolation, v -> cfg.visual.shieldColorInterpolation = v))
         .addOption(numOpt("Own Shield Offset X", () -> cfg.visual.selfShieldOffsetX, v -> cfg.visual.selfShieldOffsetX = v, -1.0F, 1.0F, 0.05F))
         .addOption(numOpt("Own Shield Offset Y", () -> cfg.visual.selfShieldOffsetY, v -> cfg.visual.selfShieldOffsetY = v, -1.0F, 1.0F, 0.05F));
   }

   /** Open a {@link RegistryPickerScreen} backed by the given config list, returning to the current
    *  module page when done. Each toggle saves immediately. */
   private static void openPicker(String title, String subtitle, java.util.List<String> allIds,
                                  java.util.List<String> selected, RegistryPickerScreen.PreviewType preview) {
      class_310 mc = class_310.method_1551();
      if (mc != null) {
         mc.method_1507(new RegistryPickerScreen(mc.field_1755, title, subtitle, allIds, selected,
            () -> ConfigManager.save(TurtModClient.getConfig()), preview));
      }
   }

   /** Sorted list of every id in a registry, as strings (e.g. "minecraft:flame"). */
   private static java.util.List<String> registryIds(net.minecraft.class_2378<?> registry) {
      return registry.method_10235().stream().map(net.minecraft.class_2960::toString).sorted().toList();
   }


   private static Option<Boolean> bool(String name, Supplier<Boolean> getter, Consumer<Boolean> setter) {
      return withDescription(new Option<>(name, getter, v -> {
         setter.accept(v);
         ConfigManager.save(TurtModClient.getConfig());
      }, Boolean.class, null, null, null), autoDescription(name));
   }

   /** A short text value (click to type, Enter to apply). */
   private static Option<String> textOpt(String name, Supplier<String> getter, Consumer<String> setter) {
      return withDescription(new Option<>(name, getter, v -> {
         setter.accept(v);
         ConfigManager.save(TurtModClient.getConfig());
      }, String.class, null, null, null), autoDescription(name));
   }

   private static Option<Integer> intOpt(String name, Supplier<Integer> getter, Consumer<Integer> setter, int min, int max, int step) {
      return withDescription(new Option<>(name, getter, v -> {
         setter.accept(v);
         ConfigManager.save(TurtModClient.getConfig());
      }, Integer.class, min, max, step), autoDescription(name));
   }

   private static Option<Float> numOpt(String name, Supplier<Float> getter, Consumer<Float> setter, float min, float max, float step) {
      return withDescription(new Option<>(name, getter, v -> {
         setter.accept(v);
         ConfigManager.save(TurtModClient.getConfig());
      }, Float.class, min, max, step), autoDescription(name));
   }

   private static Option<ConfigColor> color(String name, Supplier<Integer> getter, Consumer<Integer> setter) {
      return withDescription(new Option<>(name, () -> toConfigColor(getter.get()), c -> {
         if (c != null) {
            setter.accept(c.getRGB());
         }
         ConfigManager.save(TurtModClient.getConfig());
      }, ConfigColor.class, null, null, null), autoDescription(name));
   }

   /** Colour option that also supports a gradient (Solid/Gradient editor in the picker), stored under {@code key}. */
   private static Option<ConfigColor> color(String name, Supplier<Integer> getter, Consumer<Integer> setter, String key) {
      return color(name, getter, setter).gradientKey(key);
   }

   private static Option<Runnable> button(String name, Runnable action) {
      return withDescription(new Option<Runnable>(name, () -> action, null, Runnable.class, null, null, null), autoDescription(name));
   }

   /** A button showing a key's current binding; opens the rebind card (combos, conflicts, Esc = cancel). */
   private static Option<Runnable> keybindButton(TurtKeys.Entry entry, String label, ModuleKind kind, class_437 parent) {
      TurtKeys.Combo c = entry.get();
      String keyName = c.label();
      if (c.bound() && !TurtKeys.conflicts(entry, c).isEmpty()) keyName += " (conflict)";
      Runnable action = () -> {
         class_310 mc = class_310.method_1551();
         if (mc != null) {
            mc.method_1507(new KeybindListenScreen(entry, () -> createForModule(parent, kind)));
         }
      };
      return withDescription(new Option<Runnable>(label + ": " + keyName + "...", () -> action, null, Runnable.class, null, null, null),
         "Click, then press a key, mouse button or combo like Ctrl + R. Esc cancels, Backspace unbinds.");
   }

   /** The key rows of a module page: module-specific keys first, then its on/off toggle key. */
   private static void addKeyRows(OptionGroup.Builder group, ModuleKind kind, class_437 parent) {
      for (TurtKeys.Entry e : TurtKeys.all()) {
         if (e instanceof TurtKeys.VanillaEntry v && v.group.equals(groupFor(kind))) {
            group.addOption(keybindButton(e, e.name(), kind, parent));
         }
      }
      TurtKeys.ModuleEntry toggle = TurtKeys.moduleEntry(kind);
      if (toggle != null) group.addOption(keybindButton(toggle, "Toggle Key", kind, parent));
   }

   private static String groupFor(ModuleKind kind) {
      return switch (kind) {
         case ZOOM -> "Zoom";
         case FREELOOK -> "Freelook";
         case TOTEM_POPS -> "Totem Pop Counter";
         case HEALTH_INDICATOR -> "Health Indicator";
         case TRUE_HEALTH -> "True Health";
         case SERVER_TOOLS -> "Server Tools";
         case RESOURCE_PACKS -> "Resource Packs";
         case GAME_WINDOW -> "FPS & Window";
         case COLOR_FILTER -> "Colour Filter";
         case MOUNTS -> "Mounts";
         case INVENTORY_MENUS -> "Inventory & Menus";
         case LOCATOR_BAR -> "Locator Bar";
         case EFFECT_TIMERS -> "Effect Timers";
         default -> "";
      };
   }

   private static <E extends Enum<E>> Option<E> enumOpt(String name, Supplier<E> getter, Consumer<E> setter, Class<E> type) {
      return withDescription(new Option<>(name, getter, v -> {
         setter.accept(v);
         ConfigManager.save(TurtModClient.getConfig());
      }, type, null, null, null), autoDescription(name));
   }

   private static <T> Option<T> withDescription(Option<T> option, String description) {
      return option.description(OptionDescription.ofOrderedString(() -> description));
   }

   private static String autoDescription(String name) {
      if (name.startsWith("Open ")) {
         return "Opens " + name.substring(5).toLowerCase() + ".";
      }
      if (name.contains("Color")) {
         return "Changes " + name.toLowerCase() + ".";
      }
      if (name.contains("%") || name.contains("Scale") || name.contains("Distance") || name.contains("Offset")) {
         return "Adjusts " + name.toLowerCase() + ".";
      }
      return "Toggles " + name.toLowerCase() + ".";
   }

   private static void resetHeldItemDefaults(TurtModConfig cfg) {
      cfg.visual.heldItemTweaksEnabled = false;
      cfg.visual.heldItemScalePercent = 100;
      cfg.visual.customHeldItemSize = false;
      cfg.visual.heldItemScaleX = 1.0F;
      cfg.visual.heldItemScaleY = 1.0F;
      cfg.visual.heldItemScaleZ = 1.0F;
      cfg.visual.heldItemPosX = 0.0F;
      cfg.visual.heldItemPosY = 0.0F;
      cfg.visual.heldItemPosZ = 0.0F;
      cfg.visual.customOffhandHeldItemSize = false;
      cfg.visual.offhandHeldItemScaleX = 1.0F;
      cfg.visual.offhandHeldItemScaleY = 1.0F;
      cfg.visual.offhandHeldItemScaleZ = 1.0F;
      cfg.visual.offhandHeldItemPosX = 0.0F;
      cfg.visual.offhandHeldItemPosY = 0.0F;
      cfg.visual.offhandHeldItemPosZ = 0.0F;
      cfg.visual.heldItemRotX = 0.0F;
      cfg.visual.heldItemRotY = 0.0F;
      cfg.visual.heldItemRotZ = 0.0F;
      cfg.visual.offhandHeldItemRotX = 0.0F;
      cfg.visual.offhandHeldItemRotY = 0.0F;
      cfg.visual.offhandHeldItemRotZ = 0.0F;
      ConfigManager.save(cfg);
   }

   private static void resetHitColorDefaults(TurtModConfig cfg) {
      cfg.visual.hitColor.enabled = true;
      cfg.visual.hitColor.color = 1308557312;
      cfg.visual.hitColor.alpha = 73;
      cfg.visual.armorDamageTint = true;
      cfg.visual.armorDamageTintTrim = true;
      OverlayReloadListener.callEvent();
      ConfigManager.save(cfg);
   }

   private static void resetShieldDefaults(TurtModConfig cfg) {
      cfg.visual.shieldYOffset = -1;
      cfg.visual.shieldStatusRecolor = true;
      cfg.visual.shieldUseUsableColor = true;
      cfg.visual.shieldUsableColor = -16711936;
      cfg.visual.shieldUseBrokenColor = true;
      cfg.visual.shieldBrokenColor = -65536;
      cfg.visual.shieldUseUsingColor = false;
      cfg.visual.shieldUsingColor = -256;
      cfg.visual.shieldColorInterpolation = false;
      cfg.visual.shieldSelfOnly = false;
      cfg.visual.customShieldSize = false;
      cfg.visual.selfShieldScale = 1.0F;
      cfg.visual.selfShieldOffsetX = 0.0F;
      cfg.visual.selfShieldOffsetY = 0.0F;
      cfg.visual.othersShieldScale = 1.0F;
      ConfigManager.save(cfg);
   }

   private static void resetArmorHudDefaults(TurtModConfig cfg) {
      cfg.hud.movableArmorHud = true;
      cfg.hud.armorHudX = 413;
      cfg.hud.armorHudY = 271;
      cfg.hud.armorHudVertical = true;
      cfg.hud.armorHudHotbarStyle = true;
      cfg.hud.armorHudStyle = TurtModConfig.ArmorHudStyle.HOTBAR;
      cfg.hud.armorHudSplit = false;
      cfg.hud.armorHudSide = TurtModConfig.ArmorHudSide.RIGHT;
      cfg.hud.armorHudShowDurability = true;
      cfg.hud.armorHudFullDurabilityTextColor = true;
      cfg.hud.armorHudDurabilityMode = TurtModConfig.ArmorHudDurabilityMode.REMAINING;
      cfg.hud.armorHudShowMainHand = false;
      cfg.hud.armorHudShowOffhand = false;
      cfg.hud.armorHudReserveOffhandSpace = true;
      cfg.hud.armorHudWarnings = true;
      cfg.hud.armorHudReverse = false;
      cfg.hud.armorHudWarningThresholdPercent = 20;
      cfg.hud.armorHudScalePercent = 100;
      ConfigManager.save(cfg);
   }

   private static void resetHealthIndicatorDefaults(TurtModConfig cfg) {
      cfg.combat.playerHealthIndicator = false;
      cfg.combat.playerHealthIndicatorArmorOnly = false;
      cfg.combat.playerHealthIndicatorStyle = TurtModConfig.PlayerHealthIndicatorStyle.SPRITE;
      cfg.combat.playerHealthIndicatorMaxHearts = 40;
      cfg.combat.playerHealthIndicatorYOffset = 0.47339442F;
      cfg.combat.playerHealthIndicatorSpriteScalePercent = 75;
      ConfigManager.save(cfg);
   }

   private static void resetCleanF3Defaults(TurtModConfig cfg) {
      cfg.hud.cleanF3ShowFpsPing = true;
      cfg.hud.cleanF3ShowPosition = true;
      cfg.hud.cleanF3ShowFacing = true;
      cfg.hud.cleanF3ShowBiome = true;
      cfg.hud.cleanF3ShowLookingAt = true;
      cfg.hud.cleanF3ShowLight = true;
      cfg.hud.cleanF3ShowChunk = true;
      cfg.hud.cleanF3ShowBackground = true;
      cfg.hud.cleanF3ShowSpeed = false;
      cfg.hud.cleanF3ShowDayTime = false;
      cfg.hud.cleanF3ShowMemory = false;
      cfg.hud.cleanF3ShowHeldItem = false;
      cfg.hud.cleanF3ShowDimension = false;
      cfg.hud.cleanF3ShowFpsExtremes = false;
      cfg.hud.cleanF3LabelColor = 0xFF7FE08A;
      cfg.hud.cleanF3ValueColor = 0xFFE6E6E6;
      cfg.hud.cleanF3Order = TurtModConfig.Hud.defaultCleanF3Order();
      ConfigManager.save(cfg);
   }

   private static void resetZoomDefaults(TurtModConfig cfg) {
      cfg.visual.zoomEnabled = true;
      cfg.visual.zoomToggleMode = false;
      cfg.visual.zoomBaseLevel = 2.733945F;
      cfg.visual.zoomInPerScroll = 0.09273395F;
      cfg.visual.zoomOutPerScroll = 0.06427523F;
      cfg.visual.zoomSmoothInOut = true;
      cfg.visual.zoomHideArms = true;
      cfg.visual.zoomNormalizeSensitivity = false;
      cfg.visual.zoomSmoothCamera = false;
      cfg.visual.zoomResetOnStop = true;
      ConfigManager.save(cfg);
   }

   private static ConfigColor toConfigColor(int argb) {
      int a = argb >>> 24 & 255;
      int r = argb >>> 16 & 255;
      int g = argb >>> 8 & 255;
      int b = argb & 255;
      return new ConfigColor(r, g, b, a);
   }

   public enum ModuleKind {
      FULLBRIGHT,
      FREELOOK,
      HIT_COLOR,
      LOW_FIRE,
      LOW_SHIELD,
      FOG_CONTROLS,
      OVERLAYS,
      CAMERA_SETTINGS,
      BLOCK_OUTLINE,
      SMALL_TOTEM,
      DISCORD_RPC,
      HELD_ITEM,
      ARMOR_HUD,
      POTION_HUD,
      FPS_PING,
      REACH,
      KEYSTROKES,
      CPS_COUNTER,
      SPRINT_HUD,
      INVENTORY_HUD,
      CUSTOM_HITBOXES,
      SCOREBOARD,
      BETTER_SCREENSHOT,
      CLEAN_F3,
      HEALTH_INDICATOR,
      TRUE_HEALTH,
      SERVER_TOOLS,
      RESOURCE_PACKS,
      GAME_WINDOW,
      COLOR_FILTER,
      MOUNTS,
      INVENTORY_MENUS,
      LOCATOR_BAR,
      EFFECT_TIMERS,
      ZOOM,
      THEME_SETTINGS,
      ELYTRA_HUD,
      OWN_NAMETAG,
      EMOJI_TYPE,
      HIGHLIGHTER,
      COORDINATES_HUD,
      PING_DISPLAY,
      DEATH_COORDS,
      MUTE_SOUNDS,
      HIDE_PARTICLES,
      CLEAR_VIEW,
      CHAT_TWEAKS,
      COMMAND_KEYS,
      KIT_LOADER,
      GAMEMODE_SWITCHER,
      MODULE_TOASTS,
      FISHING_LINE,
      TNT_TIMER,
      ITEM_SCALE,
      PROFILES,
      MENU_BACKGROUND,
      TURT_BUTTONS,
      TOTEM_POPS,
      ITEM_COUNTER,
      POTION_COUNTER,
      CALCULATOR,
      SATURATION,
      NICK_HIDER,
      BOSS_BAR,
      TITLES,
      XP_ORBS,
      WORLD_COLORS,
      CROSSHAIR,
      SHULKER_TOOLTIPS,
      HUD_TWEAKS,
      TAB_TWEAKS,
      BOW_BOOST,
      MEDIA_PLAYER,
      SLOT_LOCK,
      COMBAT_INFO,
      COOLDOWNS,
      ENCHANT_GLINT,
      OLD_ANIMATIONS
   }

   /** Creates config/turtmod/emoji.txt with an example line if missing, then opens it. */
   public static void openHighlightFile() {
      try {
         java.nio.file.Path p = com.turtmod.visual.Highlighter.customFile();
         java.nio.file.Files.createDirectories(p.getParent());
         if (!java.nio.file.Files.exists(p)) {
            java.nio.file.Files.writeString(p, "# Highlighter: your own items, one per line: item_id=#RRGGBB  (or #AARRGGBB)\n"
               + "# Saved changes show up within a second. Examples:\n# netherite_sword=#7A5CFF\n# enchanted_golden_apple=#FF55FF\n");
         }
         net.minecraft.class_156.method_668().method_672(p.toFile());
      } catch (Exception ignored) {
      }
   }

   public static void openEmojiFile() {
      try {
         java.nio.file.Path p = net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve("turtmod").resolve("emoji.txt");
         java.nio.file.Files.createDirectories(p.getParent());
         if (!java.nio.file.Files.exists(p)) {
            java.nio.file.Files.writeString(p, "# Your own Emoji Type codes, one per line: code=text\n# Then type :code: in chat.\nturtle=\u0295\u2022\u1D25\u2022\u0294\n");
         }
         net.minecraft.class_156.method_668().method_672(p.toFile());
      } catch (Exception ignored) {
      }
   }
}
