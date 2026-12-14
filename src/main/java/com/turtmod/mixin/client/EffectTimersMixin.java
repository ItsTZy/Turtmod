package com.turtmod.mixin.client;

import com.google.common.collect.Ordering;
import com.turtmod.TurtModClient;
import com.turtmod.config.TurtModConfig;
import java.util.Collection;
import net.minecraft.class_1293;
import net.minecraft.class_310;
import net.minecraft.class_329;
import net.minecraft.class_332;
import net.minecraft.class_9779;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Effect Timers module (idea from Status Effect Timer / EffectTimerPlus; own code): time left + level written on
 * vanilla's own effect icons, on vanilla's own background. class_329.method_1765 = the vanilla effect icons
 * (1.21.11); the same layout is walked again so the text lines up. class_1293: method_5584 duration,
 * method_5578 amplifier, method_48559 infinite, method_5592 show icon.
 */
@Mixin(class_329.class)
public abstract class EffectTimersMixin {
   /** Longest duration seen per effect (for the time-left bar; effects don't store their start length). */
   @Unique
   private static final java.util.Map<Object, Integer> turtmod$max = new java.util.HashMap<>();
   @Unique
   private static final String[] turtmod$ROMAN = {"", "", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X"};

   @Inject(method = "method_1765", at = @At("TAIL"), require = 0)
   private void turtmod$timers(class_332 ctx, class_9779 tick, CallbackInfo ci) {
      TurtModConfig c = TurtModClient.getConfig();
      class_310 mc = class_310.method_1551();
      if (c == null || !c.misc.enabled || !c.hud.vanillaEffectTimers || mc.field_1724 == null) return;
      Collection<class_1293> all = mc.field_1724.method_6026();
      if (all.isEmpty()) {
         turtmod$max.clear();
         return;
      }
      if (mc.field_1755 != null && mc.field_1755.method_64507()) return;
      float k = Math.max(0.4f, Math.min(1f, c.hud.effectTimerSizePercent / 100f));
      int base = 0xFF000000 | (c.hud.effectTimerColor & 0xFFFFFF);
      int good = 0, bad = 0;
      for (class_1293 e : Ordering.natural().reverse().sortedCopy(all)) {
         if (!e.method_5592()) continue;
         int x = ctx.method_51421(), y = 1;
         if (mc.method_1530()) y += 15;
         if (e.method_5579().comp_349().method_5573()) {
            x -= 25 * ++good;
         } else {
            x -= 25 * ++bad;
            y += 26;
         }
         boolean inf = e.method_48559();
         if (c.hud.effectTimerHideAmbient && (inf || e.method_5591())) continue;   // beacon / infinite: no timer
         int ticks = e.method_5584();
         String t;
         if (inf) {
            t = "∞";
         } else {
            t = com.turtmod.utils.Fmt.timer(ticks / 20);   // cached: no string building per effect per frame
         }
         int col = c.hud.effectTimerWarn && !inf && ticks < 200 ? 0xFFFF6B6B : base;
         // time: under the icon (default) or over the bottom of the icon
         float tw = mc.field_1772.method_1727(t) * k;
         float ty = c.hud.effectTimerInside ? y + 24 - 9 * k - 1 : y + 24.5f;
         ctx.method_51448().pushMatrix();
         ctx.method_51448().translate(x + 12 - tw / 2f, ty);
         ctx.method_51448().scale(k, k);
         if (col == base) com.turtmod.hud.CustomThemeRenderer.drawGradientString(ctx, mc.field_1772, t, 0, 0, col, c, com.turtmod.config.GradientKeys.EFFECT_TIMER, true);
         else ctx.method_51433(mc.field_1772, t, 0, 0, col, true);
         ctx.method_51448().popMatrix();
         // level, top right of the icon
         int amp = e.method_5578() + 1;
         if (c.hud.effectTimerLevel && amp >= 2) {
            String lv = amp < turtmod$ROMAN.length ? turtmod$ROMAN[amp] : String.valueOf(amp);
            float lw = mc.field_1772.method_1727(lv) * k;
            ctx.method_51448().pushMatrix();
            ctx.method_51448().translate(x + 22 - lw, y + 2);
            ctx.method_51448().scale(k, k);
            ctx.method_51433(mc.field_1772, lv, 0, 0, base, true);
            ctx.method_51448().popMatrix();
         }
         // time-left bar along the bottom of the icon background
         if (c.hud.effectTimerBar && !inf) {
            Object key = e.method_5579();
            int max = Math.max(ticks, turtmod$max.getOrDefault(key, 0));
            turtmod$max.put(key, max);
            int bw = Math.round(20 * Math.max(0f, Math.min(1f, ticks / (float) Math.max(1, max))));
            int by = c.hud.effectTimerBarTop ? y + 2 : y + 21;
            int barCol = c.hud.effectTimerBarOwnColor && col == base ? (0xFF000000 | c.hud.effectTimerBarColor) : col;
            ctx.method_25294(x + 2, by, x + 22, by + 1, 0x66000000);
            if (bw > 0) ctx.method_25294(x + 2, by, x + 2 + bw, by + 1, barCol);
         }
      }
   }
}
