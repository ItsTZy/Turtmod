package com.turtmod.visual;

import com.turtmod.TurtModClient;
import com.turtmod.config.TurtModConfig;
import java.util.Base64;
import java.util.UUID;
import net.minecraft.class_10799;
import net.minecraft.class_1297;
import net.minecraft.class_1309;
import net.minecraft.class_1657;
import net.minecraft.class_310;
import net.minecraft.class_332;

/**
 * Pixel Crosshair: a crosshair you draw yourself on a pixel grid (ideas from Lunar's crosshair editor,
 * PolyCrosshair and Custom Crosshair Mod), plus pixel indicators you can also redraw (idea from Walksy's
 * Crosshair Addons): target corners, hitmarker, shield blocking and shield break.
 *
 * <p>Every layer is a {@value #N}x{@value #N} grid centred on the screen middle. Pixels are drawn crisp: one grid
 * pixel = one GUI pixel by default, or a fixed number of real screen pixels ("Pixel Size").
 */
public final class PixelCrosshair {
   public static final int N = 21, C = N / 2;

   /** The editable layers. */
   /** The colour each layer is drawn with (each indicator has its own option now). */
   public static int layerColor(TurtModConfig.Visual v, Layer l) {
      return switch (l) {
         case CROSSHAIR -> v.crosshairColor;
         case TARGET -> v.crosshairTargetIndColor;
         case HITMARKER -> v.crosshairHitColor;
         case SHIELD -> v.crosshairShieldColor;
         case SHIELD_BREAK -> v.crosshairShieldBreakColor;
         case ELYTRA -> v.crosshairElytraColor;
         case ROCKET -> v.crosshairRocketColor;
      };
   }

   public static void setLayerColor(TurtModConfig.Visual v, Layer l, int col) {
      switch (l) {
         case CROSSHAIR -> v.crosshairColor = col;
         case TARGET -> v.crosshairTargetIndColor = col;
         case HITMARKER -> v.crosshairHitColor = col;
         case SHIELD -> v.crosshairShieldColor = col;
         case SHIELD_BREAK -> v.crosshairShieldBreakColor = col;
         case ELYTRA -> v.crosshairElytraColor = col;
         case ROCKET -> v.crosshairRocketColor = col;
      }
   }

   public static String layerGradKey(Layer l) {
      return switch (l) {
         case CROSSHAIR -> com.turtmod.config.GradientKeys.CROSSHAIR;
         case TARGET -> com.turtmod.config.GradientKeys.CROSSHAIR_TARGET_IND;
         case HITMARKER -> com.turtmod.config.GradientKeys.CROSSHAIR_HIT;
         case SHIELD -> com.turtmod.config.GradientKeys.CROSSHAIR_SHIELD;
         case SHIELD_BREAK -> com.turtmod.config.GradientKeys.CROSSHAIR_SHIELD_BREAK;
         case ELYTRA -> com.turtmod.config.GradientKeys.CROSSHAIR_ELYTRA;
         case ROCKET -> com.turtmod.config.GradientKeys.CROSSHAIR_ROCKET;
      };
   }

   public enum Layer {
      CROSSHAIR("Crosshair"),
      TARGET("Target"),
      HITMARKER("Hit"),
      SHIELD("Shield"),
      SHIELD_BREAK("Break"),
      ELYTRA("Elytra"),
      ROCKET("Rocket");

      public final String label;

      Layer(String label) {
         this.label = label;
      }
   }

   private static int hitTicks, breakTicks;
   // firework boost on us: ticks left / total, refreshed every tick by FireworkBoostMixin while the rocket lives
   private static float boostLeft, boostTotal;
   private static UUID lastAttacked;
   private static long lastAttackMs;

   private PixelCrosshair() {
   }

   public static TurtModConfig active() {
      TurtModConfig c = TurtModClient.getConfig();
      if (c != null && !c.visual.crosshairArtV2) {   // round 6: new default indicator art + stacked layout
         c.visual.crosshairArtV2 = true;
         if (c.visual.crosshairLayers != null) c.visual.crosshairLayers.keySet().removeIf(k -> !k.equals(Layer.CROSSHAIR.name()));
         com.turtmod.config.ConfigManager.save(c);
      }
      return c != null && c.misc.enabled && c.visual.crosshairEnabled ? c : null;
   }

   // ------------------------------------------------------------------ grids

