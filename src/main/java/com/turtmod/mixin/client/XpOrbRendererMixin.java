package com.turtmod.mixin.client;

import com.turtmod.visual.XpOrbs;
import net.minecraft.class_10022;
import net.minecraft.class_11659;
import net.minecraft.class_12075;
import net.minecraft.class_4587;
import net.minecraft.class_902;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

/**
 * XP Orbs (1.21.11 class_902). method_3966 = render(state, matrices, queue, camera): computes red (int local,
 * ordinal 1) and blue (ordinal 3), scales by 0.3, then queues a lambda that calls the static vertex helper
 * method_23171(..., r, g=255, b, u, v, light) which writes color(r, g, b, 128).
 * We put our packed ARGB into "red" and a marker into "blue", then unpack it in method_23171.
 */
@Mixin(class_902.class)
public abstract class XpOrbRendererMixin {
   @Unique
   private static int turtmod$argb = -1;

   @Inject(method = "method_3966", at = @At("HEAD"), cancellable = true)
   private void turtmod$head(class_10022 state, class_4587 matrices, class_11659 queue, class_12075 camera, CallbackInfo ci) {
      if (!com.turtmod.utils.Hot.xpOrbs) {
         turtmod$argb = -1;
         return;
      }
      if (XpOrbs.hidden()) {
         ci.cancel();
         return;
      }
      turtmod$argb = XpOrbs.color(state.field_53328);
   }

   @ModifyVariable(method = "method_3966", at = @At("STORE"), ordinal = 1)
   private int turtmod$red(int red) {
      return turtmod$argb == -1 ? red : turtmod$argb;
   }

   @ModifyVariable(method = "method_3966", at = @At("STORE"), ordinal = 3)
   private int turtmod$blue(int blue) {
      return turtmod$argb == -1 ? blue : XpOrbs.MARKER;
   }

   @Redirect(method = "method_3966", at = @At(value = "INVOKE", target = "Lnet/minecraft/class_4587;method_22905(FFF)V"))
   private void turtmod$scale(class_4587 matrices, float x, float y, float z) {
      float k = com.turtmod.utils.Hot.xpOrbs ? XpOrbs.scale() : 1f;
      matrices.method_22905(x * k, y * k, z * k);
   }

   // per vertex: a plain redirect (no Args object) that only unpacks our marked colour
   @Redirect(method = "method_23171", at = @At(value = "INVOKE", target = "Lnet/minecraft/class_4588;method_1336(IIII)Lnet/minecraft/class_4588;"))
   private static net.minecraft.class_4588 turtmod$color(net.minecraft.class_4588 vc, int r, int g, int b, int a) {
      if (b != XpOrbs.MARKER) return vc.method_1336(r, g, b, a);
      return vc.method_1336((r >> 16) & 0xFF, (r >> 8) & 0xFF, r & 0xFF, (r >>> 24) & 0xFF);
   }

   @org.spongepowered.asm.mixin.injection.ModifyArg(method = "method_23171", at = @At(value = "INVOKE", target = "Lnet/minecraft/class_4588;method_60803(I)Lnet/minecraft/class_4588;"), index = 0)
   private static int turtmod$light(int light) {
      return com.turtmod.utils.Hot.xpOrbGlow ? 0xF000F0 : light;   // full brightness
   }
}
