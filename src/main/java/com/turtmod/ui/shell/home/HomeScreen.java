package com.turtmod.ui.shell.home;

import com.turtmod.TurtModClient;
import com.turtmod.config.ProfileManager;
import com.turtmod.config.TurtModConfig;
import com.turtmod.ui.menu.Paint;
import com.turtmod.ui.menu.TurtMenuScreen;
import com.turtmod.ui.shell.ShellIcons;
import com.turtmod.ui.shell.ShellImages;
import com.turtmod.ui.shell.ShellPalette;
import com.turtmod.ui.shell.ShellScreen;
import com.turtmod.ui.shell.ShellToasts;
import com.turtmod.utils.PlayData;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.class_10799;
import net.minecraft.class_2960;
import net.minecraft.class_310;
import net.minecraft.class_327;
import net.minecraft.class_332;
import net.minecraft.class_437;
import net.minecraft.class_642;

/**
 * TurtMod Home (round 11, replaces Turtle Island): one calm page with what you most likely want next.
 * Continue (your last server or world, with live ping), Recent, Pinned, You (skin + profile) and News.
 * "Classic menu" in the corner switches to vanilla's title screen for this session; General › Menus turns Home off.
 */
public class HomeScreen extends ShellScreen {
   /** Set when Home broke: vanilla's title screen until restart. */
   public static boolean failed;
   /** "Classic menu" was picked: vanilla's title screen until restart (or until Home is opened again). */
   public static boolean classicSession;
   /** Dev smoke tests: throw while drawing to check the fallback. */
   public static boolean devCrash;

   private final List<PlayData.Recent> recent = new ArrayList<>();
   private final Map<String, String> serverNames = new HashMap<>();     // address -> saved name
   private final Map<String, byte[]> serverIcons = new HashMap<>();     // address -> favicon bytes
   private final net.minecraft.class_644 pinger = new net.minecraft.class_644();
   private class_642 heroServer;
   private boolean profilesOpen;

   public HomeScreen() {
      super("TurtMod Home");
   }

   private static TurtModConfig cfg() {
      return TurtModClient.getConfig();
   }

   @Override
   protected void method_25426() {
      super.method_25426();
      this.recent.clear();
      this.recent.addAll(PlayData.recent());
      this.serverNames.clear();
      this.serverIcons.clear();
      try {   // saved names + favicons from servers.dat (vanilla's list)
         net.minecraft.class_641 list = new net.minecraft.class_641(this.field_22787);
         list.method_2981();
         for (int i = 0; i < list.method_2984(); i++) {
            class_642 s = list.method_2982(i);
            if (s.field_3761 == null) continue;
            String key = s.field_3761.toLowerCase(Locale.ROOT);
            this.serverNames.put(key, s.field_3752);
            if (s.method_49306() != null) this.serverIcons.put(key, s.method_49306());
         }
      } catch (Exception ignored) {
      }
      if (this.heroServer == null && !this.recent.isEmpty() && !this.recent.get(0).isWorld()) this.pingHero(this.recent.get(0));
   }

   private void pingHero(PlayData.Recent r) {
      class_642 s = new class_642(r.title(), r.id, class_642.class_8678.field_45611);
      this.heroServer = s;
      s.method_55824(class_642.class_9083.field_47881);
      class_310 mc = this.field_22787;
      com.turtmod.utils.TurtAsync.NET.execute(() -> {
         try {
            this.pinger.method_3003(s, () -> {
            }, () -> s.method_55824(s.field_3756 == net.minecraft.class_155.method_16673().comp_4027()
               ? class_642.class_9083.field_47884 : class_642.class_9083.field_47883),
               net.minecraft.class_12239.method_75867(mc.field_1690.method_1639()));
         } catch (Exception e) {
            s.method_55824(class_642.class_9083.field_47882);
         }
      });
   }

   @Override
   public void method_25393() {
      super.method_25393();
      this.pinger.method_3000();
   }

   @Override
   public void method_25432() {
      super.method_25432();
      this.pinger.method_3004();
   }

   @Override
   protected String railActive() {
      return "home";
   }

