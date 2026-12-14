package com.turtmod.config;

import com.turtmod.ui.menu.Paint;
import com.turtmod.ui.menu.TurtMenuScreen;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.class_11908;
import net.minecraft.class_11909;
import net.minecraft.class_2561;
import net.minecraft.class_304;
import net.minecraft.class_310;
import net.minecraft.class_327;
import net.minecraft.class_332;
import net.minecraft.class_437;

/**
 * "Press a key" card (menu style). Records a key, mouse button (3+) or a Shift/Ctrl/Alt combo, previews it with any
 * conflicts, and only saves when you confirm. Esc = cancel, Backspace/Delete = unbind, Enter = save.
 * Pressing a modifier on its own and letting go binds that modifier as a plain key (e.g. Left Alt).
 */
public class KeybindListenScreen extends class_437 {
   private final TurtKeys.Entry entry;
   private final Supplier<class_437> returnScreen;
   private TurtKeys.Combo pending;
   private int lonelyModifier = -1;   // a modifier pressed with nothing else yet
   private List<String> conflicts = List.of();
   private float open;
   private long lastNs = System.nanoTime();
   private final float[][] btn = new float[4][];   // save, unbindOthers, unbind, cancel: x, y, w, h

   public KeybindListenScreen(TurtKeys.Entry entry, Supplier<class_437> returnScreen) {
      super(class_2561.method_43470("Set Keybind"));
      this.entry = entry;
      this.returnScreen = returnScreen;
   }

   /** Legacy entry point for vanilla-registered TurtMod keys. */
   public KeybindListenScreen(class_304 binding, Supplier<class_437> returnScreen) {
      this(TurtKeys.of(binding), returnScreen);
   }

   private void setPending(TurtKeys.Combo c) {
      this.pending = c;
      this.conflicts = TurtKeys.conflicts(this.entry, c);
   }

   private void save(boolean unbindOthers) {
      if (this.pending != null && this.entry != null) {
         if (unbindOthers) TurtKeys.unbindOthers(this.entry, this.pending);
         this.entry.set(this.pending);
      }
      this.back();
   }

   private void back() {
      class_310 mc = class_310.method_1551();
      if (mc != null) mc.method_1507(this.returnScreen.get());
   }

