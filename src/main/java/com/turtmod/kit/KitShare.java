package com.turtmod.kit;

import com.turtmod.TurtModClient;
import com.turtmod.config.ConfigManager;
import com.turtmod.config.TurtKeys;
import com.turtmod.config.TurtModConfig;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;
import net.minecraft.class_310;

/**
 * Kit share codes ("TK1:" + base64 of the gzipped kit data, so a friend can paste it) and a key per kit
 * (misc.kitKeys: kit name -> combo, same "k:code:mods" format as module keys).
 */
public final class KitShare {
   private static final Map<String, Boolean> WAS_DOWN = new HashMap<>();

   private KitShare() {
   }

   public static String code(String name) {
      String data = KitIO.load(name);
      if (data == null || data.isEmpty()) return null;
      try {
         ByteArrayOutputStream bo = new ByteArrayOutputStream();
         try (GZIPOutputStream gz = new GZIPOutputStream(bo)) {
            gz.write(data.getBytes(StandardCharsets.UTF_8));
         }
         return "TK1:" + Base64.getUrlEncoder().withoutPadding().encodeToString(bo.toByteArray());
      } catch (Exception e) {
         return null;
      }
   }

   /** @return null on success, else an error message. */
   public static String importCode(String name, String code) {
      if (code == null || !code.trim().startsWith("TK1:")) return "Not a TurtMod kit code (should start with TK1:)";
      try {
         byte[] raw = Base64.getUrlDecoder().decode(code.trim().substring(4));
         String data;
         try (GZIPInputStream gz = new GZIPInputStream(new ByteArrayInputStream(raw))) {
            data = new String(gz.readAllBytes(), StandardCharsets.UTF_8);
         }
         if (!KitSerializer.isValid(data)) return "The code's kit data is broken";
         if (KitIO.exists(name)) return "A kit named '" + name + "' already exists";
         KitIO.save(name, data);
         return null;
      } catch (Exception e) {
         return "Could not read that code";
      }
   }

   /** Parses "ctrl+shift+k", "alt+f6", "k" into a combo; null if the key name is unknown. */
   public static TurtKeys.Combo parse(String text) {
      int mods = 0;
      String key = null;
      for (String part : text.toLowerCase(Locale.ROOT).split("\\+")) {
         switch (part.trim()) {
            case "shift" -> mods |= 1;
            case "ctrl", "control" -> mods |= 2;
            case "alt" -> mods |= 4;
            default -> key = part.trim();
         }
      }
      if (key == null || key.isEmpty()) return null;
      try {
         net.minecraft.class_3675.class_306 k = net.minecraft.class_3675.method_15981("key.keyboard." + key);
         if (k == null || k.method_1444() < 0) return null;
         return new TurtKeys.Combo(k.method_1444(), false, mods);
      } catch (RuntimeException e) {
         return null;
      }
   }

   public static void bind(String kit, TurtKeys.Combo c) {
      TurtModConfig cfg = TurtModClient.getConfig();
      if (cfg == null) return;
      if (c == null) cfg.misc.kitKeys.remove(kit);
      else cfg.misc.kitKeys.put(kit, c.encode());
      ConfigManager.save(cfg);
   }

   /** Once per tick: a kit key that was just pressed (exact modifiers) loads that kit. */
   public static void tick(class_310 mc) {
      TurtModConfig cfg = TurtModClient.getConfig();
      if (cfg == null || cfg.misc.kitKeys.isEmpty() || mc.field_1690 == null) return;
      int held = TurtKeys.heldMods();
      for (Map.Entry<String, String> e : cfg.misc.kitKeys.entrySet()) {
         TurtKeys.Combo c = TurtKeys.Combo.decode(e.getValue());
         boolean down = c.bound() && net.minecraft.class_3675.method_15987(mc.method_22683(), c.code());
         boolean was = WAS_DOWN.getOrDefault(e.getKey(), false);
         WAS_DOWN.put(e.getKey(), down);
         if (down && !was && held == c.mods() && mc.field_1755 == null && mc.field_1724 != null) {
            String err = KitManager.loadKit(e.getKey());
            mc.field_1724.method_7353(net.minecraft.class_2561.method_43470(err == null ? "Loading kit " + e.getKey() : "Kit " + e.getKey() + ": " + err), true);
         }
      }
   }
}
