package com.turtmod.ui.menu;

import com.turtmod.mixin.client.PackScreenAccessor;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.class_10799;
import net.minecraft.class_11905;
import net.minecraft.class_11908;
import net.minecraft.class_11909;
import net.minecraft.class_2561;
import net.minecraft.class_327;
import net.minecraft.class_332;
import net.minecraft.class_437;
import net.minecraft.class_5369;
import net.minecraft.class_5375;
import net.minecraft.class_5481;

/**
 * TurtMod resource pack screen (round 9, Phase 10b, ideas from PolyPlus; own code). Two columns (Available |
 * Selected) in TurtMod cards with search ("*" wildcard, name / id / description), sort (Default, A-Z, Z-A) and filter
 * chips with counts. Click a pack to turn it on / off, arrows to move it. The vanilla screen stays alive underneath:
 * Done calls its own close, so vanilla applies the change (one reload, only if something changed) and its order and
 * compatibility rules keep working. "Vanilla screen" opens the normal one.
 */
public class TurtPackScreen extends com.turtmod.ui.kit.ScaledScreen {
   /** Set while opening the vanilla screen on purpose, so the swap mixin lets it through. */
   public static boolean bypass;

   private final class_5375 vanilla;
   private final class_5369 org;
   private String query = "";
   private int sort;                 // 0 default, 1 A-Z, 2 Z-A
   private boolean onlyIncompatible;
   private String folder;   // null = every folder

   /** "PvP/16x" for a pack with id "file/PvP/16x/pack.zip", "" for a top-level pack. */
   private static String folderOf(class_5369.class_5371 p) {
      String id = p.method_48276();
      if (!id.startsWith("file/")) return "";
      String rel = id.substring(5);
      int cut = rel.lastIndexOf('/');
      return cut <= 0 ? "" : rel.substring(0, cut);
   }
   private final List<Object[]> hits = new ArrayList<>();   // {x, y, w, h, kind, payload}
   private final float[] scroll = new float[2], target = new float[2], max = new float[2];
   private long lastNs = System.nanoTime();

   public TurtPackScreen(class_5375 vanilla) {
      super(class_2561.method_43470("Resource Packs"));
      this.vanilla = vanilla;
      this.org = ((PackScreenAccessor) vanilla).turtmod$organizer();
   }

   private void hit(float x, float y, float w, float h, String kind, Object payload) {
      this.hits.add(new Object[]{x, y, w, h, kind, payload});
   }

   /** Name / id / description search; "*" works as a wildcard. */
   private boolean matches(class_5369.class_5371 p) {
      if (this.folder != null && !folderOf(p).equals(this.folder) && !folderOf(p).startsWith(this.folder + "/")) return false;
      if (this.query.isBlank()) return !this.onlyIncompatible || !p.method_29648().method_14437();
      if (this.onlyIncompatible && p.method_29648().method_14437()) return false;
      String hay = (p.method_29650().getString() + " " + p.method_48276() + " " + p.method_29651().getString()).toLowerCase(Locale.ROOT);
      String q = this.query.toLowerCase(Locale.ROOT).trim();
      if (q.contains("*")) {
         return java.util.regex.Pattern.compile(java.util.regex.Pattern.quote(q).replace("*", "\\E.*\\Q")).matcher(hay).find();
      }
      return hay.contains(q);
   }

   // What the screen draws, rebuilt only when the filter changes, after any click, or every 500 ms (packs found on
   // disk). Rebuilding every frame (filter + sort + string building over every pack) is what made big folders lag.
   private final List<class_5369.class_5371>[] shownCache = new List[2];
   private String shownKey;
   private long shownAt;
   private long incompatCache;

   private void markDirty() {
      this.shownKey = null;
   }

   private List<class_5369.class_5371> shown(boolean selected) {
      String key = this.query + '\u0000' + this.sort + '\u0000' + this.onlyIncompatible + '\u0000' + this.folder;
      long now = System.currentTimeMillis();
      if (!key.equals(this.shownKey) || now - this.shownAt > 500L) {
         this.shownKey = key;
         this.shownAt = now;
         this.shownCache[0] = this.list(false);
         this.shownCache[1] = this.list(true);
         this.incompatCache = this.org.method_29639().filter(p -> !p.method_29648().method_14437()).count()
            + this.org.method_29643().filter(p -> !p.method_29648().method_14437()).count();
      }
      return this.shownCache[selected ? 1 : 0];
   }

