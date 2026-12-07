package com.turtmod.ui.menu;

import com.turtmod.config.ProfileManager;
import com.turtmod.hud.ModuleToastFeature;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.class_11905;
import net.minecraft.class_11908;
import net.minecraft.class_11909;
import net.minecraft.class_1799;
import net.minecraft.class_2561;
import net.minecraft.class_327;
import net.minecraft.class_332;
import net.minecraft.class_437;

/**
 * Profiles (round 9, Lunar-style): a list of named setups. Click a card to switch to it. Each card has its icon
 * (click to change), name and servers (click to type), and Copy / Up / Delete. "+ New profile" saves what you have
 * now as a new profile.
 */
public class ProfilesScreen extends class_437 {
   private static final java.util.Map<String, class_1799> ICONS = new java.util.HashMap<>();
   private final class_437 parent;
   private final List<Object[]> hits = new ArrayList<>();   // {x, y, w, h, kind, id}
   private String editId, editKind;   // editing a profile's "name" / "servers", or "new" for a new profile's name
   private String editText = "";
   private String armedDelete;
   private long armedAt;
   private float scroll, scrollTarget, maxScroll;

   public ProfilesScreen(class_437 parent) {
      super(class_2561.method_43470("Profiles"));
      this.parent = parent;
   }

   private void hit(float x, float y, float w, float h, String kind, String id) {
      this.hits.add(new Object[]{x, y, w, h, kind, id});
   }

   private boolean button(class_332 ctx, int mx, int my, float x, float y, String label, String kind, String id, int fill, int text) {
      class_327 f = this.field_22793;
      float w = f.method_1727(label) * 0.8f + 10;
      boolean hov = mx >= x && mx < x + w && my >= y && my < y + 13;
      com.turtmod.ui.kit.TurtButton.legacy(ctx, f, x, y, w, 13, label, fill, mx, my, 0.8f);
      this.hit(x, y, w, 13, kind, id);
      return hov;
   }

