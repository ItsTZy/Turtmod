package com.turtmod.ui.menu;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.fabricmc.loader.api.metadata.ModMetadata;
import net.minecraft.class_11909;
import net.minecraft.class_2561;
import net.minecraft.class_2960;
import net.minecraft.class_327;
import net.minecraft.class_332;
import net.minecraft.class_342;
import net.minecraft.class_437;

/**
 * Mods (round 10b redesign; layout ideas from ModMenu / Lunar's mod list, own code): two panes. Left: every installed
 * mod with its real icon (read from its jar), search, and a "Has settings" filter. Right: the picked mod's big icon,
 * name, version, authors, description, links (website / source / issues) and a Settings button (through ModMenu's API
 * when it is installed, called by reflection so it stays optional).
 */
public class ModsScreen extends class_437 {
   private record Entry(String id, String name, String version, String desc, String authors, String home, String source, String issues,
                        String search, ModContainer container) {
   }

   private record Hit(String kind, float x, float y, float w, float h, Object p) {
      boolean in(double mx, double my) {
         return mx >= x && mx < x + w && my >= y && my < y + h;
      }
   }

   private final class_437 parent;
   private final List<Entry> all = new ArrayList<>();
   private final List<Hit> hits = new ArrayList<>();
   private class_342 search;
   private float scroll, scrollTarget, dscroll;
   private boolean onlyConfig;
   private Entry selected;
   private float px, py, pw, ph;

   public ModsScreen(class_437 parent) {
      super(class_2561.method_43470("Mods"));
      this.parent = parent;
      for (ModContainer c : FabricLoader.getInstance().getAllMods()) {
         if (c.getContainingMod().isPresent()) continue;   // bundled inside another mod
         ModMetadata m = c.getMetadata();
         String id = m.getId();
         if (id.equals("java") || id.equals("minecraft") || id.equals("fabricloader") || id.startsWith("fabric-") && !id.equals("fabric-api")
            || m.getType().equals("builtin")) continue;
         String desc = m.getDescription() == null ? "" : m.getDescription().trim();
         String name = m.getName() == null || m.getName().isBlank() ? id : m.getName();
         StringBuilder au = new StringBuilder();
         for (var p : m.getAuthors()) au.append(au.length() > 0 ? ", " : "").append(p.getName());
         var ct = m.getContact();
         this.all.add(new Entry(id, name, m.getVersion().getFriendlyString(), desc, au.toString(),
            ct.get("homepage").orElse(""), ct.get("sources").orElse(""), ct.get("issues").orElse(""),
            (name + " " + id + " " + desc + " " + au).toLowerCase(Locale.ROOT), c));
      }
      this.all.sort((a, b) -> a.name().compareToIgnoreCase(b.name()));
      if (!this.all.isEmpty()) this.selected = this.all.get(0);
   }

   private void layout() {
      int sw = this.field_22789, sh = this.field_22790;
      this.pw = Math.min(sw - 8, Math.max(320, Math.min(sw - 24, 580)));
      this.ph = Math.min(sh - 8, Math.max(220, Math.min(sh - 24, 340)));
      this.px = (sw - this.pw) / 2f;
      this.py = (sh - this.ph) / 2f;
   }

   private float listW() {
      return Math.round(this.pw * 0.42f);
   }

   @Override
   protected void method_25426() {
      this.layout();
      String q = this.search == null ? "" : this.search.method_1882();
      this.search = new class_342(this.field_22793, Math.round(px + 14), Math.round(py + 38), Math.round(listW() - 28), 12, class_2561.method_43470("Search"));
      this.search.method_1858(false);
      this.search.method_47404(class_2561.method_43470("Search mods"));
      this.search.method_1852(q);
      this.search.method_1863(s -> this.scroll = this.scrollTarget = 0);
      this.method_37063(this.search);
      this.method_48265(this.search);
   }

   private List<Entry> shown() {
      String q = this.search == null ? "" : this.search.method_1882().trim().toLowerCase(Locale.ROOT);
      List<Entry> out = new ArrayList<>();
      for (Entry e : this.all) {
         if (!q.isEmpty() && !e.search().contains(q)) continue;
         if (this.onlyConfig && !hasConfig(e.id())) continue;
         out.add(e);
      }
      return out;
   }