   private List<class_5369.class_5371> list(boolean selected) {
      List<class_5369.class_5371> out = new ArrayList<>();
      (selected ? this.org.method_29643() : this.org.method_29639()).filter(this::matches).forEach(out::add);
      if (this.sort != 0 && !selected) {   // the selected column keeps load order (it matters)
         out.sort((a, b) -> a.method_29650().getString().compareToIgnoreCase(b.method_29650().getString()) * (this.sort == 1 ? 1 : -1));
      }
      return out;
   }

   private boolean button(class_332 ctx, int mx, int my, float x, float y, String label, String kind, Object payload, boolean active) {
      class_327 f = this.field_22793;
      float w = Paint.uiWidth(f, label) * Paint.eff(0.8f) + 12;
      boolean hov = mx >= x && mx < x + w && my >= y && my < y + 14;
      com.turtmod.ui.kit.TurtButton.legacy(ctx, f, x, y, w, 14, label, active ? TurtMenuScreen.ACCENT : TurtMenuScreen.SURFACE, mx, my, 0.8f);
      this.hit(x, y, w, 14, kind, payload);
      return hov;
   }

   @Override
   protected void renderScaled(class_332 ctx, int mx, int my, float delta) {
      com.turtmod.ui.shell.ShellTheme.refresh();   // kit theme colours
      long now = System.nanoTime();
      float dt = Math.min((now - this.lastNs) / 1e9f, 0.1f);
      this.lastNs = now;
      this.hits.clear();
      class_327 f = this.field_22793;
      int sw = this.field_22789, sh = this.field_22790;
      float pw = com.turtmod.ui.kit.PanelSize.w(sw), ph = com.turtmod.ui.kit.PanelSize.h(sh);
      float px = (sw - pw) / 2f, py = (sh - ph) / 2f;
      Paint.shadow(ctx, px, py, pw, ph, 10, 10, 0xFF000000);
      com.turtmod.ui.kit.PixelBox.round(ctx, px, py, pw, ph, 10, TurtMenuScreen.PANEL);

      // header: title, search, tools
      Paint.uiText(ctx, f, "Resource Packs", px + 12, py + 11, TurtMenuScreen.TEXT);
      float sx = px + 12 + Paint.uiWidth(f, "Resource Packs") + 12, sWidth = Math.max(80, pw * 0.38f);
      com.turtmod.ui.kit.PixelBox.round(ctx, sx, py + 7, sWidth, 16, 5, TurtMenuScreen.SURFACE);
      String shown = this.query.isEmpty() ? "Search packs (* = wildcard)" : this.query + (com.turtmod.ui.Motion.caretOn() ? "_" : "");
      Paint.uiText(ctx, f, Paint.uiFit(f, shown, sWidth - 10, 1f), sx + 5, py + 11, this.query.isEmpty() ? TurtMenuScreen.FAINT : TurtMenuScreen.TEXT);
      float bx = px + pw - 10;
      String[] sorts = {"Default", "A-Z", "Z-A"};
      String sl = "Sort: " + sorts[this.sort];
      bx -= Paint.uiWidth(f, sl) * Paint.eff(0.8f) + 12;
      this.button(ctx, mx, my, bx, py + 8, sl, "sort", null, false);
      bx -= Paint.uiWidth(f, "Open folder") * Paint.eff(0.8f) + 12 + 4;
      this.button(ctx, mx, my, bx, py + 8, "Open folder", "folder", null, false);
      Paint.rect(ctx, px, py + 29, pw, 1, TurtMenuScreen.LINE);

      // filter chip
      this.shown(false);
      long incompatible = this.incompatCache;
      float fy = py + 34;
      float chipX = px + 12;
      if (incompatible > 0) {
         String l = "Made for another version (" + incompatible + ")";
         this.button(ctx, mx, my, chipX, fy, l, "incompat", null, this.onlyIncompatible);
         chipX += Paint.uiWidth(f, l) * Paint.eff(0.8f) + 16;
      }
      // folder chips (packs in sub-folders of resourcepacks/)
      java.util.TreeMap<String, Integer> folders = new java.util.TreeMap<>();
      java.util.stream.Stream.concat(this.org.method_29639(), this.org.method_29643()).forEach(p -> {
         String fo = folderOf(p);
         if (!fo.isEmpty()) folders.merge(fo.contains("/") ? fo.substring(0, fo.indexOf('/')) : fo, 1, Integer::sum);
      });
      if (!folders.isEmpty()) {
         this.button(ctx, mx, my, chipX, fy, "All", "folder:", null, this.folder == null);
         chipX += Paint.uiWidth(f, "All") * Paint.eff(0.8f) + 16;
         for (var e : folders.entrySet()) {
            String l = e.getKey() + " " + e.getValue();
            if (chipX + Paint.uiWidth(f, l) * Paint.eff(0.8f) + 12 > px + pw - 10) break;
            this.button(ctx, mx, my, chipX, fy, l, "folder:" + e.getKey(), null, e.getKey().equals(this.folder));
            chipX += Paint.uiWidth(f, l) * Paint.eff(0.8f) + 16;
         }
      }

      // two columns
      float colTop = fy + 20, colH = ph - (colTop - py) - 30, colW = (pw - 30) / 2f;
      this.column(ctx, mx, my, dt, false, px + 10, colTop, colW, colH);
      this.column(ctx, mx, my, dt, true, px + 20 + colW, colTop, colW, colH);

      // footer
      float fby = py + ph - 23;
      Paint.rect(ctx, px, fby - 5, pw, 1, TurtMenuScreen.LINE);
      this.button(ctx, mx, my, px + 12, fby, "Vanilla", "vanilla", null, false);
      // turn every pack that's shown right now (search / folder filter) on or off in one go
      float ax = px + 12 + Paint.uiWidth(f, "Vanilla") * Paint.eff(0.8f) + 18;
      this.button(ctx, mx, my, ax, fby, "All shown on", "allOn", null, false);
      ax += Paint.uiWidth(f, "All shown on") * Paint.eff(0.8f) + 18;
      this.button(ctx, mx, my, ax, fby, "All shown off", "allOff", null, false);
      float dw = Paint.uiWidth(f, "Done") * Paint.eff(0.8f) + 12;
      float mw = Paint.uiWidth(f, "Get packs") * Paint.eff(0.8f) + 12;
      this.button(ctx, mx, my, px + pw - 12 - dw - 6 - mw, fby, "Get packs", "modrinth", null, false);
      this.button(ctx, mx, my, px + pw - 12 - dw, fby, "Done", "done", null, true);
      super.renderScaled(ctx, mx, my, delta);
   }

