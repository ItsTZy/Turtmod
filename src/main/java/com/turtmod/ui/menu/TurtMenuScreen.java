package com.turtmod.ui.menu;

import com.turtmod.TurtModClient;
import com.turtmod.config.ConfigManager;
import com.turtmod.config.TurtModConfig;
import com.turtmod.config.TurtModConfigScreenFactory;
import com.turtmod.hud.ModuleToastFeature;
import com.turtmod.ui.TurtColorPicker;
import com.turtmod.ui.TurtModuleIcons;
import com.turtmod.ui.shell.ShellIcons;
import com.turtmod.ui.shell.ShellPalette;
import com.turtmod.ui.shell.ShellTheme;
import com.turtmod.ui.kit.IOToggle;
import com.turtmod.ui.kit.Kit;
import com.turtmod.ui.kit.PageHeader;
import com.turtmod.ui.kit.PixelBox;
import com.turtmod.ui.kit.Segmented;
import com.turtmod.ui.kit.Tokens;
import com.turtmod.ui.kit.TurtButton;
import com.turtmod.ui.shell.ShellToasts;
import com.turtmod.config.TurtKeys;
import com.turtmod.config.ProfileManager;
import com.turtmod.config.TurtModConfigScreenFactory.ModuleKind;
import com.turtmod.ui.config.model.Category;
import com.turtmod.ui.config.model.ConfigColor;
import com.turtmod.ui.config.model.Option;
import com.turtmod.ui.config.model.OptionGroup;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import net.minecraft.class_11905;
import net.minecraft.class_11908;
import net.minecraft.class_11909;
import net.minecraft.class_2561;
import net.minecraft.class_1799;
import net.minecraft.class_327;
import net.minecraft.class_332;
import net.minecraft.class_437;

/**
 * The TurtMod menu: one calm panel with category tabs, a searchable module list, and a settings pane that
 * slides in beside the list (with a live preview on top for modules that have one).
 *
 * <p>All coordinates are GUI units. Shapes use {@link Paint} (anti-aliased, device-pixel accurate);
 * text uses Minecraft's own font. Every animation is time based, so it runs the same at any FPS.
 */
public class TurtMenuScreen extends class_437 {
   // ---- palette (dark, neutral, one green accent)
   // Filled from the kit theme (Night Pond / Paper Sand) by syncTokens(), every frame via ShellTheme.refresh().
   public static int PANEL = 0xF0121519;
   public static int SURFACE = 0xFF1A1E25;
   public static int SURFACE_2 = 0xFF20252E;
   public static int ROW_HOVER = 0xFF222832;
   public static int LINE = 0x14FFFFFF;
   public static int TEXT = 0xFFE9EDF1;
   public static int MUTED = 0xFF8D97A6;
   public static int FAINT = 0xFF5C6573;
   private static Tokens syncedTokens;

   /** Pushes a kit theme into the menu colours every TurtMod screen reads. Returns at once when unchanged. */
   public static void syncTokens(Tokens t) {
      if (t == syncedTokens) return;
      syncedTokens = t;
      PANEL = Paint.alpha(t.bg, 0.96f);
      SURFACE = t.card;
      SURFACE_2 = t.raised;
      ROW_HOVER = t.hoverOf(t.card);
      LINE = t.line;
      TEXT = t.text;
      MUTED = t.muted;
      FAINT = t.faint;
      DANGER = t.danger;
      TRACK_OFF = t.lineStrong;
      ACCENT = t.accent;
      ACCENT_WEAK = t.accentWeak;
      ACCENT_INK = t.accentInk;
      com.turtmod.ui.shell.ShellScreen.CARD = t.card;
      com.turtmod.ui.shell.ShellScreen.CARD_HOVER = t.hoverOf(t.card);
   }
   /** Accent: the player's colour (General › Appearance), set by {@link com.turtmod.ui.shell.ShellTheme#refresh()}. */
   public static int ACCENT = 0xFF7CC35A;
   public static int ACCENT_INK = 0xFF0F1A0B;
   public static int ACCENT_WEAK = 0x247CC35A;

   static {
      ShellTheme.refresh();   // other screens read ACCENT before the menu is ever drawn
   }
   public static int DANGER = 0xFFE5574D;
   public static int TRACK_OFF = 0xFF343B46;

   private static final float ROW_H = 26f;
   private static final float OPT_H = 24f;

   // ---- hover help tooltip (one per frame, shown after a short rest so it doesn't flicker while scanning)
   private Object tipFor, tipSeen;
   private String tipText;
   private long tipSince;

   private void hoverTip(Object key, String text) {
      this.tipFor = key;
      this.tipText = text;
   }

   private void drawTip(class_332 ctx, int mx, int my, int sw, int sh) {
      Object key = this.tipFor;
      this.tipFor = null;
      if (key == null) {
         this.tipSeen = null;
         return;
      }
      long now = System.currentTimeMillis();
      if (key != this.tipSeen) {
         this.tipSeen = key;
         this.tipSince = now;
      }
      float a = Math.min(1f, Math.max(0f, (now - this.tipSince - 300) / 120f));
      if (a <= 0f) return;
      class_327 f = font();
      float k = 1f;   // pixel font: whole scale only
      int maxW = 160;
      java.util.List<String> lines = new ArrayList<>();
      StringBuilder line = new StringBuilder();
      for (String word : this.tipText.split(" ")) {
         String next = line.length() == 0 ? word : line + " " + word;
         if (Paint.uiWidth(f, next) * k > maxW && line.length() > 0) {
            lines.add(line.toString());
            line = new StringBuilder(word);
         } else {
            line = new StringBuilder(next);
         }
      }
      if (line.length() > 0) lines.add(line.toString());
      float tw = 0;
      for (String l : lines) tw = Math.max(tw, Paint.uiWidth(f, l) * k);
      float bw = tw + 12, bh = lines.size() * 9 + 8;
      float bx = Math.min(mx + 10, sw - bw - 4), by = my + 14;
      if (by + bh > sh - 4) by = my - bh - 6;
      com.turtmod.ui.kit.PixelBox.box(ctx, bx, by, bw, bh, Paint.alpha(PANEL, a), Paint.alpha(LINE, a));
      float ty = by + 5;
      for (String l : lines) {
         Paint.uiTextScaled(ctx, f, l, bx + 6, ty, k, Paint.alpha(MUTED, a));
         ty += 9;
      }
   }
   private static String lastTab = "All";
   private static Section lastSection;

   /** General settings sections, listed in the sidebar below the module categories. */
   public enum Section {
      APPEARANCE("Appearance", "Menu accent, HUD theme, TurtMod buttons, notifications, reduced motion", ShellIcons.PALETTE, "theme colors colours look style accent motion"),
      MENUS("Menus", "Main menu, server browser, loading screen, pack screen, menu background", ShellIcons.WINDOW, "main menu title screen home turtle island server list multiplayer worlds loading pack background"),
      KEYBINDS("Keybinds", "Every TurtMod and Minecraft key, the keyboard map and command keys", ShellIcons.KEYBOARD, "keys keybinds hotkeys controls binds bind"),
      PROFILES("Profiles", "Switch setups, per-server profiles, share a settings code", ShellIcons.USER, "profiles slots setups share code"),
      PERFORMANCE("Performance", "What each feature costs, FPS limits and the game window", ShellIcons.BARS, "performance fps lag cost window borderless"),
      GAMEPLAY("Gameplay QoL", "Inventory and menus, reconnect and auto reconnect", ShellIcons.GAMEPAD, "inventory menus reconnect quality of life qol"),
      INTEGRATIONS("Integrations", "Discord Rich Presence", ShellIcons.PLUG, "discord rpc rich presence"),
      TOOLS("Tools", "Kit loader, HUD editor, wardrobe, gallery, mods", ShellIcons.TOOLBOX, "tools kits wardrobe skins capes gallery screenshots mods hud editor"),
      ABOUT("About", "Version, updates and what's new", ShellIcons.INFO, "about version update whats new changelog");

      public final String title, desc, keywords;
      public final String[] icon;

      Section(String title, String desc, String[] icon, String keywords) {
         this.title = title;
         this.desc = desc;
         this.icon = icon;
         this.keywords = keywords;
      }
   }

   /** Where a general module's settings live now (null = it is a normal module). */
   public static Section sectionFor(ModuleKind k, String setting) {
      if (k == null) return null;
      return switch (k) {
         case THEME_SETTINGS, TURT_BUTTONS, MODULE_TOASTS -> Section.APPEARANCE;
         case SERVER_TOOLS -> setting != null && isReconnect(setting) ? Section.GAMEPLAY : Section.MENUS;
         case RESOURCE_PACKS, MENU_BACKGROUND -> Section.MENUS;
         case GAME_WINDOW -> Section.PERFORMANCE;
         case INVENTORY_MENUS -> Section.GAMEPLAY;
         case DISCORD_RPC -> Section.INTEGRATIONS;
         case KIT_LOADER -> Section.TOOLS;
         case PROFILES -> Section.PROFILES;
         default -> null;
      };
   }

   private static boolean isReconnect(String optionName) {
      return optionName.startsWith("Reconnect") || optionName.startsWith("Auto Reconnect");
   }

   private Section section;
   private float sideScroll, sideScrollTarget, sideMax;
   private float listX, listW;
   private ShellPalette palette;
   private final List<Object[]> sectionResults = new ArrayList<>();   // {Section, via setting, score}

   private final class_437 parent;
   private String tab = lastTab;
   private String query = "";
   /** Filter for the open module / General page (its own settings), separate from the module search. */
   private String pageQuery = "";

   private boolean onPage() {
      return this.selected != null || this.section != null;
   }

   private boolean pageMatch(Row r) {
      String q = this.pageQuery.trim().toLowerCase(Locale.ROOT);
      if (q.isEmpty()) return true;
      String name = r.opt() != null ? r.opt().getName() : r.special() != null ? String.valueOf(r.special()) : "";
      String hay = (name + " " + (r.group() == null ? "" : r.group())).toLowerCase(Locale.ROOT);
      boolean all = true;
      for (String word : q.split("\\s+")) if (!hay.contains(word)) all = false;
      if (all) return true;
      try {   // small typos ("britness") still find it
         return MenuSearch.score(new MenuSearch.Entry(name, name, r.group() == null ? "" : r.group(), List.of()), q) != null;
      } catch (RuntimeException e) {
         return false;
      }
   }
   private final List<MenuModules.Module> visible = new ArrayList<>();
   /** Search result per module: "" = module itself matched, otherwise the matching setting name. */
   private final Map<MenuModules.Module, String> searchVia = new HashMap<>();
   private MenuModules.Module selected;
   /** Round 12: 0..1, how far the panel has slid aside to show the real world (live previews). */
   private float aside;
   /** 0..1: dragging a slider of a hand / world module hides the menu so you see the change on your real game. */
   private float peek;

   private static final java.util.Set<ModuleKind> PEEK_KINDS = java.util.EnumSet.of(ModuleKind.HELD_ITEM, ModuleKind.SMALL_TOTEM,
      ModuleKind.LOW_FIRE, ModuleKind.LOW_SHIELD, ModuleKind.COLOR_FILTER, ModuleKind.FULLBRIGHT, ModuleKind.WORLD_COLORS,
      ModuleKind.BLOCK_OUTLINE, ModuleKind.CUSTOM_HITBOXES, ModuleKind.HIT_COLOR, ModuleKind.CROSSHAIR, ModuleKind.FOG_CONTROLS,
      ModuleKind.OVERLAYS, ModuleKind.CAMERA_SETTINGS, ModuleKind.ENCHANT_GLINT, ModuleKind.CLEAR_VIEW, ModuleKind.HIDE_PARTICLES,
      ModuleKind.HEALTH_INDICATOR, ModuleKind.TOTEM_POPS,
      ModuleKind.OWN_NAMETAG, ModuleKind.XP_ORBS, ModuleKind.ITEM_SCALE, ModuleKind.TNT_TIMER, ModuleKind.ZOOM, ModuleKind.FREELOOK,
      ModuleKind.FISHING_LINE, ModuleKind.ARMOR_HUD, ModuleKind.POTION_HUD, ModuleKind.EFFECT_TIMERS, ModuleKind.ELYTRA_HUD,
      ModuleKind.BOW_BOOST, ModuleKind.BOSS_BAR, ModuleKind.TITLES, ModuleKind.TAB_TWEAKS, ModuleKind.SATURATION, ModuleKind.OLD_ANIMATIONS);
   /** After a change: the menu stays away until this time (ms) so you see the result in your real game. */
   private long peekUntil;
   private Option<?> peekOpt;

   private boolean peekable() {
      return this.selected != null && PEEK_KINDS.contains(this.selected.kind())
         && this.field_22787 != null && this.field_22787.field_1687 != null;   // search text doesn't matter
   }

   /** See-through style: on hand / world module pages the menu is clear (no blur, light panel), the game shows behind it. */
   private boolean seeThrough() {
      TurtModConfig c = cfg();
      return c != null && (c.misc.livePreviewSeeThrough || com.turtmod.ui.kit.Tokens.seeThrough()) && this.peekable();
   }

   private long simUntil;

   private boolean wantPeek() {
      if (this.seeThrough()) return false;   // see-through style: the menu never steps away
      return (this.draggingSlider != null || System.currentTimeMillis() < this.peekUntil) && this.peekable();
   }

   /** Value each setting had before its last change (for the Before -> After flip). */
   private final java.util.Map<Option<?>, Object> baseline = new java.util.WeakHashMap<>();
   /** During the flip the setting shows its OLD value until flipEnd, then flipNew goes back. */
   private Option<?> flipOpt;
   private Object flipNew;
   private long flipEnd, afterUntil;
   private String simName = "";
   private ModuleKind simKind;

   /** A setting of a hand / world module changed: play the situation it is about (looping) + Before -> After. */
   private void startPeek(Option<?> opt) {
      if (!this.peekable()) return;
      this.endFlip();
      long now = System.currentTimeMillis();
      this.peekOpt = opt;
      this.simUntil = now + 6000;   // keeps looping while you keep changing things
      if (!this.seeThrough()) this.peekUntil = now + 2600;
      this.runSim(opt);
      Object cur = opt == null ? null : opt.getValue(), old = opt == null ? null : this.baseline.get(opt);
      if (old != null && cur != null && !old.equals(cur) && flippable(cur)) {   // show the OLD value first
         this.flipOpt = opt;
         this.flipNew = cur;
         ((Option) opt).setValue(old);
         this.flipEnd = now + 700;
      }
      if (opt != null && cur != null) this.baseline.put(opt, cur);
      this.afterUntil = now + 2800;
   }

   /** Dev smoke tests: flip a bool / step an enum / nudge a number of the setting named {@code name}, as a click would. */
   public void devChange(String name) {
      for (Row r : this.rows) {
         Option o = r.opt();
         if (o == null || !o.getName().equalsIgnoreCase(name)) continue;
         Object v = o.getValue();
         if (v instanceof Boolean b) o.setValue(!b);
         else if (v instanceof Enum<?> e) {
            Object[] all = o.getType().getEnumConstants();
            o.setValue(all[(e.ordinal() + 1) % all.length]);
         } else if (v instanceof Integer i && o.getMax() instanceof Number hi) o.setValue(Math.min(hi.intValue(), i + Math.max(1, (hi.intValue() - i) / 2)));
         else if (v instanceof Float f && o.getMax() instanceof Number hi) o.setValue(Math.min(hi.floatValue(), f + (hi.floatValue() - f) / 2f));
         this.save();
         this.startPeek(o);
         return;
      }
      if (name.equalsIgnoreCase("Enabled") && this.selected != null && this.selected.hasSwitch()) {   // the page hides it: use the card switch
         this.selected.setOn(!this.selected.isOn());
         this.save();
         this.startPeek(null);
         return;
      }
      com.turtmod.utils.TurtLogger.error("devChange: no setting named " + name);
   }

   /** Starts the situation for this setting, unless it is already playing (then it just keeps looping). */
   private void runSim(Option<?> opt) {
      String name = opt == null ? "" : opt.getName();
      var s = com.turtmod.visual.PreviewSim.pick(this.selected.kind(), name);
      if (com.turtmod.visual.PreviewSim.active() != s || !name.equals(this.simName)) com.turtmod.visual.PreviewSim.start(s, name);
      this.simName = name;
      this.simKind = this.selected.kind();
   }

   private static boolean flippable(Object v) {
      return v instanceof Boolean || v instanceof Number || v instanceof Enum<?> || v instanceof com.turtmod.ui.config.model.ConfigColor;
   }

   /** Puts the new value back after the Before -> After flip (also when the menu closes mid-flip). */
   private void endFlip() {
      if (this.flipOpt == null) return;
      ((Option) this.flipOpt).setValue(this.flipNew);
      this.flipOpt = null;
      this.flipNew = null;
   }

   @Override
   public boolean method_25421() {   // singleplayer keeps running while you look, so pops / hits / fire animate
      return !(this.wantPeek() || this.peek > 0.01f || this.seeThrough());
   }

   /** A module whose preview is the real world behind the menu, and a world to show. */
   private boolean liveWorld() {
      return this.selected != null && this.field_22787 != null && this.field_22787.field_1687 != null
         && MenuPreviews.liveKind(this.selected.kind()) && this.query.trim().isEmpty() && this.section == null;
   }

   @Override
   public void method_25420(class_332 ctx, int mx, int my, float delta) {
      if (this.dock && this.parent != null) {   // the HUD editor keeps drawing underneath, untouched
         try {
            this.parent.method_25394(ctx, -1000, -1000, delta);
         } catch (Throwable ignored) {
         }
         return;
      }
      if (this.aside > 0.01f || this.peek > 0.01f || this.seeThrough() || com.turtmod.ui.kit.Tokens.seeThrough()) return;   // live preview: no blur or darkening over the world
      super.method_25420(ctx, mx, my, delta);
   }
   private final List<Row> rows = new ArrayList<>();
   private final List<Hit> hits = new ArrayList<>();
   private final Map<Object, Float> anim = new HashMap<>();

   private float listScroll, listScrollTarget, paneScroll, paneScrollTarget;
   private float listMax, paneMax;
   private float open = 0f, pane = 0f;
   private long lastNs = System.nanoTime();
   private float time;
   private long resetArmedAt = -1;

   private Option<?> draggingSlider;
   // typing a slider value (click the number, like Lunar): the option being edited + what you typed
   private Option<?> editingSlider;
   private String editText = "";
   private float dragTrackX, dragTrackW;
   private TurtColorPicker picker;

   // panel geometry (recomputed every frame)
   private float px, py, pw, ph;

   public TurtMenuScreen(class_437 parent) {
      super(class_2561.method_43470("TurtMod"));
      this.parent = parent;
      this.section = lastSection;
   }

   /** Opens the menu straight on one module's settings (keybinds, HUD editor gear, hotkeys). */
   public TurtMenuScreen(class_437 parent, com.turtmod.config.TurtModConfigScreenFactory.ModuleKind kind) {
      this(parent);
      this.pendingKind = kind;
   }

   private com.turtmod.config.TurtModConfigScreenFactory.ModuleKind pendingKind;

   private boolean bellOpen;
   private float bellX, bellY;
   private float[] bellBox;

