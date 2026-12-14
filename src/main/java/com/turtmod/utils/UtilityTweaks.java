package com.turtmod.utils;

import com.turtmod.TurtModClient;
import com.turtmod.config.TurtModConfig;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.class_2561;
import net.minecraft.class_310;
import net.minecraft.class_412;
import net.minecraft.class_419;
import net.minecraft.class_4185;
import net.minecraft.class_437;
import net.minecraft.class_639;
import net.minecraft.class_642;

/**
 * Utility (round 9, Phase 9): a Reconnect button (with optional auto-reconnect countdown) on the disconnect screen,
 * a "Last server" button on the title screen, and frame caps for when the game is in the background or in menus.
 */
public final class UtilityTweaks {
   private static class_642 lastServer;
   private static long autoAt = -1;
   /** Auto reconnect tries in a row (reset once a join sticks) and the "command after reconnect" timer. */
   private static int autoTries = 0;
   private static boolean reconnecting = false;
   private static long commandAt = -1;

   private UtilityTweaks() {
   }

   private static TurtModConfig cfg() {
      TurtModConfig c = TurtModClient.getConfig();
      return c != null && c.misc.enabled ? c : null;
   }

   /** Remember the server you joined (for Reconnect / Last server). Call on join. */
   private static boolean wasFocused = true;

   /** The config when TurtMod is on, else null (for mixins: they can't call helpers inside the mixin package). */
   public static com.turtmod.config.TurtModConfig activeConfig() {
      com.turtmod.config.TurtModConfig c = com.turtmod.TurtModClient.getConfig();
      return c != null && c.misc.enabled ? c : null;
   }

   /** Volume multiplier while tabbed out ("Volume When Tabbed Out %"). */
   public static float unfocusedFactor() {
      com.turtmod.config.TurtModConfig c = com.turtmod.TurtModClient.getConfig();
      if (c == null || !c.misc.enabled || c.misc.unfocusedVolumePercent >= 100 || wasFocused) return 1f;
      return Math.max(0, c.misc.unfocusedVolumePercent) / 100f;
   }

   /** Called every tick: on a focus change, re-apply volumes to playing sounds. */
   private static void focusTick(class_310 mc) {
      boolean f = mc.method_1569();
      if (f != wasFocused) {
         wasFocused = f;
         com.turtmod.config.TurtModConfig c = com.turtmod.TurtModClient.getConfig();
         if (c != null && c.misc.unfocusedVolumePercent < 100) mc.method_1483().method_76569(net.minecraft.class_3419.field_15250);
      }
   }

