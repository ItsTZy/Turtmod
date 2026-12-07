package com.turtmod.visual;

import com.turtmod.TurtModClient;
import com.turtmod.config.TurtModConfig;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.class_1799;
import net.minecraft.class_2960;
import net.minecraft.class_7923;

/**
 * Item Scale: per-item size for thrown projectiles (pearls, wind charges, XP bottles, potions, snowballs,
 * eggs) and for items lying on the ground (dropped pearls, gapples, totems...).
 * Thrown items can "grow": they leave your hand at normal size and ease up to their size.
 */
public final class ItemScaleFeature {
   /** Scale decided while extracting a thrown item's render state, applied when it is drawn. */
   private static final Map<Object, Float> STATE_SCALE = new WeakHashMap<>();

   private ItemScaleFeature() {
   }

   private static TurtModConfig active() {
      TurtModConfig c = TurtModClient.getConfig();
      return c != null && c.misc.enabled && c.visual.itemScaleEnabled ? c : null;
   }

   private static final java.util.Map<net.minecraft.class_1792, String> IDS = new java.util.IdentityHashMap<>();

   public static boolean isActive() {
      return active() != null;
   }

   /** Item id path, cached per item (items are singletons, ids never change). */
   public static String id(class_1799 stack) {
      if (stack == null || stack.method_7960()) return null;
      net.minecraft.class_1792 item = stack.method_7909();
      String cached = IDS.get(item);
      if (cached != null) return cached;
      class_2960 id = class_7923.field_41178.method_10221(item);
      String path = id == null ? null : id.method_12832();
      if (path != null) IDS.put(item, path);
      return path;
   }

   /** Size for a thrown item of {@code itemId} that is {@code ageTicks} old (with the grow-in animation). */
   public static float thrownScale(String itemId, float ageTicks) {
      TurtModConfig c = active();
      if (c == null || itemId == null) return 1f;
      Float target = c.visual.thrownItemScale.get(itemId);
      if (target == null || target == 1f) return 1f;
      if (!c.visual.itemScaleGrow) return target;
      float k = Math.min(1f, Math.max(0f, ageTicks / Math.max(1, c.visual.itemScaleGrowTicks)));
      k = 1f - (1f - k) * (1f - k) * (1f - k);   // ease-out
      return 1f + (target - 1f) * k;
   }

   /** Size for an item lying on the ground. */
   public static float droppedScale(String itemId) {
      TurtModConfig c = active();
      if (c == null || itemId == null) return 1f;
      Float s = c.visual.droppedItemScale.get(itemId);
      return s == null ? 1f : s;
   }

   public static void remember(Object state, float scale) {
      if (scale == 1f) STATE_SCALE.remove(state); else STATE_SCALE.put(state, scale);
   }

   public static float scaleFor(Object state) {
      Float s = STATE_SCALE.get(state);
      return s == null ? 1f : s;
   }
}
