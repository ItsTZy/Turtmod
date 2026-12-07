package com.turtmod.utils;

import net.minecraft.class_310;

/**
 * Round 12 "Keep server packs": which server the kept packs belong to. Joining the SAME server again needs no new
 * download and no reload (vanilla sees the same pack id + hash already applied); joining a different server or a
 * singleplayer world drops them first, so one server's textures never leak into another.
 */
public final class ServerPacks {
   private static String keptFor;

   private ServerPacks() {
   }

   /** Config when TurtMod is on (used by the server-pack mixins; they can't hold helpers themselves). */
   public static com.turtmod.config.TurtModConfig cfg() {
      com.turtmod.config.TurtModConfig c = com.turtmod.TurtModClient.getConfig();
      return c != null && c.misc.enabled ? c : null;
   }

   /** Disconnecting: keep only when we know which server they came from. */
   public static boolean keepOnLeave() {
      class_310 mc = class_310.method_1551();
      String addr = mc.method_1558() != null ? mc.method_1558().field_3761 : null;
      if (addr == null || mc.method_1576() != null) {
         keptFor = null;
         return false;
      }
      keptFor = addr.toLowerCase(java.util.Locale.ROOT);
      return true;
   }

   /** Connecting somewhere: a different place than the kept packs' server -> remove them (vanilla's own clean-up). */
   public static void beforeConnect(String address) {
      if (keptFor == null) return;
      if (address != null && keptFor.equals(address.toLowerCase(java.util.Locale.ROOT))) return;   // same server: keep
      keptFor = null;
      try {
         class_310.method_1551().method_1516().method_55541();
      } catch (RuntimeException e) {
         TurtLogger.error("Could not drop kept server packs: " + e);
      }
   }
}
