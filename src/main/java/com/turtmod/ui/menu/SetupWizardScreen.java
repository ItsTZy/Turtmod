package com.turtmod.ui.menu;

import com.turtmod.TurtModClient;
import com.turtmod.config.ConfigManager;
import com.turtmod.config.TurtModConfig;
import com.turtmod.ui.kit.PixelBox;
import com.turtmod.ui.kit.Tokens;
import com.turtmod.ui.shell.ShellIcons;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.class_11908;
import net.minecraft.class_11909;
import net.minecraft.class_2561;
import net.minecraft.class_327;
import net.minecraft.class_332;
import net.minecraft.class_437;

/**
 * First-launch setup: look (theme + accent), which screens TurtMod replaces, a few modules with live previews,
 * your keys, done. One centred panel; footer Back / Skip setup / step squares / Next. Shown once
 * (misc.setupDone), and again from Ctrl+K "Run setup again". Everything it changes is a normal setting.
 */
public class SetupWizardScreen extends com.turtmod.ui.kit.ScaledScreen {
   private final class_437 parent;
   private int step;
   private float time, open;
   private long lastNs = System.nanoTime();
   private final List<float[]> hitRects = new ArrayList<>();
   private final List<Object[]> hitWhat = new ArrayList<>();

   private static final int[] ACCENTS = {0x36C46A, 0x3DB7C4, 0x4F8CFF, 0x9B6BFF, 0xFF6FAE, 0xFF6B5A, 0xFFB547, 0xE6EAE8};
   private static final String[][] MODULE_PAGES = {{"Fullbright", "Low Fire"}, {"Zoom", "Freelook"}, {"Block Outline", "Hurt Cam"}, {"Keystrokes", "Armor HUD"}};
   /** {label, what it is, config flag name}. */
   private static final String[][] SCREENS = {
      {"Main menu", "Your world behind a play card, instead of the title screen", "turtTitleScreen"},
      {"Settings", "The game's options in the TurtMod layout", "turtOptionsScreen"},
      {"Pause menu", "A side panel; your game stays visible", "turtPauseScreen"},
      {"Servers", "Cards, folders, pings and favourites", "turtServerScreen"},
      {"Worlds", "Cards with pictures, modes and favourites", "worldCards"},
      {"Joining a server", "The place's picture and real progress", "turtJoinScreen"},
      {"Loading screen", "Dark, with an accent bar and a tip", "turtLoadingScreen"},
      {"Resource packs", "Search, pictures and one-click order", "turtPackScreen"}};

   /** Steps: 0 look, 1 screens, 2..5 module pages, 6 keys, 7 done. */
   private static final int STEPS = 2 + MODULE_PAGES.length + 2;

   public SetupWizardScreen(class_437 parent) {
      super(class_2561.method_43470("TurtMod setup"));
      this.parent = parent;
   }

   private static TurtModConfig cfg() {
      return TurtModClient.getConfig();
   }

   /** From the real-game profiles: modules that only change a value cost nothing; ones that draw each frame cost a hair. */
   // Your real menu FPS: after 2 s to settle, averaged over 2 s, only while the window has focus. Shown, never acted on.
   private int measuredFps;
   private long fpsOpenAt, fpsFrom;
   private int fpsFrames;

   private void sampleFps() {
      if (this.measuredFps > 0) return;
      long now = System.currentTimeMillis();
      if (this.fpsOpenAt == 0) this.fpsOpenAt = now;
      if (!this.field_22787.method_1569() || now - this.fpsOpenAt < 2000L) {   // not focused / settling: restart
         this.fpsFrom = 0;
         return;
      }
      if (this.fpsFrom == 0) {
         this.fpsFrom = now;
         this.fpsFrames = 0;
         return;
      }
      this.fpsFrames++;
      if (now - this.fpsFrom >= 2000L) this.measuredFps = Math.round(this.fpsFrames * 1000f / (now - this.fpsFrom));
   }

