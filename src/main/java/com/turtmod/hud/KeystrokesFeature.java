package com.turtmod.hud;

import com.turtmod.config.TurtModConfig;
import com.turtmod.utils.CPSTracker;
import java.util.Objects;
import net.minecraft.class_310;
import net.minecraft.class_332;

public final class KeystrokesFeature {
   private static final String CPS_BOTH_SAMPLE = "20 | 20";
   private static final int PANEL_PADDING = 3;
   private static final int KEY_SIZE = 16;
   /** Gap between keys (option "Gap Between Keys", default 2). */
   private static int gap() {
      com.turtmod.config.TurtModConfig c = com.turtmod.TurtModClient.getConfig();
      return c == null ? 2 : Math.max(0, Math.min(8, c.hud.keystrokesGap));
   }
   private static final int KEY_HEIGHT = 16;
   private static int leftCps = 0;
   private static int rightCps = 0;
   private static boolean wPressed = false;
   private static boolean aPressed = false;
   private static boolean sPressed = false;
   private static boolean dPressed = false;
   private static boolean spacePressed = false;
   private static boolean leftMousePressed = false;
   private static boolean rightMousePressed = false;

   private KeystrokesFeature() {
   }

   public static void tick(class_310 client, TurtModConfig config) {
      if (client.field_1724 != null && config.misc.enabled && config.hud.keystrokesHud) {
         leftCps = CPSTracker.getLeftCPS();
         rightCps = CPSTracker.getRightCPS();
      }
   }

   /** Reads the player's REAL bindings every frame (rebinds / AZERTY / mouse binds all work). */
   private static void sampleKeys(class_310 client) {
      net.minecraft.class_315 o = client.field_1690;
      wPressed = o.field_1894.method_1434();
      aPressed = o.field_1913.method_1434();
      sPressed = o.field_1881.method_1434();
      dPressed = o.field_1849.method_1434();
      spacePressed = o.field_1903.method_1434();
      leftMousePressed = o.field_1886.method_1434();
      rightMousePressed = o.field_1904.method_1434();
   }

   /** Short label for a binding: "W", "Z", "Space", "LShift"… (max 6 chars so it fits a key cell). */
   // key labels are read from the keybind once a second (picks up rebinds) instead of every frame
   private static final java.util.Map<net.minecraft.class_304, String> LABELS = new java.util.IdentityHashMap<>();
   private static long labelsAt;

   private static boolean bottomRow(TurtModConfig c) {
      return c.hud.keystrokesShowSneak || (c.hud.keystrokesExtraKey != null && c.hud.keystrokesExtraKey != TurtModConfig.KeystrokeExtra.NONE);
   }

   /** Number of key rows shown (WASD = 2 rows, then space, mouse, bottom). */
   private static int rows(TurtModConfig c) {
      return (c.hud.keystrokesShowWasd ? 2 : 0) + (c.hud.keystrokesShowSpace ? 1 : 0) + (c.hud.keystrokesShowMouse ? 1 : 0) + (bottomRow(c) ? 1 : 0);
   }

   private static int clusterHeight(TurtModConfig c) {
      int n = c.hud.keystrokesHud ? rows(c) : 0;
      return n == 0 ? 0 : n * KEY_HEIGHT + (n - 1) * gap();
   }

   private static net.minecraft.class_304 extraKey(net.minecraft.class_315 o, TurtModConfig c) {
      if (c.hud.keystrokesExtraKey == null) return null;
      return switch (c.hud.keystrokesExtraKey) {
         case SPRINT -> o.field_1867;
         case DROP -> o.field_1869;
         case INVENTORY -> o.field_1822;
         case SWAP_HANDS -> o.field_1831;
         case PICK_BLOCK -> o.field_1871;
         case PLAYER_LIST -> o.field_1907;
         case PERSPECTIVE -> o.field_1824;
         default -> null;
      };
   }

   private static String label(net.minecraft.class_304 key, String fallback) {
      long now = System.currentTimeMillis();
      if (now - labelsAt > 1000L) {
         labelsAt = now;
         LABELS.clear();
      }
      return LABELS.computeIfAbsent(key, k -> labelUncached(k, fallback));
   }

   private static String labelUncached(net.minecraft.class_304 key, String fallback) {
      try {
         String s = key.method_16007().getString();
         if (s == null || s.isBlank()) {
            return fallback;
         }
         s = s.replace("Left ", "L").replace("Right ", "R").replace("Button ", "M");
         if (s.length() == 1) {
            return s.toUpperCase(java.util.Locale.ROOT);
         }
         return s.length() > 6 ? s.substring(0, 6) : s;
      } catch (RuntimeException e) {
         return fallback;
      }
   }

   public static void render(class_332 context, class_310 client, TurtModConfig config) {
      if (client.field_1724 != null && config.misc.enabled && config.hud.keystrokesHud) {
         int x = HudEditorFeature.placeX(client, config.hud.keystrokesHudX, getScaledWidth(config));
         int y = HudEditorFeature.placeY(client, config.hud.keystrokesHudY, getScaledHeight(config));
         drawAt(context, client, config, x, y);
      }
   }

