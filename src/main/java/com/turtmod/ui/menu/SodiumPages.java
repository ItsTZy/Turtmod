package com.turtmod.ui.menu;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import net.minecraft.class_2561;
import net.minecraft.class_339;
import net.minecraft.class_357;
import net.minecraft.class_4185;
import net.minecraft.class_437;
import net.minecraft.class_5244;
import net.minecraft.class_7919;

/**
 * Sodium's video settings inside TurtMod Settings. Sodium (0.8) keeps its options as a plain tree (mods, pages,
 * groups, options: on/off, stepped numbers, choices) in {@code ConfigManager.CONFIG}. It is read by reflection, so
 * there is no hard dependency; each option becomes an ordinary vanilla button or slider, which TurtMod Settings
 * already draws in its own style. Changes are applied (and saved by Sodium) when you leave the page, like Sodium's
 * own Apply button. If anything is not what we expect, {@link #rows()} returns null and Sodium's own screen opens.
 */
public final class SodiumPages {
   private SodiumPages() {
   }

   private static final String P = "net.caffeinemc.mods.sodium.client.config.";

   public static boolean isSodiumScreen(class_437 s) {
      return s != null && s.getClass().getName().startsWith("net.caffeinemc.mods.sodium.");
   }

   private static Object config() throws ReflectiveOperationException {
      return Class.forName(P + "ConfigManager").getField("CONFIG").get(null);
   }

   private static Object call(Object o, String name, Object... args) throws ReflectiveOperationException {
      for (Method m : o.getClass().getMethods()) {
         if (m.getName().equals(name) && m.getParameterCount() == args.length) {
            m.setAccessible(true);
            return m.invoke(o, args);
         }
      }
      throw new NoSuchMethodException(o.getClass().getName() + "." + name);
   }

   /** Header strings and widget pairs ({@code class_339[2]}) for every Sodium option page, or null to fall back. */
   public static List<Object> rows() {
      try {
         Object cfg = config();
         if (cfg == null) return null;
         Class<?> boolC = Class.forName(P + "structure.BooleanOption");
         Class<?> intC = Class.forName(P + "structure.IntegerOption");
         Class<?> enumC = Class.forName(P + "structure.EnumOption");
         Class<?> pageC = Class.forName(P + "structure.OptionPage");
         List<Object> out = new ArrayList<>();
         for (Object mod : (Collection<?>) call(cfg, "getModOptions")) {
            String modName = String.valueOf(call(mod, "name"));
            for (Object page : (Collection<?>) call(mod, "pages")) {
               if (!pageC.isInstance(page)) continue;   // external pages (their own screens) are skipped
               String pageName = ((class_2561) call(page, "name")).getString();
               boolean headed = false;
               List<class_339> pending = new ArrayList<>();
               for (Object group : (Collection<?>) call(page, "groups")) {
                  for (Object opt : (Collection<?>) call(group, "options")) {
                     class_339 w = null;
                     if (boolC.isInstance(opt)) w = boolButton(cfg, opt);
                     else if (intC.isInstance(opt)) w = intSlider(cfg, opt);
                     else if (enumC.isInstance(opt)) w = enumButton(cfg, opt);
                     if (w == null) continue;
                     try {
                        if (!(Boolean) call(opt, "showControl")) continue;
                     } catch (ReflectiveOperationException ignored) {
                     }
                     w.field_22763 = (Boolean) call(opt, "isEnabled");
                     Object tip = call(opt, "getTooltip");
                     if (tip instanceof class_2561 tt) w.method_47400(class_7919.method_47407(tt));
                     pending.add(w);
                  }
               }
               if (pending.isEmpty()) continue;
               if (!headed) out.add(modName.equalsIgnoreCase("Sodium") ? pageName : modName + " · " + pageName);
               for (int i = 0; i < pending.size(); i += 2) out.add(new class_339[]{pending.get(i), i + 1 < pending.size() ? pending.get(i + 1) : null});
            }
         }
         return out.isEmpty() ? null : out;
      } catch (Throwable t) {
         com.turtmod.utils.TurtLogger.info("Sodium pages not readable, opening Sodium's screen: " + t);
         return null;
      }
   }

