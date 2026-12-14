package com.turtmod.hud;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import net.minecraft.class_10799;
import net.minecraft.class_11231;
import net.minecraft.class_11244;
import net.minecraft.class_332;
import net.minecraft.class_4588;
import net.minecraft.class_8030;
import org.joml.Matrix3x2f;
import org.joml.Matrix3x2fc;

/**
 * Many small solid rectangles sent to the GUI as ONE element. The smooth rounded HUD boxes draw one thin strip per
 * screen-pixel row of their rounded ends (plus anti-aliased end pixels), which used to be dozens of separate fill
 * elements per box, every frame. Between {@link #begin} and {@link #end} {@link #fill} only records the rectangle;
 * {@link #end} submits them all at once (same pipeline, same matrix, same scissor, same order = same picture).
 * Render thread only; not re-entrant (a nested begin just keeps batching into the outer one).
 */
public final class GuiBatch {
   private static float[] q = new float[5 * 64];   // x0 y0 x1 y1 color(bits)
   private static int n;
   private static int depth;

   private GuiBatch() {
   }

   public static void begin() {
      if (depth++ == 0) n = 0;
   }

   public static void fill(class_332 c, int x0, int y0, int x1, int y1, int argb) {
      if (depth == 0) {
         c.method_25294(x0, y0, x1, y1, argb);
         return;
      }
      if (x0 == x1 || y0 == y1 || argb >>> 24 == 0) return;
      if ((n + 1) * 5 > q.length) q = java.util.Arrays.copyOf(q, q.length * 2);
      int i = n * 5;
      q[i] = Math.min(x0, x1);
      q[i + 1] = Math.min(y0, y1);
      q[i + 2] = Math.max(x0, x1);
      q[i + 3] = Math.max(y0, y1);
      q[i + 4] = Float.intBitsToFloat(argb);
      n++;
   }

   /** Submits everything recorded since {@link #begin}, with the context's current matrix and scissor. */
   public static void end(class_332 c) {
      if (depth == 0 || --depth > 0) return;
      if (n == 0) return;
      float minX = Float.MAX_VALUE, minY = Float.MAX_VALUE, maxX = -Float.MAX_VALUE, maxY = -Float.MAX_VALUE;
      for (int i = 0; i < n * 5; i += 5) {
         minX = Math.min(minX, q[i]);
         minY = Math.min(minY, q[i + 1]);
         maxX = Math.max(maxX, q[i + 2]);
         maxY = Math.max(maxY, q[i + 3]);
      }
      Matrix3x2f pose = new Matrix3x2f(c.method_51448());
      class_8030 scissor = c.field_44659.method_70863();
      class_8030 area = new class_8030((int) Math.floor(minX), (int) Math.floor(minY), (int) Math.ceil(maxX - minX), (int) Math.ceil(maxY - minY)).method_71523(pose);
      class_8030 bounds = scissor != null ? scissor.method_49701(area) : area;
      c.field_59826.method_70919(new Quads(java.util.Arrays.copyOf(q, n * 5), pose, scissor, bounds));
      n = 0;
   }

   private record Quads(float[] q, Matrix3x2fc pose, class_8030 scissor, class_8030 bounds) implements class_11244 {
      @Override
      public void method_70917(class_4588 v) {
         for (int i = 0; i < this.q.length; i += 5) {
            int col = Float.floatToRawIntBits(this.q[i + 4]);
            float x0 = this.q[i], y0 = this.q[i + 1], x1 = this.q[i + 2], y1 = this.q[i + 3];
            v.method_70815(this.pose, x0, y0).method_39415(col);
            v.method_70815(this.pose, x0, y1).method_39415(col);
            v.method_70815(this.pose, x1, y1).method_39415(col);
            v.method_70815(this.pose, x1, y0).method_39415(col);
         }
      }

      @Override
      public RenderPipeline comp_4055() {
         return class_10799.field_56879;
      }

      @Override
      public class_11231 comp_4056() {
         return class_11231.method_70899();
      }

      @Override
      public class_8030 comp_4069() {
         return this.scissor;
      }

      @Override
      public class_8030 comp_4274() {
         return this.bounds;
      }
   }
}