   /** The bell's list, opening upward from the account card. */
   private void drawBell(class_332 ctx, int mx, int my) {
      class_327 f = font();
      Tokens t = Tokens.cur();
      List<Object[]> items = com.turtmod.ui.shell.ShellToasts.history();
      float w = 210, rowH = 22, head = 22;
      int n = Math.min(items.size(), 8);
      float h = head + Math.max(1, n) * rowH + 6;
      float x = Math.max(4, this.bellX - 20), y = this.bellY - 8 - h;
      this.bellBox = new float[]{x, y, w, h};
      Paint.shadow(ctx, x, y, w, h, 10, 10, 0xFF000000);
      PixelBox.box(ctx, x, y, w, h, t.raised, t.lineStrong);
      Paint.uiText(ctx, f, "Notifications", x + 10, y + 8, TEXT);
      Paint.rect(ctx, x + 1, y + head, w - 2, 1, t.line);
      if (n == 0) {
         Paint.uiText(ctx, f, "Nothing yet", x + 10, y + head + 8, FAINT);
         return;
      }
      float cy = y + head + 3;
      for (int i = 0; i < n; i++) {
         Object[] it = items.get(i);
         int col = (int) it[1] == 0 ? ACCENT : (int) it[1];
         PixelBox.shape(ctx, x + 10, cy + 8, 4, 4, 0, col);
         String when = com.turtmod.ui.shell.ShellToasts.ago((long) it[2]);
         float ww = Paint.uiWidth(f, when);
         Paint.uiText(ctx, f, Paint.uiFit(f, (String) it[0], w - 40 - ww), x + 20, cy + 6, TEXT);
         Paint.uiText(ctx, f, when, x + w - 10 - ww, cy + 6, FAINT);
         cy += rowH;
      }
   }

   /** Docked: a narrow settings panel on the right over the screen underneath (the HUD editor), one module only. */
   private boolean dock;

   public static TurtMenuScreen docked(class_437 parent, com.turtmod.config.TurtModConfigScreenFactory.ModuleKind kind) {
      TurtMenuScreen t = new TurtMenuScreen(parent, kind);
      t.dock = true;
      return t;
   }

   public boolean isDocked() {
      return this.dock;
   }

   /** Re-select a module when coming back to this same menu (e.g. after rebinding a key). */
   public void reopen(com.turtmod.config.TurtModConfigScreenFactory.ModuleKind kind) {
      this.pendingKind = kind;
   }

   private static TurtModConfig cfg() {
      return TurtModClient.getConfig();
   }

   private class_327 font() {
      return this.field_22793;
   }

   private int textureSig = Integer.MIN_VALUE;

   // ── drag to reorder modules (saved in misc.moduleOrder) ──
   private Hit pressRow;
   private double pressY;
   private MenuModules.Module dragRow;
   private float dragMouseY, dragMouseX;

   /** The card the dragged module would land before (null = after the last), from this frame's card hits (reading order). */
   private Hit dropTarget(double mx, double my) {
      for (Hit h : this.hits) {
         if (!h.kind().equals("row")) continue;
         if (my < h.y()) return h;   // a later row of cards: before its first card
         if (my < h.y() + h.h() && mx < h.x() + h.w() / 2f) return h;
      }
      return null;
   }

   private void dropRow(double my) {
      TurtModConfig c = cfg();
      if (c == null || this.dragRow == null) return;
      List<String> order = new ArrayList<>();
      for (MenuModules.Module m : this.visible) order.add(m.name());
      if (c.misc.moduleOrder != null) for (String n : c.misc.moduleOrder) if (!order.contains(n)) order.add(n);
      order.remove(this.dragRow.name());
      Hit t = this.dropTarget(this.dragMouseX, my);
      int at = t == null ? -1 : order.indexOf(((MenuModules.Module) t.payload()).name());
      if (at < 0) {   // below the last visible row: after the last visible module
         MenuModules.Module last = this.visible.isEmpty() ? null : this.visible.get(this.visible.size() - 1);
         at = last == null ? order.size() : order.indexOf(last.name()) + 1;
         if (at <= 0) at = order.size();
      }
      order.add(Math.min(at, order.size()), this.dragRow.name());
      c.misc.moduleOrder = order;
      this.save();
      this.rebuildList();
   }

   /**
    * Leaving the menu: if a texture colour changed (World Colors, Enchant Glint), reload textures by themselves.
    * Checked one tick later (the next screen is set after this runs), and only when you left TurtMod's screens.
    */
   @Override
   public void method_25432() {
      this.endFlip();
      com.turtmod.visual.PreviewSim.stop();   // menu closed: end any live preview
      super.method_25432();
      int sig = this.textureSig;
      net.minecraft.class_310 mc = net.minecraft.class_310.method_1551();
      if (mc == null || sig == Integer.MIN_VALUE || sig == com.turtmod.visual.WorldColors.textureSignature(cfg())) return;
      mc.execute(() -> {
         class_437 now = mc.field_1755;
         boolean stillInTurtMod = now != null && now.getClass().getPackageName().startsWith("com.turtmod");
         if (!stillInTurtMod) {
            this.textureSig = Integer.MIN_VALUE;
            mc.method_1521();
         }
      });
   }

   @Override
   protected void method_25426() {
      if (this.textureSig == Integer.MIN_VALUE) this.textureSig = com.turtmod.visual.WorldColors.textureSignature(cfg());
      if (cfg() != null && !cfg().misc.menuTourSeen && this.tourStep < 0 && this.pendingKind == null) this.tourStep = 0;
      this.warmSearchIndex();
      this.rebuildList();
      if (this.devPalette) {
         this.devPalette = false;
         this.openPalette();
      }
      if (this.pendingKind != null) {
         MenuModules.Module m = MenuModules.byKind(this.pendingKind);
         Section s = sectionFor(this.pendingKind, this.focusSetting);
         this.pendingKind = null;
         if (m != null && m.general() && s != null) this.openSection(s);
         else if (m != null) this.openModule(m);
      } else if (this.section != null && this.selected == null) {
         float keep = this.paneScrollTarget;
         this.openSection(this.section);   // refresh rows (a new keybind label, a switched profile)
         this.paneScrollTarget = this.paneScroll = keep;
         this.pane = 1f;
      } else if (this.selected != null) {
         float keep = this.paneScrollTarget;
         this.openModule(this.selected);   // refresh rows (e.g. a new keybind label)
         this.paneScrollTarget = this.paneScroll = keep;
      }
   }

   // ================================================================== data

   /** One setting row inside the open module page. */
   private record Row(String group, Option<?> opt, Option<?> def, Object special) {
   }

   /** Special rows on General pages. */
   private record KeyItem(TurtKeys.Entry entry, String label, boolean conflict) {
   }

   private record ProfileItem(ProfileManager.Profile profile) {
   }

   private enum Special { PERF, ABOUT }

   // hits added while drawing a scrolled, scissored area are cut to that area (no clicks on hidden things)
   private float clipTop = -1e9f, clipBottom = 1e9f;

   private void addHit(Hit h) {
      Object pl = h.payload();   // remember each setting's value before it gets changed (Before -> After flip)
      Option<?> o = pl instanceof Option<?> op ? op : pl instanceof Object[] arr && arr.length > 0 && arr[0] instanceof Option<?> op2 ? op2 : null;
      if (o != null && o != this.flipOpt && o != this.draggingSlider) {
         Object v = o.getValue();
         if (v != null) this.baseline.putIfAbsent(o, v);
      }
      float top = Math.max(h.y(), this.clipTop), bottom = Math.min(h.y() + h.h(), this.clipBottom);
      if (bottom - top < 1) return;
      this.hits.add(new Hit(h.kind(), h.x(), top, h.w(), bottom - top, h.payload()));
   }

   private record Hit(String kind, float x, float y, float w, float h, Object payload) {
      boolean in(double mx, double my) {
         return mx >= x && mx < x + w && my >= y && my < y + h;
      }
   }

   private void rebuildList() {
      this.visible.clear();
      this.searchVia.clear();
      String q = this.query.trim().toLowerCase(Locale.ROOT);
      Map<MenuModules.Module, Float> scores = new HashMap<>();
      for (MenuModules.Module m : MenuModules.all()) {
         if (m.general()) continue;   // general settings are found through their General section
         if (!q.isEmpty()) {
            MenuSearch.Result r = MenuSearch.score(this.searchEntry(m), q);
            if (r != null) {
               this.visible.add(m);
               this.searchVia.put(m, r.setting());
               scores.put(m, r.score());
            }
         } else if (this.inTab(m)) {
            this.visible.add(m);   // hidden modules only appear under "Hidden" (search always finds them)
         }
      }
      this.sectionResults.clear();
      if (!q.isEmpty()) {
         for (Section s : Section.values()) {
            MenuSearch.Result r = MenuSearch.score(this.sectionEntry(s), q);
            if (r != null) this.sectionResults.add(new Object[]{s, r.setting(), r.score()});
         }
         this.sectionResults.sort((a, b) -> Float.compare((Float) b[2], (Float) a[2]));
         if (this.sectionResults.size() > 4) this.sectionResults.subList(4, this.sectionResults.size()).clear();
      }
      // tab counts, cached here instead of recounted every frame
      this.tabCounts.clear();
      this.hiddenCount = 0;
      List<String> pinsAll = cfg() != null ? cfg().misc.pinnedModules : null;
      for (MenuModules.Module m : MenuModules.all()) {
         if (m.general()) continue;
         if (isHidden(m)) { this.hiddenCount++; continue; }
         this.tabCounts.merge("All", 1, Integer::sum);
         this.tabCounts.merge(m.tab(), 1, Integer::sum);
         if (pinsAll != null && pinsAll.contains(m.name())) this.tabCounts.merge("Favourites", 1, Integer::sum);
      }
      this.tabCounts.put("Hidden", this.hiddenCount);
      if (!q.isEmpty()) {   // best first, at most 20
         this.visible.sort((a, b) -> Float.compare(scores.get(b), scores.get(a)));
         if (this.visible.size() > 20) this.visible.subList(20, this.visible.size()).clear();
      }
      // your own order (drag a module to move it), then pinned first (when not searching)
      if (q.isEmpty() && cfg() != null && cfg().misc.moduleOrder != null && !cfg().misc.moduleOrder.isEmpty()) {
         List<String> order = cfg().misc.moduleOrder;
         List<MenuModules.Module> base = new ArrayList<>(MenuModules.all());
         this.visible.sort((a, b) -> {
            int ia = order.indexOf(a.name()), ib = order.indexOf(b.name());
            if (ia < 0) ia = order.size() + base.indexOf(a);
            if (ib < 0) ib = order.size() + base.indexOf(b);
            return Integer.compare(ia, ib);
         });
      }
      if (q.isEmpty() && cfg() != null) {
         List<String> pins = cfg().misc.pinnedModules;
         if (pins != null && !pins.isEmpty()) {
            this.visible.sort((a, b) -> Boolean.compare(pins.contains(b.name()), pins.contains(a.name())));
         }
      }
      this.listScrollTarget = Math.min(this.listScrollTarget, Math.max(0, this.listMax));
   }

   /** Setting to scroll to + highlight after opening a search result (null = none). */
   private String focusSetting;
   private boolean focusScrollPending;
   private float focusAt;

   // hidden modules (misc.hiddenModules) + cached tab counts
   private int hiddenCount;

   /** Is a module listed under the current sidebar category? */
   private boolean inTab(MenuModules.Module m) {
      boolean hidden = isHidden(m);
      if (this.tab.equals("Hidden")) return hidden;
      if (hidden) return false;
      if (this.tab.equals("All")) return true;
      if (this.tab.equals("Favourites")) {
         List<String> pins = cfg() != null ? cfg().misc.pinnedModules : null;
         return pins != null && pins.contains(m.name());
      }
      return this.tab.equals(m.tab());
   }

   /** Search index per General section (titles, keywords and every option name on its page). */
   private static final Map<Section, MenuSearch.Entry> SECTION_INDEX = new java.util.EnumMap<>(Section.class);

   private MenuSearch.Entry sectionEntry(Section s) {
      return SECTION_INDEX.computeIfAbsent(s, k -> {
         List<String> names = new ArrayList<>();
         try {
            for (Row r : this.buildSection(k, cfg())) {
               if (r.opt() != null) names.add(r.opt().getName());
               else if (r.special() instanceof KeyItem ki) names.add(ki.entry().name());
            }
         } catch (RuntimeException ignored) {
         }
         return new MenuSearch.Entry(k.title, k.name(), k.desc + " " + k.keywords, names);
      });
   }
   private final Map<String, Integer> tabCounts = new HashMap<>();

   private static boolean isHidden(MenuModules.Module m) {
      TurtModConfig c = cfg();
      return c != null && c.misc.hiddenModules != null && c.misc.hiddenModules.contains(m.name());
   }

   /** Search index per module, built once per game session (module and setting names never change). */
   private static final Map<String, MenuSearch.Entry> SEARCH_INDEX = new HashMap<>();

   private MenuSearch.Entry searchEntry(MenuModules.Module m) {
      return searchEntry(m, this);
   }

   /** Top results for a query: {module, matched setting or ""}, best first (used by the quick-search bar). */
   public static List<Object[]> searchTop(String query, int max, class_437 parent) {
      List<Object[]> out = new ArrayList<>();
      if (query == null || query.isBlank()) return out;
      for (MenuModules.Module m : MenuModules.all()) {
         MenuSearch.Result r = MenuSearch.score(searchEntry(m, parent), query);
         if (r != null) out.add(new Object[]{m, r.setting(), r.score()});
      }
      out.sort((a, b) -> Float.compare((Float) b[2], (Float) a[2]));
      return out.size() > max ? new ArrayList<>(out.subList(0, max)) : out;
   }

   /** Opens the menu on a module and scrolls to + flashes one of its settings. */
   public static TurtMenuScreen openAt(class_437 parent, MenuModules.Module m, String setting) {
      TurtMenuScreen s = new TurtMenuScreen(parent, m.kind());
      if (setting != null && !setting.isEmpty()) {
         s.focusSetting = setting;
         s.focusScrollPending = true;
         s.focusAt = 0;
      }
      return s;
   }

   private static MenuSearch.Entry searchEntry(MenuModules.Module m, class_437 parent) {
      return SEARCH_INDEX.computeIfAbsent(m.name(), k -> {
         List<String> names = new ArrayList<>();
         try {
            Category c = TurtModConfigScreenFactory.buildModuleCategory(m.kind(), parent, cfg());
            for (OptionGroup g : c.optionGroups()) {
               for (Option<?> o : g.getOptions()) names.add(o.getName());
            }
         } catch (RuntimeException ignored) {
         }
         return new MenuSearch.Entry(m.title(), m.name(), m.desc() + " " + m.about(), names);
      });
   }

   /** Startup warm-up: adds ONE module to the search index. True when the index is complete. */
   public static boolean warmIndexStep(class_437 parent) {
      for (MenuModules.Module m : MenuModules.all()) {
         if (!SEARCH_INDEX.containsKey(m.name())) {
            searchEntry(m, parent);
            return false;
         }
      }
      return true;
   }

   /** Builds the whole index up front (first menu open), so the first keystroke doesn't stall. */
   private void warmSearchIndex() {
      if (SEARCH_INDEX.size() >= MenuModules.all().size()) return;
      for (MenuModules.Module m : MenuModules.all()) this.searchEntry(m);
   }

   /**
    * Which rows of a module page ARE the module's own header switch (so the pane doesn't show it twice).
    * Tested on a throwaway copy of the config with saving muted, so opening a page never changes or saves
    * anything. With every other switch ON, an option is "the switch" only if turning it OFF turns the module
    * off: that keeps real rows of OR-style modules (Ping Display = in tab OR on nametags) visible.
    */
   /** Real time of the last frame (s): every animation steps by this, so speed is the same at any FPS. */
   private float frameDt = 1f / 60f;

   private boolean[] moduleSwitchRows(MenuModules.Module m, List<Option<?>> liveOpts) {
      boolean[] hide = new boolean[liveOpts.size()];
      for (int i = 0; i < hide.length; i++) hide[i] = liveOpts.get(i).getName().equals("Enabled");
      if (!m.hasSwitch() || m.on() == null) return hide;
      ConfigManager.mute(true);
      try {
         TurtModConfig probe = ConfigManager.copyOf(cfg());
         List<Option<?>> opts = new ArrayList<>();
         TurtModConfigScreenFactory.buildModuleCategory(m.kind(), this, probe).optionGroups().forEach(g -> opts.addAll(g.getOptions()));
         if (opts.size() != liveOpts.size()) return hide;   // pages differ (shouldn't happen): only hide "Enabled"
         for (Option<?> o : opts) if (o.getType() == Boolean.class) o.setValue(Boolean.TRUE);
         for (int i = 0; i < opts.size(); i++) {
            Option<?> o = opts.get(i);
            if (o.getType() != Boolean.class) continue;
            o.setValue(Boolean.FALSE);
            if (!Boolean.TRUE.equals(m.on().apply(probe))) hide[i] = true;
            o.setValue(Boolean.TRUE);
         }
      } catch (RuntimeException ignored) {
      } finally {
         ConfigManager.mute(false);
      }
      return hide;
   }

   private void openModule(MenuModules.Module m) {
      if (m != null && m != this.selected) {   // the pet leans in to see
         com.turtmod.ui.pet.TurtPet.INSTANCE.react("nod");
         if (Math.random() < 0.3) com.turtmod.ui.pet.TurtPet.INSTANCE.talk(m.name() + "? nice", 2f);
      }
      if (m != null) {
         this.section = null;
         lastSection = null;
      }
      this.selected = m;
      this.pageQuery = "";
      this.rows.clear();
      this.paneScroll = this.paneScrollTarget = 0;
      this.pane = 0f;
      if (m == null) return;
      Category live = TurtModConfigScreenFactory.buildModuleCategory(m.kind(), this, cfg());
      Category defs = null;
      try {
         defs = TurtModConfigScreenFactory.buildModuleCategory(m.kind(), this, ConfigManager.bundledDefaultsShared());
      } catch (RuntimeException ignored) {
      }
      List<Option<?>> defOpts = new ArrayList<>();
      if (defs != null) defs.optionGroups().forEach(g -> defOpts.addAll(g.getOptions()));
      List<Option<?>> liveOpts = new ArrayList<>();
      live.optionGroups().forEach(g -> liveOpts.addAll(g.getOptions()));
      boolean[] switchRow = moduleSwitchRows(m, liveOpts);
      int i = 0;
      for (OptionGroup g : live.optionGroups()) {
         for (Option<?> o : g.getOptions()) {
            Option<?> d = i < defOpts.size() && defOpts.get(i).getName().equals(o.getName()) ? defOpts.get(i) : null;
            // the module's own on/off switch already sits in the pane header: hide any row that IS that switch
            if (!switchRow[i]) {
               this.rows.add(new Row(g.getName(), o, d, null));
            }
            i++;
         }
      }
   }

   // ================================================================== General sections

   private void openSection(Section s) {
      this.pageQuery = "";
      this.section = s;
      lastSection = s;
      this.selected = null;
      this.rows.clear();
      this.paneScroll = this.paneScrollTarget = 0;
      this.pane = 0f;
      if (s == null) return;
      List<Row> live = this.buildSection(s, cfg());
      List<Row> defs = null;
      try {
         defs = this.buildSection(s, ConfigManager.bundledDefaultsShared());
      } catch (RuntimeException ignored) {
      }
      for (int i = 0; i < live.size(); i++) {
         Row r = live.get(i);
         Option<?> d = null;
         if (defs != null && i < defs.size() && r.opt() != null && defs.get(i).opt() != null
               && defs.get(i).opt().getName().equals(r.opt().getName())) d = defs.get(i).opt();
         this.rows.add(new Row(r.group(), r.opt(), d, r.special()));
      }
   }