   private static String fpsCost(com.turtmod.config.TurtModConfigScreenFactory.ModuleKind k) {
      return switch (k) {
         case FULLBRIGHT, LOW_FIRE, ZOOM, FREELOOK, CAMERA_SETTINGS -> "No FPS cost";
         default -> "Tiny FPS cost";
      };
   }

   private MenuModules.Module module(String title) {
      for (MenuModules.Module m : MenuModules.all()) if (m.title().equalsIgnoreCase(title) || m.name().equalsIgnoreCase(title)) return m;
      return null;
   }

   private void hit(float x, float y, float w, float h, Object... what) {
      this.hitRects.add(new float[]{x, y, w, h});
      this.hitWhat.add(what);
   }

   private static boolean in(int mx, int my, float x, float y, float w, float h) {
      return mx >= x && mx < x + w && my >= y && my < y + h;
   }

   @Override
   protected void renderScaled(class_332 ctx, int mx, int my, float delta) {
      this.sampleFps();
      ShellThemeRefresh.run();
      long now = System.nanoTime();
      float dt = Math.min((now - this.lastNs) / 1e9f, 0.1f);
      this.lastNs = now;
      this.time += dt;
      this.open = Paint.approach(this.open, 1f, dt, 12f);
      this.hitRects.clear();
      this.hitWhat.clear();
      class_327 f = this.field_22793;
      Tokens t = Tokens.cur();
      int sw = this.field_22789, sh = this.field_22790;
      float pw = Math.min(sw - 24, 620), ph = Math.min(sh - 24, this.step <= 5 ? 360 : 300);
      float px = Math.round((sw - pw) / 2f), py = Math.round((sh - ph) / 2f + com.turtmod.ui.Motion.slide((1f - this.open) * 6f));
      // TurtPet guides the wizard: it lives left of the panel (or peeks out from behind it on narrow screens)
      com.turtmod.ui.pet.TurtPet pet = com.turtmod.ui.pet.TurtPet.INSTANCE;
      // stays in the space left of the panel (sized to fit it) and is drawn on top, so it is never hidden
      float room = Math.max(40f, px - 10);
      float petTall = Math.max(50f, Math.min(Math.min(sh * 0.42f, 170f), room * 1.7f)) * 52f / 62f;
      pet.zone(6, Math.max(6 + 40, px - 4));
      pet.bubbleBounds(4, sw - 4);
      boolean petOn = pet.update(mx, my, dt, sh - 8, 6, Math.max(46, px - 4), petTall);
      if (petOn) {
         if (this.guidedStep != this.step) {
            this.guidedStep = this.step;
            this.guide(pet);
         }
      }
      PixelBox.box(ctx, px, py, pw, ph, Paint.alpha(t.bg, 0.96f), t.line);

      // heading: small line + 2x title
      String[] head = this.heading();
      float hw = Paint.uiWidth(f, head[0]);
      Paint.uiText(ctx, f, head[0], px + (pw - hw) / 2f, py + 16, TurtMenuScreen.MUTED);
      float tw = Kit2.headingW(f, head[1]) * 2;
      com.turtmod.ui.kit.Kit.drawHeading(ctx, f, head[1], px + (pw - tw) / 2f, py + 30, 2, TurtMenuScreen.TEXT);

      float cx = px + 24, cy = py + 62, cw = pw - 48, chh = ph - 62 - 44;
      switch (this.step) {
         case 0 -> this.drawLook(ctx, mx, my, cx, cy, cw, chh);
         case 1 -> this.drawScreens(ctx, mx, my, cx, cy, cw, chh);
         case 6 -> this.drawKeys(ctx, mx, my, cx, cy, cw, chh);
         case 7 -> this.drawDone(ctx, mx, my, cx, cy, cw, chh);
         default -> this.drawModules(ctx, mx, my, MODULE_PAGES[this.step - 2], cx, cy, cw, chh);
      }
      this.drawFooter(ctx, mx, my, px, py + ph - 34, pw);
      super.renderScaled(ctx, mx, my, delta);
      if (petOn) {
         pet.drawBack(ctx);
         pet.drawFront(ctx);
      }
   }

