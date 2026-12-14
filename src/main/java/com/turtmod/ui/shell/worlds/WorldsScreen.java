package com.turtmod.ui.shell.worlds;

import com.turtmod.TurtModClient;
import com.turtmod.config.TurtModConfig;
import com.turtmod.ui.menu.MenuSearch;
import com.turtmod.ui.menu.Paint;
import com.turtmod.ui.menu.TurtMenuScreen;
import com.turtmod.ui.shell.ShellIcons;
import com.turtmod.ui.shell.ShellImages;
import com.turtmod.ui.shell.ShellPalette;
import com.turtmod.ui.shell.ShellScreen;
import com.turtmod.ui.shell.ShellToasts;
import com.turtmod.utils.PlayData;
import com.turtmod.utils.WorldActions;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.class_10799;
import net.minecraft.class_11908;
import net.minecraft.class_2561;
import net.minecraft.class_2960;
import net.minecraft.class_327;
import net.minecraft.class_332;
import net.minecraft.class_34;
import net.minecraft.class_342;
import net.minecraft.class_437;

/**
 * Worlds (round 11): singleplayer worlds as picture cards. Tabs (All / Survival / Creative / Hardcore / Starred /
 * Practice), sort (last played / name / time played), and per world: play, edit (vanilla's screen with backups),
 * re-create, delete, star, mark as Practice, delete TurtMod's thumbnail. Worlds load off the render thread through
 * vanilla's level storage. "Classic list" opens vanilla's screen.
 */
public class WorldsScreen extends ShellScreen {
   public static boolean bypass;
   public static boolean failed;
   /** Open on the Practice tab (Home's Practice). */
   public static String openTab;

   private static final String[] TABS = {"All", "Survival", "Creative", "Hardcore", "Starred", "Practice"};
   private static final String[] SORTS = {"Last played", "Name", "Time played"};
   private static String lastTab = "All";

   private final class_437 parent;
   private List<class_34> worlds;   // null while loading
   private String loadError;
   private final List<class_34> shown = new ArrayList<>();
   private String tab = lastTab;
   private class_342 search;
   private class_34 selected, lastClicked;
   private long lastClickAt;
   private float scroll, scrollTarget, maxScroll;
   private int cols = 1;
   private class_34 menuFor;
   private float menuX, menuY;
   private static final Map<String, Long> SIZES = new ConcurrentHashMap<>();

   public WorldsScreen(class_437 parent) {
      super("Worlds");
      this.parent = parent;
      if (openTab != null) {
         this.tab = openTab;
         openTab = null;
      }
   }

   private static TurtModConfig cfg() {
      return TurtModClient.getConfig();
   }

   @Override
   protected void method_25426() {
      super.method_25426();
      String q = this.search == null ? "" : this.search.method_1882();
      this.search = new class_342(this.field_22793, 0, 0, 120, 14, class_2561.method_43470("Search"));
      this.search.method_1858(false);
      this.search.method_47404(class_2561.method_43470("Search worlds"));
      this.search.method_1852(q);
      this.search.method_1863(s -> this.scroll = this.scrollTarget = 0);
      this.method_37063(this.search);
      if (this.worlds == null) this.load();
   }

   private void load() {
      this.worlds = null;
      try {
         var storage = this.field_22787.method_1586();
         storage.method_43417(storage.method_235()).whenComplete((list, err) -> this.field_22787.execute(() -> {
            if (err != null) {
               this.loadError = "Couldn't read your worlds";
               this.worlds = new ArrayList<>();
               com.turtmod.utils.TurtLogger.error("World list failed: " + err);
            } else {
               this.worlds = new ArrayList<>(list);
               this.sizes();
            }
         }));
      } catch (Exception e) {
         this.loadError = "Couldn't read your worlds";
         this.worlds = new ArrayList<>();
         com.turtmod.utils.TurtLogger.error("World list failed: " + e);
      }
   }

   /** Folder sizes, once per world, on the IO pool. */
   private void sizes() {
      for (class_34 w : this.worlds) {
         if (SIZES.containsKey(w.method_248())) continue;
         SIZES.put(w.method_248(), -1L);
         java.nio.file.Path dir = w.method_27020() != null ? w.method_27020().getParent() : null;
         if (dir == null) dir = net.fabricmc.loader.api.FabricLoader.getInstance().getGameDir().resolve("saves").resolve(w.method_248());
         final java.nio.file.Path d = dir;
         com.turtmod.utils.TurtAsync.IO.execute(() -> {
            long total = 0;
            try (var walk = java.nio.file.Files.walk(d)) {
               total = walk.filter(java.nio.file.Files::isRegularFile).mapToLong(p -> {
                  try {
                     return java.nio.file.Files.size(p);
                  } catch (Exception e) {
                     return 0L;
                  }
               }).sum();
            } catch (Exception ignored) {
            }
            SIZES.put(w.method_248(), total);
         });
      }
   }

