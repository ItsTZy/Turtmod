package com.turtmod.hud;

import com.turtmod.config.TurtModConfig;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.class_1923;
import net.minecraft.class_2338;
import net.minecraft.class_2561;
import net.minecraft.class_310;
import net.minecraft.class_332;

/**
 * Coordinates HUD — a polished, movable position panel modelled on the look of
 * coordinates-display (repos/coordinates-display-dev). Reuses the same data the
 * CleanF3 feature reads and draws through {@link CustomThemeRenderer} so it matches
 * the rest of turtmod's HUD theme. Three layout presets: DEFAULT (multi-line),
 * COMPACT (XYZ only) and LINE (single inline row).
 */
public final class CoordinatesHudFeature {
   // Last rendered panel size (already scaled) so the HUD editor box can track it.
   private static int lastWidth = 80;
   private static int lastHeight = 20;

   private CoordinatesHudFeature() {
   }

   // rebuilt once per game tick (position only changes per tick), not every frame
   private static List<String[]> cachedLines;
   private static long cachedTick = Long.MIN_VALUE;
   private static int cachedKey;

   private static List<String[]> sampleLines(TurtModConfig config) {
      List<String[]> l = new ArrayList<>();
      TurtModConfig.CoordinatesHudMode mode = config.hud.coordinatesHudMode;
      if (mode == TurtModConfig.CoordinatesHudMode.LINE) {
         l.add(new String[]{"", "120, 64, -340" + (config.hud.coordsShowDirection ? "  NORTH" : "")});
         return l;
      }
      l.add(new String[]{"XYZ ", mode == TurtModConfig.CoordinatesHudMode.COMPACT ? "120.5 / 64.0 / -340.2" : "120.50 / 64.00 / -340.20"});
      if (mode != TurtModConfig.CoordinatesHudMode.COMPACT) {
         if (config.hud.coordsShowChunk) l.add(new String[]{"Chunk ", "7, -22   Local 8 0 12"});
         if (config.hud.coordsShowDirection) l.add(new String[]{"Facing ", "NORTH  (180.0 / 0.0)"});
         if (config.hud.coordsShowBiome || config.hud.coordsShowDimension) l.add(new String[]{"", "overworld  plains"});
         if (config.hud.coordsShowDay) l.add(new String[]{"Day ", "12"});
      }
      return l;
   }

   private static List<String[]> linesForTick(class_310 client, TurtModConfig config) {
      if (client.field_1724 == null || client.field_1687 == null) return sampleLines(config);   // menu preview outside a world
      long tick = client.field_1724.field_6012;
      int key = java.util.Objects.hash(config.hud.coordinatesHudMode, config.hud.coordsShowDirection, config.hud.coordsShowChunk,
         config.hud.coordsShowBiome, config.hud.coordsShowDimension, config.hud.coordsShowNetherConversion, config.hud.coordsShowDay,
         config.hud.coordsShowSpeed, config.hud.coordsShowLight, config.hud.coordsShowClock, config.hud.coordsShowSession,
         config.hud.coordsShowServer, config.hud.coordsShowMemory, config.hud.coordsShowTps, config.hud.coordsShowCompass, System.identityHashCode(client.field_1687));
      if (cachedLines != null && tick == cachedTick && key == cachedKey) {
         return cachedLines;
      }
      cachedTick = tick;
      cachedKey = key;
      cachedLines = buildLines(client, config);
      return cachedLines;
   }