   private int guidedStep = -1;

   /** What TurtPet says and does on each step. */
   private void guide(com.turtmod.ui.pet.TurtPet pet) {
      switch (this.step) {
         case 0 -> {
            pet.react("welcome");
            pet.talk("Hi! I'm your TurtPet. Let's pick how TurtMod looks.", 5f);
         }
         case 1 -> {
            pet.react("pointRight");
            pet.talk("These are the screens TurtMod can restyle. Turn off any you don't want.", 5f);
         }
         case 6 -> {
            pet.react("pointRight");
            pet.talk("Right Shift opens the menu any time. Change any key here.", 5f);
         }
         case 7 -> {
            pet.react("done");
            pet.talk("All set! Have fun out there.", 5f);
         }
         default -> {
            pet.react("pointRight");
            pet.talk(this.step == 2 ? "A few modules to start with. Flip the ones you like." : "More modules. You can change all of these later.", 4f);
         }
      }
   }

   private String[] heading() {
      return switch (this.step) {
         case 0 -> new String[]{"Welcome to TurtMod. Let's set up the", "Look"};
         case 1 -> new String[]{"Continuing with", "Screens"};
         case 6 -> new String[]{"Almost done:", "Your keys"};
         case 7 -> new String[]{"That's it.", "You're set"};
         default -> new String[]{"Continuing with", "Modules"};
      };
   }

   // ------------------------------------------------------------------ steps