   /** The layer's pixels as N*N booleans (row-major). Missing / broken data falls back to the default art. */
   public static boolean[] grid(TurtModConfig c, Layer layer) {
      // Parsed once per change and shared (read-only!): the HUD draws this every frame. Callers that edit clone().
      String s = c == null || c.visual.crosshairLayers == null ? null : c.visual.crosshairLayers.get(layer.name());
      int i = layer.ordinal();
      if (s != null && s == CACHE_SRC[i] && CACHE[i] != null) return CACHE[i];
      boolean[] g;
      if (s == null || s.length() != N * N) {
         g = defaults(layer);
      } else {
         g = new boolean[N * N];
         for (int k = 0; k < g.length; k++) g[k] = s.charAt(k) == '1';
      }
      if (s == null) {
         if (DEFAULTS[i] == null) DEFAULTS[i] = g;
         return DEFAULTS[i];
      }
      CACHE_SRC[i] = s;
      CACHE[i] = g;
      return g;
   }

   private static final String[] CACHE_SRC = new String[Layer.values().length];
   private static final boolean[][] CACHE = new boolean[Layer.values().length][];
   private static final boolean[][] DEFAULTS = new boolean[Layer.values().length][];

   public static void store(TurtModConfig c, Layer layer, boolean[] g) {
      StringBuilder b = new StringBuilder(N * N);
      for (boolean p : g) b.append(p ? '1' : '0');
      c.visual.crosshairLayers.put(layer.name(), b.toString());
   }

   /** Default art, centred on (C, C). */
   public static boolean[] defaults(Layer layer) {
      return switch (layer) {
         case CROSSHAIR -> preset("Small Plus");
         case TARGET -> art(new String[]{
            "##.......##",
            "#.........#",
            "...........",
            "...........",
            "...........",
            "...........",
            "...........",
            "...........",
            "...........",
            "#.........#",
            "##.......##"});
         case HITMARKER -> art(new String[]{
            "#.........#",
            ".#.......#.",
            "..#.....#..",
            "...........",
            "...........",
            "...........",
            "...........",
            "...........",
            "..#.....#..",
            ".#.......#.",
            "#.........#"});
         case SHIELD, SHIELD_BREAK -> art(new String[]{
            ".#####.",
            "#..#..#",
            "#..#..#",
            "#..#..#",
            "#..#..#",
            ".#.#.#.",
            ".#.#.#.",
            "..###..",
            "...#..."});
         case ELYTRA -> {   // the user's own drawing (share code), the old art only if the code can't be read
            boolean[] g = fromCode("TC1:AAAAAAAAAAAAAAAAAAAAAPAeAFEEEAoBQiFAKAQIhQCiCEAUAVAUAAYDAAAAAAAAAAAAAAAAAAA");
            yield g != null ? g : art(new String[]{
               "..####.####..",
               ".#...#.#...#.",
               "#....#.#....#",
               "#....#.#....#",
               "#....#.#....#",
               ".#...#.#...#.",
               "..#..#.#..#..",
               "...#.#.#.#...",
               "....##.##...."});
         }
         case ROCKET -> art(new String[]{
            "...#.........",
            "..##########.",
            "#.#.........#",
            "..##########.",
            "...#........."});
      };
   }

   public static final String[] PRESETS = {"Plus", "Small Plus", "Dot", "Big Dot", "Gap Cross", "Gap Cross + Dot", "T", "X", "Circle", "Circle + Dot", "Square", "Arrow"};

   /** PvP-friendly preset crosshairs (small, centred, see-through middle where it helps). */
   public static boolean[] preset(String name) {
      boolean[] g = new boolean[N * N];
      switch (name) {
         case "Plus" -> line(g, -4, 4, true, false);
         case "Small Plus" -> line(g, -2, 2, true, false);
         case "Dot" -> set(g, 0, 0);
         case "Big Dot" -> {
            for (int dy = -1; dy <= 1; dy++) for (int dx = -1; dx <= 1; dx++) set(g, dx, dy);
         }
         case "Gap Cross" -> gapCross(g, 2, 5, true);
         case "Gap Cross + Dot" -> {
            gapCross(g, 2, 5, true);
            set(g, 0, 0);
         }
         case "T" -> {
            gapCross(g, 2, 5, false);
            set(g, 0, 0);
         }
         case "X" -> {
            for (int i = 2; i <= 4; i++) {
               set(g, i, i);
               set(g, -i, i);
               set(g, i, -i);
               set(g, -i, -i);
            }
         }
         case "Circle", "Circle + Dot" -> {
            for (int dy = -C; dy <= C; dy++) {
               for (int dx = -C; dx <= C; dx++) {
                  double d = Math.sqrt(dx * dx + dy * dy);
                  if (d > 3.5 && d <= 4.5) set(g, dx, dy);
               }
            }
            if (name.endsWith("Dot")) set(g, 0, 0);
         }
         case "Square" -> {
            for (int i = -3; i <= 3; i++) {
               set(g, i, -3);
               set(g, i, 3);
               set(g, -3, i);
               set(g, 3, i);
            }
         }
         case "Arrow" -> {
            set(g, 0, 0);
            for (int i = 1; i <= 3; i++) {
               set(g, -i, i);
               set(g, i, i);
            }
         }
         default -> line(g, -4, 4, true, false);
      }
      return g;
   }