   private static List<String[]> buildLines(class_310 client, TurtModConfig config) {
      double px = client.field_1724.method_23317();
      double py = client.field_1724.method_23318();
      double pz = client.field_1724.method_23321();
      class_2338 block = client.field_1724.method_24515();
      class_1923 chunk = new class_1923(block);

      List<String[]> lines = new ArrayList<>();
      TurtModConfig.CoordinatesHudMode mode = config.hud.coordinatesHudMode;

      if (mode == TurtModConfig.CoordinatesHudMode.LINE) {
         StringBuilder sb = new StringBuilder();
         sb.append(block.method_10263()).append(", ").append(block.method_10264()).append(", ").append(block.method_10260());   // the block you stand in (floor, not round)
         if (config.hud.coordsShowDirection) {
            sb.append("  ").append(facing(client));
         }
         lines.add(new String[]{"", sb.toString()});
      } else if (mode == TurtModConfig.CoordinatesHudMode.COMPACT) {
         lines.add(new String[]{"XYZ ", com.turtmod.utils.Fmt.triple(px, py, pz, 1)});
      } else {
         lines.add(new String[]{"XYZ ", com.turtmod.utils.Fmt.triple(px, py, pz, 2)});
         if (config.hud.coordsShowChunk) {
            lines.add(new String[]{"Chunk ", chunk.field_9181 + ", " + chunk.field_9180
               + "   Local " + (block.method_10263() & 15) + " " + (block.method_10264() & 15) + " " + (block.method_10260() & 15)});
         }
         if (config.hud.coordsShowDirection) {
            lines.add(new String[]{"Facing ", facing(client) + "  (" + com.turtmod.utils.Fmt.num(client.field_1724.method_36454(), 1) + " / " + com.turtmod.utils.Fmt.num(client.field_1724.method_36455(), 1) + ")"});
         }
         if (config.hud.coordsShowBiome || config.hud.coordsShowDimension) {
            StringBuilder sb = new StringBuilder();
            if (config.hud.coordsShowDimension) {
               sb.append(dimension(client));
            }
            if (config.hud.coordsShowBiome) {
               if (sb.length() > 0) sb.append("  |  ");
               sb.append(biome(client, block));
               try {
                  biomeColor = 0xFF000000 | ((net.minecraft.class_1959) client.field_1687.method_23753(block).comp_349()).method_8711(block.method_10263(), block.method_10260());
               } catch (RuntimeException ignored) {
                  biomeColor = 0;
               }
            }
            lines.add(new String[]{config.hud.coordsShowDimension ? "Dim " : "Biome ", sb.toString()});
         }
         if (config.hud.coordsShowNetherConversion) {
            String dim = client.field_1687.method_27983().method_29177().method_12832();
            if (dim.equals("the_nether")) {
               lines.add(new String[]{"Overworld ", (long) Math.floor(px * 8) + ", " + (long) Math.floor(pz * 8)});
            } else if (dim.equals("overworld")) {
               lines.add(new String[]{"Nether ", (long) Math.floor(px / 8) + ", " + (long) Math.floor(pz / 8)});
            }
         }
         if (config.hud.coordsShowDay) {
            lines.add(new String[]{"Day ", Long.toString(client.field_1687.method_8532() / 24000L)});
         }
      }
      addInfoLines(client, config, lines, px, pz, block);
      return lines;
   }

   // ── extra info lines (round 9): speed, light, clock, session, server, memory ──
   private static double lastX = Double.NaN, lastZ, speed;
   private static long joinedAt = -1;
   private static Object joinedWorld;