   private void drawLook(class_332 ctx, int mx, int my, float x, float y, float w, float h) {
      class_327 f = this.field_22793;
      Tokens t = Tokens.cur();
      TurtModConfig c = cfg();
      float bw = Math.min(380, w);
      float bx = x + (w - bw) / 2f;
      // Style: Pixel (blocky, like the game's own menus) or Smooth (rounded, soft font) -- shown, not described
      Paint.uiText(ctx, f, "Style", bx, y + 4, TurtMenuScreen.TEXT);
      String[][] styles = {{"Pixel", "Blocky, like the game's own menus"}, {"Smooth", "Rounded corners, soft font"}};
      float scW = (bw - 8) / 2f, scH = 50;
      for (int i = 0; i < 2; i++) {
         float sx = bx + i * (scW + 8), sy = y + 18;
         boolean on = c != null && c.misc.uiStyle == i;
         boolean hov = in(mx, my, sx, sy, scW, scH);
         PixelBox.box(ctx, sx, sy, scW, scH, hov ? t.hoverOf(t.card) : t.card, on ? TurtMenuScreen.ACCENT : hov ? t.lineStrong : t.line);
         // the sample: a mini button + "Aa" drawn in that style
         float bx2 = sx + 8, by2 = sy + 8;
         if (i == 0) PixelBox.rounded(ctx, bx2, by2, 34, 16, 0f, TurtMenuScreen.ACCENT, 0);
         else PixelBox.rounded(ctx, bx2, by2, 34, 16, 4f, TurtMenuScreen.ACCENT, 0);
         net.minecraft.class_5250 aa = Paint.sample(i == 0, 0, "Aa");
         ctx.method_51439(f, aa, Math.round(bx2 + (34 - f.method_27525(aa)) / 2f), Math.round(by2 + 4), TurtMenuScreen.ACCENT_INK, false);
         net.minecraft.class_5250 nm = Paint.sample(i == 0, 0, styles[i][0]);
         ctx.method_51439(f, nm, Math.round(sx + 50), Math.round(sy + 9), TurtMenuScreen.TEXT, false);
         net.minecraft.class_5250 sb = Paint.sample(i == 0, 0, Paint.uiFit(f, styles[i][1], scW - 58));
         ctx.method_51439(f, sb, Math.round(sx + 50), Math.round(sy + 22), TurtMenuScreen.FAINT, false);
         this.hit(sx, sy, scW, scH, "style", i);
      }
      y += scH + 26;
      Paint.uiText(ctx, f, "Theme", bx, y + 4, TurtMenuScreen.TEXT);
      String[] names = {"Dark", "Light", "Glass"};
      String[] subs = {"Calm and dark", "Bright and clean", "Your game shows through"};
      float cardW = (bw - 16) / 3f, cardH = 74;
      for (int i = 0; i < 3; i++) {
         float cx = bx + i * (cardW + 8), cy = y + 18;
         boolean on = c != null && c.misc.uiTheme == i;
         boolean hov = in(mx, my, cx, cy, cardW, cardH);
         PixelBox.box(ctx, cx, cy, cardW, cardH, hov ? t.hoverOf(t.card) : t.card, on ? TurtMenuScreen.ACCENT : hov ? t.lineStrong : t.line);
         // a tiny drawing of that theme: sidebar + three tiles
         Tokens th = Tokens.of(i, 0xFF000000 | (c == null ? 0x36C46A : c.misc.shellAccent));
         float mx0 = cx + 6, my0 = cy + 6, mw = cardW - 12, mh = 34;
         PixelBox.box(ctx, mx0, my0, mw, mh, i == 2 ? 0xFF3C5A44 : th.bg, th.line);
         if (i == 2) PixelBox.shape(ctx, mx0 + 1, my0 + 1, mw - 2, mh - 2, 0, th.bg);
         PixelBox.shape(ctx, mx0 + 1, my0 + 1, mw * 0.28f, mh - 2, 0, th.chrome);
         PixelBox.shape(ctx, mx0 + 4, my0 + 5, mw * 0.28f - 6, 4, 0, th.accent);
         for (int k = 0; k < 3; k++) {
            float tx = mx0 + mw * 0.32f + k * (mw * 0.22f), ty = my0 + 6;
            PixelBox.box(ctx, tx, ty, mw * 0.19f, mh - 12, th.card, th.line);
            PixelBox.shape(ctx, tx + 1, ty + mh - 18, mw * 0.19f - 2, 5, 0, k == 1 ? th.hover : th.accent);
         }
         Paint.uiText(ctx, f, names[i], cx + 6, cy + 46, TurtMenuScreen.TEXT);
         Paint.uiText(ctx, f, Paint.uiFit(f, subs[i], cardW - 12), cx + 6, cy + 58, TurtMenuScreen.FAINT);
         this.hit(cx, cy, cardW, cardH, "theme", i);
      }
      float ay = y + 18 + cardH + 18;
      Paint.uiText(ctx, f, "Accent colour", bx, ay, TurtMenuScreen.TEXT);
      Paint.uiText(ctx, f, "Used for on, selected and the main button. Nothing else.", bx, ay + 12, TurtMenuScreen.FAINT);
      float sx = bx, sy = ay + 28;
      int cur = c == null ? 0x36C46A : c.misc.shellAccent & 0xFFFFFF;
      for (int col : ACCENTS) {
         boolean on = cur == col;
         boolean hov = in(mx, my, sx, sy, 22, 22);
         PixelBox.box(ctx, sx, sy, 22, 22, 0xFF000000 | col, on ? TurtMenuScreen.TEXT : hov ? t.lineStrong : 0x00000000);
         if (on) ShellIcons.draw(ctx, ShellIcons.CHECK, sx + 5, sy + 5, 12, Paint.mix(0xFF000000 | col, 0xFF000000, 0.8f));
         this.hit(sx, sy, 22, 22, "accent", col);
         sx += 28;
      }
   }

