package com.turtmod.mixin.client;

import com.mojang.blaze3d.buffers.GpuBuffer;
import java.util.List;
import java.util.Map;
import net.minecraft.class_279;
import net.minecraft.class_283;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * Live Colour Filter sliders (1.21.11). A post chain (class_279) keeps its passes in field_1497; each pass (class_283)
 * keeps one GPU uniform buffer per uniform block in field_60123, filled once from the JSON. We let those buffers be
 * written to (USAGE_COPY_DST = 8) so TurtMod can put the slider values in every frame.
 */
public final class PostChainAccess {
   private PostChainAccess() {
   }

   @Mixin(class_279.class)
   public interface Chain {
      @Accessor("field_1497")
      List<class_283> turtmod$passes();
   }

   @Mixin(class_283.class)
   public interface Pass {
      @Accessor("field_60123")
      Map<String, GpuBuffer> turtmod$uniforms();
   }

   @Mixin(class_283.class)
   public abstract static class Writable {
      @ModifyArg(method = "<init>", at = @At(value = "INVOKE",
         target = "Lcom/mojang/blaze3d/systems/GpuDevice;createBuffer(Ljava/util/function/Supplier;ILjava/nio/ByteBuffer;)Lcom/mojang/blaze3d/buffers/GpuBuffer;"),
         index = 1, require = 0)
      private int turtmod$copyDst(int usage) {
         return usage | 8;
      }
   }
}
