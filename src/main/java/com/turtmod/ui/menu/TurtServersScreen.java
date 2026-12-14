package com.turtmod.ui.menu;

import com.turtmod.TurtModClient;
import com.turtmod.config.ProfileManager;
import com.turtmod.config.TurtModConfig;
import com.turtmod.ui.shell.ShellIcons;
import com.turtmod.ui.shell.ShellImages;
import com.turtmod.ui.shell.ShellPalette;
import com.turtmod.ui.shell.ShellScreen;
import com.turtmod.ui.shell.ShellToasts;
import com.turtmod.utils.PlayData;
import com.turtmod.utils.ServerPing;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.class_10799;
import net.minecraft.class_11908;
import net.minecraft.class_2561;
import net.minecraft.class_2960;
import net.minecraft.class_327;
import net.minecraft.class_332;
import net.minecraft.class_342;
import net.minecraft.class_437;
import net.minecraft.class_5481;
import net.minecraft.class_641;
import net.minecraft.class_642;

/**
 * Play (round 11): TurtMod's server browser. Folders and smart folders on the left, server tiles with live ping,
 * a 7-day ping line, players and "what changed" badges, and a detail panel with your time played, the profile the
 * server switches to, Watch (tells you when it's back online) and the usual actions. All the real work is vanilla's:
 * servers.dat (class_641), the status pinger, the add / edit / direct / delete screens and connecting.
 * "Classic list" opens vanilla's multiplayer screen.
 */
public class TurtServersScreen extends ShellScreen {
   /** Set while opening the vanilla multiplayer screen on purpose ("Classic list"), so the swap lets it through once. */
   public static boolean bypass;
   /** Set when Play broke: vanilla's multiplayer screen until restart. */
   public static boolean failed;

   private static String lastFolder = "all";

   private final class_437 parent;
   private final class_641 servers;
   private final List<class_642> all = new ArrayList<>();
   private final ServerPing ping;
   private final Map<class_642, PlayData.PingNews> news = new HashMap<>();
   private class_342 search;
   private String folder = lastFolder;
   private class_642 selected;
   private class_642 lastClicked;
   private long lastClickAt;
   private float scroll, scrollTarget, maxScroll;
   private final List<class_642> shown = new ArrayList<>();
   private int cols = 1;
   // LAN (same as vanilla: a detector thread while this screen is open)
   private final net.minecraft.class_1134.class_1136 lanList = new net.minecraft.class_1134.class_1136();
   private net.minecraft.class_1134.class_1135 lanThread;
   private List<net.minecraft.class_1131> lanCache = new ArrayList<>();
   // folder editing
   private int renaming = -1;
   private String renameText = "";
   private int folderMenu = -1;
   private float folderMenuX, folderMenuY;

   private static final int[] FOLDER_COLORS = {0x7CC35A, 0x5AA9E6, 0xE7C35A, 0xE5574D, 0xB07CE8, 0x4FD1C5, 0xF28C5A, 0xC9D0DA};
   private static final String[][] SMART = {
      {"smart:ping", "Ping < 60"}, {"smart:week", "This week"}, {"smart:version", "Your version"}, {"smart:back", "Back online"}};

   public TurtServersScreen(class_437 parent) {
      super("Play");
      this.parent = parent;
      this.servers = new class_641(net.minecraft.class_310.method_1551());
      this.servers.method_2981();
      this.ping = new ServerPing((s, online, n) -> {
         if (n != null && (n.backOnline() || n.motdChanged() || n.versionChanged())) this.news.put(s, n);
      });
   }

   private static TurtModConfig cfg() {
      return TurtModClient.getConfig();
   }

   @Override
   protected void method_25426() {
      super.method_25426();
      String q = this.search == null ? "" : this.search.method_1882();
      this.search = new class_342(this.field_22793, Math.round(com.turtmod.ui.shell.ShellRail.W + 14 + 46), 14, 130, 14, class_2561.method_43470("Search"));
      this.search.method_1858(false);
      this.search.method_47404(class_2561.method_43470("Search servers"));
      this.search.method_1852(q);
      this.search.method_1863(s -> this.scroll = this.scrollTarget = 0);
      this.method_37063(this.search);
      this.reload();
      if (this.lanThread == null) {
         try {
            this.lanThread = new net.minecraft.class_1134.class_1135(this.lanList);
            this.lanThread.start();
         } catch (Exception e) {
            com.turtmod.utils.TurtLogger.error("LAN server detection unavailable: " + e.getMessage());
         }
      }
   }

   private void reload() {
      this.shownAt = 0;
      this.all.clear();
      for (int i = 0; i < this.servers.method_2984(); i++) this.all.add(this.servers.method_2982(i));
      for (class_642 s : this.all) if (s.method_55825() == class_642.class_9083.field_47880) this.ping.ping(s);
   }

   @Override
   public void method_25393() {
      super.method_25393();
      this.ping.tick();
   }

   @Override
   public void method_25432() {
      super.method_25432();
      this.ping.close();
      if (this.lanThread != null) {
         this.lanThread.interrupt();
         this.lanThread = null;
      }
   }

   @Override
   protected String railActive() {
      return "play";
   }

   @Override
   protected class_437 fallback() {
      bypass = true;
      return new net.minecraft.class_500(this.parent);
   }

   @Override
   protected void markFailed() {
      failed = true;
   }

   @Override
   protected void back() {
      if (this.renaming >= 0) {
         this.renaming = -1;
         return;
      }
      if (this.folderMenu >= 0) {
         this.folderMenu = -1;
         return;
      }
      if (this.search.method_25370() && !this.search.method_1882().isEmpty()) {
         this.search.method_1852("");
         return;
      }
      this.field_22787.method_1507(this.parent);
   }

   // ------------------------------------------------------------------ data helpers

   private static boolean ok(class_642 s) {
      class_642.class_9083 st = s.method_55825();
      return st == class_642.class_9083.field_47884 || st == class_642.class_9083.field_47883;
   }

   private static boolean isFav(class_642 s) {
      TurtModConfig c = cfg();
      return c != null && c.misc.favoriteServers != null && c.misc.favoriteServers.contains(s.field_3761);
   }

   private PlayData.Folder folderOf(class_642 s) {
      String k = PlayData.key(s.field_3761);
      for (PlayData.Folder f : PlayData.folders()) for (String a : f.servers) if (PlayData.key(a).equals(k)) return f;
      return null;
   }

   private boolean isNew(class_642 s) {
      PlayData.Stats st = PlayData.stats(s.field_3761);
      return st.sessions == 0 && System.currentTimeMillis() - st.firstSeen < 24L * 3600_000L;
   }

