package com.turtmod.ui.shell;

import com.turtmod.config.ProfileManager;
import com.turtmod.ui.menu.MenuModules;
import com.turtmod.ui.menu.MenuSearch;
import com.turtmod.ui.menu.TurtMenuScreen;
import com.turtmod.utils.PlayData;
import java.util.List;
import net.minecraft.class_310;
import net.minecraft.class_437;
import net.minecraft.class_642;

/**
 * The shared Ctrl+K sources (round 11, 5c): places, servers, worlds, profiles, module on/off, actions, and the
 * TurtMod menu's modules + settings. Every palette (Home, Play, Worlds, the TurtMod menu, "\" in game) uses them,
 * so the same words find the same things everywhere.
 */
public final class ShellCommands {
   private ShellCommands() {
   }

   private static float score(String label, String keywords, String q) {
      MenuSearch.Result r = MenuSearch.score(new MenuSearch.Entry(label, label, keywords, List.of()), q);
      return r == null ? Float.NaN : r.score();
   }

   /** All shared sources, run against {@code screen} (the screen a command returns to). */
   public static void addAll(List<ShellPalette.Source> out, class_437 screen, boolean settings) {
      class_310 mc = class_310.method_1551();
      // servers (saved list) and worlds you played: only while searching
      out.add((q, list) -> {
         if (q.isEmpty()) return;
         try {
            net.minecraft.class_641 servers = new net.minecraft.class_641(mc);
            servers.method_2981();
            for (int i = 0; i < servers.method_2984(); i++) {
               class_642 s = servers.method_2982(i);
               String name = com.turtmod.utils.ServerNames.display(s.field_3752, s.field_3761);
               float sc = score(name, "join server " + s.field_3761, q);
               if (Float.isNaN(sc)) continue;
               list.add(new ShellPalette.Item("Servers", "Join " + name, s.field_3761, ShellIcons.GLOBE, sc,
                  () -> com.turtmod.utils.UtilityTweaks.connect(mc, screen, s.field_3761, name)));
            }
         } catch (Exception ignored) {
         }
         if (mc.field_1687 != null) return;   // worlds only from the menus
         for (PlayData.Recent r : PlayData.recent()) {
            if (!r.isWorld()) continue;
            float sc = score(r.title(), "play world singleplayer " + r.id, q);
            if (Float.isNaN(sc)) continue;
            list.add(new ShellPalette.Item("Worlds", "Play " + r.title(), "Singleplayer", ShellIcons.CUBE, sc,
               () -> mc.method_41735().method_57784(r.id, () -> mc.method_1507(screen))));
         }
      });
      // profiles
      out.add((q, list) -> {
         if (q.isEmpty()) return;
         ProfileManager.Profile act = ProfileManager.active();
         for (ProfileManager.Profile p : ProfileManager.list()) {
            if (act != null && act.id.equals(p.id)) continue;
            float sc = score("Switch to " + p.name, "profile switch load " + p.name, q);
            if (Float.isNaN(sc)) continue;
            list.add(new ShellPalette.Item("Profiles", "Switch to " + p.name, "Profile", ShellIcons.USER, sc, () -> {
               boolean ok = ProfileManager.switchTo(p.id);
               ShellToasts.push(ok ? "Switched to " + p.name : "Could not load " + p.name, ok ? 0 : TurtMenuScreen.DANGER);
               com.turtmod.hud.ModuleToastFeature.notify(p.name, ok);
            }));
         }
      });
      // module on / off
      out.add((q, list) -> {
         if (q.isEmpty()) return;
         for (MenuModules.Module m : MenuModules.all()) {
            if (!m.hasSwitch() || m.general()) continue;
            boolean on = m.isOn();
            String label = (on ? "Turn off " : "Turn on ") + m.title();
            float sc = score(label, "toggle switch enable disable " + m.title(), q);
            if (Float.isNaN(sc)) continue;
            list.add(new ShellPalette.Item("Toggle", label, on ? "On now" : "Off now", ShellIcons.POWER, sc - 0.05f, () -> {
               m.setOn(!on);
               com.turtmod.config.ConfigManager.save(com.turtmod.TurtModClient.getConfig());
               ShellToasts.push(m.title() + (on ? " off" : " on"), on ? TurtMenuScreen.MUTED : 0);
               com.turtmod.hud.ModuleToastFeature.notify(m.title(), !on);
            }));
         }
      });
      // actions
      out.add((q, list) -> {
         Object[][] actions = {
            {"Join last server", "join last server reconnect continue", ShellIcons.GLOBE},
            {"Singleplayer", "singleplayer worlds play local", ShellIcons.CUBE},
            {"Edit HUD", "hud editor move resize", ShellIcons.HUD},
            {"TurtMod menu", "settings modules options menu", ShellIcons.GEAR}};
         for (int i = 0; i < actions.length; i++) {
            String label = (String) actions[i][0];
            float sc = q.isEmpty() ? -10 - i : score(label, (String) actions[i][1], q);
            if (Float.isNaN(sc)) continue;
            if (q.isEmpty() && i > 1) continue;
            final int k = i;
            list.add(new ShellPalette.Item("Actions", label, "", (String[]) actions[i][2], sc, () -> action(k, mc, screen)));
         }
      });
      // modules + settings: open the TurtMod menu right there
      if (settings) out.add((q, list) -> {
         if (q.isEmpty()) return;
         for (Object[] r : TurtMenuScreen.searchTop(q, 6, screen)) {
            MenuModules.Module m = (MenuModules.Module) r[0];
            String setting = (String) r[1];
            list.add(new ShellPalette.Item("Settings", m.title(), setting.isEmpty() ? m.about() : "Setting: " + setting, ShellIcons.GEAR,
               (Float) r[2], () -> mc.method_1507(TurtMenuScreen.openAt(screen, m, setting))));
         }
      });
   }

   private static void action(int k, class_310 mc, class_437 screen) {
      switch (k) {
         case 0 -> {
            for (PlayData.Recent r : PlayData.recent()) {
               if (r.isWorld()) continue;
               com.turtmod.utils.UtilityTweaks.connect(mc, screen, r.id, r.title());
               return;
            }
            ShellToasts.push("No server played yet", 0);
         }
         case 1 -> {   // Singleplayer: the Worlds list
            com.turtmod.ui.shell.worlds.WorldsScreen.openTab = "All";
            mc.method_1507(new net.minecraft.class_526(screen));
         }
         case 2 -> mc.method_1507(new com.turtmod.hud.HudEditorScreen(screen));
         default -> mc.method_1507(new TurtMenuScreen(screen));
      }
   }
}
