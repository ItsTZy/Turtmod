package com.turtmod.hud;

import com.turtmod.combat.HealthNumberFeature;
import com.turtmod.config.ConfigManager;
import com.turtmod.config.TurtModConfig;
import java.util.List;
import net.minecraft.class_11908;
import net.minecraft.class_310;
import net.minecraft.class_332;

public final class HudEditorFeature {
   private static Anchor dragging;
   // Lunar-style resize handle: drag the green dot in the selected element's bottom-right corner
   private static Anchor resizing;
   private static int resizeStartScale, resizeStartW;
   private static double resizeStartMouseX;
   private static final int HANDLE = 5;
   private static long lastScrollEdit;

   // ---- undo / redo (Ctrl+Z / Ctrl+Y): JSON snapshots of hud + visual + combat, taken when an edit starts
   private static final com.google.gson.Gson UNDO_GSON = new com.google.gson.Gson();
   private static final java.util.ArrayDeque<String> UNDO = new java.util.ArrayDeque<>(), REDO = new java.util.ArrayDeque<>();

   private static String snapshot(TurtModConfig c) {
      com.google.gson.JsonObject o = new com.google.gson.JsonObject();
      o.add("hud", UNDO_GSON.toJsonTree(c.hud));
      o.add("visual", UNDO_GSON.toJsonTree(c.visual));
      o.add("combat", UNDO_GSON.toJsonTree(c.combat));
      return o.toString();
   }

   private static void restore(TurtModConfig c, String json) {
      com.google.gson.JsonObject o = com.google.gson.JsonParser.parseString(json).getAsJsonObject();
      copyInto(c.hud, UNDO_GSON.fromJson(o.get("hud"), TurtModConfig.Hud.class));
      copyInto(c.visual, UNDO_GSON.fromJson(o.get("visual"), TurtModConfig.Visual.class));
      copyInto(c.combat, UNDO_GSON.fromJson(o.get("combat"), c.combat.getClass()));
      ConfigManager.save(c);
   }

   /** Copies every public non-final field (the config objects themselves stay the same instances). */
   private static void copyInto(Object target, Object from) {
      if (target == null || from == null) return;
      for (java.lang.reflect.Field f : target.getClass().getFields()) {
         if (java.lang.reflect.Modifier.isFinal(f.getModifiers()) || java.lang.reflect.Modifier.isStatic(f.getModifiers())) continue;
         try {
            f.set(target, f.get(from));
         } catch (IllegalAccessException ignored) {
         }
      }
   }

   /** Call BEFORE changing anything (drag start, scale, nudge, reset). */
   public static void beginEdit(TurtModConfig c) {
      if (c == null) return;
      UNDO.push(snapshot(c));
      while (UNDO.size() > 40) UNDO.removeLast();
      REDO.clear();
   }

   public static boolean undo(TurtModConfig c) {
      if (UNDO.isEmpty()) return false;
      REDO.push(snapshot(c));
      restore(c, UNDO.pop());
      return true;
   }

   public static boolean redo(TurtModConfig c) {
      if (REDO.isEmpty()) return false;
      UNDO.push(snapshot(c));
      restore(c, REDO.pop());
      return true;
   }

   /** Right-click: put one element back at its default spot and size. */
   public static void resetOne(Anchor a, class_310 client, TurtModConfig c) {
      beginEdit(c);
      TurtModConfig fresh = ConfigManager.loadBundledDefaults();   // same source as module "Reset to Defaults"
      fresh.hud.layoutRefWidth = c.hud.layoutRefWidth;
      fresh.hud.layoutRefHeight = c.hud.layoutRefHeight;
      int x, y;
      try {
         x = getX(a, client, fresh);
         y = getY(a, client, fresh);
      } catch (RuntimeException e) {
         return;
      }
      try {
         setElementScalePercent(a, c, 100);
      } catch (RuntimeException ignored) {
      }
      moveAnchor(a, x, y, client, c);
      ConfigManager.save(c);
   }
   private static Anchor selected;
   private static int dragOffsetX;
   private static int dragOffsetY;
   private static final int CLOSE_SIZE = 11;   // odd, so the 5-px X has one exact centre pixel

   // ── Multi-select + groups (round 9 phase 2) ────────────────────────────────────────────────────
   /** Everything selected (always contains {@link #selected} when that is non-null). */
   private static final java.util.LinkedHashSet<Anchor> picked = new java.util.LinkedHashSet<>();
   /** Members moved by the current drag: anchor -> display {x, y} at drag start. */
   private static final java.util.LinkedHashMap<Anchor, int[]> dragStart = new java.util.LinkedHashMap<>();
   /** Union box {x, y, w, h} of the moving members at drag start, and the mouse at drag start. */
   private static int[] dragUnion;
   private static double dragMouseX, dragMouseY;
   /** Marquee (rubber-band) selection: start + current corner, or null. */
   private static int[] marquee;
   private static boolean marqueeAdd;

   public static java.util.Set<Anchor> getPicked() { return java.util.Collections.unmodifiableSet(picked); }

   public static int[] getMarquee() { return marquee; }

   private static void selectOnly(Anchor a) {
      picked.clear();
      selected = a;
      if (a != null) picked.add(a);
   }

   /** Picks exactly this HUD (the icon bar acting on a hovered HUD). */
   public static void select(Anchor a) {
      selectOnly(a);
   }

   public static void clearSelection() {
      selectOnly(null);
   }

   /** Group id of an element, or null. */
   public static String groupOf(Anchor a, TurtModConfig c) {
      return a == null || c.hud.hudGroups == null ? null : c.hud.hudGroups.get(a.name());
   }

   /** The element plus every other enabled member of its group. */
   private static java.util.List<Anchor> withGroup(Anchor a, TurtModConfig c) {
      java.util.List<Anchor> out = new java.util.ArrayList<>();
      out.add(a);
      String g = groupOf(a, c);
      if (g == null) return out;
      for (Anchor o : Anchor.ALL) if (o != a && g.equals(groupOf(o, c)) && isEnabled(o, c)) out.add(o);
      return out;
   }

   /** Ctrl+G: put every picked element into one new group (2+ needed). Returns false if nothing changed. */
   public static boolean groupPicked(TurtModConfig c) {
      if (picked.size() < 2) return false;
      beginEdit(c);
      if (c.hud.hudGroups == null) c.hud.hudGroups = new java.util.LinkedHashMap<>();
      String id = "g" + Long.toString(System.currentTimeMillis() % 1_000_000_000L, 36);
      for (Anchor a : picked) c.hud.hudGroups.put(a.name(), id);
      ConfigManager.save(c);
      return true;
   }

   /** Ctrl+Shift+G: take every picked element out of its group. */
   public static boolean ungroupPicked(TurtModConfig c) {
      if (c.hud.hudGroups == null || picked.isEmpty()) return false;
      boolean any = false;
      for (Anchor a : picked) any |= c.hud.hudGroups.containsKey(a.name());
      if (!any) return false;
      beginEdit(c);
      for (Anchor a : picked) c.hud.hudGroups.remove(a.name());
      ConfigManager.save(c);
      return true;
   }

   /** Hides the picked elements (turns their module/element off). The editor bar's "Hide" button. */
   public static void hidePicked(TurtModConfig c) {
      if (picked.isEmpty()) return;
      beginEdit(c);
      for (Anchor a : new java.util.ArrayList<>(picked)) {
         if (a != Anchor.ZOOM) setEnabled(a, false, c);
      }
      clearSelection();
      dragging = null;
      ConfigManager.save(c);
   }

   /** Snap distance in GUI units: 6 real screen pixels at every GUI scale (OneConfig HudSnapping). */
   private static int snapDist(class_310 client) {
      int scale = Math.max(1, client.method_22683().method_4495());
      return Math.max(1, Math.round(6f / scale));
   }

   /** Screen box {x, y, w, h} of an element, or null when it has no footprint. */
   static int[] rectOf(Anchor a, class_310 client, TurtModConfig c) {
      if (!isEnabled(a, c)) return null;
      int w = getWidth(a, client, c), h = getHeight(a, client, c);
      if (w <= 0 || h <= 0) return null;
      return new int[]{getX(a, client, c), getY(a, client, c), w, h};
   }

   /**
    * Where vanilla HUD parts sit (not moved by TurtMod): {x, y, w, h} + a label. Drawn as faint dashed ghosts and
    * used as snap targets. Sizes come from the live options (chat width/height/scale) and the real boss bar count.
    */
   public static java.util.List<Object[]> vanillaGhosts(class_310 client, TurtModConfig c) {
      java.util.List<Object[]> out = new java.util.ArrayList<>();
      int sw = client.method_22683().method_4486(), sh = client.method_22683().method_4502();
      if (!isEnabled(Anchor.HUD_HOTBAR, c)) {
         // measured from the player like vanilla lays it out (class_329): extra heart rows, armour row, offhand slot
         int top = sh - 39, left = sw / 2 - 91, right = sw / 2 + 91;
         var p = client.field_1724;
         if (p != null) {
            float max = Math.max(p.method_6063(), p.method_6032()) + p.method_6067();
            int rows = (int) Math.ceil(max / 2f / 10f);
            int rowH = Math.max(10 - (rows - 2), 3);
            top -= Math.max(0, rows - 1) * rowH;
            if (p.method_6096() > 0) top -= 10;
            if (!p.method_6079().method_7960()) {
               if (p.method_6068() == net.minecraft.class_1306.field_6183) left -= 29; else right += 29;
            }
         }
         out.add(new Object[]{new int[]{left, top, right - left, sh - top}, "Hotbar"});
      }
      try {   // chat size from the real options (class_338 = ChatHud: method_1806 width, method_1818 height)
         var o = client.field_1690;
         double scale = (Double) o.method_42554().method_41753();
         int cw = (int) Math.round(net.minecraft.class_338.method_1806((Double) o.method_42556().method_41753()) * scale);
         int ch = (int) Math.round(net.minecraft.class_338.method_1818((Double) o.method_41801().method_41753()) * scale);
         out.add(new Object[]{new int[]{2, sh - 40 - ch, cw + 4, ch}, "Chat"});
      } catch (RuntimeException ignored) {
      }
      if (!isEnabled(Anchor.BOSS_BAR, c)) out.add(new Object[]{new int[]{sw / 2 - 91, 2, 182, 17}, "Boss Bar"});
      if (!isEnabled(Anchor.ACTION_BAR, c)) out.add(new Object[]{new int[]{sw / 2 - 80, sh - 74, 160, 12}, "Action Bar"});
      if (!isEnabled(Anchor.TITLE, c)) out.add(new Object[]{new int[]{sw / 2 - 120, sh / 2 - 34, 240, 44}, "Title"});
      return out;
   }