   private boolean inFolder(class_642 s, String f) {
      switch (f) {
         case "all":
            return true;
         case "fav":
            return isFav(s);
         case "watch":
            return PlayData.watching(s.field_3761);
         case "smart:ping":
            return ok(s) && s.field_3758 >= 0 && s.field_3758 < 60;
         case "smart:week":
            return System.currentTimeMillis() - PlayData.stats(s.field_3761).lastPlayed < 7L * 24 * 3600_000L;
         case "smart:version":
            return s.method_55825() == class_642.class_9083.field_47884;
         case "smart:back": {
            PlayData.PingNews n = this.news.get(s);
            return n != null && n.backOnline();
         }
         default:
            if (f.startsWith("f:")) {
               int i = Integer.parseInt(f.substring(2));
               List<PlayData.Folder> fs = PlayData.folders();
               if (i < 0 || i >= fs.size()) return false;
               String k = PlayData.key(s.field_3761);
               for (String a : fs.get(i).servers) if (PlayData.key(a).equals(k)) return true;
            }
            return false;
      }
   }

   // folder counts: recounted at most once a second (they were counted for every folder on every frame)
   private final Map<String, Integer> counts = new HashMap<>();
   private long countsAt;

   private int count(String f) {
      long now = System.currentTimeMillis();
      if (now - this.countsAt > 1000) {
         this.counts.clear();
         this.countsAt = now;
      }
      Integer c = this.counts.get(f);
      if (c != null) return c;
      int n = 0;
      for (class_642 s : this.all) if (this.inFolder(s, f)) n++;
      this.counts.put(f, n);
      return n;
   }

   private void rebuildShown() {
      this.shown.clear();
      String q = this.search == null ? "" : this.search.method_1882().trim().toLowerCase(Locale.ROOT);
      if (this.folder.equals("lan")) return;
      for (class_642 s : this.all) {
         if (!this.inFolder(s, this.folder)) continue;
         if (!q.isEmpty()) {
            String hay = ((s.field_3752 == null ? "" : s.field_3752) + " " + s.field_3761 + " " + (s.field_3757 == null ? "" : s.field_3757.getString())).toLowerCase(Locale.ROOT);
            if (!hay.contains(q)) continue;
         }
         this.shown.add(s);
      }
      this.shown.sort((a, b) -> Boolean.compare(isFav(b), isFav(a)));   // stars first, then your own order
   }

   // dominant favicon colour, computed once per icon (AWT decode of the PNG bytes)
   private static final Map<Integer, Integer> WASH = new HashMap<>();

   // the same icon byte[] is handed out every frame: look it up by identity before hashing its bytes
   private static final Map<byte[], Integer> WASH_BY_ARRAY = new java.util.IdentityHashMap<>();

   private static int wash(class_642 s) {
      byte[] b = s.method_49306();
      if (b == null) return TurtMenuScreen.ACCENT;
      Integer known = WASH_BY_ARRAY.get(b);
      if (known != null) return known;
      if (WASH_BY_ARRAY.size() > 128) WASH_BY_ARRAY.clear();
      int col = washOf(b);
      WASH_BY_ARRAY.put(b, col);
      return col;
   }

   private static int washOf(byte[] b) {
      int h = java.util.Arrays.hashCode(b);
      return WASH.computeIfAbsent(h, k -> {
         try {
            java.awt.image.BufferedImage img = javax.imageio.ImageIO.read(new java.io.ByteArrayInputStream(b));
            long r = 0, g = 0, bl = 0, n = 0;
            for (int y = 0; y < img.getHeight(); y += 4) {
               for (int x = 0; x < img.getWidth(); x += 4) {
                  int p = img.getRGB(x, y);
                  if ((p >>> 24) < 128) continue;
                  int pr = (p >> 16) & 255, pg = (p >> 8) & 255, pb = p & 255;
                  int sat = Math.max(pr, Math.max(pg, pb)) - Math.min(pr, Math.min(pg, pb));
                  int wgt = 1 + sat / 16;   // colourful pixels count more than grey ones
                  r += (long) pr * wgt;
                  g += (long) pg * wgt;
                  bl += (long) pb * wgt;
                  n += wgt;
               }
            }
            if (n == 0) return TurtMenuScreen.ACCENT;
            return 0xFF000000 | ((int) (r / n) << 16) | ((int) (g / n) << 8) | (int) (bl / n);
         } catch (Exception e) {
            return TurtMenuScreen.ACCENT;
         }
      });
   }

   private int tileBg = ShellScreen.CARD;
   private String searchHint = "Search servers";
   private String shownQuery = "", shownFolder = "";
   private int shownAll = -1;
   private long shownAt;   // colour under the icon being drawn (for its rounded corners)

   private void drawIcon(class_332 ctx, class_642 s, float x, float y, int size) {
      class_2960 id = ShellImages.serverIcon(s.field_3761, s.method_49306());
      if (id != null) {
         ctx.method_25293(class_10799.field_56883, id, (int) x, (int) y, 0, 0, size, size, 64, 64, 64, 64, -1);
         com.turtmod.ui.kit.PixelBox.cornerMask(ctx, x, y, size, size, Math.max(2, size / 6f), this.tileBg);
         return;
      }
      com.turtmod.ui.kit.PixelBox.round(ctx, x, y, size, size, size / 5f, TurtMenuScreen.SURFACE_2);
      ShellIcons.draw(ctx, ShellIcons.GLOBE, x + size * 0.22f, y + size * 0.22f, size * 0.56f, TurtMenuScreen.MUTED);
   }

   private static void bars(class_332 ctx, class_642 s, float x, float y) {
      long p = s.field_3758;
      int n = !ok(s) ? 0 : p < 150 ? 5 : p < 300 ? 4 : p < 600 ? 3 : p < 1000 ? 2 : 1;
      int col = n >= 4 ? 0xFF7CC35A : n == 3 ? 0xFFE7C35A : n > 0 ? TurtMenuScreen.DANGER : TurtMenuScreen.LINE;
      for (int i = 0; i < 5; i++) {
         float bh = 2 + i * 1.5f;
         Paint.rect(ctx, x + i * 2.5f, y + 8 - bh, 1.6f, bh, i < n ? col : TurtMenuScreen.LINE);
      }
   }

   /** Daily average ping for the last 7 days, as a tiny line. */
   private static final Map<int[], float[]> DAYS = new java.util.IdentityHashMap<>();