   @Override
   protected String railActive() {
      return "worlds";
   }

   @Override
   protected class_437 fallback() {
      bypass = true;
      return new net.minecraft.class_526(this.parent);
   }

   @Override
   protected void markFailed() {
      failed = true;
   }

   @Override
   protected void back() {
      if (this.menuFor != null) {
         this.menuFor = null;
         return;
      }
      if (this.search.method_25370() && !this.search.method_1882().isEmpty()) {
         this.search.method_1852("");
         return;
      }
      this.field_22787.method_1507(this.parent);
   }

   // ------------------------------------------------------------------ data

   private static boolean starred(class_34 w) {
      TurtModConfig c = cfg();
      return c != null && c.misc.favoriteWorlds != null && c.misc.favoriteWorlds.contains(w.method_248());
   }

   private static String mode(class_34 w) {
      if (w.method_257()) return "Hardcore";
      int m = w.method_247() == null ? 0 : w.method_247().ordinal();
      return switch (m) {
         case 1 -> "Creative";
         case 2 -> "Adventure";
         case 3 -> "Spectator";
         default -> "Survival";
      };
   }

   private boolean inTab(class_34 w, String t) {
      return switch (t) {
         case "Survival" -> !w.method_257() && mode(w).equals("Survival");
         case "Creative" -> mode(w).equals("Creative");
         case "Hardcore" -> w.method_257();
         case "Starred" -> starred(w);
         case "Practice" -> PlayData.isPractice(w.method_248());
         default -> true;
      };
   }

   private long played(class_34 w) {
      return PlayData.stats("world:" + w.method_248()).minutes;
   }

   private void rebuild() {
      this.shown.clear();
      if (this.worlds == null) return;
      String q = this.search.method_1882().trim().toLowerCase(Locale.ROOT);
      for (class_34 w : this.worlds) {
         if (!this.inTab(w, this.tab)) continue;
         if (!q.isEmpty() && !(w.method_252() + " " + w.method_248()).toLowerCase(Locale.ROOT).contains(q)) continue;
         this.shown.add(w);
      }
      int sort = cfg() == null ? 0 : Math.floorMod(cfg().misc.worldSort, 3);
      switch (sort) {
         case 1 -> this.shown.sort((a, b) -> a.method_252().compareToIgnoreCase(b.method_252()));
         case 2 -> this.shown.sort((a, b) -> Long.compare(this.played(b), this.played(a)));
         default -> this.shown.sort((a, b) -> Long.compare(b.method_249(), a.method_249()));
      }
      this.shown.sort((a, b) -> Boolean.compare(starred(b), starred(a)));
   }

   private static String size(class_34 w) {
      Long b = SIZES.get(w.method_248());
      if (b == null || b < 0) return "";
      if (b < 1024L * 1024) return Math.max(1, b / 1024) + " KB";
      if (b < 1024L * 1024 * 1024) return (b / (1024 * 1024)) + " MB";
      return String.format(Locale.ROOT, "%.1f GB", b / (1024.0 * 1024 * 1024));
   }

   private static String playedLabel(long m) {
      return m <= 0 ? "" : m < 60 ? m + "m played" : (m / 60) + "h " + (m % 60) + "m played";
   }

   // ------------------------------------------------------------------ layout

