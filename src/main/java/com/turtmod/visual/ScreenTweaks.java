package com.turtmod.visual;

import com.turtmod.TurtModClient;
import com.turtmod.config.ConfigManager;
import com.turtmod.config.TurtModConfig;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.class_1661;
import net.minecraft.class_1735;
import net.minecraft.class_310;
import net.minecraft.class_332;

/**
 * Screen Tweaks (ideas from Better Screens, Confirm Disconnect, Numerical Enchantments, Lock Slot mods; own code):
 * confirm before leaving, click outside a container to close it, keep the cursor where it was when one container
 * opens right after another, the server can't close your chat, container dim / label colors, hide the recipe book
 * button, enchant levels as numbers, and slot locking (Alt+click a slot in your inventory).
 */
public final class ScreenTweaks {
   private ScreenTweaks() {
   }

   public static TurtModConfig active() {
      TurtModConfig c = TurtModClient.getConfig();
      return c != null && c.misc.enabled && c.visual.screenTweaks ? c : null;   // Inventory & Menus module
   }

   public static boolean on(java.util.function.Predicate<TurtModConfig.Visual> option) {
      TurtModConfig c = active();
      return c != null && option.test(c.visual);
   }

   // ------------------------------------------------------------------ slot lock: moved to SlotLock (own module)

   public static int invIndex(class_1735 slot) {
      return SlotLock.invIndex(slot);
   }

   public static boolean isLocked(int invIndex) {
      return SlotLock.isLocked(invIndex);
   }

   // ------------------------------------------------------------------ keep cursor between containers

   public static long lastContainerClose;
   public static double lastMouseX, lastMouseY;

   public static void onContainerClosed(class_310 mc) {
      lastContainerClose = System.currentTimeMillis();
      lastMouseX = mc.field_1729.method_1603();
      lastMouseY = mc.field_1729.method_1604();
   }

   public static boolean keepCursorNow() {
      return on(v -> v.screenKeepCursor) && System.currentTimeMillis() - lastContainerClose < 600;
   }
}