   // ---------------- ModMenu by reflection (optional dependency)
   private static java.lang.reflect.Method hasCfg, getCfg;
   private static boolean mmChecked;

   private static void mm() {
      if (mmChecked) return;
      mmChecked = true;
      if (!FabricLoader.getInstance().isModLoaded("modmenu")) return;
      try {
         Class<?> c = Class.forName("com.terraformersmc.modmenu.ModMenu");
         hasCfg = c.getMethod("hasConfigScreen", String.class);
         getCfg = c.getMethod("getConfigScreen", String.class, class_437.class);
      } catch (ReflectiveOperationException | LinkageError ignored) {
         hasCfg = getCfg = null;
      }
   }

   private static final java.util.Map<String, Boolean> HAS = new java.util.HashMap<>();

   private static boolean hasConfig(String id) {
      mm();
      if (hasCfg == null) return false;
      return HAS.computeIfAbsent(id, k -> {
         try {
            return (Boolean) hasCfg.invoke(null, k);
         } catch (ReflectiveOperationException | RuntimeException e) {
            return false;
         }
      });
   }

   // ---------------- mod icons from their jars (loaded once, kept while the game runs)
   private static final java.util.Map<String, Object> ICONS = new java.util.HashMap<>();   // id -> class_2960 or Boolean.FALSE

   private static class_2960 icon(Entry e) {
      Object o = ICONS.get(e.id());
      if (o == null) {
         o = Boolean.FALSE;
         try {
            var path = e.container().getMetadata().getIconPath(64);
            if (path.isPresent()) {
               var file = e.container().findPath(path.get());
               if (file.isPresent()) {
                  byte[] bytes = java.nio.file.Files.readAllBytes(file.get());
                  net.minecraft.class_1011 img = net.minecraft.class_1011.method_49277(bytes);
                  class_2960 id = class_2960.method_60655("turtmod", "modicon/" + e.id().replaceAll("[^a-z0-9_.-]", "_"));
                  net.minecraft.class_310.method_1551().method_1531().method_4616(id, new net.minecraft.class_1043(() -> "turtmod mod icon", img));
                  o = id;
               }
            }
         } catch (Exception ignored) {
         }
         ICONS.put(e.id(), o);
      }
      return o instanceof class_2960 id ? id : null;
   }

   private static void drawIcon(class_332 ctx, class_327 f, Entry e, float x, float y, int size) {
      class_2960 id = icon(e);
      if (id != null) {
         ctx.method_25293(net.minecraft.class_10799.field_56883, id, (int) x, (int) y, 0, 0, size, size, size, size, size, size, -1);
         return;
      }
      int hue = Math.abs(e.id().hashCode()) % 360;
      com.turtmod.ui.kit.PixelBox.round(ctx, x, y, size, size, size / 5f, java.awt.Color.HSBtoRGB(hue / 360f, 0.45f, 0.75f));
      String l = e.name().substring(0, 1).toUpperCase(Locale.ROOT);
      float k = size / 16f;
      Paint.textScaled(ctx, f, l, x + size / 2f - f.method_1727(l) * k / 2f, y + size / 2f - 4 * k, k, 0xFF101216);
   }

   // ---------------- render