   public static void onJoin(class_310 mc) {
      com.turtmod.config.TurtModConfig jc = com.turtmod.TurtModClient.getConfig();
      if (jc != null && jc.misc.enabled && jc.hud.chatRejoinDivider && mc.field_1705 != null) {
         mc.field_1705.method_1743().method_1812(net.minecraft.class_2561.method_43470("────── joined " + java.time.LocalTime.now().format(java.time.format.DateTimeFormatter.ofPattern("HH:mm")) + " ──────").method_27692(net.minecraft.class_124.field_1063));
      }
      try {   // Home's Recent list: singleplayer worlds by folder name
         if (mc.method_1542() && mc.method_1576() != null) {
            net.minecraft.server.MinecraftServer srv = mc.method_1576();
            java.nio.file.Path dir = srv.method_27050(net.minecraft.class_5218.field_24188).normalize().getFileName();
            if (dir != null) {
               PlayData.recordWorld(dir.toString(), srv.method_27728().method_150());
               PlayData.sessionStart("world:" + dir);
               WorldThumbs.onJoin();
            }
         }
      } catch (RuntimeException e) {
         TurtLogger.error("Could not remember the world for Home: " + e);
      }
      com.turtmod.ui.JoinScreenArt.onPlayStart();
      if (mc.method_1542()) com.turtmod.utils.ServerPacks.beforeConnect(null);   // singleplayer: drop a server's kept packs   // round 12: saving / disconnected screens know where you were
      class_642 info = mc.method_1558();
      if (info != null && info.field_3761 != null && !info.field_3761.isBlank()) {
         TurtModConfig rc = cfg();
         if (reconnecting && rc != null && rc.misc.reconnectCommand != null && !rc.misc.reconnectCommand.isBlank()) {
            commandAt = System.currentTimeMillis() + 1500;   // give the server a moment (login plugins, lobbies)
         }
         reconnecting = false;
         if (!mc.method_1542()) WorldThumbs.onJoin();   // server pictures use the same capture timing
         lastServer = info;
         TurtModConfig c = cfg();
         if (c != null) {
            String name = info.field_3752 != null && !info.field_3752.isBlank() ? info.field_3752 : info.field_3761;
            c.misc.lastServerAddress = info.field_3761;
            c.misc.lastServerName = name;
            if (c.misc.recentServers == null) c.misc.recentServers = new java.util.ArrayList<>();
            c.misc.recentServers.removeIf(r -> r == null || info.field_3761.equalsIgnoreCase(r.address));
            c.misc.recentServers.add(0, new TurtModConfig.RecentServer(name, info.field_3761, System.currentTimeMillis()));
            PlayData.recordServer(name, info.field_3761);
            PlayData.sessionStart(info.field_3761);
            while (c.misc.recentServers.size() > 5) c.misc.recentServers.remove(c.misc.recentServers.size() - 1);
            com.turtmod.config.ConfigManager.save(c);
         }
      }
   }

   public static void connect(class_310 mc, class_437 parent, String address, String name) {
      class_642 info = lastServer != null && address.equals(lastServer.field_3761) ? lastServer
         : new class_642(name, address, class_642.class_8678.field_45611);
      class_412.method_36877(parent, mc, class_639.method_2950(address), info, false, null);
   }