   @Override
   protected class_437 fallback() {
      return new net.minecraft.class_442();
   }

   @Override
   protected void markFailed() {
      failed = true;
   }

   // ------------------------------------------------------------------ helpers

   private class_2960 iconFor(PlayData.Recent r) {
      if (r.isWorld()) return ShellImages.worldIcon(r.id);
      String key = r.id.toLowerCase(Locale.ROOT);
      byte[] fav = this.heroServer != null && r.id.equalsIgnoreCase(this.heroServer.field_3761) && this.heroServer.method_49306() != null
         ? this.heroServer.method_49306() : this.serverIcons.get(key);
      return ShellImages.serverIcon(r.id, fav);
   }

   private String nameFor(PlayData.Recent r) {
      if (!r.isWorld()) {
         String n = this.serverNames.get(r.id.toLowerCase(Locale.ROOT));
         if (n != null && !com.turtmod.utils.ServerNames.isDefault(n)) return n;
         return com.turtmod.utils.ServerNames.display(r.name, r.id);
      }
      return r.title();
   }

   private int iconBg = CARD;   // the colour under the icon being drawn (for its rounded corners)

   private void icon(class_332 ctx, PlayData.Recent r, float x, float y, int size) {
      class_2960 id = this.iconFor(r);
      if (id != null) {
         ShellImages.drawCover(ctx, id, x, y, size, size, -1);
         com.turtmod.ui.kit.PixelBox.cornerMask(ctx, x, y, size, size, Math.max(2, size / 6f), this.iconBg);
         return;
      }
      com.turtmod.ui.kit.PixelBox.round(ctx, x, y, size, size, size / 5f, TurtMenuScreen.SURFACE_2);
      ShellIcons.draw(ctx, r.isWorld() ? ShellIcons.CUBE : ShellIcons.GLOBE, x + size * 0.22f, y + size * 0.22f, size * 0.56f, TurtMenuScreen.MUTED);
   }

   private void open(PlayData.Recent r) {
      class_310 mc = this.field_22787;
      if (r.isWorld()) {
         mc.method_41735().method_57784(r.id, () -> mc.method_1507(new HomeScreen()));
      } else {
         com.turtmod.utils.UtilityTweaks.connect(mc, this, r.id, this.nameFor(r));
      }
   }

   private static String greeting() {
      int h = java.time.LocalTime.now().getHour();
      return h < 5 ? "Good night" : h < 12 ? "Good morning" : h < 18 ? "Good afternoon" : "Good evening";
   }

   private String playerName() {
      try {
         return this.field_22787.method_1548().method_1676();
      } catch (RuntimeException e) {
         return "player";
      }
   }

   // ------------------------------------------------------------------ layout

   @Override
   protected void drawContent(class_332 ctx, int mx, int my, float x, float y, float w, float h) {
      if (devCrash) {
         devCrash = false;
         throw new IllegalStateException("dev: forced Home crash");
      }
      class_327 f = this.font();
      TurtModConfig c = cfg();
      // header: greeting + date, Classic button on the right
      Paint.textScaled(ctx, f, greeting() + ", " + this.playerName(), x, y + 2, 1.3f, TurtMenuScreen.TEXT);
      String date = java.time.LocalDate.now().format(java.time.format.DateTimeFormatter.ofPattern("EEEE d MMMM", Locale.ENGLISH));
      Paint.textScaled(ctx, f, date, x, y + 16, 0.75f, TurtMenuScreen.MUTED);
      float cbw = f.method_1727("Classic menu") + 18;
      this.pill(ctx, mx, my, x + w - cbw, y + 2, "Classic menu", "classic", null, false);
      float wbw = f.method_1727("Singleplayer") + 18;   // opens the Worlds list
      this.pill(ctx, mx, my, x + w - cbw - wbw - 6, y + 2, "Singleplayer", "warmup", null, false);

      float top = y + 30, avail = h - 30;
      float gap = 8;
      float leftW = Math.round((w - gap) * 0.64f), rightW = w - gap - leftW;
      float rx = x + leftW + gap;
      boolean showMain = c == null || c.misc.menuShowContinue;
      boolean showYou = c == null || c.misc.menuShowIsland;

      // left column: Continue + Recent
      float heroH = Math.max(66, Math.min(110, avail * 0.46f));
      if (showMain) {
         this.drawHero(ctx, mx, my, x, top, leftW, heroH);
         this.drawRecent(ctx, mx, my, x, top + heroH + gap, leftW, avail - heroH - gap);
      } else {
         this.drawPinned(ctx, mx, my, x, top, leftW, avail);
      }
      // right column: You, Pinned, News
      float youH = showYou ? Math.max(66, Math.min(110, avail * 0.46f)) : 0;
      if (showYou) this.drawYou(ctx, mx, my, rx, top, rightW, youH);
      float restY = top + (showYou ? youH + gap : 0), restH = avail - (showYou ? youH + gap : 0);
      if (showMain) {
         float pinH = Math.max(40, (restH - gap) * 0.5f);
         this.drawPinned(ctx, mx, my, rx, restY, rightW, pinH);
         this.drawNews(ctx, mx, my, rx, restY + pinH + gap, rightW, restH - pinH - gap);
      } else {
         this.drawNews(ctx, mx, my, rx, restY, rightW, restH);
      }
      if (c != null && !c.misc.homeIntroSeen) this.drawIntro(ctx, mx, my, x, y, w, h);
      if (this.profilesOpen) this.drawProfiles(ctx, mx, my);
   }