   @Override
   public void method_25394(class_332 ctx, int mx, int my, float delta) {
      com.turtmod.ui.shell.ShellTheme.refresh();   // kit theme colours
      this.hits.clear();
      class_327 f = this.field_22793;
      int sw = this.field_22789, sh = this.field_22790;
      float pw = Math.min(420, sw - 24), ph = Math.min(320, sh - 24);
      float px = (sw - pw) / 2f, py = (sh - ph) / 2f;
      Paint.shadow(ctx, px, py, pw, ph, 10, 10, 0xFF000000);
      com.turtmod.ui.kit.PixelBox.round(ctx, px, py, pw, ph, 10, TurtMenuScreen.PANEL);
      // header
      boolean backHov = mx >= px + 8 && mx < px + 24 && my >= py + 8 && my < py + 24;
      com.turtmod.ui.kit.PixelBox.round(ctx, px + 8, py + 8, 16, 16, 4, backHov ? TurtMenuScreen.SURFACE_2 : TurtMenuScreen.SURFACE);
      com.turtmod.ui.shell.ShellIcons.draw(ctx, com.turtmod.ui.shell.ShellIcons.CHEV_LEFT, (px + 14) - 1, (py + 12) - 0.5f, 8, TurtMenuScreen.TEXT);
      this.hit(px + 8, py + 8, 16, 16, "back", null);
      Paint.text(ctx, f, "Profiles", px + 30, py + 12, TurtMenuScreen.TEXT);
      Paint.textScaled(ctx, f, "Click a profile to switch · servers switch it for you when you join", px + 30 + f.method_1727("Profiles") + 8, py + 13, 0.65f, TurtMenuScreen.FAINT);
      Paint.rect(ctx, px, py + 30, pw, 1, TurtMenuScreen.LINE);

      // cards
      float top = py + 36, bottom = py + ph - 30;
      this.scroll += (this.scrollTarget - this.scroll) * 0.35f;
      ctx.method_44379((int) px, (int) top, (int) (px + pw), (int) bottom);
      float y = top + 2 - this.scroll;
      ProfileManager.Profile act = ProfileManager.active();
      int index = 0;
      for (ProfileManager.Profile p : ProfileManager.list()) {
         index++;
         float cx = px + 8, cw = pw - 16, chh = 40;
         boolean isActive = act != null && act.id.equals(p.id);
         boolean inView = y + chh > top && y < bottom;
         boolean hov = inView && mx >= cx && mx < cx + cw && my >= y && my < y + chh && my >= top && my < bottom;
         // preset chip: card + 2 px colour stripe along the bottom (accent = the profile in use)
         com.turtmod.ui.kit.PixelBox.box(ctx, cx, y, cw, chh, isActive ? Paint.mix(TurtMenuScreen.SURFACE, TurtMenuScreen.ACCENT, 0.08f) : hov ? TurtMenuScreen.ROW_HOVER : TurtMenuScreen.SURFACE,
            isActive ? TurtMenuScreen.ACCENT : hov ? Paint.mix(TurtMenuScreen.LINE, TurtMenuScreen.ACCENT, 0.4f) : TurtMenuScreen.LINE);
         com.turtmod.ui.kit.PixelBox.shape(ctx, cx + 2, y + chh - 3, cw - 4, 2, 0, isActive ? TurtMenuScreen.ACCENT : TurtMenuScreen.LINE);
         if (inView) this.hit(cx, y, cw, chh, "switch", p.id);
         // icon (click = next icon)
         com.turtmod.ui.kit.PixelBox.round(ctx, cx + 8, y + 8, 24, 24, 5, TurtMenuScreen.PANEL);
         class_1799 icon = ICONS.computeIfAbsent(p.icon, k -> {
            try {
               net.minecraft.class_2960 rid = net.minecraft.class_2960.method_12829(k);
               return rid == null ? class_1799.field_8037 : net.minecraft.class_7923.field_41178.method_10223(rid)
                  .map(ref -> new class_1799(ref.comp_349())).orElse(class_1799.field_8037);
            } catch (RuntimeException e) {
               return class_1799.field_8037;
            }
         });
         if (!icon.method_7960()) ctx.method_51427(icon, (int) cx + 12, (int) y + 12);
         if (inView) this.hit(cx + 8, y + 8, 24, 24, "icon", p.id);
         // name (click = rename)
         float tx = cx + 40;
         boolean editingName = p.id.equals(this.editId) && "name".equals(this.editKind);
         String name = editingName ? this.editText + (com.turtmod.ui.Motion.caretOn() ? "_" : "") : p.name;
         if (editingName) com.turtmod.ui.kit.PixelBox.round(ctx, tx - 3, y + 5, Math.min(cw - 200, f.method_1727(name) + 10), 13, 3, TurtMenuScreen.PANEL);
         Paint.text(ctx, f, Paint.fit(f, name, cw - 210, 1f), tx, y + 8, editingName ? TurtMenuScreen.ACCENT : TurtMenuScreen.TEXT);
         if (inView) this.hit(tx - 3, y + 5, Math.min(cw - 200, f.method_1727(p.name) + 10), 13, "name", p.id);
         if (isActive) {
            float nx = tx + Math.min(cw - 210, f.method_1727(name)) + 6;
            com.turtmod.ui.kit.PixelBox.round(ctx, nx, y + 7, f.method_1727("Active") * 0.65f + 8, 10, 5, TurtMenuScreen.ACCENT);
            Paint.textScaled(ctx, f, "Active", nx + 4, y + 9.5f, 0.65f, TurtMenuScreen.ACCENT_INK);
         }
         // servers line (click = type them)
         boolean editingSrv = p.id.equals(this.editId) && "servers".equals(this.editKind);
         String srv = editingSrv ? this.editText + (com.turtmod.ui.Motion.caretOn() ? "_" : "")
            : p.servers.isEmpty() ? "No servers (click to add, e.g. hypixel.net)" : "Servers: " + String.join(", ", p.servers);
         if (editingSrv) com.turtmod.ui.kit.PixelBox.round(ctx, tx - 3, y + 20, cw - 190, 13, 3, TurtMenuScreen.PANEL);
         Paint.textScaled(ctx, f, Paint.fit(f, srv, (cw - 200) / 0.75f, 1f), tx, y + 23, 0.75f,
            editingSrv ? TurtMenuScreen.ACCENT : p.servers.isEmpty() ? TurtMenuScreen.FAINT : TurtMenuScreen.MUTED);
         // only the text itself is the "edit servers" zone, so the rest of the card still switches profile
         if (inView) this.hit(tx - 3, y + 20, Math.min(cw - 190, f.method_1727(srv) * 0.75f + 8), 13, "servers", p.id);
         // actions (right)
         if (inView) {
            boolean armed = p.id.equals(this.armedDelete) && System.currentTimeMillis() - this.armedAt < 3000;
            float bx = cx + cw - 8;
            String del = armed ? "Sure?" : "Delete";
            bx -= f.method_1727(del) * 0.8f + 10;
            if (ProfileManager.list().size() > 1) {
               this.button(ctx, mx, my, bx, y + 13.5f, del, "delete", p.id, armed ? TurtMenuScreen.DANGER : TurtMenuScreen.PANEL, armed ? 0xFFFFFFFF : TurtMenuScreen.DANGER);
            }
            bx -= f.method_1727("Copy") * 0.8f + 10 + 4;
            this.button(ctx, mx, my, bx, y + 13.5f, "Copy", "dup", p.id, TurtMenuScreen.PANEL, TurtMenuScreen.TEXT);
            if (index > 1) {
               bx -= f.method_1727("↑") * 0.8f + 10 + 4;
               this.button(ctx, mx, my, bx, y + 13.5f, "↑", "up", p.id, TurtMenuScreen.PANEL, TurtMenuScreen.MUTED);
            }
            if (index <= ProfileManager.SLOTS) {
               Paint.textScaled(ctx, f, "Key " + index, bx - f.method_1727("Key " + index) * 0.6f - 8, y + 17, 0.6f, TurtMenuScreen.FAINT);
            }
         }
         y += chh + 5;
      }
      // "+ New profile" card (type a name, Enter saves the current setup as it)
      boolean editingNew = "new".equals(this.editKind);
      float cx = px + 8, cw = pw - 16;
      boolean nh = mx >= cx && mx < cx + cw && my >= y && my < y + 24 && my >= top && my < bottom;
      com.turtmod.ui.kit.PixelBox.round(ctx, cx, y, cw, 24, 7, nh || editingNew ? TurtMenuScreen.ROW_HOVER : 0x0FFFFFFF);
      String nl = editingNew ? "Name: " + this.editText + (com.turtmod.ui.Motion.caretOn() ? "_" : "") + "   (Enter = save what you have now)" : "+  New profile from your current setup";
      Paint.text(ctx, f, Paint.fit(f, nl, cw - 20, 1f), cx + 10, y + 8, editingNew ? TurtMenuScreen.ACCENT : TurtMenuScreen.MUTED);
      if (y + 24 > top && y < bottom) this.hit(cx, y, cw, 24, "new", null);
      y += 30;
      ctx.method_44380();
      this.maxScroll = Math.max(0, y + this.scroll - bottom);
      this.scrollTarget = Math.max(0, Math.min(this.scrollTarget, this.maxScroll));

      // footer: share codes
      float fy = py + ph - 23;
      Paint.rect(ctx, px, fy - 5, pw, 1, TurtMenuScreen.LINE);
      Paint.textScaled(ctx, f, "Settings code (no nickname, files or Discord inside)", px + 12, fy + 4, 0.7f, TurtMenuScreen.FAINT);
      float bx = px + pw - 10 - (f.method_1727("Paste code") * 0.8f + 10);
      this.button(ctx, mx, my, bx, fy, "Paste code", "paste", null, TurtMenuScreen.SURFACE, TurtMenuScreen.TEXT);
      bx -= f.method_1727("Copy code") * 0.8f + 10 + 4;
      this.button(ctx, mx, my, bx, fy, "Copy code", "copy", null, TurtMenuScreen.SURFACE, TurtMenuScreen.TEXT);
      super.method_25394(ctx, mx, my, delta);
   }