   @Override
   protected void drawContent(class_332 ctx, int mx, int my, float x, float y, float w, float h) {
      class_327 f = this.font();
      this.rebuild();
      com.turtmod.ui.kit.PixelBox.scute(ctx, x, y + 3, 10, TurtMenuScreen.ACCENT);
      com.turtmod.ui.kit.Kit.drawHeading(ctx, f, "Worlds", x + 14, y + 1, 2, TurtMenuScreen.TEXT);
      float bx = x + w;
      String[] acts = {"Classic list", "Create"};
      String[] kinds = {"classic", "create"};
      for (int i = 0; i < acts.length; i++) {
         float bw = Paint.uiWidth(f, acts[i]) + 18;
         bx -= bw;
         this.pill(ctx, mx, my, bx, y, acts[i], kinds[i], null, i == 1);
         bx -= 4;
      }
      float titleW = 14 + com.turtmod.ui.kit.Kit.headingWidth(f, "Worlds", 2f) + 8;
      int sw = (int) Math.max(60, Math.min(150, bx - 8 - (x + titleW)));
      this.search.method_46421(Math.round(x + titleW + 4));
      this.search.method_46419(Math.round(y + 3));
      this.search.method_25358(sw - 8);
      com.turtmod.ui.kit.PixelBox.box(ctx, x + titleW, y, sw, 17, com.turtmod.ui.kit.Tokens.cur().light > 0.5f ? com.turtmod.ui.kit.Tokens.cur().card : com.turtmod.ui.kit.Tokens.cur().well,
         this.search.method_25370() ? TurtMenuScreen.ACCENT : TurtMenuScreen.LINE);

      // tabs + sort
      float ty = y + 24, tx = x;
      for (String t : TABS) {
         int n = 0;
         if (this.worlds != null) for (class_34 wd : this.worlds) if (this.inTab(wd, t)) n++;
         String label = t + " " + n;
         float tw = Paint.uiWidth(f, label) * Paint.eff(0.8f) + 14;
         boolean on = t.equals(this.tab), hov = this.hover(mx, my, tx, ty, tw, 15);
         com.turtmod.ui.kit.PixelBox.round(ctx, tx, ty, tw, 15, 7.5f, on ? TurtMenuScreen.ACCENT : hov ? TurtMenuScreen.SURFACE_2 : Paint.alpha(TurtMenuScreen.SURFACE, 0.8f));
         Paint.uiTextScaled(ctx, f, label, tx + 7, ty + 4, 0.8f, on ? TurtMenuScreen.ACCENT_INK : TurtMenuScreen.MUTED);
         this.hits.add(new Hit("tab", tx, ty, tw, 15, t));
         tx += tw + 4;
      }
      int sort = cfg() == null ? 0 : Math.floorMod(cfg().misc.worldSort, 3);
      String sl = "Sort: " + SORTS[sort];
      float slw = Paint.uiWidth(f, sl) * Paint.eff(0.8f) + 14;
      if (tx + slw < x + w) {
         boolean hov = this.hover(mx, my, x + w - slw, ty, slw, 15);
         com.turtmod.ui.kit.PixelBox.round(ctx, x + w - slw, ty, slw, 15, 7.5f, hov ? TurtMenuScreen.SURFACE_2 : Paint.alpha(TurtMenuScreen.SURFACE, 0.8f));
         Paint.uiTextScaled(ctx, f, sl, x + w - slw + 7, ty + 4, 0.8f, TurtMenuScreen.MUTED);
         this.hits.add(new Hit("sort", x + w - slw, ty, slw, 15, null));
      }

      float gy = ty + 22, gh = h - (gy - y);
      if (this.worlds == null) {   // loading
         float a = (this.time * 4) % 1f;
         Paint.uiText(ctx, f, "Loading worlds" + ".".repeat(1 + (int) (this.time * 3) % 3), x + 4, gy + 10, TurtMenuScreen.MUTED);
         com.turtmod.ui.kit.PixelBox.round(ctx, x + 4, gy + 24, 80, 2, 1, TurtMenuScreen.SURFACE_2);
         com.turtmod.ui.kit.PixelBox.round(ctx, x + 4 + 60 * a, gy + 24, 20, 2, 1, TurtMenuScreen.ACCENT);
         return;
      }
      if (this.shown.isEmpty()) {
         this.card(ctx, x, gy, w, 44, false);
         String msg = this.loadError != null ? this.loadError : this.worlds.isEmpty() ? "No worlds yet. Click Create to make one."
            : this.tab.equals("Practice") ? "No practice world yet. Right click a world and pick Practice." : "Nothing here.";
         Paint.uiTextScaled(ctx, f, Paint.uiFit(f, msg, (w - 24) / Paint.eff(0.85f), 1f), x + 12, gy + 18, 0.85f, TurtMenuScreen.MUTED);
         return;
      }
      this.drawGrid(ctx, mx, my, x, gy, w, gh);
      if (this.menuFor != null) this.drawMenu(ctx, mx, my);
   }