   @Override
   public void method_25394(class_332 ctx, int mx, int my, float delta) {
      com.turtmod.ui.shell.ShellTheme.refresh();   // kit theme colours
      long now = System.nanoTime();
      float dt = Math.min((now - this.lastNs) / 1e9f, 0.1f);
      this.lastNs = now;
      this.open = Paint.approach(this.open, 1f, dt, 14f);
      class_327 f = this.field_22793;
      ctx.method_25294(0, 0, this.field_22789, this.field_22790, Paint.alpha(0x99000000, this.open));
      if (this.entry == null) {
         this.back();
         return;
      }

      String action = this.entry.name();
      String ask = this.pending == null ? "Press a key, mouse button or combo (Ctrl + R)" : "Enter or Save to keep it, or press another key";
      String current = this.pending != null ? this.pending.label() : this.entry.get().label();
      int held = TurtKeys.heldMods();
      if (this.pending == null && held != 0) {
         StringBuilder b = new StringBuilder();
         if ((held & TurtKeys.CTRL) != 0) b.append("Ctrl + ");
         if ((held & TurtKeys.SHIFT) != 0) b.append("Shift + ");
         if ((held & TurtKeys.ALT) != 0) b.append("Alt + ");
         current = b.append("...").toString();
      }
      boolean hasConf = !this.conflicts.isEmpty();
      boolean shiftWarn = this.pending != null && (this.pending.mods() & TurtKeys.SHIFT) != 0;

      float w = Math.max(260, Math.min(this.field_22789 - 24, Math.max(Paint.uiWidth(f, action), Paint.uiWidth(f, ask)) + 40));
      float h = 100 + (hasConf ? 12 : 0) + (shiftWarn ? 10 : 0);
      float x = (this.field_22789 - w) / 2f, y = (this.field_22790 - h) / 2f + (1f - this.open) * 6f;
      Paint.shadow(ctx, x, y, w, h, 10, 10, 0xFF000000);
      com.turtmod.ui.kit.PixelBox.round(ctx, x, y, w, h, 10, TurtMenuScreen.PANEL);

      Paint.uiText(ctx, f, Paint.uiFit(f, action, w - 24, 1f), x + w / 2f - Math.min(w - 24, Paint.uiWidth(f, action)) / 2f, y + 12, TurtMenuScreen.TEXT);
      Paint.uiTextScaled(ctx, f, ask, x + w / 2f - Paint.uiWidth(f, ask) * Paint.eff(0.8f) / 2f, y + 26, 0.8f, TurtMenuScreen.MUTED);

      // the key as a chip (pulses while waiting, solid once something is recorded)
      float pulse = this.pending == null ? 0.5f + 0.5f * (float) Math.sin(System.currentTimeMillis() / 250.0) : 1f;
      float cw = Math.max(48, Paint.uiWidth(f, current) + 20);
      float cx = x + w / 2f - cw / 2f, cy = y + 40;
      int ring = hasConf ? 0xFFE0605A : TurtMenuScreen.ACCENT;
      com.turtmod.ui.kit.PixelBox.round(ctx, cx - 1, cy - 1, cw + 2, 20, 6, Paint.alpha(ring, 0.35f + 0.4f * pulse));
      com.turtmod.ui.kit.PixelBox.round(ctx, cx, cy, cw, 18, 5, TurtMenuScreen.SURFACE_2);
      Paint.uiText(ctx, f, current, cx + cw / 2f - Paint.uiWidth(f, current) / 2f, cy + 5, hasConf ? 0xFFFF8A80 : TurtMenuScreen.TEXT);

      float ly = cy + 24;
      if (hasConf) {
         String c = Paint.uiFit(f, "Also used by: " + String.join(", ", this.conflicts), (w - 20) / Paint.eff(0.8f), 1f);
         Paint.uiTextScaled(ctx, f, c, x + w / 2f - Paint.uiWidth(f, c) * Paint.eff(0.8f) / 2f, ly, 0.8f, 0xFFFF8A80);
         ly += 12;
      }
      if (shiftWarn) {
         String s = "Shift is also Sneak, Ctrl or Alt combos are safer";
         Paint.uiTextScaled(ctx, f, s, x + w / 2f - Paint.uiWidth(f, s) * Paint.eff(0.75f) / 2f, ly, 0.75f, 0xFFE7C35A);
      }

      // buttons
      float by = y + h - 32;
      String[] labels = {"Save", hasConf ? "Save + unbind others" : null, "Unbind", "Cancel"};
      float total = 0;
      for (String l : labels) if (l != null) total += Paint.uiWidth(f, l) + 16 + 4;
      float bx = x + w / 2f - (total - 4) / 2f;
      for (int i = 0; i < labels.length; i++) {
         this.btn[i] = null;
         if (labels[i] == null) continue;
         float bw = Paint.uiWidth(f, labels[i]) + 16;
         boolean enabled = i >= 2 || this.pending != null;
         boolean hov = enabled && mx >= bx && mx < bx + bw && my >= by && my < by + 16;
         int fill = i == 0 && enabled ? TurtMenuScreen.ACCENT : (hov ? TurtMenuScreen.SURFACE_2 : TurtMenuScreen.SURFACE);
         com.turtmod.ui.kit.PixelBox.round(ctx, bx, by, bw, 16, 5, fill);
         int tc = i == 0 && enabled ? TurtMenuScreen.ACCENT_INK : (enabled ? TurtMenuScreen.TEXT : TurtMenuScreen.FAINT);
         Paint.uiText(ctx, f, labels[i], bx + 8, by + 4, tc);
         if (enabled) this.btn[i] = new float[]{bx, by, bw, 16};
         bx += bw + 4;
      }

      String hint = "Esc  cancel   ·   Backspace  unbind   ·   Enter  save";
      Paint.uiTextScaled(ctx, f, hint, x + w / 2f - Paint.uiWidth(f, hint) * Paint.eff(0.7f) / 2f, y + h - 11, 0.7f, TurtMenuScreen.FAINT);
   }

   @Override
   public boolean method_25404(class_11908 input) {
      int key = input.comp_4795();
      if (key == 256) {                        // Esc: cancel, nothing changes
         this.back();
      } else if (key == 259 || key == 261) {   // Backspace / Delete: unbind
         this.pending = TurtKeys.Combo.NONE;
         this.save(false);
      } else if ((key == 257 || key == 335) && this.pending != null) {   // Enter: save
         this.save(false);
      } else if (TurtKeys.isModifierKey(key)) {
         this.lonelyModifier = key;
      } else {
         this.lonelyModifier = -1;
         this.setPending(new TurtKeys.Combo(key, false, TurtKeys.fromGlfw(input.comp_4797()) | TurtKeys.heldMods()));
      }
      return true;
   }

   @Override
   public boolean method_16803(class_11908 input) {
      // a modifier pressed and released alone binds as a plain key (e.g. freelook on Left Alt)
      if (input.comp_4795() == this.lonelyModifier) {
         this.setPending(new TurtKeys.Combo(this.lonelyModifier, false, 0));
         this.lonelyModifier = -1;
      }
      return true;
   }

   @Override
   public boolean method_25402(class_11909 click, boolean bl) {
      double mx = click.comp_4798(), my = click.comp_4799();
      for (int i = 0; i < this.btn.length; i++) {
         float[] b = this.btn[i];
         if (b != null && mx >= b[0] && mx < b[0] + b[2] && my >= b[1] && my < b[1] + b[3]) {
            switch (i) {
               case 0 -> this.save(false);
               case 1 -> this.save(true);
               case 2 -> {
                  this.pending = TurtKeys.Combo.NONE;
                  this.save(false);
               }
               default -> this.back();
            }
            return true;
         }
      }
      int button = click.method_74245();
      if (button >= 2) {   // middle + side buttons bind; left/right click never bind by accident
         this.lonelyModifier = -1;
         this.setPending(new TurtKeys.Combo(button, true, TurtKeys.heldMods()));
      }
      return true;
   }

   @Override
   public boolean method_25421() {
      return false;
   }
}