   private static void sparkline(class_332 ctx, String address, float x, float y, float w, float h, int color) {
      int[] hist = PlayData.history(address, PlayData.HOURS);   // cached: same array until the data changes
      float[] day = DAYS.get(hist);
      if (day == null) {
         day = new float[7];
         for (int d = 0; d < 7; d++) {
            long sum = 0;
            int n = 0;
            for (int i = d * 24; i < d * 24 + 24; i++) if (hist[i] >= 0) { sum += hist[i]; n++; }
            day[d] = n == 0 ? -1 : sum / (float) n;
         }
         if (DAYS.size() > 128) DAYS.clear();
         DAYS.put(hist, day);
      }
      int have = 0;
      for (float v : day) if (v >= 0) have++;
      if (have < 2) return;
      float max = 1, min = Float.MAX_VALUE;
      for (float v : day) if (v >= 0) { max = Math.max(max, v); min = Math.min(min, v); }
      if (max - min < 10) { max += 5; min = Math.max(0, min - 5); }
      float px = -1, py = 0;
      for (int d = 0; d < 7; d++) {
         if (day[d] < 0) continue;
         float cx = x + w * d / 6f, cy = y + h - h * (day[d] - min) / (max - min);
         if (px >= 0) Paint.line(ctx, px, py, cx, cy, 1f, color);
         px = cx;
         py = cy;
      }
   }

   private float badge(class_332 ctx, float x, float y, String label, int color) {
      class_327 f = this.font();
      float w = Paint.uiWidth(f, label) * Paint.eff(0.62f) + 8;
      com.turtmod.ui.kit.PixelBox.round(ctx, x, y, w, 9, 4.5f, Paint.alpha(color, 0.22f));
      Paint.uiTextScaled(ctx, f, label, x + 4, y + 2, 0.62f, color);
      return x + w + 3;
   }

   private static String played(long minutes) {
      if (minutes < 60) return minutes + "m";
      return (minutes / 60) + "h " + (minutes % 60) + "m";
   }

   private String name(class_642 s) {
      return com.turtmod.utils.ServerNames.display(s.field_3752, s.field_3761);
   }

   // ------------------------------------------------------------------ layout

   @Override
   protected void drawContent(class_332 ctx, int mx, int my, float x, float y, float w, float h) {
      class_327 f = this.font();
      String q0 = this.search == null ? "" : this.search.method_1882();
      long now0 = System.currentTimeMillis();
      if (!q0.equals(this.shownQuery) || !this.folder.equals(this.shownFolder) || this.all.size() != this.shownAll || now0 - this.shownAt > 250) {
         this.rebuildShown();   // round 12 (JFR): only when something changed, or 4x a second for stars/pings
         this.shownQuery = q0;
         this.shownFolder = this.folder;
         this.shownAll = this.all.size();
         this.shownAt = now0;
      }
      int density = cfg() == null ? 1 : Math.max(0, Math.min(2, cfg().misc.playDensity));
      // header
      com.turtmod.ui.kit.PixelBox.scute(ctx, x, y + 3, 10, TurtMenuScreen.ACCENT);
      com.turtmod.ui.kit.Kit.drawHeading(ctx, f, "Servers", x + 14, y + 1, 2, TurtMenuScreen.TEXT);
      float tw = 14 + com.turtmod.ui.kit.Kit.headingWidth(f, "Servers", 2f) + 8;
      this.search.method_46421(Math.round(x + tw + 4));
      this.search.method_46419(Math.round(y + 3));
      float bx = x + w;
      String[] acts = {"Classic list", "Refresh", "Direct", "Add"};
      float need = tw + 110 + 16;
      for (String a : acts) need += Paint.uiWidth(f, a) + 22;
      if (need > w) acts = new String[]{"Classic", "Refresh", "Direct", "Add"};   // tight: shorter labels
      String[] kinds = {"classic", "refresh", "direct", "add"};
      for (int i = 0; i < acts.length; i++) {
         float bw = Paint.uiWidth(f, acts[i]) + 18;
         bx -= bw;
         this.pill(ctx, mx, my, bx, y, acts[i], kinds[i], null, i == 3);
         bx -= 4;
      }
      // search box takes what's left between the title and the buttons
      int sw = (int) Math.max(40, Math.min(150, bx - 8 - (x + tw)));
      this.search.method_25358(sw - 8);
      String ph = sw >= Paint.uiWidth(f, "Search servers") + 14 ? "Search servers" : "Search";
      if (!ph.equals(this.searchHint)) {   // placeholder text must fit inside the box
         this.searchHint = ph;
         this.search.method_47404(class_2561.method_43470(ph));
      }
      com.turtmod.ui.kit.PixelBox.box(ctx, x + tw, y, sw, 17, com.turtmod.ui.kit.Tokens.cur().light > 0.5f ? com.turtmod.ui.kit.Tokens.cur().card : com.turtmod.ui.kit.Tokens.cur().well,
         this.search.method_25370() ? TurtMenuScreen.ACCENT : TurtMenuScreen.LINE);

      float top = y + 24, bodyH = h - 24;
      float fw = Math.max(104, Math.min(128, w * 0.26f));
      this.drawFolders(ctx, mx, my, x, top, fw, bodyH);
      boolean detail = this.selected != null && this.all.contains(this.selected) && !this.folder.equals("lan");
      boolean narrow = w < 430;   // small window: the detail takes the grid's place (Back returns)
      float dw = detail ? (narrow ? w - fw - 8 : Math.min(186, w * 0.32f)) : 0;
      float gx = x + fw + 8, gw = w - fw - 8 - (detail && !narrow ? dw + 8 : 0);
      if (this.folder.equals("lan")) this.drawLan(ctx, mx, my, gx, top, gw, bodyH);
      else if (!(detail && narrow)) this.drawGrid(ctx, mx, my, gx, top, gw, bodyH, density);
      if (detail) this.drawDetail(ctx, mx, my, narrow ? gx : gx + gw + 8, top, dw, bodyH);
      if (detail && narrow) this.pill(ctx, mx, my, gx + dw - 52, top + 8, "Back", "unselect", null, false);
      if (this.folderMenu >= 0) this.drawFolderMenu(ctx, mx, my);
   }

   private void folderItem(class_332 ctx, int mx, int my, float x, float y, float w, String key, String label, int dot, String[] glyph, int n) {
      class_327 f = this.font();
      boolean on = this.folder.equals(key), hov = this.hover(mx, my, x, y, w, 15);
      if (on || hov) com.turtmod.ui.kit.PixelBox.round(ctx, x, y, w, 15, 5, on ? TurtMenuScreen.SURFACE_2 : TurtMenuScreen.SURFACE);
      if (on) com.turtmod.ui.kit.PixelBox.round(ctx, x, y + 3, 2, 9, 1, glyph == null ? 0xFF000000 | dot : TurtMenuScreen.ACCENT);
      if (glyph != null) ShellIcons.draw(ctx, glyph, x + 6, y + 3, 9, on ? TurtMenuScreen.ACCENT : TurtMenuScreen.MUTED);
      else com.turtmod.ui.kit.PixelBox.round(ctx, x + 7, y + 4, 7, 7, 2, 0xFF000000 | dot);   // a folder's colour plate
      boolean editing = key.startsWith("f:") && this.renaming == Integer.parseInt(key.substring(2));
      String shownLabel = editing ? this.renameText + (com.turtmod.ui.Motion.caretOn() ? "_" : "") : label;
      String cnt = n < 0 ? "" : String.valueOf(n);
      float cw = Paint.uiWidth(f, cnt) * Paint.eff(0.72f);
      Paint.uiText(ctx, f, Paint.uiFit(f, shownLabel, w - 30 - cw, 1f), x + 19, y + 4, editing ? TurtMenuScreen.ACCENT : on ? TurtMenuScreen.TEXT : Paint.mix(TurtMenuScreen.MUTED, TurtMenuScreen.TEXT, 0.6f));
      if (!cnt.isEmpty()) Paint.uiTextScaled(ctx, f, cnt, x + w - cw - 5, y + 5, 0.72f, TurtMenuScreen.FAINT);
      this.hits.add(new Hit("folder", x, y, w, 15, key));
   }

