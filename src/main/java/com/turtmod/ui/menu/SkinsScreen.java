package com.turtmod.ui.menu;

import com.turtmod.cosmetics.CapeService;
import com.turtmod.cosmetics.CapeTextureCache;
import com.turtmod.cosmetics.CosmeticManager;
import com.turtmod.cosmetics.PresetStore;
import com.turtmod.cosmetics.SkinFetcher;
import com.turtmod.cosmetics.SkinPreset;
import com.turtmod.cosmetics.skin.SkinLoader;
import com.turtmod.utils.TurtAsync;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.class_10055;
import net.minecraft.class_10799;
import net.minecraft.class_11905;
import net.minecraft.class_11908;
import net.minecraft.class_11909;
import net.minecraft.class_12079;
import net.minecraft.class_156;
import net.minecraft.class_2561;
import net.minecraft.class_2960;
import net.minecraft.class_327;
import net.minecraft.class_332;
import net.minecraft.class_437;
import net.minecraft.class_7920;
import net.minecraft.class_8685;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Skin presets in the TurtMod menu style: presets as rows on the left, the selected preset's live 3D
 * preview and every setting on the right (name, model, skin source, cape), plus Apply to your account.
 */
public class SkinsScreen extends com.turtmod.ui.kit.ScaledScreen {
   private enum Field { NONE, SEARCH, NAME, IGN }

   private final class_437 parent;
   private List<SkinPreset> presets = new ArrayList<>();
   private final List<SkinPreset> shown = new ArrayList<>();
   private SkinPreset sel;
   private List<CapeService.Cape> capes = new ArrayList<>();
   private boolean capesLoading;
   private final List<Hit> hits = new ArrayList<>();
   private Field focus = Field.NONE;
   private String search = "", ign = "";
   private float yaw = 200f, pitch = 0f;
   private boolean dragModel;
   private float listScroll, listTarget, listMax, paneScroll, paneTarget, paneMax;
   private float open;
   private long lastNs = System.nanoTime();
   private float time;
   private String status;
   private long statusAt;
   private long deleteArmedAt = -1;
   private float px, py, pw, ph;

   private record Hit(String kind, float x, float y, float w, float h, Object payload) {
      boolean in(double mx, double my) {
         return mx >= x && mx < x + w && my >= y && my < y + h;
      }
   }

   public SkinsScreen(class_437 parent) {
      super(class_2561.method_43470("Skins"));
      this.parent = parent;
   }

   @Override
   protected void method_25426() {
      // init also runs on every window resize: only read presets / fetch capes the first time
      if (!this.loadedOnce) {
         this.loadedOnce = true;
         this.presets = PresetStore.load();
         this.loadCapes();
      }
      this.filter();
      if (this.sel == null && !this.presets.isEmpty()) this.sel = this.presets.get(0);
   }

   private boolean loadedOnce;

   private void filter() {
      this.shown.clear();
      String q = this.search.trim().toLowerCase(Locale.ROOT);
      for (SkinPreset p : this.presets) {
         if (q.isEmpty() || (p.name != null && p.name.toLowerCase(Locale.ROOT).contains(q))) this.shown.add(p);
      }
   }

   private void loadCapes() {
      if (this.capesLoading) return;
      this.capesLoading = true;
      TurtAsync.NET.execute(() -> {
         List<CapeService.Cape> owned = null;
         try {
            owned = CapeService.fetchOwnedCapes();
         } catch (Throwable t) {
            com.turtmod.utils.TurtLogger.warning("Cape fetch failed: " + t);
         }
         List<CapeService.Cape> result = owned;
         net.minecraft.class_310.method_1551().execute(() -> {
            this.capesLoading = false;
            this.capes = result != null ? result : new ArrayList<>();
            if (result == null) say("Couldn't load your capes (offline or not a Microsoft account)");
         });
      });
   }

   private void say(String s) {
      this.status = s;
      this.statusAt = System.currentTimeMillis();
   }

   private void save() {
      PresetStore.save(this.presets);
   }

   // ------------------------------------------------------------------ actions

   private void newPreset() {
      SkinPreset p = new SkinPreset("Preset " + (this.presets.size() + 1));
      this.presets.add(p);
      this.sel = p;
      this.save();
      this.filter();
      this.focus = Field.NAME;
      this.say("New preset. Get a skin by username or drop a PNG here.");
   }

   private void apply(SkinPreset p) {
      if (p == null) return;
      if (p.skinFile == null && p.capeId == null) { this.say("This preset has no skin or cape yet."); return; }
      this.say("Applying " + p.name + "...");
      p.lastUsed = System.currentTimeMillis();
      this.save();
      final String skin = p.skinFile;
      final boolean slim = p.slim;
      final String capeId = p.capeId;
      TurtAsync.NET.execute(() -> {
         StringBuilder msg = new StringBuilder();
         if (skin != null) {
            CosmeticManager.UploadResult r = CosmeticManager.uploadSkinToMinecraftProfile(skin, slim);
            msg.append(r.success() ? "Skin set" : "Skin failed");
         }
         if (capeId != null) {
            boolean ok = CapeService.setActive(capeId);
            if (msg.length() > 0) msg.append(" · ");
            msg.append(ok ? "Cape set" : "Cape failed");
         }
         msg.append(" · rejoin to see it");
         this.field_22787.execute(() -> this.say(msg.toString()));
      });
   }

   private void fetchByName() {
      String clean = this.ign.trim().replaceAll("[^A-Za-z0-9_]", "");
      if (this.sel == null) { this.say("Make a preset first."); return; }
      if (clean.isEmpty() || clean.length() > 16) { this.say("Type a valid Minecraft username."); return; }
      this.say("Looking up " + clean + "...");
      SkinPreset target = this.sel;
      TurtAsync.NET.execute(() -> {
         byte[] png = SkinFetcher.fetchSkin(clean);
         this.field_22787.execute(() -> {
            if (png == null) { this.say("Could not find " + clean + "'s skin."); return; }
            try {
               Path dir = CosmeticManager.getSkinsDirectory();
               Files.createDirectories(dir);
               Path dest = dir.resolve(clean + ".png");
               Files.write(dest, png);
               target.skinFile = dest.toAbsolutePath().toString();
               this.save();
               this.say("Loaded " + clean + "'s skin.");
            } catch (Exception e) {
               this.say("Could not save that skin.");
            }
         });
      });
   }