   private static void line(boolean[] g, int from, int to, boolean both, boolean unused) {
      for (int i = from; i <= to; i++) {
         set(g, i, 0);
         if (both) set(g, 0, i);
      }
   }

   private static void gapCross(boolean[] g, int gap, int end, boolean top) {
      for (int i = gap; i <= end; i++) {
         set(g, i, 0);
         set(g, -i, 0);
         set(g, 0, i);
         if (top) set(g, 0, -i);
      }
   }

   private static void set(boolean[] g, int dx, int dy) {
      int x = C + dx, y = C + dy;
      if (x >= 0 && x < N && y >= 0 && y < N) g[y * N + x] = true;
   }

   private static boolean[] art(String[] rows) {
      return shiftArt(rows, 0, 0);
   }

   /** Places ASCII art centred on the grid, moved by (ox, oy); oy = -C puts it at the very top. */
   private static boolean[] shiftArt(String[] rows, int ox, int oy) {
      boolean[] g = new boolean[N * N];
      int h = rows.length, w = rows[0].length();
      int x0 = C - w / 2 + ox;
      int y0 = oy == -C ? 0 : C - h / 2 + oy;
      for (int y = 0; y < h; y++) {
         for (int x = 0; x < w; x++) {
            if (rows[y].charAt(x) == '#') {
               int gx = x0 + x, gy = y0 + y;
               if (gx >= 0 && gx < N && gy >= 0 && gy < N) g[gy * N + gx] = true;
            }
         }
      }
      return g;
   }

   // ------------------------------------------------------------------ share codes

   /** A short copy/paste code for one layer ("TC1:" + base64 of the bits). */
   public static String code(boolean[] g) {
      byte[] bytes = new byte[(g.length + 7) / 8];
      for (int i = 0; i < g.length; i++) if (g[i]) bytes[i >> 3] |= (byte) (1 << (i & 7));
      return "TC1:" + Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
   }

   /** Reads a code made by {@link #code}, a Lunar "LCCH-size-bits" code, or returns null. */
   public static boolean[] fromCode(String s) {
      if (s == null) return null;
      s = s.trim();
      if (s.startsWith("LCCH-")) return fromLunar(s);
      if (!s.startsWith("TC1:")) return null;
      try {
         byte[] bytes = Base64.getUrlDecoder().decode(s.substring(4));
         if (bytes.length != (N * N + 7) / 8) return null;
         boolean[] g = new boolean[N * N];
         for (int i = 0; i < g.length; i++) g[i] = (bytes[i >> 3] & (1 << (i & 7))) != 0;
         return g;
      } catch (IllegalArgumentException e) {
         return null;
      }
   }

   /** Lunar share codes: LCCH-<odd size>-<base64 bitset, least significant bit first>, centred on our grid. */
   private static boolean[] fromLunar(String s) {
      try {
         String[] parts = s.split("-", 3);
         int size = Integer.parseInt(parts[1]);
         if (size <= 0 || size > 63) return null;
         byte[] bytes = Base64.getDecoder().decode(parts[2]);
         boolean[] g = new boolean[N * N];
         int off = C - size / 2;
         for (int i = 0; i < size * size && (i >> 3) < bytes.length; i++) {
            if ((bytes[i >> 3] & (1 << (i & 7))) == 0) continue;
            int x = off + i % size, y = off + i / size;
            if (x >= 0 && x < N && y >= 0 && y < N) g[y * N + x] = true;
         }
         return g;
      } catch (RuntimeException e) {
         return null;
      }
   }

   // ------------------------------------------------------------------ events