   private void drawFolders(class_332 ctx, int mx, int my, float x, float y, float w, float h) {
      this.card(ctx, x, y, w, h, false);
      float cy = y + 6;
      this.folderItem(ctx, mx, my, x + 4, cy, w - 8, "all", "All", 0, ShellIcons.ALL, this.all.size());
      cy += 16;
      this.folderItem(ctx, mx, my, x + 4, cy, w - 8, "fav", "Starred", 0, ShellIcons.STAR, this.count("fav"));
      cy += 16;
      this.folderItem(ctx, mx, my, x + 4, cy, w - 8, "watch", "Watching", 0, ShellIcons.EYE, this.count("watch"));
      cy += 16;
      this.folderItem(ctx, mx, my, x + 4, cy, w - 8, "lan", "LAN", 0, ShellIcons.PLUG, -1);
      cy += 20;
      this.caption(ctx, "Folders", x + 10, cy);
      boolean ph = this.hover(mx, my, x + w - 20, cy - 3, 14, 12);
      Paint.uiText(ctx, this.font(), "+", x + w - 16, cy - 2, ph ? TurtMenuScreen.ACCENT : TurtMenuScreen.MUTED);
      this.hits.add(new Hit("newFolder", x + w - 20, cy - 3, 14, 12, null));
      cy += 10;
      List<PlayData.Folder> fs = PlayData.folders();
      for (int i = 0; i < fs.size(); i++) {
         if (cy + 15 > y + h - 24) break;
         PlayData.Folder fo = fs.get(i);
         this.folderItem(ctx, mx, my, x + 4, cy, w - 8, "f:" + i, fo.name, fo.color, null, this.count("f:" + i));
         cy += 16;
      }
      cy += 4;
      this.caption(ctx, "Smart", x + 10, cy);
      cy += 10;
      for (String[] s : SMART) {
         if (cy + 15 > y + h - 24) break;
         this.folderItem(ctx, mx, my, x + 4, cy, w - 8, s[0], s[1], 0, ShellIcons.BARS, this.count(s[0]));
         cy += 16;
      }
      if (cy + 15 <= y + h - 22) {
         boolean hov = this.hover(mx, my, x + 4, cy, w - 8, 15);
         Paint.uiTextScaled(ctx, this.font(), "+ New folder", x + 12, cy + 4, 0.8f, hov ? TurtMenuScreen.TEXT : TurtMenuScreen.FAINT);
         this.hits.add(new Hit("newFolder", x + 4, cy, w - 8, 15, null));
      }
      // tile size at the bottom: list / medium / large
      int density = cfg() == null ? 1 : Math.max(0, Math.min(2, cfg().misc.playDensity));
      String[] dens = {"S", "M", "L"};
      float dy = y + h - 20;
      com.turtmod.ui.kit.Kit.drawHeading(ctx, this.font(), "Size", x + 10, dy + 4, 1, TurtMenuScreen.FAINT);
      List<com.turtmod.ui.kit.Kit.Hit> cells = new java.util.ArrayList<>();
      float segW = 3 * 17 + 2;
      com.turtmod.ui.kit.Segmented.draw(ctx, this.font(), "density", x + w - 8 - segW, dy - 1, segW, 17, dens, density, true, mx, my, cells);
      for (com.turtmod.ui.kit.Kit.Hit kh : cells)
         this.hits.add(new Hit("density", kh.x(), kh.y(), kh.w(), kh.h(), Integer.parseInt(kh.id().substring(kh.id().lastIndexOf(':') + 1))));
   }

   private void drawGrid(class_332 ctx, int mx, int my, float x, float y, float w, float h, int density) {
      class_327 f = this.font();
      this.scroll = Paint.approach(this.scroll, this.scrollTarget, this.dt, 18f);
      if (this.shown.isEmpty()) {
         this.card(ctx, x, y, w, Math.min(h, 40), false);
         String msg = this.all.isEmpty() ? "No servers yet. Click Add to save one." : this.folder.startsWith("f:") ? "Empty folder. Pick a server and set its Folder." : "Nothing here right now.";
         Paint.uiTextScaled(ctx, f, Paint.uiFit(f, msg, (w - 24) / Paint.eff(0.85f), 1f), x + 12, y + 16, 0.85f, TurtMenuScreen.MUTED);
         return;
      }
      float gap = 6;
      float minW = density == 1 ? 170 : 230;
      this.cols = density == 0 ? 1 : Math.max(1, (int) ((w + gap) / (minW + gap)));
      float tw = (w - gap * (this.cols - 1)) / this.cols, th = density == 0 ? 24 : density == 1 ? 58 : 80;
      int rows = (this.shown.size() + this.cols - 1) / this.cols;
      this.maxScroll = Math.max(0, rows * (th + gap) - gap - h);
      this.scrollTarget = Math.max(0, Math.min(this.scrollTarget, this.maxScroll));
      ctx.method_44379((int) x, (int) y, (int) (x + w), (int) (y + h));
      class_642 hovered = null;
      for (int i = 0; i < this.shown.size(); i++) {
         class_642 s = this.shown.get(i);
         float tx = x + (i % this.cols) * (tw + gap), ty = y + (i / this.cols) * (th + gap) - this.scroll;
         if (ty + th < y || ty > y + h) continue;
         boolean hov = this.hover(mx, my, tx, ty, tw, th) && my >= y && my < y + h;
         if (hov) hovered = s;
         this.tile(ctx, mx, my, s, tx, ty, tw, th, density, hov, y, y + h);
      }
      ctx.method_44380();
      this.hits.add(0, new Hit("gridArea", x, y, w, h, null));
      if (this.maxScroll > 0) {
         float barH = Math.max(18, h * h / (h + this.maxScroll));
         com.turtmod.ui.kit.PixelBox.round(ctx, x + w - 2, y + (h - barH) * (this.scroll / this.maxScroll), 2, barH, 1, 0x33FFFFFF);
      }
      if (hovered != null && hovered.field_3762 != null && !hovered.field_3762.isEmpty()) {   // who's online (the server's sample)
         List<class_2561> names = hovered.field_3762;
         float lw = 0;
         for (class_2561 n : names) lw = Math.max(lw, f.method_27525(n));
         float bw = lw + 12, bh = Math.min(10, names.size()) * 10 + 8;
         float bxx = Math.min(mx + 10, this.field_22789 - bw - 4), byy = Math.min(my + 12, this.field_22790 - bh - 4);
         com.turtmod.ui.kit.PixelBox.round(ctx, bxx, byy, bw, bh, 5, TurtMenuScreen.PANEL);
         for (int i = 0; i < Math.min(10, names.size()); i++) ctx.method_51439(f, names.get(i), Math.round(bxx + 6), Math.round(byy + 5 + i * 10), TurtMenuScreen.TEXT, false);
      }
   }

