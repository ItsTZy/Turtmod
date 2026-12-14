package com.turtmod.mixin.client;

import com.turtmod.TurtModClient;
import com.turtmod.config.TurtModConfig;
import net.minecraft.class_2394;
import net.minecraft.class_2960;
import net.minecraft.class_702;
import net.minecraft.class_703;
import net.minecraft.class_7923;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Hide-particles. class_702 = ParticleManager; method_3056 = createParticle, which CREATES the particle
 * (method_3055) then ADDS it to the render list (method_3058) and returns it.
 *
 * <p><b>True hide</b> ("Hide All" or a per-id match): we {@code @Redirect} the {@code method_3058} add-call and
 * simply skip it — the particle is created and still RETURNED (non-null), so vanilla code that dereferences the
 * result (e.g. the firework spark particle spawning its explosion sub-particles) doesn't NPE, but the particle
 * is never added to the render list, so it never shows.
 *
 * <p><b>Fast disappear</b> ({@code particlesFast}): particles that aren't fully hidden are marked dead right
 * after creation ({@code method_3085}) so they fade out almost immediately — a "quick particles" look.
 */
@Mixin(class_702.class)
public class HideParticlesMixin {
   @Redirect(
      method = "method_3056",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/class_702;method_3058(Lnet/minecraft/class_703;)V")
   )
   private void turtmod$maybeSkipAdd(class_702 manager, class_703 particle,
                                     class_2394 effect, double x, double y, double z, double vx, double vy, double vz) {
      if (com.turtmod.utils.Hot.particlesAny && effect != null && (turtmod$flags(effect) & (F_HIDE | F_CLEAR)) != 0) {
         return;   // don't add to the render list → fully hidden (but method_3056 still returns the particle)
      }
      if (com.turtmod.utils.Hot.particlesAny && effect != null) {
         TurtModConfig cfg = TurtModClient.getConfig();
         if (cfg != null) {
            Object type = effect.method_10295();
            if (cfg.visual.hideElderGuardian && type == net.minecraft.class_2398.field_11250) return;   // the curse face
            // "Keep X% Of Particles": thin out the rest (totem pops always stay)
            if (cfg.misc.hideParticlesEnabled && cfg.misc.particleKeepPercent < 100 && type != net.minecraft.class_2398.field_11220
                  && java.util.concurrent.ThreadLocalRandom.current().nextInt(100) >= cfg.misc.particleKeepPercent) return;
         }
      }
      manager.method_3058(particle);
   }

   // ---- per particle TYPE answers, rebuilt only when the config changes (no registry lookups per spawn)
   @org.spongepowered.asm.mixin.Unique private static final int F_HIDE = 1, F_CLEAR = 2, F_RECOLOR = 4, F_KNOWN = 8;
   @org.spongepowered.asm.mixin.Unique private static final java.util.Map<Object, Integer> TURTMOD$FLAGS = new java.util.IdentityHashMap<>();
   @org.spongepowered.asm.mixin.Unique private static int turtmod$flagsVersion = -1;

   private static int turtmod$flags(class_2394 effect) {
      Object type = effect.method_10295();
      if (turtmod$flagsVersion != com.turtmod.utils.Hot.version) {
         TURTMOD$FLAGS.clear();
         turtmod$flagsVersion = com.turtmod.utils.Hot.version;
      }
      Integer f = TURTMOD$FLAGS.get(type);
      if (f != null) return f;
      int v = F_KNOWN;
      if (turtmod$shouldHide(effect)) v |= F_HIDE;
      if (turtmod$shouldHideClearView(effect)) v |= F_CLEAR;
      TurtModConfig cfg = TurtModClient.getConfig();
      if (cfg != null && cfg.misc.hideParticlesEnabled && cfg.misc.particleRecolor
            && TURTMOD_RECOLOR.contains(cfg.misc.particleRecolorIds, class_7923.field_41180.method_10221(effect.method_10295()))) v |= F_RECOLOR;
      TURTMOD$FLAGS.put(type, v);
      return v;
   }