   /**
    * Best alignment of a box [pos, pos+size) against candidate lines: tries the box's start, centre and end
    * against every line and keeps the closest within {@code dist}. Returns {offset, line} or null.
    */
   private static int[] alignSnap(int pos, int size, int[] lines, int count, int dist) {
      int bestOff = 0, bestLine = 0, best = dist + 1;
      int[] mine = {pos, pos + size / 2, pos + size};
      for (int i = 0; i < count; i++) {
         for (int m : mine) {
            int d = Math.abs(lines[i] - m);
            if (d < best) { best = d; bestOff = lines[i] - m; bestLine = lines[i]; }
         }
      }
      return best <= dist ? new int[]{bestOff, bestLine} : null;
   }

   // Snap feedback state (read by HudEditorScreen for the pulse + guides).
   private static boolean snappedX;
   private static boolean snappedY;
   /** Guide lines to draw while dragging (screen coords, -1 = none). */
   private static int guideX = -1;
   private static int guideY = -1;
   /** Current snap distance in GUI units (set from {@link #snapDist} at each drag event). */
   private static int SNAP = 3;

   public static int getGuideX() {
      return dragging != null ? guideX : -1;
   }

   public static int getGuideY() {
      return dragging != null ? guideY : -1;
   }

   // ── Lock ────────────────────────────────────────────────────────────────────────────────────────
   public static boolean isLocked(Anchor a, TurtModConfig c) {
      return a != null && c != null && c.hud.lockedHuds != null && c.hud.lockedHuds.contains(a.name());
   }

   public static void toggleLock(Anchor a, TurtModConfig c) {
      if (a == null || c == null) return;
      if (c.hud.lockedHuds == null) c.hud.lockedHuds = new java.util.ArrayList<>();
      if (!c.hud.lockedHuds.remove(a.name())) c.hud.lockedHuds.add(a.name());
      ConfigManager.save(c);
   }

   // ── Exact values (typed into the inspector) ─────────────────────────────────────────────────────
   /** Moves an element to an exact on-screen spot (kept fully on-screen), with undo. */
   public static void setPosition(Anchor a, int x, int y, class_310 client, TurtModConfig c) {
      if (a == null || isLocked(a, c)) return;
      beginEdit(c);
      int w = getWidth(a, client, c), h = getHeight(a, client, c);
      int sw = client.method_22683().method_4486(), sh = client.method_22683().method_4502();
      moveAnchor(a, Math.max(0, Math.min(Math.max(0, sw - w), x)), Math.max(0, Math.min(Math.max(0, sh - h), y)), client, c);
      ConfigManager.save(c);
   }

   /** Sets an exact size (50..300 %), with undo. Returns false if the element has no size setting. */
   public static boolean setScalePercent(Anchor a, int pct, TurtModConfig c) {
      if (a == null || isLocked(a, c)) return false;
      try {
         getElementScalePercent(a, c);
      } catch (RuntimeException e) {
         return false;
      }
      beginEdit(c);
      setElementScalePercent(a, c, Math.max(50, Math.min(300, pct)));
      ConfigManager.save(c);
      return true;
   }

   // ── Spacing / distance guides ───────────────────────────────────────────────────────────────────
   /** Gap marks drawn by the editor: {horizontal ? 1 : 0, from, to, cross, gap}. */
   private static final List<int[]> gapMarks = new java.util.ArrayList<>();

   public static List<int[]> getGapMarks() {
      return dragging != null ? gapMarks : java.util.Collections.emptyList();
   }

   private static List<int[]> otherRects(Anchor me, class_310 client, TurtModConfig config) {
      List<int[]> out = new java.util.ArrayList<>();
      for (Anchor o : Anchor.ALL) {
         if (o == me || !isEnabled(o, config)) continue;
         int ow = getWidth(o, client, config), oh = getHeight(o, client, config);
         if (ow <= 0 || oh <= 0) continue;
         out.add(new int[]{getX(o, client, config), getY(o, client, config), ow, oh});
      }
      return out;
   }

   // axis helpers: main position / size and cross position / size of a {x,y,w,h} rect
   private static int mp(int[] r, boolean hor) { return hor ? r[0] : r[1]; }
   private static int ms(int[] r, boolean hor) { return hor ? r[2] : r[3]; }
   private static int cp(int[] r, boolean hor) { return hor ? r[1] : r[0]; }
   private static int cs(int[] r, boolean hor) { return hor ? r[3] : r[2]; }

   private static boolean crossOverlap(int[] a, int[] b, boolean hor) {
      return cp(a, hor) < cp(b, hor) + cs(b, hor) && cp(b, hor) < cp(a, hor) + cs(a, hor);
   }

   private static int crossMid(int[] a, int[] b, boolean hor) {
      int lo = Math.max(cp(a, hor), cp(b, hor)), hi = Math.min(cp(a, hor) + cs(a, hor), cp(b, hor) + cs(b, hor));
      return (lo + hi) / 2;
   }

   /** Nearest neighbour before (dir -1) or after (dir 1) {@code me} on an axis, among rects that overlap it across. */
   private static int[] neighbour(int[] me, List<int[]> others, boolean hor, int dir) {
      int[] best = null;
      int mid = mp(me, hor) + ms(me, hor) / 2;
      for (int[] o : others) {
         if (!crossOverlap(me, o, hor)) continue;
         if (dir < 0 && mp(o, hor) + ms(o, hor) <= mid && (best == null || mp(o, hor) + ms(o, hor) > mp(best, hor) + ms(best, hor))) best = o;
         if (dir > 0 && mp(o, hor) >= mid && (best == null || mp(o, hor) < mp(best, hor))) best = o;
      }
      return best;
   }

   /**
    * Equal-spacing snap (OneConfig/Figma style): centre the element between its two neighbours, or match a gap
    * that already exists between two other elements. Returns the move along the axis, or MIN_VALUE for none.
    */
   private static int spacingSnap(int[] me, List<int[]> others, boolean hor) {
      int p = mp(me, hor), s = ms(me, hor);
      int[] l = neighbour(me, others, hor, -1), r = neighbour(me, others, hor, 1);
      if (l != null && r != null) {
         int lEnd = mp(l, hor) + ms(l, hor);
         int free = mp(r, hor) - lEnd - s;
         int gl = p - lEnd, gr = mp(r, hor) - (p + s);
         if (free > 0 && Math.abs(gl - gr) <= SNAP * 2) {
            int np = lEnd + free / 2;
            gapMarks.add(new int[]{hor ? 1 : 0, lEnd, np, crossMid(me, l, hor), np - lEnd});
            gapMarks.add(new int[]{hor ? 1 : 0, np + s, mp(r, hor), crossMid(me, r, hor), mp(r, hor) - np - s});
            return np - p;
         }
      }
      for (int[] a : others) {
         for (int[] b : others) {
            if (a == b || !crossOverlap(a, b, hor)) continue;
            int aEnd = mp(a, hor) + ms(a, hor), g = mp(b, hor) - aEnd;
            if (g <= 0 || g > 120) continue;
            if (l != null && l != a && Math.abs(p - (mp(l, hor) + ms(l, hor)) - g) <= SNAP) {
               int lEnd = mp(l, hor) + ms(l, hor);
               gapMarks.add(new int[]{hor ? 1 : 0, lEnd, lEnd + g, crossMid(me, l, hor), g});
               gapMarks.add(new int[]{hor ? 1 : 0, aEnd, mp(b, hor), crossMid(a, b, hor), g});
               return lEnd + g - p;
            }
            if (r != null && r != b && Math.abs(mp(r, hor) - (p + s) - g) <= SNAP) {
               int np = mp(r, hor) - g - s;
               gapMarks.add(new int[]{hor ? 1 : 0, np + s, mp(r, hor), crossMid(me, r, hor), g});
               gapMarks.add(new int[]{hor ? 1 : 0, aEnd, mp(b, hor), crossMid(a, b, hor), g});
               return np - p;
            }
         }
      }
      return Integer.MIN_VALUE;
   }

   /** Alt-held measurements: distance from an element to its nearest neighbour (or the screen edge) on all 4 sides. */
   public static List<int[]> distanceMarks(Anchor a, class_310 client, TurtModConfig config) {
      List<int[]> out = new java.util.ArrayList<>();
      if (a == null || !isEnabled(a, config)) return out;
      int w = getWidth(a, client, config), h = getHeight(a, client, config);
      if (w <= 0 || h <= 0) return out;
      int[] me = {getX(a, client, config), getY(a, client, config), w, h};
      List<int[]> others = otherRects(a, client, config);
      int sw = client.method_22683().method_4486(), sh = client.method_22683().method_4502();
      for (boolean hor : new boolean[]{true, false}) {
         int screen = hor ? sw : sh;
         int[] l = neighbour(me, others, hor, -1), r = neighbour(me, others, hor, 1);
         int from = l != null ? mp(l, hor) + ms(l, hor) : 0;
         int cross = l != null ? crossMid(me, l, hor) : cp(me, hor) + cs(me, hor) / 2;
         if (mp(me, hor) - from > 0) out.add(new int[]{hor ? 1 : 0, from, mp(me, hor), cross, mp(me, hor) - from});
         int to = r != null ? mp(r, hor) : screen;
         cross = r != null ? crossMid(me, r, hor) : cp(me, hor) + cs(me, hor) / 2;
         int end = mp(me, hor) + ms(me, hor);
         if (to - end > 0) out.add(new int[]{hor ? 1 : 0, end, to, cross, to - end});
      }
      return out;
   }
   public static long snapPulseNs;

   /** The anchor currently being dragged, or null. Lets the editor screen draw guides/chip for it. */
   public static Anchor getDragging() {
      return dragging;
   }

   private HudEditorFeature() {
   }