   private void importPng(Path src) {
      if (this.sel == null) { this.say("Make a preset first."); return; }
      try {
         String name = src.getFileName().toString();
         if (!name.toLowerCase(Locale.ROOT).endsWith(".png")) { this.say("That isn't a PNG."); return; }
         Path dest = CosmeticManager.getSkinsDirectory().resolve(name);
         Files.createDirectories(dest.getParent());
         Files.copy(src, dest, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
         this.sel.skinFile = dest.toAbsolutePath().toString();
         this.save();
         this.say("Imported " + name);
      } catch (Exception e) {
         this.say("Import failed.");
      }
   }

   private void pickPng() {
      TurtAsync.IO.execute(() -> {
         String picked;
         try {
            org.lwjgl.PointerBuffer filters = org.lwjgl.system.MemoryUtil.memAllocPointer(1);
            java.nio.ByteBuffer png = org.lwjgl.system.MemoryUtil.memUTF8("*.png");
            filters.put(png);
            filters.flip();
            picked = org.lwjgl.util.tinyfd.TinyFileDialogs.tinyfd_openFileDialog("Select a skin PNG", "", filters, "PNG image (*.png)", false);
            org.lwjgl.system.MemoryUtil.memFree(filters);
            org.lwjgl.system.MemoryUtil.memFree(png);
         } catch (Throwable t) {
            this.field_22787.execute(() -> this.say("File picker unavailable, drag the PNG in instead."));
            return;
         }
         if (picked != null) {
            final String path = picked;
            this.field_22787.execute(() -> this.importPng(Paths.get(path)));
         }
      });
   }

   @Override
   public void method_29638(List<Path> files) {
      if (files != null) {
         for (Path p : files) {
            if (p.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".png")) {
               this.importPng(p);
               return;
            }
         }
      }
   }

   // ------------------------------------------------------------------ render

   @Override
   protected void renderScaled(class_332 ctx, int mx, int my, float delta) {
      com.turtmod.ui.shell.ShellTheme.refresh();   // follow the kit theme (and its fade)
      long now = System.nanoTime();
      float dt = Math.min((now - this.lastNs) / 1e9f, 0.1f);
      this.lastNs = now;
      this.time += dt;
      this.open = Paint.approach(this.open, 1f, dt, 14f);
      this.listScroll = Paint.approach(this.listScroll, this.listTarget, dt, 18f);
      this.paneScroll = Paint.approach(this.paneScroll, this.paneTarget, dt, 18f);
      if (!this.dragModel) this.yaw += dt * 22f;
      this.hits.clear();
      class_327 f = this.field_22793;

      int sw = this.field_22789, sh = this.field_22790;
      com.turtmod.ui.kit.Tokens t = com.turtmod.ui.kit.Tokens.cur();
      this.pw = com.turtmod.ui.kit.PanelSize.w(sw);
      this.ph = com.turtmod.ui.kit.PanelSize.h(sh);
      this.px = (sw - this.pw) / 2f;
      this.py = (sh - this.ph) / 2f + (1f - this.open) * 6f;
      com.turtmod.ui.kit.PixelBox.box(ctx, px, py, pw, ph, TurtMenuScreen.PANEL, TurtMenuScreen.LINE);

      // header: WARDROBE · search your skins · close
      com.turtmod.ui.kit.PixelBox.scute(ctx, px + 10, py + 9, 10, TurtMenuScreen.ACCENT);
      com.turtmod.ui.kit.Kit.drawHeading(ctx, f, "Wardrobe", px + 25, py + 10, 1, TurtMenuScreen.TEXT);
      float hw = com.turtmod.ui.kit.Kit.headingWidth(f, "Wardrobe", 1f);
      float listW = Math.max(150, Math.round(pw * 0.38f));
      this.field(ctx, px + 25 + hw + 10, py + 6, listW - (25 + hw + 10) - 4, 15, this.search, "Search your skins", Field.SEARCH, "f:search");
      float cx = px + pw - 21, cy = py + 6;
      com.turtmod.ui.kit.TurtButton.draw(ctx, f, "close", cx, cy, 15, 15, "×", com.turtmod.ui.kit.TurtButton.Variant.GHOST, com.turtmod.ui.kit.Kit.state(mx, my, cx, cy, 15, 15, true));
      this.hits.add(new Hit("close", cx, cy, 15, 15, null));
      Paint.rect(ctx, px + 1, py + 27, pw - 2, 1, TurtMenuScreen.LINE);

      float bodyY = py + 28, bodyH = ph - 29;
      this.drawList(ctx, mx, my, px, bodyY, listW, bodyH);
      this.drawStage(ctx, mx, my, px + listW, bodyY, pw - listW, bodyH, t);
   }

