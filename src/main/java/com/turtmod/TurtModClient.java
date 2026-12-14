package com.turtmod;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.turtmod.chat.ScreenshotUploadFeature;
import com.turtmod.combat.HealthNumberFeature;
import com.turtmod.config.ConfigManager;
import com.turtmod.config.TurtModConfig;
import com.turtmod.config.TurtModConfigScreenFactory;
import com.turtmod.config.TurtModConfigScreenFactory.ModuleKind;
import com.turtmod.cosmetics.CosmeticManager;
import com.turtmod.discord.TurtDiscordRpcService;
import com.turtmod.hud.CommandKeysFeature;
import com.turtmod.hud.CpsCounterFeature;
import com.turtmod.hud.DeathCoordsFeature;
import com.turtmod.hud.ElytraPitchFeature;
import com.turtmod.hud.FpsPingOverlayFeature;
import com.turtmod.hud.HudPanelsFeature;
import com.turtmod.hud.InventoryHudFeature;
import com.turtmod.hud.KeystrokesFeature;
import com.turtmod.hud.ReachDisplayFeature;
import com.turtmod.hud.ToggleSprintFeature;
import com.turtmod.utils.CPSTracker;
import com.turtmod.utils.ShieldTracker;
import com.turtmod.utils.TurtLogger;
import com.turtmod.visual.FreeLookFeature;
import com.turtmod.visual.FullbrightFeature;
import com.turtmod.visual.ZoomFeature;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.class_1657;
import net.minecraft.class_2172;
import net.minecraft.class_2561;
import net.minecraft.class_2960;
import net.minecraft.class_304;
import net.minecraft.class_7923;
import net.minecraft.class_310;
import net.minecraft.class_332;
import net.minecraft.class_437;
import net.minecraft.class_9779;
import net.minecraft.class_304.class_11900;
import net.minecraft.class_3675.class_307;

public final class TurtModClient implements ClientModInitializer {
   public static final String MOD_ID = "turtmod";
   private static TurtModConfig config;
   private static class_304 openConfigKey;
   private static class_304 quickSearchKey;
   public static class_304 skinFanKey;
   public static class_304 hurtCamToggleKey, hurtCamUpKey, hurtCamDownKey, calcKey;
   private static class_304 lyricsEarlierKey, lyricsLaterKey, scoreMeKey, scoreThemKey, scoreResetKey, shareCoordsKey, fbUpKey, fbDownKey;
   private static final class_304[] profileKeys = new class_304[com.turtmod.config.ProfileManager.SLOTS];
   private static class_304 freelookKey;
   private static class_304 openHealthConfigKey;
   private static class_304 toggleHealthIndicatorKey;
   private static class_304 healthOffsetUpKey;
   private static class_304 healthOffsetDownKey;
   private static class_304 resetHealthOffsetKey;
   private static class_304 resetPopsKey;
   private static class_304 mediaToggleKey, mediaNextKey, mediaPrevKey, slotLockKey, scoreboardKey, chatPeekKey;

   public static class_304 getChatPeekKey() {
      return chatPeekKey;
   }

   public static class_304 getSlotLockKey() {
      return slotLockKey;
   }
   private static final class_304[] commandKeyBinds = new class_304[CommandKeysFeature.SLOTS];

   public static class_304 getResetPopsKey() {
      return resetPopsKey;
   }

   /** The keybind for command-key slot (0-based), or null if out of range / not yet registered. */
   public static class_304 getCommandKeyBind(int slot) {
      return slot >= 0 && slot < commandKeyBinds.length ? commandKeyBinds[slot] : null;
   }

   private static class_304 reg(class_304 key, String group) {
      return com.turtmod.config.TurtKeys.register(KeyBindingHelper.registerKeyBinding(key), group);
   }

   public static TurtModConfig getConfig() {
      return config;
   }

   /** Reloads the in-memory config from disk. Call after ConfigManager.reset()/external
    *  edits so the live mod state reflects the new values (otherwise getConfig() keeps
    *  returning the stale object and "Reset All" appears to do nothing). */
   public static void reloadConfig() {
      config = ConfigManager.load();
      TurtDiscordRpcService.bootstrap(config);
   }

   /** Resets every setting to defaults IN PLACE (same object), so open screens never hold a stale config. */
   public static void resetConfigToDefaults() {
      ConfigManager.resetInto(config);
      TurtDiscordRpcService.bootstrap(config);
   }

   /**
    * One-time upgrade of the HUD theme to the menu-card look. Only applies when the theme still holds
    * the exact pre-revamp defaults, so anyone who customised their colours keeps them untouched.
    */
   private static void migrateLegacyTheme(TurtModConfig cfg) {
      if (cfg == null) {
         return;
      }
      TurtModConfig.CustomTheme t = cfg.theme;
      if (t.hudBackgroundColor == -14540254 && t.hudBackgroundAlpha == 49 && t.hudBorderColor == -9790395) {
         TurtModConfig.CustomTheme d = new TurtModConfig.CustomTheme();
         t.hudBackgroundColor = d.hudBackgroundColor;
         t.hudBackgroundAlpha = d.hudBackgroundAlpha;
         t.hudBorderColor = d.hudBorderColor;
         t.cornerRadius = d.cornerRadius;
         t.hudGlass = d.hudGlass;
         t.hudAccentBar = d.hudAccentBar;
         ConfigManager.save(cfg);
         TurtLogger.info("Upgraded HUD theme to the new menu-card defaults.");
      }
   }

