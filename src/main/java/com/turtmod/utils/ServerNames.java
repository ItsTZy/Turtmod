package com.turtmod.utils;

import java.util.Locale;
import net.minecraft.class_1074;

/** Clean display names for servers that still carry vanilla's default "Minecraft Server" name. */
public final class ServerNames {
   private static final String[] PREFIXES = {"mc.", "play.", "www.", "join.", "pvp.", "hub.", "server.", "eu.", "na.", "us."};

   private ServerNames() {
   }

   /** True for blank names and vanilla's default name (any language). */
   public static boolean isDefault(String name) {
      if (name == null || name.isBlank()) return true;
      String n = name.trim();
      if (n.equalsIgnoreCase("Minecraft Server")) return true;
      try {
         return n.equalsIgnoreCase(class_1074.method_4662("selectServer.defaultName", new Object[0]));
      } catch (Throwable t) {
         return false;
      }
   }

   /** The saved name unless it's the default, otherwise a name made from the address. */
   public static String display(String saved, String address) {
      if (!isDefault(saved)) return saved;
      return fromAddress(address);
   }

   /** mc.hypixel.net:25565 -> Hypixel; numeric IPs stay as they are. */
   private static final java.util.Map<String, String> NAMES = new java.util.concurrent.ConcurrentHashMap<>();

   public static String fromAddress(String address) {
      if (address == null || address.isBlank()) return "Server";
      String known = NAMES.get(address);
      if (known != null) return known;
      if (NAMES.size() > 512) NAMES.clear();
      String name = compute(address);
      NAMES.put(address, name);
      return name;
   }

   private static String compute(String address) {
      String a = address.trim();
      if (a.startsWith("[")) return a;                       // IPv6 literal
      int colon = a.lastIndexOf(':');
      String host = colon > 0 && a.indexOf(':') == colon ? a.substring(0, colon) : a;
      if (host.matches("[0-9.]+") || host.equalsIgnoreCase("localhost")) return a;
      String h = host.toLowerCase(Locale.ROOT);
      if (h.endsWith(".")) h = h.substring(0, h.length() - 1);
      boolean stripped = true;
      while (stripped) {
         stripped = false;
         for (String p : PREFIXES) {
            if (h.startsWith(p) && h.indexOf('.', p.length()) > 0) {
               h = h.substring(p.length());
               stripped = true;
            }
         }
      }
      String[] parts = h.split("[.]");
      String core = parts.length >= 2 ? parts[parts.length - 2] : parts[0];
      // co.uk style: pick the label before a 2-3 letter second-level domain
      if (parts.length >= 3 && core.length() <= 3 && parts[parts.length - 1].length() == 2) core = parts[parts.length - 3];
      if (core.isEmpty()) return a;
      return Character.toUpperCase(core.charAt(0)) + core.substring(1);
   }
}
