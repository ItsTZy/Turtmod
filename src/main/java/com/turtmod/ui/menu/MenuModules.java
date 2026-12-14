package com.turtmod.ui.menu;

import com.turtmod.TurtModClient;
import com.turtmod.config.TurtModConfig;
import com.turtmod.config.TurtModConfigScreenFactory.ModuleKind;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * The single list of TurtMod modules shown in the menu: name, tab, one-line description, on/off switch
 * and which settings page it opens. Replaces the old hand-written label/kind string switches.
 */
public final class MenuModules {
   public static final String[] TABS = {"All", "Visual", "HUD", "Combat", "Utility", "Favourites", "Hidden"};

   /** One menu row. {@code on}/{@code set} are null for modules that are only a settings page (no switch). */
   public record Module(String name, String tab, String desc, ModuleKind kind,
                        Function<TurtModConfig, Boolean> on, Consumer2 set) {
      /** Translated name (lang key turtmod.module.<slug>), falling back to the English name. */
      public String title() {
         return cached(this.name + "\u0000t", () -> tr("turtmod.module." + slug(this.name), this.name));
      }

      /** Translated one-line description. */
      public String about() {
         return cached(this.name + "\u0000d", () -> tr("turtmod.module." + slug(this.name) + ".desc", this.desc));
      }

      /** General settings (Appearance, Menus, ...) live in the General sidebar, not in the module list. */
      public boolean general() {
         return GENERAL_KINDS.contains(this.kind);
      }

      public boolean hasSwitch() {
         return this.on != null && this.set != null;
      }

      public boolean isOn() {
         TurtModConfig c = TurtModClient.getConfig();
         return c != null && this.on != null && this.on.apply(c);
      }

      public void setOn(boolean v) {
         TurtModConfig c = TurtModClient.getConfig();
         if (c != null && this.set != null) this.set.accept(c, v);
      }
   }

   @FunctionalInterface
   public interface Consumer2 {
      void accept(TurtModConfig c, boolean v);
   }

   // translated names/descriptions, computed once (re-done when the game language changes)
   private static final java.util.Map<String, String> TEXT = new java.util.HashMap<>();
   private static Object textLang;

   static String cached(String key, java.util.function.Supplier<String> make) {
      Object lang = null;
      try {
         lang = net.minecraft.class_2477.method_10517();
      } catch (RuntimeException ignored) {
      }
      if (lang != textLang) {
         textLang = lang;
         TEXT.clear();
      }
      return TEXT.computeIfAbsent(key, k -> make.get());
   }

   static String slug(String s) {
      return s.toLowerCase(java.util.Locale.ROOT).replaceAll("[^a-z0-9]+", "_").replaceAll("^_|_$", "");
   }

   static String tr(String key, String fallback) {
      try {
         net.minecraft.class_2477 lang = net.minecraft.class_2477.method_10517();
         if (lang != null && lang.method_4678(key)) return lang.method_48307(key);
      } catch (RuntimeException ignored) {
      }
      return fallback;
   }

   private static final List<Module> ALL = new ArrayList<>();

   /** Kinds that are general settings, not modules (shown under General in the menu sidebar). */
   public static final java.util.Set<ModuleKind> GENERAL_KINDS = java.util.EnumSet.of(
      ModuleKind.THEME_SETTINGS, ModuleKind.TURT_BUTTONS, ModuleKind.MODULE_TOASTS, ModuleKind.SERVER_TOOLS,
      ModuleKind.RESOURCE_PACKS, ModuleKind.MENU_BACKGROUND, ModuleKind.GAME_WINDOW, ModuleKind.INVENTORY_MENUS,
      ModuleKind.DISCORD_RPC, ModuleKind.KIT_LOADER, ModuleKind.PROFILES);

   private static void add(String name, String tab, String desc, ModuleKind kind,
                           Function<TurtModConfig, Boolean> on, Consumer2 set) {
      ALL.add(new Module(name, tab, desc, kind, on, set));
   }

