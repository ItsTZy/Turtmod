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

   /** Buttons other mods put on the vanilla title screen (harvested once from a throwaway one). */
   private List<net.minecraft.class_339> modButtons;

   public HomeScreen() {
      super("TurtMod Home");
   }

   private static TurtModConfig cfg() {
      return TurtModClient.getConfig();
   }

   @Override
   protected void method_25426() {
      super.method_25426();
      if (this.modButtons == null) this.modButtons = new ArrayList<>(com.turtmod.ui.ForeignButtons.fromTitle(this.field_22789, this.field_22790));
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
      PlayData.Recent lastServer = null;
      for (PlayData.Recent r : this.recent) if (!r.isWorld()) { lastServer = r; break; }
      if (this.heroServer == null && lastServer != null) this.pingHero(lastServer);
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

   /** First launch: the setup wizard once, over Home. */
   private boolean wizardChecked;

   @Override
   protected boolean fullBleed() {
      return true;
   }

   /** Which kind the play card shows: false = Multiplayer (servers), true = Singleplayer (worlds). */
   private Boolean heroWorlds;
   private float screenH;

   private PlayData.Recent latest(boolean worlds) {
      for (PlayData.Recent r : this.recent) if (r.isWorld() == worlds) return r;
      return null;
   }

   private static String version() {
      return net.fabricmc.loader.api.FabricLoader.getInstance().getModContainer("turtmod")
         .map(m -> m.getMetadata().getVersion().getFriendlyString()).orElse("");
   }

   /**
    * Home: your world / panorama IS the page. Bottom-right the play card (Singleplayer / Multiplayer, the last one,
    * a big Play, recent icons); bottom-left You (profile, wardrobe) and What's new; a faint footer line.
    */
   @Override
   protected boolean petActive() {
      return true;
   }

   @Override
   protected void drawContent(class_332 ctx, int mx, int my, float x, float y, float w, float h) {
      if (devCrash) {
         devCrash = false;
         throw new IllegalStateException("dev: forced Home crash");
      }
      class_327 f = this.font();
      TurtModConfig c = cfg();
      this.screenH = h;
      if (!this.wizardChecked) {
         this.wizardChecked = true;
         if (c != null && !c.misc.setupDone && !net.fabricmc.loader.api.FabricLoader.getInstance().isDevelopmentEnvironment()) {   // dev tests open it with wizard:N
            class_310 mc = this.field_22787;
            mc.execute(() -> mc.method_1507(new com.turtmod.ui.menu.SetupWizardScreen(this)));
         }
      }
      com.turtmod.ui.kit.Tokens t = com.turtmod.ui.kit.Tokens.cur();
      // footer
      float fy = y + h - 14;
      String foot = "TurtMod " + version() + "  ·  Fabric " + net.minecraft.class_155.method_16673().comp_4025();
      Paint.uiText(ctx, f, foot, 12, fy, 0x99FFFFFF);   // over the world: always light
      String classic = "Classic menu";
      float cw = Paint.uiWidth(f, classic);
      boolean ch = this.hover(mx, my, w - 12 - cw - 4, fy - 3, cw + 8, 14);
      Paint.uiText(ctx, f, classic, w - 12 - cw, fy, ch ? 0xFFFFFFFF : 0x99FFFFFF);
      this.hits.add(new Hit("classic", w - 12 - cw - 4, fy - 3, cw + 8, 14, null));

      float bottom = fy - 8;
      boolean showMain = c == null || c.misc.menuShowContinue;
      boolean showYou = c == null || c.misc.menuShowIsland;
      // TurtPet: the centre of Home, big like a desktop companion. The cards stand in front of it like furniture,
      // and their tops are ledges it climbs onto (then it is drawn in front of them).
      com.turtmod.ui.pet.TurtPet pet = com.turtmod.ui.pet.TurtPet.INSTANCE;
      // Model about 55% of the page tall (Desktop Mate-sized). The cards are too small to sit on at this size (its legs
      // would cover Play), so on Home it lives in the open middle, walks behind the cards and peeks over them.
      pet.zone(showMain || showYou ? 12 + 228 : 12, showMain ? w - 12 - 228 : w - 12);
      boolean petOn = pet.update(mx, my, this.dt, bottom + 4, 12, w - 12, Math.max(80f, (h - TOP_H) * 0.55f * 52f / 62f));
      if (petOn) pet.drawBack(ctx);
      if (showMain) this.drawPlayCard(ctx, mx, my, w - 12 - 228, bottom, 228);
      float lx = 12, ly = bottom;
      if (showMain) ly = this.drawNews(ctx, mx, my, lx, ly, 228) - 6;
      if (showYou) {
         this.drawYou(ctx, mx, my, lx, ly, 228);
         ly -= 36 + 6;
      }
      if (this.modButtons != null && !this.modButtons.isEmpty()) this.drawModButtons(ctx, mx, my, lx, ly, 228, y + TOP_H + 8);
      if (petOn) pet.drawFront(ctx);
      if (c != null && !c.misc.homeIntroSeen) this.drawIntro(ctx, mx, my, w, y + TOP_H + 10);
      if (this.profilesOpen) this.drawProfiles(ctx, mx, my);
   }

   /** The play card, drawn upwards from {@code bottom}. */
   private void drawPlayCard(class_332 ctx, int mx, int my, float x, float bottom, float w) {
      class_327 f = this.font();
      com.turtmod.ui.kit.Tokens t = com.turtmod.ui.kit.Tokens.cur();
      boolean worlds = this.heroWorlds != null ? this.heroWorlds : !this.recent.isEmpty() && this.recent.get(0).isWorld();
      PlayData.Recent hero = this.latest(worlds);
      List<PlayData.Recent> more = new ArrayList<>();
      for (PlayData.Recent r : this.recent) if (r.isWorld() == worlds && r != hero && more.size() < 4) more.add(r);
      float pad = 8, h = pad + 18 + 8 + 40 + 8 + 28 + 8 + 20 + pad;
      float y = Math.round(bottom - h);
      com.turtmod.ui.kit.PixelBox.box(ctx, x, y, w, h, Paint.alpha(t.bg, 0.9f), t.line);
      // segmented: Singleplayer | Multiplayer
      float sx = x + pad, sw = (w - pad * 2) / 2f, cy = y + pad;
      com.turtmod.ui.kit.PixelBox.box(ctx, sx, cy, w - pad * 2, 18, t.well, t.line);
      String[] segs = {"Singleplayer", "Multiplayer"};
      for (int i = 0; i < 2; i++) {
         boolean on = (i == 0) == worlds;
         float bx = sx + i * sw;
         boolean hov = this.hover(mx, my, bx, cy, sw, 18);
         if (on) com.turtmod.ui.kit.PixelBox.shape(ctx, bx + 1, cy + 1, sw - 2, 16, 0, TurtMenuScreen.ACCENT);
         else if (hov) com.turtmod.ui.kit.PixelBox.shape(ctx, bx + 1, cy + 1, sw - 2, 16, 0, t.hover);
         float lw = Paint.uiWidth(f, segs[i]);
         Paint.uiText(ctx, f, segs[i], bx + (sw - lw) / 2f, cy + 5, on ? TurtMenuScreen.ACCENT_INK : hov ? TurtMenuScreen.TEXT : TurtMenuScreen.MUTED);
         this.hits.add(new Hit("seg", bx, cy, sw, 18, i == 0));
      }
      cy += 18 + 8;
      // the last world / server
      if (hero != null) {
         this.iconBg = t.bg;
         this.icon(ctx, hero, x + pad, cy + 4, 32);
         float tx = x + pad + 40;
         Paint.uiTextScaled(ctx, f, Paint.uiFit(f, this.nameFor(hero), (w - (tx - x) - pad) / 2f), tx, cy + 4, 2f, TurtMenuScreen.TEXT);
         String sub;
         int dot = TurtMenuScreen.FAINT;
         if (hero.isWorld()) {
            sub = "Played " + ago(hero.time);
         } else {
            sub = "Checking...";
            class_642 s = this.heroServer;
            if (s != null && s.field_3761.equalsIgnoreCase(hero.id)) {
               class_642.class_9083 st = s.method_55825();
               if (st == class_642.class_9083.field_47884 || st == class_642.class_9083.field_47883) {
                  sub = s.field_3758 + " ms" + (s.field_3753 != null ? "  ·  " + s.field_3753.getString() + " online" : "");
                  dot = 0xFF3DBA6E;
               } else if (st == class_642.class_9083.field_47882) {
                  sub = "Offline";
                  dot = TurtMenuScreen.DANGER;
               }
            }
         }
         com.turtmod.ui.kit.PixelBox.shape(ctx, tx, cy + 25, 4, 4, 0, dot);
         Paint.uiText(ctx, f, Paint.uiFit(f, sub, w - (tx - x) - pad - 8), tx + 7, cy + 24, TurtMenuScreen.MUTED);
      } else {
         Paint.uiText(ctx, f, worlds ? "No worlds played yet" : "No servers joined yet", x + pad, cy + 8, TurtMenuScreen.TEXT);
         Paint.uiText(ctx, f, "What you play shows up here.", x + pad, cy + 22, TurtMenuScreen.MUTED);
      }
      cy += 40 + 8;
      // big Play
      String go = hero == null ? (worlds ? "Open worlds" : "Open servers") : worlds ? "Play" : "Join";
      boolean ph = this.hover(mx, my, x + pad, cy, w - pad * 2, 28);
      com.turtmod.ui.kit.PixelBox.shape(ctx, x + pad, cy, w - pad * 2, 28, 0, ph ? Paint.mix(TurtMenuScreen.ACCENT, 0xFFFFFFFF, 0.08f) : TurtMenuScreen.ACCENT);
      float gw = Paint.uiWidth(f, go) * 2;
      Paint.uiTextScaled(ctx, f, go, x + (w - gw) / 2f, cy + 7, 2f, TurtMenuScreen.ACCENT_INK);
      this.hits.add(hero != null ? new Hit("open", x + pad, cy, w - pad * 2, 28, hero) : new Hit(worlds ? "go:worlds" : "go:play", x + pad, cy, w - pad * 2, 28, null));
      cy += 28 + 8;
      // recent icons + All ->
      if (!more.isEmpty()) Paint.uiText(ctx, f, "Recent", x + pad, cy + 6, TurtMenuScreen.FAINT);
      float ix = x + pad + Paint.uiWidth(f, "Recent") + 8;
      for (PlayData.Recent r : more) {
         boolean hov = this.hover(mx, my, ix, cy, 20, 20);
         com.turtmod.ui.kit.PixelBox.box(ctx, ix, cy, 20, 20, t.well, hov ? t.lineStrong : t.line);
         this.icon(ctx, r, ix + 2, cy + 2, 16);
         this.hits.add(new Hit("open", ix, cy, 20, 20, r));
         if (hov) this.tipText = this.nameFor(r);
         ix += 24;
      }
      String all = "All →";
      float aw = Paint.uiWidth(f, all) + 12;
      float ax = x + w - pad - aw;
      boolean ah = this.hover(mx, my, ax, cy, aw, 20);
      com.turtmod.ui.kit.PixelBox.box(ctx, ax, cy, aw, 20, ah ? t.hover : 0, t.line);
      Paint.uiText(ctx, f, all, ax + 6, cy + 6, ah ? TurtMenuScreen.TEXT : TurtMenuScreen.MUTED);
      this.hits.add(new Hit(worlds ? "go:worlds" : "go:play", ax, cy, aw, 20, null));
      if (this.tipText != null) {   // name of the hovered recent icon, above the card
         float tw = Paint.uiWidth(f, this.tipText) + 12;
         com.turtmod.ui.kit.PixelBox.box(ctx, x + w - tw, y - 19, tw, 15, Paint.alpha(t.bg, 0.97f), t.lineStrong);
         Paint.uiText(ctx, f, this.tipText, x + w - tw + 6, y - 15, TurtMenuScreen.TEXT);
         this.tipText = null;
      }
   }

   private String tipText;

   /** What's new card, drawn upwards from {@code bottom}; returns its top. */
   private float drawNews(class_332 ctx, int mx, int my, float x, float bottom, float w) {
      class_327 f = this.font();
      com.turtmod.ui.kit.Tokens t = com.turtmod.ui.kit.Tokens.cur();
      List<String> lines = com.turtmod.ui.menu.WhatsNewScreen.latestLines(3);
      float h = 22 + lines.size() * 11 + 6;
      float y = Math.round(bottom - h);
      boolean hov = this.hover(mx, my, x, y, w, h);
      com.turtmod.ui.kit.PixelBox.box(ctx, x, y, w, h, Paint.alpha(hov ? t.hoverOf(t.bg) : t.bg, 0.9f), hov ? t.lineStrong : t.line);
      String upd = com.turtmod.utils.UpdateChecker.newerVersion();
      Paint.uiText(ctx, f, upd != null ? "Update " + upd + " available" : "What's new", x + 8, y + 7, upd != null ? TurtMenuScreen.ACCENT : TurtMenuScreen.TEXT);
      if (upd != null || com.turtmod.ui.menu.WhatsNewScreen.hasUnseen()) com.turtmod.ui.kit.PixelBox.shape(ctx, x + w - 12, y + 8, 4, 4, 0, TurtMenuScreen.ACCENT);
      float ly = y + 21;
      for (String line : lines) {
         String l = line.startsWith("- ") ? "• " + line.substring(2) : line;
         Paint.uiText(ctx, f, Paint.uiFit(f, l, w - 16), x + 8, ly, TurtMenuScreen.MUTED);
         ly += 11;
      }
      this.hits.add(new Hit("news", x, y, w, h, null));
      return y;
   }

   /**
    * "From your mods": buttons other mods add to the title screen, in Home's style. Labelled ones are rows, icon-only
    * ones are square tiles drawn as themselves. Drawn upwards from {@code bottom}, never above {@code minTop}.
    */
   private void drawModButtons(class_332 ctx, int mx, int my, float x, float bottom, float w, float minTop) {
      class_327 f = this.font();
      com.turtmod.ui.kit.Tokens t = com.turtmod.ui.kit.Tokens.cur();
      List<net.minecraft.class_339> rows = new ArrayList<>(), tiles = new ArrayList<>();
      for (net.minecraft.class_339 b : this.modButtons) (com.turtmod.ui.ForeignButtons.iconOnly(b) ? tiles : rows).add(b);
      int perRow = Math.max(1, (int) ((w - 16) / 24));
      int tileRows = (tiles.size() + perRow - 1) / perRow;
      float h = 22 + rows.size() * 20 + tileRows * 24 + 4;
      int fitRows = rows.size();
      while (bottom - h < minTop && fitRows > 0) {   // short window: drop rows from the end rather than overlap
         fitRows--;
         h -= 20;
      }
      if (bottom - h < minTop) return;
      float y = Math.round(bottom - h);
      com.turtmod.ui.kit.PixelBox.box(ctx, x, y, w, h, Paint.alpha(t.bg, 0.9f), t.line);
      Paint.uiText(ctx, f, "From your mods", x + 8, y + 7, TurtMenuScreen.TEXT);
      float ry = y + 20;
      for (int i = 0; i < fitRows; i++) {
         net.minecraft.class_339 b = rows.get(i);
         boolean on = b.field_22763;
         boolean hov = on && this.hover(mx, my, x + 4, ry, w - 8, 18);
         if (hov) com.turtmod.ui.kit.PixelBox.shape(ctx, x + 4, ry, w - 8, 18, 0, t.hover);
         int col = !on ? TurtMenuScreen.FAINT : hov ? TurtMenuScreen.TEXT : TurtMenuScreen.MUTED;
         ShellIcons.draw(ctx, ShellIcons.PUZZLE, x + 10, ry + 3, 12, col);
         Paint.uiText(ctx, f, Paint.uiFit(f, com.turtmod.ui.ForeignButtons.label(b), w - 40), x + 28, ry + 5, col);
         if (on) this.hits.add(new Hit("foreign", x + 4, ry, w - 8, 18, b));
         ry += 20;
      }
      for (int i = 0; i < tiles.size(); i++) {
         net.minecraft.class_339 b = tiles.get(i);
         float bx = x + 8 + (i % perRow) * 24, by = ry + (i / perRow) * 24;
         com.turtmod.ui.ForeignButtons.place(b, bx, by, 20, 20);
         com.turtmod.ui.ForeignButtons.draw(ctx, b, mx, my, this.dt, this.modButtons);
         if (b.field_22763) this.hits.add(new Hit("foreign", bx, by, 20, 20, b));
      }
   }

   /** You: head, name, profile chooser, Wardrobe. Drawn upwards from {@code bottom}. */
   private void drawYou(class_332 ctx, int mx, int my, float x, float bottom, float w) {
      class_327 f = this.font();
      com.turtmod.ui.kit.Tokens t = com.turtmod.ui.kit.Tokens.cur();
      float h = 36, y = Math.round(bottom - h);
      com.turtmod.ui.kit.PixelBox.box(ctx, x, y, w, h, Paint.alpha(t.bg, 0.9f), t.line);
      try {
         net.minecraft.class_8685 skin = com.turtmod.cosmetics.SkinPreviewButton.currentSkin();
         if (skin != null) net.minecraft.class_7532.method_44445(ctx, skin.comp_1626().comp_3627(), Math.round(x + 8), Math.round(y + 8), 20, true, false, -1);
      } catch (RuntimeException ignored) {
      }
      Paint.uiText(ctx, f, Paint.uiFit(f, this.playerName(), w - 110), x + 34, y + 8, TurtMenuScreen.TEXT);
      ProfileManager.Profile act = ProfileManager.active();
      String prof = (act != null ? act.name : "Default profile") + " ▾";
      boolean ph = this.hover(mx, my, x + 32, y + 18, Paint.uiWidth(f, prof) + 6, 12);
      Paint.uiText(ctx, f, Paint.uiFit(f, prof, w - 110), x + 34, y + 20, ph ? TurtMenuScreen.TEXT : TurtMenuScreen.FAINT);
      this.hits.add(new Hit("profiles", x + 32, y + 18, Paint.uiWidth(f, prof) + 6, 12, null));
      String wl = "Wardrobe";
      float bw = Paint.uiWidth(f, wl) + 24, bx = x + w - 8 - bw, by = y + 10;
      boolean bh = this.hover(mx, my, bx, by, bw, 16);
      com.turtmod.ui.kit.PixelBox.box(ctx, bx, by, bw, 16, bh ? t.hoverOf(t.raised) : t.raised, t.lineStrong);
      ShellIcons.draw(ctx, ShellIcons.HANGER, bx + 4, by + 2, 12, TurtMenuScreen.MUTED);
      Paint.uiText(ctx, f, wl, bx + 18, by + 4, TurtMenuScreen.TEXT);
      this.hits.add(new Hit("go:wardrobe", bx, by, bw, 16, null));
   }

   // ── Tour after setup: 4 tips pointing at the real things, Skip / Next ──────────────────────────────
   private int tourStep;
   public static boolean devTour;
   public static int devTourStart = -1;
   private static final String[][] TOUR = {
      {"open", "Play", "Your last world or server is always here. One click and you're in."},
      {"rail:play", "Servers and worlds", "Cards with pings, folders and favourites. Worlds sits right next to it."},
      {"rail:mods", "Mods", "Every TurtMod module. Right Shift opens it in game, Ctrl K searches everything."},
      {"rail:wardrobe", "You", "Skins, capes and profiles. Your pet wears your skin too."}};

   @Override
   protected void drawOverlay(class_332 ctx, int mx, int my, float w, float h) {
      TurtModConfig c = cfg();
      boolean show = devTour || c != null && c.misc.setupDone && c.misc.homeIntroSeen && !c.misc.homeTourSeen;
      if (devTourStart >= 0) {
         this.tourStep = devTourStart;
         devTourStart = -1;
      }
      if (!show || this.tourStep >= TOUR.length) return;
      Hit a = null;
      for (Hit hh : this.hits) if (hh.kind().equals(TOUR[this.tourStep][0])) a = hh;   // last one: the account, not the Wardrobe tab
      if (a == null) {   // that thing is hidden (e.g. play card off): skip the tip
         this.tourStep++;
         return;
      }
      class_327 f = this.font();
      com.turtmod.ui.kit.Tokens t = com.turtmod.ui.kit.Tokens.cur();
      com.turtmod.ui.kit.PixelBox.box(ctx, a.x() - 2, a.y() - 2, a.w() + 4, a.h() + 4, 0, TurtMenuScreen.ACCENT);   // ring round the thing
      float cw = 200, chh = 70;
      List<net.minecraft.class_5481> lines = f.method_1728(Paint.ui(TOUR[this.tourStep][2]), (int) cw - 20);
      chh = 44 + lines.size() * 10;
      float cx = Math.max(8, Math.min(w - cw - 8, a.x() + a.w() / 2f - cw / 2f));
      float cy = a.y() + a.h() + 8;
      if (cy + chh > h - 8) cy = a.y() - chh - 8;   // no room below: above it
      com.turtmod.ui.kit.PixelBox.box(ctx, cx, cy, cw, chh, Paint.alpha(t.bg, 0.98f), t.lineStrong);
      Paint.uiText(ctx, f, TOUR[this.tourStep][1], cx + 10, cy + 8, TurtMenuScreen.TEXT);
      String n = "Tour " + (this.tourStep + 1) + " of " + TOUR.length;
      Paint.uiText(ctx, f, n, cx + cw - 10 - Paint.uiWidth(f, n), cy + 8, TurtMenuScreen.FAINT);
      for (int i = 0; i < lines.size(); i++) ctx.method_51430(f, lines.get(i), Math.round(cx + 10), Math.round(cy + 22 + i * 10), TurtMenuScreen.MUTED, false);
      float by = cy + chh - 20;
      String nx = this.tourStep == TOUR.length - 1 ? "Done" : "Next";
      float nw = Paint.uiWidth(f, nx) + 16, nxX = cx + cw - 10 - nw;
      boolean nh = this.hover(mx, my, nxX, by, nw, 14);
      com.turtmod.ui.kit.PixelBox.shape(ctx, nxX, by, nw, 14, 0, nh ? Paint.mix(TurtMenuScreen.ACCENT, 0xFFFFFFFF, 0.08f) : TurtMenuScreen.ACCENT);
      Paint.uiText(ctx, f, nx, nxX + 8, by + 3, TurtMenuScreen.ACCENT_INK);
      this.hits.add(new Hit("tour:next", nxX, by, nw, 14, null));
      float sw2 = Paint.uiWidth(f, "Skip");
      boolean sh2 = this.hover(mx, my, cx + 6, by, sw2 + 8, 14);
      Paint.uiText(ctx, f, "Skip", cx + 10, by + 3, sh2 ? TurtMenuScreen.TEXT : TurtMenuScreen.FAINT);
      this.hits.add(new Hit("tour:skip", cx + 6, by, sw2 + 8, 14, null));
   }

   private void tourEnd() {
      this.tourStep = TOUR.length;
      devTour = false;
      TurtModConfig c = cfg();
      if (c != null) {
         c.misc.homeTourSeen = true;
         com.turtmod.config.ConfigManager.save(c);
      }
   }

   /** First visit: say what this is and offer the vanilla menu right away (top-right, under the bar). */
   private void drawIntro(class_332 ctx, int mx, int my, float w, float y) {
      class_327 f = this.font();
      com.turtmod.ui.kit.Tokens t = com.turtmod.ui.kit.Tokens.cur();
      float cw = 240, ch = 66, cx = w - 12 - cw, cy = y;
      com.turtmod.ui.kit.PixelBox.box(ctx, cx, cy, cw, ch, Paint.alpha(t.bg, 0.95f), t.lineStrong);
      Paint.uiText(ctx, f, "Prefer the vanilla menu?", cx + 10, cy + 9, TurtMenuScreen.TEXT);
      Paint.uiText(ctx, f, Paint.uiFit(f, "Switch any time in TurtMod › Menus.", cw - 20), cx + 10, cy + 22, TurtMenuScreen.MUTED);
      float bw = (cw - 26) / 2f, by = cy + ch - 24;
      boolean k = this.hover(mx, my, cx + 10, by, bw, 16), v = this.hover(mx, my, cx + 16 + bw, by, bw, 16);
      com.turtmod.ui.kit.PixelBox.shape(ctx, cx + 10, by, bw, 16, 0, k ? Paint.mix(TurtMenuScreen.ACCENT, 0xFFFFFFFF, 0.08f) : TurtMenuScreen.ACCENT);
      Paint.uiText(ctx, f, "Keep TurtMod", cx + 10 + (bw - Paint.uiWidth(f, "Keep TurtMod")) / 2f, by + 4, TurtMenuScreen.ACCENT_INK);
      com.turtmod.ui.kit.PixelBox.box(ctx, cx + 16 + bw, by, bw, 16, v ? t.hoverOf(t.raised) : t.raised, t.lineStrong);
      Paint.uiText(ctx, f, "Use vanilla", cx + 16 + bw + (bw - Paint.uiWidth(f, "Use vanilla")) / 2f, by + 4, TurtMenuScreen.TEXT);
      this.hits.add(new Hit("intro:keep", cx + 10, by, bw, 16, null));
      this.hits.add(new Hit("intro:vanilla", cx + 16 + bw, by, bw, 16, null));
   }

   private void drawProfiles(class_332 ctx, int mx, int my) {
      class_327 f = this.font();
      com.turtmod.ui.kit.Tokens t = com.turtmod.ui.kit.Tokens.cur();
      List<ProfileManager.Profile> list = ProfileManager.list();
      Hit anchor = null;
      for (Hit hh : this.hits) if (hh.kind().equals("profiles")) anchor = hh;
      if (anchor == null) return;
      float pw = 150, ph = Math.max(1, list.size()) * 16 + 24, px = anchor.x(), py = anchor.y() + anchor.h() + 3;
      if (py + ph > this.screenH - 4) py = anchor.y() - ph - 3;
      com.turtmod.ui.kit.PixelBox.box(ctx, px, py, pw, ph, Paint.alpha(t.bg, 0.98f), t.lineStrong);
      ProfileManager.Profile act = ProfileManager.active();
      float iy = py + 3;
      for (ProfileManager.Profile p : list) {
         boolean on = act != null && act.id.equals(p.id);
         boolean h = this.hover(mx, my, px + 3, iy, pw - 6, 16);
         if (h) com.turtmod.ui.kit.PixelBox.shape(ctx, px + 3, iy, pw - 6, 16, 0, TurtMenuScreen.ACCENT);
         Paint.uiText(ctx, f, Paint.uiFit(f, p.name, pw - 34), px + 10, iy + 4, h ? TurtMenuScreen.ACCENT_INK : on ? TurtMenuScreen.ACCENT : TurtMenuScreen.TEXT);
         if (on) ShellIcons.draw(ctx, ShellIcons.CHECK, px + pw - 20, iy + 2, 12, h ? TurtMenuScreen.ACCENT_INK : TurtMenuScreen.ACCENT);
         this.hits.add(new Hit("profile", px + 3, iy, pw - 6, 16, p));
         iy += 16;
      }
      Paint.rect(ctx, px + 6, iy + 2, pw - 12, 1, t.line);
      boolean mh = this.hover(mx, my, px + 3, iy + 4, pw - 6, 16);
      Paint.uiText(ctx, f, "Manage profiles...", px + 10, iy + 8, mh ? TurtMenuScreen.TEXT : TurtMenuScreen.MUTED);
      this.hits.add(new Hit("profilesManage", px + 3, iy + 4, pw - 6, 16, null));
   }

   // ------------------------------------------------------------------ input

   @Override
   protected boolean onHit(Hit h, int button, double mx, double my) {
      class_310 mc = this.field_22787;
      TurtModConfig c = cfg();
      boolean wasProfiles = this.profilesOpen;
      this.profilesOpen = false;
      switch (h.kind()) {
         case "tour:next" -> {
            if (++this.tourStep >= TOUR.length) this.tourEnd();
         }
         case "tour:skip" -> this.tourEnd();
         case "classic" -> {
            classicSession = true;
            ShellToasts.push("Vanilla menu until restart", 0);
            mc.method_1507(new net.minecraft.class_442());
         }
         case "open" -> this.open((PlayData.Recent) h.p());
         case "seg" -> {
            this.heroWorlds = (Boolean) h.p();
            PlayData.Recent hs = this.latest(false);
            if (!this.heroWorlds && hs != null && (this.heroServer == null || !this.heroServer.field_3761.equalsIgnoreCase(hs.id))) this.pingHero(hs);
         }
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
         case "foreign" -> {   // does exactly what the mod's own button does
            if (button != 0) return true;
            net.minecraft.class_339 b = (net.minecraft.class_339) h.p();
            com.turtmod.ui.ForeignButtons.press(b, new net.minecraft.class_11909(mx, my, new net.minecraft.class_11910(0, 0)), false);
         }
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