   public static void render(class_332 context, class_310 client, TurtModConfig config, int mouseX, int mouseY) {
      int sw = context.method_51421();
      int sh = context.method_51443();
      picked.removeIf(a -> !isEnabled(a, config));
      if (selected != null && !isEnabled(selected, config)) {
         selected = picked.isEmpty() ? null : picked.iterator().next();
         dragging = null;
      }

      // Positions are kept on-screen NON-destructively: getX/getY return a clamped DISPLAY position each
      // frame (see clampToScreenX/Y) so every box is drawn/grabbable on-screen after a resize, WITHOUT
      // ever rewriting the saved config. The old clampAllToScreen that overwrote config is gone.

      drawAnchor(context, client, config, HudEditorFeature.Anchor.ARMOR, HudPanelsFeature.armorHiddenNow(client, config) ? "Armor · hidden now (no armor)" : "Armor", config.hud.movableArmorHud);
      drawAnchor(context, client, config, HudEditorFeature.Anchor.POTION, "Potions", config.hud.movablePotionHud);
      drawAnchor(context, client, config, HudEditorFeature.Anchor.OVERLAY, "FPS", config.hud.minimalFpsPingOverlay);
      drawAnchor(context, client, config, HudEditorFeature.Anchor.PING, "Ping", config.hud.pingHudEnabled);
      drawAnchor(context, client, config, HudEditorFeature.Anchor.ITEM_COUNTER, "Item Counter", config.hud.itemCounter);
      drawAnchor(context, client, config, HudEditorFeature.Anchor.POTION_COUNTER, "Potion Counter", config.hud.potionCounter);
      drawAnchor(context, client, config, HudEditorFeature.Anchor.TITLE, "Title", config.visual.titleTweaks);
      drawAnchor(context, client, config, HudEditorFeature.Anchor.ACTION_BAR, "Action Bar", config.visual.titleTweaks);
      drawAnchor(context, client, config, HudEditorFeature.Anchor.POP_LINE, "Target Pops", com.turtmod.combat.TotemPopCounter.lineEnabled(config));
      drawAnchor(context, client, config, HudEditorFeature.Anchor.HUD_HOTBAR, "Hotbar", com.turtmod.hud.HudTweaks.hotbarShown(config));
      drawAnchor(context, client, config, HudEditorFeature.Anchor.BOW_BOOST, "Bow Boost", com.turtmod.hud.BowBoostTrainer.enabled(config));
      drawAnchor(context, client, config, HudEditorFeature.Anchor.ELYTRA, "Elytra Pitch", com.turtmod.hud.ElytraPitchFeature.enabled(config));
      drawAnchor(context, client, config, HudEditorFeature.Anchor.MEDIA_PLAYER, "Media Player", com.turtmod.hud.MediaPlayerHud.enabled(config));
      drawAnchor(context, client, config, HudEditorFeature.Anchor.LYRICS, "Lyrics", com.turtmod.hud.LyricsBar.enabled(config));
      drawAnchor(context, client, config, HudEditorFeature.Anchor.COMBAT_INFO, "Combat Info", com.turtmod.hud.CombatInfo.enabled(config));
      drawAnchor(context, client, config, HudEditorFeature.Anchor.COOLDOWNS, "Cooldowns", com.turtmod.hud.CooldownsHud.enabled(config));
      drawAnchor(context, client, config, HudEditorFeature.Anchor.TOTEM, "Totems Left", TotemHudFeature.isEnabled(config));
      drawAnchor(context, client, config, HudEditorFeature.Anchor.BOSS_BAR, "Boss Bar", config.visual.bossBarTweaks && !config.visual.bossBarHide);
      drawAnchor(context, client, config, HudEditorFeature.Anchor.DEBUG, "Clean F3", config.hud.cleanF3Mode);
      drawAnchor(context, client, config, HudEditorFeature.Anchor.REACH, "Reach", config.hud.reachDisplay);
      drawAnchor(context, client, config, HudEditorFeature.Anchor.SPRINT, "Sprint", config.hud.toggleSprintHud);
      drawAnchor(context, client, config, HudEditorFeature.Anchor.KEYSTROKES, "Keystrokes", config.hud.keystrokesHud);
      drawAnchor(context, client, config, HudEditorFeature.Anchor.INVENTORY, "Inventory", config.hud.inventoryHudEnabled);
      drawAnchor(context, client, config, HudEditorFeature.Anchor.CPS_COUNTER, "CPS Counter", config.hud.cpsCounterHud);
      drawAnchor(context, client, config, HudEditorFeature.Anchor.COORDINATES, "Coordinates", config.hud.coordinatesHud);
      drawAnchor(context, client, config, HudEditorFeature.Anchor.HEALTH, "Health", config.combat.showExactHealthNumber);
      drawAnchor(context, client, config, HudEditorFeature.Anchor.SCOREBOARD, "Scoreboard", !config.visual.hideScoreboard);
      // hints + selection inspector are drawn by HudEditorScreen (menu style)

   }

   /** Non-destructive on-screen clamp for a DISPLAY x. Returns the stored x pulled just inside the current
    *  scaled screen width, WITHOUT writing config. This is how HUDs stay on-screen after a window resize /
    *  GUI-scale change while their saved position is preserved (resize back → they return to where they were). */
   public static int clampToScreenX(class_310 client, int x, int scaledWidth) {
      if (client == null || client.method_22683() == null) {
         return x;
      }
      // method_4486() = SCALED gui width (== GuiGraphics.method_51421). NOTE: method_4489() is the RAW
      // framebuffer width (~2x at GUI scale 2) — using it here made the clamp never engage (HUDs dragged
      // off-screen). See turtmod-mc-sources memory.
      int sw = client.method_22683().method_4486();
      return Math.max(0, Math.min(Math.max(0, sw - scaledWidth), x));
   }

   // ---- Anchored layout --------------------------------------------------------------------------
   // A HUD sitting in the left/top third keeps its distance to the left/top edge, the right/bottom third
   // keeps its distance to the right/bottom edge, and the middle third stays centred. Saved values are in
   // "reference" space (layoutRefWidth/Height), so changing GUI scale or window size no longer scatters HUDs.

   private static int refW(class_310 client, TurtModConfig cfg) {
      int sw = client.method_22683().method_4486();
      if (cfg.hud.layoutRefWidth <= 0) {
         cfg.hud.layoutRefWidth = sw;
         ConfigManager.save(cfg);
      }
      return cfg.hud.layoutRefWidth;
   }

   private static int refH(class_310 client, TurtModConfig cfg) {
      int sh = client.method_22683().method_4502();
      if (cfg.hud.layoutRefHeight <= 0) {
         cfg.hud.layoutRefHeight = sh;
         ConfigManager.save(cfg);
      }
      return cfg.hud.layoutRefHeight;
   }

   /** Shift to apply for an element whose centre is at {@code center} on an axis of size {@code ref}. */
   private static int zoneShift(int center, int ref, int cur) {
      if (center * 3 < ref) {
         return 0;                 // near / start edge
      } else if (center * 3 > ref * 2) {
         return cur - ref;         // far / end edge
      }
      return (cur - ref) / 2;      // centre
   }

   /** Saved -> on-screen when the screen is now {@code cur} long instead of the {@code ref} the layout was saved on.
    *  Works on the element's centre: the first third keeps its distance to the start edge, the last third keeps its
    *  distance to the end edge, and the middle third stretches evenly between them. Continuous and exactly invertible
    *  ({@link #unplace}), so dragging never skips (the old three fixed zones jumped across the 1/3 and 2/3 lines). */
   private static int place(int stored, int size, int ref, int cur) {
      int d = (int) Math.round(stretch(stored + size / 2.0, ref, cur) - size / 2.0);
      if (cur != ref && Math.abs(d - (cur - size)) <= 1) d = cur - size;   // rounding never leaves a 1px gap at the far edge
      if (cur != ref && Math.abs(d) <= 1) d = 0;
      return d;
   }

   private static int unplace(int display, int size, int ref, int cur) {
      return (int) Math.round(unstretch(display + size / 2.0, ref, cur) - size / 2.0);
   }

   private static double stretch(double c, int ref, int cur) {
      double r3 = ref / 3.0, d = cur - ref;
      if (ref <= 0 || cur == ref) return c;
      if (r3 + d <= 0) return c * cur / (double) ref;   // screen less than 2/3 of the old one: just scale
      if (c <= r3) return c;
      if (c >= 2 * r3) return c + d;
      return r3 + (c - r3) * (r3 + d) / r3;
   }

   private static double unstretch(double c, int ref, int cur) {
      double r3 = ref / 3.0, d = cur - ref;
      if (ref <= 0 || cur == ref) return c;
      if (r3 + d <= 0) return c * ref / (double) cur;
      if (c <= r3) return c;
      if (c >= 2 * r3 + d) return c - d;
      return r3 + (c - r3) * r3 / (r3 + d);
   }

   /** Saved x -> on-screen x (anchored + clamped). Use for every direct-stored HUD position. */
   public static int placeX(class_310 client, int storedX, int scaledWidth) {
      TurtModConfig cfg = com.turtmod.TurtModClient.getConfig();
      if (client == null || client.method_22683() == null || cfg == null) {
         return storedX;
      }
      int ref = refW(client, cfg);
      int cur = client.method_22683().method_4486();
      return clampToScreenX(client, place(storedX, scaledWidth, ref, cur), scaledWidth);
   }

   /** Saved y -> on-screen y (anchored + clamped). */
   public static int placeY(class_310 client, int storedY, int scaledHeight) {
      TurtModConfig cfg = com.turtmod.TurtModClient.getConfig();
      if (client == null || client.method_22683() == null || cfg == null) {
         return storedY;
      }
      int ref = refH(client, cfg);
      int cur = client.method_22683().method_4502();
      return clampToScreenY(client, place(storedY, scaledHeight, ref, cur), scaledHeight);
   }

   /** On-screen x (from a drag/nudge) -> value to save. Inverse of {@link #placeX}. */
   static int toStoredX(class_310 client, TurtModConfig cfg, int displayX, int scaledWidth) {
      int ref = refW(client, cfg);
      int cur = client.method_22683().method_4486();
      return unplace(displayX, scaledWidth, ref, cur);
   }

