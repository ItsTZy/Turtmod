package com.turtmod.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.turtmod.utils.TurtLogger;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Collection;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import net.fabricmc.loader.api.FabricLoader;

/**
 * Loads / saves {@code config/turtmod.json}.
 *
 * <ul>
 *   <li><b>Atomic writes</b>: JSON goes to a temp file which is then moved over the real one, so a crash
 *       mid-write can never leave a truncated config.</li>
 *   <li><b>Debounced</b>: {@link #save} only schedules a write (~400 ms later, off the render thread), so
 *       dragging a slider no longer writes the file dozens of times per second. {@link #flush} writes now.</li>
 *   <li><b>Field-tolerant load</b>: one bad/renamed field no longer resets everything — every other value
 *       is kept and only the broken field falls back to its default.</li>
 *   <li><b>Reset in place</b>: {@link #resetInto} copies defaults into the live object, so open screens
 *       never hold a stale config.</li>
 * </ul>
 */
public final class ConfigManager {
   public static final int SCHEMA_VERSION = 3;
   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
   private static final Path CONFIG_PATH = FabricLoader.getInstance().getConfigDir().resolve("turtmod.json");
   private static final Path TMP_PATH = CONFIG_PATH.resolveSibling("turtmod.json.tmp");
   private static final Path BACKUP_PATH = CONFIG_PATH.resolveSibling("turtmod.json.bak");
   private static final DateTimeFormatter BACKUP_TIME = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss");
   private static final long SAVE_DELAY_MS = 400L;

   private static final ScheduledExecutorService WRITER = Executors.newSingleThreadScheduledExecutor(r -> {
      Thread t = new Thread(r, "TurtMod-ConfigWriter");
      t.setContextClassLoader(com.turtmod.TurtModClient.class.getClassLoader());   // knot loader: vanilla ServiceLoaders (address resolver) need it
      t.setDaemon(true);
      return t;
   });
   private static final Object LOCK = new Object();
   private static ScheduledFuture<?> pendingWrite;

   private ConfigManager() {
   }

   // ------------------------------------------------------------------ load

   public static TurtModConfig load() {
      return migrate(loadRaw());
   }

   private static TurtModConfig loadRaw() {
      if (!Files.exists(CONFIG_PATH)) {
         TurtModConfig defaults = loadBundledDefaults();
         writeNow(GSON.toJson(defaults));
         return defaults;
      }

      JsonElement tree = readTree(CONFIG_PATH);
      if (tree == null || !tree.isJsonObject()) {
         // Unreadable / not JSON. Usually a hard shutdown left the file full of zero bytes.
         // Keep a copy, then try the last good save before falling back to defaults.
         backupBrokenConfig();
         for (Path alt : new Path[]{BACKUP_PATH, TMP_PATH}) {
            JsonElement t = readTree(alt);
            if (t != null && t.isJsonObject()) {
               TurtLogger.warning("Config file was damaged, restored from " + alt.getFileName());
               tree = t;
               break;
            }
         }
         if (tree == null || !tree.isJsonObject()) {
            TurtLogger.error("Config file was damaged and no good copy exists, using defaults");
            TurtModConfig defaults = loadBundledDefaults();
            writeNow(GSON.toJson(defaults));
            return defaults;
         }
         writeNow(tree.toString());
      }

      try {
         TurtModConfig parsed = GSON.fromJson(tree, TurtModConfig.class);
         if (parsed != null) {
            return parsed;
         }
      } catch (RuntimeException e) {
         TurtLogger.warning("Config had invalid values (" + e.getMessage() + "), recovering field by field");
      }

      // Field-by-field recovery: keep every value that still parses.
      TurtModConfig recovered = loadBundledDefaults();
      int bad = mergeInto(recovered, tree.getAsJsonObject());
      if (bad > 0) {
         backupBrokenConfig();
         TurtLogger.warning("Recovered config; " + bad + " invalid setting(s) reset to default");
         save(recovered);
      }
      return recovered;
   }

