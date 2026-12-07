package com.turtmod.hud;

import com.turtmod.config.TurtModConfig;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Optional;
import net.minecraft.class_1923;
import net.minecraft.class_1944;
import net.minecraft.class_2338;
import net.minecraft.class_239;
import net.minecraft.class_243;
import net.minecraft.class_2561;
import net.minecraft.class_310;
import net.minecraft.class_327;
import net.minecraft.class_332;
import net.minecraft.class_3965;
import net.minecraft.class_3966;
import net.minecraft.class_640;

/**
 * Shared Clean F3 layout + rendering (BetterF3-style two-tone "name: value" lines). Centralised so
 * the in-game renderer ({@code DebugHudMixin}) and the HUD editor bounding box ({@code
 * HudEditorFeature}) compute the exact same size — previously the editor used a fixed 160x52 box
 * that no longer matched the (now variable) number of lines.
 */
public final class CleanF3Feature {
   // BetterF3 uses 9px lines, a 2px top/left margin, and a per-line translucent background.
   public static final int LINE_H = 9;
   private static final int TOP_PAD = 2;
   private static final int LEFT_PAD = 2;
   private static long f3LastNs = 0L;
   private static float f3Open = 1f;
   private static final int BF3_BG = 0x6F505050; // BetterF3's default background colour

   private CleanF3Feature() {
   }

   // Rolling FPS min/max for the optional extremes readout.
   private static int minFps = Integer.MAX_VALUE;
   private static int maxFps = 0;
   private static long fpsResetAt = 0L;

   /** Builds the ordered, enabled lines as {label, value} pairs. */
   private static List<String[]> cachedLines;
   private static long cachedAt;

   /** The F3 lines, rebuilt at most every 50 ms (one game tick): drawing and the HUD editor ask many times per frame. */
   public static List<String[]> buildLines(class_310 client, TurtModConfig config) {
      long now = System.currentTimeMillis();
      if (cachedLines != null && now - cachedAt < 50 && client != null && client.field_1724 != null) return cachedLines;
      cachedLines = buildLinesNow(client, config);
      cachedAt = now;
      return cachedLines;
   }