   private void column(class_332 ctx, int mx, int my, float dt, boolean selected, float x, float y, float w, float h) {
      class_327 f = this.field_22793;
      int ci = selected ? 1 : 0;
      List<class_5369.class_5371> packs = this.shown(selected);
      Paint.uiTextScaled(ctx, f, (selected ? "SELECTED" : "AVAILABLE") + "  " + packs.size(), x + 2, y, 0.7f, TurtMenuScreen.FAINT);
      if (selected) {   // pack sets: click to load, Shift + click to save what's on now
         var sets = com.turtmod.TurtModClient.getConfig().misc.packSets;
         float sxp = x + w;
         boolean anyHover = false;
         for (int i = 2; i >= 0; i--) {
            boolean saved = i < sets.size() && sets.get(i) != null && !sets.get(i).isEmpty();
            String l = "Set " + (i + 1) + (saved ? "" : " +");
            float cw = Paint.uiWidth(f, l) * Paint.eff(0.65f) + 8;
            sxp -= cw;
            boolean hov = mx >= sxp && mx < sxp + cw && my >= y - 2 && my < y + 8;
            anyHover |= hov;
            com.turtmod.ui.kit.PixelBox.round(ctx, sxp, y - 2, cw, 10, 3, hov ? TurtMenuScreen.ACCENT : saved ? TurtMenuScreen.SURFACE_2 : TurtMenuScreen.SURFACE);
            Paint.uiTextScaled(ctx, f, l, sxp + 4, y, 0.65f, hov ? TurtMenuScreen.ACCENT_INK : saved ? TurtMenuScreen.TEXT : TurtMenuScreen.MUTED);
            this.hit(sxp, y - 2, cw, 10, "set:" + i, null);
            sxp -= 3;
         }
         if (anyHover) Paint.uiTextScaled(ctx, f, "Click: load · Shift+click: save", sxp - Paint.uiWidth(f, "Click: load · Shift+click: save") * Paint.eff(0.6f) - 4, y, 0.6f, TurtMenuScreen.MUTED);
      }
      float top = y + 10, rowH = 40;
      this.scroll[ci] += (this.target[ci] - this.scroll[ci]) * Math.min(1f, dt * 14f);
      ctx.method_44379((int) x, (int) top, (int) (x + w), (int) (top + h - 10));
      float cy = top - this.scroll[ci];
      if (packs.isEmpty()) {
         Paint.uiTextScaled(ctx, f, selected ? "No packs on. Click one on the left." : this.query.isBlank() ? "Every pack is on." : "Nothing matches.",
            x + 6, top + 8, 0.8f, TurtMenuScreen.MUTED);
      }
      for (class_5369.class_5371 p : packs) {
         boolean inView = cy + rowH > top && cy < top + h - 10;
         if (inView) {
            boolean hov = mx >= x && mx < x + w && my >= cy && my < cy + rowH - 3 && my >= top && my < top + h - 10;
            boolean compatible = p.method_29648().method_14437();
            com.turtmod.ui.kit.PixelBox.round(ctx, x, cy, w, rowH - 3, 6, hov ? TurtMenuScreen.ROW_HOVER : TurtMenuScreen.SURFACE);
            try {
               ctx.method_25290(class_10799.field_56883, p.method_30286(), Math.round(x + 4), Math.round(cy + 3), 0f, 0f, 31, 31, 31, 31);
            } catch (RuntimeException ignored) {
            }
            float tx = x + 40, tw = w - 40 - (selected ? 24 : 8);
            Paint.uiText(ctx, f, Paint.uiFit(f, p.method_29650().getString(), tw, 1f), tx, cy + 5, compatible ? TurtMenuScreen.TEXT : 0xFFFF8A80);
            String fo = folderOf(p);
            if (!fo.isEmpty()) Paint.uiTextScaled(ctx, f, "In " + fo, tx + Math.min(tw - 30, Paint.uiWidth(f, Paint.uiFit(f, p.method_29650().getString(), tw, 1f))) + 6, cy + 6, 0.6f, TurtMenuScreen.FAINT);
            net.minecraft.class_11719 uf = Paint.uiFont();
            List<class_5481> desc = f.method_1728(p.method_29653().method_27661().method_27694(st -> st.method_27704(uf)), (int) tw);
            for (int i = 0; i < Math.min(2, desc.size()); i++) {
               ctx.method_51430(f, desc.get(i), Math.round(tx), Math.round(cy + 15 + i * 10), TurtMenuScreen.MUTED, false);
            }
            if (p.method_29655()) Paint.uiTextScaled(ctx, f, "required", x + w - (selected ? 58 : 40), cy + 5, 0.6f, TurtMenuScreen.FAINT);
            if (!p.method_29655()) this.hit(x, cy, w - (selected ? 22 : 0), rowH - 3, selected ? "off" : "on", p);
            if (!selected && p.method_48276().startsWith("file/") && mx >= x && mx < x + w && my >= cy && my < cy + rowH - 3) {
               float bx = x + w - 16, by = cy + 3;
               boolean armed = p.method_48276().equals(this.deleteArmed) && System.currentTimeMillis() - this.deleteAt < 3000;
               boolean bh = mx >= bx && mx < bx + 12 && my >= by && my < by + 12;
               com.turtmod.ui.kit.PixelBox.round(ctx, bx, by, 12, 12, 3, armed ? 0xFFE5574D : bh ? 0xFF3A2226 : com.turtmod.ui.menu.TurtMenuScreen.PANEL);
               com.turtmod.ui.shell.ShellIcons.draw(ctx, com.turtmod.ui.shell.ShellIcons.CLOSE, (bx + 3.5f) - 1, (by + 2.5f) - 0.5f, 7, armed ? 0xFFFFFFFF : 0xFFFF8A80);
               this.hit(bx, by, 12, 12, "del", p);
               float rx = bx - 15;
               boolean rh = mx >= rx && mx < rx + 12 && my >= by && my < by + 12;
               com.turtmod.ui.kit.PixelBox.round(ctx, rx, by, 12, 12, 3, rh ? TurtMenuScreen.SURFACE_2 : com.turtmod.ui.menu.TurtMenuScreen.PANEL);
               Paint.uiTextScaled(ctx, f, "✎", rx + 2.5f, by + 2.5f, 0.9f, TurtMenuScreen.TEXT);
               this.hit(rx, by, 12, 12, "rename", p);
            }
            if (p.method_48276().equals(this.renameId)) {   // rename box over the name
               com.turtmod.ui.kit.PixelBox.round(ctx, tx - 2, cy + 2, tw, 13, 3, TurtMenuScreen.SURFACE_2);
               Paint.uiText(ctx, f, Paint.uiFit(f, this.renameText + (com.turtmod.ui.Motion.caretOn() ? "_" : ""), tw - 6, 1f), tx + 1, cy + 5, TurtMenuScreen.TEXT);
               Paint.uiTextScaled(ctx, f, "Enter to rename, Esc to cancel", tx, cy + 28, 0.6f, TurtMenuScreen.ACCENT);
            }
            if (selected && !p.method_29654()) {   // move up / down
               float ax = x + w - 18;
               if (p.method_29663()) {
                  boolean uh = mx >= ax && mx < ax + 14 && my >= cy + 3 && my < cy + 16;
                  com.turtmod.ui.kit.PixelBox.round(ctx, ax, cy + 3, 14, 13, 3, uh ? TurtMenuScreen.SURFACE_2 : TurtMenuScreen.PANEL);
                  com.turtmod.ui.shell.ShellIcons.draw(ctx, com.turtmod.ui.shell.ShellIcons.UP, (ax + 4) - 1, (cy + 6) - 0.5f, 7, TurtMenuScreen.MUTED);
                  this.hit(ax, cy + 3, 14, 13, "up", p);
               }
               if (p.method_29664()) {
                  boolean dh = mx >= ax && mx < ax + 14 && my >= cy + 19 && my < cy + 32;
                  com.turtmod.ui.kit.PixelBox.round(ctx, ax, cy + 19, 14, 13, 3, dh ? TurtMenuScreen.SURFACE_2 : TurtMenuScreen.PANEL);
                  com.turtmod.ui.shell.ShellIcons.draw(ctx, com.turtmod.ui.shell.ShellIcons.DOWN, (ax + 4) - 1, (cy + 22) - 0.5f, 7, TurtMenuScreen.MUTED);
                  this.hit(ax, cy + 19, 14, 13, "down", p);
               }
            }
         }
         cy += rowH;
      }
      ctx.method_44380();
      this.max[ci] = Math.max(0, packs.size() * rowH - (h - 10));
      this.target[ci] = Math.max(0, Math.min(this.target[ci], this.max[ci]));
      this.hit(x, top, w, h - 10, selected ? "colR" : "colL", null);
   }