   private void go(class_437 screen) {
      this.save();
      this.field_22787.method_1507(screen);
   }

   private static Option<Runnable> action(String name, Runnable run) {
      return new Option<Runnable>(name, () -> run, null, Runnable.class, null, null, null);
   }

   private static Option<Boolean> boolOpt(String name, java.util.function.Supplier<Boolean> get, java.util.function.Consumer<Boolean> set) {
      return new Option<>(name, get, v -> {
         set.accept(v);
         ConfigManager.save(cfg());
      }, Boolean.class, null, null, null);
   }

   /** Adds a former module's whole settings page as one group (optionally only the options {@code keep} accepts). */
   private void addKind(List<Row> out, ModuleKind kind, TurtModConfig c, String group, java.util.function.Predicate<String> keep) {
      Category cat = TurtModConfigScreenFactory.buildModuleCategory(kind, this, c);
      MenuModules.Module m = MenuModules.byKind(kind);
      String g = group != null ? group : (m != null ? m.title() : kind.name());
      List<Option<?>> opts = new ArrayList<>();
      for (OptionGroup og : cat.optionGroups()) {
         for (Option<?> o : og.getOptions()) if (keep == null || keep.test(o.getName())) opts.add(o);
      }
      // a module switch with no row of its own on the page (e.g. TurtMod Buttons): give it one, first
      if (keep == null && m != null && m.hasSwitch()) {
         boolean[] sw = this.moduleSwitchRows(m, opts);
         boolean has = false;
         for (boolean b : sw) has |= b;
         if (!has) out.add(new Row(g, boolOpt(m.title(), () -> Boolean.TRUE.equals(m.on().apply(c)), v -> m.set().accept(c, v)), null, null));
      }
      for (Option<?> o : opts) out.add(new Row(g, o, null, null));
   }

   private List<Row> buildSection(Section s, TurtModConfig c) {
      List<Row> out = new ArrayList<>();
      switch (s) {
         case APPEARANCE -> {
            out.add(new Row("TurtMod menus", new Option<Tokens.Theme>("Menu Theme",
               () -> Tokens.Theme.values()[Math.max(0, Math.min(Tokens.Theme.values().length - 1, c.misc.uiTheme))],
               v -> c.misc.uiTheme = v.ordinal(), Tokens.Theme.class, null, null, null),
               new Option<Tokens.Theme>("Menu Theme", () -> Tokens.Theme.DARK, v -> { }, Tokens.Theme.class, null, null, null), null));
            out.add(new Row("TurtMod menus", new Option<Tokens.UiStyle>("Menu Style",
               () -> c.misc.uiStyle == 1 ? Tokens.UiStyle.SMOOTH : Tokens.UiStyle.PIXEL,
               v -> c.misc.uiStyle = v.ordinal(), Tokens.UiStyle.class, null, null, null),
               new Option<Tokens.UiStyle>("Menu Style", () -> Tokens.UiStyle.PIXEL, v -> { }, Tokens.UiStyle.class, null, null, null), null));
            out.add(new Row("TurtMod menus", new Option<ConfigColor>("Menu Accent Colour", () -> new ConfigColor(0xFF000000 | c.misc.shellAccent), v -> {
               if (v != null) c.misc.shellAccent = v.getRGB() & 0xFFFFFF;
               ConfigManager.save(cfg());
            }, ConfigColor.class, null, null, null), null, null));
            this.addKind(out, ModuleKind.THEME_SETTINGS, c, "HUD theme", null);
            this.addKind(out, ModuleKind.TURT_BUTTONS, c, null, null);
            this.addKind(out, ModuleKind.MODULE_TOASTS, c, null, null);
         }
         case MENUS -> {
            // which screens TurtMod replaces (off = the game's own screen)
            out.add(new Row("Which menus", boolOpt("Main Menu: Use TurtMod Home", () -> c.misc.turtTitleScreen, v -> c.misc.turtTitleScreen = v), null, null));
            out.add(new Row("Which menus", boolOpt("Pause Menu: Use TurtMod Side Panel (off = vanilla layout)", () -> c.misc.turtPauseScreen, v -> c.misc.turtPauseScreen = v), null, null));
            out.add(new Row("Which menus", boolOpt("Pause Menu: TurtMod Buttons + TurtMod Button (vanilla layout)", () -> c.misc.turtPauseButtons, v -> c.misc.turtPauseButtons = v), null, null));
            out.add(new Row("Which menus", boolOpt("Options: Use TurtMod Settings Layout", () -> c.misc.turtOptionsScreen, v -> c.misc.turtOptionsScreen = v), null, null));
            out.add(new Row("Which menus", boolOpt("Multiplayer: Use TurtMod Server Browser", () -> c.misc.turtServerScreen, v -> c.misc.turtServerScreen = v), null, null));
            out.add(new Row("Which menus", boolOpt("Singleplayer: Use TurtMod Worlds Browser", () -> c.misc.shellWorlds, v -> c.misc.shellWorlds = v), null, null));
            out.add(new Row("Which menus", boolOpt("Resource Packs: Use TurtMod Pack Screen", () -> c.misc.turtPackScreen, v -> c.misc.turtPackScreen = v), null, null));
            out.add(new Row("Which menus", boolOpt("Joining A Server: Use TurtMod Join Screen", () -> c.misc.turtJoinScreen, v -> c.misc.turtJoinScreen = v), null, null));
            out.add(new Row("Which menus", boolOpt("Loading Screen: Use TurtMod Style", () -> c.misc.turtLoadingScreen, v -> c.misc.turtLoadingScreen = v), null, null));
            this.addKind(out, ModuleKind.SERVER_TOOLS, c, "Main menu & servers", n -> !isReconnect(n));
            out.add(new Row("TurtMod menu", boolOpt("See-Through Menu On Hand / World Modules (off = it steps away 2 s after a change)",
               () -> c.misc.livePreviewSeeThrough, v -> c.misc.livePreviewSeeThrough = v), null, null));
            out.add(new Row("Worlds", boolOpt("World Thumbnails", () -> c.misc.worldThumbs, v -> c.misc.worldThumbs = v), null, null));
            out.add(new Row("Worlds", action("Delete all TurtMod thumbnails", () -> {
               int n = com.turtmod.utils.WorldThumbs.deleteAll();
               ShellToasts.push(n == 0 ? "No TurtMod thumbnails to delete" : "Deleted " + n + " thumbnail" + (n == 1 ? "" : "s"), 0);
            }), null, null));
            out.add(new Row("Servers", boolOpt("Server Pictures (saved on this PC only)", () -> c.misc.serverPictures, v -> {
               c.misc.serverPictures = v;
               com.turtmod.ui.shell.ShellImages.invalidatePrefix("serverpic:");
            }), null, null));
            out.add(new Row("Servers", action("Delete all server pictures", () -> {
               int n = com.turtmod.utils.WorldThumbs.deleteAllServers();
               ShellToasts.push(n == 0 ? "No server pictures to delete" : "Deleted " + n + " server picture" + (n == 1 ? "" : "s"), 0);
            }), null, null));
            out.add(new Row("Server packs", boolOpt("Keep server packs after leaving (instant rejoin)", () -> c.misc.serverPacksKeep, v -> c.misc.serverPacksKeep = v), null, null));
            out.add(new Row("Server packs", boolOpt("Move or turn off server packs in the pack screen", () -> c.misc.serverPacksUnlock, v -> c.misc.serverPacksUnlock = v), null, null));
            out.add(new Row("Server packs", boolOpt("Skip server packs (some servers still kick you)", () -> c.misc.serverPacksSkip, v -> c.misc.serverPacksSkip = v), null, null));
            this.addKind(out, ModuleKind.RESOURCE_PACKS, c, null, null);
            this.addKind(out, ModuleKind.MENU_BACKGROUND, c, null, null);
         }
         case KEYBINDS -> {
            out.add(new Row("Open", action("All keybinds (search, filters, conflicts)...", () -> this.go(new com.turtmod.config.KeybindsScreen(this))), null, null));
            out.add(new Row("Open", action("Keyboard map...", () -> this.go(new com.turtmod.config.KeyboardMapScreen(this))), null, null));
            out.add(new Row("Open", action("Command keys (chat messages and commands)...", () -> this.go(new com.turtmod.config.CommandKeysScreen(this))), null, null));
            TurtKeys.ComboIndex index = new TurtKeys.ComboIndex();
            for (Map.Entry<String, List<TurtKeys.Entry>> g : TurtKeys.grouped().entrySet()) {
               for (TurtKeys.Entry e : g.getValue()) {
                  TurtKeys.Combo combo = e.get();
                  out.add(new Row(g.getKey(), null, null, new KeyItem(e, combo.bound() ? combo.label() : "None", combo.bound() && !index.conflicts(e, combo).isEmpty())));
               }
            }
         }
         case PROFILES -> {
            for (ProfileManager.Profile pr : ProfileManager.list()) out.add(new Row("Your profiles", null, null, new ProfileItem(pr)));
            this.addKind(out, ModuleKind.PROFILES, c, "Share & manage", null);
         }
         case PERFORMANCE -> {
            out.add(new Row("What each feature costs", null, null, Special.PERF));
            this.addKind(out, ModuleKind.GAME_WINDOW, c, "FPS & window", null);
         }
         case GAMEPLAY -> {
            this.addKind(out, ModuleKind.INVENTORY_MENUS, c, null, null);
            this.addKind(out, ModuleKind.SERVER_TOOLS, c, "Reconnect", TurtMenuScreen::isReconnect);
         }
         case INTEGRATIONS -> this.addKind(out, ModuleKind.DISCORD_RPC, c, null, null);
         case TOOLS -> {
            out.add(new Row("Open", action("Edit HUD...", () -> this.go(new com.turtmod.hud.HudEditorScreen(this))), null, null));
            out.add(new Row("Open", action("Wardrobe (skins and capes)...", () -> this.go(new SkinsScreen(this))), null, null));
            out.add(new Row("Open", action("Screenshot gallery...", () -> this.go(new GalleryScreen(this))), null, null));
            out.add(new Row("Open", action("Mods...", () -> this.go(new ModsScreen(this))), null, null));
            this.addKind(out, ModuleKind.KIT_LOADER, c, null, null);
         }
         case ABOUT -> {
            out.add(new Row("TurtMod", null, null, Special.ABOUT));
            out.add(new Row("TurtMod", action("What's new...", () -> this.go(new WhatsNewScreen(this))), null, null));
            out.add(new Row("TurtMod", action("Show the menu tour again...", () -> {
               this.tourStep = 0;
               this.openSection(null);
               this.section = null;
               lastSection = null;
            }), null, null));
         }
      }
      return out;
   }

   private static final float KEY_H = 18f, PROFILE_H = 28f;

   private float specialHeight(Object sp) {
      if (sp instanceof KeyItem) return KEY_H;
      if (sp instanceof ProfileItem) return PROFILE_H;
      if (sp == Special.PERF) {
         int n = Math.min(12, this.perf().size());
         return 18 + Math.max(1, n) * 11 + 4;
      }
      if (sp == Special.ABOUT) return 44;
      return OPT_H;
   }

   private List<com.turtmod.utils.Guard.Stat> perfCache = new ArrayList<>();
   private long perfAt;

   private List<com.turtmod.utils.Guard.Stat> perf() {
      long now = System.currentTimeMillis();
      if (now - this.perfAt > 500) {
         this.perfAt = now;
         this.perfCache = com.turtmod.utils.Guard.snapshot();
      }
      return this.perfCache;
   }

   private static String micros(double ns) {
      double us = ns / 1000.0;
      return us >= 100 ? String.format(Locale.ROOT, "%.0f", us) : String.format(Locale.ROOT, "%.1f", us);
   }

   private float specialRow(class_332 ctx, int mx, int my, Object sp, float x, float cy, float w) {
      class_327 f = font();
      float h = this.specialHeight(sp);
      boolean hov = mx >= x && mx < x + w && my >= cy && my < cy + h - 2 && this.picker == null && this.palette == null;
      if (sp instanceof KeyItem ki) {
         if (hov) PixelBox.round(ctx, x, cy, w, h - 2, 5, 0x08FFFFFF);
         String lab = ki.label() + (ki.conflict() ? "  !" : "");
         float kw = Math.min(110, Paint.uiWidth(f, lab) + 12);
         Paint.uiText(ctx, f, Paint.uiFit(f, ki.entry().name(), w - kw - 24, 1f), x + 8, cy + 5, TEXT);
         float kx = x + w - kw - 6;
         PixelBox.round(ctx, kx, cy + 2, kw, 13, 4, hov ? SURFACE_2 : SURFACE);
         Paint.uiText(ctx, f, Paint.uiFit(f, lab, kw - 8, 1f), kx + 6, cy + 5, ki.conflict() ? DANGER : ki.label().equals("None") ? FAINT : TEXT);
         this.addHit(new Hit("keyRow", x, cy, w, h - 2, ki.entry()));
         if (hov) this.hoverTip(ki, "Click to change. Right click to unbind." + (ki.conflict() ? " This key is also used by something else." : ""));
      } else if (sp instanceof ProfileItem pi) {
         ProfileManager.Profile act = ProfileManager.active();
         boolean active = act != null && act.id.equals(pi.profile().id);
         PixelBox.box(ctx, x + 4, cy + 1, w - 8, h - 4, active ? Paint.mix(SURFACE, ACCENT, 0.12f) : hov ? SURFACE_2 : SURFACE, active ? ACCENT : LINE);
         ShellIcons.draw(ctx, ShellIcons.USER, x + 12, cy + 6, 10, active ? ACCENT : MUTED);
         Paint.uiText(ctx, f, Paint.uiFit(f, pi.profile().name, w * 0.5f, 1f), x + 28, cy + 4, TEXT);
         int servers = pi.profile().servers == null ? 0 : pi.profile().servers.size();
         String sub = active ? "Active" : "Click to switch";
         if (servers > 0) sub += " \u00b7 auto on " + servers + " server" + (servers == 1 ? "" : "s");
         Paint.uiText(ctx, f, Paint.uiFit(f, sub, w - 40), x + 28, cy + 14, active ? ACCENT : MUTED);
         if (!active) this.addHit(new Hit("profileRow", x + 4, cy + 1, w - 8, h - 4, pi.profile()));
      } else if (sp == Special.PERF) {
         List<com.turtmod.utils.Guard.Stat> st = this.perf();
         PixelBox.round(ctx, x + 4, cy, w - 8, h - 4, 6, SURFACE);
         float cA = x + w - 92, cB = x + w - 48;
         Paint.uiText(ctx, f, "Feature", x + 12, cy + 5, FAINT);
         Paint.uiText(ctx, f, "Avg \u00b5s", cA, cy + 5, FAINT);
         Paint.uiText(ctx, f, "Peak \u00b5s", cB, cy + 5, FAINT);
         float ry = cy + 17;
         if (st.isEmpty()) Paint.uiText(ctx, f, Paint.uiFit(f, "Nothing measured yet. Play for a bit and come back.", w - 24), x + 12, ry + 1, MUTED);
         for (int i = 0; i < Math.min(12, st.size()); i++) {
            com.turtmod.utils.Guard.Stat s = st.get(i);
            int col = s.tripped() ? DANGER : s.avgNs > 200_000 ? 0xFFE7C35A : TEXT;
            Paint.uiTextScaled(ctx, f, Paint.uiFit(f, s.name + (s.tripped() ? " (paused)" : s.errors > 0 ? " (" + s.errors + " errors)" : ""), cA - x - 20), x + 12, ry + 1, 1f, col);
            Paint.uiText(ctx, f, micros(s.avgNs), cA, ry + 1, MUTED);
            Paint.uiText(ctx, f, micros(s.peakNs), cB, ry + 1, MUTED);
            ry += 11;
         }
      } else if (sp == Special.ABOUT) {
         PixelBox.round(ctx, x + 4, cy, w - 8, h - 4, 6, SURFACE);
         TurtModuleIcons.drawItem(ctx, TurtModuleIcons.forModule("Enable TurtMod"), (int) (x + 12), (int) (cy + 11));
         Paint.uiText(ctx, f, "TurtMod " + com.turtmod.utils.UpdateChecker.currentVersion(), x + 34, cy + 7, TEXT);
         Paint.uiText(ctx, f, "Minecraft 1.21.11, Fabric", x + 34, cy + 18, MUTED);
         String upd = com.turtmod.utils.UpdateChecker.newerVersion();
         Paint.uiTextScaled(ctx, f, upd != null ? "Update " + upd + " is on Modrinth" : "No newer version found", x + 34, cy + 29, 1f, upd != null ? ACCENT : FAINT);
      }
      return cy + h;
   }

   // ================================================================== render

   @Override
   public void method_25394(class_332 ctx, int mouseX, int mouseY, float delta) {
      float k = com.turtmod.ui.kit.UiScale.factor();   // our own pixel scale: 1080p = 2 screen px per menu px
      this.uiK = k;
      if (Math.abs(k - 1f) < 1e-4f) {
         this.renderScaled(ctx, mouseX, mouseY, delta);
         return;
      }
      int w0 = this.field_22789, h0 = this.field_22790;
      ctx.method_51448().pushMatrix();
      ctx.method_51448().scale(k, k);
      this.field_22789 = (int) Math.floor(w0 / k);
      this.field_22790 = (int) Math.floor(h0 / k);
      Paint.pxOverride = com.turtmod.ui.kit.UiScale.px();
      try {
         this.renderScaled(ctx, (int) Math.floor(mouseX / k), (int) Math.floor(mouseY / k), delta);
      } finally {
         Paint.pxOverride = 0f;
         this.field_22789 = w0;
         this.field_22790 = h0;
         ctx.method_51448().popMatrix();
      }
   }

   /** GUI units to menu pixels (see {@link com.turtmod.ui.kit.UiScale}); mouse input is divided by it. */
   private float uiK = 1f;

   private class_11909 sc(class_11909 c) {
      return this.uiK == 1f ? c : new class_11909(c.comp_4798() / this.uiK, c.comp_4799() / this.uiK, c.comp_4800());
   }