   private void drawHero(class_332 ctx, int mx, int my, float x, float y, float w, float h) {
      class_327 f = this.font();
      if (this.recent.isEmpty()) {
         this.card(ctx, x, y, w, h, false);
         this.caption(ctx, "Start playing", x + 12, y + 10);
         Paint.textScaled(ctx, f, "Welcome to TurtMod", x + 12, y + 22, 1.2f, TurtMenuScreen.TEXT);
         Paint.textScaled(ctx, f, "What you play shows up here, one click to jump back in.", x + 12, y + 38, 0.75f, TurtMenuScreen.MUTED);
         float bx = x + 12, by = y + h - 24;
         bx += this.pill(ctx, mx, my, bx, by, "Servers", "go:play", null, true) + 6;
         this.pill(ctx, mx, my, bx, by, "Worlds", "go:worlds", null, false);
         return;
      }
      PlayData.Recent r = this.recent.get(0);
      boolean hov = this.hover(mx, my, x, y, w, h);
      this.card(ctx, x, y, w, h, hov);
      class_2960 img = r.isWorld() ? this.iconFor(r) : ShellImages.serverPicture(r.id);
      if (img != null) {   // the world's / server's picture as a soft backdrop on the right
         int bg = hov ? CARD_HOVER : CARD;
         float bw = Math.min(w * 0.5f, (h - 8) * 16f / 9f), bx = x + w - bw - 4;
         ShellImages.drawCover(ctx, img, bx, y + 4, bw, h - 8, 0x88FFFFFF);
         Paint.hGradient(ctx, bx, y + 4, bw, h - 8, bg, bg & 0x00FFFFFF);   // fades into the card
         com.turtmod.ui.kit.PixelBox.cornerMask(ctx, bx, y + 4, bw, h - 8, 7, bg);
      }
      int is = (int) Math.min(48, h - 24);
      this.iconBg = hov ? CARD_HOVER : CARD;
      this.icon(ctx, r, x + 12, y + (h - is) / 2f, is);
      this.iconBg = CARD;
      float tx = x + 24 + is;
      this.caption(ctx, "Continue · " + (r.isWorld() ? "World" : "Server"), tx, y + 12);
      Paint.textScaled(ctx, f, Paint.fit(f, this.nameFor(r), (w - (tx - x) - 70) / 1.2f, 1f), tx, y + 23, 1.2f, TurtMenuScreen.TEXT);
      String sub;
      if (r.isWorld()) {
         sub = "Singleplayer · " + ago(r.time);
      } else {
         sub = r.id;
         class_642 s = this.heroServer;
         if (s != null && s.field_3761.equalsIgnoreCase(r.id)) {
            class_642.class_9083 st = s.method_55825();
            if (st == class_642.class_9083.field_47884 || st == class_642.class_9083.field_47883) {
               sub += " · " + s.field_3758 + " ms";
               int usual = PlayData.usualPing(r.id);
               if (usual >= 0) sub += " (usually " + usual + ")";
               if (s.field_3753 != null) sub += " · " + s.field_3753.getString() + " online";
            } else if (st == class_642.class_9083.field_47882) {
               sub += " · can't reach it right now";
            } else {
               sub += " · pinging...";
            }
         }
      }
      Paint.textScaled(ctx, f, Paint.fit(f, sub, w - (tx - x) - 70, 0.75f), tx, y + 39, 0.75f, TurtMenuScreen.MUTED);
      String go = r.isWorld() ? "Play" : "Join";
      float gw = f.method_1727(go) + 18;
      this.pill(ctx, mx, my, x + w - gw - 12, y + h - 28, go, "open", r, true);
      this.hits.add(new Hit("open", x, y, w, h, r));
   }