   private void tile(class_332 ctx, int mx, int my, class_642 s, float x, float y, float w, float h, int density, boolean hov, float clipTop, float clipBottom) {
      class_327 f = this.font();
      boolean sel = s == this.selected;
      // solid tile, tinted a little with the server's own colour (one rounded fill: no strips, no square corners)
      int base = sel ? TurtMenuScreen.SURFACE_2 : hov ? TurtMenuScreen.SURFACE : TurtMenuScreen.SURFACE;
      int bg = Paint.mix(base, wash(s) | 0xFF000000, density > 0 ? 0.12f : 0.09f);   // the server's own colour (OneClient-style)
      if (sel) com.turtmod.ui.kit.PixelBox.box(ctx, x, y, w, h, bg, TurtMenuScreen.ACCENT);
      else com.turtmod.ui.kit.PixelBox.round(ctx, x, y, w, h, 8, bg);
      this.tileBg = bg;
      if (density > 0) {   // the server's own picture (taken while you played) as the whole tile's background
         class_2960 pic = ShellImages.serverPicture(s.field_3761);
         if (pic != null) ShellImages.fullBackdrop(ctx, pic, x, y, w, h, 2, 6, bg, hov || sel ? 0xFFFFFFFF : 0xE6FFFFFF);
      }
      float top = Math.max(y, clipTop), bot = Math.min(y + h, clipBottom);
      if (bot - top > 1) this.hits.add(new Hit("tile", x, top, w, bot - top, s));
      int is = density == 0 ? 16 : density == 1 ? 32 : 44;
      this.drawIcon(ctx, s, x + 6, y + (density == 0 ? 4 : 6), is);
      float tx = x + is + 12;
      String pingTxt = ok(s) ? s.field_3758 + " ms" : s.method_55825() == class_642.class_9083.field_47881 ? "..." : "offline";
      float pw = Paint.uiWidth(f, pingTxt) * Paint.eff(0.75f);
      boolean fav = isFav(s);
      float sx = x + w - 13, sy = y + 4;
      if ((fav || hov) && density > 0) {
         ShellIcons.draw(ctx, ShellIcons.STAR, sx, sy, 9, fav ? 0xFFE7C35A : TurtMenuScreen.FAINT);
         if (my >= clipTop && my < clipBottom) this.hits.add(new Hit("star", sx - 2, sy - 2, 13, 13, s));
      }
      if (density == 0) {
         if (fav) ShellIcons.draw(ctx, ShellIcons.STAR, x + w * 0.45f, y + 8, 7, 0xFFE7C35A);
         Paint.uiText(ctx, f, Paint.uiFit(f, this.name(s), w * 0.4f, 1f), tx, y + 8, TurtMenuScreen.TEXT);
         if (s.field_3753 != null && ok(s)) Paint.uiTextScaled(ctx, f, s.field_3753.getString(), x + w * 0.55f, y + 9, 0.75f, TurtMenuScreen.MUTED);
         Paint.uiTextScaled(ctx, f, pingTxt, x + w - 24 - pw, y + 9, 0.75f, TurtMenuScreen.MUTED);
         bars(ctx, s, x + w - 19, y + 8);
         return;
      }
      Paint.uiText(ctx, f, Paint.uiFit(f, this.name(s), w - (tx - x) - 20, 1f), tx, y + 7, TurtMenuScreen.TEXT);
      // MOTD, 1 or 2 lines, in the server's own colours
      if (s.field_3757 != null) {
         net.minecraft.class_11719 uf = Paint.uiFont();   // the server's own colours, in the smooth font
         List<class_5481> lines = f.method_1728(s.field_3757.method_27661().method_27694(st -> st.method_27704(uf)), (int) (w - (tx - x) - 8));
         int max = density == 2 ? 2 : 1;
         for (int i = 0; i < Math.min(max, lines.size()); i++) ctx.method_51430(f, lines.get(i), Math.round(tx), Math.round(y + 17 + i * 10), Paint.mix(TurtMenuScreen.MUTED, TurtMenuScreen.TEXT, 0.6f), false);
      }
      float by = y + h - 13;
      float bx2 = tx;
      PlayData.PingNews n = this.news.get(s);
      if (n != null && n.backOnline()) bx2 = this.badge(ctx, bx2, by, "Back online", 0xFF7CC35A);
      if (n != null && n.motdChanged()) bx2 = this.badge(ctx, bx2, by, "MOTD changed", 0xFF5AA9E6);
      if (n != null && n.versionChanged()) bx2 = this.badge(ctx, bx2, by, "New version", 0xFFE7C35A);
      if (this.isNew(s)) bx2 = this.badge(ctx, bx2, by, "New", TurtMenuScreen.ACCENT);
      if (PlayData.watching(s.field_3761)) ShellIcons.draw(ctx, ShellIcons.EYE, bx2 + 1, by + 1, 7, TurtMenuScreen.MUTED);
      if (s.field_3753 != null && ok(s)) {
         String pl = s.field_3753.getString();
         Paint.uiTextScaled(ctx, f, pl, x + w - 8 - Paint.uiWidth(f, pl) * Paint.eff(0.7f), by - 10, 0.7f, TurtMenuScreen.MUTED);
      }
      Paint.uiTextScaled(ctx, f, pingTxt, x + w - 24 - pw, by + 1, 0.75f, ok(s) ? TurtMenuScreen.TEXT : TurtMenuScreen.FAINT);
      bars(ctx, s, x + w - 19, by);
      if (density == 2) sparkline(ctx, s.field_3761, x + w - 70, by - 26, 60, 10, Paint.alpha(TurtMenuScreen.ACCENT, 0.8f));
   }