   /** Live folder refresh: vanilla's own directory watcher (made in its constructor) reloads the list on changes. */
   @Override
   public void method_25393() {
      super.method_25393();
      try {
         this.vanilla.method_25393();
      } catch (RuntimeException ignored) {
      }
   }

   private String renameId, renameText = "";

   /** Rename the pack file / folder (keeps .zip). Packs that are on keep working after the list refreshes. */
   private void finishRename() {
      String id = this.renameId;
      this.renameId = null;
      String name = this.renameText.trim().replaceAll("[\\\\/:*?\"<>|]", "_");
      if (id == null || name.isEmpty() || !id.startsWith("file/")) return;
      java.nio.file.Path dir = ((PackScreenAccessor) this.vanilla).turtmod$dir();
      java.nio.file.Path src = dir.resolve(id.substring(5)).normalize();
      if (!src.startsWith(dir)) return;
      String old = src.getFileName().toString();
      if (old.toLowerCase(Locale.ROOT).endsWith(".zip") && !name.toLowerCase(Locale.ROOT).endsWith(".zip")) name += ".zip";
      java.nio.file.Path dst = src.resolveSibling(name);
      if (dst.equals(src)) return;
      try {
         java.nio.file.Files.move(src, dst);
         this.org.method_29981();
         com.turtmod.hud.ModuleToastFeature.notifyKey("Renamed to " + name, true);
      } catch (Exception e) {
         com.turtmod.hud.ModuleToastFeature.notifyKey("Could not rename: " + e.getMessage(), false);
      }
   }