   private void drawRecent(class_332 ctx, int mx, int my, float x, float y, float w, float h) {
      class_327 f = this.font();
      if (h < 30) return;
      this.card(ctx, x, y, w, h, false);
      this.caption(ctx, "Recent", x + 12, y + 9);
      List<PlayData.Recent> tiles = this.recent.size() > 1 ? this.recent.subList(1, Math.min(this.recent.size(), 9)) : List.of();
      if (tiles.isEmpty()) {
         Paint.textScaled(ctx, f, "Your other servers and worlds will line up here.", x + 12, y + 24, 0.75f, TurtMenuScreen.FAINT);
         return;
      }
      float tg = 6;
      int cols = Math.max(1, Math.min(6, (int) ((w - 24 + tg) / (118 + tg))));   // from the width: names stay readable
      float tw = (w - 24 - tg * (cols - 1)) / cols;
      float rowsFit = Math.max(1, (float) Math.floor((h - 26 + tg) / (30 + tg)));
      float th = 30;
      for (int i = 0; i < tiles.size() && i / cols < rowsFit; i++) {
         PlayData.Recent r = tiles.get(i);
         float tx = x + 12 + (i % cols) * (tw + tg), ty = y + 22 + (i / cols) * (th + tg);
         boolean hov = this.hover(mx, my, tx, ty, tw, th);
         com.turtmod.ui.kit.PixelBox.round(ctx, tx, ty, tw, th, 7, hov ? TurtMenuScreen.SURFACE_2 : TurtMenuScreen.SURFACE);
         this.iconBg = hov ? TurtMenuScreen.SURFACE_2 : TurtMenuScreen.SURFACE;
         this.icon(ctx, r, tx + 5, ty + 5, 20);
         this.iconBg = CARD;
         Paint.textScaled(ctx, f, Paint.fit(f, this.nameFor(r), (tw - 34) / 0.8f, 1f), tx + 30, ty + 7, 0.8f, TurtMenuScreen.TEXT);
         Paint.textScaled(ctx, f, ago(r.time), tx + 30, ty + 17, 0.65f, TurtMenuScreen.FAINT);
         this.hits.add(new Hit("open", tx, ty, tw, th, r));
         if (hov) {   // ✕ forgets it
            float cx = tx + tw - 12, cy = ty + 2;
            boolean ch = this.hover(mx, my, cx, cy, 10, 10);
            com.turtmod.ui.kit.PixelBox.round(ctx, cx, cy, 10, 10, 5, ch ? TurtMenuScreen.DANGER : 0xCC0D1014);
            ShellIcons.draw(ctx, ShellIcons.CLOSE, cx + 2, cy + 2, 6, 0xFFFFFFFF);
            this.hits.add(new Hit("forget", cx, cy, 10, 10, r));
         }
      }
   }

