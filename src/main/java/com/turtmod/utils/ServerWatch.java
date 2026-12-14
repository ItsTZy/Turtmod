package com.turtmod.utils;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.class_310;
import net.minecraft.class_642;

/**
 * Play › Watch: pings only the servers you watch, once a minute, and tells you when one comes back online.
 * Runs only while the game window is focused or a menu is open, and does nothing when the watch list is empty.
 */
public final class ServerWatch {
   private ServerWatch() {
   }

   private static final long EVERY_MS = 60_000;
   private static long lastRun = System.currentTimeMillis() - EVERY_MS + 15_000;   // first round ~15 s after start
   private static ServerPing ping;
   private static final Map<String, class_642> ENTRIES = new HashMap<>();

   public static void tick(class_310 mc) {
      if (ping != null) ping.tick();
      long now = System.currentTimeMillis();
      if (now - lastRun < EVERY_MS) return;
      lastRun = now;
      List<String> watch = PlayData.watchList();
      if (watch.isEmpty() || !(mc.method_1569() || mc.field_1755 != null)) return;
      if (ping == null) ping = new ServerPing(ServerWatch::done);
      for (String addr : watch) {
         class_642 s = ENTRIES.computeIfAbsent(addr, a -> new class_642(a, a, class_642.class_8678.field_45611));
         ping.ping(s);
      }
   }

   private static void done(class_642 s, boolean online, PlayData.PingNews news) {
      if (news == null || !news.backOnline()) return;
      class_310 mc = class_310.method_1551();
      String name = nameOf(s.field_3761);
      String msg = name + " is back online";
      try {   // TurtPet cheers for it
         com.turtmod.ui.pet.TurtPet.INSTANCE.react("cheer");
         com.turtmod.ui.pet.TurtPet.INSTANCE.talk(name + " is up!", 3f);
      } catch (Throwable ignored) {
      }
      if (mc.field_1755 != null || mc.field_1724 == null) {
         com.turtmod.ui.shell.ShellToasts.push(msg, 0);
      }
      if (mc.field_1724 != null) {
         mc.field_1724.method_7353(com.turtmod.ui.TurtChat.message(net.minecraft.class_2561.method_43470(msg)), false);
      }
   }

   private static String nameOf(String address) {
      try {
         net.minecraft.class_641 list = new net.minecraft.class_641(class_310.method_1551());
         list.method_2981();
         class_642 s = list.method_44296(address);
         if (s != null) return ServerNames.display(s.field_3752, address);
      } catch (Exception ignored) {
      }
      return ServerNames.fromAddress(address);
   }
}