   private String deleteArmed;
   private long deleteAt;

   /** Delete = move the file into resourcepacks/.turtmod-trash (you can get it back from there). Click twice. */
   private void delete(class_5369.class_5371 p) {
      String id = p.method_48276();
      if (!id.startsWith("file/")) return;
      if (!id.equals(this.deleteArmed) || System.currentTimeMillis() - this.deleteAt > 3000) {
         this.deleteArmed = id;
         this.deleteAt = System.currentTimeMillis();
         com.turtmod.hud.ModuleToastFeature.notifyKey("Click the bin again to delete " + p.method_29650().getString(), false);
         return;
      }
      this.deleteArmed = null;
      java.nio.file.Path dir = ((PackScreenAccessor) this.vanilla).turtmod$dir();
      java.nio.file.Path src = dir.resolve(id.substring(5)).normalize();
      if (!src.startsWith(dir)) return;
      try {
         java.nio.file.Path trash = dir.resolve(".turtmod-trash");
         java.nio.file.Files.createDirectories(trash);
         java.nio.file.Path dst = trash.resolve(System.currentTimeMillis() + "-" + src.getFileName());
         java.nio.file.Files.move(src, dst);
         this.org.method_29981();
         com.turtmod.hud.ModuleToastFeature.notifyKey("Moved to resourcepacks/.turtmod-trash", true);
      } catch (Exception e) {
         com.turtmod.hud.ModuleToastFeature.notifyKey("Could not delete: " + e.getMessage(), false);
      }
   }