   /** Our melee hit (ClientPlayerInteractionManager.attackEntity). */
   public static void onAttack(class_1297 target) {
      TurtModConfig c = active();
      if (c == null) return;
      if (target instanceof class_1657 p) {
         lastAttacked = p.method_5667();
         lastAttackMs = System.currentTimeMillis();
      }
      // hitmarker is arrows-only (onArrowHit); melee only feeds the shield-break target
   }

   /** The arrow "ding" the server sends when your projectile hits a player. */
   public static void onArrowHit() {
      TurtModConfig c = active();
      if (c != null && c.visual.crosshairHitmarker) hitTicks = Math.max(1, c.visual.crosshairHitmarkerTicks);
   }

   /** A player's shield got disabled (ShieldTracker). Shown if it's who you're aiming at or just hit. */
   public static void onShieldDisabled(UUID player) {
      TurtModConfig c = active();
      if (c == null || !c.visual.crosshairShieldBreak || player == null) return;
      class_310 mc = class_310.method_1551();
      boolean aimed = mc != null && mc.field_1692 != null && player.equals(mc.field_1692.method_5667());
      boolean recent = player.equals(lastAttacked) && System.currentTimeMillis() - lastAttackMs < 2000;
      if (aimed || recent) breakTicks = 20;
   }

   /** FireworkBoostMixin: a rocket attached to us ticked (client side). Several rockets: the longest one wins. */
   public static void onBoost(int life, int lifetime) {
      float left = Math.max(0, lifetime - life);
      if (left >= tickLeft) {
         tickLeft = left;
         tickTotal = Math.max(1, lifetime);
      }
      boostSeenTick = true;
   }

   private static float tickLeft, tickTotal;
   private static boolean boostSeenTick;

   /** 0..1 boost left, 0 when no rocket. */
   public static float boost() {
      return boostTotal > 0 ? Math.min(1f, boostLeft / boostTotal) : 0f;
   }

   public static void tick() {
      boostLeft = boostSeenTick ? tickLeft : 0;   // rockets that ticked since last time; none = no boost
      boostTotal = boostSeenTick ? tickTotal : 0;
      tickLeft = 0;
      boostSeenTick = false;
      if (hitTicks > 0) hitTicks--;
      if (breakTicks > 0) breakTicks--;
   }

   // ------------------------------------------------------------------ drawing

   /** GUI units per grid pixel: 1 = like vanilla, or a fixed number of real screen pixels. */
   public static float pixelUnit(TurtModConfig c) {
      int px = c.visual.crosshairPixelSize;
      if (px <= 0) return 1f;
      double gui = class_310.method_1551().method_22683().method_4495();
      return (float) (px / Math.max(1.0, gui));
   }

   /** Draws the crosshair (unless vanilla is kept) and the active indicators centred on (cx, cy). */
   /** Vanilla's crit rule (class_1657.method_75197) + a charged attack: the next hit would crit. */
   private static boolean critReady(net.minecraft.class_746 p) {
      return p.field_6017 > 0.0 && !p.method_24828() && !p.method_6101() && !p.method_5799() && !p.method_74025()
         && !p.method_5765() && !p.method_5624() && p.method_7261(0.5f) > 0.9f;
   }

   /** Dots around the crosshair for the held item's remaining cooldown (main or off hand, whichever is longer). */
   private static void cooldownRing(class_332 ctx, net.minecraft.class_746 p, float cx, float cy) {
      float cd = Math.max(p.method_7357().method_7905(p.method_6047(), 0f), p.method_7357().method_7905(p.method_6079(), 0f));
      if (cd <= 0f) return;
      int n = 36, on = Math.round(n * cd);
      float r = 10f;
      TurtModConfig cc = com.turtmod.TurtModClient.getConfig();
      int base = cc != null ? cc.visual.crosshairCooldownColor : 0xC0FFFFFF;
      TurtModConfig.GradientDef g = cc != null ? gradOf(cc, com.turtmod.config.GradientKeys.CROSSHAIR_COOLDOWN) : null;
      for (int i = 0; i < on; i++) {
         double a = -Math.PI / 2 + i * 2 * Math.PI / n;
         int col = g != null ? (base & 0xFF000000) | (g.colorAt(i / (float) (n - 1)) & 0xFFFFFF) : base;   // gradient runs around the ring
         com.turtmod.ui.menu.Paint.rect(ctx, cx + (float) Math.cos(a) * r - 0.75f, cy + (float) Math.sin(a) * r - 0.75f, 1.5f, 1.5f, col);
      }
   }