   private void drawLan(class_332 ctx, int mx, int my, float x, float y, float w, float h) {
      class_327 f = this.font();
      List<net.minecraft.class_1131> lan = this.lanList.method_45912();
      if (lan != null) this.lanCache = new ArrayList<>(lan);
      this.card(ctx, x, y, w, Math.min(h, 30 + Math.max(1, this.lanCache.size()) * 22), false);
      this.caption(ctx, "LAN games on your network", x + 12, y + 9);
      if (this.lanCache.isEmpty()) {
         Paint.uiTextScaled(ctx, f, Paint.uiFit(f, "Looking for games... (Open to LAN on another PC here)", (w - 24) / Paint.eff(0.75f), 1f), x + 12, y + 20, 0.75f, TurtMenuScreen.FAINT);
         return;
      }
      float ry = y + 22;
      for (net.minecraft.class_1131 e : this.lanCache) {
         boolean hov = this.hover(mx, my, x + 6, ry, w - 12, 20);
         com.turtmod.ui.kit.PixelBox.round(ctx, x + 6, ry, w - 12, 20, 6, hov ? TurtMenuScreen.SURFACE_2 : TurtMenuScreen.SURFACE);
         Paint.uiText(ctx, f, Paint.uiFit(f, e.method_4813(), w * 0.6f, 1f), x + 14, ry + 6, TurtMenuScreen.TEXT);
         Paint.uiTextScaled(ctx, f, e.method_4812(), x + w - 14 - Paint.uiWidth(f, e.method_4812()) * Paint.eff(0.75f), ry + 7, 0.75f, TurtMenuScreen.MUTED);
         this.hits.add(new Hit("lanJoin", x + 6, ry, w - 12, 20, e));
         ry += 22;
      }
   }

   private void drawDetail(class_332 ctx, int mx, int my, float x, float y, float w, float h) {
      class_327 f = this.font();
      class_642 s = this.selected;
      this.card(ctx, x, y, w, h, false);
      this.tileBg = ShellScreen.CARD;
      class_2960 pic = ShellImages.serverPicture(s.field_3761);
      if (pic != null) ShellImages.fullBackdrop(ctx, pic, x, y, w, 46, 3, 6, ShellScreen.CARD, -1);
      this.drawIcon(ctx, s, x + 10, y + 10, 32);
      Paint.uiText(ctx, f, Paint.uiFit(f, this.name(s), w - 56, 1f), x + 48, y + 12, TurtMenuScreen.TEXT);
      Paint.uiTextScaled(ctx, f, Paint.uiFit(f, s.field_3761, (w - 56) / Paint.eff(0.72f), 1f), x + 48, y + 24, 0.72f, TurtMenuScreen.MUTED);
      String st = ok(s) ? s.field_3758 + " ms" + (s.field_3753 != null ? " · " + s.field_3753.getString() + " online" : "")
         : s.method_55825() == class_642.class_9083.field_47881 ? "Pinging..." : "Offline";
      Paint.uiTextScaled(ctx, f, Paint.uiFit(f, st, (w - 56) / Paint.eff(0.72f), 1f), x + 48, y + 33, 0.72f, ok(s) ? TurtMenuScreen.ACCENT : TurtMenuScreen.FAINT);
      float cy = y + 50;
      this.caption(ctx, "Ping, last 7 days", x + 10, cy);
      cy += 10;
      int[] hist = PlayData.history(s.field_3761, PlayData.HOURS);
      int max = 1;
      for (int v : hist) max = Math.max(max, v);
      float gh = 26, gw = w - 20;
      com.turtmod.ui.kit.PixelBox.round(ctx, x + 10, cy, gw, gh, 4, TurtMenuScreen.SURFACE);
      boolean any = false;
      for (int i = 0; i < hist.length; i++) {
         if (hist[i] < 0) continue;
         any = true;
         float bh = Math.max(1, (gh - 4) * hist[i] / (float) max);
         int col = hist[i] < 80 ? 0xFF7CC35A : hist[i] < 200 ? 0xFFE7C35A : TurtMenuScreen.DANGER;
         Paint.rect(ctx, x + 12 + (gw - 4) * i / hist.length, cy + gh - 2 - bh, Math.max(0.6f, (gw - 4) / hist.length), bh, Paint.alpha(col, 0.85f));
      }
      if (!any) Paint.uiTextScaled(ctx, f, "Fills in as you use Play", x + 16, cy + 10, 0.7f, TurtMenuScreen.FAINT);
      else Paint.uiTextScaled(ctx, f, "max " + max + " ms", x + w - 16 - Paint.uiWidth(f, "max " + max + " ms") * Paint.eff(0.62f), cy + 3, 0.62f, TurtMenuScreen.FAINT);
      cy += gh + 6;
      PlayData.Stats stat = PlayData.stats(s.field_3761);
      String pl = stat.sessions == 0 ? "Not played yet" : "Played " + played(stat.minutes) + " · " + stat.sessions + " session" + (stat.sessions == 1 ? "" : "s");
      Paint.uiTextScaled(ctx, f, Paint.uiFit(f, pl, (w - 20) / Paint.eff(0.75f), 1f), x + 10, cy, 0.75f, TurtMenuScreen.MUTED);
      cy += 10;
      int usual = PlayData.usualPing(s.field_3761);
      if (usual >= 0) {
         Paint.uiTextScaled(ctx, f, "Usually " + usual + " ms around now", x + 10, cy, 0.75f, TurtMenuScreen.MUTED);
         cy += 10;
      }
      cy += 4;
      ProfileManager.Profile prof = this.profileOf(s);
      cy = this.detailRow(ctx, mx, my, x, cy, w, "Profile", prof == null ? "None" : prof.name, "cycleProfile");
      PlayData.Folder fo = this.folderOf(s);
      cy = this.detailRow(ctx, mx, my, x, cy, w, "Folder", fo == null ? "None" : fo.name, "cycleFolder");
      boolean watching = PlayData.watching(s.field_3761);
      this.detailRow(ctx, mx, my, x, cy, w, "Watch", watching ? "On" : "Off", "watch");
      float by = y + h - 22;
      float jw = Paint.uiWidth(f, "Join") + 18;
      this.pill(ctx, mx, my, x + w - jw - 10, by, "Join", "join", s, true);
      float ax = x + 10;
      ax += this.pill(ctx, mx, my, ax, by, "Edit", "edit", s, false) + 4;
      ax += this.pill(ctx, mx, my, ax, by, "Delete", "delete", s, false) + 4;
      if (ax + Paint.uiWidth(f, "Copy IP") + 18 < x + w - jw - 14) this.pill(ctx, mx, my, ax, by, "Copy IP", "copy", s, false);
   }

   private float detailRow(class_332 ctx, int mx, int my, float x, float y, float w, String label, String value, String kind) {
      class_327 f = this.font();
      boolean hov = this.hover(mx, my, x + 6, y, w - 12, 15);
      if (hov) com.turtmod.ui.kit.PixelBox.round(ctx, x + 6, y, w - 12, 15, 5, TurtMenuScreen.SURFACE_2);
      Paint.uiTextScaled(ctx, f, label, x + 12, y + 4, 0.8f, TurtMenuScreen.MUTED);
      String v = Paint.uiFit(f, value + " ›", w * 0.55f / Paint.eff(0.8f), 1f);
      Paint.uiTextScaled(ctx, f, v, x + w - 12 - Paint.uiWidth(f, v) * Paint.eff(0.8f), y + 4, 0.8f, TurtMenuScreen.TEXT);
      this.hits.add(new Hit(kind, x + 6, y, w - 12, 15, this.selected));
      return y + 16;
   }