   private static void addInfoLines(class_310 client, TurtModConfig config, List<String[]> lines, double px, double pz, class_2338 block) {
      if (config.hud.coordsShowSpeed) {
         // horizontal blocks per second, from the per-tick move (lines are rebuilt once per tick), smoothed
         if (!Double.isNaN(lastX)) {
            double d = Math.hypot(px - lastX, pz - lastZ) * 20.0;
            speed = d > 100 ? speed : speed * 0.6 + d * 0.4;   // ignore teleports
         }
         lastX = px;
         lastZ = pz;
         lines.add(new String[]{"Speed ", com.turtmod.utils.Fmt.num(speed, 2) + " b/s"});
      }
      if (config.hud.coordsShowLight) {
         int bl = client.field_1687.method_8314(net.minecraft.class_1944.field_9282, block);
         int sl = client.field_1687.method_8314(net.minecraft.class_1944.field_9284, block);
         lines.add(new String[]{"Light ", bl + " block  " + sl + " sky"});
      }
      if (config.hud.coordsShowClock) {
         lines.add(new String[]{"Time ", java.time.LocalTime.now().format(java.time.format.DateTimeFormatter.ofPattern("HH:mm"))});
      }
      if (config.hud.coordsShowSession) {
         if (joinedWorld != client.field_1687) {   // a new world / server: restart the session clock
            joinedWorld = client.field_1687;
            joinedAt = System.currentTimeMillis();
         }
         long s = (System.currentTimeMillis() - joinedAt) / 1000;
         lines.add(new String[]{"Session ", s >= 3600 ? com.turtmod.utils.Fmt.two(com.turtmod.utils.Fmt.two(new StringBuilder().append(s / 3600).append(':'), s / 60 % 60).append(':'), s % 60).toString()
            : com.turtmod.utils.Fmt.two(new StringBuilder().append(s / 60).append(':'), s % 60).toString()});
      }
      if (config.hud.coordsShowServer) {
         net.minecraft.class_642 info = client.method_1558();
         lines.add(new String[]{"Server ", info != null && info.field_3761 != null ? info.field_3761 : "Singleplayer"});
      }
      if (config.hud.coordsShowCompass) {   // a small compass strip: where you look in the middle, every 15 deg a mark
         float yaw = net.minecraft.class_3532.method_15393(client.field_1724.method_36454());   // -180..180, 0 = south
         float heading = (yaw + 180f) % 360f;                                                   // 0 = north
         String[] names = {"N", "NE", "E", "SE", "S", "SW", "W", "NW"};
         StringBuilder sb = new StringBuilder();
         for (int i = -6; i <= 6; i++) {
            float deg = ((Math.round(heading / 15f) + i) * 15f % 360f + 360f) % 360f;
            String mark = deg % 45f == 0 ? names[Math.round(deg / 45f) % 8] : "·";
            sb.append(i == 0 ? "[" + mark + "]" : mark).append(' ');
         }
         lines.add(new String[]{"", sb.toString().trim()});
      }
      if (config.hud.coordsShowTps) {
         float tps = com.turtmod.utils.Tps.tps();
         lines.add(new String[]{"TPS ", tps < 0 ? "..." : com.turtmod.utils.Fmt.num(tps, 1)});
      }
      if (config.hud.coordsShowMemory) {
         Runtime rt = Runtime.getRuntime();
         long used = (rt.totalMemory() - rt.freeMemory()) >> 20, max = rt.maxMemory() >> 20;
         lines.add(new String[]{"Memory ", used + " / " + max + " MB (" + (max > 0 ? used * 100 / max : 0) + "%)"});
      }
   }

