package com.turtmod.config;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.turtmod.TurtModClient;
import com.turtmod.utils.TurtLogger;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Locale;
import java.util.zip.Deflater;
import java.util.zip.DeflaterOutputStream;
import java.util.zip.InflaterInputStream;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.class_310;

/**
 * Profiles (round 9, Lunar-style): a list of named setups instead of fixed slots. The live config IS the active
 * profile; switching saves it into the active profile's file and loads the other one. Each profile has a name, an
 * icon and a list of servers that switch to it automatically when you join them. Personal fields (nickname, files,
 * Discord, command keys) never change on a switch and never travel in a shared code.
 */
public final class ProfileManager {
   private static final String CODE_PREFIX = "TURT2:";
   private static final String LEGACY_PREFIX = "TURT1:";
   /** Hotkeys "Load Profile 1..3" switch to the first three profiles in the list. */
   public static final int SLOTS = 3;
   /** Icons a profile can cycle through (item ids, drawn as the profile's icon). */
   public static final String[] ICONS = {"minecraft:grass_block", "minecraft:diamond_sword", "minecraft:mace", "minecraft:end_crystal",
      "minecraft:bow", "minecraft:shield", "minecraft:totem_of_undying", "minecraft:spyglass", "minecraft:painting", "minecraft:clock",
      "minecraft:compass", "minecraft:redstone", "minecraft:diamond_pickaxe", "minecraft:nether_star"};

   public static final class Profile {
      public String id;
      public String name;
      public String icon = ICONS[0];
      public List<String> servers = new ArrayList<>();

      Profile(String id, String name) {
         this.id = id;
         this.name = name;
      }
   }

   private static final List<Profile> PROFILES = new ArrayList<>();
   private static String active;
   private static boolean loaded;

   private ProfileManager() {
   }

   private static Path dir() {
      return FabricLoader.getInstance().getConfigDir().resolve("turtmod").resolve("profiles");
   }

   private static Path file(String id) {
      return dir().resolve(id + ".json");
   }

   // ------------------------------------------------------------------ index

   private static void ensureLoaded() {
      if (loaded) return;
      loaded = true;
      PROFILES.clear();
      try {
         Path idx = dir().resolve("profiles.json");
         if (Files.exists(idx)) {
            JsonObject o = JsonParser.parseString(Files.readString(idx, StandardCharsets.UTF_8)).getAsJsonObject();
            for (var el : o.getAsJsonArray("profiles")) {
               JsonObject p = el.getAsJsonObject();
               Profile pr = new Profile(p.get("id").getAsString(), p.get("name").getAsString());
               if (p.has("icon")) pr.icon = p.get("icon").getAsString();
               if (p.has("servers")) for (var s : p.getAsJsonArray("servers")) pr.servers.add(s.getAsString());
               PROFILES.add(pr);
            }
            active = o.has("active") ? o.get("active").getAsString() : null;
         } else {
            migrate();
         }
      } catch (Exception e) {
         TurtLogger.error("Could not read profiles: " + e);
      }
      if (PROFILES.isEmpty()) {
         PROFILES.add(new Profile("default", "Default"));
         active = "default";
         writeIndex();
      }
      if (byId(active) == null) active = PROFILES.get(0).id;
   }

   /** First run: the current setup becomes "Default"; old slot1..3 files (+ names.json) become profiles. */
   private static void migrate() {
      PROFILES.add(new Profile("default", "Default"));
      active = "default";
      String[] names = {"PvP", "SMP", "Recording"};
      try {
         Path n = dir().resolve("names.json");
         if (Files.exists(n)) {
            JsonArray a = JsonParser.parseString(Files.readString(n, StandardCharsets.UTF_8)).getAsJsonArray();
            for (int i = 0; i < Math.min(3, a.size()); i++) names[i] = a.get(i).getAsString();
         }
         for (int i = 1; i <= 3; i++) {
            Path old = dir().resolve("slot" + i + ".json");
            if (!Files.exists(old)) continue;
            String id = newId();
            Files.move(old, file(id));
            PROFILES.add(new Profile(id, names[i - 1]));
         }
      } catch (Exception e) {
         TurtLogger.error("Could not move old profile slots: " + e);
      }
      writeIndex();
   }

   private static void writeIndex() {
      try {
         Files.createDirectories(dir());
         JsonObject o = new JsonObject();
         o.addProperty("active", active);
         JsonArray arr = new JsonArray();
         for (Profile p : PROFILES) {
            JsonObject j = new JsonObject();
            j.addProperty("id", p.id);
            j.addProperty("name", p.name);
            j.addProperty("icon", p.icon);
            JsonArray s = new JsonArray();
            for (String srv : p.servers) s.add(srv);
            j.add("servers", s);
            arr.add(j);
         }
         o.add("profiles", arr);
         Files.writeString(dir().resolve("profiles.json"), o.toString(), StandardCharsets.UTF_8);
      } catch (Exception e) {
         TurtLogger.error("Could not save profiles: " + e);
      }
   }

