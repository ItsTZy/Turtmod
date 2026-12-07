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
      TRACK_OFF = t.line;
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
      float a = Math.min(1f, Math.max(0f, (now - this.tipSince - 350) / 120f));
      if (a <= 0f) return;
      class_327 f = font();
      float k = 0.8f;
      int maxW = 190;
      java.util.List<String> lines = new ArrayList<>();
      StringBuilder line = new StringBuilder();
      for (String word : this.tipText.split(" ")) {
         String next = line.length() == 0 ? word : line + " " + word;
         if (f.method_1727(next) * k > maxW && line.length() > 0) {
            lines.add(line.toString());
            line = new StringBuilder(word);
         } else {
            line = new StringBuilder(next);
         }
      }
      if (line.length() > 0) lines.add(line.toString());
      float tw = 0;
      for (String l : lines) tw = Math.max(tw, f.method_1727(l) * k);
      float bw = tw + 12, bh = lines.size() * 9 + 8;
      float bx = Math.min(mx + 10, sw - bw - 4), by = my + 14;
      if (by + bh > sh - 4) by = my - bh - 6;
      Paint.round(ctx, bx, by, bw, bh, 5, Paint.alpha(PANEL, a));
      com.turtmod.ui.kit.PixelBox.box(ctx, bx, by, bw, bh, Paint.alpha(PANEL, a), Paint.alpha(LINE, a));
      float ty = by + 5;
      for (String l : lines) {
         Paint.textScaled(ctx, f, l, bx + 6, ty, k, Paint.alpha(MUTED, a));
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
   private final List<MenuModules.Module> visible = new ArrayList<>();
   /** Search result per module: "" = module itself matched, otherwise the matching setting name. */
   private final Map<MenuModules.Module, String> searchVia = new HashMap<>();
   private MenuModules.Module selected;
   /** Round 12: 0..1, how far the panel has slid aside to show the real world (live previews). */
   private float aside;

   /** A module whose preview is the real world behind the menu, and a world to show. */
   private boolean liveWorld() {
      return this.selected != null && this.field_22787 != null && this.field_22787.field_1687 != null
         && MenuPreviews.liveKind(this.selected.kind()) && this.query.trim().isEmpty() && this.section == null;
   }

   @Override
   public void method_25420(class_332 ctx, int mx, int my, float delta) {
      if (this.aside > 0.01f) return;   // live preview: no blur or darkening over the world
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
      if (m != null) {
         this.section = null;
         lastSection = null;
      }
      this.selected = m;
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
               new Option<Tokens.Theme>("Menu Theme", () -> Tokens.Theme.MIDNIGHT_TURTLE, v -> { }, Tokens.Theme.class, null, null, null), null));
            out.add(new Row("TurtMod menus", new Option<ConfigColor>("Menu Accent Colour", () -> new ConfigColor(0xFF000000 | c.misc.shellAccent), v -> {
               if (v != null) c.misc.shellAccent = v.getRGB() & 0xFFFFFF;
               ConfigManager.save(cfg());
            }, ConfigColor.class, null, null, null), null, null));
            this.addKind(out, ModuleKind.THEME_SETTINGS, c, "HUD theme", null);
            this.addKind(out, ModuleKind.TURT_BUTTONS, c, null, null);
            this.addKind(out, ModuleKind.MODULE_TOASTS, c, null, null);
         }
         case MENUS -> {
            this.addKind(out, ModuleKind.SERVER_TOOLS, c, "Main menu & servers", n -> !isReconnect(n));
            out.add(new Row("Worlds", boolOpt("TurtMod Worlds Browser", () -> c.misc.shellWorlds, v -> c.misc.shellWorlds = v), null, null));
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
            out.add(new Row("Loading screen", boolOpt("TurtMod Loading Screen", () -> c.misc.turtLoadingScreen, v -> c.misc.turtLoadingScreen = v), null, null));
            out.add(new Row("Loading screen", boolOpt("TurtMod Join Screen (worlds and servers)", () -> c.misc.turtJoinScreen, v -> c.misc.turtJoinScreen = v), null, null));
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

   private static final float KEY_H = 18f, PROFILE_H = 24f;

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
         if (hov) Paint.round(ctx, x, cy, w, h - 2, 5, 0x08FFFFFF);
         String lab = ki.label() + (ki.conflict() ? "  !" : "");
         float kw = Math.min(110, f.method_1727(lab) + 12);
         Paint.text(ctx, f, Paint.fit(f, ki.entry().name(), w - kw - 24, 1f), x + 8, cy + 5, TEXT);
         float kx = x + w - kw - 6;
         Paint.round(ctx, kx, cy + 2, kw, 13, 4, hov ? SURFACE_2 : SURFACE);
         Paint.text(ctx, f, Paint.fit(f, lab, kw - 8, 1f), kx + 6, cy + 5, ki.conflict() ? DANGER : ki.label().equals("None") ? FAINT : TEXT);
         this.addHit(new Hit("keyRow", x, cy, w, h - 2, ki.entry()));
         if (hov) this.hoverTip(ki, "Click to change. Right click to unbind." + (ki.conflict() ? " This key is also used by something else." : ""));
      } else if (sp instanceof ProfileItem pi) {
         ProfileManager.Profile act = ProfileManager.active();
         boolean active = act != null && act.id.equals(pi.profile().id);
         Paint.round(ctx, x + 4, cy + 1, w - 8, h - 4, 6, active ? Paint.mix(SURFACE, ACCENT, 0.16f) : hov ? SURFACE_2 : SURFACE);
         if (active) Paint.round(ctx, x + 4, cy + 6, 2, h - 14, 1, ACCENT);
         ShellIcons.draw(ctx, ShellIcons.USER, x + 12, cy + 6, 10, active ? ACCENT : MUTED);
         Paint.text(ctx, f, Paint.fit(f, pi.profile().name, w * 0.5f, 1f), x + 28, cy + 4, TEXT);
         int servers = pi.profile().servers == null ? 0 : pi.profile().servers.size();
         String sub = active ? "Active" : "Click to switch";
         if (servers > 0) sub += " \u00b7 auto on " + servers + " server" + (servers == 1 ? "" : "s");
         Paint.textScaled(ctx, f, sub, x + 28, cy + 13.5f, 0.72f, active ? ACCENT : MUTED);
         if (!active) this.addHit(new Hit("profileRow", x + 4, cy + 1, w - 8, h - 4, pi.profile()));
      } else if (sp == Special.PERF) {
         List<com.turtmod.utils.Guard.Stat> st = this.perf();
         Paint.round(ctx, x + 4, cy, w - 8, h - 4, 6, SURFACE);
         float cA = x + w - 92, cB = x + w - 48;
         Paint.textScaled(ctx, f, "FEATURE", x + 12, cy + 6, 0.7f, FAINT);
         Paint.textScaled(ctx, f, "AVG \u00b5s", cA, cy + 6, 0.7f, FAINT);
         Paint.textScaled(ctx, f, "PEAK \u00b5s", cB, cy + 6, 0.7f, FAINT);
         float ry = cy + 17;
         if (st.isEmpty()) Paint.textScaled(ctx, f, "Nothing measured yet. Play for a bit and come back.", x + 12, ry + 1, 0.75f, MUTED);
         for (int i = 0; i < Math.min(12, st.size()); i++) {
            com.turtmod.utils.Guard.Stat s = st.get(i);
            int col = s.tripped() ? DANGER : s.avgNs > 200_000 ? 0xFFE7C35A : TEXT;
            Paint.textScaled(ctx, f, Paint.fit(f, s.name + (s.tripped() ? " (paused)" : s.errors > 0 ? " (" + s.errors + " errors)" : ""), cA - x - 20, 0.8f), x + 12, ry + 1, 0.8f, col);
            Paint.textScaled(ctx, f, micros(s.avgNs), cA, ry + 1, 0.8f, MUTED);
            Paint.textScaled(ctx, f, micros(s.peakNs), cB, ry + 1, 0.8f, MUTED);
            ry += 11;
         }
      } else if (sp == Special.ABOUT) {
         Paint.round(ctx, x + 4, cy, w - 8, h - 4, 6, SURFACE);
         TurtModuleIcons.drawItem(ctx, TurtModuleIcons.forModule("Enable TurtMod"), (int) (x + 12), (int) (cy + 11));
         Paint.text(ctx, f, "TurtMod " + com.turtmod.utils.UpdateChecker.currentVersion(), x + 34, cy + 7, TEXT);
         Paint.textScaled(ctx, f, "Minecraft 1.21.11 \u00b7 Fabric", x + 34, cy + 18, 0.75f, MUTED);
         String upd = com.turtmod.utils.UpdateChecker.newerVersion();
         Paint.textScaled(ctx, f, upd != null ? "Update " + upd + " is on Modrinth" : "No newer version found", x + 34, cy + 28, 0.75f, upd != null ? ACCENT : FAINT);
      }
      return cy + h;
   }

   // ================================================================== render

   @Override
   public void method_25394(class_332 ctx, int mouseX, int mouseY, float delta) {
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
      this.hits.clear();
      if (this.devModule != null) {
         MenuModules.Module dm = this.devModule;
         this.devModule = null;
         this.openModule(dm);
      }

      int sw = this.field_22789, sh = this.field_22790;
      float maxW = Math.max(620, Math.min(860, sw * 0.62f)), maxH = Math.max(340, Math.min(480, sh * 0.78f));
      this.pw = Math.min(sw - 8, Math.max(320, Math.min(sw - 24, maxW)));
      this.ph = Math.min(sh - 8, Math.max(220, Math.min(sh - 24, maxH)));
      this.px = (sw - this.pw) / 2f;
      this.py = (sh - this.ph) / 2f + com.turtmod.ui.Motion.slide((1f - this.open) * 6f);
      boolean live = this.liveWorld();
      this.aside = Paint.approach(this.aside, live ? 1f : 0f, dt, 10f);
      if (live) com.turtmod.visual.FullbrightFeature.markLivePreview();   // lightmap keeps updating while paused
      if (this.aside > 0.001f) {   // slide to the left edge, narrower, so the world shows on the right
         float asideW = Math.min(this.pw, Math.max(320, sw * 0.56f));
         this.pw = this.pw + (asideW - this.pw) * this.aside;
         this.px = this.px + (Math.min(8, (sw - this.pw) / 2f) - this.px) * this.aside;
      }

      float a = this.open;
      Paint.shadow(ctx, px, py, pw, ph, 10, 10, 0xFF000000);
      PixelBox.box(ctx, px, py, pw, ph, Paint.alpha(PANEL, a), LINE);

      this.drawHeader(ctx, mouseX, mouseY);
      Paint.rect(ctx, px, py + 29, pw, 2, LINE);

      float bodyY = py + 31, bodyH = ph - 30 - 26;
      float sbW = pw < 460 ? 30 : pw < 540 ? 108 : 122;   // narrow: icon rail
      this.drawSidebar(ctx, mouseX, mouseY, px, bodyY, sbW, bodyH);
      float cx0 = px + sbW, cw = pw - sbW;
      boolean searching = !this.query.trim().isEmpty();
      if (this.section != null && !searching) {
         float slide = com.turtmod.ui.Motion.slide((1f - this.pane) * 10f);
         this.drawPane(ctx, mouseX, mouseY, cx0 + slide, bodyY, cw - 6, bodyH);
      } else {
         float paneW = this.selected != null ? cw : 0;   // the module page takes the whole content area (‹ Back returns)
         this.listX = cx0;
         this.listW = cw - paneW;
         if (this.listW > 1) this.drawList(ctx, mouseX, mouseY, cx0, bodyY, this.listW, bodyH);
         if (this.selected != null) {
            float slide = com.turtmod.ui.Motion.slide((1f - this.pane) * 14f);
            this.drawPane(ctx, mouseX, mouseY, cx0 + this.listW + slide, bodyY, paneW, bodyH);
         }
      }
      this.drawFooter(ctx, mouseX, mouseY);
      ShellToasts.render(ctx, font(), px + pw / 2f, py + ph - 32);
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
         Paint.round(ctx, mouseX + 8, mouseY - 6, font().method_1727(lab) + 10, 13, 4, 0xF0121519);
         Paint.text(ctx, font(), lab, mouseX + 13, mouseY - 3, TEXT);
      }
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
      if (cmd.equals("skins")) return new SkinsScreen(parent);
      if (cmd.equals("keymap")) return new com.turtmod.config.KeyboardMapScreen(parent);
      if (cmd.equals("keys")) return new com.turtmod.config.KeybindsScreen(parent);
      if (cmd.equals("profiles")) return new ProfilesScreen(parent);
      if (cmd.equals("f3order")) return new com.turtmod.config.CleanF3OrderScreen(parent);
      if (cmd.startsWith("modcfg:")) {   // dev: another mod's config screen through Mod Menu
         try {
            Object scr = Class.forName("com.terraformersmc.modmenu.ModMenu").getMethod("getConfigScreen", String.class, class_437.class).invoke(null, cmd.substring(7), parent);
            if (scr instanceof class_437 cs) return cs;
         } catch (ReflectiveOperationException e) {
            System.out.println("modcfg failed: " + e);
         }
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
         {"What's new", "Changes in this version", "whats new changelog"}};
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
                  case 4 -> this.go(new ModsScreen(this));
                  default -> this.go(new WhatsNewScreen(this));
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

   private void drawSidebar(class_332 ctx, int mx, int my, float x, float y, float w, float h) {
      class_327 f = font();
      Paint.rect(ctx, x + w - 1, y, 1, h, LINE);
      ctx.method_44379((int) x, (int) y, (int) (x + w - 1), (int) (y + h));
      this.clipTop = y;
      this.clipBottom = y + h;
      float cy = y + 6 - this.sideScroll;
      boolean searching = !this.query.trim().isEmpty();
      float itemH = 20;   // room for full-size 16px item icons
      if (w >= 60) { Kit.drawHeading(ctx, f, "Modules", x + 10, cy + 1, 1, Paint.mix(MUTED, TEXT, 0.55f)); Paint.rect(ctx, x + 10, cy + 10, w - 21, 1, LINE); }
      cy += 14;
      for (String t : MenuModules.TABS) {
         boolean active = !searching && this.section == null && t.equals(this.tab);
         this.sideItem(ctx, mx, my, x, cy, w, itemH, tabIcon(t), t, String.valueOf(this.tabCounts.getOrDefault(t, 0)), active, "tab", t);
         cy += itemH;
      }
      cy += 6;
      if (w >= 60) { Kit.drawHeading(ctx, f, "General", x + 10, cy + 1, 1, Paint.mix(MUTED, TEXT, 0.55f)); Paint.rect(ctx, x + 10, cy + 10, w - 21, 1, LINE); }
      cy += 14;
      for (Section s : Section.values()) {
         boolean active = !searching && this.section == s;
         this.sideItem(ctx, mx, my, x, cy, w, itemH, s.icon, s.title, null, active, "section", s);
         cy += itemH;
      }
      float contentH = cy + this.sideScroll - y + 4;
      this.sideMax = Math.max(0, contentH - h);
      this.sideScrollTarget = Math.max(0, Math.min(this.sideScrollTarget, this.sideMax));
      this.clipTop = -1e9f;
      this.clipBottom = 1e9f;
      this.hits.add(new Hit("sideArea", x, y, w, h, null));
      ctx.method_44380();
      this.scrollbar(ctx, x + w - 5, y, h, this.sideScroll, this.sideMax, contentH);
   }

   /** Sidebar icons: real Minecraft items (tabs and General pages, by label). */
   private static final Map<String, String> SIDE_ITEMS = Map.ofEntries(
      Map.entry("All", "compass"), Map.entry("Visual", "spyglass"), Map.entry("HUD", "clock"), Map.entry("Combat", "iron_sword"),
      Map.entry("Utility", "iron_pickaxe"), Map.entry("Favourites", "nether_star"), Map.entry("Hidden", "ender_eye"),
      Map.entry("Appearance", "painting"), Map.entry("Menus", "item_frame"), Map.entry("Keybinds", "tripwire_hook"),
      Map.entry("Profiles", "name_tag"), Map.entry("Performance", "redstone"), Map.entry("Gameplay QoL", "chest"),
      Map.entry("Integrations", "ender_pearl"), Map.entry("Tools", "crafting_table"), Map.entry("About", "book"));

   private void sideItem(class_332 ctx, int mx, int my, float x, float cy, float w, float ih, String[] icon, String label, String count,
                         boolean active, String kind, Object payload) {
      class_327 f = font();
      float rx = x + 4, rw = w - 9;
      boolean rail = w < 60;   // icon rail: icons only, the name shows as a tooltip
      boolean hov = mx >= rx && mx < rx + rw && my >= cy && my < cy + ih - 1 && my >= this.clipTop && my < this.clipBottom && this.picker == null;
      float k = this.anim.merge("side:" + label, active ? 1f : 0f, (o, z) -> o);
      k = Paint.approach(k, active ? 1f : 0f, this.frameDt, 16f);
      this.anim.put("side:" + label, k);
      if (k > 0.5f) {   // selected: an outlined card (accent-tinted fill, accent-ish 1px border)
         PixelBox.box(ctx, rx, cy, rw, ih - 1, Paint.mix(SURFACE_2, ACCENT_WEAK, 0.9f), Paint.mix(LINE, ACCENT, 0.55f));
      } else if (k > 0.01f || hov) PixelBox.shape(ctx, rx, cy, rw, ih - 1, 1, Paint.mix(hov ? ROW_HOVER : Paint.alpha(ROW_HOVER, 0f), SURFACE_2, k));
      int col = active ? Tokens.cur().accentText : hov ? Paint.mix(MUTED, TEXT, 0.6f) : MUTED;
      String itemId = SIDE_ITEMS.get(label);
      if (rail) {
         if (itemId != null) com.turtmod.ui.kit.ItemIcon.draw(ctx, itemId, rx + (rw - 16) / 2f, cy + 1.5f, 16);
         else ShellIcons.draw(ctx, icon, rx + (rw - 11) / 2f, cy + 4f, 11, active ? ACCENT : col);
         if (hov) this.hoverTip("side:" + label, label);
      } else {
         if (itemId != null) com.turtmod.ui.kit.ItemIcon.draw(ctx, itemId, rx + 3, cy + 1.5f, 16);   // real items, full size
         else ShellIcons.draw(ctx, icon, rx + 5, cy + 4f, 11, active ? ACCENT : col);
         float countW = count != null ? f.method_1727(count) * 0.72f + 4 : 0;
         Paint.text(ctx, f, Paint.fit(f, label, rw - 28 - countW, 1f), rx + 23, cy + 6f, col);
         if (count != null) Paint.textScaled(ctx, f, count, rx + rw - countW - 2, cy + 7.5f, 0.72f, FAINT);
      }
      this.addHit(new Hit(kind, rx, cy, rw, ih - 1, payload));
   }

   // ── first-open tour (like the HUD editor's): a few steps that spotlight the real parts of the menu ──
   private int tourStep = -1;
   private float[] tourBtn = new float[8];
   private static final String[][] TOUR = {
      {null, "Welcome to TurtMod", "Everything lives in this menu. Right Shift opens it, and \\ opens a quick search over the game."},
      {"search", "Search", "Just type: \"bright\", \"hitbox\", \"lag\"... Small typos are fine, and a result opens right at that setting."},
      {"side", "Sidebar", "Modules are sorted into Visual, HUD, Combat and Utility. General settings (menus, keybinds, profiles, performance) sit below them."},
      {"row", "Modules", "Click a module to see its settings. The switch on the right turns it on or off. Everything starts off."},
      {"hud", "Editor and more", "Edit HUD moves and resizes everything on screen. Ctrl+K searches everything, and General \u203a Tools has the wardrobe, gallery and mods."}};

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
            Hit last = this.firstHit("resetAll");
            if (h != null && last != null) { hx = h.x(); hy = h.y(); hw = last.x() + last.w() - h.x(); hh = h.h(); }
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
      java.util.List<net.minecraft.class_5481> lines = f.method_1728(net.minecraft.class_2561.method_43470(st[2]), (int) (cw - 20));
      float ch = 40 + lines.size() * 10 + 18;
      float cx = (sw - cw) / 2f, cy;
      if (hx < 0) cy = (sh - ch) / 2f;
      else cy = hy + hh + 10 + ch < sh - 6 ? hy + hh + 10 : Math.max(6, hy - ch - 10);
      Paint.shadow(ctx, cx, cy, cw, ch, 8, 8, 0xFF000000);
      Paint.round(ctx, cx, cy, cw, ch, 8, 0xF8121519);
      Paint.text(ctx, f, (this.tourStep + 1) + " / " + TOUR.length, cx + 10, cy + 9, FAINT);
      Paint.text(ctx, f, st[1], cx + 10, cy + 22, TEXT);
      float ly = cy + 36;
      for (net.minecraft.class_5481 l : lines) {
         ctx.method_51430(f, l, Math.round(cx + 10), Math.round(ly), MUTED, false);
         ly += 10;
      }
      String next = this.tourStep == TOUR.length - 1 ? "Got it" : "Next";
      float bw = f.method_1727(next) + 14, bx = cx + cw - bw - 8, by = cy + ch - 21;
      boolean hov = mx >= bx && mx < bx + bw && my >= by && my < by + 15;
      Paint.round(ctx, bx, by, bw, 15, 4, hov ? Paint.mix(ACCENT, 0xFFFFFFFF, 0.07f) : ACCENT);
      Paint.text(ctx, f, next, bx + 7, by + 4, ACCENT_INK);
      if (this.tourStep < TOUR.length - 1) Paint.text(ctx, f, "Skip (Esc)", cx + 10, by + 4, FAINT);
   }

   private void drawHeader(class_332 ctx, int mx, int my) {
      class_327 f = font();
      Tokens t = Tokens.cur();
      // title bar: its own shade with a 2px divider under it (the body starts below)
      PixelBox.shape(ctx, px + 1, py + 1, pw - 2, 28, 1, t.light > 0.5f ? Paint.mix(t.card, 0xFFFFFFFF, 0.6f) : t.raised);
      // brand: the shell tile + name in the pixel font
      PixelBox.scute(ctx, px + 9, py + 7, 16, Paint.mix(t.well, ACCENT, 0.25f));
      TurtModuleIcons.drawItem(ctx, TurtModuleIcons.forModule("Enable TurtMod"), (int) px + 9, (int) py + 7);
      boolean narrow = pw < 460;
      if (!narrow) Kit.drawHeading(ctx, f, "TurtMod", px + 30, py + 11, 1, TEXT);

      // search box
      float sx = px + (narrow ? 30 : 84), sy = py + 7, sW = pw - (sx - px) - 92, sH = 17;
      boolean hasQuery = !this.query.isEmpty();
      PixelBox.box(ctx, sx, sy, sW, sH, t.light > 0.5f ? t.card : t.well, hasQuery ? ACCENT : LINE);
      String shown = hasQuery ? this.query + (com.turtmod.ui.Motion.caretOn() ? "_" : "") : "Type to search modules and settings";
      Paint.text(ctx, f, Paint.fit(f, shown, sW - 14, 1f), sx + 7, sy + 5, hasQuery ? TEXT : FAINT);
      this.hits.add(new Hit("search", sx, sy, sW, sH, null));

      // master switch
      TurtModConfig c = cfg();
      boolean master = c != null && c.misc.enabled;
      float tx = px + pw - 62, ty = py + 8;
      IOToggle.draw(ctx, f, "master", tx, ty, master, Kit.state(mx, my, tx, ty, 30, 14, true));
      this.hits.add(new Hit("master", tx - 2, ty - 2, 34, 18, null));
      if (mx >= tx && mx < tx + 30 && my >= ty && my < ty + 14) this.hoverTip("master", master ? "TurtMod is on. Click to turn every module off at once." : "TurtMod is off. Click to turn it back on.");

      // close
      float cx = px + pw - 24, cy = py + 7;
      TurtButton.draw(ctx, f, "close", cx, cy, 17, 17, "×", TurtButton.Variant.GHOST, Kit.state(mx, my, cx, cy, 17, 17, true));
      this.hits.add(new Hit("close", cx, cy, 17, 17, null));
   }

   private void drawList(class_332 ctx, int mx, int my, float x, float y, float w, float h) {
      class_327 f = font();
      ctx.method_44379((int) x, (int) y, (int) (x + w), (int) (y + h));
      this.clipTop = y;
      this.clipBottom = y + h;
      float cy = y + 6 - this.listScroll;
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
         Paint.text(ctx, f, Paint.fit(f, msg, w - 24, 1f), x + 12, cy + 10, MUTED);
         Paint.textScaled(ctx, f, Paint.fit(f, tip, w - 24, 0.75f), x + 12, cy + 24, 0.75f, FAINT);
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
            Paint.text(ctx, f, Paint.fit(f, s.title, rw - 50, 1f), rx + 30, cy + 5, TEXT);
            String sub = "General \u203a " + s.title + (via.isEmpty() ? "" : " \u00b7 " + via);
            Paint.textScaled(ctx, f, Paint.fit(f, sub, rw - 46, 0.72f), rx + 30, cy + 15.5f, 0.72f, MUTED);
            Paint.text(ctx, f, "\u203a", rx + rw - 12, cy + 8, hov ? TEXT : MUTED);
            this.addHit(new Hit("sectionResult", rx, cy, rw, ROW_H - 2, sr));
         }
         cy += ROW_H;
      }
      // module cards: same 16:9 picture, name, one line, I/O switch; up to 4 per row, 8 px gaps
      List<String> pins = cfg() != null ? cfg().misc.pinnedModules : null;
      int gx = Math.round(x + 8), gw = Math.round(w - 16), gap = 8;
      int cols = Math.max(1, Math.min(4, (gw + gap) / (150 + gap)));
      int cardW = (gw - (cols - 1) * gap) / cols;
      int picH = 0;
      int cardH = 50;
      int idx = 0;
      for (MenuModules.Module m : this.visible) {
         int col = idx % cols;
         if (col == 0 && idx > 0) cy += cardH + gap;
         idx++;
         float cx = gx + col * (cardW + gap);
         if (cy + cardH < y || cy > y + h) continue;   // scrolled out: draw nothing
         this.moduleCard(ctx, mx, my, m, cx, Math.round(cy), cardW, cardH, picH, q, pins, y, h);
      }
      if (!this.visible.isEmpty()) cy += cardH + gap;
      float contentH = cy + this.listScroll - (y + 6);
      this.listMax = Math.max(0, contentH - h + 8);
      this.listScrollTarget = Math.max(0, Math.min(this.listScrollTarget, this.listMax));
      this.clipTop = -1e9f;
      this.clipBottom = 1e9f;
      this.hits.add(new Hit("listArea", x, y, w, h, null));
      ctx.method_44380();
      this.scrollbar(ctx, x + w - 4, y, h, this.listScroll, this.listMax, contentH);
   }

   /** One module card: item tile, category tag, name, one line, switch. Whole card opens the module. */
   private void moduleCard(class_332 ctx, int mx, int my, MenuModules.Module m, float x, float y0, int w, int h, int picH,
                           String q, List<String> pins, float clipY, float clipH) {
      class_327 f = font();
      Tokens t = Tokens.cur();
      boolean inClip = my >= clipY && my < clipY + clipH && this.picker == null && this.dragRow == null;
      boolean hov = inClip && mx >= x && mx < x + w && my >= y0 && my < y0 + h;
      float lift = Math.round(Kit.anim("card:" + m.name(), hov ? 1f : 0f, Tokens.HOVER_MS));
      float y = y0 - lift;
      boolean on = !m.hasSwitch() || m.isOn();
      boolean sel = m == this.selected;
      int cat = Tokens.category(m.tab());
      int border = sel ? ACCENT : hov ? Paint.mix(LINE, ACCENT, 0.55f) : LINE;
      PixelBox.box(ctx, x, y, w, h, hov ? t.hoverOf(SURFACE) : SURFACE, border);

      // item tile: a dark well tinted by the category, the module's real item at 2x (pixel-exact)
      float tile = 36, tx0 = x + 7, ty0 = y + (h - tile) / 2f - 1;
      PixelBox.box(ctx, tx0, ty0, tile, tile, Paint.mix(t.well, cat, on ? 0.22f : 0.08f), Paint.mix(t.line, cat, on ? 0.45f : 0.15f));
      class_1799 icon = TurtModuleIcons.forModule(m.name());
      if (icon != null) com.turtmod.ui.kit.ItemIcon.draw(ctx, icon, tx0 + 2, ty0 + 2, tile - 4);
      if (!on) PixelBox.shape(ctx, tx0 + 1, ty0 + 1, tile - 2, tile - 2, 1, Paint.alpha(t.well, 0.5f));   // off: dimmed

      // text column
      float tx = tx0 + tile + 8;
      float textW = x + w - tx - (m.hasSwitch() ? 40 : 8);
      Kit.drawHeading(ctx, f, m.tab(), tx, y + 6, 1, on ? cat : Paint.mix(cat, t.faint, 0.5f));   // category tag
      if (pins != null && pins.contains(m.name()))
         ShellIcons.draw(ctx, ShellIcons.STAR, tx + Kit.headingWidth(f, m.tab(), 1f) + 4, y + 5, 8, t.gold);
      Paint.text(ctx, f, Paint.fit(f, m.title(), textW, 1f), tx, y + 16, on ? TEXT : MUTED);
      String sub = m.about();
      if (!q.isEmpty()) {
         String via = this.searchVia.get(m);
         if (via != null && !via.isEmpty()) sub = "Setting: " + via;
      }
      String shown = Paint.fit(f, sub, x + w - tx - 8, 0.75f);
      Paint.textScaled(ctx, f, shown, tx, y + 29, 0.75f, MUTED);
      if (hov && shown.length() < sub.length()) this.hoverTip("card:" + m.name(), sub);
      this.addHit(new Hit("row", x, y0, w, h, m));
      if (m.hasSwitch()) {
         float sx = x + w - 7 - 30, sy = y + 6;
         IOToggle.draw(ctx, f, "mod:" + m.name(), sx, sy, m.isOn(), inClip ? Kit.state(mx, my, sx, sy, 30, 14, true) : Kit.State.NORMAL);
         this.addHit(new Hit("modToggle", sx - 2, sy - 2, 34, 18, m));
      }
   }

   private boolean showPreview;   // medium widths: the preview pops over the settings when asked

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
      boolean hasPv = m != null && MenuPreviews.has(m.kind()) && !(this.aside > 0.5f && MenuPreviews.liveKind(m.kind()));
      if (m == null && this.section != null) {   // a General page: pixel title + one plain sentence
         Section s = this.section;
         cy += PageHeader.draw(ctx, f, "page", x + 10, cy, w - 20, s.title, s.desc, null, 0, mx, my, null) + 6;
      } else {
         // top row: ‹ Back · (Preview) · Hide · star · switch
         float bh = 16;
         TurtButton.draw(ctx, f, "back", x + 8, cy, 44, bh, "\u2039 Back", TurtButton.Variant.GHOST, Kit.state(mx, my, x + 8, cy, 44, bh, true));
         this.addHit(new Hit("back", x + 8, cy, 44, bh, null));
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
         float hw = f.method_1727(hl) + 12;
         rx -= hw + 4;
         TurtButton.draw(ctx, f, "hide", rx, cy, hw, bh, hl, TurtButton.Variant.SECONDARY, Kit.state(mx, my, rx, cy, hw, bh, true));
         this.addHit(new Hit("hideModule", rx, cy, hw, bh, m));
         boolean twoCol = hasPv && w >= 420;
         if (hasPv && !twoCol) {
            String pl = this.showPreview ? "Hide preview" : "Preview";
            float plw = f.method_1727(pl) + 12;
            rx -= plw + 4;
            TurtButton.draw(ctx, f, "pv", rx, cy, plw, bh, pl, TurtButton.Variant.GHOST, Kit.state(mx, my, rx, cy, plw, bh, true));
            this.addHit(new Hit("togglePreview", rx, cy, plw, bh, null));
         }
         cy += bh + 6;
         // title + one line
         Kit.drawTitle(ctx, f, Paint.fit(f, m.title(), (w - 58) / 2f, 1f), x + 10, cy, t);
         cy += 19;
         Paint.text(ctx, f, Paint.fit(f, m.about(), w - 20, 1f), x + 10, cy, MUTED);
         cy += 13;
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

      // settings
      String lastGroup = null;
      boolean moduleOn = m == null || !m.hasSwitch() || m.isOn();
      for (Row r : this.rows) {
         if (!Objects.equals(r.group(), lastGroup) && r.group() != null && !r.group().equalsIgnoreCase("Settings")) {
            PageHeader.section(ctx, f, r.group(), x + 12, cy + 5);
            cy += 14;
         }
         lastGroup = r.group();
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
      float contentH = cy + this.paneScroll - (y + 8);
      if (pvW > 0) {   // the preview (drawn last so the settings never paint over it)
         if (pvY + pvH > y && pvY < y + h) {
            PixelBox.box(ctx, pvX, pvY, pvW, pvH, t.well, LINE);
            // camera-frame corner marks
            int mark = Paint.alpha(0xFFFFFFFF, 0.55f);
            float mx0 = pvX + pvW * 0.18f, my0 = pvY + pvH * 0.16f, mx1 = pvX + pvW * 0.82f, my1 = pvY + pvH * 0.84f;
            Paint.rect(ctx, mx1 - 6, my0, 6, 1, mark);
            Paint.rect(ctx, mx1 - 1, my0, 1, 6, mark);
            Paint.rect(ctx, mx0, my1 - 1, 6, 1, mark);
            Paint.rect(ctx, mx0, my1 - 6, 1, 6, mark);
            MenuPreviews.render(ctx, this.field_22787, cfg(), m, pvX + 2, pvY + 2, pvW - 4, pvH - 4, this.time, mx, my);
            if (!m.isOn() && m.hasSwitch()) {
               String off = "Off in game";
               float ow = f.method_1727(off) * 0.75f + 8;
               PixelBox.shape(ctx, pvX + 5, pvY + 5, ow, 11, 1, Paint.alpha(t.well, 0.85f));
               Paint.textScaled(ctx, f, off, pvX + 9, pvY + 7.5f, 0.75f, MUTED);
            }
         }
      }
      this.paneMax = Math.max(0, contentH - h + 10);
      this.paneScrollTarget = Math.max(0, Math.min(this.paneScrollTarget, this.paneMax));
      this.clipTop = -1e9f;
      this.clipBottom = 1e9f;
      this.hits.add(new Hit("paneArea", x, y, w, h, null));
      ctx.method_44380();
      this.scrollbar(ctx, x + w - 4, y, h, this.paneScroll, this.paneMax, contentH);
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
         need += f.method_1727(out[i]) + 12;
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
            Paint.textScaled(ctx, f, Paint.fit(f, label, w - 16, 0.75f), x + 8, cy + 3, 0.75f, MUTED);
            return cy + rh;
         }
         float bw = Math.min(w - 8, f.method_1727(label) + 24);
         TurtButton.draw(ctx, f, "btn", x + 6, cy + 2, bw, 18, Paint.fit(f, label, bw - 8, 1f), TurtButton.Variant.SECONDARY,
            Kit.state(mx, my, x + 6, cy + 2, bw, 18, true));
         this.addHit(new Hit("button", x + 6, cy + 2, bw, 18, opt));
         return cy + rh;
      }

      if (hov) PixelBox.shape(ctx, x, cy, w, rh - 2, 2, Paint.alpha(TEXT, 0.04f));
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
         for (String c : seg) need += f.method_1727(c) + 12;
         ctlW = need + 4;
      } else ctlW = 100;
      String desc = describe(opt);
      boolean hasSub = desc != null && !desc.isEmpty();
      float nameY = hasSub ? cy + 5 : cy + 7;
      float textW = w - ctlW - 26;
      Paint.text(ctx, f, Paint.fit(f, opt.getName(), textW, 1f), x + 12, nameY, Paint.alpha(TEXT, dim));
      if (hasSub) {
         String sub = Paint.fit(f, desc, textW, 0.75f);
         Paint.textScaled(ctx, f, sub, x + 12, cy + 16.5f, 0.75f, Paint.alpha(MUTED, dim));
         if (hov && sub.length() < desc.length()) this.hoverTip(opt, desc);   // the full sentence when it was cut
      }
      if (changed) {
         float dx = x + 4, dy = nameY + 2;
         boolean rhov = mx >= dx - 2 && mx < dx + 6 && my >= dy - 3 && my < dy + 7;
         PixelBox.shape(ctx, dx, dy, 4, 4, 0, rhov ? TEXT : ACCENT);
         if (rhov) this.hoverTip("reset:" + opt.getName(), "Changed from default. Click (or right-click the row) to reset.");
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
            float bw = f.method_1727(val) + 8;
            float bx = Math.round(thx + 3 - bw / 2f), by = ty - 17;
            PixelBox.box(ctx, bx, by, bw, 12, SURFACE_2, ACCENT);
            Paint.text(ctx, f, val, bx + 4, by + 2, TEXT);
         }
         boolean editing = this.editingSlider == opt;
         float vx = tx + tw + 6, vy = Math.round(ctlY - 7);
         if (editing) {   // typed value with a blinking caret
            String shown = this.editText + (com.turtmod.ui.Motion.caretOn() ? "_" : "");
            PixelBox.box(ctx, vx - 2, vy, 36, 14, t.light > 0.5f ? t.card : t.well, ACCENT);
            Paint.text(ctx, f, shown, vx + 2, vy + 3, ACCENT);
         } else {
            Paint.text(ctx, f, val, vx, vy + 3, Paint.alpha(TEXT, dim));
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
         float bw = Math.min(ctlW, f.method_1727(name) + 24);
         float bx = x + w - bw - 6, by = Math.round(ctlY - 8);
         float fy = PixelBox.pressable(ctx, bx, by, bw, 17, t.light > 0.5f ? t.card : t.raised, LINE, Kit.state(mx, my, bx, by, bw, 17, true));
         ShellIcons.draw(ctx, ShellIcons.CHEV_LEFT, bx + 2, fy + 4, 8, FAINT);
         Paint.text(ctx, f, Paint.fit(f, name, bw - 20, 1f), bx + 11, fy + 4, Paint.alpha(TEXT, dim));
         ShellIcons.draw(ctx, ShellIcons.CHEV_RIGHT, bx + bw - 10, fy + 4, 8, FAINT);
         this.addHit(new Hit("enum", bx, by, bw, 17, opt));
      } else if (type == String.class) {   // short text: click to type, Enter applies
         boolean editing = this.editingSlider == opt;
         String shown = editing ? this.editText + (com.turtmod.ui.Motion.caretOn() ? "_" : "") : String.valueOf(opt.getValue());
         float bw = ctlW, bx = x + w - bw - 6, by = Math.round(ctlY - 7);
         PixelBox.box(ctx, bx, by, bw, 14, t.light > 0.5f ? t.card : t.well, editing ? ACCENT : LINE);
         Paint.text(ctx, f, Paint.fit(f, shown, bw - 10, 1f), bx + 5, by + 3, editing ? ACCENT : Paint.alpha(TEXT, dim));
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
      if (changed) this.addHit(new Hit("reset", x + 1, nameY - 1, 10, 10, r));   // on top of the row hits
      return cy + rh;
   }

   private void footerButton(class_332 ctx, int mx, int my, float x, float y, String label, String kind, TurtButton.Variant v) {
      class_327 f = font();
      float w = f.method_1727(label) + 16;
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
      x -= f.method_1727(resetLabel) + 16;
      this.footerButton(ctx, mx, my, x, y, resetLabel, "resetAll", armed ? TurtButton.Variant.DANGER : TurtButton.Variant.SECONDARY);
      x -= f.method_1727("Edit HUD") + 16 + 4;
      this.footerButton(ctx, mx, my, x, y, "Edit HUD", "hud", TurtButton.Variant.PRIMARY);

      // "What's new" link after the status text, with a dot until the newest release has been opened
      boolean justSaved = System.currentTimeMillis() - this.savedAt < 2000;
      String status = update != null ? "Update " + update + " available" : justSaved ? "Saved \u2713" : on + " of " + total + " on \u00b7 Ctrl+K";
      String link = "What's new";
      float lw = f.method_1727(link) * 0.8f;
      float lx = px + 12 + f.method_1727(status) + 12;
      boolean both = lx + lw + 8 < x - 4;
      if (both || update != null) {   // an update notice always wins the space
         Paint.text(ctx, f, status, px + 12, y + 4, update != null || justSaved ? ACCENT : MUTED);
      } else {
         lx = px + 12;   // narrow window: the link takes the module count's place
      }
      if (both || update == null) {
         boolean lh = mx >= lx - 2 && mx < lx + lw + 8 && my >= y + 1 && my < y + 14;
         Paint.textScaled(ctx, f, link, lx, y + 5, 0.8f, lh ? TEXT : MUTED);
         if (WhatsNewScreen.hasUnseen()) PixelBox.shape(ctx, lx + lw + 2, y + 4, 3, 3, 0, ACCENT);
         this.hits.add(new Hit("whatsNew", lx - 2, y + 1, lw + 10, 13, null));
      }
   }

   private void toggle(class_332 ctx, Object key, float x, float y, boolean on) {
      IOToggle.draw(ctx, font(), String.valueOf(key), x - 5, y - 2, on, Kit.State.NORMAL);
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
      if (this.tourStep >= 0) {
         if (++this.tourStep >= TOUR.length) this.endTour();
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
            return true;
         }
         case "enumSet" -> {
            if (button == 1) return false;
            Object[] g = (Object[]) h.payload();
            ((Option) g[0]).setValue(g[1]);
            this.save();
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
            return true;
         }
         case "color" -> {
            if (button == 1) return false;
            Option opt = (Option) h.payload();
            ConfigColor cur = (ConfigColor) opt.getValue();
            this.picker = new TurtColorPicker(cur != null ? cur.getRGB() : 0xFFFFFFFF, opt.getName(), true,
               argb -> opt.setValue(new ConfigColor(argb)), () -> { this.picker = null; this.save(); }, opt.getGradientKey());
            return true;
         }
         case "button" -> {
            Option opt = (Option) h.payload();
            Object action = opt.getValue();
            if (action instanceof Runnable run) run.run();
            if (this.selected != null && this.field_22787 != null && this.field_22787.field_1755 == this) {
               this.openModule(this.selected); // e.g. "Reset to Defaults" changed values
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
         if (!this.editText.isBlank()) {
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
      if (this.picker != null) {
         this.picker.mouseReleased();
      }
      if (this.draggingSlider != null) this.save();
      this.draggingSlider = null;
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