   /** Live-settings preview: draw the HUD at (x,y) with the current settings (no config position/clamp).
    *  Caller (HudPreview) temporarily forces the module on so the cluster + sizing are correct. */
   public static void renderPreview(class_332 context, class_310 client, TurtModConfig config, int x, int y) {
      drawAt(context, client, config, x, y);
   }

   private static void drawAt(class_332 context, class_310 client, TurtModConfig config, int x, int y) {
      {
         float scale = CustomThemeRenderer.getHudScale(config, config.hud.keystrokesHudScalePercent);
         PanelSize size = getPanelBaseSize(client, config);
         boolean transparentText = CustomThemeRenderer.isTransparentTextMode(config);
         int clusterWidth = 3 * KEY_SIZE + 2 * gap();
         int mouseKeyWidth = (clusterWidth - gap()) / 2;
         int clusterHeight = clusterHeight(config);
         context.method_51448().pushMatrix();
         context.method_51448().translate((float)x, (float)y);
         context.method_51448().scale(scale, scale);
         context.method_51448().translate((float)(-x), (float)(-y));
         boolean renderPanel = !transparentText || config.hud.keystrokesHud;
         if (renderPanel) {
            CustomThemeRenderer.renderThemedBox(context, x, y, size.width, size.height, config);
         }

         int contentX = x + 3;
         int contentY = y + 3;
         if (config.hud.keystrokesHud) {
            sampleKeys(client);
            net.minecraft.class_315 o = client.field_1690;
            int step = KEY_SIZE + gap();
            int rowStep = KEY_HEIGHT + gap();
            int rowY = contentY;
            if (config.hud.keystrokesShowWasd) {
               renderKey(context, client, config, arrowOr(config, "▲", label(o.field_1894, "W")), wPressed, contentX + step, rowY, KEY_SIZE);
               rowY += rowStep;
               renderKey(context, client, config, arrowOr(config, "◀", label(o.field_1913, "A")), aPressed, contentX, rowY, KEY_SIZE);
               renderKey(context, client, config, arrowOr(config, "▼", label(o.field_1881, "S")), sPressed, contentX + step, rowY, KEY_SIZE);
               renderKey(context, client, config, arrowOr(config, "▶", label(o.field_1849, "D")), dPressed, contentX + 2 * step, rowY, KEY_SIZE);
               rowY += rowStep;
            }
            if (config.hud.keystrokesShowSpace) {
               renderKey(context, client, config, label(o.field_1903, "Space"), spacePressed, contentX, rowY, clusterWidth);
               rowY += rowStep;
            }
            if (config.hud.keystrokesShowMouse) {
               renderKey(context, client, config, "LMB", leftMousePressed, contentX, rowY, mouseKeyWidth);
               renderKey(context, client, config, "RMB", rightMousePressed, contentX + mouseKeyWidth + gap(), rowY, mouseKeyWidth);
               rowY += rowStep;
            }
            if (bottomRow(config)) {
               int row5Y = rowY;
               net.minecraft.class_304 extra = extraKey(o, config);
               if (config.hud.keystrokesShowSneak && extra != null) {   // split the row
                  renderKey(context, client, config, label(o.field_1832, "Sneak"), o.field_1832.method_1434(), contentX, row5Y, mouseKeyWidth);
                  renderKey(context, client, config, label(extra, "?"), extra.method_1434(), contentX + mouseKeyWidth + gap(), row5Y, mouseKeyWidth);
               } else if (extra != null) {
                  renderKey(context, client, config, label(extra, "?"), extra.method_1434(), contentX, row5Y, clusterWidth);
               } else {
                  renderKey(context, client, config, label(o.field_1832, "Sneak"), o.field_1832.method_1434(), contentX, row5Y, clusterWidth);
               }
            }
         }

         if (config.hud.keystrokesShowCps) {
            int cpsY = contentY + clusterHeight + (clusterHeight > 0 ? 3 : 0);
            String cpsText = buildCpsText(config);
            if (transparentText && !config.hud.keystrokesHud) {
               CustomThemeRenderer.renderBracketedText(context, client.field_1772, cpsText.toLowerCase(), contentX, cpsY, CustomThemeRenderer.getTextColor(config), config);
            } else {
               int cpsTextW = CustomThemeRenderer.textWidth(client.field_1772, cpsText, config);
               int cpsWidth = Math.max(clusterWidth, cpsTextW + 8);
               CustomThemeRenderer.renderSlotCell(context, contentX, cpsY, cpsWidth, 12, config, true);
               int textX = contentX + (cpsWidth - cpsTextW) / 2;
               CustomThemeRenderer.drawHudLabel(context, client.field_1772, cpsText, textX, cpsY + 2, CustomThemeRenderer.getTextColor(config), config);
            }
         }

         context.method_51448().popMatrix();
      }
   }

