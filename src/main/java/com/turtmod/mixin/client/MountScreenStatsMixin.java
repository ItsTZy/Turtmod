package com.turtmod.mixin.client;

import com.turtmod.TurtModClient;
import com.turtmod.config.TurtModConfig;
import com.turtmod.hud.MountStats;
import java.util.List;
import net.minecraft.class_12348;
import net.minecraft.class_1309;
import net.minecraft.class_332;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Horse inventory: "Stats: 19.00 3.57 9.63" (or a % score) right of the title; hover a value for min/max (and player speeds). */
@Mixin(class_12348.class)
public abstract class MountScreenStatsMixin {
   @Shadow protected class_1309 field_64547;

   @Inject(method = "method_25394", at = @At("TAIL"), require = 0)
   private void turtmod$stats(class_332 ctx, int mx, int my, float delta, CallbackInfo ci) {
      TurtModConfig c = TurtModClient.getConfig();
      if (c == null || !c.misc.enabled || !c.visual.mountStatsInventory || this.field_64547 == null) return;
      var f = net.minecraft.class_310.method_1551().field_1772;
      HandledScreenAccessor b = (HandledScreenAccessor) (Object) this;
      int left = b.turtmod$left(), top = b.turtmod$top(), right = left + b.turtmod$bgWidth() - 8, y = top + 6;
      List<MountStats.Stat> stats = MountStats.of(this.field_64547, c);
      if (c.visual.mountStatsPercent) {
         int p = MountStats.percent(stats);
         if (p < 0) return;
         String v = p + "%";
         int vx = right - f.method_1727(v);
         ctx.method_51433(f, "Stats: ", vx - f.method_1727("Stats: "), y, 0xFF404040, false);
         ctx.method_51433(f, v, vx, y, MountStats.color(p / 100f, c), true);
         if (mx >= vx - f.method_1727("Stats: ") && mx <= right && my >= y - 1 && my <= y + 9) {
            java.util.List<net.minecraft.class_2561> t = new java.util.ArrayList<>();
            for (MountStats.Stat s : stats) t.add(net.minecraft.class_2561.method_43470(s.name() + ": ").method_10852(
               net.minecraft.class_2561.method_43470(com.turtmod.utils.Fmt.num(s.value(), s.decimals())).method_54663(MountStats.color(frac(s), c) & 0xFFFFFF)));
            ctx.method_51434(f, t, mx, my);
         }
         return;
      }
      int x = right;
      MountStats.Stat hovered = null;
      for (int i = stats.size() - 1; i >= 0; i--) {
         MountStats.Stat s = stats.get(i);
         String v = com.turtmod.utils.Fmt.num(s.value(), s.decimals());
         int w = f.method_1727(v);
         x -= w;
         ctx.method_51433(f, v, x, y, MountStats.color(c.visual.mountStatsColors ? frac(s) : -1f, c), true);
         if (mx >= x - 2 && mx <= x + w + 2 && my >= y - 1 && my <= y + 9) hovered = s;
         x -= 4;
      }
      ctx.method_51433(f, "Stats:", x - f.method_1727("Stats:"), y, 0xFF404040, false);
      if (hovered != null) ctx.method_51434(f, MountStats.tooltip(hovered), mx, my);
   }

   private static float frac(MountStats.Stat s) {
      return s.max() > s.min() + 1e-6 ? (float) Math.max(0, Math.min(1, (s.value() - s.min()) / (s.max() - s.min()))) : -1f;
   }
}