   /** Forward-compat fixups applied to any loaded config (defaults included). */
   private static TurtModConfig migrate(TurtModConfig config) {
      if (config != null) {
         if (config.misc != null) {
            config.misc.ensureCommandKeys();
            config.misc.ensurePinned();
            if (config.misc.moduleKeys == null) config.misc.moduleKeys = new java.util.HashMap<>();
            if (config.misc.keyMods == null) config.misc.keyMods = new java.util.HashMap<>();
         }
         if (config.visual != null && config.visual.crosshairLayers == null) {
            config.visual.crosshairLayers = new java.util.HashMap<>();
         }
         if (config.visual != null) {   // lists added later: an old or hand-edited config may hold null
            if (config.visual.highlighterCustom == null) config.visual.highlighterCustom = new java.util.LinkedHashMap<>();
            if (config.visual.highlighterEnchants == null) config.visual.highlighterEnchants = new java.util.LinkedHashMap<>();
            if (config.visual.highlighterItemEnchants == null) config.visual.highlighterItemEnchants = new java.util.LinkedHashMap<>();
         }
         if (config.hud != null) {
            config.hud.ensureCleanF3();
         }
         if (config.theme != null) {
            config.theme.forceCleanTheme();
            if (!config.misc.seeThroughDefaultSet) {   // See-Through became the default: switch once, the player can change it back
               config.misc.seeThroughDefaultSet = true;
               config.misc.uiTheme = 4;
               config.misc.livePreviewSeeThrough = true;
            }
            if (!config.misc.themesV3) {   // old 5 themes -> Dark / Light / Glass, nearest look
               config.misc.themesV3 = true;
               int old = config.misc.uiTheme;
               config.misc.uiTheme = old == 4 ? 2 : (old == 1 || old == 3) ? 1 : 0;
            }
         }
         if (config.visual != null && config.visual.oldHurtCameraStyle) {
            config.visual.hurtCamMode = TurtModConfig.HurtCamMode.OLD_NON_DIRECTIONAL;
            config.visual.oldHurtCameraStyle = false;
         }
         if (config.schemaVersion < 2 && config.visual != null) {
            // v2: Overlays / Shield Tweaks / Scoreboard Tweaks got real master switches; keep what users had
            TurtModConfig.Visual v = config.visual;
            v.overlaysEnabled = v.disablePumpkinBlur || v.disablePowderSnowOverlay || v.disableDarknessOverlay
               || v.hidePortalOverlay || v.disableNauseaDistortion || v.disableScreenShake || v.disableVignette || v.disableSpyglassOverlay;
            v.shieldTweaksEnabled = v.shieldStatusRecolor || v.shieldFixBlockingAnim || v.shieldFixSounds || v.customShieldSize;
            v.scoreboardTweaksEnabled = v.hideScoreboard || v.scoreboardHideNumbers || v.scoreboardHideBackground
               || (v.scoreboardScalePercent > 0 && v.scoreboardScalePercent != 100) || v.scoreboardOffsetX != 0 || v.scoreboardOffsetY != 0;
         }
         if (config.schemaVersion < 3 && config.hud != null) {
            // the old totem HUD anchor was dead; the new "totems left" HUD starts at its default spot
            config.hud.totemHudX = -1;
            config.hud.totemHudY = -1;
            config.hud.totemHudScalePercent = 100;
         }
         if (config.hud != null && !config.hud.hudSlimV1) {
            // round 6b: HUD & Screen Tweaks trimmed to a few useful switches; turn the removed extras off once
            TurtModConfig.Hud h = config.hud;
            h.hudSlimV1 = true;
            h.hudHotbarOpacity = 100;
            h.hudSelectionTint = h.hudXpTextTint = h.hudHideArmor = h.hudHideAir = h.hudHealthNumbers = false;
            h.hudScrollDisable = h.hudScrollReverse = h.hudScrollNoWrap = false;
            h.hudNoHeartShake = h.hudNoHeartFlash = h.hudNoHungerShake = h.hudAutoHide = false;
            h.hudParts.clear();
            if (config.visual != null) config.visual.screenTitleColorOn = false;
         }
         if (config.hud != null && config.visual != null && !config.hud.slotLockV1) {
            // round 7: Slot Lock moved out of HUD & Screen Tweaks into its own module; keep it on for people who used it
            config.hud.slotLockV1 = true;
            config.hud.slotLockEnabled = config.hud.hudTweaks && config.visual.slotLock && !config.visual.lockedSlots.isEmpty();
         }
         if (config.visual != null && config.hud != null && config.visual.screenTweaks) {
            config.hud.hudTweaks = true;   // round 6b: Screen Tweaks merged into HUD & Screen Tweaks
            config.visual.screenTweaks = false;
         }
         fillNullEnums(config, new TurtModConfig(), 0);
         config.schemaVersion = SCHEMA_VERSION;
      }
      return config;
   }

   /** A setting saved with an unknown/garbled enum value loads as null and would crash a HUD's switch():
    *  put the default back for every null enum (walks the config sections). */
   private static void fillNullEnums(Object target, Object defaults, int depth) {
      if (target == null || defaults == null || depth > 3) return;
      for (java.lang.reflect.Field f : target.getClass().getFields()) {
         if (java.lang.reflect.Modifier.isStatic(f.getModifiers())) continue;
         try {
            Class<?> t = f.getType();
            if (t.isEnum()) {
               if (f.get(target) == null && !java.lang.reflect.Modifier.isFinal(f.getModifiers())) f.set(target, f.get(defaults));
            } else if (t.getName().startsWith("com.turtmod.config.") && !t.isEnum()) {
               fillNullEnums(f.get(target), f.get(defaults), depth + 1);
            }
         } catch (ReflectiveOperationException | RuntimeException ignored) {
         }
      }
   }