   private void renderScaled(class_332 ctx, int mouseX, int mouseY, float delta) {
      ShellTheme.refresh();
      this.realMx = mouseX;
      this.realMy = mouseY;
      if (this.palette != null) {   // the palette owns the mouse: nothing underneath hovers
         mouseX = -1000;
         mouseY = -1000;
      }
      long now = System.nanoTime();
      float dt = Math.min((now - this.lastNs) / 1e9f, 0.1f);
      this.frameDt = dt;
      this.lastNs = now;
      this.time += dt;
      this.open = Paint.approach(this.open, 1f, dt, 14f);
      this.pane = Paint.approach(this.pane, this.selected != null ? 1f : 0f, dt, 16f);
      this.listScroll = Paint.approach(this.listScroll, this.listScrollTarget, dt, 18f);
      this.paneScroll = Paint.approach(this.paneScroll, this.paneScrollTarget, dt, 18f);
      this.sideScroll = Paint.approach(this.sideScroll, this.sideScrollTarget, dt, 18f);
      long nowMs = System.currentTimeMillis();
      if (this.flipOpt != null && nowMs > this.flipEnd) this.endFlip();
      if (this.draggingSlider != null && this.peekable()) this.simUntil = nowMs + 6000;   // dragging: keep it playing
      if (com.turtmod.visual.PreviewSim.active() != com.turtmod.visual.PreviewSim.Sim.NONE
         && (this.selected == null || this.selected.kind() != this.simKind)) {   // another page: end it now
         this.endFlip();
         com.turtmod.visual.PreviewSim.stop();
      }
      boolean peeking = this.wantPeek();
      this.peek = Paint.approach(this.peek, peeking ? 1f : 0f, dt, 18f);
      if (!peeking && System.currentTimeMillis() > this.simUntil && com.turtmod.visual.PreviewSim.active() != com.turtmod.visual.PreviewSim.Sim.NONE) com.turtmod.visual.PreviewSim.stop();
      if (this.peek > 0.5f && peeking) {   // the menu steps away: your real game + the faked situation, and the setting
         com.turtmod.visual.PreviewSim.tick();
         this.drawSimOverlay(ctx);
         this.drawPeekBar(ctx);
         return;
      }
      this.hits.clear();
      if (this.devModule != null) {
         MenuModules.Module dm = this.devModule;
         this.devModule = null;
         this.openModule(dm);
      }

      int sw = this.field_22789, sh = this.field_22790;
      // one big panel (sidebar + content), like a desktop app window; sizes are menu pixels (UiScale)
      this.pw = com.turtmod.ui.kit.PanelSize.w(sw);
      this.ph = com.turtmod.ui.kit.PanelSize.h(sh);
      this.px = Math.round((sw - this.pw) / 2f);
      this.py = Math.round((sh - this.ph) / 2f + com.turtmod.ui.Motion.slide((1f - this.open) * 6f));
      boolean live = !this.dock && (this.liveWorld() || this.seeThrough());
      if (this.dock) {   // docked: right edge, full height, narrow
         this.pw = Math.min(sw - 16, Math.max(260, Math.min(320, Math.round(sw * 0.34f))));
         this.ph = sh - 16;
         this.px = sw - this.pw - 8 + Math.round(com.turtmod.ui.Motion.slide((1f - this.open) * 14f));
         this.py = 8;
      }   // see-through: slide left so the hand + world show on the right
      this.aside = Paint.approach(this.aside, live ? 1f : 0f, dt, 10f);
      if (live) com.turtmod.visual.FullbrightFeature.markLivePreview();   // lightmap keeps updating while paused
      if (this.aside > 0.001f) {   // slide to the left edge, narrower, so the world shows on the right
         float asideW = Math.min(this.pw, Math.max(360, sw * 0.58f));
         this.pw = Math.round(this.pw + (asideW - this.pw) * this.aside);
         this.px = Math.round(this.px + (Math.min(8, (sw - this.pw) / 2f) - this.px) * this.aside);
      }

      float a = this.open;
      boolean clear = this.seeThrough();
      if (clear) {   // see-through: fake situation plays behind a light panel, its setting shown on the open side
         com.turtmod.visual.PreviewSim.tick();
         this.drawSimOverlay(ctx);
         if (this.draggingSlider != null || nowMs < this.afterUntil) this.drawPeekBar(ctx, (px + pw + sw) / 2f, this.draggingSlider != null ? null : this.flipOpt != null ? "Before" : "After");
      }
      PixelBox.box(ctx, px, py, pw, ph, Paint.alpha(PANEL, a * (clear && !com.turtmod.ui.kit.Tokens.seeThrough() ? 0.45f : 1f)), LINE);

      float sbW = this.dock ? 0 : pw < 560 ? 40 : 172;   // narrow: icon rail; docked: none
      if (sbW > 0) this.drawSidebar(ctx, mouseX, mouseY, px + 1, py + 1, sbW, ph - 2);
      float cx0 = px + 1 + sbW, cw = pw - 2 - sbW;
      this.drawHeader(ctx, mouseX, mouseY, cx0, py + 1, cw);
      boolean searching = !this.query.trim().isEmpty();
      float bodyY = py + 1 + HEADER_H;
      if (this.section == null && this.selected == null) {
         this.drawTabs(ctx, mouseX, mouseY, cx0 + 14, bodyY, cw - 28);
         bodyY += 24;
      }
      float bodyH = py + ph - 1 - bodyY;
      if (this.section != null && !searching) {
         float slide = com.turtmod.ui.Motion.slide((1f - this.pane) * 10f);
         this.drawPane(ctx, mouseX, mouseY, cx0 + 4 + slide, bodyY, cw - 10, bodyH);
      } else {
         float paneW = this.selected != null ? cw : 0;   // the module page takes the whole content area (back arrow returns)
         this.listX = cx0;
         this.listW = cw - paneW;
         if (this.listW > 1) this.drawList(ctx, mouseX, mouseY, cx0, bodyY, this.listW, bodyH);
         if (this.selected != null) {
            float slide = com.turtmod.ui.Motion.slide((1f - this.pane) * 14f);
            this.drawPane(ctx, mouseX, mouseY, cx0 + 4 + this.listW + slide, bodyY, paneW - 10, bodyH);
         }
      }
      ShellToasts.render(ctx, font(), cx0 + cw / 2f, py + ph - 14);
      this.drawTip(ctx, mouseX, mouseY, sw, sh);

      if (this.picker != null) {
         ctx.method_25294(0, 0, sw, sh, 0x88000000);
         this.picker.render(ctx, font(), sw, sh, mouseX, mouseY);
      }
      if (this.dragRow != null) {   // where the dragged module will land
         Hit t = this.dropTarget(this.dragMouseX, this.dragMouseY);
         Hit last = null;
         for (Hit h : this.hits) if (h.kind().equals("row")) last = h;
         Hit at = t != null ? t : last;
         if (at != null) {   // a bar where the card will land
            float bx = t != null ? at.x() - 5 : at.x() + at.w() + 3;
            PixelBox.shape(ctx, bx, at.y(), 2, at.h(), 0, ACCENT);
         }
         String lab = this.dragRow.title();
         PixelBox.round(ctx, mouseX + 8, mouseY - 6, Paint.uiWidth(font(), lab) + 10, 13, 4, 0xF0121519);
         Paint.uiText(ctx, font(), lab, mouseX + 13, mouseY - 3, TEXT);
      }
      if (this.bellOpen) this.drawBell(ctx, mouseX, mouseY);
      if (this.tourStep >= 0) this.drawTour(ctx, mouseX, mouseY, sw, sh);
      if (this.palette != null) {
         this.palette.render(ctx, font(), sw, sh, this.realMx, this.realMy);
         if (this.palette.closed()) this.palette = null;
      }
   }

   private int realMx, realMy;

   /** Dev smoke tests only: "menu", "menu:SECTION", "search:text", "palette", "tab:Name". */
   public static class_437 devScreen(class_437 parent, String cmd) {
      if (cmd.equals("classic")) {   // dev: vanilla title screen, as after "Classic menu"
         com.turtmod.ui.shell.home.HomeScreen.classicSession = true;
         return new net.minecraft.class_442();
      }
      if (cmd.equals("style")) return new com.turtmod.ui.kit.StyleGuideScreen(parent);
      if (cmd.equals("xhair")) return new com.turtmod.visual.CrosshairEditorScreen(parent);
      if (cmd.startsWith("xhair:")) {   // dev: open on one layer, e.g. xhair:SHIELD
         com.turtmod.visual.CrosshairEditorScreen e = new com.turtmod.visual.CrosshairEditorScreen(parent);
         try {
            java.lang.reflect.Field lf = e.getClass().getDeclaredField("layer");
            lf.setAccessible(true);
            lf.set(e, com.turtmod.visual.PixelCrosshair.Layer.valueOf(cmd.substring(6)));
            java.lang.reflect.Method m = e.getClass().getDeclaredMethod("load");
            m.setAccessible(true);
            m.invoke(e);
         } catch (ReflectiveOperationException ignored) {
         }
         return e;
      }
      if (cmd.equals("hitboxes")) return new com.turtmod.hud.HitboxColorsScreen(parent);
      if (cmd.equals("addserver")) return new net.minecraft.class_422(parent, net.minecraft.class_2561.method_43470("Add Server"), b -> {}, new net.minecraft.class_642("Minecraft Server", "", net.minecraft.class_642.class_8678.field_45611));
      if (cmd.equals("direct")) return new net.minecraft.class_420(parent, b -> {}, new net.minecraft.class_642("", "", net.minecraft.class_642.class_8678.field_45611));
      if (cmd.equals("skins")) return new SkinsScreen(parent);
      if (cmd.equals("gallery")) return new GalleryScreen(parent);
      if (cmd.startsWith("wizard")) return new SetupWizardScreen(parent).at(cmd.length() > 7 ? Integer.parseInt(cmd.substring(7)) : 0);
      if (cmd.equals("whatsnew")) return new WhatsNewScreen(parent);
      if (cmd.equals("mods")) return new ModsScreen(parent);
      if (cmd.equals("keymap")) return new com.turtmod.config.KeyboardMapScreen(parent);
      if (cmd.equals("keys")) return new com.turtmod.config.KeybindsScreen(parent);
      if (cmd.equals("profiles")) return new ProfilesScreen(parent);
      if (cmd.equals("f3order")) return new com.turtmod.config.CleanF3OrderScreen(parent);
      if (cmd.startsWith("modcfg:")) {   // dev: another mod's settings screen (same finder as the Mods page)
         class_437 cs = ModConfigScreens.open(cmd.substring(7), parent);
         if (cs != null) return cs;
      }
      if (cmd.equals("pause")) return new net.minecraft.class_433(true);   // swapped to TurtPauseScreen like the real Esc
      if (cmd.startsWith("dock")) {   // dev: the HUD editor with Keystrokes' settings docked on the right
         return TurtMenuScreen.docked(new com.turtmod.hud.HudEditorScreen(parent), com.turtmod.config.TurtModConfigScreenFactory.ModuleKind.KEYSTROKES);
      }
      if (cmd.startsWith("options")) {   // dev: options / options:N = TurtMod Settings on page N
         TurtOptionsScreen os = new TurtOptionsScreen(new net.minecraft.class_429(parent, net.minecraft.class_310.method_1551().field_1690));
         if (cmd.length() > 8) os.devPage = Integer.parseInt(cmd.substring(8));
         return os;
      }
      if (cmd.startsWith("style:")) {   // dev: style:0 pixel / style:1 smooth, then the menu
         com.turtmod.TurtModClient.getConfig().misc.uiStyle = Integer.parseInt(cmd.substring(6));
         return new TurtMenuScreen(parent);
      }
      if (cmd.startsWith("themeN:")) {   // dev: themeN:INDEX, then the menu
         com.turtmod.TurtModClient.getConfig().misc.uiTheme = Integer.parseInt(cmd.substring(7));
         return new TurtMenuScreen(parent);
      }
      if (cmd.startsWith("theme:")) {   // dev: theme:dark / theme:paper, then the style guide
         com.turtmod.TurtModClient.getConfig().misc.uiTheme = cmd.endsWith("paper") ? 1 : 0;
         return new com.turtmod.ui.kit.StyleGuideScreen(parent);
      }
      if (cmd.equals("editor")) return new com.turtmod.hud.HudEditorScreen(parent);
      if (cmd.startsWith("editor:")) {   // dev: editor:lib (Add HUD library) / editor:ctx (right-click menu)
         com.turtmod.hud.HudEditorScreen e = new com.turtmod.hud.HudEditorScreen(parent);
         e.devOpen(cmd.substring(7));
         return e;
      }
      if (cmd.equals("home")) return new com.turtmod.ui.shell.home.HomeScreen();
      if (cmd.equals("play")) return new TurtServersScreen(new com.turtmod.ui.shell.home.HomeScreen());
      if (cmd.equals("worlds")) return new com.turtmod.ui.shell.worlds.WorldsScreen(new com.turtmod.ui.shell.home.HomeScreen());
      if (cmd.equals("home:crash")) {
         com.turtmod.ui.shell.home.HomeScreen.devCrash = true;
         return new com.turtmod.ui.shell.home.HomeScreen();
      }
      if (cmd.equals("title")) return new net.minecraft.class_442();
      if (cmd.equals("crash:play")) {
         com.turtmod.ui.shell.ShellScreen.devCrash = "TurtServersScreen";
         return new net.minecraft.class_500(new com.turtmod.ui.shell.home.HomeScreen());
      }
      if (cmd.equals("crash:worlds")) {
         com.turtmod.ui.shell.ShellScreen.devCrash = "WorldsScreen";
         return new net.minecraft.class_526(new com.turtmod.ui.shell.home.HomeScreen());
      }
      if (cmd.equals("quick")) return new QuickSearchScreen();
      if (cmd.equals("homepal")) {
         com.turtmod.ui.shell.ShellScreen.devPalette = true;
         return new com.turtmod.ui.shell.home.HomeScreen();
      }
      if (cmd.equals("mp")) return new net.minecraft.class_500(new net.minecraft.class_442());   // through the swap
      if (cmd.equals("sp")) return new net.minecraft.class_526(new net.minecraft.class_442());
      return devOpen(parent, cmd);
   }

   public static TurtMenuScreen devOpen(class_437 parent, String cmd) {
      TurtMenuScreen s = new TurtMenuScreen(parent instanceof TurtMenuScreen t ? t.parent : parent);
      if (cmd.startsWith("menu:")) {
         s.section = Section.valueOf(cmd.substring(5).trim());
      } else if (cmd.startsWith("search:")) {
         s.section = null;
         s.query = cmd.substring(7);
      } else if (cmd.startsWith("tab:")) {
         s.section = null;
         s.tab = cmd.substring(4).trim();
      } else if (cmd.equals("palette")) {
         s.devPalette = true;
      } else if (cmd.startsWith("module:")) {   // dev: open one module's page
         s.section = null;
         for (MenuModules.Module m : MenuModules.all()) {
            if (m.title().equalsIgnoreCase(cmd.substring(7).trim())) s.devModule = m;
         }
      }
      return s;
   }

   private boolean devPalette;
   private MenuModules.Module devModule;

   /** Ctrl+K: one search over modules, their settings, General sections and places to go. */
   private void openPalette() {
      List<ShellPalette.Source> src = new ArrayList<>();
      String[][] places = {
         {"Edit HUD", "Move and resize everything on screen", "hud editor move"},
         {"All keybinds", "Search, filters and conflicts", "keys keybinds hotkeys"},
         {"Wardrobe", "Skins and capes", "skins capes wardrobe"},
         {"Screenshot gallery", "Your screenshots", "gallery screenshots pictures"},
         {"Mods", "Every mod you have installed", "mods modlist"},
         {"Run setup again", "Theme, accent, screens, a few modules, keys", "setup wizard first launch welcome start"}};
      src.add((q, out) -> {
         for (int i = 0; i < places.length; i++) {
            String[] pl = places[i];
            float sc;
            if (q.isEmpty()) sc = -i;
            else {
               MenuSearch.Result r = MenuSearch.score(new MenuSearch.Entry(pl[0], pl[0], pl[1] + " " + pl[2], List.of()), q);
               if (r == null) continue;
               sc = r.score();
            }
            final int k = i;
            out.add(new ShellPalette.Item("Go to", pl[0], pl[1], ShellIcons.PLAY, sc, () -> {
               switch (k) {
                  case 0 -> this.go(new com.turtmod.hud.HudEditorScreen(this));
                  case 1 -> this.go(new com.turtmod.config.KeybindsScreen(this));
                  case 2 -> this.go(new SkinsScreen(this));
                  case 3 -> this.go(new GalleryScreen(this));
                  case 5 -> this.go(new SetupWizardScreen(this));
                  default -> this.go(new ModsScreen(this));
               }
            }));
         }
      });
      src.add((q, out) -> {
         for (Section s : Section.values()) {
            float sc;
            String via = "";
            if (q.isEmpty()) sc = -s.ordinal();
            else {
               MenuSearch.Result r = MenuSearch.score(this.sectionEntry(s), q);
               if (r == null) continue;
               sc = r.score();
               via = r.setting();
            }
            final String v = via;
            out.add(new ShellPalette.Item("General", s.title, v.isEmpty() ? s.desc : "Setting: " + v, s.icon, sc, () -> {
               this.query = "";
               this.rebuildList();
               this.openSection(s);
               this.focus(v);
            }));
         }
      });
      src.add((q, out) -> {
         if (q.isEmpty()) return;
         for (MenuModules.Module m : MenuModules.all()) {
            if (m.general()) continue;
            MenuSearch.Result r = MenuSearch.score(this.searchEntry(m), q);
            if (r == null) continue;
            out.add(new ShellPalette.Item("Modules", m.title(), r.setting().isEmpty() ? m.about() : "Setting: " + r.setting(), tabIcon(m.tab()), r.score(), () -> {
               this.query = "";
               this.rebuildList();
               this.openModule(m);
               this.focus(r.setting());
            }));
         }
      });
      com.turtmod.ui.shell.ShellCommands.addAll(src, this, false);
      this.palette = new ShellPalette(src);
   }

   private void focus(String setting) {
      if (setting == null || setting.isEmpty()) return;
      this.focusSetting = setting;
      this.focusScrollPending = true;
      this.focusAt = this.time;
   }

   static String[] tabIcon(String tab) {
      return switch (tab) {
         case "Visual" -> ShellIcons.EYE;
         case "HUD" -> ShellIcons.HUD;
         case "Combat" -> ShellIcons.SWORD;
         case "Utility" -> ShellIcons.WRENCH;
         case "Favourites" -> ShellIcons.STAR;
         case "Hidden" -> ShellIcons.EYE_OFF;
         default -> ShellIcons.ALL;
      };
   }

   /** Height of the content header (back / forward, page title, filter, switch, close). */
   private static final float HEADER_H = 36f;
   /** Sidebar groups the player folded away (kept while the game runs). */
   private static final java.util.Set<String> FOLDED = new java.util.HashSet<>();
   private static final Section[] SIDE_TOP = {Section.KEYBINDS, Section.PROFILES};
   private static final Section[] SIDE_TURT = {Section.APPEARANCE, Section.MENUS, Section.PERFORMANCE, Section.GAMEPLAY, Section.INTEGRATIONS, Section.TOOLS, Section.ABOUT};
   private boolean showPreview;
   private MenuModules.Module fwdModule;
   private Section fwdSection;

