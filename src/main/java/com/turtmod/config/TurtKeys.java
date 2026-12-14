package com.turtmod.config;

import com.turtmod.TurtModClient;
import com.turtmod.config.TurtModConfigScreenFactory.ModuleKind;
import com.turtmod.ui.menu.MenuModules;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.class_2561;
import net.minecraft.class_304;
import net.minecraft.class_310;
import net.minecraft.class_3675;
import org.lwjgl.glfw.GLFW;

/**
 * Every TurtMod key in one place: the vanilla-registered ones (zoom, freelook, open menu, ...) plus a toggle key
 * for every module with an on/off switch. Adds Shift/Ctrl/Alt combos, conflict checks and labels.
 *
 * <p>Module toggle keys are NOT vanilla bindings (so Controls doesn't get 50 rows); they're polled here.
 * Vanilla-backed keys keep their key in options.txt; only their modifier lives in our config, so removing
 * the mod never breaks options.txt.
 */
public final class TurtKeys {
   public static final int SHIFT = 1, CTRL = 2, ALT = 4;
   private static class_304.class_11900 category;

   /** The one "TurtMod" category in vanilla Controls (a category id can only be registered once). */
   public static class_304.class_11900 category() {
      if (category == null) {
         category = class_304.class_11900.method_74698(net.minecraft.class_2960.method_60655("turtmod", "main"));
      }
      return category;
   }

   /** A key (keyboard code or mouse button) plus required modifiers. code < 0 = unbound. */
   public record Combo(int code, boolean mouse, int mods) {
      public static final Combo NONE = new Combo(-1, false, 0);

      public boolean bound() {
         return this.code >= 0;
      }

      public String encode() {
         return this.bound() ? (this.mouse ? "m:" : "k:") + this.code + ":" + this.mods : "none";
      }

      /** Parsed once per distinct text: every bound key is read every tick. */
      private static final java.util.Map<String, Combo> DECODED = new java.util.concurrent.ConcurrentHashMap<>();

      public static Combo decode(String s) {
         if (s == null || !s.contains(":")) return NONE;
         Combo hit = DECODED.get(s);
         if (hit != null) return hit;
         Combo c = parse(s);
         if (DECODED.size() < 512) DECODED.put(s, c);
         return c;
      }

      private static Combo parse(String s) {
         try {
            String[] p = s.split(":");
            return new Combo(Integer.parseInt(p[1]), p[0].equals("m"), p.length > 2 ? Integer.parseInt(p[2]) : 0);
         } catch (RuntimeException e) {
            return NONE;
         }
      }

      public class_3675.class_306 key() {
         if (!this.bound()) return class_3675.field_16237;
         return (this.mouse ? class_3675.class_307.field_1672 : class_3675.class_307.field_1668).method_1447(this.code);
      }

      public String label() {
         if (!this.bound()) return "Not bound";
         StringBuilder b = new StringBuilder();
         if ((this.mods & CTRL) != 0) b.append("Ctrl + ");
         if ((this.mods & SHIFT) != 0) b.append("Shift + ");
         if ((this.mods & ALT) != 0) b.append("Alt + ");
         return b.append(this.key().method_27445().getString()).toString();
      }
   }

   /** One rebindable key. */
   public abstract static class Entry {
      public final String id, group;

      Entry(String id, String group) {
         this.id = id;
         this.group = group;
      }

      public abstract String name();

      public abstract Combo get();

      public abstract Combo def();

      public abstract void set(Combo c);
   }

   /** A key registered with vanilla (shows in Controls too). */
   public static final class VanillaEntry extends Entry {
      public final class_304 binding;
      private final int defMods;

      VanillaEntry(class_304 binding, String group, int defMods) {
         super(binding.method_1431(), group);
         this.binding = binding;
         this.defMods = defMods;
      }

      @Override
      public String name() {
         return class_2561.method_43471(this.binding.method_1431()).getString();
      }

      @Override
      public Combo get() {
         class_3675.class_306 k = KeyBindingHelper.getBoundKeyOf(this.binding);
         if (k == null || k.method_1444() < 0 || k.equals(class_3675.field_16237)) return Combo.NONE;
         return new Combo(k.method_1444(), k.method_1442() == class_3675.class_307.field_1672, mods(this.id, this.defMods));
      }

