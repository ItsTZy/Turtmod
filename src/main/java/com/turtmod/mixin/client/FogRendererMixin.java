package com.turtmod.mixin.client;

import com.turtmod.visual.FogTweaks;
import net.minecraft.class_4184;
import net.minecraft.class_5636;
import net.minecraft.class_638;
import net.minecraft.class_758;
import net.minecraft.class_9779;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

/**
 * Fog Tweaks hook (1.21.11, class_758 = fog renderer): method_3211(camera, viewChunks, tick, f, world) builds the fog
 * and uploads it with method_71110(buffer, offset, color, envStart, envEnd, edgeStart, edgeEnd, skyEnd, cloudEnd).
 * method_71652 = camera submersion type (remembered so FogTweaks knows which environment vanilla used).
 */
@Mixin(class_758.class)
public abstract class FogRendererMixin {
   @Unique private static class_4184 turtmod$fogCam;
   @Unique private static class_638 turtmod$fogWorld;
   @Unique private static int turtmod$fogChunks;

   @Inject(method = "method_3211", at = @At("HEAD"), require = 0)
   private void turtmod$fogBegin(class_4184 camera, int chunks, class_9779 tick, float f, class_638 world,
                                 CallbackInfoReturnable<org.joml.Vector4f> cir) {
      turtmod$fogCam = camera;
      turtmod$fogWorld = world;
      turtmod$fogChunks = chunks;
   }

   @Inject(method = "method_71652", at = @At("RETURN"), require = 0)
   private void turtmod$fogSubmersion(class_4184 camera, CallbackInfoReturnable<class_5636> cir) {
      FogTweaks.lastSubmersion = cir.getReturnValue();
   }

   @ModifyArgs(method = "method_3211", at = @At(value = "INVOKE",
      target = "Lnet/minecraft/class_758;method_71110(Ljava/nio/ByteBuffer;ILorg/joml/Vector4f;FFFFFF)V"), require = 0)
   private void turtmod$fogValues(Args args) {
      if (com.turtmod.visual.FogTweaks.active() == null) return;   // fog tweaks off: no copies, no work
      float[] v = {args.get(3), args.get(4), args.get(5), args.get(6), args.get(7), args.get(8)};
      float[] before = v.clone();
      FogTweaks.apply(v, turtmod$fogCam == null ? null : turtmod$fogCam.method_19331(), turtmod$fogWorld, turtmod$fogChunks * 16f);
      for (int i = 0; i < 6; i++) if (v[i] != before[i]) args.set(3 + i, v[i]);
   }
}