   @Override
   public void method_25394(class_332 ctx, int mx, int my, float delta) {
      com.turtmod.ui.shell.ShellTheme.refresh();   // kit theme colours
      this.hits.clear();
      this.layout();
      this.scroll = Paint.approach(this.scroll, this.scrollTarget, 0.05f, 18f);
      class_327 f = this.field_22793;
      ctx.method_25294(0, 0, this.field_22789, this.field_22790, 0x90000000);
      Paint.shadow(ctx, px, py, pw, ph, 10, 10, 0xFF000000);
      com.turtmod.ui.kit.PixelBox.round(ctx, px, py, pw, ph, 10, TurtMenuScreen.PANEL);
      List<Entry> list = this.shown();
      // header
      Paint.text(ctx, f, "Mods", px + 14, py + 12, TurtMenuScreen.TEXT);
      Paint.textScaled(ctx, f, this.all.size() + " installed", px + 20 + f.method_1727("Mods"), py + 13, 0.75f, TurtMenuScreen.MUTED);
      float cx = px + pw - 22, cy = py + 8;
      boolean ch = mx >= cx && mx < cx + 15 && my >= cy && my < cy + 15;
      com.turtmod.ui.kit.PixelBox.round(ctx, cx, cy, 15, 15, 4, ch ? TurtMenuScreen.SURFACE_2 : 0);
      com.turtmod.ui.shell.ShellIcons.draw(ctx, com.turtmod.ui.shell.ShellIcons.CLOSE, (cx + 5) - 1, (cy + 4) - 0.5f, 8, ch ? TurtMenuScreen.TEXT : TurtMenuScreen.MUTED);
      this.hits.add(new Hit("close", cx, cy, 15, 15, null));
      Paint.rect(ctx, px, py + 30, pw, 1, TurtMenuScreen.LINE);
      // left pane
      float lw = listW(), lx = px + 8;
      com.turtmod.ui.kit.PixelBox.round(ctx, px + 10, py + 35, lw - 20, 17, 5, TurtMenuScreen.SURFACE);
      String chip = "Has settings";
      float chw = f.method_1727(chip) * 0.7f + 12, chx = lx + 2, chy = py + 56;
      com.turtmod.ui.kit.PixelBox.round(ctx, chx, chy, chw, 12, 6, this.onlyConfig ? TurtMenuScreen.ACCENT : TurtMenuScreen.SURFACE);
      Paint.textScaled(ctx, f, chip, chx + 6, chy + 3, 0.7f, this.onlyConfig ? TurtMenuScreen.ACCENT_INK : TurtMenuScreen.MUTED);
      this.hits.add(new Hit("filter", chx, chy, chw, 12, null));
      Paint.textScaled(ctx, f, list.size() + " shown", chx + chw + 6, chy + 3, 0.7f, TurtMenuScreen.FAINT);
      float top = py + 72, bottom = py + ph - 8, rowH = 26;
      float maxScroll = Math.max(0, list.size() * rowH - (bottom - top));
      this.scrollTarget = Math.max(0, Math.min(maxScroll, this.scrollTarget));
      ctx.method_44379((int) lx, (int) top, (int) (lx + lw - 6), (int) bottom);
      for (int i = 0; i < list.size(); i++) {
         Entry e = list.get(i);
         float y = top + i * rowH - this.scroll;
         if (y + rowH < top || y > bottom) continue;
         boolean sel = e == this.selected;
         boolean hov = mx >= lx && mx < lx + lw - 6 && my >= y && my < y + rowH - 2 && my >= top && my < bottom;
         com.turtmod.ui.kit.PixelBox.round(ctx, lx, y, lw - 8, rowH - 2, 6, sel ? Paint.mix(TurtMenuScreen.SURFACE, TurtMenuScreen.ACCENT, 0.18f) : hov ? TurtMenuScreen.ROW_HOVER : 0);
         if (sel) com.turtmod.ui.kit.PixelBox.round(ctx, lx, y + 5, 2, rowH - 12, 1, TurtMenuScreen.ACCENT);
         drawIcon(ctx, f, e, lx + 6, y + 4, 16);
         Paint.text(ctx, f, Paint.fit(f, e.name(), lw - 44, 1f), lx + 28, y + 4, TurtMenuScreen.TEXT);
         Paint.textScaled(ctx, f, Paint.fit(f, e.version(), (lw - 44) / 0.65f, 1f), lx + 28, y + 14, 0.65f, TurtMenuScreen.FAINT);
         if (my >= top && my < bottom) this.hits.add(new Hit("pick", lx, y, lw - 8, rowH - 2, e));
      }
      ctx.method_44380();
      // right pane: details
      float rx = px + lw + 4, rw = pw - lw - 14;
      com.turtmod.ui.kit.PixelBox.round(ctx, rx, py + 36, rw, ph - 44, 8, TurtMenuScreen.SURFACE);
      Entry e = this.selected;
      if (e == null) {
         Paint.text(ctx, f, "Pick a mod", rx + 12, py + 48, TurtMenuScreen.MUTED);
      } else {
         float ix = rx + 12, iy = py + 46;
         drawIcon(ctx, f, e, ix, iy, 40);
         Paint.textScaled(ctx, f, Paint.fit(f, e.name(), (rw - 70) / 1.2f, 1f), ix + 48, iy + 2, 1.2f, TurtMenuScreen.TEXT);
         Paint.textScaled(ctx, f, "v" + e.version(), ix + 48, iy + 16, 0.75f, TurtMenuScreen.MUTED);
         if (!e.authors().isEmpty()) Paint.textScaled(ctx, f, Paint.fit(f, "by " + e.authors(), (rw - 70) / 0.75f, 1f), ix + 48, iy + 26, 0.75f, TurtMenuScreen.MUTED);
         // buttons
         float by = iy + 46, bx = ix;
         if (hasConfig(e.id())) bx = this.button(ctx, f, mx, my, bx, by, "Settings", true, "config", e.id());
         if (!e.home().isEmpty()) bx = this.button(ctx, f, mx, my, bx, by, "Website", false, "url", e.home());
         if (!e.source().isEmpty()) bx = this.button(ctx, f, mx, my, bx, by, "Source", false, "url", e.source());
         if (!e.issues().isEmpty()) this.button(ctx, f, mx, my, bx, by, "Issues", false, "url", e.issues());
         // description
         float dy = by + 24, dBottom = py + ph - 14;
         ctx.method_44379((int) rx, (int) dy, (int) (rx + rw), (int) dBottom);
         float y = dy - this.dscroll;
         String desc = e.desc().isEmpty() ? "No description." : e.desc();
         for (String para : desc.split("\n")) {
            for (net.minecraft.class_5481 line : f.method_1728(class_2561.method_43470(para.trim()), (int) ((rw - 24) / 0.85f))) {
               ctx.method_51448().pushMatrix();
               ctx.method_51448().translate(ix, y);
               ctx.method_51448().scale(0.85f, 0.85f);
               ctx.method_51430(f, line, 0, 0, TurtMenuScreen.MUTED, false);
               ctx.method_51448().popMatrix();
               y += 9;
            }
            y += 3;
         }
         // details grid: fills the rest of the pane with facts from the mod's own metadata
         y += 6;
         Paint.rect(ctx, ix, y, rw - 24, 1, TurtMenuScreen.LINE);
         y += 6;
         for (String[] row : details(e)) {
            if (row[1].isEmpty()) continue;
            Paint.textScaled(ctx, f, row[0], ix, y, 0.7f, TurtMenuScreen.FAINT);
            for (net.minecraft.class_5481 line : f.method_1728(class_2561.method_43470(row[1]), (int) ((rw - 110) / 0.75f))) {
               ctx.method_51448().pushMatrix();
               ctx.method_51448().translate(ix + 78, y);
               ctx.method_51448().scale(0.75f, 0.75f);
               ctx.method_51430(f, line, 0, 0, TurtMenuScreen.TEXT, false);
               ctx.method_51448().popMatrix();
               y += 8;
            }
            y += 3;
         }
         this.dmax = Math.max(0, y + this.dscroll - dBottom + 6);
         ctx.method_44380();
      }
      super.method_25394(ctx, mx, my, delta);
   }