   @Override
   protected boolean clickScaled(class_11909 click, boolean doubled) {
      this.markDirty();   // whatever this click does, the lists are rebuilt next frame
      double mx = click.comp_4798(), my = click.comp_4799();
      for (int i = this.hits.size() - 1; i >= 0; i--) {
         Object[] h = this.hits.get(i);
         float x = (float) h[0], y = (float) h[1], w = (float) h[2], hh = (float) h[3];
         if (mx < x || mx >= x + w || my < y || my >= y + hh) continue;
         Object payload = h[5];
         String kind = (String) h[4];
         if (click.method_74245() == 1 && (kind.equals("on") || kind.equals("off"))) {   // right-click: show it in its folder
            String id = ((class_5369.class_5371) h[5]).method_48276();
            java.nio.file.Path dir = ((PackScreenAccessor) this.vanilla).turtmod$dir();
            if (id.startsWith("file/")) {
               java.nio.file.Path parent = dir.resolve(id.substring(5)).getParent();
               if (parent != null && java.nio.file.Files.isDirectory(parent)) dir = parent;
            }
            net.minecraft.class_156.method_668().method_60932(dir);
            return true;
         }
         if (kind.startsWith("set:")) {
            int si = Integer.parseInt(kind.substring(4));
            var cfg = com.turtmod.TurtModClient.getConfig();
            while (cfg.misc.packSets.size() <= si) cfg.misc.packSets.add(new ArrayList<>());
            boolean shift = (com.turtmod.config.TurtKeys.heldMods() & com.turtmod.config.TurtKeys.SHIFT) != 0;
            List<String> set = cfg.misc.packSets.get(si);
            if (shift || set.isEmpty()) {   // save (an empty set saves on a plain click too)
               set.clear();
               this.org.method_29643().forEach(p -> set.add(p.method_48276()));
               com.turtmod.config.ConfigManager.save(cfg);
               com.turtmod.hud.ModuleToastFeature.notifyKey("Saved pack set " + (si + 1), true);
            } else {   // load: everything off, then the set's packs on in their saved order
               for (class_5369.class_5371 p : this.org.method_29643().toList()) if (!p.method_29655()) p.method_29657();
               for (int k = set.size() - 1; k >= 0; k--) {
                  String id = set.get(k);
                  this.org.method_29639().filter(p -> p.method_48276().equals(id)).findFirst().ifPresent(class_5369.class_5371::method_29656);
               }
            }
            return true;
         }
         if (kind.startsWith("folder:")) {
            this.folder = kind.length() > 7 ? kind.substring(7) : null;
            this.target[0] = this.target[1] = 0;
            return true;
         }
         switch (kind) {
            case "del" -> this.delete((class_5369.class_5371) payload);
            case "rename" -> {
               class_5369.class_5371 rp = (class_5369.class_5371) payload;
               this.renameId = rp.method_48276();
               String file = java.nio.file.Path.of(rp.method_48276().substring(5)).getFileName().toString();
               this.renameText = file.toLowerCase(Locale.ROOT).endsWith(".zip") ? file.substring(0, file.length() - 4) : file;
            }
            case "modrinth" -> this.field_22787.method_1507(new ModrinthPacksScreen(this, ((PackScreenAccessor) this.vanilla).turtmod$dir(), this.org::method_29981));
            case "on" -> ((class_5369.class_5371) payload).method_29656();
            case "off" -> ((class_5369.class_5371) payload).method_29657();
            case "up" -> ((class_5369.class_5371) payload).method_29658();
            case "down" -> ((class_5369.class_5371) payload).method_29659();
            case "allOn" -> { for (class_5369.class_5371 p : this.list(false)) if (!p.method_29655()) p.method_29656(); }
            case "allOff" -> { for (class_5369.class_5371 p : this.list(true)) if (!p.method_29655()) p.method_29657(); }
            case "sort" -> this.sort = (this.sort + 1) % 3;
            case "incompat" -> this.onlyIncompatible = !this.onlyIncompatible;
            case "folder" -> net.minecraft.class_156.method_668().method_60932(((PackScreenAccessor) this.vanilla).turtmod$dir());
            case "vanilla" -> {
               bypass = true;
               try {
                  this.field_22787.method_1507(this.vanilla);   // same vanilla screen, with whatever you changed here
               } finally {
                  bypass = false;
               }
            }
            case "done" -> this.method_25419();
            default -> {
               continue;
            }
         }
         return true;
      }
      return super.clickScaled(click, doubled);
   }