   static int toStoredY(class_310 client, TurtModConfig cfg, int displayY, int scaledHeight) {
      int ref = refH(client, cfg);
      int cur = client.method_22683().method_4502();
      return unplace(displayY, scaledHeight, ref, cur);
   }

   /** Zone decided from the DISPLAY position (relative to the current screen), shift expressed ref->cur. */
   private static int zoneShiftFromDisplay(int center, int ref, int cur) {
      if (center * 3 < cur) {
         return 0;
      } else if (center * 3 > cur * 2) {
         return cur - ref;
      }
      return (cur - ref) / 2;
   }

   /** Non-destructive on-screen clamp for a DISPLAY y (scaled screen height). See {@link #clampToScreenX}. */
   public static int clampToScreenY(class_310 client, int y, int scaledHeight) {
      if (client == null || client.method_22683() == null) {
         return y;
      }
      int sh = client.method_22683().method_4502(); // SCALED gui height (method_4507 is raw window height)
      return Math.max(0, Math.min(Math.max(0, sh - scaledHeight), y));
   }


   public static boolean mouseClicked(double mouseX, double mouseY, int button, class_310 client, TurtModConfig config) {
      // Clicking the [x] button in an element's top-right corner disables that HUD element.
      for(Anchor anchor : HudEditorFeature.Anchor.ALL) {
         if (anchor == selected && picked.size() <= 1 && anchor != Anchor.ZOOM && isEnabled(anchor, config)) {
            int x = getX(anchor, client, config);
            int y = getY(anchor, client, config);
            int w = getWidth(anchor, client, config);
            int bx = x + w - CLOSE_SIZE;
            if (mouseX >= (double)bx && mouseX <= (double)(bx + CLOSE_SIZE) && mouseY >= (double)y && mouseY <= (double)(y + CLOSE_SIZE)) {
               setEnabled(anchor, false, config);
               picked.remove(anchor);
               if (selected == anchor) {
                  selected = picked.isEmpty() ? null : picked.iterator().next();
               }
               dragging = null;
               ConfigManager.save(config);
               return true;
            }
         }
      }

      if (button == 1) {   // right-click an element: reset it (like Lunar)
         for (Anchor anchor : HudEditorFeature.Anchor.ALL) {
            if (!isEnabled(anchor, config)) continue;
            int x = getX(anchor, client, config), y = getY(anchor, client, config);
            int w = getWidth(anchor, client, config), h = getHeight(anchor, client, config);
            if (mouseX >= x && mouseX <= x + w && mouseY >= y && mouseY <= y + h) {
               if (isLocked(anchor, config)) { selectOnly(anchor); return true; }   // locked: no accidental reset
               resetOne(anchor, client, config);
               selectOnly(anchor);
               return true;
            }
         }
         return false;
      }
      if (selected != null && picked.size() <= 1 && isEnabled(selected, config) && !isLocked(selected, config)) {   // grab the resize handle first
         int x = getX(selected, client, config), y = getY(selected, client, config);
         int w = getWidth(selected, client, config), h = getHeight(selected, client, config);
         if (mouseX >= x + w - HANDLE - 2 && mouseX <= x + w + 2 && mouseY >= y + h - HANDLE - 2 && mouseY <= y + h + 2) {
            try {
               resizeStartScale = getElementScalePercent(selected, config);
               beginEdit(config);
               resizing = selected;
               resizeStartW = Math.max(1, w);
               resizeStartMouseX = mouseX;
               return true;
            } catch (RuntimeException ignored) {
               // this element has no size setting
            }
         }
      }

      int mods = com.turtmod.config.TurtKeys.heldMods();
      boolean shift = (mods & com.turtmod.config.TurtKeys.SHIFT) != 0, ctrl = (mods & com.turtmod.config.TurtKeys.CTRL) != 0;
      for(Anchor anchor : HudEditorFeature.Anchor.ALL) {
         if (isEnabled(anchor, config)) {
            int x = getX(anchor, client, config);
            int y = getY(anchor, client, config);
            int w = getWidth(anchor, client, config);
            int h = getHeight(anchor, client, config);
            if (w > 0 && h > 0 && mouseX >= (double)x && mouseX <= (double)(x + w) && mouseY >= (double)y && mouseY <= (double)(y + h)) {
               java.util.List<Anchor> unit = withGroup(anchor, config);   // a group is picked as one
               if (ctrl) {   // Ctrl-click toggles, never drags
                  if (picked.contains(anchor)) {
                     picked.removeAll(unit);
                     if (unit.contains(selected)) selected = picked.isEmpty() ? null : picked.iterator().next();
                  } else {
                     picked.addAll(unit);
                     selected = anchor;
                  }
                  return true;
               }
               if (shift) picked.addAll(unit);                          // Shift-click adds
               else if (!picked.contains(anchor)) { picked.clear(); picked.addAll(unit); }
               selected = anchor;
               if (isLocked(anchor, config)) return true;   // locked: select only (settings / unlock), never drag
               startDrag(anchor, mouseX, mouseY, client, config);
               dragOffsetX = (int)mouseX - x;
               dragOffsetY = (int)mouseY - y;
               return true;
            }
         }
      }

      // empty space: start a marquee (Shift keeps the current selection)
      marqueeAdd = shift || ctrl;
      if (!marqueeAdd) clearSelection();
      marquee = new int[]{(int) mouseX, (int) mouseY, (int) mouseX, (int) mouseY};
      return true;
   }

   /** Records where every moving member starts (the picked set, minus locked ones) for a group drag. */
   private static void startDrag(Anchor grabbed, double mouseX, double mouseY, class_310 client, TurtModConfig config) {
      beginEdit(config);
      dragging = grabbed;
      dragStart.clear();
      int x0 = Integer.MAX_VALUE, y0 = Integer.MAX_VALUE, x1 = Integer.MIN_VALUE, y1 = Integer.MIN_VALUE;
      for (Anchor a : picked) {
         if (isLocked(a, config)) continue;
         int[] r = rectOf(a, client, config);
         if (r == null) continue;
         dragStart.put(a, new int[]{r[0], r[1]});
         x0 = Math.min(x0, r[0]); y0 = Math.min(y0, r[1]);
         x1 = Math.max(x1, r[0] + r[2]); y1 = Math.max(y1, r[1] + r[3]);
      }
      if (dragStart.isEmpty()) { dragging = null; return; }
      dragUnion = new int[]{x0, y0, x1 - x0, y1 - y0};
      dragMouseX = mouseX;
      dragMouseY = mouseY;
   }

   public static boolean isEnabled(Anchor anchor, TurtModConfig config) {
      boolean var10000 = switch (anchor) {
         case ARMOR -> config.hud.movableArmorHud;
         case POTION -> config.hud.movablePotionHud;
         case TOTEM -> TotemHudFeature.isEnabled(config);
         case OVERLAY -> config.hud.minimalFpsPingOverlay;
         case DEBUG -> config.hud.cleanF3Mode;
         case REACH -> config.hud.reachDisplay;
         case SPRINT -> config.hud.toggleSprintHud;
         case KEYSTROKES -> config.hud.keystrokesHud;
         case CPS_COUNTER -> config.hud.cpsCounterHud;
         case ZOOM -> config.visual.zoomEnabled;
         case INVENTORY -> config.hud.inventoryHudEnabled;
         case COORDINATES -> config.hud.coordinatesHud;
         case HEALTH -> config.combat.showExactHealthNumber;
         case SCOREBOARD -> !config.visual.hideScoreboard;
         case ITEM_COUNTER -> config.hud.itemCounter;
         case POTION_COUNTER -> config.hud.potionCounter;
         case PING -> config.hud.pingHudEnabled;
         case BOSS_BAR -> config.visual.bossBarTweaks && !config.visual.bossBarHide;
         case TITLE -> config.visual.titleTweaks && !(config.visual.titleHide && config.visual.subtitleHide);
         case ACTION_BAR -> config.visual.titleTweaks && !config.visual.actionBarHide;
         case POP_LINE -> com.turtmod.combat.TotemPopCounter.lineEnabled(config);
         case HUD_HOTBAR -> com.turtmod.hud.HudTweaks.hotbarShown(config);
         case BOW_BOOST -> com.turtmod.hud.BowBoostTrainer.enabled(config);
         case ELYTRA -> com.turtmod.hud.ElytraPitchFeature.enabled(config);
         case MEDIA_PLAYER -> com.turtmod.hud.MediaPlayerHud.enabled(config);
         case LYRICS -> com.turtmod.hud.LyricsBar.enabled(config);
         case COMBAT_INFO -> com.turtmod.hud.CombatInfo.enabled(config);
         case COOLDOWNS -> com.turtmod.hud.CooldownsHud.enabled(config);
      };

      return var10000;
   }

   /** Toggle the config flag that backs an editor anchor (used by the in-editor [x] disable button). */
   static void setEnabled(Anchor anchor, boolean enabled, TurtModConfig config) {
      switch (anchor) {
         case ARMOR-> config.hud.movableArmorHud = enabled;
         case POTION-> config.hud.movablePotionHud = enabled;
         case TOTEM-> config.combat.totemCounterHud = enabled;
         case OVERLAY-> config.hud.minimalFpsPingOverlay = enabled;
         case DEBUG-> config.hud.cleanF3Mode = enabled;
         case REACH-> config.hud.reachDisplay = enabled;
         case SPRINT-> config.hud.toggleSprintHud = enabled;
         case KEYSTROKES-> config.hud.keystrokesHud = enabled;
         case CPS_COUNTER-> config.hud.cpsCounterHud = enabled;
         case ZOOM-> config.visual.zoomEnabled = enabled;
         case INVENTORY-> config.hud.inventoryHudEnabled = enabled;
         case COORDINATES-> config.hud.coordinatesHud = enabled;
         case HEALTH-> config.combat.showExactHealthNumber = enabled;
         case SCOREBOARD-> config.visual.hideScoreboard = !enabled;
         case ITEM_COUNTER-> config.hud.itemCounter = enabled;
         case POTION_COUNTER -> config.hud.potionCounter = enabled;
         case PING-> config.hud.pingHudEnabled = enabled;
         // hiding one bar never switches off the others (each has its own hide switch)
         case BOSS_BAR-> { if (enabled) config.visual.bossBarTweaks = true; config.visual.bossBarHide = !enabled; }
         case TITLE-> { if (enabled) config.visual.titleTweaks = true; config.visual.titleHide = !enabled; config.visual.subtitleHide = !enabled; }
         case ACTION_BAR-> { if (enabled) config.visual.titleTweaks = true; config.visual.actionBarHide = !enabled; }
         case POP_LINE-> config.combat.totemPopTargetLine = enabled;
         case HUD_HOTBAR-> config.hud.hudTweaks = enabled;
         case BOW_BOOST-> config.hud.bowBoostTrainer = enabled;
         case ELYTRA-> config.visual.elytraPitchHud = enabled;
         case MEDIA_PLAYER-> config.hud.mediaPlayer = enabled;
         case LYRICS-> config.hud.mediaLyrics = enabled;
         case COMBAT_INFO-> config.hud.combatInfo = enabled;
         case COOLDOWNS-> config.hud.cooldownsHud = enabled;
      }
   }

