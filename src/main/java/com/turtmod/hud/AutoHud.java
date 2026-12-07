package com.turtmod.hud;

import com.turtmod.config.TurtModConfig;
import net.minecraft.class_310;

/**
 * Auto HUD: TurtMod's HUDs fade to "idle opacity" while nothing is happening and come back the moment something does
 * (you take or deal damage, health / hunger / armour change, you switch slot, sprint, open a screen or hold Tab).
 * Only TurtMod's own HUDs (everything goes through CustomThemeRenderer.applyHudOpacity), never vanilla's.
 */
public final class AutoHud {
   private AutoHud() {
   }

   private static long lastActivity = System.currentTimeMillis();
   private static float factor = 1f;
   private static float lastHealth = -1, lastAbs = -1;
   private static int lastFood = -1, lastArmor = -1, lastSlot = -1;
   private static long lastFrame;

   public static void activity() {
      lastActivity = System.currentTimeMillis();
   }

   public static void tick(class_310 mc, TurtModConfig c) {
      if (c == null || !c.hud.autoHud || mc.field_1724 == null) {
         factor = 1f;
         return;
      }
      var p = mc.field_1724;
      float hp = p.method_6032(), abs = p.method_6067();
      int food = p.method_7344().method_7586(), armor = p.method_6096(), slot = p.method_31548().method_67532();
      boolean changed = hp != lastHealth || abs != lastAbs || food != lastFood || armor != lastArmor || slot != lastSlot;
      lastHealth = hp; lastAbs = abs; lastFood = food; lastArmor = armor; lastSlot = slot;
      if (changed || p.method_5624() || p.field_6235 > 0 || mc.field_1755 != null || mc.field_1690.field_1907.method_1434()) activity();
   }

   /** 1 = fully shown, down to the idle opacity. Eased per frame so it fades instead of popping. */
   public static float factor(TurtModConfig c) {
      if (c == null || !c.hud.autoHud) return 1f;
      long now = System.currentTimeMillis();
      float dt = lastFrame == 0 ? 0 : Math.min(0.1f, (now - lastFrame) / 1000f);
      lastFrame = now;
      boolean idle = now - lastActivity > Math.max(1, c.hud.autoHudSeconds) * 1000L;
      float target = idle ? Math.max(0, Math.min(100, c.hud.autoHudIdlePercent)) / 100f : 1f;
      if (com.turtmod.ui.Motion.reduced()) factor = target;
      else factor += (target - factor) * Math.min(1f, dt * (idle ? 2.5f : 12f));
      return factor;
   }
}