   private static List<String[]> buildLinesNow(class_310 client, TurtModConfig config) {
      List<String[]> out = new ArrayList<>();
      if (client == null || client.field_1724 == null) {
         return out;
      }
      int fps = client.method_47599();
      long now = System.currentTimeMillis();
      if (now - fpsResetAt > 3000L) {
         fpsResetAt = now;
         minFps = fps;
         maxFps = fps;
      } else {
         minFps = Math.min(minFps, fps);
         maxFps = Math.max(maxFps, fps);
      }

      int ping = -1;
      if (client.method_1562() != null) {
         class_640 entry = client.method_1562().method_2871(client.field_1724.method_5667());
         if (entry != null) {
            ping = entry.method_2959();
         }
      }

      class_2338 pos = client.field_1724.method_24515();
      class_1923 chunkPos = new class_1923(pos);
      class_243 p = new class_243(client.field_1724.method_23317(), client.field_1724.method_23318(), client.field_1724.method_23321());

      LinkedHashMap<String, String[]> avail = new LinkedHashMap<>();
      if (config.hud.cleanF3ShowFpsPing) {
         String fpsVal = config.hud.cleanF3ShowFpsExtremes
            ? fps + " (" + minFps + "-" + maxFps + ") | Ping: " + (ping >= 0 ? ping + "ms" : "--")
            : fps + " | Ping: " + (ping >= 0 ? ping + "ms" : "--");
         avail.put("fps", new String[]{"FPS", fpsVal});
      }
      if (config.hud.cleanF3ShowPosition) {
         avail.put("pos", new String[]{"XYZ", com.turtmod.utils.Fmt.triple(p.field_1352, p.field_1351, p.field_1350, 3)});
      }
      if (config.hud.cleanF3ShowBlock) {
         avail.put("block", new String[]{"Block", pos.method_10263() + " " + pos.method_10264() + " " + pos.method_10260()});
      }
      if (config.hud.cleanF3ShowChunk) {
         avail.put("chunk", new String[]{"Chunk", String.format(java.util.Locale.ROOT, "%d %d | Local %d %d %d", chunkPos.field_9181, chunkPos.field_9180, pos.method_10263() & 15, pos.method_10264() & 15, pos.method_10260() & 15)});
      }
      if (config.hud.cleanF3ShowLight && client.field_1687 != null) {
         int blockLight = client.field_1687.method_8314(class_1944.field_9282, pos);
         int skyLight = client.field_1687.method_8314(class_1944.field_9284, pos);
         avail.put("light", new String[]{"Light", blockLight + " block, " + skyLight + " sky"});
      }
      if (config.hud.cleanF3ShowFacing) {
         avail.put("facing", new String[]{"Facing", String.format(java.util.Locale.ROOT, "%s (%.1f / %.1f)", client.field_1724.method_5735().method_15434().toUpperCase(), client.field_1724.method_36454(), client.field_1724.method_36455())});
      }
      if (config.hud.cleanF3ShowSpeed) {
         double dx = client.field_1724.method_23317() - client.field_1724.field_6014;
         double dz = client.field_1724.method_23321() - client.field_1724.field_5969;
         double speed = Math.sqrt(dx * dx + dz * dz) * 20.0;
         avail.put("speed", new String[]{"Speed", com.turtmod.utils.Fmt.num(speed, 2) + " m/s"});
      }
      if (config.hud.cleanF3ShowBiome && client.field_1687 != null) {
         Optional<String> biome = client.field_1687.method_23753(pos).method_40230().map((key) -> key.method_29177().toString());
         avail.put("biome", new String[]{"Biome", biome.orElse("unknown")});
      }
      if (config.hud.cleanF3ShowDimension && client.field_1687 != null) {
         avail.put("dim", new String[]{"Dimension", client.field_1687.method_27983().method_29177().toString()});
      }
      if (config.hud.cleanF3ShowDayTime && client.field_1687 != null) {
         long dayTime = client.field_1687.method_8532() % 24000L;
         long day = client.field_1687.method_8532() / 24000L;
         int hour = (int)((dayTime / 1000L + 6L) % 24L);
         int minute = (int)((dayTime % 1000L) * 60L / 1000L);
         avail.put("daytime", new String[]{"Time", String.format(java.util.Locale.ROOT, "Day %d | %02d:%02d", day, hour, minute)});
      }
      if (config.hud.cleanF3ShowHeldItem) {
         net.minecraft.class_1799 held = client.field_1724.method_6047();
         if (!held.method_7960()) {
            avail.put("held", new String[]{"Held", held.method_7964().getString() + (held.method_7947() > 1 ? " x" + held.method_7947() : "")});
         }
      }
      if (config.hud.cleanF3ShowMemory) {
         long max = Runtime.getRuntime().maxMemory();
         long used = Runtime.getRuntime().totalMemory() - Runtime.getRuntime().freeMemory();
         avail.put("mem", new String[]{"Mem", String.format(java.util.Locale.ROOT, "%d%% %dMB/%dMB", used * 100L / max, used / 1048576L, max / 1048576L)});
      }
      if (config.hud.cleanF3ShowLookingAt) {
         class_239 hit = client.field_1765;
         if (hit instanceof class_3965 blockHit) {
            class_2338 lp = blockHit.method_17777();
            avail.put("look", new String[]{"Looking at", "block " + lp.method_10263() + " " + lp.method_10264() + " " + lp.method_10260()});
         } else if (hit instanceof class_3966 entityHit) {
            avail.put("look", new String[]{"Looking at", "entity " + entityHit.method_17782().method_5477().getString()});
         }
      }

      List<String> order = config.hud.cleanF3Order != null && !config.hud.cleanF3Order.isEmpty()
         ? config.hud.cleanF3Order : TurtModConfig.Hud.defaultCleanF3Order();
      List<String> keys = new ArrayList<>();
      for (String key : order) if (avail.containsKey(key)) keys.add(key);
      for (String key : avail.keySet()) if (!keys.contains(key)) keys.add(key);
      if (config.hud.cleanF3Sections) {   // each section once, your order kept inside it
         List<String> secs = List.of("Performance", "Position", "World", "Target");
         keys.sort(java.util.Comparator.comparingInt(k -> secs.indexOf(sectionOf(k))));
      }
      String lastSec = null;
      for (String key : keys) {
         lastSec = section(out, config, key, lastSec);
         out.add(avail.get(key));
      }
      return out;
   }

