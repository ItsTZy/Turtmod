package com.turtmod.kit;

import com.turtmod.ui.TurtModuleIcons;
import com.turtmod.ui.menu.Paint;
import com.turtmod.ui.menu.TurtMenuScreen;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.class_11905;
import net.minecraft.class_11908;
import net.minecraft.class_11909;
import net.minecraft.class_156;
import net.minecraft.class_1799;
import net.minecraft.class_2561;
import net.minecraft.class_310;
import net.minecraft.class_327;
import net.minecraft.class_332;
import net.minecraft.class_437;

/**
 * Kits in the TurtMod menu style: kit list on the left (name + hotbar strip), a real inventory-layout preview
 * of the selected kit on the right, a name box in the header to save your current inventory, and
 * Equip / Delete (with confirm) in the footer. Double-click a kit to equip it.
 */
public class KitManagerScreen extends class_437 {
   private static final int SLOT = 18;
   private final class_437 parent;
   private final List<String> kits = new ArrayList<>();
   private final Map<String, class_1799[]> icons = new HashMap<>();
   private final List<Hit> hits = new ArrayList<>();
   private String selected;
   private String name = "";
   private float open, time, scroll, scrollTarget, maxScroll;
   private long lastNs = System.nanoTime();
   private String toast;
   private long toastAt;
   private String armedDelete;
   private long armedAt;
   private class_1799 hovered;

   private record Hit(String kind, float x, float y, float w, float h, Object payload) {
      boolean in(double mx, double my) {
         return mx >= x && mx < x + w && my >= y && my < y + h;
      }
   }

   public KitManagerScreen(class_437 parent) {
      super(class_2561.method_43470("Kits"));
      this.parent = parent;
   }

   @Override
   protected void method_25426() {
      this.reload();
   }

   private void reload() {
      this.kits.clear();
      this.kits.addAll(KitIO.listKits());
      this.icons.keySet().retainAll(this.kits);
      if (this.selected == null || !this.kits.contains(this.selected)) {
         this.selected = this.kits.isEmpty() ? null : this.kits.get(0);
      }
   }

   private class_1799[] icons(String kit) {
      return this.icons.computeIfAbsent(kit, k -> {
         String data = KitIO.load(k);
         return data != null && KitSerializer.isValid(data) ? KitSerializer.deserializeIcons(data) : new class_1799[0];
      });
   }

   private void flash(String msg) {
      this.toast = msg;
      this.toastAt = System.currentTimeMillis();
   }

   private void save() {
      String n = this.name.trim();
      if (n.isEmpty()) { this.flash("Type a name first"); return; }
      if (class_310.method_1551().field_1724 == null) { this.flash("Join a world to save a kit"); return; }
      if (KitIO.exists(n)) { this.flash("A kit with that name already exists"); return; }
      if (KitManager.saveKit(n)) {
         this.name = "";
         this.icons.remove(n);
         this.reload();
         this.selected = n;
         this.flash("Saved " + n);
      } else {
         this.flash("Could not save the kit");
      }
   }

   private void equip(String kit) {
      String err = KitManager.loadKit(kit);
      if (err == null) {
         this.method_25419();
         class_310 mc = class_310.method_1551();
         if (mc.field_1724 != null) {
            mc.field_1724.method_7353(com.turtmod.ui.TurtChat.message(class_2561.method_43470("Equipping kit: " + kit)), false);
         }
      } else {
         this.flash(err);
      }
   }

   // ------------------------------------------------------------------ render