   private void drawScreens(class_332 ctx, int mx, int my, float x, float y, float w, float h) {
      class_327 f = this.field_22793;
      Tokens t = Tokens.cur();
      Paint.uiText(ctx, f, "TurtMod can replace these screens. Pick per screen; change it later in TurtMod › Menus.", x, y, TurtMenuScreen.MUTED);
      float by = y + 14;
      float rx = x + w;
      for (String[] b : new String[][]{{"Use none", "none"}, {"Use all", "all"}}) {
         float bw = Paint.uiWidth(f, b[0]) + 14;
         rx -= bw;
         boolean hov = in(mx, my, rx, by, bw, 16);
         PixelBox.box(ctx, rx, by, bw, 16, hov ? t.hoverOf(t.raised) : t.raised, t.lineStrong);
         Paint.uiText(ctx, f, b[0], rx + 7, by + 4, TurtMenuScreen.TEXT);
         this.hit(rx, by, bw, 16, "screensAll", b[1].equals("all"));
         rx -= 4;
      }
      float ry = by + 22;
      for (String[] s : SCREENS) {
         boolean on = flag(s[2]);
         PixelBox.box(ctx, x, ry, w, 26, t.card, t.line);
         Paint.uiText(ctx, f, s[0], x + 8, ry + 9, TurtMenuScreen.TEXT);
         Paint.uiText(ctx, f, Paint.uiFit(f, s[1], w - 250), x + 120, ry + 9, TurtMenuScreen.FAINT);
         float segW = 64, sx = x + w - 6 - segW * 2;
         for (int i = 0; i < 2; i++) {
            boolean sel = (i == 0) == on;
            float bx = sx + i * segW;
            boolean hov = in(mx, my, bx, ry + 5, segW, 16);
            if (sel) PixelBox.shape(ctx, bx, ry + 5, segW, 16, 0, TurtMenuScreen.ACCENT);
            else PixelBox.box(ctx, bx, ry + 5, segW, 16, hov ? t.hover : 0, t.line);
            String lab = i == 0 ? "TurtMod" : "Vanilla";
            Paint.uiText(ctx, f, lab, bx + (segW - Paint.uiWidth(f, lab)) / 2f, ry + 9, sel ? TurtMenuScreen.ACCENT_INK : TurtMenuScreen.MUTED);
            this.hit(bx, ry + 5, segW, 16, "screen", s[2], i == 0);
         }
         ry += 30;
      }
   }

   private void drawModules(class_332 ctx, int mx, int my, String[] titles, float x, float y, float w, float h) {
      class_327 f = this.field_22793;
      Tokens t = Tokens.cur();
      List<MenuModules.Module> mods = new ArrayList<>();
      for (String s : titles) {
         MenuModules.Module m = this.module(s);
         if (m != null) mods.add(m);
      }
      if (mods.isEmpty()) return;
      float gap = 12, cardW = (w - gap * (mods.size() - 1)) / mods.size(), cardH = h - 4;
      if (mods.size() == 1) {
         cardW = Math.min(w, 280);
         x += (w - cardW) / 2f;
      }
      for (MenuModules.Module m : mods) {
         PixelBox.box(ctx, x, y, cardW, cardH, t.card, t.line);
         net.minecraft.class_1799 icon = com.turtmod.ui.TurtModuleIcons.forModule(m.name());
         if (icon != null) com.turtmod.ui.kit.ItemIcon.draw(ctx, icon, x + 8, y + 6, 16);
         Paint.uiText(ctx, f, Paint.uiFit(f, m.title(), cardW - 40), x + 30, y + 10, TurtMenuScreen.TEXT);
         float pvX = x + 8, pvY = y + 28, pvW = cardW - 16, pvH = Math.min(cardH - 100, pvW * 0.5f);
         PixelBox.box(ctx, pvX, pvY, pvW, pvH, t.well, t.line);
         if (MenuPreviews.has(m.kind())) MenuPreviews.render(ctx, this.field_22787, cfg(), m, pvX + 1, pvY + 1, pvW - 2, pvH - 2, this.time, mx, my);
         String cost = fpsCost(m.kind());   // FPS tag, top-right of the preview
         if (this.measuredFps > 0) cost += "  ·  " + this.measuredFps + " FPS now";   // your real number, measured here
         int cw = Paint.uiWidth(f, cost) + 8;
         PixelBox.box(ctx, pvX + pvW - cw - 4, pvY + 4, cw, 11, 0xD0101412, cost.startsWith("No") ? TurtMenuScreen.ACCENT : t.line);
         Paint.uiText(ctx, f, cost, pvX + pvW - cw, pvY + 6, cost.startsWith("No") ? TurtMenuScreen.ACCENT : TurtMenuScreen.TEXT);
         float ty = pvY + pvH + 8;
         List<net.minecraft.class_5481> lines = f.method_1728(Paint.ui(m.about()), (int) (cardW - 16));
         for (int i = 0; i < Math.min(3, lines.size()); i++) {
            ctx.method_51430(f, lines.get(i), Math.round(x + 8), Math.round(ty + i * 11), TurtMenuScreen.MUTED, false);
         }
         if (m.hasSwitch()) {   // On / Off at the bottom
            float segW = (cardW - 16 - 60) / 2f, sy = y + cardH - 26, sx = x + 68;
            Paint.uiText(ctx, f, "Module", x + 8, sy + 4, TurtMenuScreen.FAINT);
            for (int i = 0; i < 2; i++) {
               boolean sel = (i == 0) == m.isOn();
               float bx = sx + i * (segW + 4);
               boolean hov = in(mx, my, bx, sy, segW, 16);
               if (sel) PixelBox.shape(ctx, bx, sy, segW, 16, 0, TurtMenuScreen.ACCENT);
               else PixelBox.box(ctx, bx, sy, segW, 16, hov ? t.hover : t.raised, t.line);
               String lab = i == 0 ? "On" : "Off";
               Paint.uiText(ctx, f, lab, bx + (segW - Paint.uiWidth(f, lab)) / 2f, sy + 4, sel ? TurtMenuScreen.ACCENT_INK : TurtMenuScreen.MUTED);
               this.hit(bx, sy, segW, 16, "module", m, i == 0);
            }
         }
         x += cardW + gap;
      }
   }