   public static void render(class_332 context, class_310 client, TurtModConfig config) {
      if (!config.misc.enabled || !config.hud.coordinatesHud
         || ((client.field_1724 == null || client.field_1687 == null) && !HudPanelsFeature.previewing)) {
         return;
      }
      if (client.field_1690 != null && client.field_1690.field_1842) {
         return; // hideGui
      }

      List<String[]> lines = linesForTick(client, config);
      if (lines.isEmpty()) {
         return;
      }

      // Compute the panel size for THIS frame first, so the on-screen clamp uses the current footprint
      // (not last frame's cached value — which was 0 on the first frame and let it start off-screen).
      int pad = 5;
      int panelW;
      if (lines == widthFor && config == widthCfg) panelW = widthCache;   // measured once per new set of lines
      else {
         panelW = 0;
         for (String[] pair : lines) {
            panelW = Math.max(panelW, CustomThemeRenderer.textWidth(client.field_1772, pair[0], config) + CustomThemeRenderer.textWidth(client.field_1772, pair[1], config));
         }
         panelW += pad * 2;
         widthFor = lines;
         widthCfg = config;
         widthCache = panelW;
      }
      int panelH = lines.size() * 10 + 6;

      float scale = CustomThemeRenderer.getHudScale(config, config.hud.coordinatesHudScalePercent);
      lastWidth = Math.round(panelW * scale);
      lastHeight = Math.round(panelH * scale);

      int x = HudEditorFeature.placeX(client, config.hud.coordinatesHudX, lastWidth);
      int y = HudEditorFeature.placeY(client, config.hud.coordinatesHudY, lastHeight);

      int muted = CustomThemeRenderer.getMutedTextColor(config);
      int main = CustomThemeRenderer.getTextColor(config);

      context.method_51448().pushMatrix();
      context.method_51448().translate((float)x, (float)y);
      context.method_51448().scale(scale, scale);
      context.method_51448().translate((float)(-x), (float)(-y));
      if (config.hud.coordsShowBackground) {
         CustomThemeRenderer.renderThemedBox(context, x, y, panelW, panelH, config);
      }
      int ty = y + 4;
      for (int i = 0; i < lines.size(); i++) {
         String[] pair = lines.get(i);
         int lx = x + pad;
         if (!pair[0].isEmpty()) {
            CustomThemeRenderer.drawHudLabel(context, client.field_1772, pair[0], lx, ty + i * 10, muted, config);
            lx += CustomThemeRenderer.textWidth(client.field_1772, pair[0], config);
         }
         int vc = main;
         if (config.hud.coordsBiomeColor && biomeColor != 0 && config.hud.coordsShowBiome && (pair[0].equals("Dim ") || pair[0].equals("Biome "))) vc = biomeColor;
         if (config.hud.coordsAxisColors && pair[0].equals("XYZ ")) {
            if (!pair[1].equals(xyzSplitFrom)) {   // split once per new value (a 3-char split is a regex every call)
               xyzSplitFrom = pair[1];
               xyzParts = pair[1].split(" / ");
            }
            String[] parts = xyzParts;
            for (int k = 0; k < parts.length; k++) {
               int col = k == 0 ? config.hud.coordsXColor : k == 1 ? config.hud.coordsYColor : config.hud.coordsZColor;
               if (k > 0) {
                  CustomThemeRenderer.drawHudLabel(context, client.field_1772, " / ", lx, ty + i * 10, muted, config);
                  lx += CustomThemeRenderer.textWidth(client.field_1772, " / ", config);
               }
               CustomThemeRenderer.drawHudLabel(context, client.field_1772, parts[k], lx, ty + i * 10, 0xFF000000 | col, config);
               lx += CustomThemeRenderer.textWidth(client.field_1772, parts[k], config);
            }
            continue;
         }
         CustomThemeRenderer.drawHudLabel(context, client.field_1772, pair[1], lx, ty + i * 10, vc, config);
      }
      context.method_51448().popMatrix();
   }

   private static List<String[]> widthFor;
   private static TurtModConfig widthCfg;
   private static int widthCache;
   private static String xyzSplitFrom;
   private static String[] xyzParts;

   private static String facing(class_310 client) {
      return client.field_1724.method_5735().method_15434().toUpperCase();
   }

   private static String dimension(class_310 client) {
      return client.field_1687.method_27983().method_29177().method_12832();
   }

   private static int biomeColor;

   /** "Share Coords" key: posts your position in chat. */
   public static void shareCoords(class_310 mc) {
      if (mc.field_1724 == null || mc.method_1562() == null) return;
      class_2338 b = mc.field_1724.method_24515();
      mc.method_1562().method_45729("X " + b.method_10263() + " Y " + b.method_10264() + " Z " + b.method_10260() + " (" + dimension(mc) + ")");
   }

   private static String biome(class_310 client, class_2338 pos) {
      Optional<String> b = client.field_1687.method_23753(pos).method_40230().map((key) -> {
         net.minecraft.class_2960 id = key.method_29177();
         String tk = "biome." + id.method_12836() + "." + id.method_12832();
         String name = net.minecraft.class_2561.method_43471(tk).getString();   // the game's own (translated) biome name
         return name.equals(tk) ? id.method_12832() : name;
      });
      return b.orElse("unknown");
   }

   public static int getScaledWidth(TurtModConfig config) {
      return lastWidth;
   }

   public static int getScaledHeight(TurtModConfig config) {
      return lastHeight;
   }
}
