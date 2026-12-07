package com.turtmod.visual;

import com.turtmod.TurtModClient;
import com.turtmod.config.TurtModConfig;
import net.minecraft.class_1109;
import net.minecraft.class_2960;
import net.minecraft.class_310;
import net.minecraft.class_332;
import net.minecraft.class_7923;

/**
 * Low Health Warning (Overlays page; idea from Health Alert / Damage Vignette mods, own code):
 * a red pulse around the screen edges below your chosen health, optional heartbeat sound.
 */
public final class LowHealthWarning {
   private static int beatTicks;

   private LowHealthWarning() {
   }

   private static TurtModConfig active(class_310 mc) {
      TurtModConfig c = TurtModClient.getConfig();
      if (c == null || !c.misc.enabled || !c.visual.overlaysEnabled || !c.visual.lowHealthWarning) return null;
      if (mc.field_1724 == null || !mc.field_1724.method_5805() || mc.field_1761 == null || !mc.field_1761.method_2908()) return null;
      return mc.field_1724.method_6032() <= c.visual.lowHealthHearts * 2 ? c : null;
   }

   public static void render(class_332 ctx, class_310 mc) {
      TurtModConfig c = active(mc);
      if (c == null) return;
      float hp = mc.field_1724.method_6032(), limit = Math.max(1, c.visual.lowHealthHearts * 2);
      float strength = 0.45f + 0.55f * (1f - hp / limit);                       // lower health = stronger
      float pulse = 0.6f + 0.4f * (float) Math.sin(System.currentTimeMillis() / 160.0);
      int a = Math.round(170 * strength * pulse);
      int sw = ctx.method_51421(), sh = ctx.method_51443();
      int e = Math.max(10, sw / 22);
      int red = 0xD01818;
      ctx.method_25296(0, 0, sw, e, (a << 24) | red, red);
      ctx.method_25296(0, sh - e, sw, sh, red, (a << 24) | red);
      for (int i = 0; i < e; i += 2) {
         int ai = Math.round(a * (1f - i / (float) e));
         ctx.method_25294(i, 0, i + 2, sh, (ai << 24) | red);
         ctx.method_25294(sw - i - 2, 0, sw - i, sh, (ai << 24) | red);
      }
   }

   public static void tick(class_310 mc) {
      TurtModConfig c = active(mc);
      if (c == null || !c.visual.lowHealthSound) {
         beatTicks = 0;
         return;
      }
      if (--beatTicks > 0) return;
      beatTicks = mc.field_1724.method_6032() <= 4 ? 14 : 22;   // faster when it's really bad
      try {
         class_7923.field_41172.method_10223(class_2960.method_60656("block.note_block.basedrum"))
            .ifPresent(s -> mc.method_1483().method_4873(class_1109.method_4758(s.comp_349(), 0.6f)));
      } catch (RuntimeException ignored) {
      }
   }
}
