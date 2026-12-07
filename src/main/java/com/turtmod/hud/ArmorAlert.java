package com.turtmod.hud;

import com.turtmod.config.TurtModConfig;
import net.minecraft.class_1109;
import net.minecraft.class_1304;
import net.minecraft.class_1799;
import net.minecraft.class_2960;
import net.minecraft.class_310;
import net.minecraft.class_7923;

/**
 * Armor durability alert (round 9, works like uku's Armor HUD; own code). Every tick each worn piece's damage is
 * compared with the last tick: when a piece LOSES durability while it is already under the warning %, a short
 * warning beep plays (so it beeps on every hit you take with weak armour, not just once), and that piece's warning
 * icon in the Armor HUD shakes for a moment. The first time a piece drops under the % you also get an action-bar line.
 */
public final class ArmorAlert {
   private static final class_1304[] SLOTS = {class_1304.field_6169, class_1304.field_6174, class_1304.field_6172, class_1304.field_6166};
   private static final boolean[] WARNED = new boolean[4];
   private static final int[] LAST_DAMAGE = {-1, -1, -1, -1};
   private static final long[] SHAKE_UNTIL = new long[4];
   private static final class_1799[] WORN = new class_1799[4];
   private static long lastBeep;
   private static final long SHAKE_MS = 450;

   private ArmorAlert() {
   }

   private static boolean low(class_1799 st, int threshold) {
      if (st.method_7960() || !st.method_7963()) return false;
      int max = Math.max(1, st.method_7936());
      return (max - st.method_7919()) * 100 / max <= threshold;
   }

   public static void tick(class_310 mc, TurtModConfig cfg) {
      if (cfg == null || !cfg.misc.enabled || !cfg.hud.movableArmorHud || mc.field_1724 == null) return;
      int threshold = Math.max(1, cfg.hud.armorHudWarningThresholdPercent);
      for (int i = 0; i < SLOTS.length; i++) {
         class_1799 st = mc.field_1724.method_6118(SLOTS[i]);
         WORN[i] = st;
         int damage = st.method_7960() || !st.method_7963() ? -1 : st.method_7919();
         boolean isLow = low(st, threshold);
         boolean lostDurability = damage >= 0 && LAST_DAMAGE[i] >= 0 && damage > LAST_DAMAGE[i];
         if (isLow && lostDurability) {
            SHAKE_UNTIL[i] = System.currentTimeMillis() + SHAKE_MS;
            if (cfg.hud.armorHudWarnSound) beep(mc, cfg);
         }
         if (isLow && !WARNED[i] && cfg.hud.armorHudWarnSound) {
            int max = Math.max(1, st.method_7936());
            int pct = (max - st.method_7919()) * 100 / max;
            mc.field_1724.method_7353(net.minecraft.class_2561.method_43470(st.method_7964().getString() + " is at " + pct + "%!")
               .method_27692(pct <= 10 ? net.minecraft.class_124.field_1061 : net.minecraft.class_124.field_1065), true);
         }
         WARNED[i] = isLow;
         LAST_DAMAGE[i] = damage;
      }
   }

   /** Sideways shake (GUI px) for a worn stack's warning icon: 0 when still, shake set to 0, or Reduced Motion. */
   public static float shakeFor(class_1799 stack, TurtModConfig cfg) {
      if (stack == null || cfg == null || cfg.hud.armorHudShake <= 0 || com.turtmod.ui.Motion.reduced()) return 0;
      for (int i = 0; i < 4; i++) {
         if (WORN[i] != stack) continue;
         long left = SHAKE_UNTIL[i] - System.currentTimeMillis();
         if (left <= 0) return 0;
         return (float) Math.sin(System.currentTimeMillis() / 22.0) * cfg.hud.armorHudShake * (left / (float) SHAKE_MS);
      }
      return 0;
   }

   private static void beep(class_310 mc, TurtModConfig cfg) {
      long now = System.currentTimeMillis();
      if (now - lastBeep < 120) return;   // several pieces hit at once = one beep
      lastBeep = now;
      try {
         float vol = Math.max(0, Math.min(100, cfg.hud.armorHudWarnVolume)) / 100f;
         // class_1109.method_4757(sound, pitch, volume)
         class_7923.field_41172.method_10223(class_2960.method_60656("block.note_block.bit"))
            .ifPresent(e -> mc.method_1483().method_4873(class_1109.method_4757(e.comp_349(), 1.9F, vol)));
      } catch (RuntimeException ignored) {
      }
   }
}