   private void drawGrid(class_332 ctx, int mx, int my, float x, float y, float w, float h) {
      float gap = 8;
      this.cols = Math.max(1, (int) ((w + gap) / (150 + gap)));
      float cw = (w - gap * (this.cols - 1)) / this.cols;
      float thumbH = Math.min(96, cw * 9f / 16f), ch = thumbH + 36;
      int rows = (this.shown.size() + this.cols - 1) / this.cols;
      this.maxScroll = Math.max(0, rows * (ch + gap) - gap - h);
      this.scrollTarget = Math.max(0, Math.min(this.scrollTarget, this.maxScroll));
      this.scroll = Paint.approach(this.scroll, this.scrollTarget, this.dt, 18f);
      ctx.method_44379((int) x, (int) y, (int) (x + w), (int) (y + h));
      this.hits.add(new Hit("gridArea", x, y, w, h, null));
      for (int i = 0; i < this.shown.size(); i++) {
         class_34 wd = this.shown.get(i);
         float cx = x + (i % this.cols) * (cw + gap), cy = y + (i / this.cols) * (ch + gap) - this.scroll;
         if (cy + ch < y || cy > y + h) continue;
         this.card(ctx, mx, my, wd, cx, cy, cw, ch, thumbH, y, y + h);
      }
      ctx.method_44380();
      if (this.maxScroll > 0) {
         float barH = Math.max(18, h * h / (h + this.maxScroll));
         com.turtmod.ui.kit.PixelBox.round(ctx, x + w - 2, y + (h - barH) * (this.scroll / this.maxScroll), 2, barH, 1, 0x33FFFFFF);
      }
   }

   private void card(class_332 ctx, int mx, int my, class_34 wd, float x, float y, float w, float h, float thumbH, float clipTop, float clipBottom) {
      class_327 f = this.font();
      boolean hov = this.hover(mx, my, x, y, w, h) && my >= clipTop && my < clipBottom;
      boolean sel = wd == this.selected;
      float top = Math.max(y, clipTop), bot = Math.min(y + h, clipBottom);
      if (bot - top > 1) this.hits.add(new Hit("world", x, top, w, bot - top, wd));   // first, so play / star win
      int bg = sel || hov ? TurtMenuScreen.SURFACE : TurtMenuScreen.SURFACE;
      if (sel) com.turtmod.ui.kit.PixelBox.box(ctx, x, y, w, h, bg, TurtMenuScreen.ACCENT);
      else com.turtmod.ui.kit.PixelBox.round(ctx, x, y, w, h, 9, bg);
      // picture: TurtMod's thumbnail, else the world's icon, else a tile in the theme
      class_2960 img = ShellImages.worldIcon(wd.method_248());
      float px = x + 3, py = y + 3, pw = w - 6, ph = thumbH - 3;
      if (img != null) {
         ShellImages.drawCover(ctx, img, px, py, pw, ph, -1);
         com.turtmod.ui.kit.PixelBox.cornerMask(ctx, px, py, pw, ph, 7, bg);   // the picture gets the card's rounded corners
      } else {
         com.turtmod.ui.kit.PixelBox.round(ctx, px, py, pw, ph, 7, TurtMenuScreen.SURFACE);
         ShellIcons.draw(ctx, ShellIcons.CUBE, px + pw / 2f - 10, py + ph / 2f - 10, 20, TurtMenuScreen.LINE);
      }
      if (hov) {   // a play button on the picture
         float bx = px + pw / 2f - 14, by = py + ph / 2f - 14;
         com.turtmod.ui.kit.PixelBox.round(ctx, bx, by, 28, 28, 14, Paint.alpha(TurtMenuScreen.ACCENT, 0.92f));
         ShellIcons.draw(ctx, ShellIcons.PLAY, bx + 8, by + 8, 12, TurtMenuScreen.ACCENT_INK);
         if (my >= clipTop && my < clipBottom) this.hits.add(new Hit("play", bx, by, 28, 28, wd));
      }
      boolean star = starred(wd);
      if (star || hov) {
         ShellIcons.draw(ctx, ShellIcons.STAR, x + w - 14, y + 6, 9, star ? 0xFFE7C35A : 0xCCFFFFFF);
         if (my >= clipTop && my < clipBottom) this.hits.add(new Hit("star", x + w - 16, y + 4, 13, 13, wd));
      }
      float ty = y + thumbH + 4;
      Paint.uiText(ctx, f, Paint.uiFit(f, wd.method_252(), w - 12, 1f), x + 6, ty, TurtMenuScreen.TEXT);
      String sub = ago(wd.method_249());
      String pl = playedLabel(this.played(wd));
      if (!pl.isEmpty()) sub += " · " + pl;
      String sz = size(wd);
      if (!sz.isEmpty()) sub += " · " + sz;
      Paint.uiTextScaled(ctx, f, Paint.uiFit(f, sub, (w - 12) / Paint.eff(0.7f), 1f), x + 6, ty + 11, 0.7f, TurtMenuScreen.MUTED);
      // badges
      float bx = x + 6, by = ty + 20;
      String m = mode(wd);
      int mc = m.equals("Hardcore") ? TurtMenuScreen.DANGER : m.equals("Creative") ? 0xFF5AA9E6 : 0xFF7CC35A;
      bx = this.badge(ctx, bx, by, m, mc);
      if (wd.method_259()) bx = this.badge(ctx, bx, by, "Cheats", 0xFFE7C35A);
      if (PlayData.isPractice(wd.method_248())) bx = this.badge(ctx, bx, by, "Practice", TurtMenuScreen.ACCENT);
      if (!wd.method_54552()) this.badge(ctx, bx, by, "Locked", TurtMenuScreen.MUTED);
   }