   private void drawKeys(class_332 ctx, int mx, int my, float x, float y, float w, float h) {
      class_327 f = this.field_22793;
      Tokens t = Tokens.cur();
      String[][] keys = {{"Right Shift", "Opens this menu: every module and setting"}, {"\\", "Quick search over the whole game"},
         {"Ctrl K", "Inside any TurtMod menu: search everything"}, {"Edit HUD", "Move and resize everything on screen (menu sidebar)"}};
      float ry = y + Math.max(4, (h - keys.length * 32 - 18) / 2f);
      for (String[] k : keys) {
         float kw = Math.max(40, Paint.uiWidth(f, k[0]) + 16);
         PixelBox.box(ctx, x + 40, ry, kw, 22, t.raised, t.lineStrong);
         PixelBox.shape(ctx, x + 41, ry + 20, kw - 2, 1, 0, t.line);
         Paint.uiText(ctx, f, k[0], x + 40 + (kw - Paint.uiWidth(f, k[0])) / 2f, ry + 7, TurtMenuScreen.TEXT);
         Paint.uiText(ctx, f, k[1], x + 40 + 110, ry + 7, TurtMenuScreen.MUTED);
         ry += 32;
      }
      Paint.uiText(ctx, f, "Change any key later in Keybinds (a conflict shows in red).", x + 40, ry + 6, TurtMenuScreen.FAINT);
   }

   private void drawDone(class_332 ctx, int mx, int my, float x, float y, float w, float h) {
      class_327 f = this.field_22793;
      Tokens t = Tokens.cur();
      float sz = 40;
      y += Math.max(0, (h - 118) / 2f);
      PixelBox.scute(ctx, x + (w - sz) / 2f, y + 16, (int) sz, Paint.mix(t.well, TurtMenuScreen.ACCENT, 0.35f));
      String l1 = "Everything you picked is saved. Right Shift opens the menu any time.";
      Paint.uiText(ctx, f, l1, x + (w - Paint.uiWidth(f, l1)) / 2f, y + 72, TurtMenuScreen.MUTED);
      float bw = 150, bx = x + w / 2f - bw - 4, by = y + 96;
      boolean h1 = in(mx, my, bx, by, bw, 22), h2 = in(mx, my, bx + bw + 8, by, bw, 22);
      PixelBox.box(ctx, bx, by, bw, 22, h1 ? t.hoverOf(t.raised) : t.raised, t.lineStrong);
      Paint.uiText(ctx, f, "Open the menu", bx + (bw - Paint.uiWidth(f, "Open the menu")) / 2f, by + 7, TurtMenuScreen.TEXT);
      PixelBox.shape(ctx, bx + bw + 8, by, bw, 22, 0, h2 ? Paint.mix(TurtMenuScreen.ACCENT, 0xFFFFFFFF, 0.08f) : TurtMenuScreen.ACCENT);
      Paint.uiText(ctx, f, "Start playing", bx + bw + 8 + (bw - Paint.uiWidth(f, "Start playing")) / 2f, by + 7, TurtMenuScreen.ACCENT_INK);
      this.hit(bx, by, bw, 22, "openMenu");
      this.hit(bx + bw + 8, by, bw, 22, "finish");
   }

