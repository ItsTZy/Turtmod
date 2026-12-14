package com.turtmod.config;

import com.turtmod.TurtModClient;
import com.turtmod.hud.CommandKeysFeature;
import com.turtmod.ui.TurtModuleIcons;
import com.turtmod.ui.menu.Paint;
import com.turtmod.ui.menu.TurtMenuScreen;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.class_11909;
import net.minecraft.class_2561;
import net.minecraft.class_304;
import net.minecraft.class_327;
import net.minecraft.class_332;
import net.minecraft.class_342;
import net.minecraft.class_437;

/**
 * Command Keys in the TurtMod menu style: the slots on the left (key chip + what it does), and the selected
 * slot's editor on the right: key, mode (Send / Cycle / Repeat), action (Send / Type in chat) and the
 * message lines with per-line delay. Everything is edited in place, nothing hidden behind sub-screens.
 */
public class CommandKeysScreen extends class_437 {
   private static final int MAX_LINES = 12;
   private static final String[] MODES = {"SEND", "CYCLE", "REPEAT"};
   private static final String[] MODE_NAMES = {"Send all", "Cycle", "Repeat"};

   private final class_437 parent;
   private int slot;
   private final List<Hit> hits = new ArrayList<>();
   private float open;
   private long lastNs = System.nanoTime();
   // layout (computed in init, reused by render)
   private float px, py, pw, ph, lx, lw, ex, ew, linesY, rowH;

   private record Hit(String kind, float x, float y, float w, float h, int payload) {
      boolean in(double mx, double my) {
         return mx >= x && mx < x + w && my >= y && my < y + h;
      }
   }

   public CommandKeysScreen(class_437 parent) {
      this(parent, 0);
   }

   public CommandKeysScreen(class_437 parent, int slot) {
      super(class_2561.method_43470("Command Keys"));
      this.parent = parent;
      this.slot = Math.max(0, Math.min(CommandKeysFeature.SLOTS - 1, slot));
   }

   private static TurtModConfig cfg() {
      TurtModConfig c = TurtModClient.getConfig();
      c.misc.ensureCommandKeys();
      return c;
   }

   private TurtModConfig.CommandKey key() {
      return cfg().misc.commandKeyMacros[this.slot];
   }

   private void layout() {
      int sw = this.field_22789, sh = this.field_22790;
      this.pw = com.turtmod.ui.kit.PanelSize.w(sw);
      this.ph = com.turtmod.ui.kit.PanelSize.h(sh);
      this.px = (sw - this.pw) / 2f;
      this.py = (sh - this.ph) / 2f;
      this.lx = this.px + 8;
      this.lw = Math.min(170, this.pw * 0.34f);
      this.ex = this.lx + this.lw + 12;
      this.ew = this.px + this.pw - 10 - this.ex;
      this.linesY = this.py + 36 + 84;
      float avail = this.py + this.ph - 30 - 22 - this.linesY;
      this.rowH = Math.max(15, Math.min(20, avail / MAX_LINES));
   }

   @Override
   protected void method_25426() {
      this.layout();
      TurtModConfig cfg = cfg();
      TurtModConfig.CommandKey key = this.key();
      class_342 name = new class_342(this.field_22793, Math.round(this.ex + 48), Math.round(this.py + 38 + 3), Math.round(Math.min(120, this.ew - 150)), 10, class_2561.method_43470("Name"));
      name.method_1858(false);
      name.method_1880(24);
      name.method_47404(class_2561.method_43470("Name (optional)"));
      name.method_1852(key.name == null ? "" : key.name);
      name.method_1863(s -> { key.name = s; ConfigManager.save(cfg); });
      this.method_37063(name);
      float delayW = 30, delW = 14;
      float textW = this.ew - 14 - delayW - delW - 8;
      for (int i = 0; i < key.messages.size(); i++) {
         TurtModConfig.CmdMsg msg = key.messages.get(i);
         float y = this.linesY + i * this.rowH;
         class_342 text = new class_342(this.field_22793, Math.round(this.ex + 18), Math.round(y + (this.rowH - 9) / 2f), Math.round(textW - 8), 10, class_2561.method_43470("Line"));
         text.method_1858(false);
         text.method_1880(256);
         text.method_47404(class_2561.method_43470("/command or chat message"));
         text.method_1852(msg.text == null ? "" : msg.text);
         text.method_1863(s -> { msg.text = s; ConfigManager.save(cfg); });
         this.method_37063(text);

         class_342 delay = new class_342(this.field_22793, Math.round(this.ex + 14 + textW + 4), Math.round(y + (this.rowH - 9) / 2f), Math.round(delayW - 4), 10, class_2561.method_43470("Delay"));
         delay.method_1858(false);
         delay.method_1880(4);
         delay.method_1890(s -> s.isEmpty() || s.chars().allMatch(Character::isDigit));
         delay.method_47404(class_2561.method_43470("0t"));
         delay.method_1852(msg.delay > 0 ? Integer.toString(msg.delay) : "");
         delay.method_1863(s -> {
            try { msg.delay = s.isEmpty() ? 0 : Integer.parseInt(s); } catch (NumberFormatException e) { msg.delay = 0; }
            ConfigManager.save(cfg);
         });
         this.method_37063(delay);
      }
   }