   private static String sectionOf(String key) {
      return switch (key) {
         case "fps", "mem" -> "Performance";
         case "pos", "block", "chunk", "facing", "speed" -> "Position";
         case "light", "biome", "dim", "daytime" -> "World";
         default -> "Target";
      };
   }

   /** Vanilla's own F3 text columns for this frame (captured by DebugHudMixin), used by "All Vanilla Lines". */
   public static List<String> vanillaLeft, vanillaRight;

   /**
    * Every vanilla F3 line (plus other mods' F3 entries) in the Clean F3 style: "Label: value" split at the first
    * colon, blank lines = group breaks, and each group gets a BetterF3-style module name from what it contains.
    */
   public static List<String[]> fromVanilla(List<String> src, TurtModConfig config) {
      List<String[]> out = new ArrayList<>();
      if (src == null) return out;
      boolean newGroup = true;
      String lastHead = null;
      for (String raw : src) {
         if (raw == null || raw.isBlank()) {
            newGroup = true;
            continue;
         }
         if (raw.startsWith("Debug charts:") || raw.startsWith("To edit:")) continue;
         if (newGroup && config.hud.cleanF3Sections) {
            String hd = moduleOf(raw);
            if (!hd.equals(lastHead)) out.add(new String[]{"#", hd});
            lastHead = hd;
         }
         newGroup = false;
         int c = raw.indexOf(": ");
         if (c > 0 && c < 28) out.add(new String[]{raw.substring(0, c), raw.substring(c + 2)});
         else out.add(new String[]{"", raw});
      }
      return out;
   }

   /** BetterF3-like module name for a vanilla line group, from its first line. */
   private static String moduleOf(String line) {
      String l = line.toLowerCase(java.util.Locale.ROOT);
      if (l.startsWith("minecraft")) return "Minecraft";
      if (l.contains("fps") || l.contains("tick")) return "Performance";
      if (l.contains("server") || l.contains("packets") || l.contains("ms ticks")) return "Server";
      if (l.startsWith("c:") || l.startsWith("e:") || l.startsWith("p:") || l.contains("chunk") || l.startsWith("sections")) return "Chunks";
      if (l.startsWith("xyz") || l.startsWith("block") || l.contains("facing") || l.contains("rotation")) return "Position";
      if (l.contains("light") || l.contains("biome") || l.contains("difficulty") || l.contains("day")) return "World";
      if (l.contains("sound") || l.contains("mood")) return "Sound";
      if (l.startsWith("java") || l.startsWith("mem") || l.startsWith("cpu") || l.startsWith("display") || l.contains("allocat")) return "System";
      if (l.contains("targeted") || l.startsWith("#")) return "Target";
      if (l.contains("render") || l.contains("graphics") || l.contains("shader")) return "Graphics";
      return "Info";
   }

   /** BetterF3-style modules: a small header line {"#", name} whenever the section changes (idea only). */
   private static String section(List<String[]> out, TurtModConfig config, String key, String last) {
      if (!config.hud.cleanF3Sections) return last;
      String sec = sectionOf(key);
      if (!sec.equals(last)) out.add(new String[]{"#", sec});
      return sec;
   }

   /**
    * The vanilla-style right-hand column: system info plus what you're looking at. Anchored to the
    * right screen edge like vanilla's, so it isn't part of the draggable left panel.
    */
   public static List<String[]> buildRightLines(class_310 client, TurtModConfig config) {
      List<String[]> out = new ArrayList<>();
      if (client == null || client.field_1724 == null || !config.hud.cleanF3RightColumn) {
         return out;
      }
      Runtime rt = Runtime.getRuntime();
      long max = rt.maxMemory();
      long total = rt.totalMemory();
      long used = total - rt.freeMemory();

      out.add(new String[]{"Java", System.getProperty("java.version", "?") + " " + System.getProperty("sun.arch.data.model", "64") + "bit"});
      out.add(new String[]{"Mem", String.format(java.util.Locale.ROOT, "%d%% %d/%dMB", used * 100L / max, used / 1048576L, max / 1048576L)});
      out.add(new String[]{"Allocated", String.format(java.util.Locale.ROOT, "%d%% %dMB", total * 100L / max, total / 1048576L)});
      out.add(new String[]{"CPU", rt.availableProcessors() + "x " + System.getProperty("os.arch", "?")});
      if (client.method_22683() != null) {
         out.add(new String[]{"Display", client.method_22683().method_4489() + "x" + client.method_22683().method_4506()});
      }

      // Targeted block / entity, with the block's id like vanilla shows.
      class_239 hit = client.field_1765;
      if (hit instanceof class_3965 blockHit && client.field_1687 != null) {
         class_2338 bp = blockHit.method_17777();
         out.add(new String[]{"Targeted Block", bp.method_10263() + " " + bp.method_10264() + " " + bp.method_10260()});
         try {
            String id = net.minecraft.class_7923.field_41175.method_10221(client.field_1687.method_8320(bp).method_26204()).toString();
            out.add(new String[]{"", id});
         } catch (Exception ignored) {
         }
      } else if (hit instanceof class_3966 entityHit) {
         out.add(new String[]{"Targeted Entity", entityHit.method_17782().method_5477().getString()});
      }
      return out;
   }

