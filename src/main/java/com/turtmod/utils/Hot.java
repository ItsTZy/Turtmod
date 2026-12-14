package com.turtmod.utils;

import com.turtmod.TurtModClient;
import com.turtmod.config.TurtModConfig;

/**
 * "Is this feature on?" flags for hooks that run per entity / per vertex / per text piece / per particle.
 * Recomputed once per client tick and on every config save, so a hot hook pays one static boolean read
 * (no config chain, no allocation) when its feature is off. Low-end PCs feel this most.
 */
public final class Hot {
   /** Bumped on every config save: caches keyed on settings compare this instead of re-checking everything. */
   public static volatile int version;
   public static volatile boolean particlesAny, nickHider, xpOrbs, xpOrbsHide, xpOrbGlow, worldLeaves, worldWater, worldAttr, swing, heartsSprite, armorTint, shieldPose;

   private Hot() {
   }

   public static void refresh() {
      TurtModConfig c = TurtModClient.getConfig();
      boolean on = c != null && c.misc != null && c.misc.enabled;
      nickHider = on && com.turtmod.visual.NickHider.active() != null;
      xpOrbs = on && c.visual.xpOrbsEnabled;
      xpOrbsHide = xpOrbs && c.visual.xpOrbsHide;
      xpOrbGlow = xpOrbs && c.visual.xpOrbGlow;
      boolean world = on && c.visual.worldColorsEnabled;
      worldLeaves = world && c.visual.worldLeavesOn;
      worldWater = world && c.visual.worldWaterOn;
      worldAttr = world && (c.visual.worldSkyOn || c.visual.worldFogOn || c.visual.worldCloudOn || c.visual.worldWaterOn);
      swing = on && c.visual.heldItemTweaksEnabled && c.visual.heldItemSwingPercent != 100;
      heartsSprite = on && c.combat.playerHealthIndicator && c.combat.playerHealthIndicatorStyle == TurtModConfig.PlayerHealthIndicatorStyle.SPRITE;
      armorTint = on && c.visual.armorDamageTint;
      shieldPose = on && c.visual.shieldTweaksEnabled && c.visual.shieldFixBlockingAnim;
      TurtModConfig.Misc m = on ? c.misc : null;
      particlesAny = on && (c.visual.hideElderGuardian || (m.hideParticlesEnabled && m.particleKeepPercent < 100) || (m.hideParticlesEnabled && (m.hideParticles || !m.hiddenParticleIds.isEmpty() || m.particlesFast || m.particleSizePercent != 100
         || (m.particleRecolor && !m.particleRecolorIds.isEmpty())))
         || (m.clearViewEnabled && (m.clearViewHideCritParticles || m.clearViewHideEnchantHitParticles))
         || c.visual.totemPopTweaks);
   }
}