   /** Adds the buttons (call from ScreenEvents.AFTER_INIT). */
   public static void afterInit(class_310 mc, class_437 screen, int w, int h) {
      TurtModConfig c = cfg();
      if (c == null) return;
      if (screen instanceof class_419 && c.misc.reconnectButton && lastServer != null) {
         String addr = lastServer.field_3761;
         class_4185 btn = class_4185.method_46430(class_2561.method_43470("Reconnect"), b -> {
            autoAt = -1;
            reconnecting = true;
            connect(mc, new net.minecraft.class_500(new net.minecraft.class_442()), addr, lastServer.field_3752);
         }).method_46434(w / 2 - 100, h - 30, 200, 20).method_46431();
         Screens.getButtons(screen).add(com.turtmod.ui.ForeignButtons.ours(btn));
         int secs = Math.max(0, c.misc.autoReconnectSeconds);
         // "Wait Longer Each Try": 1x, 3x, 10x, 20x the delay (e.g. 3 s, 9 s, 30 s, 60 s), capped at 5 minutes
         if (secs > 0 && c.misc.autoReconnectBackoff) {
            int[] mult = {1, 3, 10, 20};
            secs = Math.min(300, secs * mult[Math.min(autoTries, mult.length - 1)]);
         }
         autoAt = secs > 0 ? System.currentTimeMillis() + secs * 1000L : -1;
         if (secs > 0) {
            ScreenEvents.afterRender(screen).register((s, ctx, mx, my, d) -> {
               if (autoAt < 0) return;
               long left = autoAt - System.currentTimeMillis();
               btn.method_25355(class_2561.method_43470("Reconnect (" + Math.max(0, (left + 999) / 1000) + ")"));
               if (left <= 0) {
                  autoAt = -1;
                  autoTries++;
                  reconnecting = true;
                  connect(mc, new net.minecraft.class_500(new net.minecraft.class_442()), addr, lastServer.field_3752);
               }
            });
         }
      }
      if (screen instanceof net.minecraft.class_442 && c.misc.lastServerButton) {
         // Quick join (idea from PolyPlus Quickplay; own code): your last 5 servers as buttons, top right
         java.util.List<TurtModConfig.RecentServer> list = new java.util.ArrayList<>();
         if (c.misc.recentServers != null) for (TurtModConfig.RecentServer r : c.misc.recentServers) if (r != null && r.address != null && !r.address.isBlank()) list.add(r);
         if (list.isEmpty() && c.misc.lastServerAddress != null && !c.misc.lastServerAddress.isBlank()) {
            list.add(new TurtModConfig.RecentServer(c.misc.lastServerName, c.misc.lastServerAddress, 0));
         }
         if (list.isEmpty()) return;
         // Below the "TurtMod Home" button when it's there (top right after "Classic menu"): they used to overlap.
         boolean homeBtn = c.misc.turtTitleScreen && com.turtmod.ui.shell.home.HomeScreen.classicSession;
         int top = homeBtn ? 28 : 4;
         int bw = 150, bh = 18, bx = w - bw - 6, by = top + 14;
         for (int i = 0; i < list.size() && i < 5; i++) {
            TurtModConfig.RecentServer r = list.get(i);
            String nm = r.name == null || r.name.isBlank() ? r.address : r.name;
            String ago = ago(r.time);
            String label = com.turtmod.ui.menu.Paint.fit(mc.field_1772, "\u25b6 " + nm, bw - 14 - (ago.isEmpty() ? 0 : mc.field_1772.method_1727(ago) + 6), 1f) + (ago.isEmpty() ? "" : "  \u00a77" + ago);
            Screens.getButtons(screen).add(com.turtmod.ui.ForeignButtons.ours(class_4185.method_46430(class_2561.method_43470(label), b -> connect(mc, screen, r.address, nm))
               .method_46436(net.minecraft.class_7919.method_47407(class_2561.method_43470(r.address)))
               .method_46434(bx, by + i * (bh + 2), bw, bh).method_46431()));
         }
         ScreenEvents.afterRender(screen).register((s, ctx, mx, my, d) ->
            ctx.method_51433(mc.field_1772, "Last servers", bx + 2, top + 3, 0xFFB8C0CC, true));
      }
   }

   /** Every client tick: sends "Command After Reconnect"; a join that lasts 30 s resets the try counter. */
   public static void tick(class_310 mc) {
      focusTick(mc);
      if (commandAt > 0 && System.currentTimeMillis() >= commandAt) {
         commandAt = -1;
         TurtModConfig c = cfg();
         if (c != null && mc.field_1724 != null && mc.method_1562() != null && c.misc.reconnectCommand != null) {
            String cmd = c.misc.reconnectCommand.trim();
            if (cmd.startsWith("/")) mc.method_1562().method_45730(cmd.substring(1));
            else if (!cmd.isEmpty()) mc.method_1562().method_45729(cmd);
         }
      }
      if (autoTries > 0 && mc.field_1724 != null && mc.field_1724.field_6012 > 600) autoTries = 0;
   }

   /** "5m", "3h", "2d" since a join time (empty when unknown). */
   private static String ago(long t) {
      if (t <= 0) return "";
      long m = Math.max(0, (System.currentTimeMillis() - t) / 60000L);
      return m < 1 ? "now" : m < 60 ? m + "m" : m < 1440 ? (m / 60) + "h" : (m / 1440) + "d";
   }

   /** Frame cap with "Background FPS" / "Menu FPS" applied (class_9919.method_61937 return). */
   public static int fpsCap(int vanilla) {
      TurtModConfig c = cfg();
      class_310 mc = class_310.method_1551();
      if (c == null || mc == null) return vanilla;
      int cap = vanilla;
      if (c.misc.backgroundFps > 0 && !mc.method_1569()) cap = Math.min(cap, c.misc.backgroundFps);
      if (c.misc.menuFps > 0 && mc.field_1687 == null && mc.field_1755 != null) cap = Math.min(cap, c.misc.menuFps);
      return cap;
   }
}