   private void commitEdit() {
      String kind = this.editKind, id = this.editId, text = this.editText.trim();
      this.editKind = null;
      this.editId = null;
      if (kind == null) return;
      switch (kind) {
         case "name" -> ProfileManager.rename(id, text);
         case "servers" -> ProfileManager.setServers(id, text);
         case "new" -> {
            ProfileManager.Profile p = ProfileManager.create(text);
            ModuleToastFeature.notify("Profile: " + p.name, true);
         }
         default -> {
         }
      }
   }

   @Override
   public boolean method_25402(class_11909 click, boolean doubled) {
      double mx = click.comp_4798(), my = click.comp_4799();
      for (int i = this.hits.size() - 1; i >= 0; i--) {
         Object[] h = this.hits.get(i);
         float x = (float) h[0], y = (float) h[1], w = (float) h[2], hh = (float) h[3];
         if (mx < x || mx >= x + w || my < y || my >= y + hh) continue;
         String kind = (String) h[4], id = (String) h[5];
         if (this.editKind != null && !(kind.equals(this.editKind) && java.util.Objects.equals(id, this.editId))) this.commitEdit();
         switch (kind) {
            case "back" -> this.method_25419();
            case "switch" -> {
               ProfileManager.Profile a = ProfileManager.active();
               if (a == null || !a.id.equals(id)) {
                  boolean ok = ProfileManager.switchTo(id);
                  for (ProfileManager.Profile p : ProfileManager.list()) {
                     if (p.id.equals(id)) ModuleToastFeature.notify("Profile: " + p.name, ok);
                  }
               }
            }
            case "icon" -> ProfileManager.cycleIcon(id);
            case "name", "servers" -> {
               if (this.editKind == null) {
                  this.editKind = kind;
                  this.editId = id;
                  ProfileManager.Profile p = null;
                  for (ProfileManager.Profile q : ProfileManager.list()) if (q.id.equals(id)) p = q;
                  this.editText = p == null ? "" : kind.equals("name") ? p.name : String.join(", ", p.servers);
               }
            }
            case "new" -> {
               if (this.editKind == null) {
                  this.editKind = "new";
                  this.editText = "";
               }
            }
            case "dup" -> ProfileManager.duplicate(id);
            case "up" -> ProfileManager.moveUp(id);
            case "delete" -> {
               if (id.equals(this.armedDelete) && System.currentTimeMillis() - this.armedAt < 3000) {
                  ProfileManager.delete(id);
                  this.armedDelete = null;
               } else {
                  this.armedDelete = id;
                  this.armedAt = System.currentTimeMillis();
               }
            }
            case "copy" -> ModuleToastFeature.notify(ProfileManager.exportToClipboard() ? "Settings code copied" : "Could not copy", true);
            case "paste" -> {
               boolean ok = ProfileManager.importFromClipboard();
               ModuleToastFeature.notify(ok ? "Settings applied to this profile" : "No settings code on clipboard", ok);
            }
            default -> {
               continue;
            }
         }
         return true;
      }
      if (this.editKind != null) this.commitEdit();
      return super.method_25402(click, doubled);
   }

   @Override
   public boolean method_25400(class_11905 input) {
      if (this.editKind == null) return super.method_25400(input);
      int cp = input.comp_4793();
      int max = "servers".equals(this.editKind) ? 120 : 24;
      if (cp >= 32 && cp != 127 && this.editText.length() < max) this.editText += new String(Character.toChars(cp));
      return true;
   }

   @Override
   public boolean method_25404(class_11908 input) {
      int key = input.comp_4795();
      if (this.editKind != null) {
         if (key == 257 || key == 335) this.commitEdit();
         else if (key == 256) { this.editKind = null; this.editId = null; }
         else if (key == 259 && !this.editText.isEmpty()) this.editText = this.editText.substring(0, this.editText.length() - 1);
         return true;
      }
      if (key == 256) {
         this.method_25419();
         return true;
      }
      return super.method_25404(input);
   }

   @Override
   public boolean method_25401(double mx, double my, double h, double v) {
      this.scrollTarget = (float) Math.max(0, Math.min(this.maxScroll, this.scrollTarget - v * 24));
      return true;
   }

   @Override
   public void method_25419() {
      if (this.editKind != null) this.commitEdit();
      ProfileManager.saveActive();
      this.field_22787.method_1507(this.parent);
   }
}