   @Override
   public void method_25394(class_332 ctx, int mx, int my, float delta) {
      com.turtmod.ui.shell.ShellTheme.refresh();   // kit theme colours
      long now = System.nanoTime();
      float dt = Math.min((now - this.lastNs) / 1e9f, 0.1f);
      this.lastNs = now;
      this.time += dt;
      this.open = Paint.approach(this.open, 1f, dt, 14f);
      this.scroll = Paint.approach(this.scroll, this.scrollTarget, dt, 18f);
      this.hits.clear();
      this.hovered = null;
      class_327 f = this.field_22793;

      int sw = this.field_22789, sh = this.field_22790;
      float pw = com.turtmod.ui.kit.PanelSize.w(sw), ph = com.turtmod.ui.kit.PanelSize.h(sh);
      float px = (sw - pw) / 2f, py = (sh - ph) / 2f + (1f - this.open) * 6f;
      Paint.shadow(ctx, px, py, pw, ph, 10, 10, 0xFF000000);
      com.turtmod.ui.kit.PixelBox.round(ctx, px, py, pw, ph, 10, TurtMenuScreen.PANEL);

      // header: icon · title · name box · Save · close
      TurtModuleIcons.drawItem(ctx, TurtModuleIcons.forModule("Kit Loader"), (int) px + 10, (int) py + 7);
      Paint.uiText(ctx, f, "Kits", px + 30, py + 11, TurtMenuScreen.TEXT);
      float sx = px + 62, sy = py + 7, sW = pw - 62 - 34 - 46, sH = 17;
      com.turtmod.ui.kit.PixelBox.round(ctx, sx, sy, sW, sH, 5, this.name.isEmpty() ? TurtMenuScreen.SURFACE : Paint.mix(TurtMenuScreen.SURFACE, TurtMenuScreen.ACCENT, 0.18f));
      String shown = this.name.isEmpty() ? "Name your current inventory to save it as a kit" : this.name + ((this.time % 1f) < 0.5f ? "_" : "");
      Paint.uiText(ctx, f, Paint.uiFit(f, shown, sW - 14, 1f), sx + 7, sy + 5, this.name.isEmpty() ? TurtMenuScreen.FAINT : TurtMenuScreen.TEXT);
      this.button(ctx, mx, my, sx + sW + 4, sy + 1, "Save", "save", TurtMenuScreen.ACCENT, TurtMenuScreen.ACCENT_INK);
      float cx = px + pw - 22, cy = py + 7;
      boolean ch = mx >= cx && mx < cx + 15 && my >= cy && my < cy + 15;
      com.turtmod.ui.kit.PixelBox.round(ctx, cx, cy, 15, 15, 4, ch ? TurtMenuScreen.SURFACE_2 : 0);
      com.turtmod.ui.shell.ShellIcons.draw(ctx, com.turtmod.ui.shell.ShellIcons.CLOSE, (cx + 5) - 1, (cy + 4) - 0.5f, 8, ch ? TurtMenuScreen.TEXT : TurtMenuScreen.MUTED);
      this.hits.add(new Hit("close", cx, cy, 15, 15, null));
      Paint.rect(ctx, px, py + 30, pw, 1, TurtMenuScreen.LINE);

      // left: kit list
      float lx = px + 8, ly = py + 36, lw = Math.min(200, pw * 0.42f), lh = ph - 36 - 30;
      float rowH = 30;
      ctx.method_44379((int) lx, (int) ly, (int) (lx + lw), (int) (ly + lh));
      if (this.kits.isEmpty()) {
         Paint.uiText(ctx, f, "No kits yet.", lx + 6, ly + 6, TurtMenuScreen.MUTED);
         Paint.uiTextScaled(ctx, f, "Type a name above and press Save.", lx + 6, ly + 18, 0.75f, TurtMenuScreen.FAINT);
      }
      for (int i = 0; i < this.kits.size(); i++) {
         String kit = this.kits.get(i);
         float y = ly + i * (rowH + 3) - this.scroll;
         if (y + rowH < ly || y > ly + lh) continue;
         boolean sel = kit.equals(this.selected);
         boolean hov = mx >= lx && mx < lx + lw && my >= Math.max(y, ly) && my < Math.min(y + rowH, ly + lh);
         com.turtmod.ui.kit.PixelBox.round(ctx, lx, y, lw, rowH, 6, sel ? Paint.mix(TurtMenuScreen.SURFACE, TurtMenuScreen.ACCENT, 0.16f) : (hov ? TurtMenuScreen.ROW_HOVER : TurtMenuScreen.SURFACE));
         if (sel) com.turtmod.ui.kit.PixelBox.round(ctx, lx, y + 7, 2, rowH - 14, 1, TurtMenuScreen.ACCENT);
         Paint.uiText(ctx, f, Paint.uiFit(f, kit, lw - 14, 1f), lx + 8, y + 4, sel ? TurtMenuScreen.TEXT : TurtMenuScreen.MUTED);
         // hotbar strip at 0.6 scale
         class_1799[] it = this.icons(kit);
         ctx.method_51448().pushMatrix();
         ctx.method_51448().translate(lx + 8, y + 15);
         ctx.method_51448().scale(0.6f, 0.6f);
         for (int s = 0; s < 9 && s < it.length; s++) {
            if (it[s] != null && !it[s].method_7960()) ctx.method_51427(it[s], s * 17, 0);
         }
         ctx.method_51448().popMatrix();
         this.hits.add(new Hit("kit", lx, Math.max(y, ly), lw, Math.min(rowH, ly + lh - Math.max(y, ly)), kit));
      }
      this.maxScroll = Math.max(0, this.kits.size() * (rowH + 3) - lh);
      this.scrollTarget = Math.max(0, Math.min(this.scrollTarget, this.maxScroll));
      ctx.method_44380();

      // right: preview of the selected kit in the real inventory layout
      float rx = lx + lw + 10, rw = px + pw - 8 - rx;
      if (this.selected != null) {
         class_1799[] kit = this.icons(this.selected);
         float gridW = 9 * SLOT;
         float gx = rx + Math.max(0, (rw - gridW) / 2f), gy = ly + 14;
         Paint.uiText(ctx, f, Paint.uiFit(f, this.selected, rw, 1f), gx, ly + 2, TurtMenuScreen.TEXT);
         for (int i = 0; i < 4; i++) this.slot(ctx, f, kit, 39 - i, gx + i * SLOT, gy, mx, my);
         this.slot(ctx, f, kit, 40, gx + 5 * SLOT, gy, mx, my);
         Paint.uiTextScaled(ctx, f, "armor · offhand", gx + 6 * SLOT + 4, gy + 6, 0.75f, TurtMenuScreen.FAINT);
         float iy = gy + SLOT + 6;
         for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) this.slot(ctx, f, kit, 9 + row * 9 + col, gx + col * SLOT, iy + row * SLOT, mx, my);
         }
         float hy = iy + 3 * SLOT + 4;
         for (int col = 0; col < 9; col++) this.slot(ctx, f, kit, col, gx + col * SLOT, hy, mx, my);
         if (kit.length == 0) {
            Paint.uiText(ctx, f, "This kit file is damaged.", gx, hy + SLOT + 6, TurtMenuScreen.DANGER);
         }
      } else {
         String m = "Select a kit to see what's in it";
         Paint.uiText(ctx, f, m, rx + rw / 2f - Paint.uiWidth(f, m) / 2f, ly + lh / 2f - 4, TurtMenuScreen.FAINT);
      }

      // footer
      float fy = py + ph - 21;
      Paint.rect(ctx, px, fy - 5, pw, 1, TurtMenuScreen.LINE);
      boolean showToast = this.toast != null && System.currentTimeMillis() - this.toastAt < 2200;
      String count = this.kits.size() + (this.kits.size() == 1 ? " kit" : " kits") + "  ·  double-click to equip";
      Paint.uiText(ctx, f, Paint.uiFit(f, showToast ? this.toast : count, pw * 0.45f, 1f), px + 12, fy + 4, showToast ? TurtMenuScreen.ACCENT : TurtMenuScreen.MUTED);
      float bx = px + pw - 10;
      if (this.selected != null) {
         bx -= Paint.uiWidth(f, "Equip") + 14;
         this.button(ctx, mx, my, bx, fy, "Equip", "equip", TurtMenuScreen.ACCENT, TurtMenuScreen.ACCENT_INK);
         boolean armed = this.selected.equals(this.armedDelete) && System.currentTimeMillis() - this.armedAt < 3000;
         String del = armed ? "Sure?" : "Delete";
         bx -= Paint.uiWidth(f, del) + 14 + 4;
         this.button(ctx, mx, my, bx, fy, del, armed ? "delete!" : "delete", armed ? TurtMenuScreen.DANGER : TurtMenuScreen.SURFACE, armed ? 0xFFFFFFFF : TurtMenuScreen.DANGER);
      }
      bx -= Paint.uiWidth(f, "Open folder") + 14 + 4;
      this.button(ctx, mx, my, bx, fy, "Open folder", "folder", TurtMenuScreen.SURFACE, TurtMenuScreen.TEXT);

      if (this.hovered != null) {
         ctx.method_51446(f, this.hovered, mx, my);
      }
   }

   private void slot(class_332 ctx, class_327 f, class_1799[] kit, int index, float x, float y, int mx, int my) {
      com.turtmod.ui.kit.PixelBox.round(ctx, x + 0.5f, y + 0.5f, SLOT - 1, SLOT - 1, 3, TurtMenuScreen.SURFACE);
      if (index < kit.length && kit[index] != null && !kit[index].method_7960()) {
         class_1799 st = kit[index];
         ctx.method_51427(st, Math.round(x + 1), Math.round(y + 1));
         ctx.method_51431(f, st, Math.round(x + 1), Math.round(y + 1));
         if (mx >= x && mx < x + SLOT && my >= y && my < y + SLOT) this.hovered = st;
      }
   }

   private void button(class_332 ctx, int mx, int my, float x, float y, String label, String kind, int fill, int text) {
      float w = Paint.uiWidth(this.field_22793, label) + 14;
      boolean hov = mx >= x && mx < x + w && my >= y && my < y + 15;
      com.turtmod.ui.kit.TurtButton.legacy(ctx, this.field_22793, x, y, w, 15, label, fill, mx, my, 1f);
      this.hits.add(new Hit(kind, x, y, w, 15, null));
   }

   // ------------------------------------------------------------------ input

   @Override
   public boolean method_25402(class_11909 click, boolean doubled) {
      double mx = click.comp_4798(), my = click.comp_4799();
      for (int i = this.hits.size() - 1; i >= 0; i--) {
         Hit h = this.hits.get(i);
         if (!h.in(mx, my)) continue;
         switch (h.kind()) {
            case "close" -> this.method_25419();
            case "save" -> this.save();
            case "kit" -> {
               String k = (String) h.payload();
               if (doubled && k.equals(this.selected)) this.equip(k); else this.selected = k;
            }
            case "equip" -> this.equip(this.selected);
            case "delete" -> { this.armedDelete = this.selected; this.armedAt = System.currentTimeMillis(); }
            case "delete!" -> {
               try {
                  KitIO.moveToTrash(this.selected);
                  this.flash("Deleted " + this.selected);
               } catch (Exception e) {
                  this.flash("Could not delete the kit");
               }
               this.armedDelete = null;
               this.selected = null;
               this.reload();
            }
            case "folder" -> {
               KitIO.init();
               class_156.method_668().method_672(FabricLoader.getInstance().getConfigDir().resolve("turtmod").resolve("kits").toFile());
            }
            default -> {
               continue;
            }
         }
         return true;
      }
      return super.method_25402(click, doubled);
   }

   @Override
   public boolean method_25401(double mx, double my, double h, double v) {
      this.scrollTarget = (float) Math.max(0, Math.min(this.maxScroll, this.scrollTarget - v * 30));
      return true;
   }

   @Override
   public boolean method_25400(class_11905 input) {
      char ch = (char) input.comp_4793();
      if (ch >= ' ' && ch != 127 && this.name.length() < 32) {
         this.name += ch;
         return true;
      }
      return super.method_25400(input);
   }

   @Override
   public boolean method_25404(class_11908 input) {
      int key = input.comp_4795();
      if (key == 259 && !this.name.isEmpty()) {
         this.name = this.name.substring(0, this.name.length() - 1);
         return true;
      }
      if ((key == 257 || key == 335) && !this.name.isEmpty()) {
         this.save();
         return true;
      }
      if (key == 256 && !this.name.isEmpty()) {
         this.name = "";
         return true;
      }
      return super.method_25404(input);
   }

   @Override
   public void method_25419() {
      if (this.field_22787 != null) this.field_22787.method_1507(this.parent);
   }
}