      @Override
      public Combo def() {
         class_3675.class_306 k = this.binding.method_1429();
         if (k == null || k.method_1444() < 0) return Combo.NONE;
         return new Combo(k.method_1444(), k.method_1442() == class_3675.class_307.field_1672, this.defMods);
      }

      @Override
      public void set(Combo c) {
         this.binding.method_1422(c.key());
         class_304.method_1426();
         class_310 mc = class_310.method_1551();
         if (mc != null && mc.field_1690 != null) mc.field_1690.method_1640();
         TurtModConfig cfg = TurtModClient.getConfig();
         if (cfg != null) {
            cfg.misc.keyMods.put(this.id, c.bound() ? c.mods() : 0);
            ConfigManager.save(cfg);
         }
      }

      /** Held right now, including its modifiers (for hold keys like zoom/freelook). */
      public boolean held() {
         return this.binding.method_1434() && modsHeld(mods(this.id, this.defMods), this.get());
      }
   }

   /** A module's on/off toggle key (TurtMod-only, polled every tick). */
   public static final class ModuleEntry extends Entry {
      public final MenuModules.Module module;
      boolean wasDown;

      ModuleEntry(MenuModules.Module module) {
         super("module." + module.kind().name().toLowerCase(Locale.ROOT), module.title());
         this.module = module;
      }

      @Override
      public String name() {
         return "Toggle " + this.module.title();
      }

      @Override
      public Combo get() {
         TurtModConfig cfg = TurtModClient.getConfig();
         return cfg == null ? Combo.NONE : Combo.decode(cfg.misc.moduleKeys.get(this.id));
      }

      @Override
      public Combo def() {
         return Combo.NONE;
      }

      @Override
      public void set(Combo c) {
         TurtModConfig cfg = TurtModClient.getConfig();
         if (cfg == null) return;
         if (c.bound()) cfg.misc.moduleKeys.put(this.id, c.encode());
         else cfg.misc.moduleKeys.remove(this.id);
         ConfigManager.save(cfg);
      }
   }

   /** A Minecraft (or other mod's) Controls key, editable from TurtMod's Keys page and keyboard map.
    *  Vanilla ignores Ctrl/Shift/Alt, so these never carry modifiers. */
   public static final class GameEntry extends Entry {
      public final class_304 binding;

      GameEntry(class_304 binding, String group) {
         super(binding.method_1431(), group);
         this.binding = binding;
      }

      @Override
      public String name() {
         return class_2561.method_43471(this.binding.method_1431()).getString();
      }

      @Override
      public Combo get() {
         class_3675.class_306 k = KeyBindingHelper.getBoundKeyOf(this.binding);
         if (k == null || k.method_1444() < 0 || k.equals(class_3675.field_16237)) return Combo.NONE;
         return new Combo(k.method_1444(), k.method_1442() == class_3675.class_307.field_1672, 0);
      }

      @Override
      public Combo def() {
         class_3675.class_306 k = this.binding.method_1429();
         if (k == null || k.method_1444() < 0 || k.equals(class_3675.field_16237)) return Combo.NONE;
         return new Combo(k.method_1444(), k.method_1442() == class_3675.class_307.field_1672, 0);
      }

      @Override
      public void set(Combo c) {
         this.binding.method_1422(c.bound() ? new Combo(c.code(), c.mouse(), 0).key() : class_3675.field_16237);
         class_304.method_1426();
         class_310 mc = class_310.method_1551();
         if (mc != null && mc.field_1690 != null) mc.field_1690.method_1640();
      }
   }

   private static final List<VanillaEntry> VANILLA = new ArrayList<>();
   private static final Map<class_304, VanillaEntry> BY_BINDING = new HashMap<>();
   private static List<ModuleEntry> modules;

   private TurtKeys() {
   }

   /** Called once per vanilla-registered TurtMod key. */
   public static class_304 register(class_304 binding, String group) {
      VanillaEntry e = new VanillaEntry(binding, group, 0);
      VANILLA.add(e);
      BY_BINDING.put(binding, e);
      return binding;
   }

   public static VanillaEntry of(class_304 binding) {
      return BY_BINDING.get(binding);
   }

   public static List<ModuleEntry> moduleEntries() {
      if (modules == null) {
         List<ModuleEntry> out = new ArrayList<>();
         for (MenuModules.Module m : MenuModules.all()) {
            if (m.hasSwitch()) out.add(new ModuleEntry(m));
         }
         modules = out;
      }
      return modules;
   }

