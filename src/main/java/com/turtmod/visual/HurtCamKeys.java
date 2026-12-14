package com.turtmod.visual;

import com.turtmod.TurtModClient;
import com.turtmod.config.ConfigManager;
import com.turtmod.config.TurtModConfig;
import net.minecraft.class_2561;
import net.minecraft.class_310;

/** Hurt Cam hotkeys (idea from BetterHurtCam): turn it on/off, or change Shake % by 10, with an action-bar note. */
public final class HurtCamKeys {
   private HurtCamKeys() {
   }

   public static void toggle() {
      TurtModConfig c = TurtModClient.getConfig();
      if (c == null) return;
      c.visual.hurtCamEnabled = !c.visual.hurtCamEnabled;
      ConfigManager.save(c);
      say("Hurt Cam " + (c.visual.hurtCamEnabled ? "on" : "off"));
   }

   public static void step(int by) {
      TurtModConfig c = TurtModClient.getConfig();
      if (c == null) return;
      c.visual.hurtCameraShakePercent = Math.max(0, Math.min(200, c.visual.hurtCameraShakePercent + by));
      ConfigManager.save(c);
      say("Hurt Cam shake: " + c.visual.hurtCameraShakePercent + "%");
   }

   /** Fullbright brighter / darker keys: 100% steps, shown on the action bar. */
   public static void fullbrightStep(int by) {
      TurtModConfig c = TurtModClient.getConfig();
      if (c == null) return;
      c.visual.fullbrightPercent = Math.max(0, Math.min(2000, c.visual.fullbrightPercent + by));
      ConfigManager.save(c);
      say("Fullbright: " + c.visual.fullbrightPercent + "%");
   }

   private static void say(String s) {
      class_310 mc = class_310.method_1551();
      if (mc.field_1724 != null) mc.field_1724.method_7353(class_2561.method_43470(s), true);
   }
}
