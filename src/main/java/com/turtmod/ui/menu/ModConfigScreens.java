package com.turtmod.ui.menu;

import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.minecraft.class_437;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

/**
 * Finds each installed mod's own settings screen for the Mods page. Mods declare it through the common "modmenu"
 * settings hook. When the mod that normally reads those hooks is installed, it is asked. When it isn't, TurtMod
 * generates the two small interfaces the hooks are written against (only then, so nothing ever clashes), loads every
 * mod's hook itself and asks it for the screen. A mod whose hook needs more than that is simply shown without Settings.
 */
public final class ModConfigScreens {
   private static final String API = "com/terraformersmc/modmenu/api/ModMenuApi";
   private static final String FACTORY = "com/terraformersmc/modmenu/api/ConfigScreenFactory";
   private static final String SCREEN = "Lnet/minecraft/class_437;";

   private static boolean loaded;
   private static final Map<String, Object> FACTORIES = new HashMap<>();   // mod id -> factory object
   private static Method create;
   // when the menu-API mod is installed
   private static Method mmHas, mmGet;

   private ModConfigScreens() {
   }

   private static final java.util.Set<String> BROKEN = new java.util.HashSet<>();   // settings that came back empty this session

   public static void markBroken(String id) {
      BROKEN.add(id);
   }