   private void drawFooter(class_332 ctx, int mx, int my, float x, float y, float w) {
      class_327 f = this.field_22793;
      Tokens t = Tokens.cur();
      float lx = x + 16;
      if (this.step > 0) {
         float bw = Paint.uiWidth(f, "Back") + 24;
         boolean hov = in(mx, my, lx, y, bw, 18);
         PixelBox.box(ctx, lx, y, bw, 18, hov ? t.hover : 0, t.lineStrong);
         ShellIcons.draw(ctx, ShellIcons.CHEV_LEFT, lx + 3, y + 3, 12, TurtMenuScreen.MUTED);
         Paint.uiText(ctx, f, "Back", lx + 17, y + 5, TurtMenuScreen.TEXT);
         this.hit(lx, y, bw, 18, "back");
         lx += bw + 10;
      }
      if (this.step < STEPS - 1) {
         String sk = "Skip setup";
         boolean hov = in(mx, my, lx - 2, y, Paint.uiWidth(f, sk) + 4, 18);
         Paint.uiText(ctx, f, sk, lx, y + 5, hov ? TurtMenuScreen.TEXT : TurtMenuScreen.FAINT);
         this.hit(lx - 2, y, Paint.uiWidth(f, sk) + 4, 18, "finish");
      }
      // step squares
      float dw = STEPS * 8 - 3, dx = x + (w - dw) / 2f;
      for (int i = 0; i < STEPS; i++) {
         if (i == this.step) PixelBox.shape(ctx, dx + i * 8, y + 6, 6, 6, 0, TurtMenuScreen.ACCENT);
         else PixelBox.box(ctx, dx + i * 8, y + 6, 6, 6, i < this.step ? t.lineStrong : 0, t.lineStrong);
      }
      if (this.step < STEPS - 1) {
         String nx = "Next";
         float bw = Paint.uiWidth(f, nx) + 26, bx = x + w - 16 - bw;
         boolean hov = in(mx, my, bx, y, bw, 18);
         PixelBox.shape(ctx, bx, y, bw, 18, 0, hov ? Paint.mix(TurtMenuScreen.ACCENT, 0xFFFFFFFF, 0.08f) : TurtMenuScreen.ACCENT);
         Paint.uiText(ctx, f, nx, bx + 8, y + 5, TurtMenuScreen.ACCENT_INK);
         ShellIcons.draw(ctx, ShellIcons.CHEV_RIGHT, bx + bw - 15, y + 3, 12, TurtMenuScreen.ACCENT_INK);
         this.hit(bx, y, bw, 18, "next");
      }
   }

   // ------------------------------------------------------------------ settings

   private static boolean flag(String name) {
      TurtModConfig c = cfg();
      if (c == null) return true;
      try {
         return c.misc.getClass().getField(name).getBoolean(c.misc);
      } catch (ReflectiveOperationException e) {
         return true;
      }
   }

   private static void setFlag(String name, boolean v) {
      TurtModConfig c = cfg();
      if (c == null) return;
      try {
         c.misc.getClass().getField(name).setBoolean(c.misc, v);
      } catch (ReflectiveOperationException ignored) {
      }
   }

   private void finish() {
      TurtModConfig c = cfg();
      if (c != null) {
         c.misc.setupDone = true;
         ConfigManager.save(c);
      }
   }

