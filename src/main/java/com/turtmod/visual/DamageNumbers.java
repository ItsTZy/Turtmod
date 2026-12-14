package com.turtmod.visual;

import com.turtmod.TurtModClient;
import com.turtmod.config.TurtModConfig;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.WeakHashMap;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.class_1297;
import net.minecraft.class_1309;
import net.minecraft.class_243;
import net.minecraft.class_2561;
import net.minecraft.class_310;
import net.minecraft.class_327;
import net.minecraft.class_4184;
import net.minecraft.class_4587;
import net.minecraft.class_4597;
import org.joml.Matrix4f;

/**
 * Floating damage numbers (round 9): when a living entity near you loses health (worked out from its health each
 * tick, so it works on any server), a number pops up above it, drifts up and fades over ~1 s. Gold when it was a
 * big hit (4+ hearts), green for healing if "show healing" is on. Drawn like the TNT timer (camera-facing text).
 */
public final class DamageNumbers {
   private DamageNumbers() {
   }

   private record Pop(class_243 pos, String text, int color, long at) {
   }

   private static final Map<class_1309, Float> LAST = new WeakHashMap<>();
   private static final List<Pop> POPS = new ArrayList<>();

   private static boolean on(TurtModConfig c) {
      return c != null && c.misc.enabled && c.visual.damageNumbers;
   }

   public static void tick(class_310 mc) {
      TurtModConfig c = TurtModClient.getConfig();
      if (!on(c) || mc.field_1687 == null || mc.field_1724 == null) {
         LAST.clear();
         return;
      }
      for (class_1297 e : mc.field_1687.method_18112()) {
         if (!(e instanceof class_1309 l) || e.method_5858(mc.field_1724) > 32 * 32) continue;
         if (e == mc.field_1724 && !c.visual.damageNumbersSelf) continue;
         float hp = l.method_6032() + l.method_6067();
         Float before = LAST.put(l, hp);
         if (before == null || l.method_29504()) continue;
         float d = before - hp;
         if (Math.abs(d) < 0.05f) continue;
         if (d < 0 && !c.visual.damageNumbersHeal) continue;
         class_243 p = e.method_73189().method_1031((Math.random() - 0.5) * 0.4, e.method_17682() + 0.2, (Math.random() - 0.5) * 0.4);
         String txt = String.format(Locale.ROOT, d % 1 == 0 ? "%.0f" : "%.1f", Math.abs(d));
         int color = d < 0 ? 0xFF55FF55 : d >= 8 ? 0xFFFFC94A : 0xFFFF5555;
         POPS.add(new Pop(p, (d < 0 ? "+" : "") + txt, color, System.currentTimeMillis()));
         int max = com.turtmod.utils.DetailBudget.level() > 0 ? 15 : 40;   // low FPS: fewer at once
         while (POPS.size() > max) POPS.remove(0);
      }
   }

   private static final java.util.Map<String, class_2561> TEXTS = new java.util.HashMap<>();
   private static final java.util.Map<String, Float> WIDTHS = new java.util.HashMap<>();

   public static void render(WorldRenderContext ctx) {
      TurtModConfig c = TurtModClient.getConfig();
      class_310 mc = class_310.method_1551();
      if (!on(c) || POPS.isEmpty() || ctx.matrices() == null || ctx.consumers() == null) return;
      long now = System.currentTimeMillis();
      POPS.removeIf(p -> now - p.at() > 1100);
      class_4587 matrices = ctx.matrices();
      class_4597 consumers = ctx.consumers();
      class_4184 camera = mc.field_1773.method_19418();
      class_243 cam = camera.method_71156();
      class_327 font = mc.field_1772;
      for (Pop p : POPS) {
         float t = (now - p.at()) / 1100f;
         float rise = com.turtmod.ui.Motion.reduced() ? 0f : t * 0.6f;
         int alpha = Math.max(8, Math.round(255 * (t < 0.7f ? 1f : 1f - (t - 0.7f) / 0.3f)));
         class_2561 text = TEXTS.get(p.text());   // the same few numbers repeat: build + measure each once
         if (text == null) {
            if (TEXTS.size() > 256) {
               TEXTS.clear();
               WIDTHS.clear();
            }
            text = class_2561.method_43470(p.text());
            TEXTS.put(p.text(), text);
            WIDTHS.put(p.text(), (float) font.method_27525(text));
         }
         matrices.method_22903();
         matrices.method_22904(p.pos().field_1352 - cam.field_1352, p.pos().field_1351 + rise - cam.field_1351, p.pos().field_1350 - cam.field_1350);
         matrices.method_22907(camera.method_23767());
         float scale = 0.03f * (t < 0.12f ? 0.6f + t / 0.12f * 0.4f : 1f);   // a small pop when it appears
         matrices.method_22905(scale, -scale, scale);
         Matrix4f m = matrices.method_23760().method_23761();
         float x = -WIDTHS.getOrDefault(p.text(), 0f) / 2f;
         font.method_27522(text, x, 0, (alpha << 24) | (p.color() & 0xFFFFFF), true, m, consumers, class_327.class_6415.field_33993, 0, 0xF000F0);
         matrices.method_22909();
      }
      if (consumers instanceof class_4597.class_4598 immediate) immediate.method_22993();
   }
}