   public static void render(class_332 ctx, float cx, float cy, TurtModConfig c, boolean drawCrosshair) {
      class_310 mc = class_310.method_1551();
      TurtModConfig.Visual v = c.visual;
      class_1297 target = mc == null ? null : mc.field_1692;
      if (target != null && target.method_5767()) target = null;   // never give away invisible players
      boolean onPlayer = target instanceof class_1657;
      boolean lowHp = v.crosshairLowHealth && mc != null && mc.field_1724 != null && mc.field_1724.method_6032() <= 6f;

      if (v.crosshairCooldownRing && mc != null && mc.field_1724 != null) cooldownRing(ctx, mc.field_1724, cx, cy);
      ctx.method_51448().pushMatrix();
      float k = pixelUnit(c);
      // snap the grid's top-left corner to a whole screen pixel so every grid pixel stays crisp at any GUI scale
      double gui = Math.max(1.0, class_310.method_1551().method_22683().method_4495());
      double pxS = k * gui;
      double ox = Math.round(cx * gui - (C + 0.5) * pxS) / gui;
      double oy = Math.round(cy * gui - (C + 0.5) * pxS) / gui;
      ctx.method_51448().translate((float) ox, (float) oy);
      ctx.method_51448().scale(k, k);

      if (drawCrosshair) {
         boolean targetTint = v.crosshairTargetColorOn && onPlayer;
         boolean crit = v.crosshairCritColorOn && !lowHp && mc != null && mc.field_1724 != null && critReady(mc.field_1724);
         int color = lowHp ? v.crosshairLowHealthColor : crit ? v.crosshairCritColor : targetTint ? v.crosshairTargetColor : v.crosshairColor;
         boolean blend = v.crosshairBlend && !targetTint && !lowHp && !crit;
         rowGradient = lowHp ? gradOf(c, com.turtmod.config.GradientKeys.CROSSHAIR_LOW_HP) : crit ? gradOf(c, com.turtmod.config.GradientKeys.CROSSHAIR_CRIT) : targetTint ? gradOf(c, com.turtmod.config.GradientKeys.CROSSHAIR_PLAYER) : gradOf(c, com.turtmod.config.GradientKeys.CROSSHAIR);
         outlineGradient = gradOf(c, com.turtmod.config.GradientKeys.CROSSHAIR_OUTLINE);
         try {
            layer(ctx, grid(c, Layer.CROSSHAIR), color, blend, v.crosshairOutline && !blend, v.crosshairOutlineColor);
         } finally {
            rowGradient = null;
            outlineGradient = null;
         }
      }
      // indicators centred ON the crosshair
      if (v.crosshairTargetIndicator && target != null && targetMatches(v, target)) {
         at(ctx, v.crosshairTargetX, v.crosshairTargetY);
         rowGradient = gradOf(c, com.turtmod.config.GradientKeys.CROSSHAIR_TARGET_IND);
         try {
            layer(ctx, grid(c, Layer.TARGET), v.crosshairTargetIndColor, v.crosshairBlend, false, 0);
         } finally {
            rowGradient = null;
         }
         ctx.method_51448().popMatrix();
      }
      if (hitTicks > 0) {
         int a = v.crosshairHitmarkerFade ? Math.min(255, hitTicks * 255 / 4) : 255;   // fades over the last ticks
         at(ctx, v.crosshairHitX, v.crosshairHitY);
         rowGradient = gradOf(c, com.turtmod.config.GradientKeys.CROSSHAIR_HIT);
         try {
            layer(ctx, grid(c, Layer.HITMARKER), (a << 24) | (v.crosshairHitColor & 0xFFFFFF), false, false, 0);
         } finally {
            rowGradient = null;
         }
         ctx.method_51448().popMatrix();
      }
      // indicators stacked UNDER the crosshair (shield, elytra, rocket), each just below the previous one
      int cursor = stackStart(c, drawCrosshair);
      if (breakTicks > 0) {
         rowGradient = gradOf(c, com.turtmod.config.GradientKeys.CROSSHAIR_SHIELD_BREAK);
         try {
            cursor = stack(ctx, breakFrame(grid(c, Layer.SHIELD_BREAK), 20 - breakTicks), cursor, v.crosshairShieldX, v.crosshairShieldY,
               v.crosshairShieldBreakColor, false, 0f);
         } finally {
            rowGradient = null;
         }
      } else if (v.crosshairShieldIndicator && target instanceof class_1309 living && living.method_6039() && targetMatches(v, target)) {
         rowGradient = gradOf(c, com.turtmod.config.GradientKeys.CROSSHAIR_SHIELD);
         try {
            cursor = stack(ctx, grid(c, Layer.SHIELD), cursor, v.crosshairShieldX, v.crosshairShieldY, v.crosshairShieldColor, v.crosshairBlend, 0f);
         } finally {
            rowGradient = null;
         }
      }
      if ((v.crosshairElytra || v.crosshairRocketBar) && mc != null && mc.field_1724 != null) {
         boolean gliding = mc.field_1724.method_6128();
         boolean wearing = mc.field_1724.method_6118(net.minecraft.class_1304.field_6174).method_31574(net.minecraft.class_1802.field_8833);
         boolean show = v.crosshairElytraOnlyGliding ? gliding : (gliding || wearing);
         if (v.crosshairElytra && show) {
            rowGradient = gradOf(c, com.turtmod.config.GradientKeys.CROSSHAIR_ELYTRA);
            try {
               cursor = stack(ctx, grid(c, Layer.ELYTRA), cursor, v.crosshairElytraX, v.crosshairElytraY, v.crosshairElytraColor, v.crosshairBlend, 0f);
            } finally {
               rowGradient = null;
            }
         }
         float b = boost();
         if (v.crosshairRocketBar && b > 0 && (wearing || gliding)) {   // only while a firework is boosting you
            cursor = stack(ctx, grid(c, Layer.ROCKET), cursor, v.crosshairRocketX, v.crosshairRocketY, v.crosshairRocketColor, false, b);
         }
      }
      lastStackBottom = (cursor - 1) * pixelUnit(c);   // GUI units below the centre, for the attack indicator
      ctx.method_51448().popMatrix();
   }