   @Override
   protected boolean clickScaled(class_11909 click, boolean doubled) {
      double mx = click.comp_4798(), my = click.comp_4799();
      com.turtmod.ui.pet.TurtPet pet = com.turtmod.ui.pet.TurtPet.INSTANCE;
      if (pet.wantsFirst(mx, my) && pet.mouseDown(mx, my, click.method_74245())) return true;
      for (int i = this.hitRects.size() - 1; i >= 0; i--) {
         float[] r = this.hitRects.get(i);
         if (mx < r[0] || mx >= r[0] + r[2] || my < r[1] || my >= r[1] + r[3]) continue;
         Object[] w = this.hitWhat.get(i);
         TurtModConfig c = cfg();
         com.turtmod.ui.TurtSounds.click();
         switch ((String) w[0]) {
            case "next" -> this.step = Math.min(STEPS - 1, this.step + 1);
            case "back" -> this.step = Math.max(0, this.step - 1);
            case "theme" -> { if (c != null) c.misc.uiTheme = (Integer) w[1]; }
            case "style" -> { if (c != null) c.misc.uiStyle = (Integer) w[1]; }
            case "accent" -> { if (c != null) c.misc.shellAccent = (Integer) w[1]; }
            case "screen" -> setFlag((String) w[1], (Boolean) w[2]);
            case "screensAll" -> { for (String[] s : SCREENS) setFlag(s[2], (Boolean) w[1]); }
            case "module" -> {
               MenuModules.Module m = (MenuModules.Module) w[1];
               m.setOn((Boolean) w[2]);
            }
            case "openMenu" -> {
               this.finish();
               this.field_22787.method_1507(new TurtMenuScreen(this.parent));
               return true;
            }
            case "finish" -> {
               this.finish();
               this.field_22787.method_1507(this.parent);
               return true;
            }
            default -> {
            }
         }
         if (c != null) ConfigManager.save(c);
         switch ((String) w[0]) {   // the pet reacts to your picks
            case "accent" -> pet.react("accent");
            case "style" -> pet.react("style");
            case "theme", "screen", "screensAll", "module" -> pet.react("nod");
            default -> {
            }
         }
         return true;
      }
      if (pet.mouseDown(mx, my, click.method_74245())) return true;
      return super.clickScaled(click, doubled);
   }

   @Override
   protected boolean dragScaled(class_11909 click, double dx, double dy) {
      if (com.turtmod.ui.pet.TurtPet.INSTANCE.mouseDrag(click.comp_4798(), click.comp_4799())) return true;
      return super.dragScaled(click, dx, dy);
   }

   @Override
   protected boolean releaseScaled(class_11909 click) {
      if (com.turtmod.ui.pet.TurtPet.INSTANCE.mouseUp(click.comp_4798(), click.comp_4799())) return true;
      return super.releaseScaled(click);
   }

   @Override
   public boolean method_25404(class_11908 input) {
      int key = input.comp_4795();
      if (key == 257 || key == 335) {   // Enter: next / finish
         if (this.step < STEPS - 1) this.step++;
         else {
            this.finish();
            this.field_22787.method_1507(this.parent);
         }
         return true;
      }
      if (key == 256) {   // Esc: skip
         this.finish();
         this.field_22787.method_1507(this.parent);
         return true;
      }
      return super.method_25404(input);
   }

   @Override
   public boolean method_25422() {
      return false;
   }

   /** Dev smoke tests: jump to a step. */
   public SetupWizardScreen at(int step) {
      this.step = Math.max(0, Math.min(STEPS - 1, step));
      return this;
   }

   /** Theme refresh hook (kept tiny so the wizard can open before any other TurtMod screen). */
   private static final class ShellThemeRefresh {
      static void run() {
         com.turtmod.ui.shell.ShellTheme.refresh();
      }
   }

   /** Heading width helper. */
   private static final class Kit2 {
      static float headingW(class_327 f, String s) {
         return com.turtmod.ui.kit.Kit.headingWidth(f, s, 1f);
      }
   }
}