   private float badge(class_332 ctx, float x, float y, String label, int color) {
      class_327 f = this.font();
      float w = Paint.uiWidth(f, label) * Paint.eff(0.62f) + 8;
      com.turtmod.ui.kit.PixelBox.round(ctx, x, y, w, 9, 4.5f, Paint.alpha(color, 0.22f));
      Paint.uiTextScaled(ctx, f, label, x + 4, y + 2, 0.62f, color);
      return x + w + 3;
   }

   private static final String[] MENU = {"Play", "Edit (backups, rename)", "Re-create", "Star / unstar", "Practice on / off", "Delete thumbnail", "Delete world"};

   private void drawMenu(class_332 ctx, int mx, int my) {
      class_327 f = this.font();
      float w = 0;
      for (String s : MENU) w = Math.max(w, Paint.uiWidth(f, s));
      w += 20;
      float h = MENU.length * 15 + 6;
      float x = Math.min(this.menuX, this.field_22789 - w - 4), y = Math.min(this.menuY, this.field_22790 - h - 4);
      Paint.shadow(ctx, x, y, w, h, 6, 6, 0xFF000000);
      com.turtmod.ui.kit.PixelBox.round(ctx, x, y, w, h, 6, TurtMenuScreen.PANEL);
      for (int i = 0; i < MENU.length; i++) {
         float iy = y + 3 + i * 15;
         boolean hov = this.hover(mx, my, x + 3, iy, w - 6, 15);
         if (hov) com.turtmod.ui.kit.PixelBox.round(ctx, x + 3, iy, w - 6, 15, 4, TurtMenuScreen.SURFACE_2);
         Paint.uiText(ctx, f, MENU[i], x + 9, iy + 4, i == MENU.length - 1 ? TurtMenuScreen.DANGER : hov ? TurtMenuScreen.TEXT : Paint.mix(TurtMenuScreen.MUTED, TurtMenuScreen.TEXT, 0.6f));
         this.hits.add(new Hit("menu", x + 3, iy, w - 6, 15, i));
      }
   }

   // ------------------------------------------------------------------ actions

   private void toggleStar(class_34 wd) {
      TurtModConfig c = cfg();
      if (c == null) return;
      if (c.misc.favoriteWorlds == null) c.misc.favoriteWorlds = new ArrayList<>();
      if (!c.misc.favoriteWorlds.remove(wd.method_248())) c.misc.favoriteWorlds.add(wd.method_248());
      com.turtmod.config.ConfigManager.save(c);
   }

   private void menuAction(class_34 wd, int item) {
      switch (item) {
         case 0 -> WorldActions.play(this.field_22787, wd, this);
         case 1 -> WorldActions.edit(this.field_22787, wd, new WorldsScreen(this.parent));
         case 2 -> WorldActions.recreate(this.field_22787, wd, new WorldsScreen(this.parent));
         case 3 -> this.toggleStar(wd);
         case 4 -> {
            boolean on = !PlayData.isPractice(wd.method_248());
            PlayData.setPractice(wd.method_248(), on);
            ShellToasts.push(on ? wd.method_252() + " is your Practice world (Home › Practice)" : "No longer a Practice world", 0);
         }
         case 5 -> {
            boolean ok = com.turtmod.utils.WorldThumbs.delete(wd.method_248());
            ShellToasts.push(ok ? "Thumbnail deleted" : "This world has no TurtMod thumbnail", 0);
         }
         default -> WorldActions.delete(this.field_22787, wd, new WorldsScreen(this.parent), () -> {
            PlayData.remove(PlayData.WORLD, wd.method_248());
            ShellImages.invalidate("world:" + wd.method_248());
         });
      }
   }

