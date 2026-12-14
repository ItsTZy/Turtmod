package com.turtmod.visual;

import com.turtmod.TurtModClient;
import com.turtmod.config.TurtModConfig;
import net.minecraft.class_1937;
import net.minecraft.class_638;

/**
 * World Colors: your own time of day and weather, on your
 * screen only. Nothing is sent to the server.
 *
 * <p>Weather only changes what is DRAWN (sky, rain/snow, fog, sky dimming). The world's real "is it raining"
 * stays untouched, so things like riptide and fire keep working exactly like the server says
 * (PolyWeather's riptide bug came from overriding that).
 */
public final class WorldColors {
   private WorldColors() {
   }

   private static TurtModConfig active() {
      TurtModConfig c = TurtModClient.getConfig();
      return c != null && c.misc.enabled && c.visual.worldColorsEnabled ? c : null;
   }

   private static int lastBlockColors = 0, pendingKey = 0;
   private static long pendingSince;

   /** Attribute values (sky / fog / cloud / underwater fog colour) to draw instead, or the real value. */
   public static Object attribute(net.minecraft.class_12197<?> attr, Object real) {
      TurtModConfig c = active();
      if (c == null || !(real instanceof Integer orig)) return real;
      TurtModConfig.Visual v = c.visual;
      int pick;
      if (attr == net.minecraft.class_12206.field_63746 && v.worldSkyOn) pick = v.worldSkyColor;
      else if (attr == net.minecraft.class_12206.field_63742 && v.worldFogOn) pick = v.worldFogColor;
      else if (attr == net.minecraft.class_12206.field_64126 && v.worldCloudOn) pick = v.worldCloudColor;
      else if (attr == net.minecraft.class_12206.field_63744 && v.worldWaterOn) pick = v.worldWaterColor;
      else return real;
      return (orig & 0xFF000000) | (pick & 0xFFFFFF);   // keep vanilla's alpha (clouds use it)
   }