   /** Left column: your skins as head tiles (favourites first), then a tile to add a new one. */
   private void drawList(class_332 ctx, int mx, int my, float x, float y, float w, float h) {
      class_327 f = this.field_22793;
      com.turtmod.ui.kit.Kit.drawHeading(ctx, f, "Skins", x + 10, y + 7, 1, TurtMenuScreen.MUTED);
      Paint.uiTextScaled(ctx, f, String.valueOf(this.presets.size()), x + 12 + com.turtmod.ui.kit.Kit.headingWidth(f, "Skins", 1f), y + 7.5f, 0.75f, TurtMenuScreen.FAINT);
      String so = this.recentFirst ? "Recent" : "Starred";
      float soW = Paint.uiWidth(f, so) * Paint.eff(0.75f) + 12;
      com.turtmod.ui.kit.TurtButton.chip(ctx, f, x + w - 8 - (Paint.uiWidth(f, "Folder") + 12) - 4 - soW, y + 4, soW, 14, so, this.recentFirst, mx, my, 0.75f);
      this.hits.add(new Hit("sort", x + w - 8 - (Paint.uiWidth(f, "Folder") + 12) - 4 - soW, y + 4, soW, 14, null));
      if (mx >= x + w - 8 - (Paint.uiWidth(f, "Folder") + 12) - 4 - soW && mx < x + w - 8 - (Paint.uiWidth(f, "Folder") + 12) - 4 && my >= y + 4 && my < y + 18)
         this.say0(this.recentFirst ? "Sorted by last used (your skin history). Click: starred first" : "Starred first. Click: last used first (history)");
      float fbW = Paint.uiWidth(f, "Folder") + 12;
      this.button(ctx, mx, my, x + w - 8 - fbW, y + 3, "Folder", "folder", TurtMenuScreen.SURFACE, TurtMenuScreen.TEXT);
      float gy = y + 22, gh = h - 22;
      ctx.method_44379((int) x, (int) gy, (int) (x + w), (int) (y + h));
      List<SkinPreset> order = new ArrayList<>(this.shown);
      if (this.recentFirst) order.sort((a, b) -> Long.compare(b.lastUsed, a.lastUsed));
      else order.sort((a, b) -> Boolean.compare(b.favourite, a.favourite));
      float rh = 34, cy = gy + 2 - this.listScroll, cw = w - 16;
      for (int k = 0; k <= order.size(); k++) {
         float cx0 = x + 8;
         boolean vis = cy + rh > gy && cy < y + h;
         boolean hov = vis && mx >= cx0 && mx < cx0 + cw && my >= Math.max(cy, gy) && my < cy + rh && my < y + h;
         if (k == order.size()) {   // add card
            com.turtmod.ui.kit.PixelBox.box(ctx, cx0, cy, cw, rh - 4, hov ? TurtMenuScreen.SURFACE_2 : 0, hov ? TurtMenuScreen.ACCENT : TurtMenuScreen.LINE);
            com.turtmod.ui.shell.ShellIcons.draw(ctx, com.turtmod.ui.shell.ShellIcons.PLUS, cx0 + 10, cy + (rh - 4) / 2f - 5, 10, hov ? TurtMenuScreen.ACCENT : TurtMenuScreen.MUTED);
            Paint.uiText(ctx, f, "New skin", cx0 + 28, cy + (rh - 4) / 2f - 4, hov ? TurtMenuScreen.TEXT : TurtMenuScreen.MUTED);
            if (vis) this.hits.add(new Hit("new", cx0, Math.max(cy, gy), cw, rh - 4, null));
            cy += rh;
            break;
         }
         SkinPreset p = order.get(k);
         boolean on = p == this.sel;
         com.turtmod.ui.kit.PixelBox.box(ctx, cx0, cy, cw, rh - 4, on ? Paint.mix(TurtMenuScreen.SURFACE, TurtMenuScreen.ACCENT, 0.18f) : hov ? TurtMenuScreen.SURFACE_2 : TurtMenuScreen.SURFACE,
            on ? TurtMenuScreen.ACCENT : TurtMenuScreen.LINE);
         // 3D bust: the model drawn big, clipped to the card's left square (head and shoulders)
         class_2960 tex = p.skinFile != null ? SkinLoader.getTexture(Paths.get(p.skinFile)) : null;
         float bw = rh - 6;
         if (tex != null && vis) {
            this.drawBust(ctx, tex, p.slim, cx0 + 3, cy + 2, bw - 3, rh - 8);   // inside the border
         }
         float tx = cx0 + bw + 6;
         Paint.uiText(ctx, f, Paint.uiFit(f, p.name == null ? "Skin" : p.name, cw - bw - 24, 1f), tx, cy + 5, on ? TurtMenuScreen.TEXT : TurtMenuScreen.MUTED);
         String sub = (p.slim ? "Slim" : "Wide") + " · " + (p.capeName != null ? p.capeName : "no cape") + (p.skinFile == null ? " · no skin" : "");
         Paint.uiTextScaled(ctx, f, Paint.uiFit(f, sub, (cw - bw - 24) / Paint.eff(0.72f), 1f), tx, cy + 17, 0.72f, TurtMenuScreen.FAINT);
         if (vis) this.hits.add(new Hit("row", cx0, Math.max(cy, gy), cw, rh - 4, p));
         if (hov && vis && tex != null) com.turtmod.ui.pet.TurtPet.INSTANCE.tryOn(tex, p.slim);   // the pet tries it on
         if (p.favourite || hov) {
            float sx = cx0 + cw - 13, sy = cy + 4;
            boolean sh2 = hov && mx >= sx - 1 && my < sy + 11;
            com.turtmod.ui.shell.ShellIcons.draw(ctx, p.favourite ? com.turtmod.ui.shell.ShellIcons.STAR : com.turtmod.ui.shell.ShellIcons.STAR_OUT, sx, sy, 9,
               p.favourite ? 0xFFF2C14E : sh2 ? TurtMenuScreen.TEXT : TurtMenuScreen.FAINT);
            if (vis && sy >= gy) this.hits.add(new Hit("fav", sx - 2, sy - 2, 13, 13, p));
         }
         cy += rh;
      }
      float contentH = cy + this.listScroll - gy + 2;
      this.listMax = Math.max(0, contentH - gh);
      this.listTarget = Math.max(0, Math.min(this.listTarget, this.listMax));
      this.hits.add(new Hit("listArea", x, gy, w, gh, null));
      ctx.method_44380();
   }

   private boolean capesOpen;
   private boolean recentFirst;