   // Smooth Press: how "pressed" each key looks (0..1), eased toward the real state every frame
   private static final java.util.Map<String, Float> PRESS = new java.util.HashMap<>();
   private static long pressNs;
   private static float frameDt;

   private static int keyFill(TurtModConfig config, boolean pressed) {
      return pressed && config.hud.keystrokesUsePressedColor
         ? CustomThemeRenderer.applyHudOpacity(config, CustomThemeRenderer.pickedArgb(config.hud.keystrokesPressedColor))
         : CustomThemeRenderer.getKeyBackground(config, pressed);
   }

   private static int keyText(TurtModConfig config, boolean pressed) {
      return pressed && config.hud.keystrokesUsePressedColor
         ? CustomThemeRenderer.applyHudOpacity(config, CustomThemeRenderer.pickedArgb(config.hud.keystrokesPressedTextColor))
         : CustomThemeRenderer.getKeyTextColor(config, pressed);
   }

   /** "Arrows Instead Of Letters": movement keys show arrows (Lunar-style). */
   private static String arrowOr(TurtModConfig config, String arrow, String letter) {
      return config.hud.keystrokesArrows ? arrow : letter;
   }

   private static void renderKey(class_332 context, class_310 client, TurtModConfig config, String label, boolean pressed, int x, int y, int width) {
      // Rounded key cells so each key matches the rounded look of every other HUD (was sharp tiled
      // rectangles). In clean/no-background mode idle keys draw nothing (just the letter); a pressed key
      // gets a subtle rounded fill (or the user's custom pressed colour).
      int fill, textColor;
      if (config.hud.keystrokesSmoothPress) {
         long now = System.nanoTime();
         if (now - pressNs > 2_000_000L) {   // first key drawn this frame: work out the frame time once
            frameDt = pressNs == 0 ? 0f : Math.min((now - pressNs) / 1e9f, 0.05f);
            pressNs = now;
         }
         float dt = frameDt;
         String key = x + ":" + y;
         float k = com.turtmod.ui.menu.Paint.approach(PRESS.getOrDefault(key, pressed ? 1f : 0f), pressed ? 1f : 0f, dt, pressed ? 40f : 1000f / Math.max(10, config.hud.keystrokesFadeMs));
         PRESS.put(key, k);
         fill = com.turtmod.ui.menu.Paint.mix(keyFill(config, false), keyFill(config, true), k);
         textColor = com.turtmod.ui.menu.Paint.mix(keyText(config, false), keyText(config, true), k);
      } else {
         fill = keyFill(config, pressed);
         textColor = keyText(config, pressed);
      }
      CustomThemeRenderer.renderKeyCell(context, x, y, width, 16, config, fill);

      int textWidth = CustomThemeRenderer.textWidth(client.field_1772, label, config);
      int textX = x + Math.max(0, (width - textWidth) / 2);
      Objects.requireNonNull(client.field_1772);
      int textY = y + Math.max(0, (16 - 9) / 2);
      CustomThemeRenderer.drawHudLabel(context, client.field_1772, label, textX, textY, textColor, config);
   }

   public static int getScaledWidth(TurtModConfig config) {
      class_310 client = class_310.method_1551();
      PanelSize size = getPanelBaseSize(client, config);
      return Math.round((float)size.width * CustomThemeRenderer.getHudScale(config, config.hud.keystrokesHudScalePercent));
   }

   public static int getScaledHeight(TurtModConfig config) {
      class_310 client = class_310.method_1551();
      PanelSize size = getPanelBaseSize(client, config);
      return Math.round((float)size.height * CustomThemeRenderer.getHudScale(config, config.hud.keystrokesHudScalePercent));
   }

   private static PanelSize getPanelBaseSize(class_310 client, TurtModConfig config) {
      int clusterWidth = 3 * KEY_SIZE + 2 * gap();
      int clusterHeight = clusterHeight(config);
      String cpsText = buildCpsSampleText(config);
      if (client != null && client.field_1772 != null) {
         int var9 = client.field_1772.method_1727(cpsText) + 8;
      } else {
         boolean var10000 = true;
      }

      int panelWidth = clusterWidth + 2 * PANEL_PADDING;
      int cpsHeight = config.hud.keystrokesShowCps ? 14 : 0;
      int panelHeight = clusterHeight + (config.hud.keystrokesShowCps && clusterHeight > 0 ? 6 : 0) + cpsHeight + 6;
      return new PanelSize(panelWidth, Math.max(panelHeight, 20));
   }

   private static String buildCpsText(TurtModConfig config) {
      if (config.hud.cpsShowBoth) {
         return leftCps + " | " + rightCps;
      } else {
         return config.hud.cpsShowRightClick ? CustomThemeRenderer.num(rightCps) : CustomThemeRenderer.num(leftCps);
      }
   }

   private static String buildCpsSampleText(TurtModConfig config) {
      return config.hud.cpsShowBoth ? "20 | 20" : "20";
   }

   private static record PanelSize(int width, int height) {
   }
}
