package com.turtmod.visual;

import com.turtmod.TurtModClient;
import com.turtmod.config.GradientKeys;
import com.turtmod.config.TurtModConfig;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.class_1297;
import net.minecraft.class_1309;
import net.minecraft.class_1588;
import net.minecraft.class_1296;
import net.minecraft.class_1657;
import net.minecraft.class_12249;
import net.minecraft.class_238;
import net.minecraft.class_243;
import net.minecraft.class_310;
import net.minecraft.class_4588;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * Hitbox gradients (round 9, Phase 8). Vanilla 1.21.11 draws every hitbox in one batch in one colour, so in
 * "Gradient" mode TurtMod switches vanilla's hitbox drawing off (HitboxVanillaCancelMixin, live, no restart) and
 * draws its own from Fabric's AFTER_ENTITIES event with per-vertex colours:
 * <ul>
 *   <li>multi-stop gradients from bottom to top (vertical edges are split at each stop so every stop is exact);</li>
 *   <li>hurt / target / in-range colours can be gradients too, and the hurt colour fades back as the hurt timer runs out;</li>
 *   <li>optional translucent fill, an eye-height line, and a look vector with a real length setting;</li>
 *   <li>camera offset subtracted in double precision (no jitter far from 0,0), lines clipped at the near plane.</li>
 * </ul>
 * Shown while F3+B hitboxes are on (vanilla's own switch), or always with "Always Show".
 */
public final class HitboxGradientRenderer {
   private HitboxGradientRenderer() {
   }

   public static boolean active(TurtModConfig cfg) {
      return cfg != null && cfg.misc.enabled && cfg.hud.customHitboxes;   // TurtMod always draws them when Hitboxes is on
   }

   private static class_243 cam;
   /** entity type -> registry id, so the per-entity colour lookup doesn't build a string every frame. */
   private static final java.util.Map<net.minecraft.class_1299<?>, String> TYPE_IDS = new java.util.IdentityHashMap<>();
   private static Vector3f fwd;
   private static final Vector3f TMP = new Vector3f();

   // ── Totem pop ghost: a gold outline + soft fill where a player popped, fading over 1.5 s ──
   private record Ghost(class_238 box, long at) {
   }

   private static final java.util.List<Ghost> GHOSTS = new java.util.ArrayList<>();

   public static void popGhost(class_1297 player) {
      TurtModConfig c = TurtModClient.getConfig();
      if (c == null || !c.misc.enabled || !c.visual.totemPopGhost) return;
      GHOSTS.add(new Ghost(player.method_5829(), System.currentTimeMillis()));
      if (GHOSTS.size() > 16) GHOSTS.remove(0);
   }

   private static void renderGhosts(WorldRenderContext ctx, class_310 mc) {
      long now = System.currentTimeMillis();
      GHOSTS.removeIf(g -> now - g.at() > 1500);
      if (GHOSTS.isEmpty() || ctx.matrices() == null || ctx.consumers() == null) return;
      var camera = mc.field_1773.method_19418();
      cam = camera.method_71156();
      fwd = camera.method_23767().transform(new Vector3f(0, 0, -1));
      Matrix4f m = ctx.matrices().method_23760().method_23761();
      class_4588 q = ctx.consumers().method_73477(class_12249.method_76023());
      for (Ghost g : GHOSTS) {
         float k = 1f - (now - g.at()) / 1500f;
         int a = Math.round(70 * k);
         fill(q, m, g.box().method_1014(0.05 * (1 - k)), new Grad(new int[]{0xFFFFC94A}), a);
      }
      flush(ctx, class_12249.method_76023());
      class_4588 vc = ctx.consumers().method_73477(class_12249.method_76015());
      for (Ghost g : GHOSTS) {
         float k = 1f - (now - g.at()) / 1500f;
         int col = (Math.round(255 * k) << 24) | 0xFFC94A;
         outline(vc, m, g.box().method_1014(0.05 * (1 - k)), new Grad(new int[]{col}), 2.5f);
      }
      flush(ctx, class_12249.method_76015());
   }

   public static void render(WorldRenderContext ctx) {
      TurtModConfig cfg = TurtModClient.getConfig();
      class_310 mc = class_310.method_1551();
      if (!GHOSTS.isEmpty()) renderGhosts(ctx, mc);
      if (!active(cfg) || mc.field_1687 == null || mc.field_1724 == null || ctx.matrices() == null || ctx.consumers() == null) return;
      boolean f3b = mc.field_61504 != null && mc.field_61504.method_72772(net.minecraft.class_11631.field_61581);
      if (!f3b && !cfg.hud.hitboxAlwaysShow && PreviewSim.active() != PreviewSim.Sim.DUMMY) return;
      if (cfg.hud.hitboxWeaponOnly && !holdingWeapon(mc)) return;

      var camera = mc.field_1773.method_19418();
      cam = camera.method_71156();
      fwd = camera.method_23767().transform(new Vector3f(0, 0, -1));
      float td = mc.method_61966().method_60637(false);
      Matrix4f m = ctx.matrices().method_23760().method_23761();
      float width = Math.max(0.5f, cfg.hud.hitboxLineWidth / 10f);
      DEPTH = TurtRenderLayers.Depth.NORMAL;   // never through walls: that would be ESP (a cheat on every server)
      CORNER = EdgeDraw.corner(cfg.hud.hitboxCornerPercent);
      TAPER = EdgeDraw.taper(cfg.hud.hitboxTaperPercent);
      class_1297 targeted = mc.field_1765 instanceof net.minecraft.class_3966 ehr ? ehr.method_17782() : null;
      double maxSq = (double) cfg.hud.hitboxMaxDistance * cfg.hud.hitboxMaxDistance;
      boolean firstPerson = mc.field_1690.method_31044() == net.minecraft.class_5498.field_26664;   // same check vanilla uses

      // which entities to draw, and their boxes: worked out ONCE per frame (both passes used to redo it)
      // the candidates (type / setting / distance checks over EVERY entity) change at most once a game tick:
      // worked out 20 times a second instead of every frame
      long tick = mc.field_1724.field_6012;   // player age: +1 every client tick, never frozen by the server
      if (tick != candTick || firstPerson != candFirst || cfg != candCfg || mc.field_1687 != candWorld) {
         candTick = tick;
         candFirst = firstPerson;
         candCfg = cfg;
         candWorld = mc.field_1687;
         CAND.clear();
         for (class_1297 e : mc.field_1687.method_18112()) if (shouldDraw(e, mc, cfg, maxSq, firstPerson)) CAND.add(e);
      }
      VIS_E.clear();
      VIS_B.clear();
      for (int ci = 0, cn = CAND.size(); ci < cn; ci++) {
         class_1297 e = CAND.get(ci);
         if (e.method_31481() || behind(e)) continue;   // removed this frame / nothing of it can be on screen
         VIS_E.add(e);
         VIS_B.add(box(e, td));
      }
      if (VIS_E.isEmpty()) return;
      // pass 1: fills (translucent quads), pass 2: lines, so the two buffers never interleave
      if (cfg.hud.hitboxFillAlpha > 0 || cfg.hud.hitboxFillHurt > 0 || cfg.hud.hitboxFillTarget > 0 || cfg.hud.hitboxFillInRange > 0) {
         class_4588 q = ctx.consumers().method_73477(TurtRenderLayers.quads(DEPTH));
         for (int vi = 0, vn = VIS_E.size(); vi < vn; vi++) {
            class_1297 e = VIS_E.get(vi);
            class_238 b = VIS_B.get(vi);
            Grad g = grad(e, targeted, cfg);
            int a = switch (lastState) {   // each state can have its own fill (e.g. fill only while hurt)
               case 1 -> cfg.hud.hitboxFillHurt;
               case 2 -> cfg.hud.hitboxFillTarget;
               case 3 -> cfg.hud.hitboxFillInRange;
               default -> -1;
            };
            if (a < 0) a = cfg.hud.hitboxFillAlpha;
            if (a > 0) fill(q, m, b, g, Math.round(a * fadeFor(e, cfg)));
         }
         flush(ctx, TurtRenderLayers.quads(DEPTH));
      }
      class_4588 vc = ctx.consumers().method_73477(TurtRenderLayers.lines(DEPTH));
      for (int vi = 0, vn = VIS_E.size(); vi < vn; vi++) {
         class_1297 e = VIS_E.get(vi);
         class_238 b = VIS_B.get(vi);
         Grad g = grad(e, targeted, cfg);
         FADE = fadeFor(e, cfg);
         outline(vc, m, b, g, width);
         boolean clean = cfg.hud.cleanDebugHitboxes;   // "Clean Debug Hitboxes": just the box, like before
         if (e instanceof class_1309 && !clean) {   // eye height: a red ring, exactly like vanilla
            double ey = b.field_1322 + e.method_5751();
            int c = 0xFFFF0000;
            line(vc, m, b.field_1323, ey, b.field_1321, b.field_1320, ey, b.field_1321, c, c, width);
            line(vc, m, b.field_1320, ey, b.field_1321, b.field_1320, ey, b.field_1324, c, c, width);
            line(vc, m, b.field_1320, ey, b.field_1324, b.field_1323, ey, b.field_1324, c, c, width);
            line(vc, m, b.field_1323, ey, b.field_1324, b.field_1323, ey, b.field_1321, c, c, width);
         }
         if (!clean && cfg.hud.hitboxLookLength > 0) {   // look line: blue, 2 blocks like vanilla (length is a setting)
            class_243 eye = e.method_30950(td).method_1031(0, e.method_5751(), 0);
            class_243 end = eye.method_1019(e.method_5828(td).method_1021(cfg.hud.hitboxLookLength / 10.0));
            int c = 0xFF0000FF;
            line(vc, m, eye.field_1352, eye.field_1351, eye.field_1350, end.field_1352, end.field_1351, end.field_1350, c, c, width);
         }
         if (!clean && e.method_5854() != null) {   // riding: vanilla's small yellow box on the vehicle
            class_1297 v = e.method_5854();
            class_243 vp = v.method_30950(td);
            double r = Math.min(v.method_17681(), e.method_17681()) / 2.0, vy = vp.field_1351 + v.method_17682();
            outline(vc, m, new class_238(vp.field_1352 - r, vy, vp.field_1350 - r, vp.field_1352 + r, vy + 0.0625, vp.field_1350 + r),
               new Grad(new int[]{0xFFFFFF00}), width);
         }
      }
      flush(ctx, TurtRenderLayers.lines(DEPTH));
   }

   /** Draw a finished layer now (class_4597.class_4598.method_22994), so fills and lines never share a batch. */
   private static void flush(WorldRenderContext ctx, net.minecraft.class_1921 layer) {
      if (ctx.consumers() instanceof net.minecraft.class_4597.class_4598 imm) imm.method_22994(layer);
   }

   private static boolean holdingWeapon(class_310 mc) {
      var st = mc.field_1724.method_6047();
      if (st.method_7960()) return false;
      String id = net.minecraft.class_7923.field_41178.method_10221(st.method_7909()).method_12832();
      return id.endsWith("_sword") || id.endsWith("_axe") || id.equals("mace") || id.endsWith("_spear") || id.equals("trident");
   }

   private static boolean shouldDraw(class_1297 e, class_310 mc, TurtModConfig cfg, double maxSq, boolean firstPerson) {
      if (PreviewSim.isDummy(e)) return true;   // menu preview dummy
      if (e == mc.field_1724 && (!cfg.hud.hitboxSelf || firstPerson)) return false;
      if (e.method_5767() && !(e instanceof class_1657 p && cfg.hud.hitboxShowInvisible && hasArmor(p))) return false;
      if (cfg.hud.hitboxHideFireworks && e instanceof net.minecraft.class_1671) return false;
      if (e.method_5858(mc.field_1724) > maxSq) return false;
      if (e instanceof class_1657) return cfg.hud.hitboxPlayers;
      if (e instanceof class_1588) return cfg.hud.hitboxHostile;
      return e instanceof class_1296 ? cfg.hud.hitboxPassive : cfg.hud.hitboxOthers;
   }

   /** Whole box behind the camera plane (centre distance along the view < -radius). */
   private static boolean behind(class_1297 e) {
      if (PreviewSim.isDummy(e)) return false;
      double w = e.method_17681(), h = e.method_17682();
      double r = Math.sqrt(w * w * 0.5 + h * h * 0.25) + 0.5;   // + margin for movement within the frame
      double dx = e.method_23317() - cam.field_1352, dy = e.method_23318() + h * 0.5 - cam.field_1351, dz = e.method_23321() - cam.field_1350;
      return dx * fwd.x + dy * fwd.y + dz * fwd.z < -r;
   }

   private static boolean hasArmor(class_1657 p) {
      return !p.method_6118(net.minecraft.class_1304.field_6169).method_7960() || !p.method_6118(net.minecraft.class_1304.field_6174).method_7960()
         || !p.method_6118(net.minecraft.class_1304.field_6172).method_7960() || !p.method_6118(net.minecraft.class_1304.field_6166).method_7960();
   }

   /** Interpolated box for this frame (moves smoothly between ticks). */
   private static final java.util.ArrayList<class_1297> CAND = new java.util.ArrayList<>();
   private static long candTick = Long.MIN_VALUE;
   private static boolean candFirst;
   private static Object candCfg, candWorld;
   private static final java.util.ArrayList<class_1297> VIS_E = new java.util.ArrayList<>();
   private static final java.util.ArrayList<class_238> VIS_B = new java.util.ArrayList<>();

   private static class_238 box(class_1297 e, float td) {
      class_243 off = e.method_30950(td).method_1020(e.method_73189());
      return e.method_5829().method_997(off);
   }

   /** A vertical gradient (stops bottom -> top), or a solid colour. */
   private record Grad(int[] stops) {
      int at(float t) {
         if (stops.length == 1) return stops[0];
         t = Math.max(0f, Math.min(1f, t));
         float s = t * (stops.length - 1);
         int i = Math.min(stops.length - 2, (int) Math.floor(s));
         return lerp(stops[i], stops[i + 1], s - i);
      }
   }

   private static final it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap<Grad> SOLIDS = new it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap<>();
   private static final java.util.Map<int[], Grad> GRADS = new java.util.WeakHashMap<>();

   private static Grad solidOrGradient(TurtModConfig cfg, String key, int solid) {
      TurtModConfig.GradientDef d = cfg.gradients.get(key);
      if (d != null && d.isGradient()) return GRADS.computeIfAbsent(d.stops, Grad::new);   // same stops array -> same Grad
      Grad g = SOLIDS.get(solid);
      if (g == null) {
         if (SOLIDS.size() > 64) SOLIDS.clear();
         SOLIDS.put(solid, g = new Grad(new int[]{solid}));
      }
      return g;
   }

   /** State of the last grad() call: 0 normal / own entity colour, 1 hurt, 2 looked at, 3 in range. */
   private static int lastState;

   private static Grad grad(class_1297 e, class_1297 targeted, TurtModConfig cfg) {
      lastState = 0;
      Grad base = solidOrGradient(cfg, GradientKeys.HITBOX, cfg.hud.hitboxColor);
      if (cfg.hud.hitboxHurtColorEnabled && e instanceof class_1309 l && l.field_6235 > 0) {
         lastState = 1;
         // fade from the hurt colour back to normal as the 10-tick hurt timer runs out
         Grad hurt = solidOrGradient(cfg, GradientKeys.HITBOX_HURT, cfg.hud.hitboxHurtColor);
         float k = Math.min(1f, l.field_6235 / 10f);
         int n = Math.max(hurt.stops.length, base.stops.length);
         int[] out = new int[n];
         for (int i = 0; i < n; i++) {
            float t = n == 1 ? 0 : i / (float) (n - 1);
            out[i] = lerp(base.at(t), hurt.at(t), k);
         }
         return new Grad(out);
      }
      if (cfg.hud.hitboxChangeTargetColor && targeted == e) {
         lastState = 2;
         return solidOrGradient(cfg, GradientKeys.HITBOX_TARGET, cfg.hud.hitboxTargetColor);
      }
      if (cfg.hud.hitboxInRangeOn) {
         var me = class_310.method_1551().field_1724;
         if (me != null && me != e && me.method_56094(e, 0.0)) {
            lastState = 3;
            return solidOrGradient(cfg, GradientKeys.HITBOX_IN_RANGE, cfg.hud.hitboxInRangeColor);
         }
      }
      if (cfg.hud.hitboxEntityColors == null || cfg.hud.hitboxEntityColors.isEmpty()) return base;
      String id = TYPE_IDS.computeIfAbsent(e.method_5864(), t -> net.minecraft.class_7923.field_41177.method_10221(t).toString());
      Integer custom = cfg.hud.hitboxEntityColors.get(id);
      return custom != null ? solidOrGradient(cfg, GradientKeys.HITBOX_ENTITY + id, custom) : base;
   }

   private static TurtRenderLayers.Depth DEPTH = TurtRenderLayers.Depth.NORMAL;
   private static float CORNER = 0f, TAPER = 1f;

   /** One reused edge painter (render thread only): no arrays or lambdas per box per frame. */
   private static final class Painter implements EdgeDraw.Color, EdgeDraw.Line {
      class_4588 vc;
      Matrix4f m;
      Grad g;
      double y1, span;

      @Override
      public int at(double x, double y, double z) {
         return this.g.at((float) Math.max(0, Math.min(1, (y - this.y1) / this.span)));
      }

      @Override
      public void line(double ax, double ay, double az, double bx, double by, double bz, int ca, int cb, float wa, float wb) {
         HitboxGradientRenderer.line(this.vc, this.m, ax, ay, az, bx, by, bz, ca, cb, wa, wb);
      }
   }

   private static final Painter PAINTER = new Painter();
   private static final double[] EDGES = new double[72];

   private static void outline(class_4588 vc, Matrix4f m, class_238 b, Grad g, float w) {
      double x1 = b.field_1323, y1 = b.field_1322, z1 = b.field_1321, x2 = b.field_1320, y2 = b.field_1325, z2 = b.field_1324;
      Painter p = PAINTER;
      p.vc = vc;
      p.m = m;
      p.g = g;
      p.y1 = y1;
      p.span = Math.max(1e-6, y2 - y1);
      int seg = Math.max(1, g.stops.length - 1);
      if (com.turtmod.utils.DetailBudget.level() > 0) seg = 1;   // low FPS: one segment per edge (still blends end to end)
      double[] e = EDGES;   // bottom ring, top ring, then the vertical edges (6 numbers each)
      int i = 0;
      i = put(e, i, x1, y1, z1, x2, y1, z1); i = put(e, i, x2, y1, z1, x2, y1, z2); i = put(e, i, x2, y1, z2, x1, y1, z2); i = put(e, i, x1, y1, z2, x1, y1, z1);
      i = put(e, i, x1, y2, z1, x2, y2, z1); i = put(e, i, x2, y2, z1, x2, y2, z2); i = put(e, i, x2, y2, z2, x1, y2, z2); i = put(e, i, x1, y2, z2, x1, y2, z1);
      i = put(e, i, x1, y1, z1, x1, y2, z1); i = put(e, i, x2, y1, z1, x2, y2, z1); i = put(e, i, x2, y1, z2, x2, y2, z2); put(e, i, x1, y1, z2, x1, y2, z2);
      for (int k = 0; k < 12; k++) {
         int o = k * 6;
         EdgeDraw.edge(p, p, e[o], e[o + 1], e[o + 2], e[o + 3], e[o + 4], e[o + 5], w, CORNER, TAPER, k >= 8 ? seg : 1);
      }
      p.vc = null;   // don't hold the buffer between frames
   }

   private static int put(double[] e, int i, double a, double b, double c, double d, double f, double g) {
      e[i] = a; e[i + 1] = b; e[i + 2] = c; e[i + 3] = d; e[i + 4] = f; e[i + 5] = g;
      return i + 6;
   }

   private static void fill(class_4588 q, Matrix4f m, class_238 b, Grad g, int alpha) {
      int a = Math.max(0, Math.min(255, alpha)) << 24;
      int lo = (g.at(0f) & 0xFFFFFF) | a, hi = (g.at(1f) & 0xFFFFFF) | a;
      float x1 = rx(b.field_1323), y1 = ry(b.field_1322), z1 = rz(b.field_1321), x2 = rx(b.field_1320), y2 = ry(b.field_1325), z2 = rz(b.field_1324);
      quad(q, m, x1, y1, z1, lo, x2, y1, z1, lo, x2, y1, z2, lo, x1, y1, z2, lo);             // bottom
      quad(q, m, x1, y2, z1, hi, x1, y2, z2, hi, x2, y2, z2, hi, x2, y2, z1, hi);             // top
      // side faces in bands split at each gradient stop, so a multi-colour gradient fills exactly like the outline
      int seg = Math.max(1, g.stops.length - 1);
      for (int s = 0; s < seg; s++) {
         float t0 = s / (float) seg, t1 = (s + 1) / (float) seg;
         float ya = y1 + (y2 - y1) * t0, yb = y1 + (y2 - y1) * t1;
         int ca = (g.at(t0) & 0xFFFFFF) | a, cb = (g.at(t1) & 0xFFFFFF) | a;
         quad(q, m, x1, ya, z1, ca, x1, yb, z1, cb, x2, yb, z1, cb, x2, ya, z1, ca);             // north
         quad(q, m, x1, ya, z2, ca, x2, ya, z2, ca, x2, yb, z2, cb, x1, yb, z2, cb);             // south
         quad(q, m, x1, ya, z1, ca, x1, ya, z2, ca, x1, yb, z2, cb, x1, yb, z1, cb);             // west
         quad(q, m, x2, ya, z1, ca, x2, yb, z1, cb, x2, yb, z2, cb, x2, ya, z2, ca);             // east
      }
   }

   private static void quad(class_4588 q, Matrix4f m, float ax, float ay, float az, int ca, float bx, float by, float bz, int cb,
                            float cx, float cy, float cz, int cc, float dx, float dy, float dz, int cd) {
      q.method_22918(m, ax, ay, az).method_39415(ca);
      q.method_22918(m, bx, by, bz).method_39415(cb);
      q.method_22918(m, cx, cy, cz).method_39415(cc);
      q.method_22918(m, dx, dy, dz).method_39415(cd);
   }

   // camera-relative in double precision, then float (no jitter far from the world origin)
   private static float rx(double x) { return (float) (x - cam.field_1352); }
   private static float ry(double y) { return (float) (y - cam.field_1351); }
   private static float rz(double z) { return (float) (z - cam.field_1350); }

   /** One line with per-end colours, clipped at the near plane so boxes right next to you don't smear. */
   private static void line(class_4588 vc, Matrix4f m, double ax, double ay, double az, double bx, double by, double bz, int ca, int cb, float w) {
      line(vc, m, ax, ay, az, bx, by, bz, ca, cb, w, w);
   }

   private static void line(class_4588 vc, Matrix4f m, double ax, double ay, double az, double bx, double by, double bz, int ca, int cb, float w, float w2) {
      float x0 = rx(ax), y0 = ry(ay), z0 = rz(az), x1 = rx(bx), y1 = ry(by), z1 = rz(bz);
      float d0 = x0 * fwd.x + y0 * fwd.y + z0 * fwd.z, d1 = x1 * fwd.x + y1 * fwd.y + z1 * fwd.z;
      final float near = 0.05f;
      if (d0 < near && d1 < near) return;   // fully behind the camera
      if (d0 < near || d1 < near) {
         float t = (near - d0) / (d1 - d0);
         float cx = x0 + (x1 - x0) * t, cy = y0 + (y1 - y0) * t, cz = z0 + (z1 - z0) * t;
         int cc = lerp(ca, cb, t);
         if (d0 < near) { x0 = cx; y0 = cy; z0 = cz; ca = cc; } else { x1 = cx; y1 = cy; z1 = cz; cb = cc; }
      }
      ca = mulAlpha(ca, FADE);
      cb = mulAlpha(cb, FADE);
      float nx = x1 - x0, ny = y1 - y0, nz = z1 - z0;   // normal = direction, un-normalised (vanilla does the same)
      m.transformPosition(x0, y0, z0, TMP);   // round 12 (JFR): one reused vector instead of a new one per vertex
      vc.method_22912(TMP.x, TMP.y, TMP.z).method_39415(ca).method_22914(nx, ny, nz).method_75298(w);
      m.transformPosition(x1, y1, z1, TMP);
      vc.method_22912(TMP.x, TMP.y, TMP.z).method_39415(cb).method_22914(nx, ny, nz).method_75298(w2);
   }

   /** Round 12 "Fade With Distance": alpha x (1 at 30% of the max distance -> 0.15 at the max). */
   private static float FADE = 1f;

   public static float fadeFor(class_1297 e, TurtModConfig cfg) {
      net.minecraft.class_746 me = net.minecraft.class_310.method_1551().field_1724;
      if (cfg == null || !cfg.hud.hitboxDistanceFade || me == null || e == me) return 1f;
      double max = Math.max(1.0, cfg.hud.hitboxMaxDistance), d = Math.sqrt(e.method_5858(me));
      return (float) Math.max(0.15, Math.min(1.0, 1.0 - (d - 0.3 * max) / (0.7 * max)));
   }

   public static int fade(int argb, class_1297 e, TurtModConfig cfg) {
      return mulAlpha(argb, fadeFor(e, cfg));
   }

   private static int mulAlpha(int argb, float f) {
      if (f >= 1f) return argb;
      return (Math.round((argb >>> 24) * f) << 24) | (argb & 0xFFFFFF);
   }

   private static int lerp(int a, int b, float t) {
      int aa = a >>> 24, ar = (a >> 16) & 0xFF, ag = (a >> 8) & 0xFF, ab = a & 0xFF;
      int ba = b >>> 24, br = (b >> 16) & 0xFF, bg = (b >> 8) & 0xFF, bb = b & 0xFF;
      return (Math.round(aa + (ba - aa) * t) << 24) | (Math.round(ar + (br - ar) * t) << 16)
         | (Math.round(ag + (bg - ag) * t) << 8) | Math.round(ab + (bb - ab) * t);
   }
}