   /** Right: the model on a turtle-shell turntable, its name above, tools either side, Apply underneath. */
   private void drawStage(class_332 ctx, int mx, int my, float x, float y, float w, float h, com.turtmod.ui.kit.Tokens t) {
      class_327 f = this.field_22793;
      com.turtmod.ui.kit.PixelBox.shape(ctx, x, y, w - 1, h - 1, 0, Paint.alpha(t.well, 0.55f));
      Paint.rect(ctx, x, y, 1, h, TurtMenuScreen.LINE);
      // top: copy any player's skin
      float getW = Paint.uiWidth(f, "Get") + 14, fw = Math.min(220, w - 40 - getW);
      float fx = x + (w - fw - getW - 4) / 2f;
      this.field(ctx, fx, y + 8, fw, 15, this.ign, "Copy a player's skin: type a name", Field.IGN, "f:ign");
      this.button(ctx, mx, my, fx + fw + 4, y + 8, "Get", "fetch", TurtMenuScreen.SURFACE_2, TurtMenuScreen.TEXT);
      SkinPreset p = this.sel;
      if (p == null) {
         String msg = this.presets.isEmpty() ? "Make your first skin: click New skin" : "Pick a skin on the left";
         Paint.uiText(ctx, f, msg, x + w / 2f - Paint.uiWidth(f, msg) / 2f, y + h / 2f - 4, TurtMenuScreen.MUTED);
         this.status(ctx, f, x, y + h - 14, w);
         return;
      }
      float applyH = 22, applyW = Math.min(170, w - 80);
      float applyY = y + h - applyH - 20;
      float stageTop = y + 44, feet = applyY - 16;
      float scale = Math.max(26, Math.min(70, (feet - stageTop) / 2.1f));
      float mcx = x + w / 2f;
      // name tag (click to rename)
      if (this.focus == Field.NAME) {
         this.field(ctx, mcx - 60, stageTop - 16, 120, 14, p.name == null ? "" : p.name, "Skin name", Field.NAME, "f:name");
      } else {
         String nm = p.name == null ? "Skin" : p.name;
         float nw = Paint.uiWidth(f, nm) + 10;
         boolean nh = mx >= mcx - nw / 2f && mx < mcx + nw / 2f && my >= stageTop - 16 && my < stageTop - 2;
         com.turtmod.ui.kit.PixelBox.box(ctx, mcx - nw / 2f, stageTop - 16, nw, 14, Paint.alpha(0xFF000000, 0.35f), nh ? TurtMenuScreen.ACCENT : 0);
         Paint.uiText(ctx, f, nm, mcx - Paint.uiWidth(f, nm) / 2f, stageTop - 13, TurtMenuScreen.TEXT);
         this.hits.add(new Hit("f:name", mcx - nw / 2f, stageTop - 16, nw, 14, null));
         if (nh) this.say0("Click to rename");
      }
      // turntable: a flat pixel ellipse of shell plates under the feet
      float rr = scale * 0.95f;
      for (int i = 0; i < 5; i++) {
         float yy = feet - 3 + i, k = 1f - Math.abs(i - 2) / 2.6f;
         float hw = rr * (float) Math.sqrt(Math.max(0, k));
         int col = i == 0 || i == 4 ? Paint.mix(TurtMenuScreen.ACCENT, t.well, 0.35f) : Paint.mix(t.well, TurtMenuScreen.ACCENT, 0.28f);
         Paint.rect(ctx, Math.round(mcx - hw), yy, Math.round(hw * 2), 1, col);
      }
      class_2960 skin = p.skinFile != null ? SkinLoader.getTexture(Paths.get(p.skinFile)) : null;
      if (skin != null) {
         this.drawModel(ctx, skin, p.slim, this.capeTexture(p.capeId), mcx, feet, scale);
      } else {
         com.turtmod.ui.kit.PixelBox.scute(ctx, mcx - 14, feet - scale - 14, 28, Paint.mix(t.well, TurtMenuScreen.ACCENT, 0.2f));
         String m = "No skin yet: get one by name or drop a PNG";
         Paint.uiTextScaled(ctx, f, m, mcx - Paint.uiWidth(f, m) * Paint.eff(0.375f), feet - scale + 22, 0.75f, TurtMenuScreen.MUTED);
      }
      this.hits.add(new Hit("stage", mcx - scale * 1.4f, stageTop, scale * 2.8f, feet - stageTop + 6, null));
      // tools either side of the model
      float bs = 20, lx = x + 10, rx = x + w - 10 - bs, by0 = stageTop + 6;
      this.tool(ctx, mx, my, lx, by0, bs, p.slim ? "Slim" : "Wide", "arms", false, p.slim ? "Arms: Slim (3 px), click for Wide" : "Arms: Wide (4 px), click for Slim");
      this.tool(ctx, mx, my, lx, by0 + bs + 6, bs, null, "capes", this.capesOpen, "Cape", com.turtmod.ui.shell.ShellIcons.HANGER);
      String pn = switch (this.pose) { case STAND -> "Stand"; case WALK -> "Walk"; case RUN -> "Run"; case SNEAK -> "Sneak"; };
      this.tool(ctx, mx, my, lx, by0 + 2 * (bs + 6), bs, pn, "pose", false, "Pose: " + pn + " (click for the next)");
      // armour round the turntable: click a piece to hide it on your player (only you see that)
      boolean[] hide = com.turtmod.TurtModClient.getConfig().hud.hideArmor;
      net.minecraft.class_746 pl = this.field_22787.field_1724;
      net.minecraft.class_1304[] slots = {net.minecraft.class_1304.field_6169, net.minecraft.class_1304.field_6174, net.minecraft.class_1304.field_6172, net.minecraft.class_1304.field_6166};
      String[] fallback = {"iron_helmet", "iron_chestplate", "iron_leggings", "iron_boots"};
      String[] names = {"helmet", "chestplate", "leggings", "boots"};
      float ringW = scale * 0.95f;
      for (int i = 0; i < 4; i++) {
         float ax2 = i < 2 ? mcx - ringW - 26 - (1 - i) * 22 : mcx + ringW + 6 + (i - 2) * 22;
         float ay = feet - 16;
         net.minecraft.class_1799 st = pl != null ? pl.method_6118(slots[i]) : net.minecraft.class_1799.field_8037;
         boolean has = !st.method_7960();
         boolean hid = hide != null && hide[i];
         boolean ah = mx >= ax2 && mx < ax2 + 20 && my >= ay && my < ay + 20;
         com.turtmod.ui.kit.PixelBox.box(ctx, ax2, ay, 20, 20, ah ? TurtMenuScreen.SURFACE_2 : Paint.alpha(t.well, 0.8f), hid ? TurtMenuScreen.DANGER : ah ? TurtMenuScreen.ACCENT : TurtMenuScreen.LINE);
         if (has) com.turtmod.ui.kit.ItemIcon.draw(ctx, st, ax2 + 2, ay + 2, 16);
         else com.turtmod.ui.kit.ItemIcon.draw(ctx, fallback[i], ax2 + 2, ay + 2, 16);
         if (!has || hid) com.turtmod.ui.kit.PixelBox.shape(ctx, ax2 + 1, ay + 1, 18, 18, 1, Paint.alpha(t.well, 0.6f));
         if (hid) for (int d = 0; d < 14; d++) Paint.rect(ctx, ax2 + 3 + d, ay + 3 + d, 1, 1, TurtMenuScreen.DANGER);   // strike-through
         if (ah) this.say0(hid ? "Hidden: click to show your " + names[i] + " again" : "Click to hide your " + names[i] + " (only on your screen)");
         this.hits.add(new Hit("armor", ax2, ay, 20, 20, i));
      }
      this.tool(ctx, mx, my, rx, by0, bs, null, "import", false, "Import a PNG (or drop one anywhere)", com.turtmod.ui.shell.ShellIcons.IMAGE);
      boolean armed = this.deleteArmedAt > 0 && System.currentTimeMillis() - this.deleteArmedAt < 3000;
      this.tool(ctx, mx, my, rx, by0 + bs + 6, bs, null, "delete", armed, armed ? "Click again to delete" : "Delete this skin", com.turtmod.ui.shell.ShellIcons.CLOSE);
      // cape strip (from the Cape tool)
      if (this.capesOpen) {
         // wrapping grid (every owned cape shows): grows upward from the Apply row, tiles shrink to fit
         int count = 1 + this.capes.size();
         float gap = 4, maxW = w - 32, topLimit = y + 46, bottom = applyY - 12;
         float tw = 26, th = 40;
         int cols, rows;
         while (true) {
            cols = Math.max(1, (int)((maxW + gap) / (tw + gap)));
            rows = (count + cols - 1) / cols;
            if (bottom - rows * (th + gap) - 6 >= topLimit || tw <= 13) break;
            tw -= 1; th = tw * 40f / 26f;
         }
         int used = Math.min(cols, count);
         float stripW = used * (tw + gap) - gap + 12, stripH = rows * (th + gap) - gap + 12;
         float sx = x + (w - stripW) / 2f, sy = bottom - stripH;
         com.turtmod.ui.kit.PixelBox.box(ctx, sx, sy, stripW, stripH, TurtMenuScreen.PANEL, TurtMenuScreen.LINE);
         for (int i = 0; i < count; i++) {
            float tx = sx + 6 + (i % cols) * (tw + gap), ty = sy + 6 + (i / cols) * (th + gap);
            if (i == 0) this.capeTile(ctx, mx, my, tx, ty, tw, th, null, p.capeId == null);
            else { CapeService.Cape c = this.capes.get(i - 1); this.capeTile(ctx, mx, my, tx, ty, tw, th, c, c.id.equals(p.capeId)); }
         }
         if (this.capesLoading) Paint.uiTextScaled(ctx, f, "Loading your capes...", sx + tw + 14, sy + 6 + th / 2f - 3, 0.72f, TurtMenuScreen.FAINT);
         else {   // how many Mojang sent back, so a missing cape is easy to tell apart from a drawing problem
            String cnt = this.capes.size() + (this.capes.size() == 1 ? " cape" : " capes") + " from Mojang  ·  ";
            float cw = Paint.uiWidth(f, cnt) * Paint.eff(0.6f), rw = Paint.uiWidth(f, "Refresh") * Paint.eff(0.6f), clx = sx + stripW / 2f - (cw + rw) / 2f, cly = sy - 9;
            boolean rh = mx >= clx + cw && mx < clx + cw + rw && my >= cly - 2 && my < cly + 7;
            Paint.uiTextScaled(ctx, f, cnt, clx, cly, 0.6f, TurtMenuScreen.FAINT);
            Paint.uiTextScaled(ctx, f, "Refresh", clx + cw, cly, 0.6f, rh ? TurtMenuScreen.TEXT : TurtMenuScreen.ACCENT);
            this.hits.add(new Hit("capesRefresh", clx + cw, cly - 2, rw, 9, null));
         }
      }
      // Apply
      String cur = com.turtmod.TurtModClient.getConfig().hud.localSkinFile;
      boolean wornLocal = cur != null && cur.equals(p.skinFile);
      String lt = wornLocal ? "Stop" : "Only me";
      float lw = Paint.uiWidth(f, lt) + 18, gap = 4;
      float ax = mcx - (applyW + gap + lw) / 2f;
      com.turtmod.ui.kit.TurtButton.draw(ctx, f, "apply", ax, applyY, applyW, applyH, "Apply to my account", com.turtmod.ui.kit.TurtButton.Variant.PRIMARY,
         com.turtmod.ui.kit.Kit.state(mx, my, ax, applyY, applyW, applyH, true));
      this.hits.add(new Hit("apply", ax, applyY, applyW, applyH, null));
      float lx2 = ax + applyW + gap;
      com.turtmod.ui.kit.Kit.State ls = com.turtmod.ui.kit.Kit.state(mx, my, lx2, applyY, lw, applyH, p.skinFile != null || wornLocal);
      com.turtmod.ui.kit.TurtButton.draw(ctx, f, "local", lx2, applyY, lw, applyH, lt, com.turtmod.ui.kit.TurtButton.Variant.SECONDARY, ls);
      if (ls.hover()) this.say0(wornLocal ? "Go back to your real skin" : "Wear it right now, only on your screen (no rejoin, others don't see it)");
      this.hits.add(new Hit("local", lx2, applyY, lw, applyH, null));
      this.status(ctx, f, x, y + h - 14, w);
   }