   /** Applies every changed Sodium option (Sodium saves its own file). */
   public static void apply() {
      try {
         Object cfg = config();
         if (cfg != null && (Boolean) call(cfg, "anyOptionChanged")) call(cfg, "applyAllOptions");
      } catch (Throwable t) {
         com.turtmod.utils.TurtLogger.info("Sodium apply failed: " + t);
      }
   }

   private static class_2561 name(Object opt) throws ReflectiveOperationException {
      return (class_2561) call(opt, "getName");
   }

   private static class_339 boolButton(Object cfg, Object opt) throws ReflectiveOperationException {
      class_2561 n = name(opt);
      boolean v = (Boolean) call(opt, "getValidatedValue");
      return class_4185.method_46430(class_5244.method_32700(n, class_5244.method_36134(v)), b -> {
         try {
            boolean nv = !(Boolean) call(opt, "getValidatedValue");
            call(opt, "modifyValue", nv);
            b.method_25355(class_5244.method_32700(n, class_5244.method_36134((Boolean) call(opt, "getValidatedValue"))));
         } catch (ReflectiveOperationException ignored) {
         }
      }).method_46434(0, 0, 150, 20).method_46431();
   }

   @SuppressWarnings({"unchecked", "rawtypes"})
   private static class_339 enumButton(Object cfg, Object opt) throws ReflectiveOperationException {
      class_2561 n = name(opt);
      Class<? extends Enum> ec = (Class<? extends Enum>) call(opt, "getEnumClass");
      Enum[] all = ec.getEnumConstants();
      Enum v = (Enum) call(opt, "getValidatedValue");
      return class_4185.method_46430(class_5244.method_32700(n, (class_2561) call(opt, "getElementName", v)), b -> {
         try {
            Enum cur = (Enum) call(opt, "getValidatedValue");
            for (int k = 1; k <= all.length; k++) {   // next allowed value
               Enum nx = all[(cur.ordinal() + k) % all.length];
               if ((Boolean) call(opt, "isValueAllowed", nx)) {
                  call(opt, "modifyValue", nx);
                  break;
               }
            }
            Enum now = (Enum) call(opt, "getValidatedValue");
            b.method_25355(class_5244.method_32700(n, (class_2561) call(opt, "getElementName", now)));
         } catch (ReflectiveOperationException ignored) {
         }
      }).method_46434(0, 0, 150, 20).method_46431();
   }

   private static class_339 intSlider(Object cfg, Object opt) throws ReflectiveOperationException {
      class_2561 n = name(opt);
      Object val = call(opt, "getSteppedValidator");
      int min = (Integer) call(val, "min"), max = (Integer) call(val, "max"), step = Math.max(1, (Integer) call(val, "step"));
      if (max <= min) return null;
      int v = (Integer) call(opt, "getValidatedValue");
      return new Slider(n, opt, min, max, step, v);
   }

   private static final class Slider extends class_357 {
      private final class_2561 n;
      private final Object opt;
      private final int min, max, step;

      Slider(class_2561 n, Object opt, int min, int max, int step, int v) {
         super(0, 0, 150, 20, class_2561.method_43473(), (v - min) / (double) (max - min));
         this.n = n;
         this.opt = opt;
         this.min = min;
         this.max = max;
         this.step = step;
         this.method_25346();
      }

      private int value() {
         int raw = (int) Math.round(this.min + this.field_22753 * (this.max - this.min));
         int v = this.min + Math.round((raw - this.min) / (float) this.step) * this.step;
         return Math.max(this.min, Math.min(this.max, v));
      }

      @Override
      protected void method_25346() {
         class_2561 shown;
         try {
            shown = (class_2561) call(this.opt, "formatValue", this.value());
         } catch (ReflectiveOperationException e) {
            shown = class_2561.method_43470(String.valueOf(this.value()));
         }
         this.method_25355(class_5244.method_32700(this.n, shown));
      }

      @Override
      protected void method_25344() {
         try {
            call(this.opt, "modifyValue", this.value());
         } catch (ReflectiveOperationException ignored) {
         }
      }
   }
}