   public static ModuleEntry moduleEntry(ModuleKind kind) {
      for (ModuleEntry e : moduleEntries()) {
         if (e.module.kind() == kind) return e;
      }
      return null;
   }

   /** Every TurtMod key, grouped: vanilla-backed first, then module toggles. */
   public static List<Entry> all() {
      List<Entry> out = new ArrayList<>(VANILLA);
      out.addAll(moduleEntries());
      return out;
   }

   /** Every Controls key that is not TurtMod's own (Minecraft + other mods), in Controls order, F3 keys skipped. */
   public static List<GameEntry> gameEntries() {
      List<GameEntry> out = new ArrayList<>();
      class_310 mc = class_310.method_1551();
      if (mc == null || mc.field_1690 == null) return out;
      class_304[] all = mc.field_1690.field_1839.clone();
      java.util.Arrays.sort(all);
      for (class_304 b : all) {
         if (BY_BINDING.containsKey(b) || isDebugKey(b)) continue;
         class_304.class_11900 cat = b.method_1423();
         String group = cat == null ? "Minecraft"
            : "minecraft".equals(cat.comp_4879().method_12836()) ? "Minecraft: " + cat.method_74697().getString()
            : cat.method_74697().getString();   // another mod's own category name
         out.add(new GameEntry(b, group));
      }
      return out;
   }

   /** TurtMod keys first, then every Minecraft / other-mod key. */
   public static List<Entry> everything() {
      List<Entry> out = new ArrayList<>(VANILLA);   // TurtMod's own keys, then Minecraft's, then module toggles
      out.addAll(gameEntries());
      out.addAll(moduleEntries());
      return out;
   }

   /** All entries (TurtMod + Minecraft) grouped by their group label (insertion order). */
   public static Map<String, List<Entry>> grouped() {
      Map<String, List<Entry>> map = new LinkedHashMap<>();
      for (Entry e : everything()) map.computeIfAbsent(e.group, g -> new ArrayList<>()).add(e);
      return map;
   }

   static int mods(String id, int def) {
      TurtModConfig cfg = TurtModClient.getConfig();
      if (cfg == null) return def;
      Integer m = cfg.misc.keyMods.get(id);
      return m == null ? def : m;
   }

   // ------------------------------------------------------------------ input state

   public static boolean isModifierKey(int code) {
      return code == GLFW.GLFW_KEY_LEFT_SHIFT || code == GLFW.GLFW_KEY_RIGHT_SHIFT
         || code == GLFW.GLFW_KEY_LEFT_CONTROL || code == GLFW.GLFW_KEY_RIGHT_CONTROL
         || code == GLFW.GLFW_KEY_LEFT_ALT || code == GLFW.GLFW_KEY_RIGHT_ALT;
   }

   private static boolean down(int code) {
      class_310 mc = class_310.method_1551();
      return mc != null && class_3675.method_15987(mc.method_22683(), code);
   }

   /** The Shift/Ctrl/Alt bitmask held right now. */
   public static int heldMods() {
      int m = 0;
      if (down(GLFW.GLFW_KEY_LEFT_SHIFT) || down(GLFW.GLFW_KEY_RIGHT_SHIFT)) m |= SHIFT;
      if (down(GLFW.GLFW_KEY_LEFT_CONTROL) || down(GLFW.GLFW_KEY_RIGHT_CONTROL)) m |= CTRL;
      if (down(GLFW.GLFW_KEY_LEFT_ALT) || down(GLFW.GLFW_KEY_RIGHT_ALT)) m |= ALT;
      return m;
   }

   /** Converts GLFW event modifier bits (shift=1, ctrl=2, alt=4) to ours (same layout). */
   public static int fromGlfw(int glfwMods) {
      return glfwMods & (SHIFT | CTRL | ALT);
   }

   /**
    * True when {@code required} modifiers are held. A combo whose main key is itself a modifier (e.g. freelook
    * on Left Alt) ignores that modifier, so it still works.
    */
   static boolean modsHeld(int required, Combo combo) {
      if (required == 0) return true;
      int held = heldMods();
      if (combo != null && !combo.mouse() && isModifierKey(combo.code())) held |= required;
      return (held & required) == required;
   }

   /** For press-type vanilla keys: true when the press should count (its modifiers are held). */
   public static boolean accept(class_304 binding) {
      VanillaEntry e = BY_BINDING.get(binding);
      if (e == null) return true;
      Combo c = e.get();
      return modsHeld(c.mods(), c);
   }