   private void rebuild() {
      this.field_22787.method_1507(new CommandKeysScreen(this.parent, this.slot));
   }

   private static int countLines(TurtModConfig.CommandKey key) {
      if (key == null || key.messages == null) return 0;
      int n = 0;
      for (TurtModConfig.CmdMsg m : key.messages) {
         if (m != null && m.text != null && !m.text.trim().isEmpty()) n++;
      }
      return n;
   }

   private static boolean unbound(int slot) {
      class_304 bind = TurtModClient.getCommandKeyBind(slot);
      return bind == null || bind.method_1415();
   }

   private static String keyName(int slot) {
      class_304 bind = TurtModClient.getCommandKeyBind(slot);
      if (bind == null) return "?";
      TurtKeys.VanillaEntry e = TurtKeys.of(bind);
      return e != null ? e.get().label() : bind.method_16007().getString();
   }

   // ------------------------------------------------------------------ render

   @Override
   public void method_25394(class_332 ctx, int mx, int my, float delta) {
      com.turtmod.ui.shell.ShellTheme.refresh();   // kit theme colours
      long now = System.nanoTime();
      float dt = Math.min((now - this.lastNs) / 1e9f, 0.1f);
      this.lastNs = now;
      this.open = Paint.approach(this.open, 1f, dt, 14f);
      this.hits.clear();
      this.layout();
      class_327 f = this.field_22793;
      TurtModConfig cfg = cfg();
      TurtModConfig.CommandKey key = this.key();

      Paint.shadow(ctx, px, py, pw, ph, 10, 10, 0xFF000000);
      com.turtmod.ui.kit.PixelBox.round(ctx, px, py, pw, ph, 10, TurtMenuScreen.PANEL);

      // header
      TurtModuleIcons.drawItem(ctx, TurtModuleIcons.forModule("Command Keys"), (int) px + 10, (int) py + 7);
      Paint.uiText(ctx, f, "Command Keys", px + 30, py + 11, TurtMenuScreen.TEXT);
      float swx = px + 30 + Paint.uiWidth(f, "Command Keys") + 10, swy = py + 10;
      this.switchPill(ctx, swx, swy, cfg.misc.commandKeysEnabled);
      this.hits.add(new Hit("master", swx, swy - 2, 26, 14, 0));
      float cx = px + pw - 22, cy = py + 7;
      boolean ch = mx >= cx && mx < cx + 15 && my >= cy && my < cy + 15;
      com.turtmod.ui.kit.PixelBox.round(ctx, cx, cy, 15, 15, 4, ch ? TurtMenuScreen.SURFACE_2 : 0);
      com.turtmod.ui.shell.ShellIcons.draw(ctx, com.turtmod.ui.shell.ShellIcons.CLOSE, (cx + 5) - 1, (cy + 4) - 0.5f, 8, ch ? TurtMenuScreen.TEXT : TurtMenuScreen.MUTED);
      this.hits.add(new Hit("close", cx, cy, 15, 15, 0));
      Paint.rect(ctx, px, py + 30, pw, 1, TurtMenuScreen.LINE);

      // left: slots
      float ly = py + 36;
      float rh = Math.max(16, Math.min(30, (py + ph - 30 - ly) / CommandKeysFeature.SLOTS - 3));
      for (int i = 0; i < CommandKeysFeature.SLOTS; i++) {
         float y = ly + i * (rh + 3);
         boolean sel = i == this.slot;
         boolean hov = mx >= lx && mx < lx + lw && my >= y && my < y + rh;
         TurtModConfig.CommandKey k = cfg.misc.commandKeyMacros[i];
         int lines = countLines(k);
         com.turtmod.ui.kit.PixelBox.round(ctx, lx, y, lw, rh, 6, sel ? Paint.mix(TurtMenuScreen.SURFACE, TurtMenuScreen.ACCENT, 0.16f) : (hov ? TurtMenuScreen.ROW_HOVER : TurtMenuScreen.SURFACE));
         if (sel) com.turtmod.ui.kit.PixelBox.round(ctx, lx, y + 4, 2, rh - 8, 1, TurtMenuScreen.ACCENT);
         String kn = unbound(i) ? "#" + (i + 1) : Paint.uiFit(f, keyName(i), 40, 1f);
         float kw = Math.max(16, Paint.uiWidth(f, kn) + 8);
         float chipY = y + (rh - 14) / 2f;
         com.turtmod.ui.kit.PixelBox.round(ctx, lx + 8, chipY, kw, 14, 3, TurtMenuScreen.SURFACE_2);
         Paint.uiText(ctx, f, kn, lx + 8 + kw / 2f - Paint.uiWidth(f, kn) / 2f, chipY + 3, unbound(i) ? TurtMenuScreen.FAINT : TurtMenuScreen.TEXT);
         String summary = lines == 0 ? "Empty" : (k.name != null && !k.name.isBlank() ? k.name : lines + (lines == 1 ? " line" : " lines") + " · " + modeName(k.mode));
         Paint.uiText(ctx, f, Paint.uiFit(f, summary, lw - kw - 50, 1f), lx + 14 + kw, chipY + 3, lines == 0 || !k.enabled ? TurtMenuScreen.FAINT : (sel ? TurtMenuScreen.TEXT : TurtMenuScreen.MUTED));
         this.hits.add(new Hit("slot", lx, y, lw, rh, i));
         if (lines > 0) {
            float sx = lx + lw - 30, sy = y + (rh - 10) / 2f;
            this.switchPill(ctx, sx, sy, k.enabled);
            this.hits.add(new Hit("slotOn", sx - 2, sy - 2, 26, 14, i));
         }
      }

      // right: editor
      Paint.uiText(ctx, f, "Name", ex, py + 38 + 3, TurtMenuScreen.MUTED);
      com.turtmod.ui.kit.PixelBox.round(ctx, ex + 44, py + 38, Math.min(120, ew - 150) + 8, 15, 4, TurtMenuScreen.SURFACE);
      String run = "Run now";
      float rw = Paint.uiWidth(f, run) + 14, rx = ex + ew - rw;
      boolean rhov = mx >= rx && mx < rx + rw && my >= py + 38 && my < py + 53;
      boolean canRun = countLines(key) > 0 && this.field_22787.field_1724 != null;
      com.turtmod.ui.kit.PixelBox.round(ctx, rx, py + 38, rw, 15, 4, canRun ? (rhov ? Paint.mix(TurtMenuScreen.ACCENT, 0xFFFFFFFF, 0.12f) : TurtMenuScreen.ACCENT) : TurtMenuScreen.SURFACE);
      Paint.uiText(ctx, f, run, rx + 7, py + 42, canRun ? TurtMenuScreen.ACCENT_INK : TurtMenuScreen.FAINT);
      if (canRun) this.hits.add(new Hit("run", rx, py + 38, rw, 15, 0));
      float ey = py + 58;
      Paint.uiText(ctx, f, "Key", ex, ey + 3, TurtMenuScreen.MUTED);
      String kn = keyName(this.slot);
      float kw = Paint.uiWidth(f, kn) + 14;
      boolean kh = mx >= ex + 44 && mx < ex + 44 + kw && my >= ey && my < ey + 15;
      com.turtmod.ui.kit.PixelBox.round(ctx, ex + 44, ey, kw, 15, 4, kh ? Paint.mix(TurtMenuScreen.SURFACE_2, 0xFFFFFFFF, 0.06f) : TurtMenuScreen.SURFACE_2);
      Paint.uiText(ctx, f, kn, ex + 51, ey + 4, TurtMenuScreen.TEXT);
      this.hits.add(new Hit("bind", ex + 44, ey, kw, 15, 0));
      Paint.uiTextScaled(ctx, f, "click to change", ex + 50 + kw, ey + 5, 0.75f, TurtMenuScreen.FAINT);

      float my2 = ey + 20;
      Paint.uiText(ctx, f, "Mode", ex, my2 + 3, TurtMenuScreen.MUTED);
      float bx = ex + 44;
      String mode = key.mode == null ? "SEND" : key.mode;
      for (int i = 0; i < MODES.length; i++) {
         bx = this.pill(ctx, f, mx, my, bx, my2, MODE_NAMES[i], MODES[i].equals(mode), "mode", i) + 3;
      }
      float ay = my2 + 20;
      Paint.uiText(ctx, f, "Action", ex, ay + 3, TurtMenuScreen.MUTED);
      bx = ex + 44;
      bx = this.pill(ctx, f, mx, my, bx, ay, "Send", !key.typeInChat, "action", 0) + 3;
      this.pill(ctx, f, mx, my, bx, ay, "Type in chat", key.typeInChat, "action", 1);

      // lines
      Paint.rect(ctx, ex, linesY - 6, ew, 1, TurtMenuScreen.LINE);
      if (key.messages.isEmpty()) {
         Paint.uiText(ctx, f, "No lines yet. Add a command or message below.", ex, linesY + 2, TurtMenuScreen.FAINT);
      }
      float delayW = 30, delW = 14;
      float textW = ew - 14 - delayW - delW - 8;
      for (int i = 0; i < key.messages.size(); i++) {
         float y = linesY + i * rowH;
         Paint.uiText(ctx, f, (i + 1) + ".", ex, y + (rowH - 8) / 2f, TurtMenuScreen.FAINT);
         com.turtmod.ui.kit.PixelBox.round(ctx, ex + 14, y + 1, textW, rowH - 2, 4, TurtMenuScreen.SURFACE);
         com.turtmod.ui.kit.PixelBox.round(ctx, ex + 14 + textW + 2, y + 1, delayW, rowH - 2, 4, TurtMenuScreen.SURFACE);
         float dx = ex + ew - delW;
         boolean dh = mx >= dx && mx < dx + delW && my >= y + 1 && my < y + rowH - 1;
         com.turtmod.ui.kit.PixelBox.round(ctx, dx, y + 1, delW, rowH - 2, 4, dh ? TurtMenuScreen.DANGER : 0);
         com.turtmod.ui.shell.ShellIcons.draw(ctx, com.turtmod.ui.shell.ShellIcons.CLOSE, (dx + 4) - 1, (y + (rowH - 8) / 2f) - 0.5f, 8, dh ? 0xFFFFFFFF : TurtMenuScreen.MUTED);
         this.hits.add(new Hit("remove", dx, y + 1, delW, rowH - 2, i));
      }
      float addY = key.messages.isEmpty() ? linesY + 16 : linesY + key.messages.size() * rowH + 3;
      if (key.messages.size() < MAX_LINES) {
         String add = "+ Add line";
         float aw = Paint.uiWidth(f, add) + 14;
         boolean ah = mx >= ex + 14 && mx < ex + 14 + aw && my >= addY && my < addY + 15;
         com.turtmod.ui.kit.PixelBox.round(ctx, ex + 14, addY, aw, 15, 4, ah ? TurtMenuScreen.SURFACE_2 : TurtMenuScreen.SURFACE);
         Paint.uiText(ctx, f, add, ex + 21, addY + 4, TurtMenuScreen.ACCENT);
         this.hits.add(new Hit("add", ex + 14, addY, aw, 15, 0));
      }

      // footer hint
      float fy = py + ph - 21;
      Paint.rect(ctx, px, fy - 5, pw, 1, TurtMenuScreen.LINE);
      Paint.uiText(ctx, f, Paint.uiFit(f, modeHint(mode), pw - 24, 1f), px + 12, fy + 4, TurtMenuScreen.MUTED);

      super.method_25394(ctx, mx, my, delta);   // the text fields
   }