   private String hint;

   private void say0(String s) {
      this.hint = s;
   }

   /** Bottom line of the stage: the last message, else what you're hovering, else the rejoin note. */
   private void status(class_332 ctx, class_327 f, float x, float y, float w) {
      boolean showStatus = this.status != null && System.currentTimeMillis() - this.statusAt < 4000;
      String s = showStatus ? this.status : this.hint != null ? this.hint : "Other players see a new skin after you rejoin";
      this.hint = null;
      s = Paint.uiFit(f, s, (w - 16) / Paint.eff(0.75f), 1f);
      Paint.uiTextScaled(ctx, f, s, x + w / 2f - Paint.uiWidth(f, s) * Paint.eff(0.375f), y, 0.75f, showStatus ? TurtMenuScreen.ACCENT : TurtMenuScreen.FAINT);
   }

   /** A square tool button beside the model: an icon (or short text), its name as the hint while hovered. */
   private void tool(class_332 ctx, int mx, int my, float x, float y, float s, String text, String kind, boolean on, String tip, String[]... icon) {
      class_327 f = this.field_22793;
      com.turtmod.ui.kit.Kit.State st = com.turtmod.ui.kit.Kit.state(mx, my, x, y, s, s, true);
      com.turtmod.ui.kit.Tokens t = com.turtmod.ui.kit.Tokens.cur();
      float faceY = com.turtmod.ui.kit.PixelBox.pressable(ctx, x, y, s, s, on ? t.accent : t.raised, on ? 0 : t.line, st);
      int ink = on ? t.accentInk : st.hover() ? t.text : t.muted;
      if (icon.length > 0) com.turtmod.ui.shell.ShellIcons.draw(ctx, icon[0], x + (s - 10) / 2f, faceY + (s - 2 - 10) / 2f, 10, ink);
      else Paint.uiTextScaled(ctx, f, text, x + s / 2f - Paint.uiWidth(f, text) * Paint.eff(0.3f), faceY + (s - 2) / 2f - 2.5f, 0.6f, ink);
      if (st.hover()) this.say0(tip);
      this.hits.add(new Hit(kind, x, y, s, s, null));
   }

