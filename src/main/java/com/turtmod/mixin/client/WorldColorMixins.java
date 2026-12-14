package com.turtmod.mixin.client;

import com.turtmod.visual.WorldColors;
import net.minecraft.class_11398;
import net.minecraft.class_1937;
import net.minecraft.class_638;
import net.minecraft.class_9975;
import net.minecraft.class_9976;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * World Colors hooks (1.21.11). Only the places that DRAW weather read our values; the world's own isRaining /
 * isThundering are left alone. Every hook is optional (require = 0) so a missed target only turns that part off.
 */
public final class WorldColorMixins {
   private WorldColorMixins() {
   }

   /** Client world properties: getTimeOfDay (method_217) feeds sun, moon, stars and sky light. */
   @Mixin(targets = "net.minecraft.class_638$class_5271")
   public abstract static class Time {
      @Inject(method = "method_217", at = @At("RETURN"), cancellable = true, require = 0)
      private void turtmod$time(CallbackInfoReturnable<Long> cir) {
         long t = WorldColors.timeOfDay(cir.getReturnValue());
         if (t >= 0) cir.setReturnValue(t);
      }
   }

   /** Sky renderer (rain dims the sky). */
   @Mixin(class_9975.class)
   public abstract static class Sky {
      @Redirect(method = "method_74926", at = @At(value = "INVOKE", target = "Lnet/minecraft/class_638;method_8430(F)F"), require = 0)
      private float turtmod$rain(class_638 world, float delta) {
         return WorldColors.rain(world, world.method_8430(delta));
      }
   }

   /** Weather renderer: rain/snow drawing and the splash particles + rain sounds. */
   @Mixin(class_9976.class)
   public abstract static class Weather {
      @Redirect(method = "method_62315", at = @At(value = "INVOKE", target = "Lnet/minecraft/class_1937;method_8430(F)F"), require = 0)
      private float turtmod$rainDraw(class_1937 world, float delta) {
         return WorldColors.rain(world, world.method_8430(delta));
      }

      @Redirect(method = "method_62319", at = @At(value = "INVOKE", target = "Lnet/minecraft/class_638;method_8430(F)F"), require = 0)
      private float turtmod$rainTick(class_638 world, float delta) {
         return WorldColors.rain(world, world.method_8430(delta));
      }
   }

   /** Fog colour / distance in rain and thunder. */
   @Mixin(class_11398.class)
   public abstract static class Fog {
      @Redirect(method = {"method_71654", "method_76304"}, at = @At(value = "INVOKE", target = "Lnet/minecraft/class_638;method_8430(F)F"), require = 0)
      private float turtmod$rain(class_638 world, float delta) {
         return WorldColors.rain(world, world.method_8430(delta));
      }

      @Redirect(method = "method_71654", at = @At(value = "INVOKE", target = "Lnet/minecraft/class_638;method_8478(F)F"), require = 0)
      private float turtmod$thunder(class_638 world, float delta) {
         return WorldColors.thunder(world, world.method_8478(delta));
      }
   }

   /** Sky / fog / cloud / underwater-fog colours: the environment attribute lookups (class_12205, 1.21.11). */
   @Mixin(net.minecraft.class_12205.class)
   public abstract static class Colors {
      // looked up many times a frame: one flag check, no callback object (World Colors off = untouched)
      @com.llamalad7.mixinextras.injector.ModifyReturnValue(method = "method_75694", at = @At("RETURN"), require = 0)
      private Object turtmod$get(Object original, @com.llamalad7.mixinextras.sugar.Local(argsOnly = true) net.minecraft.class_12197<?> attr) {
         return com.turtmod.utils.Hot.worldAttr ? WorldColors.attribute(attr, original) : original;
      }

      @com.llamalad7.mixinextras.injector.ModifyReturnValue(method = "method_75696", at = @At("RETURN"), require = 0)
      private Object turtmod$getAt(Object original, @com.llamalad7.mixinextras.sugar.Local(argsOnly = true) net.minecraft.class_12197<?> attr) {
         return com.turtmod.utils.Hot.worldAttr ? WorldColors.attribute(attr, original) : original;
      }
   }

   /** Grass / leaves / water colours come from the biome (class_1959); hooking it covers vanilla and Sodium. */
   @Mixin(net.minecraft.class_1959.class)
   public abstract static class BiomeColors {
      // sampled thousands of times while chunks build: flag check + plain int, no callback object
      @com.llamalad7.mixinextras.injector.ModifyReturnValue(method = {"method_8698", "method_68145"}, at = @At("RETURN"), require = 0)
      private int turtmod$leaves(int original) {
         return com.turtmod.utils.Hot.worldLeaves ? WorldColors.leaves(original) : original;
      }

      @com.llamalad7.mixinextras.injector.ModifyReturnValue(method = "method_8687", at = @At("RETURN"), require = 0)
      private int turtmod$water(int original) {
         return com.turtmod.utils.Hot.worldWater ? WorldColors.water(original) : original;
      }
   }

   /** Weather environment attributes (sky / cloud / light dimming in bad weather). */
   @Mixin(targets = "net.minecraft.class_12316$class_12317$1")
   public abstract static class Attributes {
      @Redirect(method = "method_76433", at = @At(value = "INVOKE", target = "Lnet/minecraft/class_1937;method_8430(F)F"), require = 0)
      private float turtmod$rain(class_1937 world, float delta) {
         return WorldColors.rain(world, world.method_8430(delta));
      }

      @Redirect(method = "method_76435", at = @At(value = "INVOKE", target = "Lnet/minecraft/class_1937;method_8478(F)F"), require = 0)
      private float turtmod$thunder(class_1937 world, float delta) {
         return WorldColors.thunder(world, world.method_8478(delta));
      }
   }
}