   private void switchPill(class_332 ctx, float x, float y, boolean on) {
      com.turtmod.ui.kit.PixelBox.round(ctx, x, y, 22, 10, 5, on ? TurtMenuScreen.ACCENT : TurtMenuScreen.TRACK_OFF);
      com.turtmod.ui.kit.PixelBox.round(ctx, on ? x + 13 : x + 1, y + 1, 8, 8, 4, 0xFFFFFFFF);
   }

   private float pill(class_332 ctx, class_327 f, int mx, int my, float x, float y, String label, boolean on, String kind, int payload) {
      float w = Paint.uiWidth(f, label) + 12;
      boolean hov = mx >= x && mx < x + w && my >= y && my < y + 15;
      com.turtmod.ui.kit.TurtButton.chip(ctx, f, x, y, w, 15, label, on, mx, my, 1f);
      this.hits.add(new Hit(kind, x, y, w, 15, payload));
      return x + w;
   }

   private static String modeName(String mode) {
      for (int i = 0; i < MODES.length; i++) if (MODES[i].equals(mode)) return MODE_NAMES[i];
      return MODE_NAMES[0];
   }

   private static String modeHint(String mode) {
      return switch (mode) {
         case "CYCLE" -> "Cycle: each press sends the next line.";
         case "REPEAT" -> "Repeat: loops the lines until you press the key again. Delay = gap between lines.";
         default -> "Send all: one press sends every line. Delay is in ticks (20t = 1 second).";
      };
   }

