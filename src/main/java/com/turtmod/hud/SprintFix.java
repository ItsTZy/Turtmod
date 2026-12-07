package com.turtmod.hud;

import com.turtmod.config.TurtModConfig;
import com.turtmod.mixin.client.GameOptionsAccessor;
import net.minecraft.class_304;
import net.minecraft.class_310;
import net.minecraft.class_746;

/**
 * Sprint Fix: vanilla turns toggle-sprint / toggle-sneak off when you respawn or change dimension
 * (a new player object is made and the toggle keys are reset). We remember what was on while you were
 * alive in the world and switch it back on once the new player is in control again.
 * Options live on the Sprint Display page. Also: stop sneaking when flying, creative fly boost (singleplayer).
 */
public final class SprintFix {
   private static class_746 lastPlayer;
   private static boolean wantSprint, wantSneak, pending;

   private SprintFix() {
   }

   public static void tick(class_310 mc, TurtModConfig cfg) {
      if (mc.field_1687 == null || mc.field_1724 == null) {   // left the world: forget everything
         lastPlayer = null;
         wantSprint = wantSneak = pending = false;
         return;
      }
      if (!cfg.misc.enabled) return;
      class_746 p = mc.field_1724;
      extras(mc, cfg, p);
      if (!cfg.misc.sprintFix) return;
      if (p != lastPlayer) {                // respawn, dimension change or join
         if (lastPlayer != null) pending = wantSprint || wantSneak;
         lastPlayer = p;
      }
      if (mc.field_1755 != null || !p.method_5805()) return;   // screen open or dead: don't touch, don't record
      GameOptionsAccessor o = (GameOptionsAccessor) (Object) mc.field_1690;
      boolean sprintToggle = isOn(o.turtmod$getToggleSprint());
      boolean sneakToggle = cfg.misc.sprintFixSneak && isOn(o.turtmod$getToggleSneak());
      class_304 sprintKey = mc.field_1690.field_1867, sneakKey = mc.field_1690.field_1832;
      if (pending) {
         pending = false;
         // class_4666 (toggle key): setPressed(true) flips the toggle, so only call it while it is off
         if (wantSprint && sprintToggle && !sprintKey.method_1434()) sprintKey.method_23481(true);
         if (wantSneak && sneakToggle && !sneakKey.method_1434()) sneakKey.method_23481(true);
         return;
      }
      wantSprint = sprintToggle && sprintKey.method_1434();
      wantSneak = sneakToggle && sneakKey.method_1434();
   }

   private static boolean wasFlying, boosted;

   /** Stop toggle sneak when flight starts; creative fly boost while sprinting (integrated server only). */
   private static void extras(class_310 mc, TurtModConfig cfg, class_746 p) {
      boolean flying = p.method_31549().field_7479;
      if (cfg.misc.sprintUnsneakFlying && flying && !wasFlying) {
         GameOptionsAccessor o = (GameOptionsAccessor) (Object) mc.field_1690;
         if (isOn(o.turtmod$getToggleSneak()) && mc.field_1690.field_1832.method_1434()) mc.field_1690.field_1832.method_23481(true);
      }
      wasFlying = flying;
      boolean want = cfg.misc.sprintFlyBoost > 100 && flying && p.method_5624() && mc.method_1496();
      if (want) {
         p.method_31549().method_7248(0.05f * cfg.misc.sprintFlyBoost / 100f);
         boosted = true;
      } else if (boosted) {
         p.method_31549().method_7248(0.05f);
         boosted = false;
      }
   }

   private static boolean isOn(net.minecraft.class_7172<Boolean> opt) {
      try {
         Boolean v = opt.method_41753();
         return v != null && v;
      } catch (Throwable t) {
         return false;
      }
   }
}
