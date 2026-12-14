package com.turtmod.visual;

import com.turtmod.TurtModClient;
import com.turtmod.config.TurtModConfig;
import java.util.Locale;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.class_1297;
import net.minecraft.class_1541;
import net.minecraft.class_243;
import net.minecraft.class_2561;
import net.minecraft.class_310;
import net.minecraft.class_327;
import net.minecraft.class_4184;
import net.minecraft.class_4587;
import net.minecraft.class_4597;
import org.joml.Matrix4f;

/**
 * TNT Timer: draws the fuse countdown above every lit TNT, always facing the camera.
 *
 * <p>Drawn from Fabric's AFTER_ENTITIES world-render event (the entity name-label route did not show up
 * in game). Names verified on 1.21.11: class_1541.method_6969 = fuse, class_4184.method_71156 = camera
 * position, method_23767 = camera rotation, class_327.method_27522 = draw Text into a vertex consumer.
 */
public final class TntTimerRenderer {
   private TntTimerRenderer() {
   }

   // primed TNT is collected once per game tick (not every frame); labels are cached per value
   private static final java.util.List<class_1541> TNT = new java.util.ArrayList<>();
   private static long scannedTick = Long.MIN_VALUE;
   private static Object scannedWorld;
   private static final java.util.Map<Integer, class_2561> LABELS = new java.util.HashMap<>();

   private static class_2561 label(float seconds, int decimals) {
      int scale = decimals == 0 ? 1 : (decimals == 1 ? 10 : 100);
      int v = Math.round(seconds * scale);
      int key = v * 4 + decimals;
      return LABELS.computeIfAbsent(key, k -> class_2561.method_43470(String.format(Locale.ROOT, "%." + decimals + "fs", v / (float) scale)));
   }

   public static void render(WorldRenderContext ctx) {
      TurtModConfig cfg = TurtModClient.getConfig();
      class_310 mc = class_310.method_1551();
      if (cfg == null || !cfg.misc.enabled || !cfg.visual.tntTimer || mc.field_1687 == null || mc.field_1724 == null) {
         return;
      }
      class_4587 matrices = ctx.matrices();
      class_4597 consumers = ctx.consumers();
      if (matrices == null || consumers == null) {
         return;
      }
      class_4184 camera = mc.field_1773.method_19418();
      class_243 cam = camera.method_71156();
      float td = mc.method_61966().method_60637(false);
      double maxD = Math.max(4, cfg.visual.tntTimerMaxDistance);
      int decimals = Math.max(0, Math.min(2, cfg.visual.tntTimerDecimals));
      class_327 font = mc.field_1772;
      boolean drew = false;

      long tick = mc.field_1724.field_6012;   // player age = one step per game tick
      if (tick != scannedTick || scannedWorld != mc.field_1687) {
         scannedTick = tick;
         scannedWorld = mc.field_1687;
         TNT.clear();
         for (class_1297 e : mc.field_1687.method_18112()) {
            if (e instanceof class_1541 t) TNT.add(t);
         }
         if (LABELS.size() > 2000) LABELS.clear();
         int cap = cfg.visual.tntTimerMaxShown;
         if (cap > 0 && TNT.size() > cap) {   // "Max TNT Shown": keep the closest ones
            TNT.sort(java.util.Comparator.comparingDouble(t -> t.method_5858(mc.field_1724)));
            TNT.subList(cap, TNT.size()).clear();
         }
      }
      for (class_1541 tnt : TNT) {
         if (tnt.method_31481() || tnt.method_5858(mc.field_1724) > maxD * maxD) {
            continue;
         }
         float seconds = Math.max(0f, (tnt.method_6969() - td) / 20f);
         int color = seconds > 2f ? 0xFF55FF55 : (seconds > 1f ? 0xFFFFDD55 : 0xFFFF5555);
         class_2561 text = label(seconds, decimals);
         class_243 p = tnt.method_30950(td);

         matrices.method_22903();
         matrices.method_22904(p.field_1352 - cam.field_1352, p.field_1351 + tnt.method_17682() + 0.55 - cam.field_1351, p.field_1350 - cam.field_1350);
         matrices.method_22907(camera.method_23767());
         float scale = 0.025f * Math.max(0.5f, cfg.visual.tntTimerScalePercent / 100f);
         matrices.method_22905(scale, -scale, scale);
         Matrix4f m = matrices.method_23760().method_23761();
         float x = -font.method_27525(text) / 2f;
         int bg = cfg.visual.tntTimerBackground ? 0x66000000 : 0;
         // see-through pass (dim) so it shows behind blocks, then the normal pass on top
         font.method_27522(text, x, 0, (color & 0x00FFFFFF) | 0x60000000, false, m, consumers, class_327.class_6415.field_33994, bg, 0xF000F0);
         font.method_27522(text, x, 0, color, false, m, consumers, class_327.class_6415.field_33993, 0, 0xF000F0);
         matrices.method_22909();
         drew = true;
      }
      if (drew && consumers instanceof class_4597.class_4598 immediate) {
         immediate.method_22993();
      }
   }
}
