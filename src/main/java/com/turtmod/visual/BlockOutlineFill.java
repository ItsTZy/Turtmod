package com.turtmod.visual;

import com.turtmod.TurtModClient;
import com.turtmod.config.TurtModConfig;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.class_12074;
import net.minecraft.class_12249;
import net.minecraft.class_238;
import net.minecraft.class_243;
import net.minecraft.class_2338;
import net.minecraft.class_310;
import net.minecraft.class_4587;
import net.minecraft.class_4588;
import org.joml.Matrix4f;

/**
 * Block Outline "Fill faces": tints the faces of the block you look at with the outline color (like Blocky
 * Outline). Drawn from Fabric's BEFORE_BLOCK_OUTLINE event as translucent quads (vanilla debug_quads layer,
 * class_12249.method_76023; outline state class_12074: comp_4932 = pos, comp_4935 = outline shape).
 */
public final class BlockOutlineFill {
   private BlockOutlineFill() {
   }

   public static boolean render(WorldRenderContext ctx, class_12074 state) {
      TurtModConfig cfg = TurtModClient.getConfig();
      if (cfg == null || !cfg.misc.enabled || !cfg.visual.recolorBlockOutline || !cfg.visual.blockOutlineFill
            || state == null || ctx.matrices() == null || ctx.consumers() == null) {
         return true;
      }
      class_2338 pos = state.comp_4932();
      class_238 box;
      try {
         box = state.comp_4935().method_1107();
      } catch (RuntimeException e) {
         return true;   // empty shape
      }
      class_243 cam = class_310.method_1551().field_1773.method_19418().method_71156();
      float e = 0.002f;   // tiny inflate so the fill doesn't z-fight with the block
      float x1 = (float) (pos.method_10263() + box.field_1323 - cam.field_1352) - e, y1 = (float) (pos.method_10264() + box.field_1322 - cam.field_1351) - e,
            z1 = (float) (pos.method_10260() + box.field_1321 - cam.field_1350) - e;
      float x2 = (float) (pos.method_10263() + box.field_1320 - cam.field_1352) + e, y2 = (float) (pos.method_10264() + box.field_1325 - cam.field_1351) + e,
            z2 = (float) (pos.method_10260() + box.field_1324 - cam.field_1350) + e;

      int rgb;
      if (cfg.visual.blockOutlineRainbow) {
         float speed = Math.max(0.1F, cfg.visual.blockOutlineRainbowSpeed);
         rgb = java.awt.Color.HSBtoRGB((System.currentTimeMillis() % 100000L) / 1000f * speed * 0.05f % 1f, 1f, 1f) & 0xFFFFFF;
      } else {
         rgb = (cfg.visual.blockOutlineFillOwnColor ? cfg.visual.blockOutlineFillColor : cfg.visual.blockOutlineColor) & 0xFFFFFF;
      }
      int color = (Math.max(0, Math.min(255, cfg.visual.blockOutlineFillAlpha)) << 24) | rgb;
      // gradient (bottom -> top): the fill's own gradient, or the outline's when the fill uses the outline colour
      TurtModConfig.GradientDef g = cfg.visual.blockOutlineRainbow ? null
         : cfg.gradients.get(cfg.visual.blockOutlineFillOwnColor ? com.turtmod.config.GradientKeys.BLOCK_OUTLINE_FILL : com.turtmod.config.GradientKeys.BLOCK_OUTLINE);
      if (g != null && g.isGradient()) {
         int a = color & 0xFF000000;
         BOT = a | (g.colorAt(0f) & 0xFFFFFF);
         TOP = a | (g.colorAt(1f) & 0xFFFFFF);
      } else {
         BOT = TOP = color;
      }
      Y_SPLIT = (y1 + y2) / 2f;

      class_4587 matrices = ctx.matrices();
      Matrix4f m = matrices.method_23760().method_23761();
      class_4588 vc = ctx.consumers().method_73477(class_12249.method_76023());
      // 6 faces, 4 vertices each (QUADS)
      quad(vc, m, color, x1, y1, z1, x2, y1, z1, x2, y1, z2, x1, y1, z2); // bottom
      quad(vc, m, color, x1, y2, z1, x1, y2, z2, x2, y2, z2, x2, y2, z1); // top
      // side faces in bands split at each gradient stop, so a multi-colour gradient fills exactly like the outline
      int seg = g != null && g.isGradient() ? Math.max(1, g.stops.length - 1) : 1;
      for (int sgi = 0; sgi < seg; sgi++) {
         float t0 = sgi / (float) seg, t1 = (sgi + 1) / (float) seg;
         float ya = y1 + (y2 - y1) * t0, yb = y1 + (y2 - y1) * t1;
         if (g != null && g.isGradient()) {
            int a = color & 0xFF000000;
            BOT = a | (g.colorAt(t0) & 0xFFFFFF);
            TOP = a | (g.colorAt(t1) & 0xFFFFFF);
         }
         Y_SPLIT = (ya + yb) / 2f;
         quad(vc, m, color, x1, ya, z1, x1, yb, z1, x2, yb, z1, x2, ya, z1); // north
         quad(vc, m, color, x1, ya, z2, x2, ya, z2, x2, yb, z2, x1, yb, z2); // south
         quad(vc, m, color, x1, ya, z1, x1, ya, z2, x1, yb, z2, x1, yb, z1); // west
         quad(vc, m, color, x2, ya, z1, x2, yb, z1, x2, yb, z2, x2, ya, z2); // east
      }
      return true;   // keep drawing the normal outline on top
   }

   private static int BOT, TOP;
   private static float Y_SPLIT;

   /** Each vertex gets the bottom or top colour by its height, so the GPU blends the faces bottom -> top. */
   private static int at(float y) {
      return y < Y_SPLIT ? BOT : TOP;
   }

   private static void quad(class_4588 vc, Matrix4f m, int c, float ax, float ay, float az, float bx, float by, float bz,
                            float cx, float cy, float cz, float dx, float dy, float dz) {
      vc.method_22918(m, ax, ay, az).method_39415(at(ay));
      vc.method_22918(m, bx, by, bz).method_39415(at(by));
      vc.method_22918(m, cx, cy, cz).method_39415(at(cy));
      vc.method_22918(m, dx, dy, dz).method_39415(at(dy));
   }
}