   private float dmax;
   private final java.util.Map<String, List<String[]>> DETAILS = new java.util.HashMap<>();

   /** Licence, side, contributors, what it needs and what needs it, file: read once per mod. */
   private List<String[]> details(Entry e) {
      return DETAILS.computeIfAbsent(e.id(), k -> {
         List<String[]> out = new ArrayList<>();
         ModMetadata m = e.container().getMetadata();
         out.add(new String[]{"Mod id", e.id()});
         out.add(new String[]{"Licence", String.join(", ", m.getLicense())});
         out.add(new String[]{"Runs on", switch (m.getEnvironment()) {
            case CLIENT -> "Client only";
            case SERVER -> "Server only";
            default -> "Client and server";
         }});
         StringBuilder contrib = new StringBuilder();
         for (var p : m.getContributors()) contrib.append(contrib.length() > 0 ? ", " : "").append(p.getName());
         out.add(new String[]{"Contributors", contrib.toString()});
         StringBuilder deps = new StringBuilder();
         for (var d : m.getDependencies()) {
            if (d.getKind() != net.fabricmc.loader.api.metadata.ModDependency.Kind.DEPENDS) continue;
            String id = d.getModId();
            if (id.equals("java") || id.equals("minecraft") || id.equals("fabricloader")) continue;
            deps.append(deps.length() > 0 ? ", " : "").append(FabricLoader.getInstance().getModContainer(id).map(c -> c.getMetadata().getName()).orElse(id));
         }
         out.add(new String[]{"Needs", deps.toString()});
         StringBuilder usedBy = new StringBuilder();
         for (Entry o : this.all) {
            for (var d : o.container().getMetadata().getDependencies()) {
               if (d.getKind() == net.fabricmc.loader.api.metadata.ModDependency.Kind.DEPENDS && d.getModId().equals(e.id())) {
                  usedBy.append(usedBy.length() > 0 ? ", " : "").append(o.name());
                  break;
               }
            }
         }
         out.add(new String[]{"Needed by", usedBy.toString()});
         try {
            var paths = e.container().getOrigin().getPaths();
            if (!paths.isEmpty()) out.add(new String[]{"File", paths.get(0).getFileName().toString()});
         } catch (RuntimeException ignored) {
         }
         return out;
      });
   }