   /** Fire / lava sprite repaint at atlas load (SpriteRecolorMixin). Brightness keeps the texture's detail. */
   public static void recolorSprite(net.minecraft.class_2960 id, net.minecraft.class_1011 img) {
      if (img == null || !"minecraft".equals(id.method_12836())) return;
      String p = id.method_12832();
      TurtModConfig c = TurtModClient.getConfig();
      if (c == null || !c.misc.enabled || !c.visual.worldColorsEnabled) return;
      int color;
      if ((p.equals("block/fire_0") || p.equals("block/fire_1")) && c.visual.worldFireOn) color = c.visual.worldFireColor;
      else if ((p.equals("block/lava_still") || p.equals("block/lava_flow")) && c.visual.worldLavaOn) color = c.visual.worldLavaColor;
      else {
         recolorBlock(p, img, c.visual);
         return;
      }
      int w = img.method_4307(), h = img.method_4323();
      float max = 0.01f;
      for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) max = Math.max(max, lum(img.method_61940(x, y)));
      int cr = (color >> 16) & 0xFF, cg = (color >> 8) & 0xFF, cb = color & 0xFF;
      for (int y = 0; y < h; y++) {
         for (int x = 0; x < w; x++) {
            int px = img.method_61940(x, y);
            int a = px >>> 24;
            if (a == 0) continue;
            float t = lum(px) / max;                                 // 0..1 brightness inside this texture
            float hi = Math.max(0f, (t - 0.8f) / 0.2f) * 0.55f;      // brightest bits lean to white (hot core)
            float k = 0.25f + 0.85f * t;
            int r = mix(Math.min(255, Math.round(cr * k)), 255, hi);
            int g = mix(Math.min(255, Math.round(cg * k)), 255, hi);
            int b = mix(Math.min(255, Math.round(cb * k)), 255, hi);
            img.method_61941(x, y, (a << 24) | (r << 16) | (g << 8) | b);
         }
      }
   }

   // ── Moss, picked blocks and "Every block" (round 9). Runs once per texture reload, never while playing. ──
   private static final String[] MOSS = {"moss_block", "moss_carpet", "pale_moss", "azalea", "flowering_azalea", "big_dripleaf",
      "small_dripleaf", "glow_lichen", "spore_blossom"};

   /** True when sprite "block/<p>" belongs to block id path {@code b}: block/obsidian, block/oak_log_top, ... */
   private static boolean spriteOf(String sprite, String b) {
      return sprite.equals(b) || sprite.startsWith(b + "_");
   }

   private static void recolorBlock(String p, net.minecraft.class_1011 img, TurtModConfig.Visual v) {
      if (!p.startsWith("block/")) return;   // block textures only: entities, items and GUI are never touched
      String s = p.substring(6);
      if (v.worldMossOn) {
         for (String m : MOSS) {
            if (spriteOf(s, m)) {
               paint(img, v.worldMossColor, 1f, true);
               return;
            }
         }
      }
      if (v.worldPickedOn && v.worldPickedBlocks != null) {
         for (String id : v.worldPickedBlocks) {
            String b = id.startsWith("minecraft:") ? id.substring(10) : id;
            if (spriteOf(s, b)) {
               paint(img, v.worldPickedColor, 1f, true);
               return;
            }
         }
      }
      if (v.worldAllBlocksOn) {
         // biome-tinted textures (grass, leaves, ferns, vines...) get coloured again by the game: leave them to the
         // Grass / Leaves colour options, or they'd come out a mix of both colours
         boolean tinted = (s.contains("grass") && !s.equals("grass_block_side") && !s.equals("grass_block_snow"))
            || s.contains("leaves") || s.contains("fern") || s.equals("vine") || s.equals("lily_pad") || s.equals("sugar_cane")
            || s.contains("stem") || s.equals("bush");
         if (tinted) return;
         if (v.worldKeepBlocks != null) {
            for (String k : v.worldKeepBlocks) if (s.contains(k)) return;   // keep list: "ore", "tnt", "redstone" ...
         }
         paint(img, v.worldAllColor, Math.max(0.1f, Math.min(1f, v.worldAllStrength / 100f)), v.worldAllMono);
      }
   }

   /**
    * Repaints a sprite toward {@code color}, keeping its shading. Mono: greyscale first, then colour (one-colour
    * world). Tint: blend the real colours toward the colour. {@code strength} 0..1.
    */
   private static void paint(net.minecraft.class_1011 img, int color, float strength, boolean mono) {
      int w = img.method_4307(), h = img.method_4323();
      int cr = (color >> 16) & 0xFF, cg = (color >> 8) & 0xFF, cb = color & 0xFF;
      for (int y = 0; y < h; y++) {
         for (int x = 0; x < w; x++) {
            int px = img.method_61940(x, y);
            int a = px >>> 24;
            if (a == 0) continue;
            float l = lum(px);
            int r = (px >> 16) & 0xFF, g = (px >> 8) & 0xFF, b = px & 0xFF;
            float k = mono ? 0.2f + 1.0f * l : 1f;
            int tr = mono ? Math.min(255, Math.round(cr * k)) : Math.round(r * cr / 255f * 1.15f);
            int tg = mono ? Math.min(255, Math.round(cg * k)) : Math.round(g * cg / 255f * 1.15f);
            int tb = mono ? Math.min(255, Math.round(cb * k)) : Math.round(b * cb / 255f * 1.15f);
            r = mix(r, Math.min(255, tr), strength);
            g = mix(g, Math.min(255, tg), strength);
            b = mix(b, Math.min(255, tb), strength);
            img.method_61941(x, y, (a << 24) | (r << 16) | (g << 8) | b);
         }
      }
   }

   /** Everything that changes block / glint textures; a change means a texture reload is needed. */
   public static int textureSignature(TurtModConfig c) {
      if (c == null) return 0;
      var v = c.visual;
      return java.util.Objects.hash(c.misc.enabled, v.worldColorsEnabled, v.worldFireOn, v.worldFireColor, v.worldLavaOn, v.worldLavaColor,
         v.worldMossOn, v.worldMossColor, v.worldPickedOn, v.worldPickedColor, String.valueOf(v.worldPickedBlocks), v.worldAllBlocksOn,
         v.worldAllColor, v.worldAllStrength, v.worldAllMono, String.valueOf(v.worldKeepBlocks), v.glintColorOn, v.glintColor, v.glintPattern, v.glintColor2, v.glintCustomColor);
   }

   private static float lum(int argb) {
      return (0.299f * ((argb >> 16) & 0xFF) + 0.587f * ((argb >> 8) & 0xFF) + 0.114f * (argb & 0xFF)) / 255f;
   }

   private static int mix(int a, int b, float t) {
      return Math.round(a + (b - a) * t);
   }

   public enum Plant { GRASS_BLOCK, GRASS_PLANTS, OTHER_PLANTS }

   /** Per-block tint (BlockColorsMixin): grass blocks, grass plants, other plants. -1 (untinted part) stays. */
   public static int plant(Plant kind, int real) {
      if (real == -1) return real;
      TurtModConfig c = active();
      if (c == null) return real;
      TurtModConfig.Visual v = c.visual;
      return switch (kind) {
         case GRASS_BLOCK -> v.worldGrassOn ? 0xFF000000 | (v.worldGrassColor & 0xFFFFFF) : real;
         case GRASS_PLANTS -> v.worldGrassPlantsOn ? 0xFF000000 | (v.worldGrassPlantsColor & 0xFFFFFF) : real;
         case OTHER_PLANTS -> v.worldPlantsOn ? 0xFF000000 | (v.worldPlantsColor & 0xFFFFFF) : real;
      };
   }

   /** Leaves / vines colour, or the real one. */
   public static int leaves(int real) {
      TurtModConfig c = active();
      return c != null && c.visual.worldLeavesOn ? 0xFF000000 | (c.visual.worldLeavesColor & 0xFFFFFF) : real;
   }

   /** Water colour, or the real one. */
   public static int water(int real) {
      TurtModConfig c = active();
      return c != null && c.visual.worldWaterOn ? 0xFF000000 | (c.visual.worldWaterColor & 0xFFFFFF) : real;
   }

   /** Block colours are baked into chunks, so rebuild them when grass / leaves / water settings change. */
   public static void tick(net.minecraft.class_310 mc) {
      TurtModConfig c = active();
      int key = 0;
      if (c != null) {
         TurtModConfig.Visual v = c.visual;
         if (v.worldGrassOn) key = key * 31 + v.worldGrassColor + 1;
         if (v.worldGrassPlantsOn) key = key * 31 + v.worldGrassPlantsColor + 2;
         if (v.worldPlantsOn) key = key * 31 + v.worldPlantsColor + 3;
         if (v.worldLeavesOn) key = key * 31 + v.worldLeavesColor + 4;
         if (v.worldWaterOn) key = key * 31 + v.worldWaterColor + 5;
      }
      // rebuilding every chunk is heavy: wait until the setting stopped changing (colour picker drags) and no menu is open
      long now = System.currentTimeMillis();
      if (key != pendingKey) {
         pendingKey = key;
         pendingSince = now;
      }
      if (pendingKey != lastBlockColors && now - pendingSince > 400 && mc.field_1755 == null) {
         lastBlockColors = pendingKey;
         if (mc.field_1769 != null && mc.field_1687 != null) mc.field_1769.method_3279();
      }
   }

   /** The time of day to show, or -1 to keep the real one. */
   public static long timeOfDay(long real) {
      TurtModConfig c = active();
      if (c == null || !c.visual.worldCustomTime) return -1;
      long day = Math.floorDiv(real, 24000L) * 24000L;   // keep the moon phase moving with real days
      return day + Math.floorMod(c.visual.worldTime, 24000);
   }

   /** Rain strength to draw for this world. */
   public static float rain(class_1937 world, float real) {
      TurtModConfig c = active();
      if (c == null || !(world instanceof class_638)) return real;
      return switch (c.visual.worldWeather) {
         case CLEAR -> 0f;
         case RAIN, THUNDER -> 1f;
         default -> real;
      };
   }

   /** Thunder strength to draw for this world. */
   public static float thunder(class_1937 world, float real) {
      TurtModConfig c = active();
      if (c == null || !(world instanceof class_638)) return real;
      return switch (c.visual.worldWeather) {
         case CLEAR, RAIN -> 0f;
         case THUNDER -> 1f;
         default -> real;
      };
   }
}