   /** First free row under the crosshair (grid pixels below the centre) where the stacked icons start. */
   public static int stackStart(TurtModConfig c, boolean customCrosshair) {
      // vanilla's crosshair reaches 7 GUI px below the centre: convert to grid pixels (they can be smaller / bigger)
      int below = customCrosshair ? bounds(grid(c, Layer.CROSSHAIR))[3] - C : (int) Math.ceil(7f / pixelUnit(c));
      return below + 1 + c.visual.crosshairIndicatorGap;
   }

   /** Bottom of the last stacked indicator in GUI units below the screen centre (0 = none drawn). */
   public static float lastStackBottom;

   private static void at(class_332 ctx, int dx, int dy) {
      ctx.method_51448().pushMatrix();
      ctx.method_51448().translate(dx, dy);
   }

   /** Draws an icon with its top row at {@code cursor} (grid pixels below the centre); returns the next free row. */
   public static int stack(class_332 ctx, boolean[] g, int cursor, int dx, int dy, int color, boolean blend, float cut) {
      int[] bd = bounds(g);
      if (bd[3] < 0) return cursor;
      at(ctx, dx, cursor - (bd[1] - C) + dy);
      if (cut > 0) fill(ctx, g, cut, color);
      else layer(ctx, g, color, blend, false, 0);
      ctx.method_51448().popMatrix();
      return cursor + (bd[3] - bd[1] + 1) + 1;
   }

   private static final java.util.Map<boolean[], int[]> BOUNDS = new java.util.IdentityHashMap<>();

   /** {minX, minY, maxX, maxY} of the set pixels (cached per grid array; grids are shared + read-only). */
   public static int[] bounds(boolean[] g) {
      int[] b = BOUNDS.get(g);
      if (b != null) return b;
      int x0 = N, y0 = N, x1 = -1, y1 = -1;
      for (int i = 0; i < g.length; i++) {
         if (!g[i]) continue;
         int x = i % N, y = i / N;
         x0 = Math.min(x0, x);
         y0 = Math.min(y0, y);
         x1 = Math.max(x1, x);
         y1 = Math.max(y1, y);
      }
      b = new int[]{x0, y0, x1, y1};
      if (BOUNDS.size() > 64) BOUNDS.clear();
      BOUNDS.put(g, b);
      return b;
   }

   /** Target / shield indicators: players by default, or every entity type in the list ("all" switch wins). */
   private static boolean targetMatches(TurtModConfig.Visual v, class_1297 e) {
      if (e instanceof class_1657) return true;
      if (v.crosshairTargetAll) return e instanceof class_1309;
      if (v.crosshairTargetIds == null || v.crosshairTargetIds.isEmpty()) return false;
      return TARGET_IDS.contains(v.crosshairTargetIds, net.minecraft.class_7923.field_41177.method_10221(e.method_5864()));
   }

