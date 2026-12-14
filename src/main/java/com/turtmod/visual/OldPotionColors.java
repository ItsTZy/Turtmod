package com.turtmod.visual;

import com.turtmod.TurtModClient;
import com.turtmod.config.TurtModConfig;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Map;
import net.minecraft.class_1291;
import net.minecraft.class_2960;
import net.minecraft.class_7923;

/** The status-effect colours from before 1.19.4 (old MobEffects constants), for "Old Potion Colours". */
public final class OldPotionColors {
   private OldPotionColors() {
   }

   private static final Map<String, Integer> OLD = new HashMap<>();
   private static final Map<class_1291, Integer> CACHE = new IdentityHashMap<>();
   private static final Integer NONE = Integer.MIN_VALUE;

   static {
      OLD.put("speed", 0x7CAFC6);
      OLD.put("slowness", 0x5A6C81);
      OLD.put("haste", 0xD9C043);
      OLD.put("mining_fatigue", 0x4A4217);
      OLD.put("strength", 0x932423);
      OLD.put("instant_health", 0xF82423);
      OLD.put("instant_damage", 0x430A09);
      OLD.put("jump_boost", 0x22FF4C);
      OLD.put("nausea", 0x551D4A);
      OLD.put("regeneration", 0xCD5CAB);
      OLD.put("resistance", 0x99453A);
      OLD.put("fire_resistance", 0xE49A3A);
      OLD.put("water_breathing", 0x2E5299);
      OLD.put("invisibility", 0x7F8392);
      OLD.put("blindness", 0x1F1F23);
      OLD.put("night_vision", 0x1F1FA1);
      OLD.put("hunger", 0x587653);
      OLD.put("weakness", 0x484D48);
      OLD.put("poison", 0x4E9331);
      OLD.put("wither", 0x352A27);
      OLD.put("health_boost", 0xF87D23);
      OLD.put("absorption", 0x2552A5);
      OLD.put("saturation", 0xF82423);
      OLD.put("glowing", 0x94A061);
      OLD.put("levitation", 0xCEFFFF);
      OLD.put("luck", 0x339900);
      OLD.put("unluck", 0xC0A44D);
      OLD.put("slow_falling", 0xFFEFD1);
   }

   public static Integer of(class_1291 effect) {
      TurtModConfig c = TurtModClient.getConfig();
      if (c == null || !c.misc.enabled || !c.visual.glintColorOn || !c.visual.oldPotionColors) return null;
      Integer v = CACHE.get(effect);
      if (v == null) {
         class_2960 id = class_7923.field_41174.method_10221(effect);
         Integer old = id != null && "minecraft".equals(id.method_12836()) ? OLD.get(id.method_12832()) : null;
         v = old == null ? NONE : old;
         CACHE.put(effect, v);
      }
      return v == NONE ? null : v;
   }
}
