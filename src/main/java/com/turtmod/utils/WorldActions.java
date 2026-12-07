package com.turtmod.utils;

import java.io.IOException;
import java.nio.file.Path;
import net.minecraft.class_2561;
import net.minecraft.class_310;
import net.minecraft.class_32;
import net.minecraft.class_34;
import net.minecraft.class_437;
import net.minecraft.class_5218;
import net.minecraft.class_5244;

/**
 * Play / edit / recreate / delete / create a singleplayer world, using exactly the calls vanilla's world list makes
 * (class_528's entry: method_20164 play, method_20171 edit, method_20173 recreate, method_20169 + method_33685 delete).
 * Every action comes back to {@code back} when it's done or cancelled.
 */
public final class WorldActions {
   private WorldActions() {
   }

   public static void play(class_310 mc, class_34 w, class_437 back) {
      if (!w.method_54552()) return;   // locked / unsupported: vanilla greys these out too
      if (w instanceof class_34.class_8578) {   // symlink warning, like vanilla
         mc.method_1507(net.minecraft.class_8669.method_52748(() -> mc.method_1507(back)));
         return;
      }
      mc.method_41735().method_57784(w.method_248(), () -> mc.method_1507(back));
   }

   public static void create(class_310 mc, class_437 back) {
      net.minecraft.class_525.method_31130(mc, () -> mc.method_1507(back));
   }

   public static void delete(class_310 mc, class_34 w, class_437 back, Runnable after) {
      mc.method_1507(new net.minecraft.class_410(ok -> {
         if (ok) {
            mc.method_1507(new net.minecraft.class_435(true));
            String id = w.method_248();
            try (class_32.class_5143 s = mc.method_1586().method_27002(id)) {
               s.method_27015();
            } catch (IOException e) {
               net.minecraft.class_370.method_27025(mc, id);
               TurtLogger.error("Failed to delete world " + id + ": " + e);
            }
            if (after != null) after.run();
         }
         mc.method_1507(back);
      }, class_2561.method_43471("selectWorld.deleteQuestion"), class_2561.method_43469("selectWorld.deleteWarning", w.method_252()),
         class_2561.method_43471("selectWorld.deleteButton"), class_5244.field_24335));
   }

   /** Vanilla's Edit World screen (rename, backups, open folder, optimize). */
   public static void edit(class_310 mc, class_34 w, class_437 back) {
      mc.method_29970(new net.minecraft.class_424(class_2561.method_43471("selectWorld.data_read")));
      String id = w.method_248();
      class_32.class_5143 session;
      try {
         session = mc.method_1586().method_52236(id);
      } catch (IOException e) {
         net.minecraft.class_370.method_27023(mc, id);
         mc.method_1507(back);
         return;
      } catch (net.minecraft.class_8579 e) {
         mc.method_1507(net.minecraft.class_8669.method_52748(() -> mc.method_1507(back)));
         return;
      }
      try {
         mc.method_1507(net.minecraft.class_524.method_54599(mc, session, ok -> {
            session.method_54532();
            mc.method_1507(back);
         }));
      } catch (IOException | net.minecraft.class_8909 | net.minecraft.class_8911 e) {
         session.method_54532();
         net.minecraft.class_370.method_27023(mc, id);
         mc.method_1507(back);
      }
   }

   /** Vanilla's "Re-Create": a new world with the same settings. */
   public static void recreate(class_310 mc, class_34 w, class_437 back) {
      mc.method_29970(new net.minecraft.class_424(class_2561.method_43471("selectWorld.data_read")));
      try (class_32.class_5143 s = mc.method_1586().method_52236(w.method_248())) {
         var pair = mc.method_41735().method_45696(s);
         net.minecraft.class_1940 info = pair.getFirst();
         net.minecraft.class_7193 gen = pair.getSecond();
         Path path = net.minecraft.class_525.method_29685(s.method_27010(class_5218.field_24186), mc);
         gen.method_60345();
         Runnable done = () -> mc.method_1507(back);
         if (gen.comp_616().method_28035()) {
            mc.method_1507(new net.minecraft.class_410(ok -> mc.method_1507(ok ? net.minecraft.class_525.method_40212(mc, done, info, gen, path) : back),
               class_2561.method_43471("selectWorld.recreate.customized.title"), class_2561.method_43471("selectWorld.recreate.customized.text"),
               class_5244.field_24338, class_5244.field_24335));
         } else {
            mc.method_1507(net.minecraft.class_525.method_40212(mc, done, info, gen, path));
         }
      } catch (net.minecraft.class_8579 e) {
         mc.method_1507(net.minecraft.class_8669.method_52748(() -> mc.method_1507(back)));
      } catch (Exception e) {
         TurtLogger.error("Unable to recreate world: " + e);
         mc.method_1507(new net.minecraft.class_403(() -> mc.method_1507(back), class_2561.method_43471("selectWorld.recreate.error.title"),
            class_2561.method_43471("selectWorld.recreate.error.text")));
      }
   }
}