   private void field(class_332 ctx, float x, float y, float w, float h, String value, String placeholder, Field which, String kind) {
      class_327 f = this.field_22793;
      boolean focused = this.focus == which;
      com.turtmod.ui.kit.PixelBox.round(ctx, x, y, w, h, 5, focused ? Paint.mix(TurtMenuScreen.SURFACE, TurtMenuScreen.ACCENT, 0.16f) : TurtMenuScreen.SURFACE);
      if (focused) com.turtmod.ui.kit.PixelBox.round(ctx, x, y + h - 1, w, 1, 0, TurtMenuScreen.ACCENT);
      String shown = value.isEmpty() && !focused ? placeholder : value + (focused && (this.time % 1f) < 0.5f ? "_" : "");
      Paint.uiText(ctx, f, Paint.uiFit(f, shown, w - 12, 1f), x + 6, y + (h - 8) / 2f, value.isEmpty() && !focused ? TurtMenuScreen.FAINT : TurtMenuScreen.TEXT);
      this.hits.add(new Hit(kind, x, y, w, h, null));
   }

   private void segment(class_332 ctx, int mx, int my, float x, float y, float w, String label, boolean on, String kind) {
      class_327 f = this.field_22793;
      boolean hov = mx >= x && mx < x + w && my >= y && my < y + 16;
      com.turtmod.ui.kit.TurtButton.chip(ctx, f, x + 1, y, w - 2, 16, label, on, mx, my, 1f);
      this.hits.add(new Hit(kind, x, y, w, 16, null));
   }

   /** One cape as a picture: the front face of the real cape texture (64x32, face at 1,1 size 10x16). */
   private float capeTile(class_332 ctx, int mx, int my, float x, float y, float w, float h, CapeService.Cape cape, boolean on) {
      class_327 f = this.field_22793;
      boolean hov = mx >= x && mx < x + w && my >= y && my < y + h;
      com.turtmod.ui.kit.PixelBox.round(ctx, x, y, w, h, 5, on ? Paint.mix(TurtMenuScreen.SURFACE, TurtMenuScreen.ACCENT, 0.32f) : (hov ? TurtMenuScreen.SURFACE_2 : TurtMenuScreen.SURFACE));
      if (on) {   // accent outline on the picked one
         com.turtmod.ui.kit.PixelBox.round(ctx, x, y, w, 1, 0, TurtMenuScreen.ACCENT);
         com.turtmod.ui.kit.PixelBox.round(ctx, x, y + h - 1, w, 1, 0, TurtMenuScreen.ACCENT);
         com.turtmod.ui.kit.PixelBox.round(ctx, x, y, 1, h, 0, TurtMenuScreen.ACCENT);
         com.turtmod.ui.kit.PixelBox.round(ctx, x + w - 1, y, 1, h, 0, TurtMenuScreen.ACCENT);
      }
      int ph = Math.max(8, Math.round(h * 24f / 40f)), pw = Math.max(5, Math.round(ph * 15f / 24f)), px = Math.round(x + (w - pw) / 2f), py = Math.round(y + h * 0.1f);
      class_2960 tex = cape == null || cape.url == null ? null : CapeTextureCache.get(cape.url).id;
      if (tex != null) {
         ctx.method_25293(net.minecraft.class_10799.field_56883, tex, px, py, 1f, 1f, pw, ph, 10, 16, 64, 32, -1);
      } else {   // "None": an empty outline where a cape would be
         com.turtmod.ui.kit.PixelBox.round(ctx, px, py, pw, ph, 2, 0x22FFFFFF);
         com.turtmod.ui.shell.ShellIcons.draw(ctx, com.turtmod.ui.shell.ShellIcons.CLOSE, (px + pw / 2f - 2.5f) - 1, (py + ph / 2f - 3) - 0.5f, 7, TurtMenuScreen.FAINT);
      }
      String label = cape == null ? "None" : cape.alias != null ? cape.alias : "Cape";
      label = Paint.uiFit(f, label, (w - 2) / Paint.eff(0.55f), 1f);
      Paint.uiTextScaled(ctx, f, label, x + w / 2f - Paint.uiWidth(f, label) * Paint.eff(0.275f), y + h - 9, 0.55f, on ? TurtMenuScreen.TEXT : TurtMenuScreen.MUTED);
      this.hits.add(new Hit("cape", x, y, w, h, cape == null ? "" : cape));
      return x + w + 5;
   }