   /** Hold-type check: pressed and modifiers held. */
   public static boolean held(class_304 binding) {
      VanillaEntry e = BY_BINDING.get(binding);
      return e != null ? e.held() : binding.method_1434();
   }

   private static boolean physicallyDown(Combo c) {
      if (!c.bound()) return false;
      if (c.mouse()) {
         class_310 mc = class_310.method_1551();
         return mc != null && GLFW.glfwGetMouseButton(mc.method_22683().method_4490(), c.code()) == GLFW.GLFW_PRESS;
      }
      return down(c.code());
   }

   /** Polls module toggle keys. Most specific combo wins: with Ctrl held, Ctrl+H fires, plain H does not. */
   public static void tick(class_310 mc) {
      TurtModConfig cfg = TurtModClient.getConfig();
      if (cfg != null && !cfg.misc.keysMigratedR4 && mc.field_1690 != null) {
         cfg.misc.keysMigratedR4 = true;
         migrateOpenMenuKey();
         ConfigManager.save(cfg);
      }
      if (cfg == null || cfg.misc.moduleKeys.isEmpty()) {
         for (ModuleEntry e : moduleEntries()) e.wasDown = false;
         return;
      }
      List<ModuleEntry> fresh = null;   // created only on a key press (nothing allocated on a normal tick)
      for (ModuleEntry e : moduleEntries()) {
         Combo c = e.get();
         boolean d = physicallyDown(c);
         if (d && !e.wasDown && mc.field_1755 == null && mc.field_1724 != null) {
            if (fresh == null) fresh = new ArrayList<>();
            fresh.add(e);
         }
         e.wasDown = d;
      }
      if (fresh == null) return;
      int held = heldMods();
      // best (most modifiers) matching combo per key code
      Map<String, Integer> best = new HashMap<>();
      for (ModuleEntry e : fresh) {
         Combo c = e.get();
         if ((held & c.mods()) != c.mods()) continue;
         best.merge(c.code() + ":" + c.mouse(), Integer.bitCount(c.mods()), Math::max);
      }
      for (ModuleEntry e : fresh) {
         Combo c = e.get();
         if ((held & c.mods()) != c.mods()) continue;
         Integer b = best.get(c.code() + ":" + c.mouse());
         if (b == null || Integer.bitCount(c.mods()) != b) continue;
         boolean v = !e.module.isOn();
         e.module.setOn(v);
         ConfigManager.save(cfg);
         com.turtmod.hud.ModuleToastFeature.notifyKey(e.module.title(), v);
      }
   }

   /** Older versions opened the menu on C, the same key as Zoom. Move it to Right Shift if it still clashes. */
   private static void migrateOpenMenuKey() {
      VanillaEntry menu = null, zoom = null;
      for (VanillaEntry e : VANILLA) {
         if (e.id.equals("key.turtmod.open_config")) menu = e;
         if (e.id.equals("key.turtmod.zoom")) zoom = e;
      }
      if (menu != null && zoom != null && menu.get().bound() && menu.get().equals(zoom.get())) {
         menu.set(menu.def());
      }
   }

   // ------------------------------------------------------------------ conflicts

   /** F3 + key debug actions (Copy Location, Debug Crash, ...) only fire with F3 held, so they never really clash. */
   private static boolean isDebugKey(class_304 b) {
      class_304.class_11900 cat = b.method_1423();
      return cat != null && cat.comp_4879().method_12832().contains("debug");
   }

   /** True when another (non-debug) Controls binding uses the same key as {@code b}. */
   public static boolean clashesInControls(class_304 b) {
      class_310 mc = class_310.method_1551();
      if (mc == null || mc.field_1690 == null || b.method_1415() || isDebugKey(b)) return false;
      class_3675.class_306 k = KeyBindingHelper.getBoundKeyOf(b);
      for (class_304 o : mc.field_1690.field_1839) {
         if (o != b && !o.method_1415() && !isDebugKey(o) && k.equals(KeyBindingHelper.getBoundKeyOf(o))) return true;
      }
      return false;
   }