   private static final com.turtmod.utils.IdSet TARGET_IDS = new com.turtmod.utils.IdSet();

   private static final boolean[][] BREAK_FRAMES = new boolean[5][];
   private static boolean[] breakSrc;

   /**
    * Shield break animation, made from YOUR break art: 0 = whole, 1-2 = the two halves slide apart,
    * 3-4 = only every other pixel left, flying further out. 4 ticks per frame (about 1 second).
    */
   public static boolean[] breakFrame(boolean[] g, int tick) {
      int f = Math.max(0, Math.min(4, tick / 4));
      if (breakSrc != g) {
         breakSrc = g;
         java.util.Arrays.fill(BREAK_FRAMES, null);
      }
      if (BREAK_FRAMES[f] != null) return BREAK_FRAMES[f];
      boolean[] out = new boolean[N * N];
      int spread = new int[]{0, 1, 2, 3, 4}[f];
      for (int i = 0; i < g.length; i++) {
         if (!g[i]) continue;
         int x = i % N, y = i / N;
         if (f >= 3 && ((x + y) & 1) == 1) continue;
         int nx = x < C ? x - spread : x > C ? x + spread : x;
         int ny = f >= 3 ? y + (f - 2) : y;
         if (nx >= 0 && nx < N && ny >= 0 && ny < N) out[ny * N + nx] = true;
      }
      BREAK_FRAMES[f] = out;
      return out;
   }

   /** Rocket bar: the icon is cut from the right as the boost runs out (at least one column stays). */
   public static void fill(class_332 ctx, boolean[] g, float frac, int color) {
      int[] bd = bounds(g);
      if (bd[2] < 0) return;
      int width = bd[2] - bd[0] + 1;
      int cut = bd[0] + Math.max(1, (int) Math.ceil(frac * width));
      for (int y = bd[1]; y <= bd[3]; y++) {
         int x = bd[0];
         while (x < cut) {
            if (!g[y * N + x]) {
               x++;
               continue;
            }
            int s0 = x;
            while (x < cut && g[y * N + x]) x++;
            ctx.method_25294(s0, y, x, y + 1, color);
         }
      }
   }

   /** One layer: optional 1-pixel outline first, then the pixels (rows merged into runs for speed). */
   /** Crosshair colour gradient (top row -> bottom row); set only while the main crosshair layer is drawn. */
   public static TurtModConfig.GradientDef rowGradient;
   /** Outline gradient (top row -> bottom row), set only while the crosshair layer is drawn. */
   public static TurtModConfig.GradientDef outlineGradient;

   private static TurtModConfig.GradientDef gradOf(TurtModConfig c, String key) {
      TurtModConfig.GradientDef g = c.gradients.get(key);
      return g != null && g.isGradient() ? g : null;
   }

   public static void layer(class_332 ctx, boolean[] g, int color, boolean blend, boolean outline, int outlineColor) {
      TurtModConfig.GradientDef rg = blend ? null : rowGradient;
      if (outline) {   // outline shape cached per grid; drawn as merged row runs
         boolean shared = false;   // only the parsed, read-only grids are cached (the editor edits its own copy live)
         for (boolean[] cg : CACHE) if (cg == g) shared = true;
         boolean[] o = shared ? OUTLINES.get(g) : null;
         if (o == null) {
            o = new boolean[g.length];
            for (int y = 0; y < N; y++) {
               for (int x = 0; x < N; x++) o[y * N + x] = !g[y * N + x] && near(g, x, y);
            }
            if (shared) OUTLINES.put(g, o);
         }
         if (outlineGradient == null) rects(ctx, o, outlineColor, shared);
         else runs(ctx, o, outlineColor, outlineGradient);
      }
      if (rg == null) {   // one colour: same pixels drawn as fewer, taller rectangles
         boolean shared = false;
         for (boolean[] cg : CACHE) if (cg == g) shared = true;
         if (blend) {
            int[] r = rectsOf(g, shared);
            for (int i = 0; i < r.length; i += 4) ctx.method_48196(class_10799.field_61068, r[i], r[i + 1], r[i + 2], r[i + 3], 0xFFFFFFFF);
         } else {
            rects(ctx, g, color, shared);
         }
         return;
      }
      if (!blend) com.turtmod.hud.GuiBatch.begin();   // gradient rows in one piece (blend rows use their own pipeline)
      try {
         for (int y = 0; y < N; y++) {
            int x = 0;
            while (x < N) {
               if (!g[y * N + x]) {
                  x++;
                  continue;
               }
               int s = x;
               while (x < N && g[y * N + x]) x++;
               if (blend) ctx.method_48196(class_10799.field_61068, s, y, x, y + 1, 0xFFFFFFFF);
               else if (rg != null) com.turtmod.hud.GuiBatch.fill(ctx, s, y, x, y + 1, (color & 0xFF000000) | (rg.colorAt(y / (float) (N - 1)) & 0xFFFFFF));
               else com.turtmod.hud.GuiBatch.fill(ctx, s, y, x, y + 1, color);
            }
         }
      } finally {
         if (!blend) com.turtmod.hud.GuiBatch.end(ctx);
      }
   }