   private void drawYou(class_332 ctx, int mx, int my, float x, float y, float w, float h) {
      class_327 f = this.font();
      boolean hovSkin = this.hover(mx, my, x + w - 60, y, 60, h);
      this.card(ctx, x, y, w, h, false);
      this.caption(ctx, "You", x + 12, y + 9);
      Paint.text(ctx, f, Paint.fit(f, this.playerName(), w - 80, 1f), x + 12, y + 22, TurtMenuScreen.TEXT);
      ProfileManager.Profile act = ProfileManager.active();
      String prof = (act != null ? act.name : "Default profile") + " ▾";
      float pw = Math.min(w - 76, f.method_1727(prof) * 0.75f + 12);
      boolean ph = this.hover(mx, my, x + 12, y + 36, pw, 14);
      com.turtmod.ui.kit.PixelBox.round(ctx, x + 12, y + 36, pw, 14, 7, ph ? TurtMenuScreen.SURFACE_2 : TurtMenuScreen.SURFACE);
      Paint.textScaled(ctx, f, Paint.fit(f, prof, (pw - 10) / 0.75f, 1f), x + 18, y + 40, 0.75f, TurtMenuScreen.MUTED);
      this.hits.add(new Hit("profiles", x + 12, y + 36, pw, 14, null));
      float by = y + h - 24;
      if (by > y + 54) this.pill(ctx, mx, my, x + 12, by, "Wardrobe", "go:wardrobe", null, false);
      // your skin, looking at the mouse; click it for the Wardrobe
      float scale = Math.min(h * 0.42f, 44), cx = x + w - 32, feet = y + h - 8;
      float dx = mx - cx, dy = my - (feet - scale * 1.6f);
      float yaw = Math.max(-40f, Math.min(40f, dx * 0.25f)), pitch = Math.max(-25f, Math.min(25f, dy * 0.2f));
      com.turtmod.ui.menu.MenuPreviews.drawPlayer(ctx, this.field_22787, cx, feet, scale, 180f - yaw * 0.4f, yaw * 0.6f, pitch, false);
      this.hits.add(new Hit("go:wardrobe", x + w - 60, y, 60, h, null));
      if (hovSkin) Paint.textScaled(ctx, f, "Wardrobe", x + w - 54, y + 8, 0.65f, TurtMenuScreen.MUTED);
   }

   private void drawPinned(class_332 ctx, int mx, int my, float x, float y, float w, float h) {
      class_327 f = this.font();
      if (h < 30) return;
      this.card(ctx, x, y, w, h, false);
      this.caption(ctx, "Pinned", x + 12, y + 9);
      TurtModConfig c = cfg();
      List<PlayData.Recent> pins = new ArrayList<>();
      if (c != null && c.misc.favoriteServers != null) for (String a : c.misc.favoriteServers) pins.add(pinEntry(PlayData.SERVER, a));
      if (c != null && c.misc.favoriteWorlds != null) for (String wd : c.misc.favoriteWorlds) pins.add(pinEntry(PlayData.WORLD, wd));
      if (pins.isEmpty()) {
         Paint.textScaled(ctx, f, Paint.fit(f, "Star a server or world to pin it here.", (w - 24) / 0.75f, 1f), x + 12, y + 24, 0.75f, TurtMenuScreen.FAINT);
         return;
      }
      float ry = y + 21;
      for (PlayData.Recent r : pins) {
         if (ry + 16 > y + h - 4) break;
         boolean hov = this.hover(mx, my, x + 6, ry, w - 12, 16);
         if (hov) com.turtmod.ui.kit.PixelBox.round(ctx, x + 6, ry, w - 12, 16, 5, TurtMenuScreen.SURFACE_2);
         this.iconBg = hov ? TurtMenuScreen.SURFACE_2 : CARD;
         this.icon(ctx, r, x + 10, ry + 2, 12);
         this.iconBg = CARD;
         Paint.textScaled(ctx, f, Paint.fit(f, this.nameFor(r), (w - 44) / 0.85f, 1f), x + 27, ry + 4.5f, 0.85f, TurtMenuScreen.TEXT);
         ShellIcons.draw(ctx, ShellIcons.STAR, x + w - 18, ry + 4, 8, 0xFFE7C35A);
         this.hits.add(new Hit("open", x + 6, ry, w - 12, 16, r));
         ry += 17;
      }
   }