   public void onInitializeClient() {
      config = ConfigManager.load();
      migrateLegacyTheme(config);
      try {
         com.turtmod.ui.pet.PetPip.register();
         com.turtmod.ui.pet.PetOnPanels.register();   // TurtPet's own GUI model element (one render target per draw)
      } catch (Throwable t) {
         TurtLogger.error("TurtPet renderer: " + t);
      }
      // Initialise vanilla's server-address resolver here, on the game thread with the right class loader.
      // If a background thread touches it first, its ServiceLoader fails and joining/pinging breaks for the session.
      try {
         java.util.Objects.requireNonNull(net.minecraft.class_6370.field_33745);
      } catch (Throwable t) {
         TurtLogger.info("address resolver init failed: " + t);
      }
      CosmeticManager.init();
      TurtLogger.info("TurtMod initializing...");
      TurtLogger.info("Config loaded from: " + (config != null ? "memory" : "FAILED"));
      TurtDiscordRpcService.bootstrap(config);
      // One "TurtMod" category in vanilla Controls. Every key is also listed (with Shift/Ctrl/Alt combos and
      // conflict warnings) on TurtMod's own Keybinds page via TurtKeys.
      class_304.class_11900 cat = com.turtmod.config.TurtKeys.category();
      openConfigKey = reg(new class_304("key.turtmod.open_config", class_307.field_1668, 344, cat), "General");   // Right Shift (Lunar/Feather convention)
      quickSearchKey = reg(new class_304("key.turtmod.quick_search", class_307.field_1668, 92, cat), "General");   // \ = quick search bar
      for (int i = 0; i < profileKeys.length; i++) {   // unbound by default
         profileKeys[i] = reg(new class_304("key.turtmod.profile_" + (i + 1), class_307.field_1668, -1, cat), "Profiles");
      }
      KeyBindingHelper.registerKeyBinding(ZoomFeature.getZoomKey());
      com.turtmod.config.TurtKeys.register(ZoomFeature.getZoomKey(), "Zoom");
      freelookKey = reg(new class_304("key.turtmod.freelook_hold", class_307.field_1668, 342, cat), "Freelook");
      resetPopsKey = reg(new class_304("key.turtmod.reset_pops", class_307.field_1668, 299, cat), "Totem Pop Counter");   // F10, like TotemCounter
      mediaToggleKey = reg(new class_304("key.turtmod.media_toggle", class_307.field_1668, -1, cat), "Media Player");
      scoreMeKey = reg(new class_304("key.turtmod.score_me", class_307.field_1668, -1, cat), "Combat Info");
      scoreThemKey = reg(new class_304("key.turtmod.score_them", class_307.field_1668, -1, cat), "Combat Info");
      skinFanKey = reg(new class_304("key.turtmod.skin_fan", class_307.field_1668, -1, cat), "Wardrobe");
      hurtCamToggleKey = reg(new class_304("key.turtmod.hurtcam_toggle", class_307.field_1668, -1, cat), "Hurt Cam");   // unbound (BetterHurtCam used F6-F8)
      hurtCamUpKey = reg(new class_304("key.turtmod.hurtcam_up", class_307.field_1668, -1, cat), "Hurt Cam");
      hurtCamDownKey = reg(new class_304("key.turtmod.hurtcam_down", class_307.field_1668, -1, cat), "Hurt Cam");
      calcKey = reg(new class_304("key.turtmod.calc", class_307.field_1668, -1, cat), "Calculator");
      scoreResetKey = reg(new class_304("key.turtmod.score_reset", class_307.field_1668, -1, cat), "Combat Info");
      shareCoordsKey = reg(new class_304("key.turtmod.share_coords", class_307.field_1668, -1, cat), "Coordinates");
      fbUpKey = reg(new class_304("key.turtmod.fullbright_up", class_307.field_1668, -1, cat), "Fullbright");
      fbDownKey = reg(new class_304("key.turtmod.fullbright_down", class_307.field_1668, -1, cat), "Fullbright");
      lyricsEarlierKey = reg(new class_304("key.turtmod.lyrics_earlier", class_307.field_1668, -1, cat), "Media Player");
      lyricsLaterKey = reg(new class_304("key.turtmod.lyrics_later", class_307.field_1668, -1, cat), "Media Player");
      mediaNextKey = reg(new class_304("key.turtmod.media_next", class_307.field_1668, -1, cat), "Media Player");
      mediaPrevKey = reg(new class_304("key.turtmod.media_prev", class_307.field_1668, -1, cat), "Media Player");
      slotLockKey = reg(new class_304("key.turtmod.slot_lock", class_307.field_1668, -1, cat), "Slot Lock");
      scoreboardKey = reg(new class_304("key.turtmod.scoreboard_toggle", class_307.field_1668, -1, cat), "Scoreboard Tweaks");
      chatPeekKey = reg(new class_304("key.turtmod.chat_peek", class_307.field_1668, -1, cat), "Chat Tweaks");
      net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback.EVENT.register((stack, tipCtx, tipType, lines) -> {
         TurtModConfig c = getConfig();   // Saturation: what a food gives, right in its tooltip (AppleSkin idea)
         if (c == null || !c.misc.enabled || !c.hud.saturationHud || !c.hud.saturationFoodTooltip) return;
         net.minecraft.class_4174 food = stack.method_58694(net.minecraft.class_9334.field_50075);
         if (food == null) return;
         lines.add(net.minecraft.class_2561.method_43470("\u2764 " + food.comp_2491() + " hunger  \u00b7  "
            + String.format(java.util.Locale.ROOT, "%.1f", food.comp_2492()) + " saturation").method_54663(0xFFC8A25A));
      });
      openHealthConfigKey = reg(new class_304("key.turtmod.health_config", class_307.field_1668, -1, cat), "Health Indicator");
      toggleHealthIndicatorKey = reg(new class_304("key.turtmod.health_toggle", class_307.field_1668, -1, cat), "Health Indicator");
      healthOffsetUpKey = reg(new class_304("key.turtmod.health_offset_up", class_307.field_1668, -1, cat), "Health Indicator");
      healthOffsetDownKey = reg(new class_304("key.turtmod.health_offset_down", class_307.field_1668, -1, cat), "Health Indicator");
      resetHealthOffsetKey = reg(new class_304("key.turtmod.health_offset_reset", class_307.field_1668, -1, cat), "Health Indicator");
      for (int i = 0; i < commandKeyBinds.length; i++) {
         commandKeyBinds[i] = reg(new class_304("key.turtmod.command_key_" + (i + 1), class_307.field_1668, -1, cat), "Command Keys");
      }
      this.registerClientCommands();
      com.turtmod.kit.KitIO.init();
      com.turtmod.utils.UpdateChecker.checkAsync();
      TurtLogger.success("TurtMod initialized successfully!");
      ClientTickEvents.END_CLIENT_TICK.register(this::onClientTick);
      ClientTickEvents.END_CLIENT_TICK.register(c -> { try { com.turtmod.ui.Panorama360.tick(c); } catch (Throwable ignored) { } });
      net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents.BEFORE_BLOCK_OUTLINE.register(
         (ctx, outline) -> com.turtmod.visual.BlockOutlineFill.render(ctx, outline));
      net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents.AFTER_ENTITIES.register(
         ctx -> safeRenderStatic("tntTimer", () -> com.turtmod.visual.TntTimerRenderer.render(ctx)));
      net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents.AFTER_ENTITIES.register(
         ctx -> safeRenderStatic("hitboxGradients", () -> com.turtmod.visual.HitboxGradientRenderer.render(ctx)));
      net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents.AFTER_ENTITIES.register(
         ctx -> safeRenderStatic("damageNumbers", () -> com.turtmod.visual.DamageNumbers.render(ctx)));
      ClientLifecycleEvents.CLIENT_STOPPING.register((ClientLifecycleEvents.ClientStopping)(client) -> {
         if (client.field_1687 != null) com.turtmod.hud.ChatHistoryStore.save(client);
         try {   // TurtPet remembers its mood
            com.turtmod.ui.pet.TurtPet.INSTANCE.saveMood();
            if (getConfig() != null) ConfigManager.save(getConfig());
         } catch (Throwable ignored) {
         }
         ConfigManager.flush();   // write any debounced save before the JVM exits
         TurtDiscordRpcService.shutdown();
      });
      // Freelook: restore the camera when leaving a world/server. GameOptions is client-level and
      // survives the disconnect, so without this an active Freelook leaves the game stuck in the
      // third-person view it forced (and that stale value poisons the next activation).
      // PvP tracker: your swings at entities (confirmed later from the server's hurt timer)
      net.fabricmc.fabric.api.event.player.AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
         if (world.method_8608()) com.turtmod.combat.PvpTracker.onAttack(entity);
         if (world.method_8608()) com.turtmod.hud.ExtraHud.onAttack(player, entity);
         com.turtmod.hud.AutoHud.activity();
         return net.minecraft.class_1269.field_5811;
      });
      // Lunar-style profiles: a profile can list servers it switches to when you join them
      ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> {
         try {
            net.minecraft.class_642 info = client.method_1558();
            if (info != null) com.turtmod.config.ProfileManager.onJoin(info.field_3761);
            com.turtmod.hud.ChatHistoryStore.onJoin(client);
            com.turtmod.utils.UtilityTweaks.onJoin(client);
            TurtModConfig wc = getConfig();
            if (wc != null && !wc.misc.welcomeShown && client.field_1724 != null) {   // first time ever in a world
               wc.misc.welcomeShown = true;
               ConfigManager.save(wc);
               client.field_1724.method_7353(net.minecraft.class_2561.method_43470("TurtMod is ready. Press ")
                  .method_10852(net.minecraft.class_2561.method_43470("Right Shift").method_27692(net.minecraft.class_124.field_1060))
                  .method_10852(net.minecraft.class_2561.method_43470(" to open it (a short tour shows you around).")), false);
            }
         } catch (RuntimeException e) {
            com.turtmod.utils.TurtLogger.error("Profile auto-switch failed: " + e);
         }
      });
      ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
         com.turtmod.hud.ChatHistoryStore.save(client);
         FreeLookFeature.reset(client);
         DeathCoordsFeature.resetPending();
         com.turtmod.visual.ShulkerTooltips.clearCache();
         com.turtmod.hud.CommandKeysFeature.stopAll();
         com.turtmod.utils.PlayData.sessionEnd();   // time played per server (Play)
      });
      HudRenderCallback.EVENT.register(this::onHudRender);
      ScreenEvents.AFTER_INIT.register((client, screen, w, h) -> {   // vanilla pause menu: + a TurtMod button above Quit
         try {
            com.turtmod.ui.PauseExtras.add(client, screen);
         } catch (Throwable t) {
            TurtLogger.error("Pause menu button: " + t);
         }
      });
      ScreenEvents.AFTER_INIT.register((client, screen, w, h) -> {   // round 12: Cancel on the multiplayer loading-terrain screen
         if (screen instanceof net.minecraft.class_3928 && client.method_1576() == null && com.turtmod.ui.JoinScreenArt.on()) {
            net.fabricmc.fabric.api.client.screen.v1.Screens.getButtons(screen).add(com.turtmod.ui.ForeignButtons.ours(net.minecraft.class_4185.method_46430(
               net.minecraft.class_5244.field_24335, b -> client.method_73360(net.minecraft.class_2561.method_43471("connect.aborted")))
               .method_46434(w / 2 - 60, Math.min(h - 28, h / 2 + 24), 120, 20).method_46431()));
         }
      });
      ScreenEvents.AFTER_INIT.register((client, screen, w, h) -> {   // round 12: leaving / disconnected screens
         if (!com.turtmod.ui.JoinScreenArt.on()) return;
         if (screen instanceof net.minecraft.class_419 dc && net.fabricmc.fabric.api.client.screen.v1.Screens.getButtons(screen).stream()
               .noneMatch(b -> b.method_25369().getString().equals("Copy reason"))) {   // never add them twice
            // Reconnect already exists (UtilityTweaks, with auto-reconnect) at the bottom: Copy reason sits just above it
            net.fabricmc.fabric.api.client.screen.v1.Screens.getButtons(screen).add(com.turtmod.ui.ForeignButtons.ours(net.minecraft.class_4185.method_46430(
               net.minecraft.class_2561.method_43470("Copy reason"),
               b -> client.field_1774.method_1455(((com.turtmod.mixin.client.DisconnectedScreenAccessor) dc).turtmod$info().comp_2853().getString()))
               .method_46434(w / 2 - 100, h - 54, 200, 20).method_46431()));
         }
         if (screen instanceof net.minecraft.class_419 || screen instanceof net.minecraft.class_424) {
            ScreenEvents.afterRender(screen).register((s2, ctx, mx, my, d) ->
               com.turtmod.ui.JoinScreenArt.leavingRecap(ctx, s2.field_22789, s2 instanceof net.minecraft.class_424 ? s2.field_22790 / 2 + 24 : s2.field_22790 - 72));
         }
      });
      ScreenEvents.AFTER_INIT.register((client, screen, w, h) -> {   // pause menu: a still moment for a world thumbnail
         if (screen instanceof net.minecraft.class_433) com.turtmod.utils.WorldThumbs.onPause();
      });
      ScreenEvents.AFTER_INIT.register((client, screen, w, h) -> {   // hide chosen title / pause menu buttons
         if (config == null || !config.misc.enabled) return;
         if (!(screen instanceof net.minecraft.class_433 || screen instanceof net.minecraft.class_442)) return;
         java.util.Set<String> hide = new java.util.HashSet<>();
         if (config.misc.hideRealmsButton) hide.add("menu.online");
         if (config.misc.hideFeedbackButtons) { hide.add("menu.sendFeedback"); hide.add("menu.reportBugs"); hide.add("menu.feedback"); }
         if (config.misc.hideReportingButton) hide.add("menu.playerReporting");
         if (config.misc.hideLanButton) hide.add("menu.shareToLan");
         if (hide.isEmpty()) return;
         for (net.minecraft.class_339 b : net.fabricmc.fabric.api.client.screen.v1.Screens.getButtons(screen)) {
            if (b.method_25369().method_10851() instanceof net.minecraft.class_2588 tr && hide.contains(tr.method_11022())) b.field_22764 = false;
         }
      });
      net.fabricmc.fabric.api.client.rendering.v1.TooltipComponentCallback.EVENT.register(com.turtmod.visual.ShulkerTooltips::component);

      // Death coordinates: draw on the vanilla death screen (no mixin needed).
      ScreenEvents.AFTER_INIT.register((client, screen, w, h) -> {
         // Shulker Tooltips: remember your ender chest contents when you close it
         if (screen instanceof net.minecraft.class_476 chest && com.turtmod.visual.ShulkerTooltips.isEnderChestTitle(screen.method_25440())) {
            ScreenEvents.remove(screen).register(s -> {
               java.util.List<net.minecraft.class_1799> items = new java.util.ArrayList<>();
               for (int i = 0; i < 27; i++) items.add(chest.method_17577().method_7611(i).method_7677());
               com.turtmod.visual.ShulkerTooltips.cacheEnderChest(items);
            });
         }
         safeRenderStatic("utilityButtons", () -> com.turtmod.utils.UtilityTweaks.afterInit(client, screen, w, h));
         safeRenderStatic("serverSearch", () -> com.turtmod.utils.ServerSearch.afterInit(client, screen, w));
         safeRenderStatic("worldSort", () -> com.turtmod.utils.WorldSort.afterInit(client, screen, w));
         if (screen instanceof net.minecraft.class_408) {   // chat: tabs + image preview drawn over it
            ScreenEvents.afterRender(screen).register((scr, ctx, mx, my, delta) -> {
               safeRenderStatic("chatTabs", () -> com.turtmod.chat.ChatTabs.render(ctx, scr.field_22789, scr.field_22790, mx, my));
               safeRenderStatic("chatHover", () -> com.turtmod.chat.ChatHover.render(ctx, mx, my));
               safeRenderStatic("chatImagePreview", () -> com.turtmod.chat.ChatImagePreview.render(ctx, scr.field_22789, scr.field_22790, mx, my));
            });
         }
         if (screen instanceof net.minecraft.class_6599 controls) {
            safeRenderStatic("controlsSearch", () -> com.turtmod.config.ControlsSearch.attach(client, controls, w));
         }
         if (screen instanceof net.minecraft.class_418) {
            DeathCoordsFeature.addDeathScreenButtons(client, screen);
            ScreenEvents.afterRender(screen).register((scr, ctx, mx, my, delta) ->
               DeathCoordsFeature.render(ctx, client, scr.field_22789, scr.field_22790));
         }
      });
   }

   private void registerClientCommands() {
      ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> {
         com.turtmod.chat.Calculator.register(dispatcher);
         LiteralArgumentBuilder<FabricClientCommandSource> root = ClientCommandManager.literal("turtmod");

         root.then(ClientCommandManager.literal("screenshot")
            .then(ClientCommandManager.literal("open").executes((ctx) -> { ScreenshotUploadFeature.openLastScreenshot(class_310.method_1551()); return 1; }))
            .then(ClientCommandManager.literal("view").executes((ctx) -> { ScreenshotUploadFeature.viewLastScreenshot(class_310.method_1551()); return 1; }))
            .then(ClientCommandManager.literal("folder").executes((ctx) -> { ScreenshotUploadFeature.openScreenshotFolder(class_310.method_1551()); return 1; }))
            .then(ClientCommandManager.literal("copy").executes((ctx) -> { ScreenshotUploadFeature.copyLastScreenshotPath(class_310.method_1551()); return 1; })));

         root.then(ClientCommandManager.literal("perf").executes((ctx) -> {   // what each TurtMod feature costs per frame
            StringBuilder sb = new StringBuilder("TurtMod cost per call (avg / peak, microseconds):");
            int n = 0;
            for (com.turtmod.utils.Guard.Stat st : com.turtmod.utils.Guard.snapshot()) {
               if (n++ >= 12) break;
               sb.append("\n ").append(st.name).append(": ").append(String.format(java.util.Locale.ROOT, "%.1f / %.1f", st.avgNs / 1000.0, st.peakNs / 1000.0));
            }
            sendCommandKeyFeedback(sb.toString());
            System.out.println("[turtmod-perf] " + sb.toString().replace("\n", " |"));
            return 1;
         }));
         root.then(ClientCommandManager.literal("home").executes((ctx) -> {
            com.turtmod.ui.shell.home.HomeScreen.classicSession = false;
            openNextTick = new com.turtmod.ui.shell.home.HomeScreen();
            return 1;
         }));
         root.then(ClientCommandManager.literal("worlds").executes((ctx) -> {
            openNextTick = new net.minecraft.class_526(new com.turtmod.ui.shell.home.HomeScreen());
            return 1;
         }));
         root.then(ClientCommandManager.literal("play").executes((ctx) -> {
            openNextTick = new net.minecraft.class_500(new com.turtmod.ui.shell.home.HomeScreen());
            return 1;
         }));
         root.then(ClientCommandManager.literal("mods").executes((ctx) -> {
            openNextTick = new com.turtmod.ui.menu.ModsScreen(null);
            return 1;
         }));
         root.then(ClientCommandManager.literal("crosshair").executes((ctx) -> {
            openNextTick = new com.turtmod.visual.CrosshairEditorScreen(null);
            return 1;
         }));
         root.then(ClientCommandManager.literal("cmdkey")
            .then(ClientCommandManager.literal("set")
               .then(ClientCommandManager.argument("slot", IntegerArgumentType.integer(1, CommandKeysFeature.SLOTS))
                  .then(ClientCommandManager.argument("command", StringArgumentType.greedyString()).executes((ctx) -> {
                     int slot = IntegerArgumentType.getInteger(ctx, "slot");
                     String text = StringArgumentType.getString(ctx, "command");
                     config.misc.ensureCommandKeys();
                     TurtModConfig.CommandKey key = config.misc.commandKeyMacros[slot - 1];
                     key.messages.clear();
                     key.messages.add(new TurtModConfig.CmdMsg(text, 0));
                     ConfigManager.save(config);
                     sendCommandKeyFeedback("Command Key " + slot + " set to: " + text);
                     return 1;
                  }))))
            .then(ClientCommandManager.literal("clear")
               .then(ClientCommandManager.argument("slot", IntegerArgumentType.integer(1, CommandKeysFeature.SLOTS)).executes((ctx) -> {
                  int slot = IntegerArgumentType.getInteger(ctx, "slot");
                  config.misc.ensureCommandKeys();
                  config.misc.commandKeyMacros[slot - 1].messages.clear();
                  ConfigManager.save(config);
                  sendCommandKeyFeedback("Command Key " + slot + " cleared.");
                  return 1;
               })))
            .then(ClientCommandManager.literal("list").executes((ctx) -> {
               config.misc.ensureCommandKeys();
               for (int i = 0; i < CommandKeysFeature.SLOTS; i++) {
                  TurtModConfig.CommandKey key = config.misc.commandKeyMacros[i];
                  int lines = key == null || key.messages == null ? 0 : key.messages.size();
                  String first = lines > 0 ? key.messages.get(0).text : "";
                  sendCommandKeyFeedback("Key " + (i + 1) + ": " + (lines == 0 ? "(empty)" : lines + " line(s), e.g. " + first));
               }
               return 1;
            })));

         root.then(ClientCommandManager.literal("particle")
            .then(ClientCommandManager.literal("hide").then(ClientCommandManager.argument("id", StringArgumentType.greedyString())
               .suggests((ctx, b) -> class_2172.method_9265(registryIds(class_7923.field_41180), b))
               .executes((ctx) -> { addToList(config.misc.hiddenParticleIds, StringArgumentType.getString(ctx, "id"), "Hiding particle"); return 1; })))
            .then(ClientCommandManager.literal("show").then(ClientCommandManager.argument("id", StringArgumentType.greedyString())
               .suggests((ctx, b) -> class_2172.method_9265(config.misc.hiddenParticleIds, b))
               .executes((ctx) -> { removeFromList(config.misc.hiddenParticleIds, StringArgumentType.getString(ctx, "id"), "Showing particle"); return 1; })))
            .then(ClientCommandManager.literal("list").executes((ctx) -> { sendCommandKeyFeedback("Hidden particles: " + listOrNone(config.misc.hiddenParticleIds)); return 1; }))
            .then(ClientCommandManager.literal("clear").executes((ctx) -> { config.misc.hiddenParticleIds.clear(); ConfigManager.save(config); sendCommandKeyFeedback("Cleared hidden particles."); return 1; })));

         root.then(ClientCommandManager.literal("pops")
            .then(ClientCommandManager.literal("debug").executes((ctx) -> {
               com.turtmod.combat.TotemPopCounter.debug = !com.turtmod.combat.TotemPopCounter.debug;
               sendCommandKeyFeedback("Pop debug " + (com.turtmod.combat.TotemPopCounter.debug ? "ON: every pop, death and reset is printed here." : "OFF."));
               return 1;
            }))
            .then(ClientCommandManager.literal("list").executes((ctx) -> { sendCommandKeyFeedback(com.turtmod.combat.TotemPopCounter.summary()); return 1; }))
            .then(ClientCommandManager.literal("reset").executes((ctx) -> { com.turtmod.combat.TotemPopCounter.reset(); sendCommandKeyFeedback("Pop counts reset."); return 1; })));

         root.then(ClientCommandManager.literal("sound")
            .then(ClientCommandManager.literal("mute").then(ClientCommandManager.argument("id", StringArgumentType.greedyString())
               .suggests((ctx, b) -> class_2172.method_9265(registryIds(class_7923.field_41172), b))
               .executes((ctx) -> { addToList(config.misc.mutedSoundIds, StringArgumentType.getString(ctx, "id"), "Muting sound"); return 1; })))
            .then(ClientCommandManager.literal("unmute").then(ClientCommandManager.argument("id", StringArgumentType.greedyString())
               .suggests((ctx, b) -> class_2172.method_9265(config.misc.mutedSoundIds, b))
               .executes((ctx) -> { removeFromList(config.misc.mutedSoundIds, StringArgumentType.getString(ctx, "id"), "Unmuting sound"); return 1; })))
            .then(ClientCommandManager.literal("list").executes((ctx) -> { sendCommandKeyFeedback("Muted sounds: " + listOrNone(config.misc.mutedSoundIds)); return 1; }))
            .then(ClientCommandManager.literal("clear").executes((ctx) -> { config.misc.mutedSoundIds.clear(); ConfigManager.save(config); sendCommandKeyFeedback("Cleared muted sounds."); return 1; })));

         root.then(ClientCommandManager.literal("kit")
            .then(ClientCommandManager.literal("share").then(ClientCommandManager.argument("name", StringArgumentType.word()).executes((ctx) -> {
               String name = StringArgumentType.getString(ctx, "name");
               String code = com.turtmod.kit.KitShare.code(name);
               if (code == null) {
                  sendCommandKeyFeedback("No kit named '" + name + "'.");
               } else {
                  class_310.method_1551().field_1774.method_1455(code);
                  sendCommandKeyFeedback("Copied the share code for '" + name + "' (" + code.length() + " chars). Friends use /turtmod kit import <name> <code>.");
               }
               return 1;
            })))
            .then(ClientCommandManager.literal("import").then(ClientCommandManager.argument("name", StringArgumentType.word())
               .then(ClientCommandManager.argument("code", StringArgumentType.greedyString()).executes((ctx) -> {
                  String name = StringArgumentType.getString(ctx, "name");
                  String err = com.turtmod.kit.KitShare.importCode(name, StringArgumentType.getString(ctx, "code"));
                  sendCommandKeyFeedback(err == null ? "Imported kit: " + name : err);
                  return 1;
               }))))
            .then(ClientCommandManager.literal("bind").then(ClientCommandManager.argument("name", StringArgumentType.word())
               .then(ClientCommandManager.argument("key", StringArgumentType.greedyString()).executes((ctx) -> {
                  String name = StringArgumentType.getString(ctx, "name");
                  String key = StringArgumentType.getString(ctx, "key");
                  if (key.equalsIgnoreCase("none")) {
                     com.turtmod.kit.KitShare.bind(name, null);
                     sendCommandKeyFeedback("Kit '" + name + "' has no key now.");
                     return 1;
                  }
                  com.turtmod.config.TurtKeys.Combo c = com.turtmod.kit.KitShare.parse(key);
                  if (c == null || !com.turtmod.kit.KitIO.exists(name)) {
                     sendCommandKeyFeedback(c == null ? "Unknown key '" + key + "' (try k, f6, ctrl+k, alt+shift+1)." : "No kit named '" + name + "'.");
                  } else {
                     com.turtmod.kit.KitShare.bind(name, c);
                     sendCommandKeyFeedback("Kit '" + name + "' now loads on " + key + ".");
                  }
                  return 1;
               }))))
            .then(ClientCommandManager.literal("save").then(ClientCommandManager.argument("name", StringArgumentType.word()).executes((ctx) -> {
               String name = StringArgumentType.getString(ctx, "name");
               if (com.turtmod.kit.KitIO.exists(name)) {
                  sendCommandKeyFeedback("A kit named '" + name + "' already exists.");
               } else {
                  sendCommandKeyFeedback(com.turtmod.kit.KitManager.saveKit(name) ? "Saved kit: " + name : "Failed to save kit.");
               }
               return 1;
            })))
            .then(ClientCommandManager.literal("load").then(ClientCommandManager.argument("name", StringArgumentType.word())
               .suggests((ctx, b) -> class_2172.method_9265(com.turtmod.kit.KitIO.listKits(), b))
               .executes((ctx) -> {
                  String name = StringArgumentType.getString(ctx, "name");
                  String err = com.turtmod.kit.KitManager.loadKit(name);
                  sendCommandKeyFeedback(err == null ? "Equipping kit: " + name : err);
                  return 1;
               })))
            .then(ClientCommandManager.literal("delete").then(ClientCommandManager.argument("name", StringArgumentType.word())
               .suggests((ctx, b) -> class_2172.method_9265(com.turtmod.kit.KitIO.listKits(), b))
               .executes((ctx) -> {
                  String name = StringArgumentType.getString(ctx, "name");
                  try { com.turtmod.kit.KitIO.moveToTrash(name); sendCommandKeyFeedback("Deleted kit: " + name); }
                  catch (Exception e) { sendCommandKeyFeedback("Could not delete kit (file error)."); }
                  return 1;
               })))
            .then(ClientCommandManager.literal("preview").then(ClientCommandManager.argument("name", StringArgumentType.word())
               .suggests((ctx, b) -> class_2172.method_9265(com.turtmod.kit.KitIO.listKits(), b))
               .executes((ctx) -> {
                  String name = StringArgumentType.getString(ctx, "name");
                  if (!com.turtmod.kit.KitIO.exists(name)) {
                     sendCommandKeyFeedback("No kit named '" + name + "'.");
                  } else {
                     class_310 mc = class_310.method_1551();
                     mc.execute(() -> mc.method_1507(com.turtmod.kit.KitPreviewScreen.ofKit(mc.field_1755, name)));
                  }
                  return 1;
               })))
            .then(ClientCommandManager.literal("list").executes((ctx) -> { sendCommandKeyFeedback("Kits: " + listOrNone(com.turtmod.kit.KitIO.listKits())); return 1; })));

         // Death-screen actions, also exposed as clickable chat links in the death message.
         root.then(ClientCommandManager.literal("death")
            .then(ClientCommandManager.literal("copy").executes((ctx) -> { DeathCoordsFeature.copyCoordsAction(); return 1; }))
            .then(ClientCommandManager.literal("tp").executes((ctx) -> { DeathCoordsFeature.respawnAndTpAction(); return 1; }))
            .then(ClientCommandManager.literal("items").executes((ctx) -> { DeathCoordsFeature.viewItemsAction(); return 1; })));

         dispatcher.register(root);
      });
   }

   private static java.util.List<String> registryIds(net.minecraft.class_2378<?> registry) {
      return registry.method_10235().stream().map(net.minecraft.class_2960::toString).sorted().toList();
   }

   private static void addToList(java.util.List<String> list, String id, String label) {
      if (!list.contains(id)) {
         list.add(id);
      }
      ConfigManager.save(config);
      sendCommandKeyFeedback(label + ": " + id);
   }

   private static void removeFromList(java.util.List<String> list, String id, String label) {
      list.remove(id);
      ConfigManager.save(config);
      sendCommandKeyFeedback(label + ": " + id);
   }

   private static String listOrNone(java.util.List<String> list) {
      return list.isEmpty() ? "(none)" : String.join(", ", list);
   }

   private static void sendCommandKeyFeedback(String message) {
      class_310 mc = class_310.method_1551();
      if (mc != null && mc.field_1724 != null) {
         mc.field_1724.method_7353(com.turtmod.ui.TurtChat.message(
            class_2561.method_43470(message).method_27692(net.minecraft.class_124.field_1080)), false);
      }
   }

   /** A screen to open on the next tick (commands run while chat is still closing). */
   private static volatile net.minecraft.class_437 openNextTick;

   private int devPoll;

   // dev: preview clip recording ("rec:NAME:FRAMES:EVERY_TICKS") and a held, slowly orbiting freelook ("orbit:on|off")
   private static String recName;
   private static int recLeft, recEvery, recIdx, recWait;
   private static String recCmd;
   static boolean devFreelook;

   private void devRecTick(class_310 client) {
      if (devFreelook) com.turtmod.visual.FreeLookFeature.devTurn(3f, 18f);
      if (recName == null || --recWait > 0) return;
      recWait = recEvery;
      if (recIdx == 3 && recCmd != null && client.field_1724 != null) {   // the action lands a few frames in
         client.field_1724.field_3944.method_45730(recCmd);
         recCmd = null;
      }
      net.minecraft.class_318.method_22690(client.field_1697, "clip_" + recName + "_" + String.format("%02d", recIdx++) + ".png", client.method_1522(), 1, t -> { });
      if (--recLeft <= 0) recName = null;
   }

   private void onClientTick(class_310 client) {
      if (net.fabricmc.loader.api.FabricLoader.getInstance().isDevelopmentEnvironment()) this.devRecTick(client);
      if (++this.devPoll % 20 == 0 && net.fabricmc.loader.api.FabricLoader.getInstance().isDevelopmentEnvironment()) {
         // dev only: smoke tests write turtmod_devopen.txt ("menu", "menu:MENUS", "search:main menu", "palette")
         java.nio.file.Path f = net.fabricmc.loader.api.FabricLoader.getInstance().getGameDir().resolve("turtmod_devopen.txt");
         if (java.nio.file.Files.exists(f)) {
            try {
               String cmd = java.nio.file.Files.readString(f).trim();
               java.nio.file.Files.delete(f);
               if (cmd.startsWith("cmd:") && client.field_1724 != null) {   // dev: run a chat command
                  client.field_1724.field_3944.method_45730(cmd.substring(4));
               } else if (cmd.startsWith("say:") && client.field_1724 != null) {
                  client.field_1724.field_3944.method_45729(cmd.substring(4));
               } else if (cmd.equals("pano")) {   // dev: take the 360 background now
                  client.method_1507(null);
                  com.turtmod.ui.Panorama360.requestCapture();
               } else if (cmd.equals("leave") && client.field_1687 != null) {
                  com.turtmod.hud.ChatHistoryStore.save(client);
                  client.method_73360(net.minecraft.class_638.field_61021);
               } else if (cmd.equals("horseinv") && client.field_1724 != null && client.field_1724.method_5854() instanceof net.minecraft.class_1496 h) {   // dev: open the ridden horse's inventory
                  client.field_1724.method_3132();
               } else if (cmd.equals("book") && client.field_1724 != null) {   // dev: open a book & quill screen
                  client.method_1507(new net.minecraft.class_473(client.field_1724, new net.minecraft.class_1799(net.minecraft.class_1802.field_8674), net.minecraft.class_1268.field_5808, new net.minecraft.class_9301(java.util.List.of())));
               } else if (cmd.startsWith("glint:") && config != null) {   // dev: glint:old / glint:new (reloads textures)
                  config.visual.glintColorOn = true;
                  config.visual.glintCustomColor = false;
                  config.visual.oldGlint = cmd.endsWith("old");
                  client.method_1521();
               } else if (cmd.startsWith("hl:") && config != null) {   // dev: hl:fill / hl:border / hl:hotbar
                  config.visual.highlighter = true;
                  config.visual.highlighterBorder = cmd.equals("hl:border");
                  config.visual.highlighterHotbar = cmd.equals("hl:hotbar");
               } else if (cmd.startsWith("pet:")) {   // dev: pet:throw / pet:drop / pet:SIT|WAVE|WALK|DIZZY|POKED|HELD|IDLE
                  com.turtmod.ui.pet.TurtPet.INSTANCE.dev(cmd.substring(4));
               } else if (cmd.equals("fan")) {   // dev: Skin Fan screen
                  client.method_1507(new com.turtmod.ui.menu.SkinFanScreen());
               } else if (cmd.startsWith("hidearmor:") && config != null) {   // dev: hidearmor:on/off (all four pieces)
                  boolean on = cmd.endsWith("on");
                  for (int i = 0; i < 4; i++) config.hud.hideArmor[i] = on;
               } else if (cmd.startsWith("onlyme:") && config != null) {   // dev: onlyme:<skin png path> / onlyme:off
                  String path = cmd.substring(7);
                  config.hud.localSkinFile = path.equals("off") ? null : path;
               } else if (cmd.startsWith("motion:") && config != null) {   // dev: motion:reduced / motion:normal
                  config.misc.reducedMotion = cmd.endsWith("reduced");
               } else if (cmd.startsWith("view:")) {   // dev: view:1 first person, view:3 third person back
                  client.field_1690.method_31043(cmd.endsWith("3") ? net.minecraft.class_5498.field_26665 : net.minecraft.class_5498.field_26664);
               } else if (cmd.startsWith("media:") && config != null) {   // dev: media:STYLE (shows the sample card)
                  config.hud.mediaPlayer = true;
                  config.hud.autoHud = false;
                  config.hud.mediaStyle = TurtModConfig.MediaStyle.valueOf(cmd.substring(6).toUpperCase());
                  config.hud.mediaHudX = 20;
                  config.hud.mediaHudY = 40;
               } else if (cmd.equals("respawn") && client.field_1724 != null) {   // dev: respawn after a test death
                  client.field_1724.method_7331();
                  client.method_1507(null);
               } else if (cmd.startsWith("rec:")) {   // dev: rec:NAME:FRAMES:EVERY_TICKS -> screenshots/clip_NAME_NN.png
                  String[] a = cmd.split(":");
                  recName = a[1];
                  recLeft = Integer.parseInt(a[2]);
                  recEvery = Integer.parseInt(a[3]);
                  recIdx = 0;
                  recWait = 1;
                  recCmd = a.length > 4 ? a[4] : null;   // rec:NAME:N:EVERY:chat command run at frame 3
               } else if (cmd.startsWith("tour")) {   // dev: tour / tour:N = Home with the after-setup tour (at step N)
                  com.turtmod.ui.shell.home.HomeScreen.devTour = true;
                  com.turtmod.ui.shell.home.HomeScreen.devTourStart = cmd.length() > 5 ? Integer.parseInt(cmd.substring(5)) : 0;
                  client.method_1507(new com.turtmod.ui.shell.home.HomeScreen());
               } else if (cmd.startsWith("hurtshake:") && config != null) {   // dev: Hurt Cam shake %
                  config.visual.hurtCameraShakePercent = Integer.parseInt(cmd.substring(10));
               } else if (cmd.startsWith("orbit:")) {   // dev: orbit:on / orbit:off = held freelook that turns by itself
                  devFreelook = cmd.endsWith("on");
               } else if (cmd.startsWith("hidegui:")) {   // dev: hidegui:on / off (F1)
                  client.field_1690.field_1842 = cmd.endsWith("on");
               } else if (cmd.startsWith("shot:")) {   // dev: screenshot NAME.png at once (no key round-trip)
                  net.minecraft.class_318.method_22690(client.field_1697, cmd.substring(5).trim() + ".png", client.method_1522(), 1, t -> { });
               } else if (cmd.equals("close")) {   // dev: close whatever screen is open (back to the game)
                  client.method_1507(null);
               } else if (cmd.startsWith("clean:")) {   // dev: clean screenshots (HUD hidden + hitboxes off) for preview art
                  boolean on = cmd.endsWith("on");
                  client.field_1690.field_1842 = on;
                  client.field_1690.field_1837 = !on;   // no auto-pause while the window is unfocused
                  if (config != null) config.hud.customHitboxes = !on && config.hud.customHitboxes;
               } else if (cmd.startsWith("armor:") && config != null) {   // dev: armor:V|H:SIDE[:STYLE] for the 8-combo sweep
                  String[] a = cmd.substring(6).split(":");
                  config.hud.movableArmorHud = true;
                  config.hud.autoHud = false;
                  config.hud.armorHudVertical = a[0].equalsIgnoreCase("V");
                  config.hud.armorHudSide = TurtModConfig.ArmorHudSide.valueOf(a[1].toUpperCase());
                  if (a.length > 2) {
                     config.hud.armorHudStyle = TurtModConfig.ArmorHudStyle.valueOf(a[2].toUpperCase());
                     config.hud.armorHudHotbarStyle = config.hud.armorHudStyle == TurtModConfig.ArmorHudStyle.HOTBAR;
                  }
                  boolean corner = a.length > 3 && a[3].equals("corner");   // armor:H:SIDE:STYLE:corner = bottom-right
                  if (corner) {   // test shots: only the armor HUD on screen, no screenshot card
                     config.hud.screenshotPreview = false;
                     try {
                        var m = com.turtmod.hud.HudEditorFeature.class.getDeclaredMethod("setEnabled", com.turtmod.hud.HudEditorFeature.Anchor.class, boolean.class, TurtModConfig.class);
                        m.setAccessible(true);
                        for (var an : com.turtmod.hud.HudEditorFeature.Anchor.ALL) if (an != com.turtmod.hud.HudEditorFeature.Anchor.ARMOR) m.invoke(null, an, false, config);
                     } catch (ReflectiveOperationException ignored) { }
                  }
                  config.hud.armorHudX = corner ? 9999 : 150;
                  config.hud.armorHudY = corner ? 9999 : 60;
               } else if (cmd.startsWith("potion:") && config != null) {   // dev: potion:STYLE[:H]
                  String[] a = cmd.substring(7).split(":");
                  config.hud.movablePotionHud = true;
                  config.hud.autoHud = false;
                  config.hud.potionHudStyle = TurtModConfig.PotionHudStyle.valueOf(a[0].toUpperCase());
                  config.hud.potionHudHorizontal = a.length > 1 && a[1].equalsIgnoreCase("H");
               } else if (cmd.equals("pingstate")) {   // dev: ping pool state
                  TurtLogger.info("DEVPING " + com.turtmod.utils.ServerPing.poolState());
               } else if (cmd.startsWith("fb:")) {   // dev: Fullbright on/off without closing the menu
                  TurtModConfig fc = getConfig();
                  if (fc != null) fc.visual.fullbright.enabled = cmd.endsWith("on");
               } else if (cmd.startsWith("perfdump")) {   // dev: perfdump[:LABEL] -> run/turtmod_perf.txt (appended)
                  com.turtmod.utils.Guard.dump(cmd.length() > 9 ? cmd.substring(9) : "dump", client.method_47599());
               } else if (cmd.startsWith("fps:")) {   // dev: log the current FPS
                  TurtLogger.info("DEVFPS " + cmd.substring(4) + " " + client.method_47599());
               } else if (cmd.startsWith("gui:")) {   // dev: GUI scale (0 = Auto)
                  client.field_1690.method_42474().method_41748(Integer.parseInt(cmd.substring(4)));
                  client.method_15993();
               } else if (cmd.startsWith("win:")) {   // dev: window size WxH
                  String[] wh = cmd.substring(4).split("x");
                  org.lwjgl.glfw.GLFW.glfwSetWindowSize(client.method_22683().method_4490(), Integer.parseInt(wh[0]), Integer.parseInt(wh[1]));
               } else if (cmd.startsWith("join:")) {   // dev: join a server by address
                  com.turtmod.utils.UtilityTweaks.connect(client, new net.minecraft.class_442(), cmd.substring(5), "Minecraft Server");
               } else if (cmd.startsWith("world:")) {   // dev: join a singleplayer world by folder
                  client.method_41735().method_57784(cmd.substring(6), () -> client.method_1507(new net.minecraft.class_442()));
               } else if (cmd.startsWith("cmd:") && client.method_1562() != null) {   // dev: run a chat command (test world setup)
                  client.method_1562().method_45730(cmd.substring(4).trim());
               } else if (cmd.startsWith("change:") && client.field_1755 instanceof com.turtmod.ui.menu.TurtMenuScreen ms) {
                  ms.devChange(cmd.substring(7).trim());   // dev: change one setting on the open page (live preview test)
               } else {
                  client.method_1507(com.turtmod.ui.menu.TurtMenuScreen.devScreen(client.field_1755, cmd));
               }
            } catch (Exception e) {
               TurtLogger.error("devopen: " + e);
            }
         }
      }
      if (openNextTick != null && client.field_1755 == null) {
         net.minecraft.class_437 s = openNextTick;
         openNextTick = null;
         client.method_1507(s);
      }
      com.turtmod.utils.Hot.refresh();
      safeRender("serverWatch.tick", () -> com.turtmod.utils.ServerWatch.tick(client));
      safeRender("reconnect.tick", () -> com.turtmod.utils.UtilityTweaks.tick(client));
      safeRender("worldThumbs.tick", () -> com.turtmod.utils.WorldThumbs.tick(client));
      safeRender("sprintFix.tick", () -> com.turtmod.hud.SprintFix.tick(client, config));
      safeRender("mediaPlayer.tick", () -> com.turtmod.hud.MediaPlayerHud.tick(client, config));
      safeRender("lyrics.tick", () -> com.turtmod.media.LyricsManager.tick(config));
      safeRender("combatInfo.tick", () -> com.turtmod.hud.CombatInfo.tick(client, config));
      safeRender("keys.media", () -> {
         boolean media = com.turtmod.hud.MediaPlayerHud.enabled(config);
         while (mediaToggleKey.method_1436()) if (media && com.turtmod.config.TurtKeys.accept(mediaToggleKey)) com.turtmod.media.MediaHelper.togglePlayPause();
         while (scoreMeKey.method_1436()) if (com.turtmod.config.TurtKeys.accept(scoreMeKey)) { com.turtmod.combat.PvpTracker.scoreMe++; com.turtmod.hud.ModuleToastFeature.notifyKey("Score " + com.turtmod.combat.PvpTracker.scoreMe + " - " + com.turtmod.combat.PvpTracker.scoreThem, true); }
         while (scoreThemKey.method_1436()) if (com.turtmod.config.TurtKeys.accept(scoreThemKey)) { com.turtmod.combat.PvpTracker.scoreThem++; com.turtmod.hud.ModuleToastFeature.notifyKey("Score " + com.turtmod.combat.PvpTracker.scoreMe + " - " + com.turtmod.combat.PvpTracker.scoreThem, false); }
         while (shareCoordsKey.method_1436()) if (com.turtmod.config.TurtKeys.accept(shareCoordsKey)) com.turtmod.hud.CoordinatesHudFeature.shareCoords(client);
         while (calcKey.method_1436()) if (com.turtmod.config.TurtKeys.accept(calcKey) && config != null && config.misc.calculator && class_310.method_1551().field_1755 == null) class_310.method_1551().method_1507(new net.minecraft.class_408("/calc ", false));
         while (hurtCamToggleKey.method_1436()) if (com.turtmod.config.TurtKeys.accept(hurtCamToggleKey)) com.turtmod.visual.HurtCamKeys.toggle();
         while (hurtCamUpKey.method_1436()) if (com.turtmod.config.TurtKeys.accept(hurtCamUpKey)) com.turtmod.visual.HurtCamKeys.step(10);
         while (fbUpKey.method_1436()) if (com.turtmod.config.TurtKeys.accept(fbUpKey)) com.turtmod.visual.HurtCamKeys.fullbrightStep(100);
         while (fbDownKey.method_1436()) if (com.turtmod.config.TurtKeys.accept(fbDownKey)) com.turtmod.visual.HurtCamKeys.fullbrightStep(-100);
         while (hurtCamDownKey.method_1436()) if (com.turtmod.config.TurtKeys.accept(hurtCamDownKey)) com.turtmod.visual.HurtCamKeys.step(-10);
         while (skinFanKey.method_1436()) if (com.turtmod.config.TurtKeys.accept(skinFanKey) && class_310.method_1551().field_1755 == null) class_310.method_1551().method_1507(new com.turtmod.ui.menu.SkinFanScreen());
         while (scoreResetKey.method_1436()) if (com.turtmod.config.TurtKeys.accept(scoreResetKey)) { com.turtmod.combat.PvpTracker.scoreMe = com.turtmod.combat.PvpTracker.scoreThem = 0; com.turtmod.hud.ModuleToastFeature.notifyKey("Score reset", true); }
         // lyrics timing nudge: +-100 ms per press for this song, shown in a popup
         while (lyricsEarlierKey.method_1436()) if (com.turtmod.config.TurtKeys.accept(lyricsEarlierKey)) {
            com.turtmod.media.LyricsManager.setOffset(com.turtmod.media.LyricsManager.offset() - 100);
            com.turtmod.hud.ModuleToastFeature.notifyKey("Lyrics " + (com.turtmod.media.LyricsManager.offset() >= 0 ? "+" : "") + com.turtmod.media.LyricsManager.offset() + " ms", true);
         }
         while (lyricsLaterKey.method_1436()) if (com.turtmod.config.TurtKeys.accept(lyricsLaterKey)) {
            com.turtmod.media.LyricsManager.setOffset(com.turtmod.media.LyricsManager.offset() + 100);
            com.turtmod.hud.ModuleToastFeature.notifyKey("Lyrics " + (com.turtmod.media.LyricsManager.offset() >= 0 ? "+" : "") + com.turtmod.media.LyricsManager.offset() + " ms", true);
         }
         while (mediaNextKey.method_1436()) if (media && com.turtmod.config.TurtKeys.accept(mediaNextKey)) com.turtmod.media.MediaHelper.next();
         while (mediaPrevKey.method_1436()) if (media && com.turtmod.config.TurtKeys.accept(mediaPrevKey)) com.turtmod.media.MediaHelper.previous();
         while (scoreboardKey.method_1436()) {   // show / hide the scoreboard
            if (com.turtmod.config.TurtKeys.accept(scoreboardKey)) {
               config.visual.scoreboardTweaksEnabled = true;
               config.visual.hideScoreboard = !config.visual.hideScoreboard;
               com.turtmod.config.ConfigManager.save(config);
            }
         }
         while (slotLockKey.method_1436()) {   // in game: lock / unlock the slot you're holding
            if (client.field_1724 != null && com.turtmod.visual.SlotLock.active() != null && com.turtmod.config.TurtKeys.accept(slotLockKey))
               com.turtmod.visual.SlotLock.toggleLock(client.field_1724.method_31548().method_67532());
         }
      });
      while(openConfigKey.method_1436()) {
         if (!com.turtmod.config.TurtKeys.accept(openConfigKey)) continue;
         if (client.field_1755 == null) {
            client.method_1507(new com.turtmod.ui.menu.TurtMenuScreen((class_437)null));
         }
      }
      while(quickSearchKey.method_1436()) {
         if (!com.turtmod.config.TurtKeys.accept(quickSearchKey)) continue;
         if (client.field_1755 == null) client.method_1507(new com.turtmod.ui.menu.QuickSearchScreen());
      }
      for (int i = 0; i < profileKeys.length; i++) {
         while (profileKeys[i].method_1436()) {
            if (com.turtmod.config.TurtKeys.accept(profileKeys[i])) com.turtmod.config.ProfileManager.loadWithToast(i + 1);
         }
      }

      while(openHealthConfigKey.method_1436()) {
         if (!com.turtmod.config.TurtKeys.accept(openHealthConfigKey)) continue;
         if (client.field_1755 == null) {
            client.method_1507(TurtModConfigScreenFactory.createForModule((class_437)null, TurtModConfigScreenFactory.ModuleKind.HEALTH_INDICATOR));
         }
      }

      while(toggleHealthIndicatorKey.method_1436()) {
         if (!com.turtmod.config.TurtKeys.accept(toggleHealthIndicatorKey)) continue;
         config.combat.playerHealthIndicator = !config.combat.playerHealthIndicator;
         ConfigManager.save(config);
         com.turtmod.hud.ModuleToastFeature.notifyKey("Health Indicator", config.combat.playerHealthIndicator);
      }

      while(healthOffsetUpKey.method_1436()) {
         if (!com.turtmod.config.TurtKeys.accept(healthOffsetUpKey)) continue;
         config.combat.playerHealthIndicatorYOffset += 0.1F;
         ConfigManager.save(config);
      }

      while(healthOffsetDownKey.method_1436()) {
         if (!com.turtmod.config.TurtKeys.accept(healthOffsetDownKey)) continue;
         config.combat.playerHealthIndicatorYOffset -= 0.1F;
         ConfigManager.save(config);
      }

      while(resetHealthOffsetKey.method_1436()) {
         if (!com.turtmod.config.TurtKeys.accept(resetHealthOffsetKey)) continue;
         config.combat.playerHealthIndicatorYOffset = ConfigManager.bundledDefaultsShared().combat.playerHealthIndicatorYOffset;
         ConfigManager.save(config);
      }

      safeRender("armorAlert.tick", () -> com.turtmod.hud.ArmorAlert.tick(client, config));
      safeRender("extraHud.tick", () -> com.turtmod.hud.ExtraHud.tick(client, config));
      safeRender("autoHud.tick", () -> com.turtmod.hud.AutoHud.tick(client, config));
      safeRender("damageNumbers.tick", () -> com.turtmod.visual.DamageNumbers.tick(client));
      com.turtmod.utils.UploadQueue.tick();
      com.turtmod.utils.WarmUp.tick(client);
      com.turtmod.utils.DetailBudget.tick(client);
      safeRender("pvpTracker.tick", () -> com.turtmod.combat.PvpTracker.tick(client));
      safeRender("totemPops.tick", () -> com.turtmod.combat.TotemPopCounter.tick(client));
      while (resetPopsKey != null && resetPopsKey.method_1436()) {
         if (!config.misc.enabled || !config.combat.totemPopCounter || !com.turtmod.config.TurtKeys.accept(resetPopsKey)) continue;
         com.turtmod.combat.TotemPopCounter.reset();
         if (config.hud.moduleToasts) com.turtmod.hud.ModuleToastFeature.notify("Pop counter reset", true);
         else if (client.field_1724 != null) client.field_1724.method_7353(net.minecraft.class_2561.method_43470("Pop counter reset"), true);
      }

      for (int i = 0; i < commandKeyBinds.length; i++) {
         while (commandKeyBinds[i] != null && commandKeyBinds[i].method_1436()) {
            if (!com.turtmod.config.TurtKeys.accept(commandKeyBinds[i])) continue;
            CommandKeysFeature.trigger(client, config, i);
         }
      }
      safeRender("moduleKeys.tick", () -> com.turtmod.config.TurtKeys.tick(client));
      safeRender("commandKeys.tick", () -> CommandKeysFeature.tick(client, config));

      // Per-feature ticks isolated so one feature's exception can't break the whole tick loop.
      safeRender("fullbright.tick", () -> FullbrightFeature.tick(client, config));
      safeRender("zoom.tick", () -> ZoomFeature.tick(client, config));
      safeRender("reach.tick", () -> ReachDisplayFeature.tick(client, config));
      safeRender("bowBoost.tick", () -> com.turtmod.hud.BowBoostTrainer.tick(client, config));
      safeRender("cpsTracker.tick", () -> CPSTracker.tick());
      safeRender("keystrokes.tick", () -> KeystrokesFeature.tick(client, config));
      safeRender("cps.tick", () -> CpsCounterFeature.tick(client, config));
      safeRender("deathCoords.tick", () -> DeathCoordsFeature.tick(client, config));
      safeRender("kit.tick", () -> com.turtmod.kit.KitManager.tick());
      safeRender("kit.keys", () -> com.turtmod.kit.KitShare.tick(client));
      safeRender("hudtweaks.tick", () -> com.turtmod.hud.HudTweaks.tick(client));
      safeRender("lowhealth.tick", () -> com.turtmod.visual.LowHealthWarning.tick(client));
      safeRender("shield.tick", () -> ShieldTracker.tick());
      safeRender("discord.tick", () -> TurtDiscordRpcService.tick(client, config));
      safeRender("freelook.tick", () -> this.updateFreelook(client));
      safeRender("crosshair.tick", com.turtmod.visual.PixelCrosshair::tick);
      safeRender("worldColors.tick", () -> com.turtmod.visual.WorldColors.tick(client));
      safeRender("hitColor.tick", () -> com.turtmod.visual.HitColorSync.tick(config));
   }

   // HUD draws: each feature is a Runnable built ONCE (no 30 capturing lambdas per frame). They read the frame's
   // context from HUD_CTX, set just before the list runs. Guard handles are looked up once too.
   private static class_332 HUD_CTX;
   private static final java.util.List<com.turtmod.utils.Guard.Stat> HUD_STATS = new java.util.ArrayList<>();
   private static final java.util.List<Runnable> HUD_RUNS = new java.util.ArrayList<>();

   private static void hud(String name, Runnable r) {
      HUD_STATS.add(com.turtmod.utils.Guard.handle(name));
      HUD_RUNS.add(r);
   }

   private static void buildHudList() {
      final class_310 client = class_310.method_1551();
      hud("health", () -> HealthNumberFeature.render(HUD_CTX, client, config));
      hud("fpsPing", () -> FpsPingOverlayFeature.render(HUD_CTX, client, config));
      hud("pingHud", () -> FpsPingOverlayFeature.renderPing(HUD_CTX, client, config));
      hud("panels", () -> HudPanelsFeature.render(HUD_CTX, client, config));
      hud("reach", () -> ReachDisplayFeature.render(HUD_CTX, client, config));
      hud("bowBoost", () -> com.turtmod.hud.BowBoostTrainer.render(HUD_CTX, client, config));
      hud("mediaPlayer", () -> com.turtmod.hud.MediaPlayerHud.render(HUD_CTX, client, config));
      hud("lyrics", () -> com.turtmod.hud.LyricsBar.render(HUD_CTX, client, config));
      hud("combatInfo", () -> com.turtmod.hud.CombatInfo.render(HUD_CTX, client, config));
      hud("cooldowns", () -> com.turtmod.hud.CooldownsHud.render(HUD_CTX, client, config));
      hud("sprint", () -> ToggleSprintFeature.render(HUD_CTX, client, config));
      hud("keystrokes", () -> KeystrokesFeature.render(HUD_CTX, client, config));
      hud("cps", () -> CpsCounterFeature.render(HUD_CTX, client, config));
      hud("inventory", () -> InventoryHudFeature.render(HUD_CTX, client, config));
      hud("elytra", () -> ElytraPitchFeature.render(HUD_CTX, client, config));
      hud("coords", () -> com.turtmod.hud.CoordinatesHudFeature.render(HUD_CTX, client, config));
      hud("itemCounter", () -> com.turtmod.hud.ItemCounterFeature.render(HUD_CTX, client, config));
      hud("potionCounter", () -> com.turtmod.hud.PotionCounterFeature.render(HUD_CTX, client, config));
      hud("totemHud", () -> com.turtmod.hud.TotemHudFeature.render(HUD_CTX, client, config));
      hud("titleSamples", () -> com.turtmod.visual.TitleTweaks.renderEditorSamples(HUD_CTX, client, config));
      hud("saturation", () -> com.turtmod.hud.SaturationFeature.render(HUD_CTX, client, config));
      hud("totem warnings", () -> com.turtmod.combat.TotemPopCounter.renderHud(HUD_CTX, client));
      hud("target pops", () -> com.turtmod.combat.TotemPopCounter.renderTarget(HUD_CTX, client));
      hud("low health", () -> com.turtmod.visual.LowHealthWarning.render(HUD_CTX, client));
      hud("death compass", () -> DeathCoordsFeature.renderCompass(HUD_CTX, client, config));
      hud("fire warning", () -> com.turtmod.visual.FireWarning.render(HUD_CTX, client, config));
      hud("zoom scope", () -> {
            if (config.misc.enabled && config.visual.zoomSpyglassOverlay && com.turtmod.visual.ZoomFeature.isZooming()) com.turtmod.visual.ZoomFeature.drawScope(HUD_CTX);
         });
      hud("screenshotPreview", () -> com.turtmod.chat.ScreenshotPreview.render(HUD_CTX, client, config));
      hud("moduleToasts", () -> com.turtmod.hud.ModuleToastFeature.render(HUD_CTX, client, config));
      hud("extraHud", () -> com.turtmod.hud.ExtraHud.render(HUD_CTX, client, config));
   }

   private void onHudRender(class_332 context, class_9779 tickCounter) {
      class_310 client = class_310.method_1551();
      // Defensive: never let a single TurtMod HUD feature's exception take down the whole game.
      // Each render runs in isolation so one failure can't skip the rest or crash the render thread.
      // HUDs stay on-screen NON-destructively: each feature clamps its own DISPLAY position each frame.
      if (client.field_1724 != null && !client.field_1690.field_1842) {
         if (HUD_RUNS.isEmpty()) buildHudList();
         HUD_CTX = context;
         try {
            for (int i = 0, n = HUD_RUNS.size(); i < n; i++) com.turtmod.utils.Guard.run(HUD_STATS.get(i), HUD_RUNS.get(i));
         } finally {
            HUD_CTX = null;
         }
      }
   }

   // Every feature runs through Guard: errors are isolated and logged once, a feature that keeps failing is
   // paused (with a toast) instead of spamming, and each feature's cost is measured for the Performance page.
   private static void safeRenderStatic(String name, Runnable r) {
      com.turtmod.utils.Guard.run(name, r);
   }

   private void safeRender(String name, Runnable r) {
      com.turtmod.utils.Guard.run(name, r);
   }

   private static boolean freelookToggled = false;

   private void updateFreelook(class_310 client) {
      if (client.field_1690 != null && config != null) {
         boolean held;
         if (config.visual.freelookToggleMode) {
            while (freelookKey.method_1436()) {
               if (com.turtmod.config.TurtKeys.accept(freelookKey)) freelookToggled = !freelookToggled;
            }
            held = freelookToggled;
         } else {
            freelookToggled = false;
            held = client.field_1755 == null && com.turtmod.config.TurtKeys.held(freelookKey);
         }
         if (devFreelook) held = true;
         if (!config.misc.enabled || !config.visual.freelookEnabled) {
            freelookToggled = false;   // turning the module off also ends a toggled freelook
         }
         boolean shouldFreelook = config.misc.enabled && config.visual.freelookEnabled && held;
         FreeLookFeature.updateActive(client, config, shouldFreelook);
      }
   }
}