   private static final java.util.Map<boolean[], boolean[]> OUTLINES = new java.util.WeakHashMap<>();
   private static final java.util.Map<boolean[], int[]> RECTS = new java.util.WeakHashMap<>();

   private static void rects(class_332 ctx, boolean[] m, int color, boolean shared) {
      int[] r = rectsOf(m, shared);
      com.turtmod.hud.GuiBatch.begin();
      try {
         for (int i = 0; i < r.length; i += 4) com.turtmod.hud.GuiBatch.fill(ctx, r[i], r[i + 1], r[i + 2], r[i + 3], color);
      } finally {
         com.turtmod.hud.GuiBatch.end(ctx);
      }
   }

   /** The mask as rectangles {x0, y0, x1, y1, ...}: each row run grows down over identical runs below it. */
   private static int[] rectsOf(boolean[] m, boolean shared) {
      int[] cached = shared ? RECTS.get(m) : null;
      if (cached != null) return cached;
      boolean[] used = new boolean[m.length];
      int[] out = new int[16];
      int n = 0;
      for (int y = 0; y < N; y++) {
         int x = 0;
         while (x < N) {
            if (!m[y * N + x] || used[y * N + x]) {
               x++;
               continue;
            }
            int s = x;
            while (x < N && m[y * N + x] && !used[y * N + x]) x++;
            int y1 = y + 1;
            grow:
            while (y1 < N) {   // the row below must have exactly this run (same start and end)
               if (s > 0 && m[y1 * N + s - 1] && !used[y1 * N + s - 1]) break;
               if (x < N && m[y1 * N + x] && !used[y1 * N + x]) break;
               for (int i = s; i < x; i++) if (!m[y1 * N + i] || used[y1 * N + i]) break grow;
               y1++;
            }
            for (int yy = y; yy < y1; yy++) for (int i = s; i < x; i++) used[yy * N + i] = true;
            if (n + 4 > out.length) out = java.util.Arrays.copyOf(out, out.length * 2);
            out[n++] = s; out[n++] = y; out[n++] = x; out[n++] = y1;
         }
      }
      int[] r = java.util.Arrays.copyOf(out, n);
      if (shared) RECTS.put(m, r);
      return r;
   }

   private static void runs(class_332 ctx, boolean[] m, int color, TurtModConfig.GradientDef g) {
      com.turtmod.hud.GuiBatch.begin();   // every row run in one piece
      try {
         runsInner(ctx, m, color, g);
      } finally {
         com.turtmod.hud.GuiBatch.end(ctx);
      }
   }

   private static void runsInner(class_332 ctx, boolean[] m, int color, TurtModConfig.GradientDef g) {
      for (int y = 0; y < N; y++) {
         int rowColor = g == null ? color : (color & 0xFF000000) | (g.colorAt(y / (float) (N - 1)) & 0xFFFFFF);
         int x = 0;
         while (x < N) {
            if (!m[y * N + x]) {
               x++;
               continue;
            }
            int s = x;
            while (x < N && m[y * N + x]) x++;
            com.turtmod.hud.GuiBatch.fill(ctx, s, y, x, y + 1, rowColor);
         }
      }
   }

   private static boolean near(boolean[] g, int x, int y) {
      for (int dy = -1; dy <= 1; dy++) {
         for (int dx = -1; dx <= 1; dx++) {
            int nx = x + dx, ny = y + dy;
            if ((dx != 0 || dy != 0) && nx >= 0 && nx < N && ny >= 0 && ny < N && g[ny * N + nx]) return true;
         }
      }
      return false;
   }
}