   private float chip(class_332 ctx, int mx, int my, float x, float y, String label, boolean on, CapeService.Cape cape, float maxX) {
      class_327 f = this.field_22793;
      float w = Paint.uiWidth(f, label) + 12;
      boolean hov = mx >= x && mx < x + w && my >= y && my < y + 13;
      com.turtmod.ui.kit.TurtButton.chip(ctx, f, x, y, w, 13, label, on, mx, my, 1f);
      this.hits.add(new Hit("cape", x, y, w, 13, cape == null ? "" : cape));
      return x + w + 4;
   }

   private void button(class_332 ctx, int mx, int my, float x, float y, String label, String kind, int fill, int text) {
      float w = Paint.uiWidth(this.field_22793, label) + 14;
      boolean hov = mx >= x && mx < x + w && my >= y && my < y + 15;
      com.turtmod.ui.kit.TurtButton.legacy(ctx, this.field_22793, x, y, w, 15, label, fill, mx, my, 1f);
      this.hits.add(new Hit(kind, x, y, w, 15, null));
   }

   private class_2960 capeTexture(String capeId) {
      if (capeId == null) return null;
      for (CapeService.Cape c : this.capes) {
         if (capeId.equals(c.id) && c.url != null) return CapeTextureCache.get(c.url).id;
      }
      return null;
   }

   /** Player model with the preset's skin/model/cape, feet at (cx, feetY), facing {@link #yaw}. */
   private void drawModel(class_332 ctx, class_2960 skin, boolean slim, class_2960 cape, float cx, float feetY, float scale) {
      this.drawModel(ctx, skin, slim, cape, cx, feetY, scale, this.yaw, this.pose, true);
   }

   /** Head and shoulders: the rect shows only the top of the model (the rect's centre = model height {@code at}). */
   void drawBust(class_332 ctx, class_2960 skin, boolean slim, float x, float y, float w, float h) {
      class_8685 textures = new class_8685(new class_12079.class_12080(skin, "turtmod_skin"), null, null,
         slim ? class_7920.field_41122 : class_7920.field_41123, true);
      class_10055 st = new class_10055();
      st.field_53520 = textures;
      st.field_53329 = 0.6F;
      st.field_53330 = 1.8F;
      st.field_61820 = 15728880;
      st.field_61823.clear();
      st.field_53453 = 1.0F;
      st.field_53454 = 1.0F;
      st.field_53446 = 200f;
      // 1.2 model units tall: top of the hat (~2.0) down to the waist (~0.85), centred on the neck
      float scale = h / 1.2f;
      com.turtmod.ui.menu.Paint.entity(ctx, st, scale, new Vector3f(0F, 1.45F, 0F), new Quaternionf().rotateZ((float) Math.PI), null,
         Math.round(x), Math.round(y), Math.round(x + w), Math.round(y + h));
   }

   /** Preview poses (Pose tool). */
   enum Pose { STAND, WALK, RUN, SNEAK }

   private Pose pose = Pose.STAND;

   void drawModel(class_332 ctx, class_2960 skin, boolean slim, class_2960 cape, float cx, float feetY, float scale,
                          float yaw, Pose pose, boolean armour) {
      class_12079.class_12081 capeTex = cape == null ? null : new class_12079.class_12080(cape, "turtmod_cape");
      class_8685 textures = new class_8685(new class_12079.class_12080(skin, "turtmod_skin"), capeTex, null,
         slim ? class_7920.field_41122 : class_7920.field_41123, true);
      class_10055 st = new class_10055();
      st.field_53520 = textures;
      st.field_53329 = 0.6F;
      st.field_53330 = 1.8F;
      st.field_61820 = 15728880;
      st.field_61821 = 0;
      st.field_61823.clear();
      st.field_53453 = 1.0F;
      st.field_53454 = 1.0F;
      st.field_53446 = yaw;
      if (pose == Pose.WALK || pose == Pose.RUN) {   // limb swing: position grows with time, amount = how far
         float speed = pose == Pose.RUN ? 1f : 0.55f;
         st.field_53450 = this.time * (pose == Pose.RUN ? 9f : 5f);
         st.field_53451 = speed;
      }
      if (pose == Pose.SNEAK) st.field_53410 = true;
      if (armour) {   // wear what you have on (minus the pieces you hid), so the preview matches the game
         net.minecraft.class_746 pl = this.field_22787.field_1724;
         boolean[] hide = com.turtmod.TurtModClient.getConfig().hud.hideArmor;
         if (pl != null) {
            net.minecraft.class_1304[] slots = {net.minecraft.class_1304.field_6169, net.minecraft.class_1304.field_6174, net.minecraft.class_1304.field_6172, net.minecraft.class_1304.field_6166};
            net.minecraft.class_1799[] got = new net.minecraft.class_1799[4];
            for (int i = 0; i < 4; i++) got[i] = hide != null && hide[i] ? net.minecraft.class_1799.field_8037 : pl.method_6118(slots[i]).method_7972();
            st.field_55309 = got[0];
            st.field_53418 = got[1];
            st.field_53419 = got[2];
            st.field_53420 = got[3];
         }
      }
      st.field_53447 = 0F;
      st.field_53448 = 0F;
      Quaternionf rot = new Quaternionf().rotateZ((float) Math.PI);
      Quaternionf orbit = null;
      if (this.pitch != 0f) {
         Quaternionf tilt = new Quaternionf().rotateX(this.pitch);
         rot.mul(tilt);
         orbit = new Quaternionf(tilt).conjugate();
      }
      com.turtmod.ui.menu.Paint.entity(ctx, st, scale, new Vector3f(0F, 1.0625F, 0F), rot, orbit,
         Math.round(cx - scale * 1.4f), Math.round(feetY - 2.05f * scale), Math.round(cx + scale * 1.4f), Math.round(feetY));
   }

   // ------------------------------------------------------------------ input