   // ------------------------------------------------------------------ input

   @Override
   public boolean method_25402(class_11909 click, boolean doubled) {
      double mx = click.comp_4798(), my = click.comp_4799();
      TurtModConfig cfg = cfg();
      TurtModConfig.CommandKey key = this.key();
      for (int i = this.hits.size() - 1; i >= 0; i--) {
         Hit h = this.hits.get(i);
         if (!h.in(mx, my)) continue;
         switch (h.kind()) {
            case "close" -> this.method_25419();
            case "master" -> { cfg.misc.commandKeysEnabled = !cfg.misc.commandKeysEnabled; ConfigManager.save(cfg); }
            case "slotOn" -> { TurtModConfig.CommandKey k = cfg.misc.commandKeyMacros[h.payload()]; k.enabled = !k.enabled; ConfigManager.save(cfg); }
            case "run" -> {
               boolean was = key.enabled, master = cfg.misc.commandKeysEnabled;
               key.enabled = true;
               cfg.misc.commandKeysEnabled = true;
               try {
                  CommandKeysFeature.trigger(this.field_22787, cfg, this.slot);
               } finally {
                  key.enabled = was;
                  cfg.misc.commandKeysEnabled = master;
               }
            }
            case "slot" -> { if (h.payload() != this.slot) { this.slot = h.payload(); this.rebuild(); } }
            case "bind" -> {
               class_304 bind = TurtModClient.getCommandKeyBind(this.slot);
               int s = this.slot;
               if (bind != null) this.field_22787.method_1507(new KeybindListenScreen(bind, () -> new CommandKeysScreen(this.parent, s)));
            }
            case "mode" -> { key.mode = MODES[h.payload()]; ConfigManager.save(cfg); }
            case "action" -> { key.typeInChat = h.payload() == 1; ConfigManager.save(cfg); }
            case "remove" -> { key.messages.remove(h.payload()); ConfigManager.save(cfg); this.rebuild(); }
            case "add" -> { key.messages.add(new TurtModConfig.CmdMsg()); ConfigManager.save(cfg); this.rebuild(); }
            default -> {
               continue;
            }
         }
         return true;
      }
      return super.method_25402(click, doubled);
   }

   @Override
   public void method_25419() {
      ConfigManager.save(TurtModClient.getConfig());
      if (this.field_22787 != null) this.field_22787.method_1507(this.parent);
   }
}