   /** Unbinds every other key (TurtMod or vanilla) that uses exactly this combo. */
   public static void unbindOthers(Entry self, Combo c) {
      if (c == null || !c.bound()) return;
      for (Entry e : all()) {
         if (e != self && (self == null || !e.id.equals(self.id)) && c.equals(e.get())) e.set(Combo.NONE);
      }
      class_310 mc = class_310.method_1551();
      if (mc != null && mc.field_1690 != null && c.mods() == 0) {
         class_3675.class_306 k = c.key();
         for (class_304 b : mc.field_1690.field_1839) {
            if (BY_BINDING.containsKey(b) || isDebugKey(b)) continue;
            if (k.equals(KeyBindingHelper.getBoundKeyOf(b))) b.method_1422(class_3675.field_16237);
         }
         class_304.method_1426();
         mc.field_1690.method_1640();
      }
   }

   /** Who uses each combo: built once per Keys-page rebuild instead of a full scan per row (was O(n²) per keystroke). */
   public static final class ComboIndex {
      private final java.util.Map<Combo, List<Object[]>> users = new java.util.HashMap<>();   // {id or null, name}
      private final java.util.Map<Integer, List<String>> vanillaByKey = new java.util.HashMap<>();

      public ComboIndex() {
         for (Entry e : all()) {
            Combo c = e.get();
            if (c.bound()) users.computeIfAbsent(c, k -> new ArrayList<>()).add(new Object[]{e.id, e.name(), true});
         }
         class_310 mc = class_310.method_1551();
         if (mc != null && mc.field_1690 != null) {
            for (class_304 b : mc.field_1690.field_1839) {
               if (BY_BINDING.containsKey(b) || isDebugKey(b) || b.method_1415()) continue;
               class_3675.class_306 k = KeyBindingHelper.getBoundKeyOf(b);
               if (k == null) continue;
               String name = class_2561.method_43471(b.method_1431()).getString();
               boolean mouse = k.method_1442() == class_3675.class_307.field_1672;
               users.computeIfAbsent(new Combo(k.method_1444(), mouse, 0), x -> new ArrayList<>()).add(new Object[]{b.method_1431(), name, false});
               vanillaByKey.computeIfAbsent((mouse ? 100000 : 0) + k.method_1444(), x -> new ArrayList<>()).add(name);
            }
         }
      }

      /** Other keys on exactly this combo. */
      public List<String> conflicts(Entry self, Combo c) {
         List<String> out = new ArrayList<>();
         if (c == null || !c.bound()) return out;
         for (Object[] u : users.getOrDefault(c, List.of())) {
            if (u[0] != null && self != null && u[0].equals(self.id)) continue;
            out.add((String) u[1]);
         }
         return out;
      }

      /** Everything bound to this keyboard key (any modifiers): {name with combo label, isTurtMod}. */
      public List<Object[]> onKey(int code) {
         List<Object[]> out = new ArrayList<>();
         for (java.util.Map.Entry<Combo, List<Object[]>> e : users.entrySet()) {
            if (e.getKey().mouse() || e.getKey().code() != code) continue;
            for (Object[] u : e.getValue()) out.add(new Object[]{(e.getKey().mods() != 0 ? e.getKey().label() + "  " : "") + u[1], u[2]});
         }
         return out;
      }

      /** Vanilla keys on the same base key as a Ctrl/Shift/Alt combo: vanilla ignores modifiers, so both fire. */
      public List<String> overlaps(Combo c) {
         if (c == null || !c.bound() || c.mods() == 0) return List.of();
         return vanillaByKey.getOrDefault((c.mouse() ? 100000 : 0) + c.code(), List.of());
      }
   }

   /** Names of other keys that use the same combo (TurtMod keys and vanilla Controls keys). */
   public static List<String> conflicts(Entry self, Combo c) {
      List<String> out = new ArrayList<>();
      if (c == null || !c.bound()) return out;
      for (Entry e : all()) {
         if (e == self || (self != null && e.id.equals(self.id))) continue;
         if (c.equals(e.get())) out.add(e.name());
      }
      class_310 mc = class_310.method_1551();
      if (mc != null && mc.field_1690 != null) {
         class_3675.class_306 k = c.key();
         for (class_304 b : mc.field_1690.field_1839) {
            if (BY_BINDING.containsKey(b) || isDebugKey(b)) continue;
            if (self instanceof GameEntry g && g.binding == b) continue;
            class_3675.class_306 bk = KeyBindingHelper.getBoundKeyOf(b);
            if (bk != null && bk.equals(k) && c.mods() == 0) {
               out.add(class_2561.method_43471(b.method_1431()).getString());
            }
         }
      }
      return out;
   }
}