   private static String newId() {
      return "p" + Long.toString(System.currentTimeMillis(), 36) + Integer.toString((int) (Math.random() * 1296), 36);
   }

   private static Profile byId(String id) {
      for (Profile p : PROFILES) if (p.id.equals(id)) return p;
      return null;
   }

   // ------------------------------------------------------------------ public API

   public static List<Profile> list() {
      ensureLoaded();
      return java.util.Collections.unmodifiableList(PROFILES);
   }

   public static Profile active() {
      ensureLoaded();
      return byId(active);
   }

   /** Writes the live config into the active profile's file (private fields included, it's your own file). */
   public static void saveActive() {
      ensureLoaded();
      try {
         Files.createDirectories(dir());
         Files.writeString(file(active), ConfigManager.toJson(TurtModClient.getConfig()), StandardCharsets.UTF_8);
      } catch (Exception e) {
         TurtLogger.error("Could not save profile: " + e);
      }
   }

   /** Saves the current setup, then loads {@code id}. Personal fields stay as they are. */
   public static boolean switchTo(String id) {
      ensureLoaded();
      Profile target = byId(id);
      if (target == null) return false;
      if (id.equals(active)) return true;
      saveActive();
      active = id;
      writeIndex();
      try {
         if (Files.exists(file(id))) {
            JsonObject root = JsonParser.parseString(Files.readString(file(id), StandardCharsets.UTF_8)).getAsJsonObject();
            stripPrivate(root);
            ConfigManager.applyJson(TurtModClient.getConfig(), root.toString());
         }
         ConfigManager.save(TurtModClient.getConfig());
         return true;
      } catch (Exception e) {
         TurtLogger.error("Could not load profile " + target.name + ": " + e);
         return false;
      }
   }

   /** "Save as new profile": a copy of the current setup that becomes the active profile. */
   public static Profile create(String name) {
      ensureLoaded();
      saveActive();
      Profile p = new Profile(newId(), uniqueName(name == null || name.isBlank() ? "New Profile" : name.trim()));
      PROFILES.add(p);
      active = p.id;
      saveActive();
      writeIndex();
      return p;
   }

   public static Profile duplicate(String id) {
      ensureLoaded();
      Profile src = byId(id);
      if (src == null) return null;
      if (id.equals(active)) saveActive();
      Profile p = new Profile(newId(), uniqueName(src.name + " copy"));
      p.icon = src.icon;
      try {
         if (Files.exists(file(id))) Files.copy(file(id), file(p.id));
      } catch (Exception e) {
         TurtLogger.error("Could not copy profile: " + e);
      }
      PROFILES.add(PROFILES.indexOf(src) + 1, p);
      writeIndex();
      return p;
   }

   /** Deletes a profile (never the last one). Deleting the active one switches to the first remaining. */
   public static boolean delete(String id) {
      ensureLoaded();
      Profile p = byId(id);
      if (p == null || PROFILES.size() <= 1) return false;
      if (id.equals(active)) {
         Profile next = PROFILES.get(PROFILES.get(0) == p ? 1 : 0);
         switchTo(next.id);
      }
      PROFILES.remove(p);
      try {
         Files.deleteIfExists(file(id));
      } catch (Exception ignored) {
      }
      writeIndex();
      return true;
   }

   public static void rename(String id, String name) {
      Profile p = byId(id);
      if (p == null || name == null || name.isBlank()) return;
      p.name = uniqueName(name.trim().length() > 24 ? name.trim().substring(0, 24) : name.trim(), p);
      writeIndex();
   }

   public static void cycleIcon(String id) {
      Profile p = byId(id);
      if (p == null) return;
      int i = java.util.Arrays.asList(ICONS).indexOf(p.icon);
      p.icon = ICONS[(i + 1) % ICONS.length];
      writeIndex();
   }

   /** Comma-separated server addresses that switch to this profile on join ("hypixel.net, mc.example.org"). */
   public static void setServers(String id, String csv) {
      Profile p = byId(id);
      if (p == null) return;
      p.servers.clear();
      for (String s : csv.split("[,\\s]+")) {
         String t = s.trim().toLowerCase(Locale.ROOT);
         if (!t.isEmpty()) p.servers.add(t);
      }
      writeIndex();
   }

   public static void moveUp(String id) {
      Profile p = byId(id);
      int i = PROFILES.indexOf(p);
      if (i > 0) {
         PROFILES.remove(i);
         PROFILES.add(i - 1, p);
         writeIndex();
      }
   }

   private static String uniqueName(String base) {
      return uniqueName(base, null);
   }

   private static String uniqueName(String base, Profile self) {
      String n = base;
      for (int k = 2; ; k++) {
         boolean taken = false;
         for (Profile p : PROFILES) if (p != self && p.name.equalsIgnoreCase(n)) taken = true;
         if (!taken) return n;
         n = base + " " + k;
      }
   }

