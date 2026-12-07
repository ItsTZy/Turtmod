package com.turtmod.visual;

import com.turtmod.config.TurtModConfig;
import net.minecraft.class_310;

/** Boss Bar sizing for the HUD editor: vanilla draws bars 182 wide, 19 apart, starting at y=3 (title) / 12 (bar). */
public final class BossBarTweaks {
   public static int barsShown;   // bars vanilla drew last frame (updated by BossBarMixin)

   private BossBarTweaks() {
   }

   public static float scale(TurtModConfig cfg) {
      return Math.max(0.3f, Math.min(2f, cfg.visual.bossBarScalePercent / 100f));
   }

   public static int scaledWidth(TurtModConfig cfg) {
      return Math.round(182 * scale(cfg));
   }

   /** On-screen top-left of the bar group. Not moved yet (-1) = vanilla spot, top centre. */
   public static int displayX(class_310 mc, TurtModConfig cfg) {
      int w = scaledWidth(cfg);
      if (cfg.visual.bossBarX < 0) return mc.method_22683().method_4486() / 2 - w / 2;
      return com.turtmod.hud.HudEditorFeature.placeX(mc, cfg.visual.bossBarX, w);
   }

   public static int displayY(class_310 mc, TurtModConfig cfg) {
      if (cfg.visual.bossBarY < 0) return 3;
      return com.turtmod.hud.HudEditorFeature.placeY(mc, cfg.visual.bossBarY, scaledHeight(mc, cfg));
   }

   public static int scaledHeight(class_310 mc, TurtModConfig cfg) {
      int n = Math.max(1, barsShown);
      if (cfg.visual.bossBarMax > 0) n = Math.min(n, cfg.visual.bossBarMax);
      return Math.round((n * 19 - 4) * scale(cfg));
   }
}
