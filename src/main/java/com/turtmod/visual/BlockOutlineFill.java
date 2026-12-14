package com.turtmod.visual;

import com.turtmod.TurtModClient;
import com.turtmod.config.TurtModConfig;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.class_12074;
import net.minecraft.class_1921;
import net.minecraft.class_238;
import net.minecraft.class_243;
import net.minecraft.class_2338;
import net.minecraft.class_2350;
import net.minecraft.class_310;
import net.minecraft.class_4587;
import net.minecraft.class_4588;
import org.joml.Matrix4f;

/**
 * Block Outline extras, drawn from Fabric's BEFORE_BLOCK_OUTLINE event (outline state class_12074: comp_4932 = pos,
 * comp_4935 = outline shape):
 * <ul>
 *   <li>Fill faces (all / touching air / the face you look at);</li>
 *   <li>Show: Normal / Through Walls / Hidden Parts Only, Corners Only and Taper. When any of those is used TurtMod
 *       draws the outline itself (same colour, gradient, rainbow and width) and vanilla's is skipped.</li>
 * </ul>
 */
public final class BlockOutlineFill {
   private BlockOutlineFill() {
   }

   public static boolean render(WorldRenderContext ctx, class_12074 state) {
      TurtModConfig cfg = TurtModClient.getConfig();
      if (cfg == null || !cfg.misc.enabled || !cfg.visual.recolorBlockOutline || state == null || ctx.matrices() == null || ctx.consumers() == null) {
         return true;
      }
      TurtModConfig.Visual v = cfg.visual;
      TurtRenderLayers.Depth depth = TurtRenderLayers.of(v.blockOutlineDepth);
      float corner = EdgeDraw.corner(v.blockOutlineCornerPercent), taper = EdgeDraw.taper(v.blockOutlineTaperPercent);
      boolean customLines = depth != TurtRenderLayers.Depth.NORMAL || corner > 0f || taper < 1f;
      if (!v.blockOutlineFill && !customLines) return true;
      class_238 box;
      try {
         box = state.comp_4935().method_1107();
      } catch (RuntimeException e) {
         return true;   // empty shape
      }
      class_2338 pos = state.comp_4932();
      class_310 mc = class_310.method_1551();
      class_243 cam = mc.field_1773.method_19418().method_71156();
      if (v.blockOutlineFill) fill(ctx, cfg, depth, pos, box, cam, mc);
      if (!customLines) return true;   // keep vanilla's outline (with TurtMod's colour / width / gradient)

      // --- TurtMod's own outline ---
      int alpha = Math.max(0, Math.min(255, v.blockOutlineAlpha < 0 || v.blockOutlineAlpha > 255 ? 255 : v.blockOutlineAlpha)) << 24;
      TurtModConfig.GradientDef g = v.blockOutlineRainbow ? null : cfg.gradients.get(com.turtmod.config.GradientKeys.BLOCK_OUTLINE);
      boolean grad = g != null && g.isGradient();
      int solid;
      if (v.blockOutlineRainbow) {
         float speed = Math.max(0.1F, v.blockOutlineRainbowSpeed);
         float hue = (float) ((System.currentTimeMillis() % (long) (6000.0F / speed * 6.0F)) / (double) (6000.0F / speed * 6.0F));
         solid = alpha | (java.awt.Color.HSBtoRGB(hue, 1.0F, 1.0F) & 0xFFFFFF);
      } else {
         solid = alpha | (v.blockOutlineColor & 0xFFFFFF);
      }
      float width = v.blockOutlineWidth > 0 ? v.blockOutlineWidth : mc.method_22683().method_75291();
      double ox = pos.method_10263() - cam.field_1352, oy = pos.method_10264() - cam.field_1351, oz = pos.method_10260() - cam.field_1350;
      double minY = box.field_1322, span = Math.max(1e-4, box.field_1325 - box.field_1322);
      EdgeDraw.Color col = grad ? (x, y, z) -> alpha | (g.colorAt((float) Math.max(0, Math.min(1, (y - oy - minY) / span))) & 0xFFFFFF) : (x, y, z) -> solid;
      int stops = grad ? Math.max(1, g.stops.length - 1) : 1;
      class_1921 layer = TurtRenderLayers.lines(depth);
      class_4588 vc = ctx.consumers().method_73477(layer);
      class_4587.class_4665 entry = ctx.matrices().method_23760();
      EdgeDraw.Line out = (ax, ay, az, bx, by, bz, ca, cb, wa, wb) -> {
         org.joml.Vector3f n = new org.joml.Vector3f((float) (bx - ax), (float) (by - ay), (float) (bz - az));
         if (n.lengthSquared() < 1e-12f) return;
         n.normalize();
         vc.method_56824(entry, (float) ax, (float) ay, (float) az).method_39415(ca).method_61959(entry, n).method_75298(wa);
         vc.method_56824(entry, (float) bx, (float) by, (float) bz).method_39415(cb).method_61959(entry, n).method_75298(wb);
      };
      state.comp_4935().method_1104((x1, y1, z1, x2, y2, z2) -> EdgeDraw.edge(out, col,
         x1 + ox, y1 + oy, z1 + oz, x2 + ox, y2 + oy, z2 + oz, width, corner, taper, y1 != y2 ? stops : 1));
      if (ctx.consumers() instanceof net.minecraft.class_4597.class_4598 imm) imm.method_22994(layer);
      return false;   // vanilla's outline is replaced
   }