   /** Hotkey: switch to the Nth profile in the list (1-based) and say so in a toast. */
   public static void loadWithToast(int n) {
      ensureLoaded();
      if (n < 1 || n > PROFILES.size()) {
         com.turtmod.hud.ModuleToastFeature.notifyKey("No profile " + n, false);
         return;
      }
      Profile p = PROFILES.get(n - 1);
      boolean ok = switchTo(p.id);
      com.turtmod.hud.ModuleToastFeature.notifyKey("Profile: " + p.name, ok);
   }

   /** On joining a server: switch to the profile that lists it (exact host or a sub-domain of it). */
   public static void onJoin(String address) {
      if (address == null) return;
      ensureLoaded();
      String host = address.toLowerCase(Locale.ROOT).replaceAll(":\\d+$", "");
      for (Profile p : PROFILES) {
         for (String s : p.servers) {
            String h = s.replaceAll(":\\d+$", "");
            if (host.equals(h) || host.endsWith("." + h)) {
               if (!p.id.equals(active) && switchTo(p.id)) {
                  com.turtmod.hud.ModuleToastFeature.notifyKey("Profile: " + p.name, true);
               }
               return;
            }
         }
      }
   }

   // ------------------------------------------------------------------ share codes

   /** Code format version (first byte after "TURT2:"). Bump when the code layout itself changes. */
   private static final int CODE_VERSION = 2;

   /**
    * Personal fields that never travel in a shared code and never change on a profile switch: names, file paths,
    * Discord presence, chat/command macros, per-player colours, what's-new state.
    */
   private static final String[][] PRIVATE = {
      {"misc", "nickHiderName"}, {"misc", "nickHiderServerNick"}, {"misc", "menuBackgroundFile"},
      {"misc", "discordRpc"}, {"misc", "commandKeys"}, {"misc", "commandKeyMacros"},
      {"perPlayerShieldColors"}, {"misc", "lastSeenRelease"}, {"misc", "lastServerAddress"}, {"misc", "lastServerName"}};

   private static void stripPrivate(JsonObject root) {
      for (String[] path : PRIVATE) {
         JsonObject o = root;
         for (int i = 0; i < path.length - 1 && o != null; i++) {
            o = o.has(path[i]) && o.get(path[i]).isJsonObject() ? o.getAsJsonObject(path[i]) : null;
         }
         if (o != null) o.remove(path[path.length - 1]);
      }
   }

   /** Copies the current setup to the clipboard as a TurtMod code (private fields left out). */
   public static boolean exportToClipboard() {
      try {
         JsonObject root = JsonParser.parseString(ConfigManager.toJson(TurtModClient.getConfig())).getAsJsonObject();
         stripPrivate(root);
         byte[] json = root.toString().getBytes(StandardCharsets.UTF_8);
         java.io.ByteArrayOutputStream bos = new java.io.ByteArrayOutputStream();
         bos.write(CODE_VERSION);
         try (DeflaterOutputStream out = new DeflaterOutputStream(bos, new Deflater(Deflater.BEST_COMPRESSION))) {
            out.write(json);
         }
         class_310.method_1551().field_1774.method_1455(CODE_PREFIX + Base64.getEncoder().encodeToString(bos.toByteArray()));
         return true;
      } catch (Exception e) {
         TurtLogger.error("Could not export settings: " + e);
         return false;
      }
   }

   /**
    * Applies a TurtMod code from the clipboard (TURT2, or the older TURT1) to the active profile. Returns false when
    * the clipboard has no valid code. Private fields in the code are ignored; values that don't fit are skipped.
    */
   public static boolean importFromClipboard() {
      try {
         String clip = class_310.method_1551().field_1774.method_1460();
         if (clip == null) return false;
         clip = clip.trim();
         byte[] data;
         if (clip.startsWith(CODE_PREFIX)) {
            byte[] raw = Base64.getDecoder().decode(clip.substring(CODE_PREFIX.length()));
            if (raw.length < 2 || raw[0] > CODE_VERSION) return false;   // made by a newer TurtMod
            data = java.util.Arrays.copyOfRange(raw, 1, raw.length);
         } else if (clip.startsWith(LEGACY_PREFIX)) {
            data = Base64.getDecoder().decode(clip.substring(LEGACY_PREFIX.length()));
         } else {
            return false;
         }
         byte[] json;
         try (InflaterInputStream in = new InflaterInputStream(new java.io.ByteArrayInputStream(data))) {
            json = in.readNBytes(2_000_000);
         }
         JsonObject root = JsonParser.parseString(new String(json, StandardCharsets.UTF_8)).getAsJsonObject();
         stripPrivate(root);
         ConfigManager.applyJson(TurtModClient.getConfig(), root.toString());
         return true;
      } catch (Exception e) {
         TurtLogger.error("Could not import settings: " + e);
         return false;
      }
   }
}