   // ------------------------------------------------------------------ save

   private static TurtModConfig pendingConfig;

   /** While > 0, {@link #save} does nothing. Only used around probes on a {@link #copyOf} copy (render thread). */
   private static int muted;

   /** True while a menu probe runs on a throwaway copy: setters must skip side effects (texture reloads...). */
   public static boolean isMuted() {
      return muted > 0;
   }

   public static void mute(boolean on) {
      muted = Math.max(0, muted + (on ? 1 : -1));
   }

   /**
    * Marks the live config as changed for caches (Hot.version) WITHOUT scheduling a disk write. For values that
    * change many times a second (HUD editor drags); call {@link #save} once when the gesture ends.
    */
   public static void changed() {
      if (muted > 0) return;
      com.turtmod.utils.Hot.version++;
   }

   /** Deep copy through JSON: a throwaway config to try things on without touching the live one. */
   public static TurtModConfig copyOf(TurtModConfig c) {
      return GSON.fromJson(GSON.toJsonTree(c), TurtModConfig.class);
   }

   /**
    * Schedules a debounced, atomic save. Safe to call on every slider tick: it only remembers the config;
    * the JSON is built ONCE when the 400 ms wait ends (on the game thread, so no half-changed reads) and
    * written to disk on the writer thread.
    */
   public static void save(TurtModConfig config) {
      if (muted > 0) return;   // a probe on a throwaway copy is running: nothing real changed
      com.turtmod.utils.Hot.version++;
      com.turtmod.utils.Hot.refresh();
      if (config == null) {
         return;
      }
      synchronized (LOCK) {
         pendingConfig = config;
         if (pendingWrite != null) {
            pendingWrite.cancel(false);
         }
         pendingWrite = WRITER.schedule(ConfigManager::serializePending, SAVE_DELAY_MS, TimeUnit.MILLISECONDS);
      }
   }

   private static void serializePending() {
      net.minecraft.class_310 mc = null;
      try {
         mc = net.minecraft.class_310.method_1551();
      } catch (Throwable ignored) {
      }
      if (mc == null) {
         writePending();   // very early in boot: no game thread yet
      } else {
         mc.execute(() -> {
            String json = takeJson();
            if (json != null) WRITER.execute(() -> writeNow(json));
         });
      }
   }

   private static String takeJson() {
      TurtModConfig cfg;
      synchronized (LOCK) {
         cfg = pendingConfig;
         pendingConfig = null;
         pendingWrite = null;
      }
      if (cfg == null) return null;
      try {
         return GSON.toJson(cfg);
      } catch (RuntimeException e) {
         TurtLogger.error("Could not serialize config: " + e);
         return null;
      }
   }

   /** Writes any pending save immediately (call on game shutdown). */
   public static void flush() {
      synchronized (LOCK) {
         if (pendingWrite != null) {
            pendingWrite.cancel(false);
            pendingWrite = null;
         }
      }
      writePending();
   }

   private static void writePending() {
      String json = takeJson();
      if (json != null) {
         writeNow(json);
      }
   }

   /** Parses a config file; null when missing, unreadable, blank, zero-filled or not JSON. */
   private static JsonElement readTree(Path path) {
      try {
         if (!Files.exists(path)) return null;
         String json = Files.readString(path, StandardCharsets.UTF_8);
         if (json.isBlank() || json.charAt(0) == 0) return null;
         return JsonParser.parseString(json);
      } catch (IOException | RuntimeException e) {
         return null;
      }
   }

