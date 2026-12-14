package com.turtmod.visual;

import com.turtmod.TurtModClient;
import com.turtmod.config.TurtModConfig;

/** No Death Animation helper for NoDeathAnimMixin: the config when it applies to this entity, else null. */
public final class NoDeathAnim {
   private NoDeathAnim() {
   }

   public static TurtModConfig on(net.minecraft.class_1297 e) {
      TurtModConfig c = TurtModClient.getConfig();
      if (c == null || !c.misc.enabled || !c.visual.noDeathAnimation) return null;
      java.util.List<String> only = c.visual.noDeathAnimMobs;
      if (!only.isEmpty() && !only.contains(net.minecraft.class_1299.method_5890(e.method_5864()).toString())) return null;
      return c;
   }

   /** Walksy-style frozen body: the pose a mob had on its last alive frame (body yaw, head yaw, pitch, walk pos/speed, ...). */
   private static final java.util.Map<net.minecraft.class_1309, float[]> POSE = new java.util.WeakHashMap<>();
   private static final java.util.Map<net.minecraft.class_1309, Boolean> POOFED = new java.util.WeakHashMap<>();

   public static void pose(net.minecraft.class_1309 e, net.minecraft.class_10042 s, TurtModConfig c) {
      if (!c.visual.noDeathFreezePose) return;
      if (e.field_6213 <= 0) {   // alive: remember this frame's pose
         float[] p = POSE.computeIfAbsent(e, k -> new float[6]);
         p[0] = s.field_53446; p[1] = s.field_53447; p[2] = s.field_53448; p[3] = s.field_53450; p[4] = s.field_53451; p[5] = s.field_53452;
      } else {
         float[] p = POSE.get(e);
         if (p == null) return;
         s.field_53446 = p[0]; s.field_53447 = p[1]; s.field_53448 = p[2]; s.field_53450 = p[3]; s.field_53451 = p[4]; s.field_53452 = p[5];
      }
   }

   /** The body breaks into vanilla's white "poof" the moment TurtMod hides it early (vanilla does the same on removal). */
   public static void poof(net.minecraft.class_1309 e, TurtModConfig c) {
      if (!c.visual.noDeathPoof || POOFED.put(e, Boolean.TRUE) != null) return;
      e.method_36549();
   }
}