   private float button(class_332 ctx, class_327 f, int mx, int my, float x, float y, String label, boolean accent, String kind, Object p) {
      float w = f.method_1727(label) * 0.8f + 14;
      boolean hov = mx >= x && mx < x + w && my >= y && my < y + 16;
      int fill = accent ? (hov ? Paint.mix(TurtMenuScreen.ACCENT, 0xFFFFFFFF, 0.12f) : TurtMenuScreen.ACCENT) : (hov ? TurtMenuScreen.ROW_HOVER : TurtMenuScreen.SURFACE_2);
      com.turtmod.ui.kit.TurtButton.legacy(ctx, f, x, y, w, 16, label, accent ? TurtMenuScreen.ACCENT : TurtMenuScreen.SURFACE_2, mx, my, 0.8f);
      this.hits.add(new Hit(kind, x, y, w, 16, p));
      return x + w + 4;
   }

   @Override
   public boolean method_25401(double mx, double my, double h, double v) {
      if (mx < this.px + listW()) this.scrollTarget -= (float) v * 30f;
      else this.dscroll = Math.max(0, Math.min(this.dmax, this.dscroll - (float) v * 20f));
      return true;
   }

   @Override
   public boolean method_25402(class_11909 click, boolean doubled) {
      double mx = click.comp_4798(), my = click.comp_4799();
      for (int i = this.hits.size() - 1; i >= 0; i--) {
         Hit h = this.hits.get(i);
         if (!h.in(mx, my)) continue;
         switch (h.kind()) {
            case "close" -> this.method_25419();
            case "filter" -> {
               this.onlyConfig = !this.onlyConfig;
               this.scroll = this.scrollTarget = 0;
            }
            case "pick" -> {
               this.selected = (Entry) h.p();
               this.dscroll = 0;
            }
            case "url" -> {
               String u = (String) h.p();
               if (u.startsWith("https://") || u.startsWith("http://")) net.minecraft.class_156.method_668().method_670(u);
            }
            case "config" -> {
               if (getCfg != null) {
                  try {
                     Object s = getCfg.invoke(null, h.p(), this);
                     if (s instanceof class_437 screen) this.field_22787.method_1507(screen);
                  } catch (ReflectiveOperationException | RuntimeException ex) {
                     com.turtmod.utils.TurtLogger.error("Could not open config for " + h.p() + ": " + ex);
                  }
               }
            }
            default -> {
               continue;
            }
         }
         com.turtmod.ui.TurtSounds.click();
         return true;
      }
      return super.method_25402(click, doubled);
   }

   @Override
   public void method_25419() {
      if (this.field_22787 != null) this.field_22787.method_1507(this.parent);
   }
}