   public static boolean isSelected(Anchor anchor) { return anchor == selected || picked.contains(anchor); }

   /** A drag/resize changed values since the last save. */
   private static boolean gestureDirty;

   public static void mouseReleased(double mouseX, double mouseY, int button) {
      if (gestureDirty) {
         gestureDirty = false;
         ConfigManager.save(com.turtmod.TurtModClient.getConfig());
      }
      if (marquee != null) finishMarquee();
      dragStart.clear();
      dragUnion = null;
      dragging = null;
      resizing = null;
      dragOffsetX = 0;
      dragOffsetY = 0;
      snappedX = false;
      snappedY = false;
   }

   public static void mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY, class_310 client, TurtModConfig config) {
      if (resizing != null) {
         float k = (float) (resizeStartW + (mouseX - resizeStartMouseX)) / resizeStartW;
         int next = Math.round(resizeStartScale * k / 5f) * 5;   // 5% steps
         setElementScalePercent(resizing, config, Math.max(50, Math.min(300, next)));
         ConfigManager.changed();   // written once on release
         gestureDirty = true;
         return;
      }
      if (marquee != null) {
         marquee[2] = (int) mouseX;
         marquee[3] = (int) mouseY;
         return;
      }
      if (dragging != null && dragUnion != null) {
         int sw = client.method_22683().method_4486(); // SCALED gui width (NOT method_4489 = raw framebuffer)
         int sh = client.method_22683().method_4502(); // SCALED gui height
         int w = dragUnion[2], h = dragUnion[3];
         // The whole picked set moves as one box: follow the mouse 1:1, clamp the box fully on-screen.
         int newX = dragUnion[0] + (int) Math.round(mouseX - dragMouseX);
         int newY = dragUnion[1] + (int) Math.round(mouseY - dragMouseY);
         newX = Math.max(0, Math.min(Math.max(0, sw - w), newX));
         newY = Math.max(0, Math.min(Math.max(0, sh - h), newY));
         guideX = -1;
         guideY = -1;
         gapMarks.clear();
         boolean free = (com.turtmod.config.TurtKeys.heldMods() & com.turtmod.config.TurtKeys.ALT) != 0;   // Alt+drag = no snapping
         if (!free) {
            SNAP = snapDist(client);
            // candidate lines: screen edges, 4 px insets and centre; other HUDs' low / mid / high edges; vanilla ghosts
            int[] xs = new int[8 + 3 * (Anchor.ALL.length + 8)], ys = new int[xs.length];
            int nx = 0, ny = 0;
            for (int v : new int[]{0, 4, sw / 2, sw - 4, sw}) xs[nx++] = v;
            for (int v : new int[]{0, 4, sh / 2, sh - 4, sh}) ys[ny++] = v;
            List<int[]> others = new java.util.ArrayList<>();
            for (Anchor o : Anchor.ALL) {
               if (dragStart.containsKey(o)) continue;
               int[] r = rectOf(o, client, config);
               if (r != null) others.add(r);
            }
            for (Object[] gh : vanillaGhosts(client, config)) others.add((int[]) gh[0]);
            for (int[] r : others) {
               if (nx + 3 > xs.length || ny + 3 > ys.length) break;
               xs[nx++] = r[0]; xs[nx++] = r[0] + r[2] / 2; xs[nx++] = r[0] + r[2];
               ys[ny++] = r[1]; ys[ny++] = r[1] + r[3] / 2; ys[ny++] = r[1] + r[3];
            }
            int[] sx = alignSnap(newX, w, xs, nx, SNAP), sy = alignSnap(newY, h, ys, ny, SNAP);
            if (sx != null) { newX += sx[0]; guideX = Math.min(sw - 1, sx[1]); }
            if (sy != null) { newY += sy[0]; guideY = Math.min(sh - 1, sy[1]); }
            // equal spacing (reproduce a neighbour gap / centre between two) only where no alignment won
            if (sx == null) {
               int d = spacingSnap(new int[]{newX, newY, w, h}, others, true);
               if (d != Integer.MIN_VALUE) { newX += d; sx = new int[0]; }
            }
            if (sy == null) {
               int d = spacingSnap(new int[]{newX, newY, w, h}, others, false);
               if (d != Integer.MIN_VALUE) { newY += d; sy = new int[0]; }
            }
            // grid is only a fallback (toggle with G)
            if (config.hud.snapToGrid && config.hud.gridSize > 1) {
               int gs = config.hud.gridSize;
               if (sx == null) newX = Math.round(newX / (float) gs) * gs;
               if (sy == null) newY = Math.round(newY / (float) gs) * gs;
            }
            newX = Math.max(0, Math.min(Math.max(0, sw - w), newX));
            newY = Math.max(0, Math.min(Math.max(0, sh - h), newY));
         }
         int dx = newX - dragUnion[0], dy = newY - dragUnion[1];
         for (java.util.Map.Entry<Anchor, int[]> e : dragStart.entrySet()) {
            moveAnchor(e.getKey(), e.getValue()[0] + dx, e.getValue()[1] + dy, client, config);
         }
         ConfigManager.changed();   // written once on release
         gestureDirty = true;
      }

   }

   /** Selects every enabled, unlocked element touching the marquee rectangle. */
   private static void finishMarquee() {
      int[] m = marquee;
      marquee = null;
      class_310 client = class_310.method_1551();
      TurtModConfig config = com.turtmod.TurtModClient.getConfig();
      int x0 = Math.min(m[0], m[2]), x1 = Math.max(m[0], m[2]), y0 = Math.min(m[1], m[3]), y1 = Math.max(m[1], m[3]);
      if (x1 - x0 < 3 && y1 - y0 < 3) return;   // a plain click on empty space
      if (!marqueeAdd) picked.clear();
      for (Anchor a : Anchor.ALL) {
         if (isLocked(a, config)) continue;
         int[] r = rectOf(a, client, config);
         if (r == null || r[0] > x1 || r[0] + r[2] < x0 || r[1] > y1 || r[1] + r[3] < y0) continue;
         picked.addAll(withGroup(a, config));
      }
      selected = picked.isEmpty() ? null : picked.iterator().next();
   }

   private static void moveAnchor(Anchor anchor, int x, int y, class_310 client, TurtModConfig config) {
      if (isDirectStore(anchor)) {
         x = toStoredX(client, config, x, getWidth(anchor, client, config));
         y = toStoredY(client, config, y, getHeight(anchor, client, config));
      }
      switch (anchor) {
         case ARMOR:
            config.hud.armorHudX = x;
            config.hud.armorHudY = y;
            break;
         case POTION:
            HudPanelsFeature.potionApplyMove(client, config, x, y);
            break;
         case TOTEM:   // -1 = default spot above the hotbar until moved
            config.hud.totemHudX = toStoredX(client, config, x, getWidth(anchor, client, config));
            config.hud.totemHudY = toStoredY(client, config, y, getHeight(anchor, client, config));
            break;
         case OVERLAY:
            config.hud.minimalOverlayX = x;
            config.hud.minimalOverlayY = y;
            break;
         case DEBUG:
            config.hud.cleanF3X = x;
            config.hud.cleanF3Y = y;
            break;
         case REACH:
            config.hud.reachHudX = x;
            config.hud.reachHudY = y;
            break;
         case SPRINT:
            config.hud.toggleSprintHudX = x;
            config.hud.toggleSprintHudY = y;
            break;
         case KEYSTROKES:
            config.hud.keystrokesHudX = x;
            config.hud.keystrokesHudY = y;
            break;
         case CPS_COUNTER:
            config.hud.cpsCounterX = x;
            config.hud.cpsCounterY = y;
            break;
         case ZOOM:
         default:
            break;
         case INVENTORY:
            config.hud.inventoryHudX = x;
            config.hud.inventoryHudY = y;
            break;
         case COORDINATES:
            config.hud.coordinatesHudX = x;
            config.hud.coordinatesHudY = y;
            break;
         case HEALTH:
            HealthNumberFeature.setPosition(client, config, x, y);
            break;
         case SCOREBOARD:
            HudPanelsFeature.scoreboardApplyMove(client, config, x, y);
            break;
         case POTION_COUNTER:   // -1 = top-left corner until moved
            config.hud.potionCounterX = toStoredX(client, config, x, getWidth(anchor, client, config));
            config.hud.potionCounterY = toStoredY(client, config, y, getHeight(anchor, client, config));
            break;
         case ITEM_COUNTER:   // stored like the others; -1 = "beside the hotbar" until moved
            config.hud.itemCounterX = toStoredX(client, config, x, getWidth(anchor, client, config));
            config.hud.itemCounterY = toStoredY(client, config, y, getHeight(anchor, client, config));
            break;
         case PING:
            config.hud.pingHudX = x;
            config.hud.pingHudY = y;
            break;
         case BOSS_BAR:   // -1 = vanilla spot (top centre) until moved
            config.visual.bossBarX = toStoredX(client, config, x, getWidth(anchor, client, config));
            config.visual.bossBarY = toStoredY(client, config, y, getHeight(anchor, client, config));
            break;
         case TITLE:
            config.visual.titleX = toStoredX(client, config, x, getWidth(anchor, client, config));
            config.visual.titleY = toStoredY(client, config, y, getHeight(anchor, client, config));
            break;
         case ACTION_BAR:
            config.visual.actionBarX = toStoredX(client, config, x, getWidth(anchor, client, config));
            config.visual.actionBarY = toStoredY(client, config, y, getHeight(anchor, client, config));
            break;
         case POP_LINE:
            config.hud.totemPopLineX = toStoredX(client, config, x, getWidth(anchor, client, config));
            config.hud.totemPopLineY = toStoredY(client, config, y, getHeight(anchor, client, config));
            break;
         case HUD_HOTBAR:
            com.turtmod.hud.HudTweaks.moveHotbar(client, config, x, y);
            break;
         case BOW_BOOST:
            config.hud.bowBoostHudX = toStoredX(client, config, x, getWidth(anchor, client, config));
            config.hud.bowBoostHudY = toStoredY(client, config, y, getHeight(anchor, client, config));
            break;
         case ELYTRA:
            config.visual.elytraHudX = toStoredX(client, config, x, getWidth(anchor, client, config));
            config.visual.elytraHudY = toStoredY(client, config, y, getHeight(anchor, client, config));
            break;
         case MEDIA_PLAYER:
            config.hud.mediaHudX = toStoredX(client, config, x, getWidth(anchor, client, config));
            config.hud.mediaHudY = toStoredY(client, config, y, getHeight(anchor, client, config));
            break;
         case LYRICS:
            config.hud.lyricsHudX = toStoredX(client, config, x, getWidth(anchor, client, config));
            config.hud.lyricsHudY = toStoredY(client, config, y, getHeight(anchor, client, config));
            break;
         case COMBAT_INFO:
            config.hud.combatInfoX = toStoredX(client, config, x, getWidth(anchor, client, config));
            config.hud.combatInfoY = toStoredY(client, config, y, getHeight(anchor, client, config));
            break;
         case COOLDOWNS:
            config.hud.cooldownsX = toStoredX(client, config, x, getWidth(anchor, client, config));
            config.hud.cooldownsY = toStoredY(client, config, y, getHeight(anchor, client, config));
            break;
      }

   }

   private static void drawAnchor(class_332 context, class_310 client, TurtModConfig config, Anchor anchor, String name, boolean enabled) {
      if (!enabled) {
         return;
      }
      int x = getX(anchor, client, config);
      int y = getY(anchor, client, config);
      int w = getWidth(anchor, client, config);
      int h = getHeight(anchor, client, config);
      if (w <= 0 || h <= 0) {
         return;
      }
      boolean sel = isSelected(anchor);
      boolean single = anchor == selected && picked.size() <= 1;   // handle + [x] only for a single selection
      int accent = 0xE6FFFFFF;   // soft white: no colour over your HUD

      // Only tint the footprint when active — idle elements get no fill so the real HUD shows through.
      // no fill while dragging: only the thin corner marks, so the HUD itself stays clean
      if (sel) {
         // small white resize handle (bottom-right), like Lunar's editor; locked elements have none
         if (single && !isLocked(anchor, config)) {
            context.method_25294(x + w - HANDLE, y + h - HANDLE, x + w, y + h, 0xCC000000);
            context.method_25294(x + w - HANDLE + 1, y + h - HANDLE + 1, x + w - 1, y + h - 1, 0xF2FFFFFF);
         }
         int cs = 4;
         context.method_25294(x, y, x + cs, y + 1, accent);
         context.method_25294(x, y, x + 1, y + cs, accent);
         context.method_25294(x + w - cs, y, x + w, y + 1, accent);
         context.method_25294(x + w - 1, y, x + w, y + cs, accent);
         context.method_25294(x, y + h - 1, x + cs, y + h, accent);
         context.method_25294(x, y + h - cs, x + 1, y + h, accent);
         context.method_25294(x + w - cs, y + h - 1, x + w, y + h, accent);
         context.method_25294(x + w - 1, y + h - cs, x + w, y + h, accent);
      }

      // [x] disable button in the top-right corner, only on the selected element (clean idle look, like Lunar).
      if (!single) return;
      int red = 0xFFE06A6A;
      int bx = x + w - CLOSE_SIZE;
      context.method_25294(bx, y, bx + CLOSE_SIZE, y + CLOSE_SIZE, -1308622848);
      context.method_73198(bx, y, CLOSE_SIZE, CLOSE_SIZE, red);
      // Draw the "x" as pixels crossing at the exact centre — no font baseline/centring quirks.
      int mcx = bx + CLOSE_SIZE / 2, mcy = y + CLOSE_SIZE / 2;
      for (int i = -2; i <= 2; i++) {
         context.method_25294(mcx + i, mcy + i, mcx + i + 1, mcy + i + 1, red);
         context.method_25294(mcx + i, mcy - i, mcx + i + 1, mcy - i + 1, red);
      }
   }

   public static int getX(Anchor anchor, class_310 client, TurtModConfig config) {
      int var10000 = switch (anchor) {
         case ARMOR -> config.hud.armorHudX;
         case POTION -> HudPanelsFeature.potionEditorX(client, config);
         case TOTEM -> TotemHudFeature.displayX(client, config);
         case OVERLAY -> config.hud.minimalOverlayX;
         case DEBUG -> config.hud.cleanF3X;
         case REACH -> config.hud.reachHudX;
         case SPRINT -> config.hud.toggleSprintHudX;
         case KEYSTROKES -> config.hud.keystrokesHudX;
         case CPS_COUNTER -> config.hud.cpsCounterX;
         case ZOOM -> 0;
         case INVENTORY -> config.hud.inventoryHudX;
         case COORDINATES -> config.hud.coordinatesHudX;
         case HEALTH -> HealthNumberFeature.getX(client, config);
         case SCOREBOARD -> HudPanelsFeature.scoreboardEditorX(client, config);
         case ITEM_COUNTER -> ItemCounterFeature.displayX(client, config);
         case POTION_COUNTER -> PotionCounterFeature.displayX(client, config);
         case PING -> config.hud.pingHudX;
         case BOSS_BAR -> com.turtmod.visual.BossBarTweaks.displayX(client, config);
         case TITLE -> com.turtmod.visual.TitleTweaks.titleX(client, config);
         case ACTION_BAR -> com.turtmod.visual.TitleTweaks.barX(client, config);
         case POP_LINE -> com.turtmod.combat.TotemPopCounter.lineX(client, config);
         case HUD_HOTBAR -> Math.round(com.turtmod.hud.HudTweaks.hotbarRect(client, config)[0]);
         case BOW_BOOST -> com.turtmod.hud.BowBoostTrainer.x(client, config);
         case ELYTRA -> com.turtmod.hud.ElytraPitchFeature.x(client, config);
         case MEDIA_PLAYER -> com.turtmod.hud.MediaPlayerHud.x(client, config);
         case LYRICS -> com.turtmod.hud.LyricsBar.x(client, config);
         case COMBAT_INFO -> com.turtmod.hud.CombatInfo.x(client, config);
         case COOLDOWNS -> com.turtmod.hud.CooldownsHud.x(client, config);
      };

      // Direct-store anchors return the raw saved X — clamp the DISPLAY value on-screen (non-destructive).
      // POTION/SCOREBOARD already return clamped values from their own getters; HEALTH is intentionally
      // left in its own (raw) space; TOTEM/ZOOM/POTS have no footprint.
      if (isDirectStore(anchor)) {
         return placeX(client, var10000, getWidth(anchor, client, config));
      }
      return var10000;
   }

   /** Anchors whose X/Y are stored as a plain top-left (so their DISPLAY position must be clamped here).
    *  Excludes POTION/SCOREBOARD (self-clamping getters), HEALTH (own space), and TOTEM/ZOOM/POTS (no size). */
   private static boolean isDirectStore(Anchor anchor) {
      return switch (anchor) {
         case ARMOR, OVERLAY, DEBUG, REACH, SPRINT, KEYSTROKES, CPS_COUNTER, INVENTORY, COORDINATES, PING-> true;
         default -> false;
      };
   }

   public static int getY(Anchor anchor, class_310 client, TurtModConfig config) {
      int var10000 = switch (anchor) {
         case ARMOR -> config.hud.armorHudY;
         case POTION -> HudPanelsFeature.potionEditorY(client, config);
         case TOTEM -> TotemHudFeature.displayY(client, config);
         case OVERLAY -> config.hud.minimalOverlayY;
         case DEBUG -> config.hud.cleanF3Y;
         case REACH -> config.hud.reachHudY;
         case SPRINT -> config.hud.toggleSprintHudY;
         case KEYSTROKES -> config.hud.keystrokesHudY;
         case CPS_COUNTER -> config.hud.cpsCounterY;
         case ZOOM -> 0;
         case INVENTORY -> config.hud.inventoryHudY;
         case COORDINATES -> config.hud.coordinatesHudY;
         case HEALTH -> HealthNumberFeature.getY(client, config);
         case SCOREBOARD -> HudPanelsFeature.scoreboardEditorY(client, config);
         case ITEM_COUNTER -> ItemCounterFeature.displayY(client, config);
         case POTION_COUNTER -> PotionCounterFeature.displayY(client, config);
         case PING -> config.hud.pingHudY;
         case BOSS_BAR -> com.turtmod.visual.BossBarTweaks.displayY(client, config);
         case TITLE -> com.turtmod.visual.TitleTweaks.titleY(client, config);
         case ACTION_BAR -> com.turtmod.visual.TitleTweaks.barY(client, config);
         case POP_LINE -> com.turtmod.combat.TotemPopCounter.lineY(client, config);
         case HUD_HOTBAR -> Math.round(com.turtmod.hud.HudTweaks.hotbarRect(client, config)[1]);
         case BOW_BOOST -> com.turtmod.hud.BowBoostTrainer.y(client, config);
         case ELYTRA -> com.turtmod.hud.ElytraPitchFeature.y(client, config);
         case MEDIA_PLAYER -> com.turtmod.hud.MediaPlayerHud.y(client, config);
         case LYRICS -> com.turtmod.hud.LyricsBar.y(client, config);
         case COMBAT_INFO -> com.turtmod.hud.CombatInfo.y(client, config);
         case COOLDOWNS -> com.turtmod.hud.CooldownsHud.y(client, config);
      };

      // See getX: clamp the DISPLAY Y of direct-store anchors on-screen without touching the saved value.
      if (isDirectStore(anchor)) {
         return placeY(client, var10000, getHeight(anchor, client, config));
      }
      return var10000;
   }

   public static int getWidth(Anchor anchor, class_310 client, TurtModConfig config) {
      int var10000 = switch (anchor) {
         case ARMOR -> HudPanelsFeature.getArmorHudScaledWidth(config);
         case POTION -> HudPanelsFeature.potionEditorWidth(config);
         case TOTEM -> TotemHudFeature.scaledSize(config);
         case OVERLAY -> FpsPingOverlayFeature.getScaledWidth(config);
         case DEBUG -> Math.round(Math.max(80, CleanF3Feature.boxWidth(client, CleanF3Feature.buildLines(client, config))) * CustomThemeRenderer.getHudScale(config, config.hud.cleanF3ScalePercent));
         case REACH -> ReachDisplayFeature.getScaledWidth(config);
         case SPRINT -> ToggleSprintFeature.getScaledWidth(config);
         case KEYSTROKES -> KeystrokesFeature.getScaledWidth(config);
         case CPS_COUNTER -> CpsCounterFeature.getScaledWidth(config);
         case ZOOM -> 0;
         case INVENTORY -> InventoryHudFeature.getScaledWidth(config);
         case COORDINATES -> CoordinatesHudFeature.getScaledWidth(config);
         case HEALTH -> HealthNumberFeature.getScaledWidth(config);
         case SCOREBOARD -> HudPanelsFeature.scoreboardEditorWidth(config);
         case ITEM_COUNTER -> ItemCounterFeature.getScaledWidth(client, config);
         case POTION_COUNTER -> PotionCounterFeature.getScaledWidth(client, config);
         case PING -> FpsPingOverlayFeature.getPingScaledWidth(config);
         case BOSS_BAR -> com.turtmod.visual.BossBarTweaks.scaledWidth(config);
         case TITLE -> com.turtmod.visual.TitleTweaks.titleW(config);
         case ACTION_BAR -> com.turtmod.visual.TitleTweaks.barW(config);
         case POP_LINE -> com.turtmod.combat.TotemPopCounter.lineWidth(config);
         case HUD_HOTBAR -> Math.round(com.turtmod.hud.HudTweaks.hotbarRect(class_310.method_1551(), config)[2]);
         case BOW_BOOST -> com.turtmod.hud.BowBoostTrainer.getScaledWidth(config);
         case ELYTRA -> com.turtmod.hud.ElytraPitchFeature.getScaledWidth(config);
         case MEDIA_PLAYER -> com.turtmod.hud.MediaPlayerHud.getScaledWidth(config);
         case LYRICS -> com.turtmod.hud.LyricsBar.getScaledWidth(config);
         case COMBAT_INFO -> com.turtmod.hud.CombatInfo.getScaledWidth(config);
         case COOLDOWNS -> com.turtmod.hud.CooldownsHud.getScaledWidth(config);
      };

      return steady(anchor, 0, var10000, config);
   }

   // ── Steady sizes while the editor is open ──────────────────────────────────────────────────────
   // Live HUDs change size with their data (FPS digits, potion count, coords). While you align things that makes
   // boxes and snap lines jitter, so in the editor each box keeps the largest size seen at its current scale.
   private static boolean editorOpen;
   private static final int[][] steadySize = new int[Anchor.ALL.length][3];   // {w, h, scale%}

   /** Called by the editor screen on open / close. Opening starts from fresh sizes. */
   public static void setEditorOpen(boolean open) {
      editorOpen = open;
      for (int[] s : steadySize) { s[0] = 0; s[1] = 0; s[2] = -1; }
      dragging = null;
      resizing = null;
      marquee = null;
      dragStart.clear();
      dragUnion = null;
   }

   private static int steady(Anchor a, int axis, int live, TurtModConfig config) {
      if (!editorOpen || live <= 0) return live;
      int pct;
      try {
         pct = getElementScalePercent(a, config);
      } catch (RuntimeException e) {
         return live;
      }
      int[] s = steadySize[a.ordinal()];
      if (s[2] != pct) { s[0] = 0; s[1] = 0; s[2] = pct; }   // resized: measure again
      if (live > s[axis]) s[axis] = live;
      return s[axis];
   }

   public static int getHeight(Anchor anchor, class_310 client, TurtModConfig config) {
      int var10000 = switch (anchor) {
         case ARMOR -> HudPanelsFeature.getArmorHudScaledHeight(config);
         case POTION -> HudPanelsFeature.potionEditorHeight(config);
         case TOTEM -> TotemHudFeature.scaledSize(config);
         case OVERLAY -> FpsPingOverlayFeature.getScaledHeight(config);
         case DEBUG -> Math.round(Math.max(20, CleanF3Feature.boxHeight(CleanF3Feature.buildLines(client, config))) * CustomThemeRenderer.getHudScale(config, config.hud.cleanF3ScalePercent));
         case REACH -> ReachDisplayFeature.getScaledHeight(config);
         case SPRINT -> ToggleSprintFeature.getScaledHeight(config);
         case KEYSTROKES -> KeystrokesFeature.getScaledHeight(config);
         case CPS_COUNTER -> CpsCounterFeature.getScaledHeight(config);
         case ZOOM -> 0;
         case INVENTORY -> InventoryHudFeature.getScaledHeight(config);
         case COORDINATES -> CoordinatesHudFeature.getScaledHeight(config);
         case HEALTH -> HealthNumberFeature.getScaledHeight(config);
         case SCOREBOARD -> HudPanelsFeature.scoreboardEditorHeight(config);
         case ITEM_COUNTER -> ItemCounterFeature.getScaledHeight(client, config);
         case POTION_COUNTER -> PotionCounterFeature.getScaledHeight(client, config);
         case PING -> FpsPingOverlayFeature.getPingScaledHeight(config);
         case BOSS_BAR -> com.turtmod.visual.BossBarTweaks.scaledHeight(client, config);
         case TITLE -> com.turtmod.visual.TitleTweaks.titleH(config);
         case ACTION_BAR -> com.turtmod.visual.TitleTweaks.barH(config);
         case POP_LINE -> com.turtmod.combat.TotemPopCounter.lineHeight(config);
         case HUD_HOTBAR -> Math.round(com.turtmod.hud.HudTweaks.hotbarRect(class_310.method_1551(), config)[3]);
         case BOW_BOOST -> com.turtmod.hud.BowBoostTrainer.getScaledHeight(config);
         case ELYTRA -> com.turtmod.hud.ElytraPitchFeature.getScaledHeight(config);
         case MEDIA_PLAYER -> com.turtmod.hud.MediaPlayerHud.getScaledHeight(config);
         case LYRICS -> com.turtmod.hud.LyricsBar.getScaledHeight(config);
         case COMBAT_INFO -> com.turtmod.hud.CombatInfo.getScaledHeight(config);
         case COOLDOWNS -> com.turtmod.hud.CooldownsHud.getScaledHeight(config);
      };

      return steady(anchor, 1, var10000, config);
   }

   public static boolean keyPressed(class_11908 input, TurtModConfig config) {
      boolean ctrl = (input.comp_4797() & 2) == 2, shift = (input.comp_4797() & 1) == 1;
      if (ctrl && input.comp_4795() == 90) return shift ? redo(config) : undo(config);   // Ctrl+Z / Ctrl+Shift+Z
      if (ctrl && input.comp_4795() == 89) return redo(config);                           // Ctrl+Y
      if (ctrl && input.comp_4795() == 71) return shift ? ungroupPicked(config) : groupPicked(config);   // Ctrl+G / Ctrl+Shift+G
      if (ctrl && input.comp_4795() == 65) {                                              // Ctrl+A: select all
         class_310 client = class_310.method_1551();
         picked.clear();
         for (Anchor a : Anchor.ALL) if (!isLocked(a, config) && rectOf(a, client, config) != null) picked.add(a);
         selected = picked.isEmpty() ? null : picked.iterator().next();
         return true;
      }
      if (!ctrl && input.comp_4795() == 71) {                                             // G: grid fallback on/off
         config.hud.snapToGrid = !config.hud.snapToGrid;
         ConfigManager.save(config);
         return true;
      }
      if (!ctrl && input.comp_4795() == 72 && !picked.isEmpty()) { hidePicked(config); return true; }   // H: hide
      if (selected != null && !ctrl && input.comp_4795() == 76) { toggleLock(selected, config); return true; }   // L
      if (selected != null && isLocked(selected, config)) return false;   // locked: no nudge / resize keys
      if (selected != null && !ctrl) {
         int k = input.comp_4795();
         if (k == 45 || k == 333 || k == 61 || k == 334 || k == 82 || (k >= 262 && k <= 265)) beginEdit(config);
      }
      if (selected == null) {
         return false;
      } else {
         int moveAmount = (input.comp_4797() & 1) == 1 ? 10 : 1;
         switch (input.comp_4795()) {
            case 45:
            case 333:
               scaleSelected(config, -5);
               break;
            case 61:
            case 334:
               scaleSelected(config, 5);
               break;
            case 82:
               resetSelectedScale(config);
               break;
            case 262:
               nudgeSelected(moveAmount, 0, config);
               break;
            case 263:
               nudgeSelected(-moveAmount, 0, config);
               break;
            case 264:
               nudgeSelected(0, moveAmount, config);
               break;
            case 265:
               nudgeSelected(0, -moveAmount, config);
               break;
            default:
               return false;
         }

         ConfigManager.save(config);
         return true;
      }
   }

   /** Arrow-key nudge that stays on-screen (clamped to scaled bounds, same as mouse drag). */
   private static void nudgeSelected(int dx, int dy, TurtModConfig config) {
      class_310 client = class_310.method_1551();
      // every picked, unlocked element moves by the same step; the step is clamped so the whole set stays on-screen
      java.util.Map<Anchor, int[]> rects = new java.util.LinkedHashMap<>();
      int x0 = Integer.MAX_VALUE, y0 = Integer.MAX_VALUE, x1 = Integer.MIN_VALUE, y1 = Integer.MIN_VALUE;
      for (Anchor a : picked.isEmpty() ? java.util.List.of(selected) : picked) {
         if (isLocked(a, config)) continue;
         int[] r = rectOf(a, client, config);
         if (r == null) continue;
         rects.put(a, r);
         x0 = Math.min(x0, r[0]); y0 = Math.min(y0, r[1]); x1 = Math.max(x1, r[0] + r[2]); y1 = Math.max(y1, r[1] + r[3]);
      }
      if (rects.isEmpty()) return;
      int sw = client.method_22683().method_4486(), sh = client.method_22683().method_4502();
      dx = Math.max(-x0, Math.min(Math.max(0, sw - x1), dx));
      dy = Math.max(-y0, Math.min(Math.max(0, sh - y1), dy));
      for (java.util.Map.Entry<Anchor, int[]> e : rects.entrySet()) {
         moveAnchor(e.getKey(), e.getValue()[0] + dx, e.getValue()[1] + dy, client, config);
      }
   }

   public static boolean mouseScrolled(double mouseX, double mouseY, double amount, TurtModConfig config) {
      if (isLocked(selected, config)) return false;
      if (selected != null && System.currentTimeMillis() - lastScrollEdit > 600) beginEdit(config);
      lastScrollEdit = System.currentTimeMillis();
      if (selected != null && amount != (double)0.0F) {
         scaleSelected(config, amount > (double)0.0F ? 5 : -5);
         ConfigManager.save(config);
         return true;
      } else {
         return false;
      }
   }

   public static Anchor getSelected() { return selected; }

   public static int selectedScalePercent(TurtModConfig config) { return selected == null ? 100 : getElementScalePercent(selected, config); }

   public static void scaleSelectedBy(TurtModConfig config, int amount) {
      if (selected != null) { scaleSelected(config, amount); ConfigManager.save(config); }
   }

   private static void scaleSelected(TurtModConfig config, int amount) {
      setElementScalePercent(selected, config, getElementScalePercent(selected, config) + amount);
   }

   private static int getElementScalePercent(Anchor anchor, TurtModConfig config) {
      int var10000 = switch (anchor) {
         case ARMOR -> config.hud.armorHudScalePercent;
         case POTION -> config.hud.potionHudScalePercent;
         case TOTEM -> config.hud.totemHudScalePercent;
         case OVERLAY -> config.hud.overlayScalePercent;
         case DEBUG -> config.hud.cleanF3ScalePercent;
         case REACH -> config.hud.reachHudScalePercent;
         case SPRINT -> config.hud.toggleSprintHudScalePercent;
         case KEYSTROKES -> config.hud.keystrokesHudScalePercent;
         case CPS_COUNTER -> config.hud.cpsCounterScalePercent;
         case ZOOM -> Math.round((float)(config.visual.zoomLevel * 10));
         case INVENTORY -> config.hud.inventoryHudScalePercent;
         case COORDINATES -> config.hud.coordinatesHudScalePercent;
         case HEALTH -> config.combat.healthScalePercent;
         case SCOREBOARD -> config.visual.scoreboardScalePercent <= 0 ? 100 : config.visual.scoreboardScalePercent;
         case ITEM_COUNTER -> config.hud.itemCounterScalePercent;
         case POTION_COUNTER -> config.hud.potionCounterScalePercent;
         case PING -> config.hud.pingHudScalePercent;
         case BOSS_BAR -> config.visual.bossBarScalePercent;
         case TITLE -> config.visual.titleScalePercent;
         case ACTION_BAR -> config.visual.actionBarScalePercent;
         case POP_LINE -> config.hud.totemPopLineScalePercent;
         case HUD_HOTBAR -> config.hud.hudHotbarScale;
         case BOW_BOOST -> config.hud.bowBoostHudScalePercent;
         case ELYTRA -> config.visual.elytraHudScalePercent;
         case MEDIA_PLAYER -> config.hud.mediaHudScalePercent;
         case LYRICS -> config.hud.lyricsScalePercent;
         case COMBAT_INFO -> config.hud.combatInfoScalePercent;
         case COOLDOWNS -> config.hud.cooldownsScalePercent;
      };

      int raw = var10000;
      return Math.max(50, Math.min(300, raw));
   }

   private static void setElementScalePercent(Anchor anchor, TurtModConfig config, int next) {
      next = Math.max(50, Math.min(300, next));
      switch (anchor) {
         case ARMOR-> config.hud.armorHudScalePercent = next;
         case POTION-> config.hud.potionHudScalePercent = next;
         case TOTEM-> config.hud.totemHudScalePercent = next;
         case OVERLAY-> config.hud.overlayScalePercent = next;
         case DEBUG-> config.hud.cleanF3ScalePercent = next;
         case REACH-> config.hud.reachHudScalePercent = next;
         case SPRINT-> config.hud.toggleSprintHudScalePercent = next;
         case KEYSTROKES-> config.hud.keystrokesHudScalePercent = next;
         case CPS_COUNTER-> config.hud.cpsCounterScalePercent = next;
         case ZOOM-> config.visual.zoomLevel = Math.max(1, Math.min(10, next / 10));
         case INVENTORY-> config.hud.inventoryHudScalePercent = next;
         case COORDINATES-> config.hud.coordinatesHudScalePercent = next;
         case HEALTH-> config.combat.healthScalePercent = next;
         case SCOREBOARD-> config.visual.scoreboardScalePercent = next;
         case ITEM_COUNTER-> config.hud.itemCounterScalePercent = next;
         case POTION_COUNTER -> config.hud.potionCounterScalePercent = next;
         case PING-> config.hud.pingHudScalePercent = next;
         case BOSS_BAR-> config.visual.bossBarScalePercent = next;
         case TITLE-> config.visual.titleScalePercent = next;
         case ACTION_BAR-> config.visual.actionBarScalePercent = next;
         case POP_LINE-> config.hud.totemPopLineScalePercent = next;
         case HUD_HOTBAR-> config.hud.hudHotbarScale = Math.max(50, Math.min(200, next));
         case BOW_BOOST-> config.hud.bowBoostHudScalePercent = next;
         case ELYTRA-> config.visual.elytraHudScalePercent = next;
         case MEDIA_PLAYER-> config.hud.mediaHudScalePercent = next;
         case LYRICS-> config.hud.lyricsScalePercent = next;
         case COMBAT_INFO-> config.hud.combatInfoScalePercent = next;
         case COOLDOWNS-> config.hud.cooldownsScalePercent = next;
      }

   }

   public static boolean resetSelectedScale(TurtModConfig config) {
      if (config != null && selected != null) {
         setElementScalePercent(selected, config, 100);
         ConfigManager.save(config);
         return true;
      } else {
         return false;
      }
   }

   /**
    * Puts every element back where the bundled defaults (turtmod.default.json) place it, the same source the
    * single right-click reset and each module's "Reset to Defaults" use. Sizes are left alone.
    */
   public static void resetAllPositions(TurtModConfig config) {
      if (config == null) return;
      beginEdit(config);
      class_310 client = class_310.method_1551();
      TurtModConfig fresh = ConfigManager.loadBundledDefaults();
      fresh.hud.layoutRefWidth = config.hud.layoutRefWidth;
      fresh.hud.layoutRefHeight = config.hud.layoutRefHeight;
      for (Anchor a : Anchor.ALL) {
         if (a == Anchor.ZOOM || a == Anchor.HUD_HOTBAR) continue;
         try {
            moveAnchor(a, getX(a, client, fresh), getY(a, client, fresh), client, config);
         } catch (RuntimeException ignored) {
         }
      }
      com.turtmod.hud.HudTweaks.resetHotbar(config);
      ConfigManager.save(config);
   }

   /** Friendly element name for labels. */
   public static String displayName(Anchor a) {
      return switch (a) {
         case ARMOR -> "Armor";
         case POTION -> "Potions";
         case OVERLAY -> "FPS";
         case DEBUG -> "Clean F3";
         case REACH -> "Reach";
         case SPRINT -> "Sprint";
         case KEYSTROKES -> "Keystrokes";
         case CPS_COUNTER -> "CPS";
         case INVENTORY -> "Inventory";
         case COORDINATES -> "Coordinates";
         case HEALTH -> "Health";
         case SCOREBOARD -> "Scoreboard";
         case PING -> "Ping";
         case ITEM_COUNTER -> "Item Counter";
         case POTION_COUNTER -> "Potion Counter";
         case BOSS_BAR -> "Boss Bar";
         case TITLE -> "Title";
         case ACTION_BAR -> "Action Bar";
         case POP_LINE -> "Target Pops";
         case HUD_HOTBAR -> "Hotbar";
         case BOW_BOOST -> "Bow Boost";
         case ELYTRA -> "Elytra Pitch";
         case MEDIA_PLAYER -> "Media Player";
         case LYRICS -> "Lyrics";
         case COMBAT_INFO -> "Combat Info";
         case COOLDOWNS -> "Cooldowns";
         case TOTEM -> "Totems Left";
         default -> a.name();
      };
   }

   public enum Anchor {
      ARMOR,
      POTION,
      TOTEM,
      OVERLAY,
      DEBUG,
      REACH,
      SPRINT,
      KEYSTROKES,
      CPS_COUNTER,
      ZOOM,
      INVENTORY,
      COORDINATES,
      HEALTH,
      SCOREBOARD,
      ITEM_COUNTER,
      POTION_COUNTER,
      PING,
      BOSS_BAR,
      TITLE,
      ACTION_BAR,
      POP_LINE,
      HUD_HOTBAR,
      BOW_BOOST,
      ELYTRA,
      MEDIA_PLAYER,
      LYRICS,
      COMBAT_INFO,
      COOLDOWNS;
      /** values() copies the array every call; the editor walks the anchors many times per frame. */
      public static final Anchor[] ALL = values();

      // $FF: synthetic method
      private static Anchor[] $values() {
         return new Anchor[]{ARMOR, POTION, TOTEM, OVERLAY, DEBUG, REACH, SPRINT, KEYSTROKES, CPS_COUNTER, ZOOM, INVENTORY, COORDINATES, HEALTH, SCOREBOARD, ITEM_COUNTER, POTION_COUNTER, PING, BOSS_BAR, TITLE, ACTION_BAR, POP_LINE, HUD_HOTBAR, BOW_BOOST, ELYTRA, MEDIA_PLAYER, LYRICS, COMBAT_INFO, COOLDOWNS};
      }
   }
}