   @Override
   protected boolean onHit(Hit h, int button, double mx, double my) {
      if (h.kind().equals("gridArea")) {
         this.menuFor = null;
         return false;
      }
      class_34 mf = this.menuFor;
      if (mf != null && !h.kind().equals("menu")) this.menuFor = null;
      switch (h.kind()) {
         case "classic" -> {
            bypass = true;
            this.field_22787.method_1507(new net.minecraft.class_526(this.parent));
         }
         case "create" -> WorldActions.create(this.field_22787, new WorldsScreen(this.parent));
         case "tab" -> {
            this.tab = (String) h.p();
            lastTab = this.tab;
            this.scroll = this.scrollTarget = 0;
         }
         case "sort" -> {
            TurtModConfig c = cfg();
            if (c != null) {
               c.misc.worldSort = Math.floorMod(c.misc.worldSort + 1, 3);
               com.turtmod.config.ConfigManager.save(c);
            }
         }
         case "menu" -> {
            this.menuFor = null;
            if (mf != null) this.menuAction(mf, (Integer) h.p());
         }
         case "play" -> {
            if (button != 0) return false;   // right click falls through to the card's menu
            WorldActions.play(this.field_22787, (class_34) h.p(), this);
         }
         case "star" -> this.toggleStar((class_34) h.p());
         case "world" -> {
            class_34 wd = (class_34) h.p();
            if (button == 1) {
               this.selected = wd;
               this.menuFor = wd;
               this.menuX = (float) mx;
               this.menuY = (float) my;
               return true;
            }
            long now = System.currentTimeMillis();
            if (this.lastClicked == wd && now - this.lastClickAt < 350) {
               WorldActions.play(this.field_22787, wd, this);
               return true;
            }
            this.selected = wd;
            this.lastClicked = wd;
            this.lastClickAt = now;
         }
         default -> {
            return false;
         }
      }
      return true;
   }

   @Override
   protected boolean fullBleed() {
      return true;
   }

   @Override
   protected boolean panelPage() {
      return true;
   }

   @Override
   public boolean method_25401(double mx, double my, double ha, double va) {
      mx /= this.uiK;   // the page draws in menu px
      my /= this.uiK;
      for (Hit h : this.hits) {
         if (h.kind().equals("gridArea") && h.in(mx, my)) {
            this.scrollTarget = (float) Math.max(0, Math.min(this.maxScroll, this.scrollTarget - va * 30));
            return true;
         }
      }
      return super.method_25401(mx, my, ha, va);
   }

   @Override
   public boolean method_25404(class_11908 input) {
      int key = input.comp_4795();
      boolean ctrl = (input.comp_4797() & 2) != 0;
      if (ctrl && key == 70) {   // Ctrl+F
         this.method_25395(this.search);
         this.search.method_25365(true);
         return true;
      }
      if (this.palette == null && !this.search.method_25370() && this.menuFor == null) {
         int i = this.selected == null ? -1 : this.shown.indexOf(this.selected);
         if (key >= 262 && key <= 265) {
            int step = key == 262 ? 1 : key == 263 ? -1 : key == 264 ? this.cols : -this.cols;
            if (!this.shown.isEmpty()) this.selected = this.shown.get(Math.max(0, Math.min(this.shown.size() - 1, i < 0 ? 0 : i + step)));
            return true;
         }
         if ((key == 257 || key == 335) && this.selected != null) {
            WorldActions.play(this.field_22787, this.selected, this);
            return true;
         }
         if (key == 261 && this.selected != null) {
            this.menuAction(this.selected, MENU.length - 1);
            return true;
         }
      }
      return super.method_25404(input);
   }

   @Override
   protected void paletteSources(List<ShellPalette.Source> out) {
      out.add((q, list) -> {
         if (this.worlds == null) return;
         int i = 0;
         for (class_34 wd : this.worlds) {
            float sc;
            if (q.isEmpty()) {
               if (i >= 4) break;
               sc = -i;
            } else {
               MenuSearch.Result r = MenuSearch.score(new MenuSearch.Entry(wd.method_252(), wd.method_248(), "play world " + mode(wd), List.of()), q);
               if (r == null) continue;
               sc = r.score();
            }
            i++;
            list.add(new ShellPalette.Item("Worlds", "Play " + wd.method_252(), mode(wd) + " · " + ago(wd.method_249()), ShellIcons.CUBE, sc,
               () -> WorldActions.play(this.field_22787, wd, this)));
         }
      });
   }
}