   private static PlayData.Recent pinEntry(String type, String id) {
      PlayData.Recent r = new PlayData.Recent();
      r.type = type;
      r.id = id;
      r.name = PlayData.WORLD.equals(type) ? PlayData.worldName(id) : id;
      return r;
   }

   private void drawNews(class_332 ctx, int mx, int my, float x, float y, float w, float h) {
      class_327 f = this.font();
      if (h < 30) return;
      boolean hov = this.hover(mx, my, x, y, w, h);
      this.card(ctx, x, y, w, h, hov);
      String upd = com.turtmod.utils.UpdateChecker.newerVersion();
      this.caption(ctx, upd != null ? "Update " + upd + " available" : "What's new", x + 12, y + 9);
      if (upd != null || com.turtmod.ui.menu.WhatsNewScreen.hasUnseen()) com.turtmod.ui.kit.PixelBox.round(ctx, x + w - 14, y + 9, 5, 5, 2.5f, TurtMenuScreen.ACCENT);
      float ly = y + 21;
      for (String line : com.turtmod.ui.menu.WhatsNewScreen.latestLines(3)) {
         if (ly + 9 > y + h - 4) break;
         String l = line.startsWith("- ") ? "• " + line.substring(2) : line;
         Paint.textScaled(ctx, f, Paint.fit(f, l, (w - 24) / 0.75f, 1f), x + 12, ly, 0.75f, TurtMenuScreen.MUTED);
         ly += 10;
      }
      this.hits.add(new Hit("news", x, y, w, h, null));
   }

   /** First visit: say what this is and offer the vanilla menu right away. */
   private void drawIntro(class_332 ctx, int mx, int my, float x, float y, float w, float h) {
      class_327 f = this.font();
      float cw = Math.min(250, w), ch = 62, cx = x + w - cw, cy = y + h - ch;
      Paint.shadow(ctx, cx, cy, cw, ch, 10, 10, 0xFF000000);
      com.turtmod.ui.kit.PixelBox.round(ctx, cx, cy, cw, ch, 10, TurtMenuScreen.PANEL);
      com.turtmod.ui.kit.PixelBox.round(ctx, cx, cy + 10, 2, ch - 20, 1, TurtMenuScreen.ACCENT);
      Paint.text(ctx, f, "This is the new TurtMod Home", cx + 12, cy + 9, TurtMenuScreen.TEXT);
      Paint.textScaled(ctx, f, Paint.fit(f, "Prefer the vanilla menu? Switch any time in General › Menus.", (cw - 24) / 0.72f, 1f), cx + 12, cy + 21, 0.72f, TurtMenuScreen.MUTED);
      float bx = cx + 12, by = cy + ch - 22;
      bx += this.pill(ctx, mx, my, bx, by, "Keep Home", "intro:keep", null, true) + 6;
      this.pill(ctx, mx, my, bx, by, "Use vanilla menu", "intro:vanilla", null, false);
   }

   private void drawProfiles(class_332 ctx, int mx, int my) {
      class_327 f = this.font();
      List<ProfileManager.Profile> list = ProfileManager.list();
      Hit anchor = null;
      for (Hit hh : this.hits) if (hh.kind().equals("profiles")) anchor = hh;
      if (anchor == null) return;
      float pw = 140, ph = Math.max(1, list.size()) * 16 + 24, px = anchor.x(), py = anchor.y() + anchor.h() + 3;
      if (py + ph > this.field_22790 - 4) py = anchor.y() - ph - 3;
      Paint.shadow(ctx, px, py, pw, ph, 8, 8, 0xFF000000);
      com.turtmod.ui.kit.PixelBox.round(ctx, px, py, pw, ph, 8, TurtMenuScreen.PANEL);
      ProfileManager.Profile act = ProfileManager.active();
      float iy = py + 4;
      for (ProfileManager.Profile p : list) {
         boolean on = act != null && act.id.equals(p.id);
         boolean h = this.hover(mx, my, px + 3, iy, pw - 6, 16);
         if (h) com.turtmod.ui.kit.PixelBox.round(ctx, px + 3, iy, pw - 6, 16, 5, TurtMenuScreen.SURFACE_2);
         Paint.text(ctx, f, Paint.fit(f, p.name, pw - 30, 1f), px + 10, iy + 4, on ? TurtMenuScreen.ACCENT : TurtMenuScreen.TEXT);
         if (on) ShellIcons.draw(ctx, ShellIcons.CHECK, px + pw - 18, iy + 4, 8, TurtMenuScreen.ACCENT);
         this.hits.add(new Hit("profile", px + 3, iy, pw - 6, 16, p));
         iy += 16;
      }
      Paint.textScaled(ctx, f, "Manage profiles...", px + 10, iy + 5, 0.75f, TurtMenuScreen.MUTED);
      this.hits.add(new Hit("profilesManage", px + 3, iy, pw - 6, 16, null));
   }