   @Override
   protected boolean scrollScaled(double mx, double my, double h, double v) {
      for (Object[] hit : this.hits) {
         String k = (String) hit[4];
         if (!k.equals("colL") && !k.equals("colR")) continue;
         float x = (float) hit[0], y = (float) hit[1], w = (float) hit[2], hh = (float) hit[3];
         if (mx >= x && mx < x + w && my >= y && my < y + hh) {
            int ci = k.equals("colR") ? 1 : 0;
            this.target[ci] = (float) Math.max(0, Math.min(this.max[ci], this.target[ci] - v * 30));
            return true;
         }
      }
      return super.scrollScaled(mx, my, h, v);
   }

   @Override
   public boolean method_25400(class_11905 input) {
      int cp = input.comp_4793();
      if (this.renameId != null) {
         if (cp >= 32 && cp != 127 && this.renameText.length() < 80) this.renameText += new String(Character.toChars(cp));
         return true;
      }
      if (cp >= 32 && cp != 127 && this.query.length() < 40) {
         this.query += new String(Character.toChars(cp));
         this.target[0] = this.target[1] = 0;
      }
      return true;
   }

   @Override
   public boolean method_25404(class_11908 input) {
      int key = input.comp_4795();
      if (this.renameId != null) {
         if (key == 259 && !this.renameText.isEmpty()) this.renameText = this.renameText.substring(0, this.renameText.length() - 1);
         else if (key == 257 || key == 335) this.finishRename();
         else if (key == 256) this.renameId = null;
         return true;
      }
      if (key == 259 && !this.query.isEmpty()) {
         this.query = this.query.substring(0, this.query.length() - 1);
         return true;
      }
      if (key == 256) {
         if (!this.query.isEmpty()) this.query = "";
         else this.method_25419();
         return true;
      }
      return super.method_25404(input);
   }

   /** Done / Esc: vanilla's own close applies the packs (it only reloads when the list really changed) and goes back. */
   @Override
   public void method_25419() {
      this.vanilla.method_25419();
   }
}