   @Override
   protected boolean clickScaled(class_11909 click, boolean doubled) {
      double mx = click.comp_4798(), my = click.comp_4799();
      Field before = this.focus;
      this.focus = Field.NONE;
      for (int i = this.hits.size() - 1; i >= 0; i--) {
         Hit h = this.hits.get(i);
         if (!h.in(mx, my)) continue;
         SkinPreset p = this.sel;
         switch (h.kind()) {
            case "close" -> this.method_25419();
            case "f:search" -> this.focus = Field.SEARCH;
            case "f:name" -> this.focus = Field.NAME;
            case "f:ign" -> this.focus = Field.IGN;
            case "row" -> { this.sel = (SkinPreset) h.payload(); this.paneTarget = 0; this.deleteArmedAt = -1; }
            case "stage" -> this.dragModel = true;
            case "classic" -> { if (p != null) { p.slim = false; this.save(); } }
            case "arms" -> { if (p != null) { p.slim = !p.slim; this.save(); } }
            case "capes" -> this.capesOpen = !this.capesOpen;
            case "capesRefresh" -> this.loadCapes();
            case "local" -> {
               var hc = com.turtmod.TurtModClient.getConfig().hud;
               if (p != null && hc.localSkinFile != null && hc.localSkinFile.equals(p.skinFile)) { hc.localSkinFile = null; this.say("Back to your real skin"); }
               else if (p != null && p.skinFile != null) { hc.localSkinFile = p.skinFile; hc.localSkinSlim = p.slim; p.lastUsed = System.currentTimeMillis(); this.save(); this.say("Wearing " + p.name + " (only you see it)"); }
               com.turtmod.config.ConfigManager.save(com.turtmod.TurtModClient.getConfig());
            }
            case "sort" -> { this.recentFirst = !this.recentFirst; }
            case "pose" -> this.pose = Pose.values()[(this.pose.ordinal() + 1) % Pose.values().length];
            case "armor" -> {
               boolean[] hd = com.turtmod.TurtModClient.getConfig().hud.hideArmor;
               int ai = (Integer) h.payload();
               hd[ai] = !hd[ai];
               com.turtmod.config.ConfigManager.save(com.turtmod.TurtModClient.getConfig());
               return true;
            }
            case "fav" -> { SkinPreset fp = (SkinPreset) h.payload(); fp.favourite = !fp.favourite; this.save(); return true; }
            case "slim" -> { if (p != null) { p.slim = true; this.save(); } }
            case "fetch" -> this.fetchByName();
            case "import" -> this.pickPng();
            case "cape" -> {
               if (p != null) {
                  if (h.payload() instanceof CapeService.Cape c) { p.capeId = c.id; p.capeName = c.alias; }
                  else { p.capeId = null; p.capeName = null; }
                  this.save();
               }
            }
            case "apply" -> this.apply(p);
            case "delete" -> {
               long now = System.currentTimeMillis();
               if (p != null && this.deleteArmedAt > 0 && now - this.deleteArmedAt < 3000) {
                  this.presets.remove(p);
                  this.sel = this.presets.isEmpty() ? null : this.presets.get(0);
                  this.deleteArmedAt = -1;
                  this.save();
                  this.filter();
                  this.say("Preset deleted.");
               } else {
                  this.deleteArmedAt = now;
               }
            }
            case "new" -> this.newPreset();
            case "folder" -> {
               try {
                  Path dir = CosmeticManager.getSkinsDirectory();
                  Files.createDirectories(dir);
                  class_156.method_668().method_672(dir.toFile());
               } catch (Exception e) {
                  this.say("Could not open the skins folder.");
               }
            }
            default -> {
               continue;
            }
         }
         if (before == Field.NAME && this.focus != Field.NAME) this.save();
         return true;
      }
      if (before == Field.NAME) this.save();
      return super.clickScaled(click, doubled);
   }

   @Override
   protected boolean dragScaled(class_11909 click, double dx, double dy) {
      if (this.dragModel) {
         this.yaw += (float) dx * 2.2f;
         this.pitch = (float) Math.max(-0.6, Math.min(0.6, this.pitch + dy * 0.012));
         return true;
      }
      return super.dragScaled(click, dx, dy);
   }

   @Override
   protected boolean releaseScaled(class_11909 click) {
      this.dragModel = false;
      return super.releaseScaled(click);
   }

   @Override
   protected boolean scrollScaled(double mx, double my, double h, double v) {
      for (Hit hit : this.hits) {
         if (hit.kind().equals("paneArea") && hit.in(mx, my)) {
            this.paneTarget = (float) Math.max(0, Math.min(this.paneMax, this.paneTarget - v * 28));
            return true;
         }
         if (hit.kind().equals("listArea") && hit.in(mx, my)) {
            this.listTarget = (float) Math.max(0, Math.min(this.listMax, this.listTarget - v * 28));
            return true;
         }
      }
      return true;
   }

   @Override
   public boolean method_25400(class_11905 input) {
      char ch = (char) input.comp_4793();
      if (ch < ' ' || ch == 127) return super.method_25400(input);
      switch (this.focus) {
         case NAME -> { if (this.sel != null && (this.sel.name == null || this.sel.name.length() < 24)) this.sel.name = (this.sel.name == null ? "" : this.sel.name) + ch; }
         case IGN -> { if (this.ign.length() < 16) this.ign += ch; }
         default -> {
            if (this.search.length() < 24) { this.search += ch; this.focus = Field.SEARCH; this.filter(); }
         }
      }
      return true;
   }

   @Override
   public boolean method_25404(class_11908 input) {
      int key = input.comp_4795();
      if (key == 259) { // backspace
         switch (this.focus) {
            case NAME -> { if (this.sel != null && this.sel.name != null && !this.sel.name.isEmpty()) this.sel.name = this.sel.name.substring(0, this.sel.name.length() - 1); }
            case IGN -> { if (!this.ign.isEmpty()) this.ign = this.ign.substring(0, this.ign.length() - 1); }
            case SEARCH -> { if (!this.search.isEmpty()) { this.search = this.search.substring(0, this.search.length() - 1); this.filter(); } }
            default -> { }
         }
         return true;
      }
      if (key == 257 || key == 335) { // enter
         if (this.focus == Field.IGN) this.fetchByName();
         if (this.focus == Field.NAME) this.save();
         this.focus = Field.NONE;
         return true;
      }
      if (key == 256 && this.focus != Field.NONE) { // escape leaves the field first
         if (this.focus == Field.NAME) this.save();
         this.focus = Field.NONE;
         return true;
      }
      return super.method_25404(input);
   }

   @Override
   public void method_25419() {
      this.save();
      this.field_22787.method_1507(this.parent);
   }
}