   /** Unscaled pixel width of the widest "label: value" line (incl. the per-line bg padding). */
   public static int boxWidth(class_310 client, List<String[]> lines) {
      if (client == null || lines.isEmpty()) {
         return 0;
      }
      class_327 font = client.field_1772;
      int sep = font.method_1727(": ");
      int w = 0;
      for (String[] line : lines) {
         w = Math.max(w, "#".equals(line[0]) ? font.method_1727(line[1]) : (line[0].isEmpty() ? 0 : font.method_1727(line[0]) + sep) + font.method_1727(line[1]));
      }
      return w + LEFT_PAD + 2;
   }

   /** Unscaled pixel height of the panel. */
   public static int boxHeight(List<String[]> lines) {
      return lines.isEmpty() ? 0 : lines.size() * LINE_H + TOP_PAD + 1;
   }

   public static void render(class_332 context, class_310 client, TurtModConfig config) {
      if (!config.misc.enabled) {
         return;
      }
      renderRight(context, client, config);
      List<String[]> lines = config.hud.cleanF3AllLines && vanillaLeft != null ? fromVanilla(vanillaLeft, config) : buildLines(client, config);
      if (lines.isEmpty()) {
         return;
      }
      class_327 font = client.field_1772;
      float scale = CustomThemeRenderer.getHudScale(config, config.hud.cleanF3ScalePercent);
      // Non-destructive on-screen clamp (matches the editor's DEBUG footprint math).
      int scaledW = Math.round(Math.max(80, boxWidth(client, lines)) * scale);
      int scaledH = Math.round(Math.max(20, boxHeight(lines)) * scale);
      int x = HudEditorFeature.placeX(client, config.hud.cleanF3X, scaledW);
      int y = HudEditorFeature.placeY(client, config.hud.cleanF3Y, scaledH);
      int sep = font.method_1727(": ");
      // slide-in when F3 opens (resets if F3 was closed for a moment)
      long nowNs = System.nanoTime();
      if (nowNs - f3LastNs > 250_000_000L) f3Open = 0f;
      float dt = Math.min(0.1f, (nowNs - f3LastNs) / 1e9f);
      f3LastNs = nowNs;
      f3Open = config.hud.cleanF3Animate ? Math.min(1f, f3Open + dt * 6f) : 1f;
      float ease = 1f - (1f - f3Open) * (1f - f3Open) * (1f - f3Open);
      int bgColor = (Math.max(0, Math.min(255, config.hud.cleanF3BackgroundAlpha)) << 24) | (BF3_BG & 0xFFFFFF);
      context.method_51448().pushMatrix();
      context.method_51448().translate((1f - ease) * -40f, 0f);
      context.method_51448().translate((float)x, (float)y);
      context.method_51448().scale(scale, scale);
      context.method_51448().translate((float)(-x), (float)(-y));

      int textX = x + LEFT_PAD;
      for (int i = 0; i < lines.size(); i++) {
         String[] line = lines.get(i);
         int ly = y + TOP_PAD + i * LINE_H;
         if ("#".equals(line[0])) {   // section header: small, accent, no background
            int hc = CustomThemeRenderer.getAccentColor(config);
            context.method_51448().pushMatrix();
            context.method_51448().translate((float) textX, ly + 2f);
            context.method_51448().scale(0.75f, 0.75f);
            context.method_51439(font, class_2561.method_43470(line[1].toUpperCase(java.util.Locale.ROOT)), 0, 0, hc, config.hud.cleanF3Shadow);
            context.method_51448().popMatrix();
            continue;
         }
         int labelW = font.method_1727(line[0]) + sep;
         int lineW = labelW + font.method_1727(line[1]);
         // BetterF3-style: each line gets its own translucent rectangle sized to its text.
         if (config.hud.cleanF3ShowBackground) {
            context.method_25294(textX - 1, ly - 1, textX + lineW + 1, ly + LINE_H - 1, bgColor);
         }
         int labelColor = config.hud.cleanF3ThemeColors ? CustomThemeRenderer.getAccentColor(config) : config.hud.cleanF3LabelColor;
         int valueColor = config.hud.cleanF3ThemeColors ? CustomThemeRenderer.getTextColor(config) : config.hud.cleanF3ValueColor;
         context.method_51439(font, class_2561.method_43470(line[0] + ": "), textX, ly, labelColor, config.hud.cleanF3Shadow);
         context.method_51439(font, class_2561.method_43470(line[1]), textX + labelW, ly, valueColor, config.hud.cleanF3Shadow);
      }
      context.method_51448().popMatrix();
   }

