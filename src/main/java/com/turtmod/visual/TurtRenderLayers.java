package com.turtmod.visual;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.DepthTestFunction;
import net.minecraft.class_10799;
import net.minecraft.class_12245;
import net.minecraft.class_12247;
import net.minecraft.class_12249;
import net.minecraft.class_1921;
import net.minecraft.class_2960;

/**
 * Line and fill render layers for the Block Outline and Hitboxes depth modes (1.21.11). Vanilla only has depth-tested
 * lines, so "Through Walls" (no depth test) and "Hidden Parts Only" (drawn only where something is in front: greater
 * depth test) get their own pipelines built from vanilla's lines / debug-quads snippets. Used for the BLOCK OUTLINE
 * only: hitboxes always stay depth-tested (seeing players through walls is ESP, a cheat).
 */
public final class TurtRenderLayers {
   private TurtRenderLayers() {
   }

   public enum Depth {
      NORMAL, THROUGH_WALLS, HIDDEN_ONLY
   }

   private static class_1921 linesNoDepth, linesHidden, quadsNoDepth, quadsHidden;

   private static RenderPipeline pipeline(RenderPipeline.Snippet base, String name, DepthTestFunction depth, boolean bias) {
      RenderPipeline.Builder b = RenderPipeline.builder(base).withLocation(class_2960.method_60655("turtmod", "pipeline/" + name))
         .withDepthTestFunction(depth).withDepthWrite(false).withCull(false);
      return class_10799.method_67887(b.build());
   }

   private static class_1921 layer(String name, RenderPipeline p, boolean lines) {
      class_12247.class_12248 s = class_12247.method_75927(p);
      s = lines ? s.method_75930(class_12245.field_63976) : s.method_75937();
      return class_1921.method_75940("turtmod_" + name, s.method_75938());
   }

   public static class_1921 lines(Depth d) {
      if (d == Depth.THROUGH_WALLS) {
         if (linesNoDepth == null) linesNoDepth = layer("lines_no_depth", pipeline(class_10799.field_56859, "lines_no_depth", DepthTestFunction.NO_DEPTH_TEST, false), true);
         return linesNoDepth;
      }
      if (d == Depth.HIDDEN_ONLY) {
         if (linesHidden == null) linesHidden = layer("lines_hidden", pipeline(class_10799.field_56859, "lines_hidden", DepthTestFunction.GREATER_DEPTH_TEST, false), true);
         return linesHidden;
      }
      return class_12249.method_76015();
   }

   public static class_1921 quads(Depth d) {
      if (d == Depth.THROUGH_WALLS) {
         if (quadsNoDepth == null) quadsNoDepth = layer("quads_no_depth", pipeline(class_10799.field_56860, "quads_no_depth", DepthTestFunction.NO_DEPTH_TEST, false), false);
         return quadsNoDepth;
      }
      if (d == Depth.HIDDEN_ONLY) {
         if (quadsHidden == null) quadsHidden = layer("quads_hidden", pipeline(class_10799.field_56860, "quads_hidden", DepthTestFunction.GREATER_DEPTH_TEST, false), false);
         return quadsHidden;
      }
      return class_12249.method_76023();   // vanilla debug quads (a depth bias leaked through walls far away)
   }

   public static Depth of(Object configEnum) {
      if (configEnum == null) return Depth.NORMAL;
      try {
         return Depth.valueOf(((Enum<?>) configEnum).name());
      } catch (IllegalArgumentException e) {
         return Depth.NORMAL;
      }
   }
}