   /** Fast particles + recolor + totem pop size / lifetime, in ONE return hook (no callback object per particle). */
   @com.llamalad7.mixinextras.injector.ModifyReturnValue(method = "method_3056", at = @At("RETURN"))
   private class_703 turtmod$afterCreate(class_703 p, class_2394 effect) {
      if (!com.turtmod.utils.Hot.particlesAny || p == null || effect == null) return p;
      TurtModConfig cfg = TurtModClient.getConfig();
      if (cfg == null) return p;
      int fl = turtmod$flags(effect);
      if (cfg.misc.hideParticlesEnabled && cfg.misc.particlesFast && (fl & F_HIDE) == 0) {
         ParticleAgeAccessor acc = (ParticleAgeAccessor) (Object) p;
         int max = acc.turtmod$getMaxAge();
         if (max > 0) acc.turtmod$setMaxAge(Math.max(0, Math.round((float) max * Math.max(0, Math.min(100, cfg.misc.particleLifePercent)) / 100.0F)));
      }
      if (cfg.misc.hideParticlesEnabled && cfg.misc.particleSizePercent != 100 && (fl & F_HIDE) == 0) {
         p.method_3087(Math.max(10, cfg.misc.particleSizePercent) / 100f);   // Particle Tweaks: size of every particle
      }
      if (cfg.visual.totemPopTweaks && effect.method_10295() == net.minecraft.class_2398.field_11220) {
         if (cfg.visual.totemPopParticleSize != 100) p.method_3087(Math.max(5, cfg.visual.totemPopParticleSize) / 100f);
         if (cfg.visual.totemPopParticleLife != 100) {
            ParticleAgeAccessor acc = (ParticleAgeAccessor) (Object) p;
            acc.turtmod$setMaxAge(Math.max(1, Math.round(acc.turtmod$getMaxAge() * cfg.visual.totemPopParticleLife / 100f)));
         }
      }
      if ((fl & F_RECOLOR) != 0 && p instanceof net.minecraft.class_3940 quad) {
         int rgb = switch (cfg.misc.particleRecolorMode) {
            case ONE_COLOR -> cfg.misc.particleRecolorColor1;
            case TWO_COLORS -> java.util.concurrent.ThreadLocalRandom.current().nextBoolean() ? cfg.misc.particleRecolorColor1 : cfg.misc.particleRecolorColor2;
            case RAINBOW -> java.awt.Color.HSBtoRGB(java.util.concurrent.ThreadLocalRandom.current().nextFloat(), 0.8f, 1f);
         };
         quad.method_74305(((rgb >> 16) & 0xFF) / 255f, ((rgb >> 8) & 0xFF) / 255f, (rgb & 0xFF) / 255f);
      }
      return p;
   }

   @org.spongepowered.asm.mixin.Unique
   private static final com.turtmod.utils.IdSet TURTMOD_RECOLOR = new com.turtmod.utils.IdSet();

   @org.spongepowered.asm.mixin.Unique
   private static final com.turtmod.utils.IdSet TURTMOD_HIDDEN = new com.turtmod.utils.IdSet();

   private static boolean turtmod$shouldHide(class_2394 effect) {
      TurtModConfig cfg = TurtModClient.getConfig();
      if (cfg == null || !cfg.misc.enabled || !cfg.misc.hideParticlesEnabled) {
         return false;
      }
      if (cfg.misc.hideParticles) {
         return true;
      }
      if (!cfg.misc.hiddenParticleIds.isEmpty() && effect != null) {
         class_2960 id = class_7923.field_41180.method_10221(effect.method_10295());
         return TURTMOD_HIDDEN.contains(cfg.misc.hiddenParticleIds, id);
      }
      return false;
   }

   /**
    * Clear View's crit/enchant-hit hiding. Independent of the Hide Particles module so it works on its own.
    * crit = the stars on a critical hit; enchanted_hit = the cyan Sharpness/enchant sparks. These particles
    * are server-spawned, so this hides the particle TYPE (can't isolate your own from another player's).
    */
   private static boolean turtmod$shouldHideClearView(class_2394 effect) {
      TurtModConfig cfg = TurtModClient.getConfig();
      if (cfg == null || !cfg.misc.enabled || !cfg.misc.clearViewEnabled || effect == null) {
         return false;
      }
      if (!cfg.misc.clearViewHideCritParticles && !cfg.misc.clearViewHideEnchantHitParticles) {
         return false;
      }
      class_2960 id = class_7923.field_41180.method_10221(effect.method_10295());
      if (id == null) {
         return false;
      }
      String path = id.method_12832();
      return (cfg.misc.clearViewHideCritParticles && "crit".equals(path))
         || (cfg.misc.clearViewHideEnchantHitParticles && "enchanted_hit".equals(path));
   }
}
