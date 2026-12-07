package com.turtmod.utils;

import java.util.HashSet;
import java.util.Set;
import net.minecraft.class_1937;
import net.minecraft.class_2338;
import net.minecraft.class_2680;
import net.minecraft.class_2902;
import net.minecraft.class_310;
import net.minecraft.class_3486;
import net.minecraft.class_746;

/**
 * Is this a nice spot for a world/server picture? A small, TurtMod-sized take on the ideas behind OneClient's lobby
 * capture (no code copied): survey the ground around the player from the client's heightmaps, refuse bad spots
 * (void, lava, mostly water, unloaded land, Nether roof, under a ceiling) and score the rest on flat ground, open sky,
 * block variety, relief, builds and lights. One survey is ~600 heightmap lookups, done once per capture attempt.
 */
public final class SpotScore {
   private SpotScore() {
   }

   /** Below this the spot is "dull" and no picture is taken. */
   public static final float MIN = 34f;

   /** Returns the spot's score (higher = nicer), or -1 when the spot must not be pictured at all. */
   public static float score(class_310 mc) {
      class_746 p = mc.field_1724;
      class_1937 w = mc.field_1687;
      if (p == null || w == null) return -1;
      // Looking at your feet or straight up makes a bad picture whatever the place.
      float pitch = p.method_36455();
      if (pitch > 40f || pitch < -35f) return -1;
      var dim = w.method_8597();
      boolean ceiling = dim.comp_643();
      int px = net.minecraft.class_3532.method_15357(p.method_23317());
      int pz = net.minecraft.class_3532.method_15357(p.method_23321());
      int feet = net.minecraft.class_3532.method_15357(p.method_23318());
      if (ceiling && feet >= 127) return -1;   // on the Nether roof

      int cells = 0, loaded = 0, voids = 0, water = 0, lava = 0, built = 0, lights = 0;
      int stage = 0, stageFlat = 0, stageSky = 0, pad = 0, padFlat = 0;
      double sum = 0, sumSq = 0;
      int heights = 0;
      Set<Object> kinds = new HashSet<>();
      class_2338.class_2339 pos = new class_2338.class_2339();
      final int R = 16, STEP = 2;
      for (int dx = -R; dx <= R; dx += STEP) {
         for (int dz = -R; dz <= R; dz += STEP) {
            int d2 = dx * dx + dz * dz;
            if (d2 > R * R) continue;
            cells++;
            int x = px + dx, z = pz + dz;
            pos.method_10103(x, feet, z);
            if (!w.method_22340(pos)) continue;
            loaded++;
            int ground = w.method_8624(class_2902.class_2903.field_13203, x, z);   // ignores tree leaves
            int top = w.method_8624(class_2902.class_2903.field_13202, x, z);
            if (ground <= w.method_31607() + 1) {
               voids++;
               continue;
            }
            pos.method_10103(x, ground - 1, z);
            class_2680 st = w.method_8320(pos);
            if (st.method_26227().method_15767(class_3486.field_15518)) lava++;
            else if (st.method_26227().method_15767(class_3486.field_15517)) water++;
            kinds.add(st.method_26204());
            if (isBuilt(st)) built++;
            if (st.method_26213() > 0) lights++;
            pos.method_10103(x, ground, z);
            class_2680 above = w.method_8320(pos);   // torches / lanterns / flowers sit on top of the ground block
            if (above.method_26213() > 0) lights++;
            if (isBuilt(above)) built++;
            sum += ground;
            sumSq += (double) ground * ground;
            heights++;
            boolean flat = Math.abs(ground - feet) <= 1;
            if (d2 <= 4 * 4) {
               stage++;
               if (flat) stageFlat++;
               if (!ceiling && top <= feet + 3) stageSky++;
            }
            if (d2 <= 8 * 8) {
               pad++;
               if (flat) padFlat++;
            }
         }
      }
      if (cells == 0 || loaded < cells * 0.6f) return -1;   // too much unloaded land
      float voidShare = voids / (float) loaded, waterShare = water / (float) loaded, lavaShare = lava / (float) loaded;
      if (voidShare > 0.08f || waterShare > 0.65f || lavaShare > 0.05f) return -1;
      float relief = heights == 0 ? 0 : (float) Math.sqrt(Math.max(0, sumSq / heights - (sum / heights) * (sum / heights)));
      if (relief > 26f) return -1;
      float flatShare = stage == 0 ? 0 : stageFlat / (float) stage;
      float skyShare = stage == 0 ? 0 : stageSky / (float) stage;
      float padShare = pad == 0 ? 0 : padFlat / (float) pad;
      if (flatShare < 0.55f || padShare < 0.4f) return -1;   // not standing on solid, even ground
      if (!ceiling && skyShare < 0.4f) return -1;            // indoors / under trees: no sky in the picture
      float builtShare = built / (float) loaded;
      return 30f * flatShare
         + 15f * skyShare
         + 20f * Math.min(1f, kinds.size() / 14f)
         + 10f * Math.min(1f, relief / 5f)
         + 20f * Math.min(1f, builtShare / 0.12f)
         + 8f * Math.min(1f, lights / 8f)
         - 10f * waterShare;
   }

   private static final String[] BUILT = {"planks", "stairs", "slab", "wall", "fence", "door", "wool", "bed", "brick",
      "glass", "cobblestone", "lantern", "torch", "concrete", "carpet", "stripped", "quartz", "smooth_stone", "polished"};

   private static boolean isBuilt(class_2680 st) {
      if (st.method_26215()) return false;
      String id = net.minecraft.class_7923.field_41175.method_10221(st.method_26204()).method_12832();
      for (String k : BUILT) if (id.contains(k)) return true;
      return false;
   }
}