   /** The sidebar: wordmark, Search (Ctrl K), two foldable groups of places, then Edit HUD and the account card. */
   private void drawSidebar(class_332 ctx, int mx, int my, float x, float y, float w, float h) {
      class_327 f = font();
      Tokens t = Tokens.cur();
      boolean rail = w < 60;
      PixelBox.shape(ctx, x, y, w - 1, h, 0, t.chrome);
      Paint.rect(ctx, x + w - 1, y, 1, h, LINE);
      boolean searching = !this.query.trim().isEmpty();

      // wordmark (same height as the content header)
      float bx = rail ? x + (w - 1 - 16) / 2f : x + 14;
      PixelBox.logo(ctx, bx, y + 9, 17, 1f);
      if (!rail) Kit.drawHeading(ctx, f, "TurtMod", x + 36, y + 11, 2, ACCENT);

      // Search row: opens the Ctrl K palette
      float cy = y + HEADER_H + 2;
      this.navItem(ctx, mx, my, x, cy, w, ShellIcons.SEARCH, "Search", null, false, "palette", null, y, y + h, rail ? null : "Ctrl K");
      cy += 26;

      float bottomH = rail ? 26 : 62;
      float top = cy, bottom = y + h - bottomH;
      ctx.method_44379((int) x, (int) top, (int) (x + w - 1), (int) bottom);
      this.clipTop = top;
      this.clipBottom = bottom;
      cy -= this.sideScroll;
      cy = this.navGroup(ctx, mx, my, x, cy, w, "Mods & options", rail);
      if (!FOLDED.contains("Mods & options")) {
         boolean onList = this.section == null;
         this.navItem(ctx, mx, my, x, cy, w, ShellIcons.ALL, "Modules", String.valueOf(this.tabCounts.getOrDefault("All", 0)), onList && !searching, "tab", this.tab, top, bottom, null);
         cy += 24;
         for (Section s : SIDE_TOP) {
            this.navItem(ctx, mx, my, x, cy, w, s.icon, s.title, null, !searching && this.section == s, "section", s, top, bottom, null);
            cy += 24;
         }
      }
      cy += 8;
      cy = this.navGroup(ctx, mx, my, x, cy, w, "TurtMod", rail);
      if (!FOLDED.contains("TurtMod")) {
         for (Section s : SIDE_TURT) {
            this.navItem(ctx, mx, my, x, cy, w, s.icon, s.title, null, !searching && this.section == s, "section", s, top, bottom, null);
            cy += 24;
         }
      }
      float contentH = cy + this.sideScroll - top + 4;
      this.sideMax = Math.max(0, contentH - (bottom - top));
      this.sideScrollTarget = Math.max(0, Math.min(this.sideScrollTarget, this.sideMax));
      this.clipTop = -1e9f;
      this.clipBottom = 1e9f;
      this.hits.add(new Hit("sideArea", x, top, w, bottom - top, null));
      scrollFade(ctx, x, top, w - 1, bottom - top, this.sideScroll, this.sideMax, t.chrome);
      ctx.method_44380();
      this.scrollbar(ctx, x + w - 5, top, bottom - top, this.sideScroll, this.sideMax, contentH);

      // bottom: Edit HUD, then the account card
      Paint.rect(ctx, x, bottom, w - 1, 1, LINE);
      this.navItem(ctx, mx, my, x, bottom + 4, w, ShellIcons.HUD, "Edit HUD", null, false, "hud", null, y, y + h, null);
      if (!rail) {
         float ay = bottom + 30;
         try {
            net.minecraft.class_8685 skin = com.turtmod.cosmetics.SkinPreviewButton.currentSkin();
            if (skin != null) net.minecraft.class_7532.method_44445(ctx, skin.comp_1626().comp_3627(), Math.round(x + 16), Math.round(ay + 4), 16, true, false, -1);
         } catch (RuntimeException ignored) {
         }
         String name = this.field_22787 != null ? this.field_22787.method_1548().method_1676() : "Player";
         Paint.uiText(ctx, f, Paint.uiFit(f, name, w - 70), x + 38, ay + 4, TEXT);
         // bell: what happened lately (toasts you may have missed)
         float bx2 = x + w - 26, by2 = ay + 4;
         boolean bh = mx >= bx2 - 3 && mx < bx2 + 15 && my >= by2 - 3 && my < by2 + 15;
         if (bh || this.bellOpen) PixelBox.shape(ctx, bx2 - 3, by2 - 3, 18, 18, 0, t.hover);
         ShellIcons.drawCode(ctx, ShellIcons.BELL, bx2, by2, 12, bh || this.bellOpen ? TEXT : MUTED);
         if (com.turtmod.ui.shell.ShellToasts.unread() > 0) {
            PixelBox.shape(ctx, bx2 + 8, by2 - 2, 5, 5, 0, Paint.alpha(ACCENT, 0.35f));
            PixelBox.shape(ctx, bx2 + 9, by2 - 1, 3, 3, 0, ACCENT);
         }
         this.hits.add(new Hit("bell", bx2 - 3, by2 - 3, 18, 18, null));
         if (bh) this.hoverTip("bell", "Notifications");
         this.bellX = bx2;
         this.bellY = by2;
         String update = com.turtmod.utils.UpdateChecker.newerVersion();
         boolean justSaved = System.currentTimeMillis() - this.savedAt < 2000;
         String sub = update != null ? "Update " + update + " ready" : justSaved ? "Saved" : "TurtMod " + this.onSummary();
         Paint.uiText(ctx, f, Paint.uiFit(f, sub, w - 70), x + 38, ay + 14, update != null || justSaved ? ACCENT : FAINT);
      }
   }

   /** "12 of 40 on", counted 4x a second (round 12 JFR: not every frame). */
   private String onSummary() {
      long nowMs = System.currentTimeMillis();
      if (nowMs - this.countAt > 250) {
         this.countAt = nowMs;
         int on0 = 0, total0 = 0;
         for (MenuModules.Module m : MenuModules.all()) {
            if (m.hasSwitch() && !m.general()) {
               total0++;
               if (m.isOn()) on0++;
            }
         }
         this.countOn = on0;
         this.countTotal = total0;
      }
      return this.countOn + " of " + this.countTotal + " on";
   }

   /** A small muted group label with a fold chevron; returns the y under it. */
   private float navGroup(class_332 ctx, int mx, int my, float x, float cy, float w, String label, boolean rail) {
      if (rail) {
         Paint.rect(ctx, x + 10, cy + 6, w - 21, 1, LINE);
         return cy + 12;
      }
      class_327 f = font();
      boolean hov = mx >= x + 8 && mx < x + w - 9 && my >= cy && my < cy + 16 && my >= this.clipTop && my < this.clipBottom;
      Paint.uiText(ctx, f, label, x + 16, cy + 5, hov ? MUTED : FAINT);
      ShellIcons.draw(ctx, FOLDED.contains(label) ? ShellIcons.CHEV_RIGHT : ShellIcons.DOWN, x + w - 26, cy + 2, 12, hov ? MUTED : FAINT);
      this.addHit(new Hit("navGroup", x + 8, cy, w - 17, 16, label));
      return cy + 18;
   }

   /** One sidebar row: outline icon + label; selected = solid accent bar with dark ink, hover = a light wash. */
   private void navItem(class_332 ctx, int mx, int my, float x, float cy, float w, String[] icon, String label, String count,
                        boolean active, String kind, Object payload, float clipTop, float clipBottom, String chip) {
      class_327 f = font();
      Tokens t = Tokens.cur();
      boolean rail = w < 60;
      float rx = x + 8, rw = w - 17, ih = 22;
      if (rail) {
         rx = x + 4;
         rw = w - 9;
      }
      boolean hov = mx >= rx && mx < rx + rw && my >= cy && my < cy + ih && my >= clipTop && my < clipBottom && this.picker == null;
      if (active) PixelBox.shape(ctx, rx, cy, rw, ih, 0, ACCENT);
      else if (hov) PixelBox.shape(ctx, rx, cy, rw, ih, 0, t.hover);
      int col = active ? ACCENT_INK : hov ? TEXT : Paint.mix(MUTED, TEXT, 0.35f);
      if (rail) {
         ShellIcons.draw(ctx, icon, rx + (rw - 12) / 2f, cy + 5, 12, col);
         if (hov) this.hoverTip("side:" + label, label);
      } else {
         ShellIcons.draw(ctx, icon, rx + 6, cy + 5, 12, col);
         float right = rx + rw - 6;
         if (chip != null) {   // key hint, e.g. Ctrl K
            float cw = Paint.uiWidth(f, chip) + 8;
            right -= cw;
            PixelBox.box(ctx, right, cy + 4, cw, 14, Paint.alpha(t.well, 0.6f), LINE);
            Paint.uiText(ctx, f, chip, right + 4, cy + 7, FAINT);
            right -= 4;
         } else if (count != null) {
            float cw = Paint.uiWidth(f, count);
            right -= cw;
            Paint.uiText(ctx, f, count, right, cy + 8, active ? Paint.alpha(ACCENT_INK, 0.7f) : FAINT);
            right -= 6;
         }
         Paint.uiText(ctx, f, Paint.uiFit(f, label, right - (rx + 24)), rx + 24, cy + 8, col);
      }
      this.addHit(new Hit(kind, rx, cy, rw, ih, payload));
   }

   // ── first-open tour (like the HUD editor's): a few steps that spotlight the real parts of the menu ──
   private int tourStep = -1;
   private float[] tourBtn = new float[8];
   private static final String[][] TOUR = {
      {null, "Welcome to TurtMod", "Everything lives in this menu. Right Shift opens it, and \\ opens a quick search over the game."},
      {"search", "Search", "Just type: \"bright\", \"hitbox\", \"lag\"... Small typos are fine, and a result opens right at that setting."},
      {"side", "Sidebar", "Modules, keybinds and profiles sit on top. TurtMod settings (appearance, menus, performance, tools) sit below. Click a group name to fold it."},
      {"row", "Modules", "Click a tile to see its settings. The name bar under it is the switch: green means on. Everything starts off."},
      {"hud", "Editor and more", "Edit HUD moves and resizes everything on screen. Ctrl+K searches everything, and Tools has the wardrobe, gallery and mods."}};

   private void endTour() {
      this.tourStep = -1;
      if (cfg() != null) {
         cfg().misc.menuTourSeen = true;
         this.save();
      }
   }

   /** The first hit of a kind drawn this frame, or null. */
   private Hit firstHit(String kind) {
      for (Hit h : this.hits) if (h.kind().equals(kind)) return h;
      return null;
   }

   private void drawTour(class_332 ctx, int mx, int my, int sw, int sh) {
      class_327 f = font();
      String[] st = TOUR[this.tourStep];
      float hx = -1, hy = 0, hw = 0, hh = 0;
      if (st[0] != null) {
         Hit h = this.firstHit(st[0]);
         if (st[0].equals("side")) {   // the whole sidebar
            Hit side = this.firstHit("sideArea");
            if (side != null) { hx = side.x(); hy = side.y(); hw = side.w(); hh = side.h(); }
         } else if (st[0].equals("hud")) {   // the footer buttons
            if (h != null) { hx = h.x(); hy = h.y(); hw = h.w(); hh = h.h(); }
         } else if (h != null) {
            hx = h.x(); hy = h.y(); hw = h.w(); hh = h.h();
         }
      }
      int dim = 0xA0000000;
      if (hx < 0) {
         ctx.method_25294(0, 0, sw, sh, dim);
      } else {   // darken everything except the spotlight
         float p = 4;
         int x0 = Math.round(hx - p), y0 = Math.round(hy - p), x1 = Math.round(hx + hw + p), y1 = Math.round(hy + hh + p);
         ctx.method_25294(0, 0, sw, y0, dim);
         ctx.method_25294(0, y1, sw, sh, dim);
         ctx.method_25294(0, y0, x0, y1, dim);
         ctx.method_25294(x1, y0, sw, y1, dim);
         ctx.method_25294(x0, y0, x1, y0 + 1, ACCENT);   // accent outline around the spotlight
         ctx.method_25294(x0, y1 - 1, x1, y1, ACCENT);
         ctx.method_25294(x0, y0, x0 + 1, y1, ACCENT);
         ctx.method_25294(x1 - 1, y0, x1, y1, ACCENT);
      }
      float cw = Math.min(250, sw - 24);
      java.util.List<net.minecraft.class_5481> lines = f.method_1728(Paint.ui(st[2]), (int) (cw - 20));
      float ch = 40 + lines.size() * 10 + 18;
      float cx = (sw - cw) / 2f, cy;
      if (hx < 0) cy = (sh - ch) / 2f;
      else cy = hy + hh + 10 + ch < sh - 6 ? hy + hh + 10 : Math.max(6, hy - ch - 10);
      Paint.shadow(ctx, cx, cy, cw, ch, 8, 8, 0xFF000000);
      PixelBox.round(ctx, cx, cy, cw, ch, 8, 0xF8121519);
      Paint.uiText(ctx, f, (this.tourStep + 1) + " / " + TOUR.length, cx + 10, cy + 9, FAINT);
      Paint.uiText(ctx, f, st[1], cx + 10, cy + 22, TEXT);
      float ly = cy + 36;
      for (net.minecraft.class_5481 l : lines) {
         ctx.method_51430(f, l, Math.round(cx + 10), Math.round(ly), MUTED, false);
         ly += 10;
      }
      String next = this.tourStep == TOUR.length - 1 ? "Got it" : "Next";
      float bw = Paint.uiWidth(f, next) + 14, bx = cx + cw - bw - 8, by = cy + ch - 21;
      boolean hov = mx >= bx && mx < bx + bw && my >= by && my < by + 15;
      PixelBox.round(ctx, bx, by, bw, 15, 4, hov ? Paint.mix(ACCENT, 0xFFFFFFFF, 0.07f) : ACCENT);
      Paint.uiText(ctx, f, next, bx + 7, by + 4, ACCENT_INK);
      if (this.tourStep < TOUR.length - 1) Paint.uiText(ctx, f, "Skip (Esc)", cx + 10, by + 4, FAINT);
   }

   /** Content header: back / forward, the page title (2x), then filter field, TurtMod switch and close on the right. */
   private void drawHeader(class_332 ctx, int mx, int my, float x, float y, float w) {
      class_327 f = font();
      Tokens t = Tokens.cur();
      float cy = y + 10;
      boolean canBack = this.selected != null || this.section != null || !this.query.isEmpty();
      boolean canFwd = !canBack && (this.fwdModule != null || this.fwdSection != null);
      if (this.dock) {   // docked over the HUD editor: back to the editor, the module's name, close
         this.iconButton(ctx, mx, my, x + 12, cy, ShellIcons.CHEV_LEFT, true, "navBack");
         this.iconButton(ctx, mx, my, x + w - 28, cy, ShellIcons.CLOSE, true, "navBack");
         String title = this.selected != null ? this.selected.title() : "Settings";
         Kit.drawHeading(ctx, f, Paint.uiFit(f, title, (w - 76) / 2f), x + 32, cy + 1, 2, TEXT);
         return;
      }
      this.iconButton(ctx, mx, my, x + 12, cy, ShellIcons.CHEV_LEFT, canBack, "navBack");
      this.iconButton(ctx, mx, my, x + 30, cy, ShellIcons.CHEV_RIGHT, canFwd, "navFwd");

      // right side: close, master switch, filter field
      float rx = x + w - 12 - 16;
      this.iconButton(ctx, mx, my, rx, cy, ShellIcons.CLOSE, true, "close");
      TurtModConfig c = cfg();
      boolean master = c != null && c.misc.enabled;
      rx -= 10 + 30;
      IOToggle.draw(ctx, f, "master", rx, cy + 1, master, Kit.state(mx, my, rx, cy + 1, 30, 14, true));
      this.hits.add(new Hit("master", rx - 2, cy - 1, 34, 18, null));
      if (mx >= rx && mx < rx + 30 && my >= cy && my < cy + 16) this.hoverTip("master", master ? "TurtMod is on. Click to turn every module off at once." : "TurtMod is off. Click to turn it back on.");
      float fw = Math.max(90, Math.min(170, w * 0.3f));
      rx -= 10 + fw;
      boolean page = this.onPage();
      String fq = page ? this.pageQuery : this.query;
      boolean hasQuery = !this.query.isEmpty();
      boolean hasField = !fq.isEmpty();
      PixelBox.box(ctx, rx, cy, fw, 16, t.well, hasField ? ACCENT : t.lineStrong);
      ShellIcons.draw(ctx, ShellIcons.SEARCH, rx + 4, cy + 2, 12, hasField ? TEXT : FAINT);
      String shown = hasField ? fq + (com.turtmod.ui.Motion.caretOn() ? "_" : "") : page ? "Filter settings" : "Filter modules";
      Paint.uiText(ctx, f, Paint.uiFit(f, shown, fw - 24), rx + 19, cy + 4, hasQuery ? TEXT : FAINT);
      this.hits.add(new Hit("search", rx, cy, fw, 16, null));

      // title, 2x, fitted between the arrows and the filter field
      String title = hasQuery ? "Search" : this.selected != null ? this.selected.title() : this.section != null ? this.section.title : "Modules";
      float tx = x + 54, maxW = (rx - 12 - tx) / 2f;
      Kit.drawHeading(ctx, f, Paint.uiFit(f, title, maxW), tx, cy + 1, 2, TEXT);
   }

   /** A 16x16 ghost icon button (hover = light wash); disabled ones are faint and record no hit. */
   private void iconButton(class_332 ctx, int mx, int my, float x, float y, String[] icon, boolean enabled, String kind) {
      Tokens t = Tokens.cur();
      boolean hov = enabled && mx >= x && mx < x + 16 && my >= y && my < y + 16 && this.picker == null;
      if (hov) PixelBox.shape(ctx, x, y, 16, 16, 0, t.hover);
      ShellIcons.draw(ctx, icon, x + 2, y + 2, 12, !enabled ? Paint.alpha(FAINT, 0.5f) : hov ? TEXT : MUTED);
      if (enabled) this.hits.add(new Hit(kind, x, y, 16, 16, null));
   }

   /** Category tabs over the module grid: name + count, accent underline on the open one; Reset all on the right. */
   private void drawTabs(class_332 ctx, int mx, int my, float x, float y, float w) {
      class_327 f = font();
      boolean searching = !this.query.trim().isEmpty();
      boolean armed = this.resetArmedAt > 0 && System.currentTimeMillis() - this.resetArmedAt < 3000;
      String resetLabel = armed ? "Click again to reset" : "Reset all";
      float resetW = Paint.uiWidth(f, resetLabel);
      float tx = x;
      for (String tb : MenuModules.TABS) {
         boolean active = !searching && tb.equals(this.tab);
         String cnt = String.valueOf(this.tabCounts.getOrDefault(tb, 0));
         float lw = Paint.uiWidth(f, tb), nw = Paint.uiWidth(f, cnt), iw = lw + 4 + nw;
         if (tx + iw > x + w - resetW - 16) break;
         boolean hov = mx >= tx - 4 && mx < tx + iw + 4 && my >= y && my < y + 18 && this.picker == null;
         Paint.uiText(ctx, f, tb, tx, y + 5, active ? TEXT : hov ? Paint.mix(MUTED, TEXT, 0.6f) : MUTED);
         Paint.uiText(ctx, f, cnt, tx + lw + 4, y + 5, FAINT);
         if (active) Paint.rect(ctx, tx - 2, y + 16, iw + 4, 2, ACCENT);
         this.addHit(new Hit("tab", tx - 4, y, iw + 8, 18, tb));
         tx += iw + 16;
      }
      Paint.rect(ctx, x, y + 18, w, 1, LINE);
      float rx = x + w - resetW;
      boolean rh = mx >= rx - 4 && mx < rx + resetW + 4 && my >= y && my < y + 16;
      Paint.uiText(ctx, f, resetLabel, rx, y + 5, armed ? DANGER : rh ? TEXT : FAINT);
      this.hits.add(new Hit("resetAll", rx - 4, y, resetW + 8, 16, null));
   }