   private ProfileManager.Profile profileOf(class_642 s) {
      String k = PlayData.key(s.field_3761);
      for (ProfileManager.Profile p : ProfileManager.list()) {
         if (p.servers == null) continue;
         for (String a : p.servers) if (PlayData.key(a).equals(k)) return p;
      }
      return null;
   }

   private void drawFolderMenu(class_332 ctx, int mx, int my) {
      class_327 f = this.font();
      String[] items = {"Rename", "Next colour", "Delete folder"};
      float w = 96, h = items.length * 15 + 6;
      float x = Math.min(this.folderMenuX, this.field_22789 - w - 4), y = Math.min(this.folderMenuY, this.field_22790 - h - 4);
      Paint.shadow(ctx, x, y, w, h, 6, 6, 0xFF000000);
      com.turtmod.ui.kit.PixelBox.round(ctx, x, y, w, h, 6, TurtMenuScreen.PANEL);
      for (int i = 0; i < items.length; i++) {
         float iy = y + 3 + i * 15;
         boolean hov = this.hover(mx, my, x + 3, iy, w - 6, 15);
         if (hov) com.turtmod.ui.kit.PixelBox.round(ctx, x + 3, iy, w - 6, 15, 4, TurtMenuScreen.SURFACE_2);
         Paint.uiText(ctx, f, items[i], x + 9, iy + 4, i == 2 ? TurtMenuScreen.DANGER : hov ? TurtMenuScreen.TEXT : Paint.mix(TurtMenuScreen.MUTED, TurtMenuScreen.TEXT, 0.6f));
         this.hits.add(new Hit("folderMenu", x + 3, iy, w - 6, 15, i));
      }
   }

   // ------------------------------------------------------------------ actions

   private void join(class_642 s) {
      net.minecraft.class_412.method_36877(this, this.field_22787, net.minecraft.class_639.method_2950(s.field_3761), s, false, null);
   }

   private void add() {
      class_642 e = new class_642(net.minecraft.class_1074.method_4662("selectServer.defaultName"), "", class_642.class_8678.field_45611);
      this.field_22787.method_1507(new net.minecraft.class_422(this, class_2561.method_43471("manageServer.add.title"), ok -> {
         if (ok) {
            class_642 known = this.servers.method_44296(e.field_3761);
            if (known != null) known.method_44292(e);
            else this.servers.method_2988(e, false);
            this.servers.method_2987();
            this.selected = known != null ? known : e;
            this.reload();
         }
         this.field_22787.method_1507(this);
      }, e));
   }

   private void direct() {
      class_642 e = new class_642(net.minecraft.class_1074.method_4662("selectServer.defaultName"), "", class_642.class_8678.field_45611);
      this.field_22787.method_1507(new net.minecraft.class_420(this, ok -> {
         if (ok) {
            class_642 known = this.servers.method_44295(e.field_3761);
            this.join(known != null ? known : e);
         } else {
            this.field_22787.method_1507(this);
         }
      }, e));
   }

   private void edit(class_642 s) {
      class_642 copy = new class_642(s.field_3752, s.field_3761, class_642.class_8678.field_45611);
      copy.method_2996(s);
      String oldAddr = s.field_3761;
      this.field_22787.method_1507(new net.minecraft.class_422(this, class_2561.method_43471("manageServer.edit.title"), ok -> {
         if (ok) {
            s.field_3752 = copy.field_3752;
            s.field_3761 = copy.field_3761;
            s.method_2996(copy);
            this.servers.method_2987();
            if (!oldAddr.equalsIgnoreCase(s.field_3761)) {
               s.method_55824(class_642.class_9083.field_47880);
               this.reload();
            }
         }
         this.field_22787.method_1507(this);
      }, copy));
   }

   private void delete(class_642 s) {
      this.field_22787.method_1507(new net.minecraft.class_410(ok -> {
         if (ok) {
            this.servers.method_2983(s);
            this.servers.method_2987();
            if (this.selected == s) this.selected = null;
            this.all.remove(s);
            this.shownAt = 0;
         }
         this.field_22787.method_1507(this);
      }, class_2561.method_43471("selectServer.deleteQuestion"), class_2561.method_43469("selectServer.deleteWarning", s.field_3752),
         class_2561.method_43471("selectServer.deleteButton"), net.minecraft.class_5244.field_24335));
   }

   private void cycleProfile(class_642 s) {
      List<ProfileManager.Profile> list = ProfileManager.list();
      ProfileManager.Profile cur = this.profileOf(s);
      int idx = cur == null ? -1 : list.indexOf(cur);
      ProfileManager.Profile next = idx + 1 < list.size() ? list.get(idx + 1) : null;
      String k = PlayData.key(s.field_3761);
      for (ProfileManager.Profile p : list) {   // a server switches to one profile at most
         List<String> old = p.servers == null ? List.of() : p.servers;
         List<String> keep = new ArrayList<>();
         for (String a : old) if (!PlayData.key(a).equals(k)) keep.add(a);
         if (p == next) keep.add(s.field_3761);
         if (keep.size() != old.size() || p == next) ProfileManager.setServers(p.id, String.join(",", keep));
      }
      ShellToasts.push(next == null ? "No profile for this server" : "Joining switches to " + next.name, 0);
   }

   private void cycleFolder(class_642 s) {
      List<PlayData.Folder> fs = PlayData.folders();
      if (fs.isEmpty()) {
         ShellToasts.push("Make a folder first (+ New folder)", 0);
         return;
      }
      PlayData.Folder cur = this.folderOf(s);
      int idx = cur == null ? -1 : fs.indexOf(cur);
      String k = PlayData.key(s.field_3761);
      for (PlayData.Folder f : fs) f.servers.removeIf(a -> PlayData.key(a).equals(k));
      if (idx + 1 < fs.size()) fs.get(idx + 1).servers.add(s.field_3761);
      PlayData.changedFolders();
   }

