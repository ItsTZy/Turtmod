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
 * Slot Lock: lock inventory / hotbar / offhand slots so their items can't be dropped, moved, swapped, shift-clicked,
 * dragged over or pulled out by a double-click. Lock with Alt + click, or the lock key (hover a slot in a container,
 * or press it in game to lock the slot you're holding). Saved per server. Ideas from Locked In Slots, Slot Shield,
 * ItemLocks (own code).
 */
public final class SlotLock {
   private SlotLock() {
   }

   public static TurtModConfig active() {
      TurtModConfig c = TurtModClient.getConfig();
      return c != null && c.misc.enabled && c.hud.slotLockEnabled ? c : null;
   }

   private static Object keyFor;
   private static String keyCached = "singleplayer";

   /** Asked for every slot every frame while a container is open: lower-cased once per server, not per call. */
   private static String serverKey(class_310 mc) {
      String addr = mc.method_1558() != null ? mc.method_1558().field_3761 : null;
      if (addr != keyFor) {
         keyFor = addr;
         keyCached = addr != null ? addr.toLowerCase(java.util.Locale.ROOT) : "singleplayer";
      }
      return keyCached;
   }

   private static List<Integer> locks(TurtModConfig c, class_310 mc, boolean create) {
      List<Integer> l = c.visual.lockedSlots.get(serverKey(mc));
      if (l == null && create) {
         l = new ArrayList<>();
         c.visual.lockedSlots.put(serverKey(mc), l);
      }
      return l;
   }

   /** Player-inventory index of a screen slot, or -1 when it isn't one of your own slots. */
   public static int invIndex(class_1735 slot) {
      return slot != null && slot.field_7871 instanceof class_1661 ? slot.method_34266() : -1;
   }

   public static boolean isLocked(int invIndex) {
      TurtModConfig c = active();
      if (c == null || invIndex < 0) return false;
      List<Integer> l = locks(c, class_310.method_1551(), false);
      return l != null && !l.isEmpty() && l.contains(invIndex);
   }

   public static void toggleLock(int invIndex) {
      TurtModConfig c = active();
      if (c == null || invIndex < 0) return;
      List<Integer> l = locks(c, class_310.method_1551(), true);
      if (!l.remove((Integer) invIndex)) l.add(invIndex);
      ConfigManager.save(c);
      if (c.hud.slotLockSound) {
         class_310.method_1551().method_1483().method_4873(net.minecraft.class_1109.method_4758(
            net.minecraft.class_3417.field_15015.comp_349(), l.contains(invIndex) ? 1.4f : 0.8f));
      }
   }

   /** Small padlock in the slot's top-right corner. */
   public static void drawLock(class_332 ctx, int x, int y) {
      int lx = x + 10, ly = y;
      int c = 0xFFFFD54A, d = 0xFF000000;
      ctx.method_25294(lx, ly + 3, lx + 6, ly + 7, d);
      ctx.method_25294(lx + 1, ly + 4, lx + 5, ly + 6, c);
      ctx.method_25294(lx + 1, ly, lx + 5, ly + 1, d);
      ctx.method_25294(lx + 1, ly, lx + 2, ly + 4, d);
      ctx.method_25294(lx + 4, ly, lx + 5, ly + 4, d);
   }
}