   static {
      // ---- Visual
      add("Fullbright", "Visual", "See in the dark with a smooth brightness boost. Keeps block shading.", ModuleKind.FULLBRIGHT,
         c -> c.visual.fullbright.enabled, (c, v) -> c.visual.fullbright.enabled = v);
      add("Zoom", "Visual", "Hold a key to zoom in. Scroll to zoom further.", ModuleKind.ZOOM,
         c -> c.visual.zoomEnabled, (c, v) -> c.visual.zoomEnabled = v);
      add("Freelook", "Visual", "Hold a key to look around without turning your player.", ModuleKind.FREELOOK,
         c -> c.visual.freelookEnabled, (c, v) -> c.visual.freelookEnabled = v);
      add("Low Fire", "Visual", "Lowers the burning overlay so you can still see.", ModuleKind.LOW_FIRE,
         c -> c.visual.disableFireOverlay, (c, v) -> c.visual.disableFireOverlay = v);
      add("Fog Tweaks", "Visual", "Push back or remove fog in water, lava, the Nether and more.", ModuleKind.FOG_CONTROLS,
         c -> c.visual.fogTweaksEnabled, (c, v) -> c.visual.fogTweaksEnabled = v);
      add("Overlays", "Visual", "Hide pumpkin, powder snow, portal and nausea screen effects.", ModuleKind.OVERLAYS,
         c -> c.visual.overlaysEnabled, (c, v) -> c.visual.overlaysEnabled = v);
      add("Hurt Cam", "Visual", "Change or remove the camera shake when you take damage.", ModuleKind.CAMERA_SETTINGS,
         c -> c.visual.hurtCamEnabled, (c, v) -> c.visual.hurtCamEnabled = v);
      add("Block Outline", "Visual", "Recolor and thicken the outline of the block you look at.", ModuleKind.BLOCK_OUTLINE,
         c -> c.visual.recolorBlockOutline, (c, v) -> c.visual.recolorBlockOutline = v);
      add("Held Item Tweaks", "Visual", "Resize, move and rotate the items in your hands.", ModuleKind.HELD_ITEM,
         c -> c.visual.heldItemTweaksEnabled, (c, v) -> c.visual.heldItemTweaksEnabled = v);
      add("Own Nametag", "Visual", "Show your own nametag in third person.", ModuleKind.OWN_NAMETAG,
         c -> c.visual.showOwnNametag, (c, v) -> c.visual.showOwnNametag = v);
      add("Fishing Line", "Visual", "Recolor the fishing rod line.", ModuleKind.FISHING_LINE,
         c -> c.visual.fishingRodOverlay, (c, v) -> c.visual.fishingRodOverlay = v);
      add("Particle Tweaks", "Visual", "Hide chosen particles or make them fade out faster.", ModuleKind.HIDE_PARTICLES,
         c -> c.misc.hideParticlesEnabled, (c, v) -> c.misc.hideParticlesEnabled = v);
      add("Clear View", "Visual", "Hide your own potion swirls and shrink eating crumbs.", ModuleKind.CLEAR_VIEW,
         c -> c.misc.clearViewEnabled, (c, v) -> c.misc.clearViewEnabled = v);

      // ---- HUD
      add("Armor HUD", "HUD", "Your armor and its durability, with a warning before it breaks.", ModuleKind.ARMOR_HUD,
         c -> c.hud.movableArmorHud, (c, v) -> c.hud.movableArmorHud = v);
      add("Potion HUD", "HUD", "Active effects with timers.", ModuleKind.POTION_HUD,
         c -> c.hud.movablePotionHud, (c, v) -> c.hud.movablePotionHud = v);
      add("Keystrokes", "HUD", "Shows your movement keys and clicks. Follows your keybinds.", ModuleKind.KEYSTROKES,
         c -> c.hud.keystrokesHud, (c, v) -> c.hud.keystrokesHud = v);
      add("CPS Counter", "HUD", "Your clicks per second.", ModuleKind.CPS_COUNTER,
         c -> c.hud.cpsCounterHud, (c, v) -> c.hud.cpsCounterHud = v);
      add("FPS/Ping", "HUD", "A small FPS and ping readout.", ModuleKind.FPS_PING,
         c -> c.hud.minimalFpsPingOverlay || c.hud.pingHudEnabled, (c, v) -> { c.hud.minimalFpsPingOverlay = v; c.hud.pingHudEnabled = v; });
      add("Coordinates", "HUD", "Your position, facing and biome.", ModuleKind.COORDINATES_HUD,
         c -> c.hud.coordinatesHud, (c, v) -> c.hud.coordinatesHud = v);
      add("Bow Boost Trainer", "Combat", "Shows you when to let go to bow boost. Needs a Punch bow.", ModuleKind.BOW_BOOST,
         c -> c.hud.bowBoostTrainer, (c, v) -> c.hud.bowBoostTrainer = v);
      add("Slot Lock", "Utility", "Lock slots so their items can't be dropped, moved or swapped by accident.", ModuleKind.SLOT_LOCK,
         c -> c.hud.slotLockEnabled, (c, v) -> c.hud.slotLockEnabled = v);
      add("Media Player", "Utility", "See and control the music or video playing on your PC, without alt-tabbing.", ModuleKind.MEDIA_PLAYER,
         c -> c.hud.mediaPlayer, (c, v) -> c.hud.mediaPlayer = v);
      add("Combat Info", "Combat", "Mace fall meter, distance to the player you look at, spear charge. Only shows when it matters.", ModuleKind.COMBAT_INFO,
         c -> c.hud.combatInfo, (c, v) -> c.hud.combatInfo = v);
      add("Cooldowns", "HUD", "Pearl, wind charge, chorus and shield cooldowns, only while they cool down.", ModuleKind.COOLDOWNS,
         c -> c.hud.cooldownsHud, (c, v) -> c.hud.cooldownsHud = v);
      add("Reach Display", "HUD", "How far away your last hit landed.", ModuleKind.REACH,
         c -> c.hud.reachDisplay, (c, v) -> c.hud.reachDisplay = v);
      add("Sprint Display", "HUD", "Shows when you sprint, sneak or swim, keeps toggle sprint after respawn and more sprint options.", ModuleKind.SPRINT_HUD,
         c -> c.hud.toggleSprintHud, (c, v) -> c.hud.toggleSprintHud = v);
      add("Inventory HUD", "HUD", "Your inventory contents on screen.", ModuleKind.INVENTORY_HUD,
         c -> c.hud.inventoryHudEnabled, (c, v) -> c.hud.inventoryHudEnabled = v);
      add("Elytra Pitch HUD", "HUD", "Your glide angle (and yaw) while flying with an elytra. Move it in the HUD editor.", ModuleKind.ELYTRA_HUD,
         c -> c.visual.elytraPitchHud, (c, v) -> c.visual.elytraPitchHud = v);
      add("Clean F3", "HUD", "A shorter, easier to read debug screen.", ModuleKind.CLEAN_F3,
         c -> c.hud.cleanF3Mode, (c, v) -> c.hud.cleanF3Mode = v);
      add("Scoreboard Tweaks", "HUD", "Move, scale or hide the sidebar scoreboard.", ModuleKind.SCOREBOARD,
         c -> c.visual.scoreboardTweaksEnabled, (c, v) -> c.visual.scoreboardTweaksEnabled = v);
      add("Module Notifications", "HUD", "A small popup when a module turns on or off.", ModuleKind.MODULE_TOASTS,
         c -> c.hud.moduleToasts, (c, v) -> c.hud.moduleToasts = v);

      // ---- Combat
      add("Hitboxes", "Combat", "Entity hitboxes with your own colors.", ModuleKind.CUSTOM_HITBOXES,
         c -> c.hud.customHitboxes, (c, v) -> c.hud.customHitboxes = v);
      add("Hit Color", "Combat", "Change the red flash when something takes damage.", ModuleKind.HIT_COLOR,
         c -> c.visual.hitColor.enabled, (c, v) -> c.visual.hitColor.enabled = v);
      add("Shield Tweaks", "Combat", "Color shields by state so you know when they can block.", ModuleKind.LOW_SHIELD,
         c -> c.visual.shieldTweaksEnabled, (c, v) -> c.visual.shieldTweaksEnabled = v);
      add("Item Counter", "HUD", "How many totems, crystals, obsidian, gapples, pearls and pots you have.", ModuleKind.ITEM_COUNTER,
         c -> c.hud.itemCounter, (c, v) -> c.hud.itemCounter = v);
      add("Calculator", "Utility", "Type /calc and some maths in chat: stacks, shulkers, nether coords, distances.", ModuleKind.CALCULATOR,
         c -> c.misc.calculator, (c, v) -> c.misc.calculator = v);
      add("Potion Counter", "HUD", "How many of each splash potion you have: healing, strength, speed...", ModuleKind.POTION_COUNTER,
         c -> c.hud.potionCounter, (c, v) -> c.hud.potionCounter = v);
      add("Saturation", "HUD", "Shows your hidden saturation as gold outlines on the food bar.", ModuleKind.SATURATION,
         c -> c.hud.saturationHud, (c, v) -> c.hud.saturationHud = v);
      add("Nick Hider", "Utility", "Shows a nickname instead of your name, only on your screen.", ModuleKind.NICK_HIDER,
         c -> c.misc.nickHider, (c, v) -> c.misc.nickHider = v);
      add("Boss Bar", "Visual", "Hide boss bars or make them smaller.", ModuleKind.BOSS_BAR,
         c -> c.visual.bossBarTweaks, (c, v) -> c.visual.bossBarTweaks = v);
      add("HUD & Screen Tweaks", "HUD", "Move every vanilla bar in the HUD editor, smooth hotbar, durability numbers and held item names.", ModuleKind.HUD_TWEAKS,
         c -> c.hud.hudTweaks, (c, v) -> c.hud.hudTweaks = v);
      add("Tab Tweaks", "HUD", "Ping as numbers, hide heads, you on top and your own tab list colors.", ModuleKind.TAB_TWEAKS,
         c -> c.hud.tabTweaks, (c, v) -> c.hud.tabTweaks = v);
      add("Shulker Tooltips", "Utility", "See what is inside shulker boxes (and your ender chest) when you hover them.", ModuleKind.SHULKER_TOOLTIPS,
         c -> c.visual.shulkerTooltips, (c, v) -> c.visual.shulkerTooltips = v);
      add("Crosshair", "Visual", "Draw your own pixel crosshair, plus hitmarker, target and shield indicators.", ModuleKind.CROSSHAIR,
         c -> c.visual.crosshairEnabled, (c, v) -> c.visual.crosshairEnabled = v);
      add("Enchant Glint", "Visual", "Your own colour for the enchantment shine, or the old bolder glint from before 1.19.4.", ModuleKind.ENCHANT_GLINT,
         c -> c.visual.glintColorOn, (c, v) -> c.visual.glintColorOn = v);
      add("Old Animations", "Visual", "The 1.7 / 1.8 look: block-hitting, old sword block, item positions, sneak and equip animations.", ModuleKind.OLD_ANIMATIONS,
         c -> c.visual.oldAnimEnabled, (c, v) -> c.visual.oldAnimEnabled = v);
      add("World Colors", "Visual", "Recolor the sky, fog, clouds, water, grass and leaves, plus your own time and weather.", ModuleKind.WORLD_COLORS,
         c -> c.visual.worldColorsEnabled, (c, v) -> c.visual.worldColorsEnabled = v);
      add("XP Orbs", "Visual", "Recolor, resize or hide experience orbs.", ModuleKind.XP_ORBS,
         c -> c.visual.xpOrbsEnabled, (c, v) -> c.visual.xpOrbsEnabled = v);
      add("Titles", "Visual", "Move, resize or hide titles, subtitles and the action bar.", ModuleKind.TITLES,
         c -> c.visual.titleTweaks, (c, v) -> c.visual.titleTweaks = v);
      add("Totem Pop Counter", "Combat", "Pops next to every name, plus how many totems you have left.", ModuleKind.TOTEM_POPS,
         c -> c.combat.totemPopCounter, (c, v) -> c.combat.totemPopCounter = v);
      add("Totem Tweaks", "Combat", "Smaller held totem and a less blinding pop animation.", ModuleKind.SMALL_TOTEM,
         c -> c.visual.enableSmallTotem, (c, v) -> c.visual.enableSmallTotem = v);
      add("Health Indicator", "Combat", "Hearts or numbers above other players.", ModuleKind.HEALTH_INDICATOR,
         c -> c.combat.playerHealthIndicator, (c, v) -> c.combat.playerHealthIndicator = v);
      add("True Health", "Combat", "Your own exact health as a number, with absorption and colour by health.", ModuleKind.TRUE_HEALTH,
         c -> c.combat.showExactHealthNumber, (c, v) -> c.combat.showExactHealthNumber = v);
      add("Locator Bar", "HUD", "Player faces instead of dots on the locator bar, with distance and names.", ModuleKind.LOCATOR_BAR,
         c -> c.visual.locatorHeads, (c, v) -> c.visual.locatorHeads = v);
      add("Ping Display", "Combat", "Ping in the tab list and above nametags.", ModuleKind.PING_DISPLAY,
         c -> c.hud.pingInTab || c.visual.pingOnNametag, (c, v) -> { c.hud.pingInTab = v; c.visual.pingOnNametag = v; });
      add("TNT Timer", "Combat", "Countdown above lit TNT, green to red.", ModuleKind.TNT_TIMER,
         c -> c.visual.tntTimer, (c, v) -> c.visual.tntTimer = v);
      add("Item Scale", "Combat", "Make thrown and dropped pearls, gapples, wind charges and potions bigger or smaller.", ModuleKind.ITEM_SCALE,
         c -> c.visual.itemScaleEnabled, (c, v) -> c.visual.itemScaleEnabled = v);

      // ---- Utility
      add("Emoji Type", "Utility", "Type :sword: and it becomes \u2694. Type : and letters in chat to pick one.", ModuleKind.EMOJI_TYPE,
         c -> c.misc.emojiType, (c, v) -> c.misc.emojiType = v);
      add("Chat Tweaks", "Utility", "Stack repeated messages, timestamps, longer history. Ctrl+F or the search button in chat to search.", ModuleKind.CHAT_TWEAKS,
         c -> c.hud.chatTweaksEnabled, (c, v) -> c.hud.chatTweaksEnabled = v);
      add("Screenshot Tools", "Utility", "Preview, edit and copy screenshots right after you take them.", ModuleKind.BETTER_SCREENSHOT,
         c -> c.hud.betterScreenshotActions, (c, v) -> c.hud.betterScreenshotActions = v);
      add("Death Coords", "Utility", "Remembers where you died and lets you copy it.", ModuleKind.DEATH_COORDS,
         c -> c.misc.deathCoords, (c, v) -> c.misc.deathCoords = v);
      add("Mute Sounds", "Utility", "Silence the sounds you pick.", ModuleKind.MUTE_SOUNDS,
         c -> c.misc.muteSoundsEnabled, (c, v) -> c.misc.muteSoundsEnabled = v);
      add("Command Keys", "Utility", "Bind keys to chat messages and commands.", ModuleKind.COMMAND_KEYS,
         c -> c.misc.commandKeysEnabled, (c, v) -> c.misc.commandKeysEnabled = v);
      add("Gamemode Switcher", "Utility", "Use the F3+F4 gamemode menu without op.", ModuleKind.GAMEMODE_SWITCHER,
         c -> c.misc.noOpGamemodeSwitcher, (c, v) -> c.misc.noOpGamemodeSwitcher = v);
      add("Discord RPC", "Utility", "Show that you are playing on your Discord profile.", ModuleKind.DISCORD_RPC,
         c -> c.misc.discordRpc.enabled, (c, v) -> c.misc.discordRpc.enabled = v);
      add("TurtMod Buttons", "Utility", "Every game button (title screen, pause, options) in the TurtMod style.", ModuleKind.TURT_BUTTONS,
         c -> c.misc.turtButtons, (c, v) -> c.misc.turtButtons = v);
      add("Menu Background", "Utility", "Use your own picture as the title screen background.", ModuleKind.MENU_BACKGROUND,
         c -> c.misc.menuBackgroundEnabled, (c, v) -> c.misc.menuBackgroundEnabled = v);
      add("Inventory & Menus", "Utility", "Inventory size, click outside to close, keep cursor, scroll long tooltips, enchant numbers and more.", ModuleKind.INVENTORY_MENUS,
         c -> c.visual.screenTweaks, (c, v) -> c.visual.screenTweaks = v);
      add("Server Tools", "Utility", "Your last 5 servers on the title screen, server search, reconnect and auto reconnect.", ModuleKind.SERVER_TOOLS, null, null);
      add("Resource Packs", "Utility", "TurtMod's resource pack screen and packs in sub-folders.", ModuleKind.RESOURCE_PACKS, null, null);
      add("FPS & Window", "Utility", "Lower FPS in the background or in menus, borderless fullscreen.", ModuleKind.GAME_WINDOW, null, null);
      add("Highlighter", "Visual", "Colours the slot behind PvP items: totems, pearls, crystals, crossbows by enchant and more.", ModuleKind.HIGHLIGHTER,
         c -> c.visual.highlighter, (c, v) -> c.visual.highlighter = v);
      add("Colour Filter", "Visual", "Vivid, muted, grayscale, warm, cool and more for the world. Your HUD stays normal.", ModuleKind.COLOR_FILTER,
         c -> c.visual.colorFilterOn, (c, v) -> c.visual.colorFilterOn = v);
      add("Mounts", "Visual", "See through your horse in first person and show its speed, jump and health.", ModuleKind.MOUNTS, null, null);
      add("Kit Loader", "Utility", "Save inventories as kits and load them later.", ModuleKind.KIT_LOADER, null, null);
      add("Theme", "Utility", "Colors and opacity of every TurtMod HUD.", ModuleKind.THEME_SETTINGS, null, null);
      add("Profiles", "Utility", "Save setups to slots, or copy and paste a settings code to share.", ModuleKind.PROFILES, null, null);
   }

   private MenuModules() {
   }

   public static List<Module> all() {
      return ALL;
   }

   public static Module byKind(ModuleKind kind) {
      for (Module m : ALL) {
         if (m.kind() == kind) return m;
      }
      return null;
   }
}