   @Override
   protected boolean onHit(Hit h, int button, double mx, double my) {
      TurtModConfig c = cfg();
      if (h.kind().equals("gridArea")) return false;
      if (this.folderMenu >= 0 && !h.kind().equals("folderMenu")) this.folderMenu = -1;
      if (this.renaming >= 0 && !h.kind().equals("folder")) this.commitRename();
      switch (h.kind()) {
         case "classic" -> {
            bypass = true;
            this.field_22787.method_1507(new net.minecraft.class_500(this.parent));
         }
         case "refresh" -> {
            this.ping.close();   // drop stale pings first: spamming Refresh can't pile them up
            for (class_642 s : this.all) s.method_55824(class_642.class_9083.field_47880);
            this.news.clear();
            this.reload();
         }
         case "add" -> this.add();
         case "direct" -> this.direct();
         case "density" -> {
            if (c != null) {
               c.misc.playDensity = (Integer) h.p();
               com.turtmod.config.ConfigManager.save(c);
            }
         }
         case "folder" -> {
            String key = (String) h.p();
            if (button == 1 && key.startsWith("f:")) {
               this.folderMenu = Integer.parseInt(key.substring(2));
               this.folderMenuX = (float) mx;
               this.folderMenuY = (float) my;
               return true;
            }
            if (this.renaming >= 0) this.commitRename();
            this.folder = key;
            lastFolder = key;
            this.scroll = this.scrollTarget = 0;
         }
         case "newFolder" -> {
            List<PlayData.Folder> fs = PlayData.folders();
            PlayData.Folder fo = new PlayData.Folder();
            fo.name = "Folder " + (fs.size() + 1);
            fo.color = FOLDER_COLORS[fs.size() % FOLDER_COLORS.length];
            fs.add(fo);
            PlayData.changedFolders();
            this.renaming = fs.size() - 1;
            this.renameText = "";
            this.folder = "f:" + this.renaming;
            lastFolder = "all";
         }
         case "folderMenu" -> {
            int i = this.folderMenu, item = (Integer) h.p();
            this.folderMenu = -1;
            List<PlayData.Folder> fs = PlayData.folders();
            if (i < 0 || i >= fs.size()) return true;
            if (item == 0) {
               this.renaming = i;
               this.renameText = fs.get(i).name;
            } else if (item == 1) {
               int cur = 0;
               for (int k = 0; k < FOLDER_COLORS.length; k++) if (FOLDER_COLORS[k] == fs.get(i).color) cur = k;
               fs.get(i).color = FOLDER_COLORS[(cur + 1) % FOLDER_COLORS.length];
               PlayData.changedFolders();
            } else {
               fs.remove(i);
               PlayData.changedFolders();
               this.folder = "all";
               lastFolder = "all";
            }
         }
         case "star" -> {
            class_642 s = (class_642) h.p();
            if (c.misc.favoriteServers == null) c.misc.favoriteServers = new ArrayList<>();
            if (!c.misc.favoriteServers.remove(s.field_3761)) c.misc.favoriteServers.add(s.field_3761);
            this.shownAt = 0;   // re-sort now
            com.turtmod.config.ConfigManager.save(c);
         }
         case "tile" -> {
            class_642 s = (class_642) h.p();
            long now = System.currentTimeMillis();
            if (button == 0 && this.lastClicked == s && now - this.lastClickAt < 350) {
               this.join(s);
               return true;
            }
            this.selected = s;
            this.lastClicked = s;
            this.lastClickAt = now;
         }
         case "unselect" -> this.selected = null;
         case "join" -> this.join((class_642) h.p());
         case "edit" -> this.edit((class_642) h.p());
         case "delete" -> this.delete((class_642) h.p());
         case "copy" -> {
            this.field_22787.field_1774.method_1455(((class_642) h.p()).field_3761);
            ShellToasts.push("Address copied", 0);
         }
         case "cycleProfile" -> this.cycleProfile((class_642) h.p());
         case "cycleFolder" -> this.cycleFolder((class_642) h.p());
         case "watch" -> {
            class_642 s = (class_642) h.p();
            boolean on = !PlayData.watching(s.field_3761);
            PlayData.setWatching(s.field_3761, on);
            ShellToasts.push(on ? "Watching " + this.name(s) + ": you'll hear when it's back" : "Stopped watching " + this.name(s), 0);
         }
         case "lanJoin" -> {
            net.minecraft.class_1131 e = (net.minecraft.class_1131) h.p();
            this.join(new class_642(e.method_4813(), e.method_4812(), class_642.class_8678.field_45610));
         }
         default -> {
            return false;
         }
      }
      return true;
   }

   private void commitRename() {
      List<PlayData.Folder> fs = PlayData.folders();
      if (this.renaming >= 0 && this.renaming < fs.size() && !this.renameText.isBlank()) {
         fs.get(this.renaming).name = this.renameText.trim();
         PlayData.changedFolders();
      }
      this.renaming = -1;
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
   public boolean method_25400(net.minecraft.class_11905 input) {
      if (this.renaming >= 0) {
         char ch = (char) input.comp_4793();
         if (ch >= ' ' && ch != 127 && this.renameText.length() < 24) this.renameText += ch;
         return true;
      }
      return super.method_25400(input);
   }

   @Override
   public boolean method_25404(class_11908 input) {
      int key = input.comp_4795();
      boolean ctrl = (input.comp_4797() & 2) != 0;
      if (this.renaming >= 0) {
         if (key == 257 || key == 335) this.commitRename();
         else if (key == 256) this.renaming = -1;
         else if (key == 259 && !this.renameText.isEmpty()) this.renameText = this.renameText.substring(0, this.renameText.length() - 1);
         return true;
      }
      if (ctrl && key == 70) {   // Ctrl+F
         this.method_25395(this.search);
         this.search.method_25365(true);
         return true;
      }
      if (this.palette == null && !this.search.method_25370()) {
         int i = this.selected == null ? -1 : this.shown.indexOf(this.selected);
         if (key >= 262 && key <= 265) {   // arrows move the selection
            int step = key == 262 ? 1 : key == 263 ? -1 : key == 264 ? this.cols : -this.cols;
            if (!this.shown.isEmpty()) this.selected = this.shown.get(Math.max(0, Math.min(this.shown.size() - 1, i < 0 ? 0 : i + step)));
            return true;
         }
         if ((key == 257 || key == 335) && this.selected != null) {
            this.join(this.selected);
            return true;
         }
         if (key == 261 && this.selected != null) {   // Delete (asks first)
            this.delete(this.selected);
            return true;
         }
         if (key == 65 && !ctrl) {   // A
            this.add();
            return true;
         }
         if (key == 82 && !ctrl) {   // R
            for (class_642 s : this.all) s.method_55824(class_642.class_9083.field_47880);
            this.reload();
            return true;
         }
      }
      return super.method_25404(input);
   }

   @Override
   protected void paletteSources(List<ShellPalette.Source> out) {
      out.add((q, list) -> {
         int i = 0;
         for (class_642 s : this.all) {
            float sc;
            if (q.isEmpty()) {
               if (!isFav(s) || i >= 4) continue;
               sc = -i;
            } else {
               MenuSearch.Result r = MenuSearch.score(new MenuSearch.Entry(this.name(s), s.field_3761, "join server " + s.field_3761, List.of()), q);
               if (r == null) continue;
               sc = r.score();
            }
            i++;
            list.add(new ShellPalette.Item("Servers", "Join " + this.name(s), s.field_3761, ShellIcons.GLOBE, sc, () -> this.join(s)));
         }
      });
   }
}