   private static void fill(WorldRenderContext ctx, TurtModConfig cfg, TurtRenderLayers.Depth depth, class_2338 pos, class_238 box, class_243 cam, class_310 mc) {
      TurtModConfig.Visual v = cfg.visual;
      // which faces: all, only those touching air, or only the one you look at
      boolean[] on = new boolean[6];   // down, up, north, south, west, east
      class_2350[] dirs = {class_2350.field_11033, class_2350.field_11036, class_2350.field_11043, class_2350.field_11035, class_2350.field_11039, class_2350.field_11034};
      TurtModConfig.FillFaces mode = v.blockOutlineFillFaces == null ? TurtModConfig.FillFaces.ALL : v.blockOutlineFillFaces;
      class_2350 looked = mc.field_1765 instanceof net.minecraft.class_3965 bhr ? bhr.method_17780() : null;
      for (int i = 0; i < 6; i++) {
         on[i] = switch (mode) {
            case ALL -> true;
            case TOUCHING_AIR -> mc.field_1687 == null || mc.field_1687.method_8320(pos.method_10093(dirs[i])).method_26215();
            case LOOKED_AT -> dirs[i] == looked;
         };
      }
      float e = 0.002f;   // tiny inflate so the fill doesn't z-fight with the block
      float x1 = (float) (pos.method_10263() + box.field_1323 - cam.field_1352) - e, y1 = (float) (pos.method_10264() + box.field_1322 - cam.field_1351) - e,
            z1 = (float) (pos.method_10260() + box.field_1321 - cam.field_1350) - e;
      float x2 = (float) (pos.method_10263() + box.field_1320 - cam.field_1352) + e, y2 = (float) (pos.method_10264() + box.field_1325 - cam.field_1351) + e,
            z2 = (float) (pos.method_10260() + box.field_1324 - cam.field_1350) + e;

      int rgb;
      if (v.blockOutlineRainbow) {
         float speed = Math.max(0.1F, v.blockOutlineRainbowSpeed);
         rgb = java.awt.Color.HSBtoRGB((System.currentTimeMillis() % 100000L) / 1000f * speed * 0.05f % 1f, 1f, 1f) & 0xFFFFFF;
      } else {
         rgb = (v.blockOutlineFillOwnColor ? v.blockOutlineFillColor : v.blockOutlineColor) & 0xFFFFFF;
      }
      int color = (Math.max(0, Math.min(255, v.blockOutlineFillAlpha)) << 24) | rgb;
      // gradient (bottom -> top): the fill's own gradient, or the outline's when the fill uses the outline colour
      TurtModConfig.GradientDef g = v.blockOutlineRainbow ? null
         : cfg.gradients.get(v.blockOutlineFillOwnColor ? com.turtmod.config.GradientKeys.BLOCK_OUTLINE_FILL : com.turtmod.config.GradientKeys.BLOCK_OUTLINE);
      boolean grad = g != null && g.isGradient();
      int a = color & 0xFF000000;
      BOT = grad ? a | (g.colorAt(0f) & 0xFFFFFF) : color;
      TOP = grad ? a | (g.colorAt(1f) & 0xFFFFFF) : color;
      Y_SPLIT = (y1 + y2) / 2f;

      Matrix4f m = ctx.matrices().method_23760().method_23761();
      class_1921 layer = TurtRenderLayers.quads(depth);
      class_4588 vc = ctx.consumers().method_73477(layer);
      if (on[0]) quad(vc, m, x1, y1, z1, x2, y1, z1, x2, y1, z2, x1, y1, z2); // bottom
      if (on[1]) quad(vc, m, x1, y2, z1, x1, y2, z2, x2, y2, z2, x2, y2, z1); // top
      // side faces in bands split at each gradient stop, so a multi-colour gradient fills exactly like the outline
      int seg = grad ? Math.max(1, g.stops.length - 1) : 1;
      for (int sgi = 0; sgi < seg; sgi++) {
         float t0 = sgi / (float) seg, t1 = (sgi + 1) / (float) seg;
         float ya = y1 + (y2 - y1) * t0, yb = y1 + (y2 - y1) * t1;
         if (grad) {
            BOT = a | (g.colorAt(t0) & 0xFFFFFF);
            TOP = a | (g.colorAt(t1) & 0xFFFFFF);
         }
         Y_SPLIT = (ya + yb) / 2f;
         if (on[2]) quad(vc, m, x1, ya, z1, x1, yb, z1, x2, yb, z1, x2, ya, z1); // north
         if (on[3]) quad(vc, m, x1, ya, z2, x2, ya, z2, x2, yb, z2, x1, yb, z2); // south
         if (on[4]) quad(vc, m, x1, ya, z1, x1, ya, z2, x1, yb, z2, x1, yb, z1); // west
         if (on[5]) quad(vc, m, x2, ya, z1, x2, yb, z1, x2, yb, z2, x2, ya, z2); // east
      }
      if (ctx.consumers() instanceof net.minecraft.class_4597.class_4598 imm) imm.method_22994(layer);
   }

   private static int BOT, TOP;
   private static float Y_SPLIT;

   /** Each vertex gets the bottom or top colour by its height, so the GPU blends the faces bottom -> top. */
   private static int at(float y) {
      return y < Y_SPLIT ? BOT : TOP;
   }

   private static void quad(class_4588 vc, Matrix4f m, float ax, float ay, float az, float bx, float by, float bz,
                            float cx, float cy, float cz, float dx, float dy, float dz) {
      vc.method_22918(m, ax, ay, az).method_39415(at(ay));
      vc.method_22918(m, bx, by, bz).method_39415(at(by));
      vc.method_22918(m, cx, cy, cz).method_39415(at(cy));
      vc.method_22918(m, dx, dy, dz).method_39415(at(dy));
   }
}