   private void drawList(class_332 ctx, int mx, int my, float x, float y, float w, float h) {
      class_327 f = font();
      ctx.method_44379((int) x, (int) y, (int) (x + w), (int) (y + h));
      this.clipTop = y;
      this.clipBottom = y + h;
      float cy = y + 8 - this.listScroll;
      String q = this.query.trim().toLowerCase(Locale.ROOT);
      if (!q.isEmpty()) {
         int total = this.visible.size() + this.sectionResults.size();
         Kit.drawHeading(ctx, f, total + " result" + (total == 1 ? "" : "s"), x + 12, cy, 1, FAINT);
         cy += 12;
      }
      if (this.visible.isEmpty() && this.sectionResults.isEmpty()) {
         String msg, tip;
         if (!q.isEmpty()) {
            msg = "Nothing matches \"" + this.query + "\"";
            tip = "Try a module like \"zoom\" or a setting like \"color\".";
         } else if (this.tab.equals("Favourites")) {
            msg = "No favourites yet";
            tip = "Open a module and click its star to keep it here.";
         } else if (this.tab.equals("Hidden")) {
            msg = "No hidden modules";
            tip = "Open a module and click Hide to tuck it away here.";
         } else {
            msg = "Nothing here";
            tip = "";
         }
         Paint.uiText(ctx, f, Paint.uiFit(f, msg, w - 24, 1f), x + 12, cy + 10, MUTED);
         Paint.uiText(ctx, f, Paint.uiFit(f, tip, w - 24), x + 12, cy + 23, FAINT);
      }
      for (Object[] sr : this.sectionResults) {   // General pages that match, above the modules
         Section s = (Section) sr[0];
         String via = (String) sr[1];
         float rx = x + 6, rw = w - 12;
         if (cy + ROW_H > y && cy < y + h) {
            boolean hov = mx >= rx && mx < rx + rw && my >= cy && my < cy + ROW_H - 2 && my >= y && my < y + h && this.picker == null;
            if (hov) PixelBox.shape(ctx, rx, cy, rw, ROW_H - 2, 2, ROW_HOVER);
            PixelBox.box(ctx, rx + 4, cy + 3, 20, 20, SURFACE, LINE);
            ShellIcons.draw(ctx, s.icon, rx + 8, cy + 7, 12, ACCENT);
            Paint.uiText(ctx, f, Paint.uiFit(f, s.title, rw - 50, 1f), rx + 30, cy + 5, TEXT);
            String sub = "General \u203a " + s.title + (via.isEmpty() ? "" : " \u00b7 " + via);
            Paint.uiText(ctx, f, Paint.uiFit(f, sub, rw - 46), rx + 30, cy + 15, MUTED);
            Paint.uiText(ctx, f, "\u203a", rx + rw - 12, cy + 8, hov ? TEXT : MUTED);
            this.addHit(new Hit("sectionResult", rx, cy, rw, ROW_H - 2, sr));
         }
         cy += ROW_H;
      }
      // module tiles: icon on top, the name bar under it is the on/off switch (fills with the accent when on)
      List<String> pins = cfg() != null ? cfg().misc.pinnedModules : null;
      int gx = Math.round(x + 14), gw = Math.round(w - 28), gap = 12;
      int cols = Math.max(1, (gw + gap) / (120 + gap));
      int cardW = (gw - (cols - 1) * gap) / cols;
      int cardH = 92;
      int idx = 0;
      cy = Math.round(cy + 4);
      for (MenuModules.Module m : this.visible) {
         int col = idx % cols;
         if (col == 0 && idx > 0) cy += cardH + gap;
         idx++;
         float cx = gx + col * (cardW + gap);
         if (cy + cardH < y || cy > y + h) continue;   // scrolled out: draw nothing
         this.moduleTile(ctx, mx, my, m, cx, Math.round(cy), cardW, cardH, q, pins, y, h);
      }
      if (!this.visible.isEmpty()) cy += cardH + gap;
      float contentH = cy + this.listScroll - (y + 6);
      this.listMax = Math.max(0, contentH - h + 8);
      this.listScrollTarget = Math.max(0, Math.min(this.listScrollTarget, this.listMax));
      this.clipTop = -1e9f;
      this.clipBottom = 1e9f;
      this.hits.add(new Hit("listArea", x, y, w, h, null));
      scrollFade(ctx, x, y, w, h, this.listScroll, this.listMax, PANEL);
      ctx.method_44380();
      this.scrollbar(ctx, x + w - 4, y, h, this.listScroll, this.listMax, contentH);
   }

   /** One module tile: the module's item at 2x on top, its name bar below = the switch. Body opens the page. */
   private void moduleTile(class_332 ctx, int mx, int my, MenuModules.Module m, float x, float y, int w, int h,
                           String q, List<String> pins, float clipY, float clipH) {
      class_327 f = font();
      Tokens t = Tokens.cur();
      boolean inClip = my >= clipY && my < clipY + clipH && this.picker == null && this.dragRow == null;
      boolean hov = inClip && mx >= x && mx < x + w && my >= y && my < y + h;
      float barH = 24, bodyH = h - barH;
      boolean sw = m.hasSwitch();
      boolean on = !sw || m.isOn();
      boolean barHov = sw && hov && my >= y + bodyH;
      PixelBox.box(ctx, x, y, w, h, hov && !barHov ? t.hoverOf(SURFACE) : SURFACE, hov ? t.lineStrong : LINE);

      // icon (the module's real item, 2x = pixel-exact), dimmed when off
      class_1799 icon = TurtModuleIcons.forModule(m.name());
      String via = q.isEmpty() ? null : this.searchVia.get(m);
      boolean hasVia = via != null && !via.isEmpty();
      float iy = Math.round(y + (bodyH - 32) / 2f - (hasVia ? 5 : 0));
      // the module's outline icon (its item when it has none), quieter when off
      if (!ShellIcons.drawModule(ctx, m.name(), Math.round(x + (w - 32) / 2f), iy, 32, on ? (hov ? TEXT : Paint.mix(MUTED, TEXT, 0.5f)) : FAINT)) {
         if (icon != null) com.turtmod.ui.kit.ItemIcon.draw(ctx, icon, Math.round(x + (w - 32) / 2f), iy, 32);
         if (!on && icon != null) PixelBox.shape(ctx, x + (w - 32) / 2f, iy, 32, 32, 0, Paint.alpha(SURFACE, 0.45f));
      }
      if (hasVia) {
         String vs = Paint.uiFit(f, via, w - 12);
         Paint.uiText(ctx, f, vs, x + (w - Paint.uiWidth(f, vs)) / 2f, iy + 35, FAINT);
      }

      // favourite star top-left (faint outline on hover)
      boolean pinned = pins != null && pins.contains(m.name());
      if (pinned) ShellIcons.draw(ctx, ShellIcons.STAR, x + 4, y + 4, 12, t.gold);
      else if (hov && !barHov) ShellIcons.draw(ctx, ShellIcons.STAR_OUT, x + 4, y + 4, 12, FAINT);

      // name bar = switch
      float by = y + bodyH;
      int barCol = !sw ? Paint.alpha(t.text, 0.05f) : on ? (barHov ? Paint.mix(ACCENT, 0xFFFFFFFF, 0.08f) : ACCENT) : barHov ? t.press : t.hover;
      PixelBox.shape(ctx, x + 1, by, w - 2, barH - 1, 0, barCol);
      int nameCol = sw && on ? ACCENT_INK : sw ? (barHov ? TEXT : MUTED) : TEXT;
      String name = Paint.uiFit(f, m.title(), w - 12);
      Paint.uiText(ctx, f, name, x + (w - Paint.uiWidth(f, name)) / 2f, by + 8, nameCol);

      if (hov) this.hoverTip("card:" + m.name(), barHov ? (on ? "Click to turn off" : "Click to turn on") : m.about());
      this.addHit(new Hit("row", x, y, w, sw ? bodyH : h, m));
      if (pinned || (hov && !barHov)) this.addHit(new Hit("pin", x + 2, y + 2, 16, 16, m));
      if (sw) this.addHit(new Hit("modToggle", x, by, w, barH, m));
   }

   private void drawPane(class_332 ctx, int mx, int my, float x, float y, float w, float h) {
      class_327 f = font();
      Tokens t = Tokens.cur();
      MenuModules.Module m = this.selected;
      ctx.method_44379((int) x + 1, (int) y, (int) (x + w), (int) (y + h));
      this.clipTop = y;
      this.clipBottom = y + h;

      float cy = y + 8 - this.paneScroll;
      float setW = w;   // the settings column (the preview column sits on its right when there's room)
      float pvX = 0, pvY = 0, pvW = 0, pvH = 0;
      boolean hasPv = m != null && MenuPreviews.has(m.kind()) && !(this.aside > 0.5f && MenuPreviews.liveKind(m.kind()))
         && (!this.seeThrough() || com.turtmod.visual.PreviewSim.feedsHud(m.kind()));   // HUD modules keep their box (it shows the faked data)   // see-through: the game itself is the preview
      if (m == null && this.section != null) {   // a General page: pixel title + one plain sentence
         Section s = this.section;
         Paint.uiText(ctx, f, Paint.uiFit(f, s.desc, w - 20), x + 10, cy, MUTED);   // the header shows the title
         cy += 14;
         PixelBox.shape(ctx, x + 10, cy, w - 20, 1, 0, LINE);
         cy += 6;
      } else {
         // top row: ‹ Back · (Preview) · Hide · star · switch
         float bh = 16;
         float rx = x + w - 10;
         if (m.hasSwitch()) {
            rx -= 30;
            IOToggle.draw(ctx, f, "mod:" + m.name(), rx, cy + 1, m.isOn(), Kit.state(mx, my, rx, cy + 1, 30, 14, true));
            this.addHit(new Hit("modToggle", rx - 2, cy - 1, 34, 18, m));
            rx -= 6;
         }
         List<String> pins = cfg() != null ? cfg().misc.pinnedModules : null;
         boolean pinned = pins != null && pins.contains(m.name());
         rx -= 16;
         boolean starHov = mx >= rx && mx < rx + 16 && my >= cy && my < cy + bh;
         TurtButton.draw(ctx, f, "pin", rx, cy, 16, bh, pinned ? "\u2605" : "\u2606", TurtButton.Variant.GHOST, starHov ? Kit.State.HOVER : Kit.State.NORMAL);
         this.addHit(new Hit("pin", rx, cy, 16, bh, m));
         if (starHov) this.hoverTip("pin", pinned ? "Favourite: shown first. Click to remove." : "Add to Favourites (shown first)");
         String hl = isHidden(m) ? "Unhide" : "Hide";
         float hw = Paint.uiWidth(f, hl) + 12;
         rx -= hw + 4;
         TurtButton.draw(ctx, f, "hide", rx, cy, hw, bh, hl, TurtButton.Variant.SECONDARY, Kit.state(mx, my, rx, cy, hw, bh, true));
         this.addHit(new Hit("hideModule", rx, cy, hw, bh, m));
         boolean twoCol = hasPv && w >= 420;
         if (hasPv && !twoCol) {
            String pl = this.showPreview ? "Hide preview" : "Preview";
            float plw = Paint.uiWidth(f, pl) + 12;
            rx -= plw + 4;
            TurtButton.draw(ctx, f, "pv", rx, cy, plw, bh, pl, TurtButton.Variant.GHOST, Kit.state(mx, my, rx, cy, plw, bh, true));
            this.addHit(new Hit("togglePreview", rx, cy, plw, bh, null));
         }
         // one plain line beside the actions (the header shows the title)
         Paint.uiText(ctx, f, Paint.uiFit(f, m.about(), rx - x - 20, 1f), x + 10, cy + 4, MUTED);
         cy += bh + 6;
         PixelBox.shape(ctx, x + 10, cy, w - 20, 1, 0, LINE);
         cy += 6;

         if (twoCol) {   // preview column on the right, stays in view while the settings scroll
            setW = Math.round(w * 0.56f);
            pvX = x + setW + 4;
            pvW = w - setW - 14;
            pvY = Math.max(y + 8, cy);
            pvH = Math.min(Math.max(96, pvW * 0.75f), h - (pvY - y) - 8);
         } else if (hasPv && this.showPreview) {   // medium width: preview on top when asked
            pvX = x + 8;
            pvW = w - 16;
            pvY = cy;
            pvH = 96;
            cy += pvH + 6;
         }
      }

      // settings, grouped: each group is one bordered card under a heading ("Name · 6 options")
      String lastGroup = null;
      boolean moduleOn = m == null || !m.hasSwitch() || m.isOn();
      float cardTop = -1;
      boolean firstGroup = true;
      List<Row> rowsShown = new ArrayList<>();
      for (Row r0 : this.rows) if (this.pageMatch(r0)) rowsShown.add(r0);
      if (rowsShown.isEmpty() && !this.pageQuery.isEmpty()) {
         Paint.uiText(ctx, f, "No settings match \"" + this.pageQuery.trim() + "\"", x + 8, cy + 4, MUTED);
         cy += 20;
      }
      for (int ri = 0; ri < rowsShown.size(); ri++) {
         Row r = rowsShown.get(ri);
         boolean newGroup = ri == 0 || !Objects.equals(r.group(), lastGroup);
         if (newGroup) {
            if (cardTop >= 0) this.cardFrame(ctx, x + 4, cardTop, setW - 8, cy - cardTop);
            if (!firstGroup) cy += 8;
            firstGroup = false;
            if (r.group() != null && !r.group().equalsIgnoreCase("Settings")) {
               int n = 0;
               for (int k = ri; k < rowsShown.size() && Objects.equals(rowsShown.get(k).group(), r.group()); k++) n++;
               PageHeader.section(ctx, f, r.group(), x + 6, cy + 2);
               String cnt = n + (n == 1 ? " option" : " options");
               Paint.uiText(ctx, f, cnt, x + 4 + setW - 8 - Paint.uiWidth(f, cnt) - 2, cy + 2, FAINT);
               cy += 14;
            }
            cardTop = cy;
         }
         lastGroup = r.group();
         {   // card face under this row
            float rh0 = r.special() != null ? this.specialHeight(r.special()) : this.rowHeight(r);
            if (cy + rh0 > y && cy < y + h) Paint.rect(ctx, x + 4, cy, setW - 8, rh0, Paint.alpha(t.card, 0.9f));
         }
         if (r.special() != null) {
            float sh2 = this.specialHeight(r.special());
            if (cy + sh2 > y && cy < y + h) cy = this.specialRow(ctx, mx, my, r.special(), x + 4, cy, setW - 8);
            else cy += sh2;
            continue;
         }
         float rh = this.rowHeight(r);
         if (this.focusSetting != null && this.focusSetting.equals(r.opt().getName())) {
            if (this.focusScrollPending) {   // put the matched setting about a third of the way down the pane
               this.focusScrollPending = false;
               this.paneScrollTarget = Math.max(0, cy + this.paneScroll - y - h / 3f);
            }
            float age = this.time - this.focusAt;
            float glowA = age < 0.4f ? age / 0.4f : Math.max(0f, 1f - (age - 1.6f) / 0.8f);
            if (glowA > 0.01f) PixelBox.shape(ctx, x + 4, cy, setW - 8, rh - 2, 2, Paint.alpha(ACCENT, 0.18f * glowA));
            else if (age > 2.4f) this.focusSetting = null;
         }
         cy = this.optionRow(ctx, mx, my, r, x + 4, cy, setW - 8, y, h, moduleOn);
      }
      if (cardTop >= 0) this.cardFrame(ctx, x + 4, cardTop, setW - 8, cy - cardTop);
      float contentH = cy + this.paneScroll - (y + 8);
      if (pvW > 0) {   // the preview (drawn last so the settings never paint over it)
         if (pvY + pvH > y && pvY < y + h) {
            PixelBox.box(ctx, pvX, pvY, pvW, pvH, t.well, LINE);
            MenuPreviews.render(ctx, this.field_22787, cfg(), m, pvX + 2, pvY + 2, pvW - 4, pvH - 4, this.time, mx, my);
            if (!m.isOn() && m.hasSwitch()) {
               String off = "Off in game";
               float ow = Paint.uiWidth(f, off) + 8;
               PixelBox.box(ctx, pvX + 5, pvY + 5, ow, 13, Paint.alpha(t.well, 0.85f), t.line);
               Paint.uiText(ctx, f, off, pvX + 9, pvY + 7, MUTED);
            }
         }
      }
      this.paneMax = Math.max(0, contentH - h + 10);
      this.paneScrollTarget = Math.max(0, Math.min(this.paneScrollTarget, this.paneMax));
      this.clipTop = -1e9f;
      this.clipBottom = 1e9f;
      this.hits.add(new Hit("paneArea", x, y, w, h, null));
      scrollFade(ctx, x, y, w, h, this.paneScroll, this.paneMax, PANEL);
      ctx.method_44380();
      this.scrollbar(ctx, x + w - 4, y, h, this.paneScroll, this.paneMax, contentH);
   }

   /** Border around one settings group (drawn over the rows' last hairline). */
   private void cardFrame(class_332 ctx, float x, float y, float w, float h) {
      if (h <= 2) return;
      int c = Tokens.cur().line;
      Paint.rect(ctx, x, y, w, 1, c);
      Paint.rect(ctx, x, y + h - 2, w, 1, c);
      Paint.rect(ctx, x, y, 1, h - 1, c);
      Paint.rect(ctx, x + w - 1, y, 1, h - 1, c);
   }

   private static boolean on(MenuModules.Module m) {
      return !m.hasSwitch() || m.isOn();
   }

   /** Height of one setting row (the same whether it is drawn or scrolled out). */
   private float rowHeight(Row r) {
      Option<?> opt = r.opt();
      if (opt.getType() == Runnable.class) {
         String label = opt.getName();
         boolean isNote = !label.endsWith("...") && (label.length() > 34 || label.endsWith("."));
         return isNote ? 12 : 22;
      }
      String d = describe(opt);
      return d != null && !d.isEmpty() ? 30 : 22;
   }

   /** Enum cells to show as a segmented control, or null when a cycler fits better (many values / long names). */
   private static String[] segCells(Option<?> opt, class_327 f, float maxW) {
      Object[] vals = opt.getType().getEnumConstants();
      if (vals == null || vals.length < 2 || vals.length > 4) return null;
      String[] out = new String[vals.length];
      float need = 2;
      for (int i = 0; i < vals.length; i++) {
         out[i] = friendly(String.valueOf(vals[i]));
         need += Paint.uiWidth(f, out[i]) + 12;
      }
      return need <= maxW ? out : null;
   }