   // ------------------------------------------------------------------ input

   @Override
   protected boolean onHit(Hit h, int button, double mx, double my) {
      class_310 mc = this.field_22787;
      TurtModConfig c = cfg();
      boolean wasProfiles = this.profilesOpen;
      this.profilesOpen = false;
      switch (h.kind()) {
         case "classic" -> {
            classicSession = true;
            ShellToasts.push("Vanilla menu until restart", 0);
            mc.method_1507(new net.minecraft.class_442());
         }
         case "open" -> this.open((PlayData.Recent) h.p());
         case "warmup" -> {   // "Singleplayer": the Worlds list
            com.turtmod.ui.shell.worlds.WorldsScreen.openTab = "All";
            mc.method_1507(new net.minecraft.class_526(this));
         }
         case "forget" -> {
            PlayData.Recent r = (PlayData.Recent) h.p();
            PlayData.remove(r.type, r.id);
            this.recent.removeIf(x -> x.type.equals(r.type) && x.id.equals(r.id));
         }
         case "go:play" -> mc.method_1507(new net.minecraft.class_500(this));
         case "go:worlds" -> mc.method_1507(new net.minecraft.class_526(this));
         case "go:wardrobe" -> mc.method_1507(new com.turtmod.ui.menu.SkinsScreen(this));
         case "news" -> mc.method_1507(new com.turtmod.ui.menu.WhatsNewScreen(this));
         case "profiles" -> this.profilesOpen = !wasProfiles;
         case "profile" -> {
            ProfileManager.Profile p = (ProfileManager.Profile) h.p();
            boolean ok = ProfileManager.switchTo(p.id);
            ShellToasts.push(ok ? "Switched to " + p.name : "Could not load " + p.name, ok ? 0 : TurtMenuScreen.DANGER);
         }
         case "profilesManage" -> mc.method_1507(new com.turtmod.ui.menu.ProfilesScreen(this));
         case "intro:keep", "intro:vanilla" -> {
            if (c != null) {
               c.misc.homeIntroSeen = true;
               if (h.kind().equals("intro:vanilla")) c.misc.turtTitleScreen = false;
               com.turtmod.config.ConfigManager.save(c);
            }
            if (h.kind().equals("intro:vanilla")) mc.method_1507(new net.minecraft.class_442());
         }
         default -> {
            return false;
         }
      }
      return true;
   }

   @Override
   protected void paletteSources(List<ShellPalette.Source> out) {
      out.add((q, list) -> {   // jump back into anything you played
         int i = 0;
         for (PlayData.Recent r : this.recent) {
            String name = this.nameFor(r);
            float sc;
            if (q.isEmpty()) {
               if (i >= 3) break;
               sc = -i;
            } else {
               com.turtmod.ui.menu.MenuSearch.Result res = com.turtmod.ui.menu.MenuSearch.score(
                  new com.turtmod.ui.menu.MenuSearch.Entry(name, r.id, (r.isWorld() ? "world play " : "server join ") + r.id, List.of()), q);
               if (res == null) continue;
               sc = res.score();
            }
            i++;
            list.add(new ShellPalette.Item("Recent", (r.isWorld() ? "Play " : "Join ") + name, ago(r.time), r.isWorld() ? ShellIcons.CUBE : ShellIcons.GLOBE, sc, () -> this.open(r)));
         }
      });
   }
}