   /** Vanilla-style right column, right-aligned to the screen edge and scaled like the left panel. */
   private static void renderRight(class_332 context, class_310 client, TurtModConfig config) {
      List<String[]> lines = config.hud.cleanF3AllLines && vanillaRight != null
         ? (config.hud.cleanF3RightColumn ? fromVanilla(vanillaRight, config) : new ArrayList<>()) : buildRightLines(client, config);
      if (lines.isEmpty()) {
         return;
      }
      class_327 font = client.field_1772;
      int sep = font.method_1727(": ");
      float scale = CustomThemeRenderer.getHudScale(config, config.hud.cleanF3ScalePercent);
      int screenW = Math.round(context.method_51421() / scale);
      // same placement as the left panel (clamped on-screen), in the scaled space used below
      int y = Math.round(HudEditorFeature.placeY(client, config.hud.cleanF3Y, Math.round(boxHeight(lines) * scale)) / scale);
      int bgColor = (Math.max(0, Math.min(255, config.hud.cleanF3BackgroundAlpha)) << 24) | (BF3_BG & 0xFFFFFF);

      context.method_51448().pushMatrix();
      context.method_51448().scale(scale, scale);
      for (int i = 0; i < lines.size(); i++) {
         String[] line = lines.get(i);
         int ly = y + TOP_PAD + i * LINE_H;
         if ("#".equals(line[0])) {   // section header, right-aligned, small accent caps
            String hd = line[1].toUpperCase(java.util.Locale.ROOT);
            context.method_51448().pushMatrix();
            context.method_51448().translate(screenW - 4 - font.method_1727(hd) * 0.75f, ly + 2f);
            context.method_51448().scale(0.75f, 0.75f);
            context.method_51439(font, class_2561.method_43470(hd), 0, 0, CustomThemeRenderer.getAccentColor(config), config.hud.cleanF3Shadow);
            context.method_51448().popMatrix();
            continue;
         }
         boolean labelled = !line[0].isEmpty();
         int labelW = labelled ? font.method_1727(line[0]) + sep : 0;
         int lineW = labelW + font.method_1727(line[1]);
         int lx = screenW - lineW - 4;
         if (config.hud.cleanF3ShowBackground) {
            context.method_25294(lx - 1, ly - 1, lx + lineW + 1, ly + LINE_H - 1, bgColor);
         }
         int labelColor = config.hud.cleanF3ThemeColors ? CustomThemeRenderer.getAccentColor(config) : config.hud.cleanF3LabelColor;
         int valueColor = config.hud.cleanF3ThemeColors ? CustomThemeRenderer.getTextColor(config) : config.hud.cleanF3ValueColor;
         if (labelled) {
            context.method_51439(font, class_2561.method_43470(line[0] + ": "), lx, ly, labelColor, config.hud.cleanF3Shadow);
         }
         context.method_51439(font, class_2561.method_43470(line[1]), lx + labelW, ly, valueColor, config.hud.cleanF3Shadow);
      }
      context.method_51448().popMatrix();
   }
}