   /**
    * One setting row: name + dim subtitle on the left, the control on the right. A small accent square before the
    * name means "changed from default": click it, or right-click the row, to reset.
    */
   @SuppressWarnings({"unchecked", "rawtypes"})
   private float optionRow(class_332 ctx, int mx, int my, Row r, float x, float cy, float w, float clipY, float clipH, boolean moduleOn) {
      class_327 f = font();
      Tokens t = Tokens.cur();
      Option opt = r.opt();
      Class<?> type = opt.getType();
      float rh = this.rowHeight(r);
      boolean inView = cy + rh > clipY && cy < clipY + clipH;
      if (!inView) return cy + rh;   // scrolled out: same height, nothing drawn
      boolean hov = mx >= x && mx < x + w && my >= cy && my < cy + rh - 2 && my >= clipY && my < clipY + clipH && this.picker == null;
      float dim = moduleOn ? 1f : 0.55f;

      if (type == Runnable.class) {
         String label = opt.getName();
         if (rh <= 12) {   // informational line written as a "button" in the old pages
            Paint.uiText(ctx, f, Paint.uiFit(f, label, w - 16), x + 8, cy + 2, MUTED);
            return cy + rh;
         }
         float bw = Math.min(w - 8, Paint.uiWidth(f, label) + 24);
         TurtButton.draw(ctx, f, "btn", x + 6, cy + 2, bw, 18, Paint.uiFit(f, label, bw - 8, 1f), TurtButton.Variant.SECONDARY,
            Kit.state(mx, my, x + 6, cy + 2, bw, 18, true));
         this.addHit(new Hit("button", x + 6, cy + 2, bw, 18, opt));
         return cy + rh;
      }

      if (hov) PixelBox.shape(ctx, x, cy, w, rh - 2, 0, Paint.alpha(TEXT, 0.04f));
      Paint.rect(ctx, x + 8, cy + rh - 2, w - 16, 1, LINE);   // hairline between rows
      Option def = r.def();
      boolean changed = def != null && !sameValue(opt.getValue(), def.getValue());
      this.addHit(new Hit("rowReset", x, cy, w, rh - 2, r));   // right-click anywhere on the row resets it

      // the control's width decides how much room the name gets
      String[] seg = type.isEnum() ? segCells(opt, f, Math.min(200, w * 0.5f)) : null;
      float ctlW;
      if (type == Boolean.class) ctlW = 34;
      else if (type == ConfigColor.class) ctlW = 30;
      else if (type == Integer.class || type == Float.class) ctlW = 108;
      else if (seg != null) {
         float need = 2;
         for (String c : seg) need += Paint.uiWidth(f, c) + 12;
         ctlW = need + 4;
      } else ctlW = 100;
      String desc = describe(opt);
      boolean hasSub = desc != null && !desc.isEmpty();
      float nameY = hasSub ? cy + 5 : cy + 7;
      float textW = w - ctlW - 38;   // room for the reset arrow
      Paint.uiText(ctx, f, Paint.uiFit(f, opt.getName(), textW, 1f), x + 12, nameY, Paint.alpha(TEXT, dim));
      if (hasSub) {
         String sub = Paint.uiFit(f, desc, textW);
         Paint.uiText(ctx, f, sub, x + 12, cy + 16, Paint.alpha(MUTED, dim));
         if (hov && sub.length() < desc.length()) this.hoverTip(opt, desc);   // the full sentence when it was cut
      }
      float resetX = x + w - ctlW - 26, resetY = Math.round(cy + (rh - 2) / 2f - 7);
      if (changed) {   // reset arrow left of the control, only when the value differs from the default
         boolean rhov = mx >= resetX && mx < resetX + 14 && my >= resetY && my < resetY + 14;
         if (rhov) PixelBox.shape(ctx, resetX, resetY, 14, 14, 0, t.hover);
         ShellIcons.draw(ctx, ShellIcons.RESET, resetX + 1, resetY + 1, 12, rhov ? TEXT : FAINT);
         if (rhov) this.hoverTip("reset:" + opt.getName(), "Reset to default (or right-click the row)");
      }

      float ctlY = cy + (rh - 2) / 2f;   // vertical centre of the row
      if (type == Boolean.class) {
         boolean v = Boolean.TRUE.equals(opt.getValue());
         this.addHit(new Hit("bool", x, cy, w, rh - 2, opt));
         float tx = x + w - 36;
         IOToggle.draw(ctx, f, opt.getName(), tx, Math.round(ctlY - 7), v,
            !moduleOn && !hov ? Kit.State.NORMAL : Kit.state(mx, my, tx, ctlY - 7, 30, 14, true));
      } else if (type == Integer.class || type == Float.class) {
         double v = ((Number) opt.getValue()).doubleValue();
         double min = ((Number) opt.getMin()).doubleValue(), max = ((Number) opt.getMax()).doubleValue();
         float tw = 64, tx = x + w - ctlW - 4, ty = Math.round(ctlY - 2);
         float k = (float) ((v - min) / Math.max(1e-9, max - min));
         k = Math.max(0, Math.min(1, k));
         // thin slider: 4 px track, square thumb with an outline
         PixelBox.shape(ctx, tx, ty, tw, 4, 1, t.light > 0.5f ? t.raised : t.well);
         PixelBox.shape(ctx, tx, ty, Math.max(2, tw * k), 4, 1, Paint.alpha(ACCENT, dim));
         boolean dragging = this.draggingSlider == opt;
         double stepV = opt.getIncrement() != null ? ((Number) opt.getIncrement()).doubleValue() : 0;
         if (dragging && stepV > 0 && (max - min) / stepV <= 24) {   // show the steps while dragging
            int n = (int) Math.round((max - min) / stepV);
            for (int i = 0; i <= n; i++) PixelBox.shape(ctx, Math.round(tx + tw * i / n), ty + 5, 1, 2, 0, FAINT);
         }
         float thx = Math.round(tx + tw * k - 3);
         boolean thHov = hov && mx >= tx - 3 && mx < tx + tw + 3;
         PixelBox.box(ctx, thx, ty - 3, 6, 10, dragging || thHov ? 0xFFFFFFFF : 0xFFE6ECEA, t.light > 0.5f ? t.text : 0xFF0A1012);
         Paint.rect(ctx, thx + 2.5f, ty - 6, 1, 2, Paint.alpha(t.text, 0.6f));   // tick mark above the knob
         String val = type == Integer.class ? String.valueOf(((Number) opt.getValue()).intValue()) : trimFloat(v);
         if (dragging) {   // value bubble above the thumb
            float bw = Paint.uiWidth(f, val) + 8;
            float bx = Math.round(thx + 3 - bw / 2f), by = ty - 17;
            PixelBox.box(ctx, bx, by, bw, 12, SURFACE_2, ACCENT);
            Paint.uiText(ctx, f, val, bx + 4, by + 2, TEXT);
         }
         boolean editing = this.editingSlider == opt;
         float vx = tx + tw + 6, vy = Math.round(ctlY - 7);
         if (editing) {   // typed value with a blinking caret
            String shown = this.editText + (com.turtmod.ui.Motion.caretOn() ? "_" : "");
            PixelBox.box(ctx, vx - 2, vy, 36, 14, t.light > 0.5f ? t.card : t.well, ACCENT);
            Paint.uiText(ctx, f, shown, vx + 2, vy + 3, ACCENT);
         } else {
            Paint.uiText(ctx, f, val, vx, vy + 3, Paint.alpha(TEXT, dim));
         }
         this.addHit(new Hit("slider", tx - 4, cy, tw + 8, rh - 2, new Object[]{opt, tx, tw}));
         this.addHit(new Hit("sliderValue", vx - 2, cy + 2, 36, rh - 4, opt));
      } else if (type.isEnum() && seg != null) {
         Object[] vals = type.getEnumConstants();
         int sel = java.util.Arrays.asList(vals).indexOf(opt.getValue());
         float sw2 = ctlW - 4, sx = x + w - sw2 - 6;
         List<Kit.Hit> cells = new ArrayList<>();
         Segmented.draw(ctx, f, "seg", sx, Math.round(ctlY - 8), sw2, 16, seg, sel, true, mx, my, cells);
         for (Kit.Hit kh : cells) {
            int i = Integer.parseInt(kh.id().substring(kh.id().lastIndexOf(':') + 1));
            this.addHit(new Hit("enumSet", kh.x(), kh.y(), kh.w(), kh.h(), new Object[]{opt, vals[i]}));
         }
      } else if (type.isEnum()) {
         String name = friendly(String.valueOf(opt.getValue()));
         float bw = Math.min(ctlW, Paint.uiWidth(f, name) + 24);
         float bx = x + w - bw - 6, by = Math.round(ctlY - 8);
         float fy = PixelBox.pressable(ctx, bx, by, bw, 17, t.light > 0.5f ? t.card : t.raised, LINE, Kit.state(mx, my, bx, by, bw, 17, true));
         ShellIcons.draw(ctx, ShellIcons.CHEV_LEFT, bx + 2, fy + 4, 8, FAINT);
         Paint.uiText(ctx, f, Paint.uiFit(f, name, bw - 20, 1f), bx + 11, fy + 4, Paint.alpha(TEXT, dim));
         ShellIcons.draw(ctx, ShellIcons.CHEV_RIGHT, bx + bw - 10, fy + 4, 8, FAINT);
         this.addHit(new Hit("enum", bx, by, bw, 17, opt));
      } else if (type == String.class) {   // short text: click to type, Enter applies
         boolean editing = this.editingSlider == opt;
         String shown = editing ? this.editText + (com.turtmod.ui.Motion.caretOn() ? "_" : "") : String.valueOf(opt.getValue());
         float bw = ctlW, bx = x + w - bw - 6, by = Math.round(ctlY - 7);
         PixelBox.box(ctx, bx, by, bw, 14, t.light > 0.5f ? t.card : t.well, editing ? ACCENT : LINE);
         Paint.uiText(ctx, f, Paint.uiFit(f, shown, bw - 10, 1f), bx + 5, by + 3, editing ? ACCENT : Paint.alpha(TEXT, dim));
         this.addHit(new Hit("sliderValue", bx, by, bw, 14, opt));
      } else if (type == ConfigColor.class) {
         ConfigColor c = (ConfigColor) opt.getValue();
         int argb = c != null ? c.getRGB() : 0xFFFFFFFF;
         float bx = x + w - 32, by = Math.round(ctlY - 7);
         boolean sh = mx >= bx && mx < bx + 26 && my >= by && my < by + 14;
         PixelBox.box(ctx, bx, by, 26, 14, t.well, sh ? ACCENT : LINE);
         TurtModConfig.GradientDef gd = opt.getGradientKey() != null && cfg() != null ? cfg().gradients.get(opt.getGradientKey()) : null;
         if (gd != null && gd.isGradient()) {   // a gradient: drawn as a gradient across the swatch
            for (int gi = 0; gi < 22; gi++) ctx.method_25294(Math.round(bx + 2 + gi), Math.round(by + 2), Math.round(bx + 3 + gi), Math.round(by + 12), gd.colorAt(gi / 21f) | 0xFF000000);
         } else {
            ctx.method_25294(Math.round(bx + 2), Math.round(by + 2), Math.round(bx + 24), Math.round(by + 12), argb | 0xFF000000);
         }
         this.addHit(new Hit("color", bx, by, 26, 14, opt));
      }
      if (changed) this.addHit(new Hit("reset", resetX, resetY, 14, 14, r));   // on top of the row hits
      return cy + rh;
   }

   private void footerButton(class_332 ctx, int mx, int my, float x, float y, String label, String kind, TurtButton.Variant v) {
      class_327 f = font();
      float w = Paint.uiWidth(f, label) + 16;
      TurtButton.draw(ctx, f, kind, x, y, w, 17, label, v, Kit.state(mx, my, x, y, w, 17, true));
      this.hits.add(new Hit(kind, x, y, w, 17, null));
   }

   private long savedAt;

   private long countAt;
   private int countOn, countTotal;

   private void drawFooter(class_332 ctx, int mx, int my) {
      class_327 f = font();
      float y = py + ph - 22;
      Paint.rect(ctx, px + 1, y - 4, pw - 2, 1, LINE);
      long nowMs = System.currentTimeMillis();
      if (nowMs - this.countAt > 250) {   // round 12 (JFR): count on/off 4x a second, not every frame
         this.countAt = nowMs;
         int on0 = 0, total0 = 0;
         for (MenuModules.Module m : MenuModules.all()) {
            if (m.hasSwitch() && !m.general()) {
               total0++;
               if (m.isOn()) on0++;
            }
         }
         this.countOn = on0;
         this.countTotal = total0;
      }
      int on = this.countOn, total = this.countTotal;
      String update = com.turtmod.utils.UpdateChecker.newerVersion();
      boolean armed = this.resetArmedAt > 0 && System.currentTimeMillis() - this.resetArmedAt < 3000;
      String resetLabel = armed ? "Click again to reset" : "Reset all";
      float x = px + pw - 10;
      x -= Paint.uiWidth(f, resetLabel) + 16;
      this.footerButton(ctx, mx, my, x, y, resetLabel, "resetAll", armed ? TurtButton.Variant.DANGER : TurtButton.Variant.SECONDARY);
      x -= Paint.uiWidth(f, "Edit HUD") + 16 + 4;
      this.footerButton(ctx, mx, my, x, y, "Edit HUD", "hud", TurtButton.Variant.PRIMARY);

      // "Keybinds" link after the status text (opens every keybind: search, filters, conflicts)
      boolean justSaved = System.currentTimeMillis() - this.savedAt < 2000;
      String status = update != null ? "Update " + update + " available" : justSaved ? "Saved \u2713" : on + " of " + total + " on \u00b7 Ctrl+K";
      String link = "Keybinds";
      float lw = Paint.uiWidth(f, link);
      float lx = px + 12 + Paint.uiWidth(f, status) + 12;
      boolean both = lx + lw + 8 < x - 4;
      if (both || update != null) {   // an update notice always wins the space
         Paint.uiText(ctx, f, status, px + 12, y + 4, update != null || justSaved ? ACCENT : MUTED);
      } else {
         lx = px + 12;   // narrow window: the link takes the module count's place
      }
      if (both || update == null) {
         boolean lh = mx >= lx - 2 && mx < lx + lw + 8 && my >= y + 1 && my < y + 14;
         Paint.uiText(ctx, f, link, lx, y + 4, lh ? TEXT : MUTED);
         this.hits.add(new Hit("keys", lx - 2, y + 1, lw + 10, 13, null));
      }
   }

   private void toggle(class_332 ctx, Object key, float x, float y, boolean on) {
      IOToggle.draw(ctx, font(), String.valueOf(key), x - 5, y - 2, on, Kit.State.NORMAL);
   }

   /** Soft fade where a list continues above / below (only on the side that has more), like the shell's lists. */
   static void scrollFade(class_332 ctx, float x, float y, float w, float h, float scroll, float max, int bg) {
      if (max <= 0.5f) return;
      int len = (int) Math.min(16, h / 5);
      int solid = bg | 0xFF000000, clear = bg & 0x00FFFFFF;
      float top = Math.min(1f, scroll / 12f), bot = Math.min(1f, (max - scroll) / 12f);
      int x0 = Math.round(x), x1 = Math.round(x + w);
      if (top > 0.01f) ctx.method_25296(x0, Math.round(y), x1, Math.round(y) + len, Paint.alpha(solid, top), clear);
      if (bot > 0.01f) ctx.method_25296(x0, Math.round(y + h) - len, x1, Math.round(y + h), clear, Paint.alpha(solid, bot));
   }

   private void scrollbar(class_332 ctx, float x, float y, float h, float scroll, float max, float contentH) {
      if (max <= 0.5f) return;
      float barH = Math.max(18, h * h / Math.max(h, contentH));
      float by = y + (h - barH) * (scroll / max);
      PixelBox.shape(ctx, Math.round(x), by, 2, barH, 0, Paint.alpha(MUTED, 0.45f));
   }

   // ================================================================== helpers

   private static String describe(Option<?> opt) {
      String help = SettingHelp.get(opt.getName());
      if (help != null) return help;
      if (opt.getDescription() == null || opt.getDescription().getStringSupplier() == null) return null;
      String s = opt.getDescription().getStringSupplier().get();
      if (s == null) return null;
      // hide the old generated filler ("Toggles x." / "Adjusts x." / "Changes x.")
      String low = s.toLowerCase(Locale.ROOT);
      String name = opt.getName().toLowerCase(Locale.ROOT);
      if (low.equals("toggles " + name + ".") || low.equals("adjusts " + name + ".") || low.equals("changes " + name + ".")) return null;
      return s;
   }

   static String friendly(String enumName) {
      String s = enumName.replace('_', ' ').toLowerCase(Locale.ROOT);
      return s.isEmpty() ? s : Character.toUpperCase(s.charAt(0)) + s.substring(1);
   }

   private static String trimFloat(double v) {
      String s = String.format(Locale.ROOT, "%.2f", v);
      while (s.contains(".") && (s.endsWith("0") || s.endsWith("."))) s = s.substring(0, s.length() - 1);
      return s;
   }

   private static boolean sameValue(Object a, Object b) {
      if (a instanceof ConfigColor ca && b instanceof ConfigColor cb) return ca.getRGB() == cb.getRGB();
      if (a instanceof Float fa && b instanceof Float fb) return Math.abs(fa - fb) < 1e-4f;
      return Objects.equals(a, b);
   }

   private void save() {
      this.savedAt = System.currentTimeMillis();
      ConfigManager.save(cfg());
   }

   // ================================================================== input

   @Override
   public boolean method_25402(class_11909 click, boolean doubled) {
      class_11909 rawClick = click;
      click = this.sc(click);
      if (this.dock && this.picker == null && this.palette == null) {   // docked: a click outside goes back to the editor
         double cx = click.comp_4798(), cy = click.comp_4799();
         if (cx < this.px || cx >= this.px + this.pw || cy < this.py || cy >= this.py + this.ph) {
            this.method_25419();
            if (this.parent != null) this.parent.method_25402(rawClick, doubled);
            return true;
         }
      }
      if (this.bellOpen) {   // any click closes the list (a click on the bell itself just closes it)
         this.bellOpen = false;
         this.bellBox = null;
         return true;
      }
      if (this.tourStep >= 0) {
         if (++this.tourStep >= TOUR.length) this.endTour();
         return true;
      }
      if (this.draggingSlider == null && System.currentTimeMillis() < this.peekUntil && this.peek > 0.01f) {
         this.peekUntil = 0;   // click while looking: menu comes straight back
         return true;
      }
      double mx = click.comp_4798(), my = click.comp_4799();
      int button = click.method_74245();
      if (this.palette != null) {
         this.palette.click(mx, my);
         if (this.palette.closed()) this.palette = null;
         return true;
      }
      if (this.picker != null) {
         if (this.picker.isOutside(mx, my) && !this.picker.isEditingField()) {
            this.picker = null;
            this.save();
            return true;
         }
         this.picker.mouseClicked(mx, my, button);
         return true;
      }
      // later hits are drawn on top: search from the end
      for (int i = this.hits.size() - 1; i >= 0; i--) {
         Hit h = this.hits.get(i);
         if (!h.in(mx, my)) continue;
         if (h.kind().equals("row") && button == 0 && this.query.isEmpty() && !this.tab.equals("Hidden")) {   // click or drag decided on release
            this.pressRow = h;
            this.pressY = my;
            this.dragRow = null;
            return true;
         }
         if (this.onHit(h, mx, my, button)) return true;
      }
      return super.method_25402(click, doubled);
   }

