package com.turtmod.ui.menu;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.turtmod.utils.WebImages;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.class_11905;
import net.minecraft.class_11908;
import net.minecraft.class_11909;
import net.minecraft.class_2561;
import net.minecraft.class_327;
import net.minecraft.class_332;
import net.minecraft.class_437;

/**
 * "Get packs" (round 10b redesign; layout ideas from Resourcify, own code): browse Modrinth resource packs for this
 * game version as cards (icon, author, downloads, tags, Installed badge) with sort + category chips and "Load more",
 * then open a pack for its description, gallery and version list, and install the version you pick. Only talks to
 * api.modrinth.com / cdn.modrinth.com while this screen is open.
 */
public class ModrinthPacksScreen extends class_437 {
   private static final String GAME_VERSION = "1.21.11";
   private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8)).followRedirects(HttpClient.Redirect.NORMAL).build();
   private static final String[] SORTS = {"relevance", "downloads", "follows", "updated", "newest"};
   private static final String[] SORT_NAMES = {"Relevance", "Downloads", "Follows", "Updated", "Newest"};
   private static final String[] CATS = {"", "combat", "simplistic", "vanilla-like", "tweaks", "utility", "themed", "16x", "32x"};
   private static final String[] CAT_NAMES = {"All", "Combat", "Simplistic", "Vanilla-like", "Tweaks", "Utility", "Themed", "16x", "32x"};

   private record Pack(String id, String slug, String title, String author, String desc, long downloads, String icon, List<String> cats) {
   }

   private record Version(String id, String name, String number, String gameVersions, String fileUrl, String fileName, long size) {
   }

   private final class_437 parent;
   private final Path dir;
   private final Runnable refresh;
   private String query = "";
   private int sort = 1, cat;
   private volatile List<Pack> results = List.of();
   private volatile boolean more;
   private volatile String status = "";
   private final java.util.Map<String, String> state = new java.util.concurrent.ConcurrentHashMap<>();   // id -> "Downloading..." / "Installed" / "Failed: .."
   private final List<Object[]> hits = new ArrayList<>();
   private float scroll, maxScroll;
   private long searchGen;
   private final java.util.Set<String> installed = new java.util.HashSet<>();
   // details view
   private volatile Pack open;
   private volatile String body = "";
   private volatile List<String> gallery = List.of();
   private volatile List<Version> versions = List.of();
   private volatile String detailStatus = "";
   private float dscroll, dmax;

   public ModrinthPacksScreen(class_437 parent, Path dir, Runnable refresh) {
      super(class_2561.method_43470("Get packs"));
      this.parent = parent;
      this.dir = dir;
      this.refresh = refresh;
      this.scanInstalled();
      this.search(false);
   }

   private void scanInstalled() {
      this.installed.clear();
      try (var s = Files.list(this.dir)) {
         s.forEach(p -> this.installed.add(p.getFileName().toString().toLowerCase(Locale.ROOT)));
      } catch (Exception ignored) {
      }
   }

   private boolean isInstalled(Pack p) {
      if ("Installed".equals(this.state.get(p.id()))) return true;
      String slug = p.slug().toLowerCase(Locale.ROOT), t = p.title().toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]", "");
      for (String f : this.installed) {
         String n = f.replaceAll("[^a-z0-9]", "");
         if (f.contains(slug) || (t.length() >= 4 && n.contains(t))) return true;
      }
      return false;
   }

   private static JsonElement getJson(String url) throws Exception {
      HttpRequest req = HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(10)).header("User-Agent", "TurtMod (Minecraft mod)").GET().build();
      HttpResponse<String> res = HTTP.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
      if (res.statusCode() / 100 != 2) throw new IllegalStateException("Modrinth said " + res.statusCode());
      return JsonParser.parseString(res.body());
   }

   private static String str(JsonObject o, String k) {
      return o.has(k) && !o.get(k).isJsonNull() ? o.get(k).getAsString() : "";
   }

   private void search(boolean append) {
      long gen = ++this.searchGen;
      String q = this.query.trim();
      int offset = append ? this.results.size() : 0;
      this.status = "Searching...";
      com.turtmod.utils.TurtAsync.IO.execute(() -> {
         try {
            String facet = "[[\"project_type:resourcepack\"],[\"versions:" + GAME_VERSION + "\"]" + (CATS[this.cat].isEmpty() ? "" : ",[\"categories:" + CATS[this.cat] + "\"]") + "]";
            String url = "https://api.modrinth.com/v2/search?limit=24&offset=" + offset + "&index=" + SORTS[this.sort]
               + "&facets=" + URLEncoder.encode(facet, StandardCharsets.UTF_8) + (q.isEmpty() ? "" : "&query=" + URLEncoder.encode(q, StandardCharsets.UTF_8));
            JsonObject root = getJson(url).getAsJsonObject();
            JsonArray arr = root.getAsJsonArray("hits");
            List<Pack> out = new ArrayList<>(append ? this.results : List.of());
            for (JsonElement e : arr) {
               JsonObject o = e.getAsJsonObject();
               List<String> cs = new ArrayList<>();
               JsonArray dc = o.has("display_categories") ? o.getAsJsonArray("display_categories") : o.getAsJsonArray("categories");
               if (dc != null) for (JsonElement c : dc) if (cs.size() < 3) cs.add(c.getAsString());
               out.add(new Pack(str(o, "project_id"), str(o, "slug"), str(o, "title"), str(o, "author"), str(o, "description"),
                  o.has("downloads") ? o.get("downloads").getAsLong() : 0, str(o, "icon_url"), cs));
            }
            if (gen != this.searchGen) return;
            this.results = out;
            if (!append) this.scroll = 0;
            int total = root.has("total_hits") ? root.get("total_hits").getAsInt() : out.size();
            this.more = out.size() < total;
            this.status = out.isEmpty() ? "Nothing found for " + GAME_VERSION : total + " packs for " + GAME_VERSION;
         } catch (Exception ex) {
            if (gen == this.searchGen) this.status = "Could not reach Modrinth (" + ex.getMessage() + ")";
         }
      });
   }

   private void openPack(Pack p) {
      this.open = p;
      this.body = p.desc();
      this.gallery = List.of();
      this.versions = List.of();
      this.dscroll = 0;
      this.detailStatus = "Loading...";
      com.turtmod.utils.TurtAsync.IO.execute(() -> {
         try {
            JsonObject proj = getJson("https://api.modrinth.com/v2/project/" + p.id()).getAsJsonObject();
            List<String> g = new ArrayList<>();
            if (proj.has("gallery")) for (JsonElement e : proj.getAsJsonArray("gallery")) if (g.size() < 6) g.add(str(e.getAsJsonObject(), "url"));
            String b = str(proj, "body");
            b = b.replaceAll("(?s)<[^>]+>", " ").replaceAll("!\\[[^]]*]\\([^)]*\\)", "").replaceAll("\\[([^]]*)]\\([^)]*\\)", "$1")
               .replaceAll("[#*_`>]+", "").replaceAll("[ \\t]+", " ").replaceAll("\\n{3,}", "\n\n").trim();
            JsonArray vs = getJson("https://api.modrinth.com/v2/project/" + p.id() + "/version").getAsJsonArray();
            List<Version> out = new ArrayList<>();
            for (JsonElement e : vs) {
               JsonObject o = e.getAsJsonObject();
               JsonArray files = o.getAsJsonArray("files");
               if (files == null || files.isEmpty()) continue;
               JsonObject file = files.get(0).getAsJsonObject();
               for (JsonElement fl : files) if (fl.getAsJsonObject().has("primary") && fl.getAsJsonObject().get("primary").getAsBoolean()) file = fl.getAsJsonObject();
               List<String> gvs = new ArrayList<>();
               for (JsonElement gv : o.getAsJsonArray("game_versions")) gvs.add(gv.getAsString());
               String gvText = gvs.contains(GAME_VERSION) ? GAME_VERSION : (gvs.isEmpty() ? "?" : gvs.get(gvs.size() - 1));
               if (gvs.size() > 1) gvText += " +" + (gvs.size() - 1);
               out.add(new Version(str(o, "id"), str(o, "name"), str(o, "version_number"), (gvs.contains(GAME_VERSION) ? "✓ " : "") + gvText,
                  str(file, "url"), str(file, "filename"), file.has("size") ? file.get("size").getAsLong() : 0));
               if (out.size() >= 12) break;
            }
            if (this.open != p) return;
            this.gallery = g;
            this.body = b.isEmpty() ? p.desc() : b;
            this.versions = out;
            this.detailStatus = out.isEmpty() ? "No files" : "";
         } catch (Exception ex) {
            if (this.open == p) this.detailStatus = "Could not reach Modrinth (" + ex.getMessage() + ")";
         }
      });
   }

   private void install(Pack p, Version v) {
      String key = p.id();
      if (this.state.containsKey(key) && this.state.get(key).startsWith("Downloading")) return;
      this.state.put(key, "Downloading...");
      com.turtmod.utils.TurtAsync.IO.execute(() -> {
         try {
            String url = v.fileUrl();
            String host = URI.create(url).getHost();
            if (host == null || !(host.equals("cdn.modrinth.com") || host.endsWith(".modrinth.com"))) throw new IllegalStateException("unexpected host");
            String name = v.fileName().replaceAll("[\\\\/:*?\"<>|]", "_");
            if (!name.toLowerCase(Locale.ROOT).endsWith(".zip")) name += ".zip";
            if (v.size() > 250_000_000L) throw new IllegalStateException("over 250 MB");
            Path target = this.dir.resolve(name).normalize();
            if (!target.startsWith(this.dir)) throw new IllegalStateException("bad name");
            Path tmp = this.dir.resolve(name + ".part");
            HttpRequest req = HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofMinutes(3)).header("User-Agent", "TurtMod (Minecraft mod)").GET().build();
            HttpResponse<Path> res = HTTP.send(req, HttpResponse.BodyHandlers.ofFile(tmp));
            if (res.statusCode() / 100 != 2) {
               Files.deleteIfExists(tmp);
               throw new IllegalStateException("download " + res.statusCode());
            }
            Files.move(tmp, target, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            this.state.put(key, "Installed");
            net.minecraft.class_310.method_1551().execute(() -> {
               this.scanInstalled();
               this.refresh.run();
            });
         } catch (Exception ex) {
            this.state.put(key, "Failed: " + ex.getMessage());
         }
      });
   }

   private static Version newest(List<Version> vs) {
      for (Version v : vs) if (v.gameVersions().startsWith("✓")) return v;
      return vs.isEmpty() ? null : vs.get(0);
   }

   // ------------------------------------------------------------------ render

   private float px, py, pw, ph;

   @Override
   public void method_25394(class_332 ctx, int mx, int my, float delta) {
      com.turtmod.ui.shell.ShellTheme.refresh();   // kit theme colours
      this.hits.clear();
      class_327 f = this.field_22793;
      int sw = this.field_22789, sh = this.field_22790;
      ctx.method_25294(0, 0, sw, sh, 0xB0000000);
      this.pw = Math.min(560, sw - 16);
      this.ph = Math.min(360, sh - 16);
      this.px = (sw - this.pw) / 2f;
      this.py = (sh - this.ph) / 2f;
      Paint.shadow(ctx, px, py, pw, ph, 10, 10, 0xFF000000);
      com.turtmod.ui.kit.PixelBox.round(ctx, px, py, pw, ph, 10, TurtMenuScreen.PANEL);
      if (this.open != null) this.renderDetails(ctx, f, mx, my);
      else this.renderBrowse(ctx, f, mx, my);
      super.method_25394(ctx, mx, my, delta);
   }

   private float chip(class_332 ctx, class_327 f, int mx, int my, float x, float y, String label, boolean on, Object payload) {
      float w = f.method_1727(label) * 0.75f + 12;
      boolean hov = mx >= x && mx < x + w && my >= y && my < y + 13;
      com.turtmod.ui.kit.TurtButton.chip(ctx, f, x, y, w, 13, label, on, mx, my, 0.75f);
      this.hits.add(new Object[]{x, y, w, 13f, payload});
      return x + w + 3;
   }

   private void button(class_332 ctx, class_327 f, int mx, int my, float x, float y, float w, String label, boolean accent, Object payload) {
      boolean hov = mx >= x && mx < x + w && my >= y && my < y + 15;
      com.turtmod.ui.kit.TurtButton.legacy(ctx, f, x, y, w, 15, label, accent ? TurtMenuScreen.ACCENT : TurtMenuScreen.SURFACE_2, mx, my, 0.8f);
      this.hits.add(new Object[]{x, y, w, 15f, payload});
   }

   private void renderBrowse(class_332 ctx, class_327 f, int mx, int my) {
      Paint.text(ctx, f, "Get packs", px + 12, py + 11, TurtMenuScreen.TEXT);
      float sx = px + 74, swd = pw - 86 - 60;
      com.turtmod.ui.kit.PixelBox.round(ctx, sx, py + 6, swd, 17, 5, TurtMenuScreen.SURFACE);
      String shown = this.query.isEmpty() ? "Search Modrinth packs, press Enter" : this.query + (com.turtmod.ui.Motion.caretOn() ? "_" : "");
      Paint.text(ctx, f, Paint.fit(f, shown, swd - 10, 1f), sx + 6, py + 11, this.query.isEmpty() ? TurtMenuScreen.FAINT : TurtMenuScreen.TEXT);
      this.button(ctx, f, mx, my, px + pw - 66, py + 7, 54, "Back", false, "back");
      // sort + categories
      float cx = px + 12, cy = py + 29;
      Paint.textScaled(ctx, f, "Sort", cx, cy + 3.5f, 0.75f, TurtMenuScreen.FAINT);
      cx += 22;
      for (int i = 0; i < SORTS.length; i++) cx = this.chip(ctx, f, mx, my, cx, cy, SORT_NAMES[i], this.sort == i, new int[]{0, i});
      cx = px + 12;
      cy += 16;
      for (int i = 0; i < CATS.length; i++) {
         float w = f.method_1727(CAT_NAMES[i]) * 0.75f + 12;
         if (cx + w > px + pw - 12) break;
         cx = this.chip(ctx, f, mx, my, cx, cy, CAT_NAMES[i], this.cat == i, new int[]{1, i});
      }
      Paint.textScaled(ctx, f, this.status, px + 12, py + ph - 14, 0.7f, TurtMenuScreen.FAINT);
      // card grid
      float top = py + 64, bottom = py + ph - 20;
      int cols = pw > 420 ? 3 : 2;
      float gap = 6, cw = (pw - 24 - gap * (cols - 1)) / cols, ch = 52;
      List<Pack> list = this.results;
      int rows = (list.size() + cols - 1) / cols;
      float content = rows * (ch + gap) + (this.more ? 22 : 0);
      this.maxScroll = Math.max(0, content - (bottom - top));
      this.scroll = Math.max(0, Math.min(this.scroll, this.maxScroll));
      ctx.method_44379((int) px, (int) top, (int) (px + pw), (int) bottom);
      for (int i = 0; i < list.size(); i++) {
         Pack p = list.get(i);
         float x = px + 12 + (i % cols) * (cw + gap), y = top + (i / cols) * (ch + gap) - this.scroll;
         if (y + ch < top || y > bottom) continue;
         boolean hov = mx >= x && mx < x + cw && my >= y && my < y + ch && my >= top && my < bottom;
         com.turtmod.ui.kit.PixelBox.round(ctx, x, y, cw, ch, 7, hov ? TurtMenuScreen.SURFACE_2 : TurtMenuScreen.SURFACE);
         com.turtmod.ui.kit.PixelBox.round(ctx, x + 6, y + 6, 40, 40, 6, com.turtmod.ui.menu.TurtMenuScreen.SURFACE);
         if (!WebImages.draw(ctx, p.icon(), (int) x + 8, (int) y + 8, 36, 36, 96)) {
            String l = p.title().isEmpty() ? "?" : p.title().substring(0, 1).toUpperCase(Locale.ROOT);
            Paint.text(ctx, f, l, x + 26 - f.method_1727(l) / 2f, y + 22, TurtMenuScreen.MUTED);
         }
         float tx = x + 52, tw = cw - 58;
         Paint.text(ctx, f, Paint.fit(f, p.title(), tw, 1f), tx, y + 7, TurtMenuScreen.TEXT);
         Paint.textScaled(ctx, f, Paint.fit(f, "by " + p.author() + " · " + compact(p.downloads()) + " ↓", tw / 0.7f, 1f), tx, y + 19, 0.7f, TurtMenuScreen.MUTED);
         float tagX = tx;
         for (String c : p.cats()) {
            float w = f.method_1727(c) * 0.6f + 8;
            if (tagX + w > x + cw - 6) break;
            com.turtmod.ui.kit.PixelBox.round(ctx, tagX, y + 33, w, 10, 5, com.turtmod.ui.menu.TurtMenuScreen.SURFACE_2);
            Paint.textScaled(ctx, f, c, tagX + 4, y + 35.5f, 0.6f, TurtMenuScreen.MUTED);
            tagX += w + 3;
         }
         String st = this.state.get(p.id());
         String badge = st != null && st.startsWith("Downloading") ? "Downloading" : this.isInstalled(p) ? "Installed" : null;
         if (badge != null) {
            float bw = f.method_1727(badge) * 0.6f + 8;
            com.turtmod.ui.kit.PixelBox.round(ctx, x + cw - bw - 5, y + 5, bw, 10, 5, badge.equals("Installed") ? 0xFF2E5B3A : 0xFF3A4A5E);
            Paint.textScaled(ctx, f, badge, x + cw - bw - 1, y + 7.5f, 0.6f, 0xFFFFFFFF);
         }
         if (my >= top && my < bottom) this.hits.add(new Object[]{x, y, cw, ch, p});
      }
      if (this.more) {
         float ly = top + rows * (ch + gap) - this.scroll;
         if (ly < bottom && ly + 16 > top) this.button(ctx, f, mx, my, px + pw / 2f - 40, ly, 80, "Load more", false, "more");
      }
      ctx.method_44380();
   }

   private void renderDetails(class_332 ctx, class_327 f, int mx, int my) {
      Pack p = this.open;
      this.button(ctx, f, mx, my, px + 10, py + 8, 46, "‹ Back", false, "close");
      com.turtmod.ui.kit.PixelBox.round(ctx, px + 12, py + 30, 56, 56, 8, com.turtmod.ui.menu.TurtMenuScreen.SURFACE);
      WebImages.draw(ctx, p.icon(), (int) px + 15, (int) py + 33, 50, 50, 128);
      Paint.textScaled(ctx, f, Paint.fit(f, p.title(), (pw - 200) / 1.2f, 1f), px + 76, py + 32, 1.2f, TurtMenuScreen.TEXT);
      Paint.textScaled(ctx, f, "by " + p.author() + " · " + compact(p.downloads()) + " downloads", px + 76, py + 47, 0.75f, TurtMenuScreen.MUTED);
      String st = this.state.get(p.id());
      Version best = newest(this.versions);
      boolean inst = this.isInstalled(p);
      String main = st != null && st.startsWith("Downloading") ? "Downloading..." : inst ? "Installed" : "Install";
      if (best != null) this.button(ctx, f, mx, my, px + 76, py + 60, 90, main, !inst, new Object[]{p, best});
      if (st != null && st.startsWith("Failed")) Paint.textScaled(ctx, f, st, px + 172, py + 64, 0.7f, 0xFFFF8A80);
      // left: description + gallery (scrolls); right: versions
      float colW = pw * 0.58f, top = py + 94, bottom = py + ph - 10;
      ctx.method_44379((int) px + 8, (int) top, (int) (px + colW), (int) bottom);
      float y = top - this.dscroll;
      if (!this.gallery.isEmpty()) {
         float gw = (colW - 24) / 3f, gh = gw * 0.56f;
         for (int i = 0; i < this.gallery.size() && i < 6; i++) {
            float gx = px + 12 + (i % 3) * (gw + 4), gy = y + (i / 3) * (gh + 4);
            com.turtmod.ui.kit.PixelBox.round(ctx, gx, gy, gw, gh, 4, com.turtmod.ui.menu.TurtMenuScreen.SURFACE);
            WebImages.draw(ctx, this.gallery.get(i), (int) gx, (int) gy, (int) gw, (int) gh, 480);
         }
         y += ((Math.min(6, this.gallery.size()) + 2) / 3) * (gh + 4) + 4;
      }
      for (String para : this.body.split("\n")) {
         if (para.isBlank()) {
            y += 4;
            continue;
         }
         for (net.minecraft.class_5481 line : f.method_1728(class_2561.method_43470(para.trim()), (int) ((colW - 24) / 0.8f))) {
            ctx.method_51448().pushMatrix();
            ctx.method_51448().translate(px + 12, y);
            ctx.method_51448().scale(0.8f, 0.8f);
            ctx.method_51430(f, line, 0, 0, TurtMenuScreen.MUTED, false);
            ctx.method_51448().popMatrix();
            y += 8;
         }
      }
      this.dmax = Math.max(0, y + this.dscroll - bottom + 6);
      ctx.method_44380();
      float vx = px + colW + 8, vw = pw - colW - 18;
      Paint.textScaled(ctx, f, "VERSIONS", vx, top, 0.7f, TurtMenuScreen.FAINT);
      if (!this.detailStatus.isEmpty()) Paint.textScaled(ctx, f, this.detailStatus, vx, top + 12, 0.75f, TurtMenuScreen.MUTED);
      float vy = top + 10;
      for (Version v : this.versions) {
         if (vy + 24 > bottom) break;
         boolean hov = mx >= vx && mx < vx + vw && my >= vy && my < vy + 22;
         com.turtmod.ui.kit.PixelBox.round(ctx, vx, vy, vw, 22, 5, hov ? TurtMenuScreen.SURFACE_2 : TurtMenuScreen.SURFACE);
         Paint.textScaled(ctx, f, Paint.fit(f, v.name().isEmpty() ? v.number() : v.name(), (vw - 50) / 0.75f, 1f), vx + 5, vy + 3, 0.75f, TurtMenuScreen.TEXT);
         Paint.textScaled(ctx, f, v.gameVersions(), vx + 5, vy + 13, 0.65f, v.gameVersions().startsWith("✓") ? 0xFF5AD16B : TurtMenuScreen.FAINT);
         float bw = 40, bx = vx + vw - bw - 4;
         boolean bh = mx >= bx && mx < bx + bw && my >= vy + 4 && my < vy + 18;
         com.turtmod.ui.kit.PixelBox.round(ctx, bx, vy + 4, bw, 14, 4, bh ? TurtMenuScreen.ACCENT : TurtMenuScreen.SURFACE_2);
         Paint.textScaled(ctx, f, "Install", bx + 6, vy + 7.5f, 0.7f, bh ? TurtMenuScreen.ACCENT_INK : TurtMenuScreen.TEXT);
         this.hits.add(new Object[]{bx, vy + 4, bw, 14f, new Object[]{p, v}});
         vy += 25;
      }
   }

   private static String compact(long n) {
      if (n >= 1_000_000) return String.format(Locale.ROOT, "%.1fM", n / 1e6);
      if (n >= 1_000) return String.format(Locale.ROOT, "%.1fk", n / 1e3);
      return Long.toString(n);
   }

   // ------------------------------------------------------------------ input

   @Override
   public boolean method_25402(class_11909 click, boolean doubled) {
      double mx = click.comp_4798(), my = click.comp_4799();
      for (int i = this.hits.size() - 1; i >= 0; i--) {
         Object[] h = this.hits.get(i);
         float x = (float) h[0], y = (float) h[1], w = (float) h[2], hh = (float) h[3];
         if (mx < x || mx >= x + w || my < y || my >= y + hh) continue;
         Object pl = h[4];
         if ("back".equals(pl)) this.method_25419();
         else if ("close".equals(pl)) this.open = null;
         else if ("more".equals(pl)) this.search(true);
         else if (pl instanceof int[] sel) {
            if (sel[0] == 0) this.sort = sel[1];
            else this.cat = sel[1];
            this.search(false);
         } else if (pl instanceof Pack p) this.openPack(p);
         else if (pl instanceof Object[] pv) this.install((Pack) pv[0], (Version) pv[1]);
         com.turtmod.ui.TurtSounds.click();
         return true;
      }
      return super.method_25402(click, doubled);
   }

   @Override
   public boolean method_25401(double mx, double my, double h, double v) {
      if (this.open != null) this.dscroll = (float) Math.max(0, Math.min(this.dmax, this.dscroll - v * 24));
      else this.scroll = (float) Math.max(0, Math.min(this.maxScroll, this.scroll - v * 30));
      return true;
   }

   @Override
   public boolean method_25400(class_11905 input) {
      if (this.open != null) return true;
      int cp = input.comp_4793();
      if (cp >= 32 && cp != 127 && this.query.length() < 60) this.query += new String(Character.toChars(cp));
      return true;
   }

   @Override
   public boolean method_25404(class_11908 input) {
      int key = input.comp_4795();
      if (key == 256) {
         if (this.open != null) this.open = null;
         else this.method_25419();
         return true;
      }
      if (this.open != null) return super.method_25404(input);
      if (key == 259 && !this.query.isEmpty()) {
         this.query = this.query.substring(0, this.query.length() - 1);
         return true;
      }
      if (key == 257 || key == 335) {
         this.search(false);
         return true;
      }
      return super.method_25404(input);
   }

   @Override
   public void method_25419() {
      this.field_22787.method_1507(this.parent);
   }

   @Override
   public boolean method_25421() {
      return false;
   }
}