   public static boolean has(String id) {
      if (id.equals("turtmod")) return true;
      if (BROKEN.contains(id)) return false;
      load();
      if (mmHas != null) {
         try {
            return (Boolean) mmHas.invoke(null, id);
         } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            return false;
         }
      }
      return FACTORIES.containsKey(id);
   }

   /** The mod's settings screen, or null. */
   public static class_437 open(String id, class_437 parent) {
      if (id.equals("turtmod")) return new TurtMenuScreen(parent);
      load();
      try {
         if (mmGet != null) return (class_437) mmGet.invoke(null, id, parent);
         Object f = FACTORIES.get(id);
         if (f != null && create != null) return (class_437) create.invoke(f, parent);
      } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
         com.turtmod.utils.TurtLogger.error("Could not open settings for " + id + ": " + e);
      }
      return null;
   }

   private static synchronized void load() {
      if (loaded) return;
      loaded = true;
      FabricLoader fl = FabricLoader.getInstance();
      if (fl.isModLoaded("modmenu")) {
         try {
            Class<?> c = Class.forName("com.terraformersmc.modmenu.ModMenu");
            mmHas = c.getMethod("hasConfigScreen", String.class);
            mmGet = c.getMethod("getConfigScreen", String.class, class_437.class);
         } catch (ReflectiveOperationException | LinkageError ignored) {
            mmHas = mmGet = null;
         }
         return;
      }
      ClassLoader cl = ModConfigScreens.class.getClassLoader();
      try {
         Class.forName(API.replace('/', '.'), false, cl);   // something else already provides it
      } catch (ClassNotFoundException e) {
         if (!addShim(fl)) return;
      } catch (LinkageError e) {
         return;
      }
      try {
         create = Class.forName(FACTORY.replace('/', '.'), false, cl).getMethod("create", class_437.class);
      } catch (ReflectiveOperationException | LinkageError e) {
         return;
      }
      for (ModContainer mod : fl.getAllMods()) {
         if (mod.getMetadata().getId().equals("turtmod")) continue;
         java.util.List<?> eps;
         try {
            eps = ((net.fabricmc.loader.impl.metadata.LoaderModMetadata) mod.getMetadata()).getEntrypoints("modmenu");
         } catch (RuntimeException | LinkageError e) {
            continue;
         }
         if (eps == null) continue;
         for (Object ep : eps) {
            try {
               Method gv = ep.getClass().getMethod("getValue");
               gv.setAccessible(true);   // Fabric's entry class is package-private: a plain call is refused
               String value = (String) gv.invoke(ep);
               if (value.contains("::")) continue;   // field / method references: not supported here
               Object api = Class.forName(value, true, cl).getDeclaredConstructor().newInstance();
               Object own = call(api, "getModConfigScreenFactory");
               if (own != null) FACTORIES.putIfAbsent(mod.getMetadata().getId(), own);
               if (call(api, "getProvidedConfigScreenFactories") instanceof Map<?, ?> m) {
                  for (Map.Entry<?, ?> en : m.entrySet()) {
                     if (en.getKey() instanceof String k && en.getValue() != null) FACTORIES.putIfAbsent(k, en.getValue());
                  }
               }
            } catch (Throwable t) {   // a mod's hook that can't load without the real API: no Settings for it
               com.turtmod.utils.TurtLogger.info("Mods page: no settings for " + mod.getMetadata().getId() + ": " + t);
            }
         }
      }
      com.turtmod.utils.TurtLogger.info("Mods page: settings screens found for " + FACTORIES.keySet());
   }

   private static Object call(Object o, String name) throws ReflectiveOperationException {
      Method m = o.getClass().getMethod(name);
      m.setAccessible(true);
      return m.invoke(o);
   }

   /** Writes the two interfaces into a tiny jar and hands it to the game's class loader. */
   private static boolean addShim(FabricLoader fl) {
      try {
         Path dir = fl.getConfigDir().resolve("turtmod").resolve("cache");
         Files.createDirectories(dir);
         Path jar = dir.resolve("settings-hook-api.jar");
         try (var out = new java.util.jar.JarOutputStream(Files.newOutputStream(jar))) {
            out.putNextEntry(new java.util.jar.JarEntry(FACTORY + ".class"));
            out.write(factoryClass());
            out.closeEntry();
            out.putNextEntry(new java.util.jar.JarEntry(API + ".class"));
            out.write(apiClass());
            out.closeEntry();
         }
         net.fabricmc.loader.impl.launch.FabricLauncherBase.getLauncher().addToClassPath(jar);
         return true;
      } catch (Throwable t) {
         com.turtmod.utils.TurtLogger.error("Mods page: could not set up settings hooks: " + t);
         return false;
      }
   }

   /** {@code interface ConfigScreenFactory<S extends Screen> { S create(Screen parent); }} */
   private static byte[] factoryClass() {
      ClassWriter cw = new ClassWriter(0);
      cw.visit(Opcodes.V17, Opcodes.ACC_PUBLIC | Opcodes.ACC_INTERFACE | Opcodes.ACC_ABSTRACT, FACTORY,
         "<S:Lnet/minecraft/class_437;>Ljava/lang/Object;", "java/lang/Object", null);
      cw.visitAnnotation("Ljava/lang/FunctionalInterface;", true).visitEnd();
      cw.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_ABSTRACT, "create", "(" + SCREEN + ")" + SCREEN, "(" + SCREEN + ")TS;", null).visitEnd();
      cw.visitEnd();
      return cw.toByteArray();
   }

   /** {@code interface ModMenuApi} with default methods that return nothing. */
   private static byte[] apiClass() {
      ClassWriter cw = new ClassWriter(0);
      cw.visit(Opcodes.V17, Opcodes.ACC_PUBLIC | Opcodes.ACC_INTERFACE | Opcodes.ACC_ABSTRACT, API, null, "java/lang/Object", null);
      nullDefault(cw, "getModConfigScreenFactory", "()L" + FACTORY + ";");
      nullDefault(cw, "getProvidedConfigScreenFactories", "()Ljava/util/Map;");
      nullDefault(cw, "getProvidedUpdateCheckers", "()Ljava/util/Map;");
      MethodVisitor mv = cw.visitMethod(Opcodes.ACC_PUBLIC, "attachModpackBadges", "(Ljava/util/function/Consumer;)V", null, null);
      mv.visitCode();
      mv.visitInsn(Opcodes.RETURN);
      mv.visitMaxs(0, 2);
      mv.visitEnd();
      cw.visitEnd();
      return cw.toByteArray();
   }

   private static void nullDefault(ClassWriter cw, String name, String desc) {
      MethodVisitor mv = cw.visitMethod(Opcodes.ACC_PUBLIC, name, desc, null, null);
      mv.visitCode();
      mv.visitInsn(Opcodes.ACONST_NULL);
      mv.visitInsn(Opcodes.ARETURN);
      mv.visitMaxs(1, 1);
      mv.visitEnd();
   }
}