   @SuppressWarnings({"unchecked", "rawtypes"})
   private boolean onHit(Hit h, double mx, double my, int button) {
      TurtModConfig c = cfg();
      switch (h.kind()) {
         case "close" -> { this.method_25419(); return true; }
         case "search" -> { return true; }
         case "palette" -> { this.openPalette(); return true; }
         case "navGroup" -> {
            String g = (String) h.payload();
            if (!FOLDED.remove(g)) FOLDED.add(g);
            return true;
         }
         case "navBack" -> {
            if (this.dock) {
               this.method_25419();
               return true;
            }
            if (!this.query.isEmpty() && this.selected == null && this.section == null) {
               this.query = "";
               this.rebuildList();
            } else if (this.selected != null) {
               this.fwdModule = this.selected;
               this.fwdSection = null;
               this.openModule(null);
            } else if (this.section != null) {
               this.fwdSection = this.section;
               this.fwdModule = null;
               this.section = null;
               lastSection = null;
               this.rows.clear();
               this.rebuildList();
            }
            return true;
         }
         case "navFwd" -> {
            MenuModules.Module fm = this.fwdModule;
            Section fs = this.fwdSection;
            this.fwdModule = null;
            this.fwdSection = null;
            if (fm != null) this.openModule(fm);
            else if (fs != null) this.openSection(fs);
            return true;
         }
         case "master" -> {
            c.misc.enabled = !c.misc.enabled;
            ModuleToastFeature.notify("TurtMod", c.misc.enabled);
            this.save();
            return true;
         }
         case "tab" -> {
            this.tab = (String) h.payload();
            lastTab = this.tab;
            // a module page covers the list: close it so the category click shows that category's modules
            if (this.selected != null) this.openModule(null);
            if (this.section != null) {
               this.section = null;
               lastSection = null;
               this.rows.clear();
            }
            this.query = "";
            this.listScrollTarget = 0;
            this.rebuildList();
            return true;
         }
         case "modToggle" -> {
            MenuModules.Module m = (MenuModules.Module) h.payload();
            boolean v = !m.isOn();
            m.setOn(v);
            ModuleToastFeature.notify(m.title(), v);
            this.save();
            if (m == this.selected) this.startPeek(null);
            return true;
         }
         case "row" -> {
            MenuModules.Module m = (MenuModules.Module) h.payload();
            String via = this.query.isEmpty() ? null : this.searchVia.get(m);
            if (m.kind() == com.turtmod.config.TurtModConfigScreenFactory.ModuleKind.PROFILES) {   // Lunar-style profiles screen
               this.field_22787.method_1507(new ProfilesScreen(this));
               return true;
            }
            this.openModule(m == this.selected ? null : m);
            if (this.selected != null && via != null && !via.isEmpty()) {   // search hit on a setting: jump to it
               this.focusSetting = via;
               this.focusScrollPending = true;
               this.focusAt = this.time;
            }
            return true;
         }
         case "back" -> { this.openModule(null); return true; }
         case "section" -> {
            this.query = "";
            this.rebuildList();
            this.openSection((Section) h.payload());
            return true;
         }
         case "sectionResult" -> {
            Object[] sr = (Object[]) h.payload();
            this.query = "";
            this.rebuildList();
            this.openSection((Section) sr[0]);
            this.focus((String) sr[1]);
            return true;
         }
         case "keyRow" -> {
            TurtKeys.Entry e = (TurtKeys.Entry) h.payload();
            if (button == 1) {
               e.set(TurtKeys.Combo.NONE);
               float keep = this.paneScrollTarget;
               this.openSection(this.section);
               this.paneScrollTarget = this.paneScroll = keep;
               this.pane = 1f;
            } else {
               this.go(new com.turtmod.config.KeybindListenScreen(e, () -> this));
            }
            return true;
         }
         case "profileRow" -> {
            ProfileManager.Profile pr = (ProfileManager.Profile) h.payload();
            boolean ok = ProfileManager.switchTo(pr.id);
            ShellToasts.push(ok ? "Switched to " + pr.name : "Could not load " + pr.name, ok ? 0 : DANGER);
            float keep = this.paneScrollTarget;
            this.openSection(this.section);
            this.paneScrollTarget = this.paneScroll = keep;
            this.pane = 1f;
            this.rebuildList();
            return true;
         }
         case "hideModule" -> {
            MenuModules.Module m = (MenuModules.Module) h.payload();
            c.misc.ensurePinned();
            if (!c.misc.hiddenModules.remove(m.name())) c.misc.hiddenModules.add(m.name());
            this.save();
            this.rebuildList();
            return true;
         }
         case "pin" -> {
            MenuModules.Module m = (MenuModules.Module) h.payload();
            List<String> pins = c.misc.pinnedModules;
            if (pins.contains(m.name())) pins.remove(m.name()); else pins.add(m.name());
            this.save();
            this.rebuildList();
            return true;
         }
         case "bool" -> {
            if (button == 1) return false;   // right-click: falls through to the row reset
            Option opt = (Option) h.payload();
            opt.setValue(!Boolean.TRUE.equals(opt.getValue()));
            this.save();
            this.startPeek(opt);
            return true;
         }
         case "enumSet" -> {
            if (button == 1) return false;
            Object[] g = (Object[]) h.payload();
            ((Option) g[0]).setValue(g[1]);
            this.save();
            this.startPeek((Option) g[0]);
            return true;
         }
         case "rowReset" -> {
            if (button != 1) return false;
            Row r = (Row) h.payload();
            if (r.def() == null || sameValue(r.opt().getValue(), r.def().getValue())) return false;
            Object d = r.def().getValue();
            if (d instanceof ConfigColor cc) d = new ConfigColor(cc.getRGB());
            ((Option) r.opt()).setValue(d);
            this.save();
            return true;
         }
         case "togglePreview" -> { this.showPreview = !this.showPreview; return true; }
         case "sliderValue" -> {   // click the number to type a value
            if (this.editingSlider != null && this.editingSlider != h.payload()) this.commitSliderEdit();
            this.editingSlider = (Option<?>) h.payload();
            // text options start from their current value; numbers start empty
            this.editText = this.editingSlider.getType() == String.class ? String.valueOf(this.editingSlider.getValue()) : "";
            return true;
         }
         case "slider" -> {
            if (button == 1) return false;
            this.commitSliderEdit();
            Object[] g = (Object[]) h.payload();
            this.draggingSlider = (Option<?>) g[0];
            this.dragTrackX = (Float) g[1];
            this.dragTrackW = (Float) g[2];
            if (this.peekable()) {   // the situation starts as soon as you grab the slider
               this.endFlip();
               this.simUntil = System.currentTimeMillis() + 6000;
               this.runSim(this.draggingSlider);
            }
            this.applySlider(mx);
            return true;
         }
         case "enum" -> {
            Option opt = (Option) h.payload();
            Object[] values = opt.getType().getEnumConstants();
            int idx = java.util.Arrays.asList(values).indexOf(opt.getValue());
            idx = Math.floorMod(idx + (button == 1 ? -1 : 1), values.length);
            opt.setValue(values[idx]);
            this.save();
            this.startPeek(opt);
            return true;
         }
         case "color" -> {
            if (button == 1) return false;
            Option opt = (Option) h.payload();
            ConfigColor cur = (ConfigColor) opt.getValue();
            this.picker = new TurtColorPicker(cur != null ? cur.getRGB() : 0xFFFFFFFF, opt.getName(), true,
               argb -> opt.setValue(new ConfigColor(argb)), () -> { this.picker = null; this.save(); this.startPeek(opt); }, opt.getGradientKey());
            return true;
         }
         case "button" -> {
            Option opt = (Option) h.payload();
            Object action = opt.getValue();
            if (action instanceof Runnable run) run.run();
            if (this.selected != null && this.field_22787 != null && this.field_22787.field_1755 == this) {
               this.openModule(this.selected); // e.g. "Reset to Defaults" changed values
               if (!opt.getName().startsWith("Open ") && !opt.getName().endsWith("...")) this.startPeek(opt);
            }
            return true;
         }
         case "reset" -> {
            Row r = (Row) h.payload();
            Object d = r.def().getValue();
            if (d instanceof ConfigColor cc) d = new ConfigColor(cc.getRGB());
            ((Option) r.opt()).setValue(d);
            this.save();
            return true;
         }
         case "hud" -> { this.field_22787.method_1507(new com.turtmod.hud.HudEditorScreen(this)); return true; }
         case "bell" -> { this.bellOpen = true; com.turtmod.ui.shell.ShellToasts.markRead(); return true; }
         case "keys" -> { this.save(); this.field_22787.method_1507(new com.turtmod.config.KeybindsScreen(this)); return true; }
         case "skins" -> { this.field_22787.method_1507(new SkinsScreen(this)); return true; }
         case "gallery" -> { this.field_22787.method_1507(new GalleryScreen(this)); return true; }
         case "mods" -> { this.field_22787.method_1507(new ModsScreen(this)); return true; }
         case "whatsNew" -> { this.field_22787.method_1507(new WhatsNewScreen(this)); return true; }
         case "resetAll" -> {
            long now = System.currentTimeMillis();
            if (this.resetArmedAt > 0 && now - this.resetArmedAt < 3000) {
               TurtModClient.resetConfigToDefaults();
               this.resetArmedAt = -1;
               ModuleToastFeature.notify("All settings reset", true);
               if (this.selected != null) this.openModule(this.selected);
               this.rebuildList();
            } else {
               this.resetArmedAt = now;
            }
            return true;
         }
         default -> {
            return false;
         }
      }
   }

   /** Applies a typed slider value (clamped to the slider's range). */
   @SuppressWarnings({"unchecked", "rawtypes"})
   private void commitSliderEdit() {
      Option opt = this.editingSlider;
      this.editingSlider = null;
      if (opt != null && opt.getType() == String.class) {
         {   // empty is allowed: it means "back to the default text"
            opt.setValue(this.editText.trim());
            this.save();
            if (this.selected != null) {   // labels built from the text (e.g. "Load PvP") need a fresh page
               float keep = this.paneScrollTarget;
               this.openModule(this.selected);
               this.paneScrollTarget = this.paneScroll = keep;
               this.pane = 1f;
            }
         }
         return;
      }
      if (opt == null || this.editText.isEmpty() || this.editText.equals("-") || this.editText.equals(".")) return;
      try {
         double v = Double.parseDouble(this.editText);
         double min = ((Number) opt.getMin()).doubleValue(), max = ((Number) opt.getMax()).doubleValue();
         v = Math.max(min, Math.min(max, v));
         if (opt.getType() == Integer.class) opt.setValue((int) Math.round(v));
         else opt.setValue((float) v);
         this.save();
      } catch (NumberFormatException ignored) {
      }
   }

   @SuppressWarnings({"unchecked", "rawtypes"})
   /** Bottom bar while peeking: setting name, value and where it sits on its range. */
   private void drawSimOverlay(class_332 ctx) {
      if (this.field_22787 == null || this.field_22787.field_1705 == null) return;
      var hud = (com.turtmod.mixin.client.InGameHudPreviewAccess) this.field_22787.field_1705;
      switch (com.turtmod.visual.PreviewSim.active()) {
         case PUMPKIN -> hud.turtmod$cameraOverlay(ctx, net.minecraft.class_2960.method_60656("textures/misc/pumpkinblur.png"), 1f);
         case POWDER_SNOW -> hud.turtmod$cameraOverlay(ctx, net.minecraft.class_2960.method_60656("textures/misc/powder_snow_outline.png"), 1f);
         case SPYGLASS -> hud.turtmod$spyglass(ctx, 1f);
         default -> { }
      }
   }

   private void drawPeekBar(class_332 ctx) {
      this.drawPeekBar(ctx, this.field_22789 / 2f, null);
   }

   /** The setting bar centred on {@code cx}; {@code tag} ("Before" / "After") sits above it. */
   private void drawPeekBar(class_332 ctx, float cx, String tag) {
      Option opt = this.draggingSlider != null ? this.draggingSlider : this.peekOpt;
      class_327 f = this.field_22793;
      String name = opt != null ? opt.getName() : (this.selected != null ? this.selected.title() : "");
      String value = "";
      float frac = -1f;
      Object v = opt != null ? opt.getValue() : null;
      if (v instanceof Number n && opt.getMin() instanceof Number lo && opt.getMax() instanceof Number hi) {
         double val = n.doubleValue(), min = lo.doubleValue(), max = hi.doubleValue();
         frac = max > min ? (float) ((val - min) / (max - min)) : 0f;
         value = opt.getType() == Integer.class ? String.valueOf((int) Math.round(val)) : java.math.BigDecimal.valueOf(Math.round(val * 100) / 100.0).stripTrailingZeros().toPlainString();
      } else if (v instanceof Boolean b) {
         value = b ? "On" : "Off";
      } else if (v instanceof Enum<?> e) {
         String raw = e.name().toLowerCase(java.util.Locale.ROOT).replace('_', ' ');
         value = Character.toUpperCase(raw.charAt(0)) + raw.substring(1);
      } else if (opt == null && this.selected != null) {
         value = this.selected.isOn() ? "On" : "Off";
      }
      float bw = Math.max(220, Paint.uiWidth(f, name) + Paint.uiWidth(f, value) + 40), bh = 30;
      bw = Math.min(bw, Math.max(160, (this.field_22789 - cx) * 2f - 16));
      float bx = cx - bw / 2f, by = this.field_22790 - bh - 64;
      if (tag != null) {
         boolean before = tag.equals("Before");
         float tw = Paint.uiWidth(f, tag) + 12;
         PixelBox.shape(ctx, bx, by - 16, tw, 13, 3, before ? 0xE0303438 : 0xE0264F1E);
         ctx.method_51433(f, tag, (int) bx + 6, (int) by - 13, before ? 0xFFB8BEC4 : 0xFF9CF27A, false);
      }
      PixelBox.shape(ctx, bx, by, bw, bh, 4, 0xE0101412);
      ctx.method_51433(f, name, (int) bx + 10, (int) by + 6, 0xFFE8E8E8, false);
      ctx.method_51433(f, value, (int) (bx + bw - 10 - Paint.uiWidth(f, value)), (int) by + 6, 0xFF7CD957, false);
      if (frac >= 0f) {
         Paint.rect(ctx, bx + 10, by + 20, bw - 20, 3, 0x55FFFFFF);
         Paint.rect(ctx, bx + 10, by + 20, (bw - 20) * frac, 3, 0xFF7CD957);
      } else {
         if (tag == null && this.peek > 0.01f) Paint.uiTextScaled(ctx, f, "Click to go back", bx + 10, by + 19, 0.7f, 0x99FFFFFF);
      }
   }

   private void applySlider(double mx) {
      Option opt = this.draggingSlider;
      if (opt == null || this.dragTrackW <= 0) return;
      double t = Math.max(0, Math.min(1, (mx - this.dragTrackX) / this.dragTrackW));
      double min = ((Number) opt.getMin()).doubleValue(), max = ((Number) opt.getMax()).doubleValue();
      double step = opt.getIncrement() != null ? ((Number) opt.getIncrement()).doubleValue() : 0;
      if (net.minecraft.class_310.method_1551() != null && net.minecraft.class_3675.method_15987(net.minecraft.class_310.method_1551().method_22683(), 340)) {
         double range = max - min;   // Shift held: big, round steps (range / 10, rounded to 1 / 5 / 10 / 25 / 50 ...)
         double coarse = range / 10;
         double[] nice = {0.1, 0.25, 0.5, 1, 5, 10, 25, 50, 100, 250, 500, 1000};
         for (double n : nice) if (n >= coarse) { coarse = n; break; }
         step = Math.max(step, coarse);
      }
      double v = min + (max - min) * t;
      if (step > 0) v = min + Math.round((v - min) / step) * step;
      v = Math.max(min, Math.min(max, v));
      if (opt.getType() == Integer.class) opt.setValue((int) Math.round(v));
      else opt.setValue((float) v);
   }

   @Override
   public boolean method_25403(class_11909 click, double dx, double dy) {
      click = this.sc(click);
      dx /= this.uiK;
      dy /= this.uiK;
      if (this.picker != null) {
         this.picker.mouseDragged(click.comp_4798(), click.comp_4799());
         return true;
      }
      if (this.draggingSlider != null) {
         this.applySlider(click.comp_4798());
         return true;
      }
      if (this.pressRow != null) {   // dragged far enough: it's a reorder, not a click
         if (this.dragRow == null && Math.abs(click.comp_4799() - this.pressY) > 4) this.dragRow = (MenuModules.Module) this.pressRow.payload();
         this.dragMouseY = (float) click.comp_4799();
         this.dragMouseX = (float) click.comp_4798();
         return true;
      }
      return super.method_25403(click, dx, dy);
   }

   @Override
   public boolean method_25406(class_11909 click) {
      click = this.sc(click);
      if (this.picker != null) {
         this.picker.mouseReleased();
      }
      Option<?> released = this.draggingSlider;
      if (this.draggingSlider != null) this.save();
      this.draggingSlider = null;
      if (released != null) this.startPeek(released);
      if (this.pressRow != null) {
         Hit pressed = this.pressRow;
         this.pressRow = null;
         if (this.dragRow == null) {
            this.onHit(pressed, click.comp_4798(), click.comp_4799(), 0);   // a plain click: open it
         } else {
            this.dropRow(click.comp_4799());
         }
         this.dragRow = null;
         return true;
      }
      return super.method_25406(click);
   }

   @Override
   public boolean method_25401(double mx, double my, double h, double v) {
      mx /= this.uiK;
      my /= this.uiK;
      if (this.picker != null || this.palette != null) return true;
      for (Hit hit : this.hits) {
         if (hit.kind().equals("sideArea") && hit.in(mx, my)) {
            this.sideScrollTarget = (float) Math.max(0, Math.min(this.sideMax, this.sideScrollTarget - v * 28));
            return true;
         }
      }
      for (Hit hit : this.hits) {
         if (hit.kind().equals("paneArea") && hit.in(mx, my)) {
            this.paneScrollTarget = (float) Math.max(0, Math.min(this.paneMax, this.paneScrollTarget - v * 28));
            return true;
         }
      }
      for (Hit hit : this.hits) {
         if (hit.kind().equals("listArea") && hit.in(mx, my)) {
            this.listScrollTarget = (float) Math.max(0, Math.min(this.listMax, this.listScrollTarget - v * 28));
            return true;
         }
      }
      return super.method_25401(mx, my, h, v);
   }

   @Override
   public boolean method_25400(class_11905 input) {
      char ch = (char) input.comp_4793();
      if (this.palette != null) {
         this.palette.chr(ch);
         return true;
      }
      if (this.editingSlider != null && this.editingSlider.getType() == String.class) {
         if (ch >= ' ' && ch != 127 && this.editText.length() < 24) this.editText += ch;
         return true;
      }
      if (this.editingSlider != null) {
         if ((ch >= '0' && ch <= '9') || ch == '.' || (ch == '-' && this.editText.isEmpty())) {
            if (this.editText.length() < 8) this.editText += ch;
         }
         return true;
      }
      if (this.picker != null) {
         this.picker.charTyped(ch);
         return true;
      }
      if (ch >= ' ' && ch != 127 && this.onPage()) {   // on a page: filter that page's settings
         if (this.pageQuery.length() < 32) {
            this.pageQuery += ch;
            this.paneScrollTarget = 0;
         }
         return true;
      }
      if (ch >= ' ' && ch != 127 && this.query.length() < 32) {
         this.query += ch;
         this.listScrollTarget = 0;
         this.rebuildList();
         return true;
      }
      return super.method_25400(input);
   }

   @Override
   public boolean method_25404(class_11908 input) {
      if (this.tourStep >= 0) {
         int k = input.comp_4795();
         if (k == 256) this.endTour();
         else if (k == 257 || k == 335 || k == 32) { if (++this.tourStep >= TOUR.length) this.endTour(); }
         return true;
      }
      int key = input.comp_4795();
      if (this.palette != null) {
         this.palette.key(key);
         if (this.palette.closed()) this.palette = null;
         return true;
      }
      if (key == 75 && (input.comp_4797() & 2) != 0 && this.picker == null) {   // Ctrl+K
         this.commitSliderEdit();
         this.openPalette();
         return true;
      }
      if (this.editingSlider != null) {
         if (key == 257 || key == 335) this.commitSliderEdit();                // Enter
         else if (key == 256) this.editingSlider = null;                      // Esc: cancel
         else if (key == 259 && !this.editText.isEmpty()) this.editText = this.editText.substring(0, this.editText.length() - 1);
         return true;
      }
      if (this.picker != null) {
         if (key == 256 && !this.picker.isEditingField()) {
            this.picker.remember();
            this.picker = null;
            this.save();
            return true;
         }
         this.picker.keyPressed(key);
         return true;
      }
      if (this.onPage() && !this.pageQuery.isEmpty() && (key == 259 || key == 256)) {   // backspace / Esc on a page filter
         this.pageQuery = key == 256 ? "" : this.pageQuery.substring(0, this.pageQuery.length() - 1);
         return true;
      }
      if (key == 259 && !this.query.isEmpty()) { // backspace
         this.query = this.query.substring(0, this.query.length() - 1);
         this.rebuildList();
         return true;
      }
      if (key == 256) { // escape: clear search -> close page -> close menu
         if (!this.query.isEmpty()) {
            this.query = "";
            this.rebuildList();
            return true;
         }
         if (this.selected != null) {
            this.openModule(null);
            return true;
         }
      }
      return super.method_25404(input);
   }

   @Override
   public void method_25419() {
      this.save();
      this.field_22787.method_1507(this.parent);
   }
}