   private static synchronized void writeNow(String json) {
      try {
         Files.createDirectories(CONFIG_PATH.getParent());
         Path tmp = TMP_PATH;
         // Write AND flush to disk before the swap: without force() a power cut / hard reset can
         // leave turtmod.json at full size but filled with zero bytes (that is what wiped stars).
         try (FileChannel ch = FileChannel.open(tmp, StandardOpenOption.CREATE, StandardOpenOption.WRITE,
               StandardOpenOption.TRUNCATE_EXISTING)) {
            ch.write(ByteBuffer.wrap(json.getBytes(StandardCharsets.UTF_8)));
            ch.force(true);
         }
         // Keep the previous good file as turtmod.json.bak (only if it still parses).
         JsonElement current = readTree(CONFIG_PATH);
         if (current != null && current.isJsonObject()) {
            try {
               Files.copy(CONFIG_PATH, BACKUP_PATH, StandardCopyOption.REPLACE_EXISTING);
            } catch (IOException ignored) {
            }
         }
         try {
            Files.move(tmp, CONFIG_PATH, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
         } catch (AtomicMoveNotSupportedException e) {
            Files.move(tmp, CONFIG_PATH, StandardCopyOption.REPLACE_EXISTING);
         }
      } catch (IOException e) {
         TurtLogger.error("Could not save config: " + e);
      }
   }

   // ------------------------------------------------------------------ reset

   /** Resets the given live config object to the bundled defaults in place and saves. */
   public static void resetInto(TurtModConfig target) {
      TurtModConfig defaults = migrate(loadBundledDefaults());
      JsonObject tree = GSON.toJsonTree(defaults).getAsJsonObject();
      mergeInto(target, tree);
      save(target);
   }

   /** Current config as pretty JSON. */
   public static String toJson(TurtModConfig config) {
      return GSON.toJson(config);
   }

   /** Applies settings from JSON onto the live config (bad fields are skipped) and saves. */
   public static void applyJson(TurtModConfig target, String json) {
      JsonElement tree = JsonParser.parseString(json);
      if (tree == null || !tree.isJsonObject()) {
         throw new IllegalArgumentException("not a TurtMod config");
      }
      mergeInto(target, tree.getAsJsonObject());
      migrate(target);
      save(target);
   }

   // ------------------------------------------------------------------ helpers

   private static TurtModConfig bundledShared;

   /** Parsed once and cached. READ-ONLY: never change values on it (use loadBundledDefaults for a copy). */
   public static synchronized TurtModConfig bundledDefaultsShared() {
      if (bundledShared == null) bundledShared = migrate(loadBundledDefaults());
      return bundledShared;
   }

   public static TurtModConfig loadBundledDefaults() {
      try (InputStream stream = ConfigManager.class.getClassLoader().getResourceAsStream("turtmod.default.json")) {
         if (stream != null) {
            TurtModConfig parsed = GSON.fromJson(new InputStreamReader(stream, StandardCharsets.UTF_8), TurtModConfig.class);
            if (parsed != null) {
               return parsed;
            }
         }
      } catch (IOException | RuntimeException e) {
         TurtLogger.error("Bundled defaults unreadable: " + e);
      }
      return new TurtModConfig();
   }

   /**
    * Copies every field of {@code json} onto {@code target}. Nested TurtMod config objects are merged
    * recursively; final collections/maps are cleared and refilled; any value that fails to parse is
    * skipped (target keeps its current value). Returns the number of skipped (bad) fields.
    */
   private static int mergeInto(Object target, JsonObject json) {
      int bad = 0;
      for (Class<?> c = target.getClass(); c != null && c != Object.class; c = c.getSuperclass()) {
         for (Field f : c.getDeclaredFields()) {
            int mod = f.getModifiers();
            if (Modifier.isStatic(mod) || Modifier.isTransient(mod) || !json.has(f.getName())) {
               continue;
            }
            JsonElement value = json.get(f.getName());
            try {
               f.setAccessible(true);
               Object current = f.get(target);
               boolean isFinal = Modifier.isFinal(mod);
               if (current instanceof Map<?, ?> map && isFinal) {
                  Map<Object, Object> parsed = GSON.fromJson(value, f.getGenericType());
                  @SuppressWarnings("unchecked") Map<Object, Object> m = (Map<Object, Object>) map;
                  m.clear();
                  if (parsed != null) m.putAll(parsed);
               } else if (current instanceof Collection<?> col && isFinal) {
                  Collection<Object> parsed = GSON.fromJson(value, f.getGenericType());
                  @SuppressWarnings("unchecked") Collection<Object> cc = (Collection<Object>) col;
                  cc.clear();
                  if (parsed != null) cc.addAll(parsed);
               } else if (current != null && value.isJsonObject() && isConfigType(f.getType())) {
                  bad += mergeInto(current, value.getAsJsonObject());
               } else if (!isFinal) {
                  Object parsed = GSON.fromJson(value, f.getGenericType());
                  if (parsed != null || !f.getType().isPrimitive()) {
                     f.set(target, parsed);
                  }
               }
            } catch (RuntimeException | IllegalAccessException e) {
               bad++;
            }
         }
      }
      return bad;
   }

   private static boolean isConfigType(Class<?> type) {
      return type.getName().startsWith("com.turtmod.") && !type.isEnum();
   }

   private static void backupBrokenConfig() {
      if (Files.exists(CONFIG_PATH)) {
         try {
            String stamp = LocalDateTime.now().format(BACKUP_TIME);
            Files.copy(CONFIG_PATH, CONFIG_PATH.resolveSibling("turtmod-broken-" + stamp + ".json"));
         } catch (IOException ignored) {
         }
      }
   }
}
