package com.turtmod.config;

import com.turtmod.ui.menu.Paint;
import com.turtmod.ui.menu.TurtMenuScreen;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.class_10799;
import net.minecraft.class_1109;
import net.minecraft.class_11905;
import net.minecraft.class_11908;
import net.minecraft.class_11909;
import net.minecraft.class_2561;
import net.minecraft.class_2960;
import net.minecraft.class_310;
import net.minecraft.class_327;
import net.minecraft.class_332;
import net.minecraft.class_437;
import net.minecraft.class_7923;

/**
 * Searchable picker in the TurtMod menu style: lists every id from a registry with a friendly name, a check
 * box, and a live preview (particle thumbnail / play-sound button). Clicking a row toggles it in the backing
 * config list (saved live). Used by Hide Particles and Mute Sounds. Just start typing to search.
 */
public class RegistryPickerScreen extends class_437 {
   private final class_437 parent;
   private final String titleText;
   private final String subtitle;
   private final List<String> allIds;
   private final List<String> selected;
   private final Runnable onSave;
   private final PreviewType preview;

   public enum PreviewType {
      NONE,
      SOUND,
      PARTICLE
   }

   private final List<String> filtered = new ArrayList<>();
   private static final Map<String, List<class_2960>> PARTICLE_FRAMES = new HashMap<>();
   private String query = "";
   private boolean onlySelected;
   private float scroll, scrollTarget, maxScroll, open, time;
   private long lastNs = System.nanoTime();
   private final int rowH;
   private final int thumb;
   private float lx, ly, lw, lh, bClearX, bDoneX, bY, tabAllX, tabSelX, tabW1, tabW2, tabY;

   public RegistryPickerScreen(class_437 parent, String title, String subtitle,
                               List<String> allIds, List<String> selected, Runnable onSave, PreviewType preview) {
      super(class_2561.method_43470(title));
      this.parent = parent;
      this.titleText = title;
      this.subtitle = subtitle;
      this.allIds = allIds;
      this.selected = selected;
      this.onSave = onSave;
      this.preview = preview == null ? PreviewType.NONE : preview;
      this.thumb = this.preview == PreviewType.PARTICLE ? 18 : 0;
      this.rowH = this.preview == PreviewType.PARTICLE ? 24 : 18;
   }

   @Override
   protected void method_25426() {
      this.rebuild();
   }

   private void rebuild() {
      this.filtered.clear();
      String q = this.query.trim().toLowerCase(Locale.ROOT);
      for (String id : this.allIds) {
         if (this.onlySelected && !this.selected.contains(id)) continue;
         // Match either the raw id OR the friendly name, so people can search "campfire smoke" too.
         if (q.isEmpty() || id.toLowerCase(Locale.ROOT).contains(q) || prettify(id).toLowerCase(Locale.ROOT).contains(q)) {
            this.filtered.add(id);
         }
      }
   }

   /** "minecraft:campfire_cosy_smoke" → "Campfire Cosy Smoke" — a readable name most people recognise. */
   private static String prettify(String id) {
      String path = id.contains(":") ? id.substring(id.indexOf(':') + 1) : id;
      StringBuilder sb = new StringBuilder();
      for (String part : path.split("[_/]")) {
         if (part.isEmpty()) {
            continue;
         }
         if (sb.length() > 0) {
            sb.append(' ');
         }
         sb.append(Character.toUpperCase(part.charAt(0))).append(part.substring(1));
      }
      return sb.length() == 0 ? path : sb.toString();
   }

   @Override
   public void method_25394(class_332 ctx, int mx, int my, float delta) {
      com.turtmod.ui.shell.ShellTheme.refresh();   // kit theme colours
      long now = System.nanoTime();
      float dt = Math.min((now - this.lastNs) / 1e9f, 0.1f);
      this.lastNs = now;
      this.time += dt;
      this.open = Paint.approach(this.open, 1f, dt, 14f);
      this.scroll = Paint.approach(this.scroll, this.scrollTarget, dt, 18f);
      class_327 f = this.field_22793;
      int sw = this.field_22789, sh = this.field_22790;
      float pw = com.turtmod.ui.kit.PanelSize.w(sw), ph = com.turtmod.ui.kit.PanelSize.h(sh);
      float px = (sw - pw) / 2f, py = (sh - ph) / 2f + (1f - this.open) * 6f;
      Paint.shadow(ctx, px, py, pw, ph, 10, 10, 0xFF000000);
      com.turtmod.ui.kit.PixelBox.round(ctx, px, py, pw, ph, 10, TurtMenuScreen.PANEL);

      // header: title + search
      Paint.uiText(ctx, f, this.titleText, px + 12, py + 11, TurtMenuScreen.TEXT);
      float sx = px + 22 + Paint.uiWidth(f, this.titleText), sy = py + 7, sW = pw - (sx - px) - 10, sH = 17;
      com.turtmod.ui.kit.PixelBox.round(ctx, sx, sy, sW, sH, 5, this.query.isEmpty() ? TurtMenuScreen.SURFACE : Paint.mix(TurtMenuScreen.SURFACE, TurtMenuScreen.ACCENT, 0.18f));
      String shownQ = this.query.isEmpty() ? "Type to search" : this.query + ((this.time % 1f) < 0.5f ? "_" : "");
      Paint.uiText(ctx, f, Paint.uiFit(f, shownQ, sW - 14, 1f), sx + 7, sy + 5, this.query.isEmpty() ? TurtMenuScreen.FAINT : TurtMenuScreen.TEXT);

      // tabs: All / Selected (n)
      this.tabY = py + 30;
      String t1 = "All", t2 = "Selected (" + this.selected.size() + ")";
      this.tabAllX = px + 8;
      this.tabW1 = Paint.uiWidth(f, t1) + 12;
      this.tabSelX = this.tabAllX + this.tabW1;
      this.tabW2 = Paint.uiWidth(f, t2) + 12;
      Paint.uiText(ctx, f, t1, this.tabAllX + 6, this.tabY, !this.onlySelected ? TurtMenuScreen.TEXT : TurtMenuScreen.MUTED);
      if (!this.onlySelected) com.turtmod.ui.kit.PixelBox.round(ctx, this.tabAllX + 6, this.tabY + 12, this.tabW1 - 12, 1.5f, 1, TurtMenuScreen.ACCENT);
      Paint.uiText(ctx, f, t2, this.tabSelX + 6, this.tabY, this.onlySelected ? TurtMenuScreen.TEXT : TurtMenuScreen.MUTED);
      if (this.onlySelected) com.turtmod.ui.kit.PixelBox.round(ctx, this.tabSelX + 6, this.tabY + 12, this.tabW2 - 12, 1.5f, 1, TurtMenuScreen.ACCENT);
      if (this.subtitle != null) {
         String sub = Paint.uiFit(f, this.subtitle, pw - (this.tabSelX + this.tabW2 - px) - 16, 0.75f);
         Paint.uiTextScaled(ctx, f, sub, px + pw - 10 - Paint.uiWidth(f, sub) * Paint.eff(0.75f), this.tabY + 2, 0.75f, TurtMenuScreen.FAINT);
      }
      Paint.rect(ctx, px, py + 45, pw, 1, TurtMenuScreen.LINE);

      // list
      this.lx = px + 8;
      this.ly = py + 50;
      this.lw = pw - 16;
      this.lh = ph - 50 - (this.preview == PreviewType.PARTICLE ? 44 : 28);
      ctx.method_44379((int) lx, (int) ly, (int) (lx + lw), (int) (ly + lh));
      String hoveredId = null;
      if (this.filtered.isEmpty()) {
         String m = this.onlySelected ? "Nothing selected yet." : "Nothing matches that search.";
         Paint.uiText(ctx, f, m, lx + lw / 2f - Paint.uiWidth(f, m) / 2f, ly + lh / 2f - 4, TurtMenuScreen.FAINT);
      }
      int first = Math.max(0, (int) (this.scroll / this.rowH));
      for (int i = first; i < this.filtered.size(); i++) {
         float y = ly + i * this.rowH - this.scroll;
         if (y > ly + lh) break;
         String id = this.filtered.get(i);
         boolean on = this.selected.contains(id);
         boolean hov = mx >= lx && mx < lx + lw && my >= Math.max(y, ly) && my < Math.min(y + this.rowH, ly + lh);
         if (hov) {
            com.turtmod.ui.kit.PixelBox.round(ctx, lx, y + 1, lw, this.rowH - 2, 5, TurtMenuScreen.ROW_HOVER);
            hoveredId = id;
         }
         float bx = lx + 6, by = y + (this.rowH - 10) / 2f;
         com.turtmod.ui.kit.PixelBox.round(ctx, bx, by, 10, 10, 3, on ? TurtMenuScreen.ACCENT : TurtMenuScreen.TRACK_OFF);
         if (on) {
            Paint.line(ctx, bx + 2.2f, by + 5.2f, bx + 4.3f, by + 7.3f, 1.4f, TurtMenuScreen.ACCENT_INK);
            Paint.line(ctx, bx + 4.3f, by + 7.3f, bx + 8f, by + 2.8f, 1.4f, TurtMenuScreen.ACCENT_INK);
         }
         String pretty = prettify(id);
         float tx = lx + 22, ty = y + (this.rowH - 8) / 2f;
         Paint.uiText(ctx, f, pretty, tx, ty, on ? TurtMenuScreen.TEXT : TurtMenuScreen.MUTED);
         float rightPad = this.preview == PreviewType.NONE ? 6 : 28;
         Paint.uiTextScaled(ctx, f, Paint.uiFit(f, id, lw - (tx - lx) - Paint.uiWidth(f, pretty) - rightPad - 8, 0.75f),
            tx + Paint.uiWidth(f, pretty) + 6, ty + 1.5f, 0.75f, TurtMenuScreen.FAINT);
         if (this.preview == PreviewType.PARTICLE) {
            this.drawParticleThumb(ctx, id, Math.round(lx + lw - this.thumb - 6), Math.round(y + (this.rowH - this.thumb) / 2f), this.thumb);
         } else if (this.preview == PreviewType.SOUND) {
            float pvX = lx + lw - 22;
            boolean hp = mx >= pvX && mx < pvX + 16 && my >= y + 2 && my < y + this.rowH - 2;
            com.turtmod.ui.kit.PixelBox.round(ctx, pvX, y + 2, 16, this.rowH - 4, 4, hp ? TurtMenuScreen.ACCENT : TurtMenuScreen.SURFACE);
            Paint.uiText(ctx, f, "▶", pvX + 5, ty, hp ? TurtMenuScreen.ACCENT_INK : TurtMenuScreen.MUTED);
         }
      }
      this.maxScroll = Math.max(0, this.filtered.size() * this.rowH - lh);
      this.scrollTarget = Math.max(0, Math.min(this.scrollTarget, this.maxScroll));
      ctx.method_44380();
      if (this.maxScroll > 0) {
         float thumbH = Math.max(16, lh * lh / (this.filtered.size() * (float) this.rowH));
         float thumbY = ly + this.scroll / this.maxScroll * (lh - thumbH);
         com.turtmod.ui.kit.PixelBox.round(ctx, lx + lw + 2, thumbY, 2, thumbH, 1, 0x55FFFFFF);
      }
      if (this.preview == PreviewType.PARTICLE) {
         String hint = "Hover a particle to see what it is";
         if (hoveredId != null) {
            String info = descriptionFor(hoveredId);
            hint = info != null ? prettify(hoveredId) + ": " + info : prettify(hoveredId);
         }
         Paint.uiText(ctx, f, Paint.uiFit(f, hint, lw - 8, 1f), lx + 4, ly + lh + 6, hoveredId != null ? TurtMenuScreen.TEXT : TurtMenuScreen.FAINT);
      }

      // footer
      this.bY = py + ph - 21;
      Paint.rect(ctx, px, this.bY - 5, pw, 1, TurtMenuScreen.LINE);
      Paint.uiText(ctx, f, this.filtered.size() + " shown", px + 12, this.bY + 4, TurtMenuScreen.MUTED);
      float bx = px + pw - 10;
      bx -= Paint.uiWidth(f, "Done") + 14;
      this.bDoneX = bx;
      this.button(ctx, f, mx, my, bx, "Done", TurtMenuScreen.ACCENT, TurtMenuScreen.ACCENT_INK);
      bx -= Paint.uiWidth(f, "Clear all") + 14 + 4;
      this.bClearX = bx;
      this.button(ctx, f, mx, my, bx, "Clear all", TurtMenuScreen.SURFACE, TurtMenuScreen.DANGER);
   }

   private void button(class_332 ctx, class_327 f, int mx, int my, float x, String label, int fill, int text) {
      float w = Paint.uiWidth(f, label) + 14;
      boolean hov = mx >= x && mx < x + w && my >= this.bY && my < this.bY + 15;
      com.turtmod.ui.kit.TurtButton.legacy(ctx, f, x, this.bY, w, 15, label, fill, mx, my, 1f);
   }

   /** Short "what/when" blurbs for the common particles people actually want to hide. Null = no blurb. */
   private static String descriptionFor(String id) {
      String p = id.contains(":") ? id.substring(id.indexOf(':') + 1) : id;
      return switch (p) {
         case "explosion", "explosion_emitter" -> "The puff from a TNT / creeper / firework explosion";
         case "poof" -> "The small puff when a mob dies or spawns";
         case "crit" -> "The stars on a critical hit";
         case "enchanted_hit" -> "The cyan sparks when you hit with a Sharpness weapon";
         case "sweep_attack" -> "The arc from a sword sweep attack";
         case "damage_indicator" -> "The hearts/particles shown when an entity takes damage";
         case "smoke", "large_smoke" -> "Smoke — torches, fire, extinguishing, etc.";
         case "campfire_cosy_smoke", "campfire_signal_smoke" -> "The smoke column rising from a campfire";
         case "flame" -> "The flames on torches, fire and furnaces";
         case "lava" -> "The sparks that pop out of lava";
         case "cloud" -> "Small white puffs (e.g. when a mob dies)";
         case "splash" -> "Water splashes (swimming, rain, dripping)";
         case "bubble", "bubble_pop", "bubble_column_up" -> "Underwater bubbles";
         case "heart" -> "The hearts when animals breed or a tamed mob is happy";
         case "angry_villager" -> "The angry cloud above a villager/mob";
         case "happy_villager" -> "The green sparkles (villager trade, bone-mealing)";
         case "portal" -> "The purple swirl of a nether portal / enderman";
         case "enchant" -> "The glyphs flowing to an enchanting table";
         case "note" -> "The music note from a note block";
         case "firework" -> "Firework rocket spark trail";
         case "totem_of_undying" -> "The green swirl when a Totem saves you";
         case "dripping_water", "falling_water", "dripping_lava", "falling_lava" -> "Drips falling from blocks above";
         case "witch" -> "The purple spell particles around a witch";
         case "effect", "entity_effect", "ambient_entity_effect" -> "The swirls from a potion effect on a mob";
         case "dust", "dust_color_transition" -> "Redstone dust particles";
         case "electric_spark" -> "Sparks from a lightning-charged copper";
         case "sculk_charge", "sculk_charge_pop", "sculk_soul" -> "The dark particles spreading from sculk";
         case "soul", "soul_fire_flame" -> "Soul fire / soul sand flame";
         case "snowflake" -> "Falling snow in snowy biomes";
         case "dripping_honey", "falling_honey", "landing_honey" -> "Honey dripping from a beehive/block";
         default -> null;
      };
   }

   private void drawParticleThumb(class_332 ctx, String id, int x, int y, int size) {
      com.turtmod.ui.kit.PixelBox.round(ctx, x, y, size, size, 3, 0xFF0D1015);
      drawChecker(ctx, x, y, size, size);
      List<class_2960> frames = particleFrames(id);
      if (!frames.isEmpty()) {
         int frame = (int) ((System.currentTimeMillis() / 90L) % (long) frames.size());
         ctx.method_25302(class_10799.field_56883, frames.get(frame), x, y, 0.0F, 0.0F, size, size, 16, 16, 16, 16);
      }
   }

   @Override
   public boolean method_25402(class_11909 click, boolean doubled) {
      double mx = click.comp_4798(), my = click.comp_4799();
      class_327 f = this.field_22793;
      if (my >= this.bY && my < this.bY + 15) {
         if (mx >= this.bDoneX && mx < this.bDoneX + Paint.uiWidth(f, "Done") + 14) {
            this.method_25419();
            return true;
         }
         if (mx >= this.bClearX && mx < this.bClearX + Paint.uiWidth(f, "Clear all") + 14) {
            this.selected.clear();
            this.onSave.run();
            this.rebuild();
            return true;
         }
      }
      if (my >= this.tabY - 3 && my < this.tabY + 13) {
         if (mx >= this.tabAllX && mx < this.tabAllX + this.tabW1) { this.onlySelected = false; this.scrollTarget = 0; this.rebuild(); return true; }
         if (mx >= this.tabSelX && mx < this.tabSelX + this.tabW2) { this.onlySelected = true; this.scrollTarget = 0; this.rebuild(); return true; }
      }
      if (click.method_74245() == 0 && mx >= this.lx && mx < this.lx + this.lw && my >= this.ly && my < this.ly + this.lh) {
         int idx = (int) ((my - this.ly + this.scroll) / this.rowH);
         if (idx >= 0 && idx < this.filtered.size()) {
            String id = this.filtered.get(idx);
            if (this.preview == PreviewType.SOUND && mx >= this.lx + this.lw - 22) {
               this.previewEntry(id);
               return true;
            }
            if (!this.selected.remove(id)) this.selected.add(id);
            this.onSave.run();
            if (this.onlySelected) this.rebuild();
            return true;
         }
      }
      return super.method_25402(click, doubled);
   }

   /** Play the clicked sound (particles use an inline thumbnail instead). */
   private void previewEntry(String id) {
      if (this.preview != PreviewType.SOUND) {
         return;
      }
      class_310 mc = class_310.method_1551();
      class_2960 rid = class_2960.method_12829(id);
      if (mc == null || rid == null) {
         return;
      }
      try {
         class_7923.field_41172.method_10223(rid).ifPresent(entry ->
            mc.method_1483().method_4873(class_1109.method_4758(entry.comp_349(), 1.0F)));
      } catch (Throwable ignored) {
         // Preview is best-effort; never let a bad entry break the picker.
      }
   }

   /**
    * Texture frame identifiers for a particle. Reads the particle's {@code particles/<id>.json}
    * "textures" list, keeping only frames whose PNG actually exists; if none resolve it falls back to
    * {@code particle/<id>(_N).png} naming. Cached per id.
    */
   private static List<class_2960> particleFrames(String id) {
      return PARTICLE_FRAMES.computeIfAbsent(id, key -> {
         List<class_2960> frames = new ArrayList<>();
         class_310 mc = class_310.method_1551();
         class_2960 pid = class_2960.method_12829(key);
         if (pid == null || mc == null) {
            return frames;
         }
         net.minecraft.class_3300 rm = mc.method_1478();
         class_2960 jsonId = class_2960.method_60655(pid.method_12836(), "particles/" + pid.method_12832() + ".json");
         rm.method_14486(jsonId).ifPresent(res -> {
            try (java.io.BufferedReader reader = res.method_43039()) {
               com.google.gson.JsonObject obj = com.google.gson.JsonParser.parseReader(reader).getAsJsonObject();
               if (obj.has("textures")) {
                  for (com.google.gson.JsonElement el : obj.getAsJsonArray("textures")) {
                     class_2960 t = class_2960.method_12829(el.getAsString());
                     if (t != null) {
                        class_2960 tex = class_2960.method_60655(t.method_12836(), "textures/particle/" + t.method_12832() + ".png");
                        if (rm.method_14486(tex).isPresent()) {
                           frames.add(tex);
                        }
                     }
                  }
               }
            } catch (Exception ignored) {
            }
         });
         if (frames.isEmpty()) {
            class_2960 single = class_2960.method_60655(pid.method_12836(), "textures/particle/" + pid.method_12832() + ".png");
            if (rm.method_14486(single).isPresent()) {
               frames.add(single);
            } else {
               for (int i = 0; i < 16; i++) {
                  class_2960 numbered = class_2960.method_60655(pid.method_12836(), "textures/particle/" + pid.method_12832() + "_" + i + ".png");
                  if (rm.method_14486(numbered).isPresent()) {
                     frames.add(numbered);
                  } else if (i > 0) {
                     break;
                  }
               }
            }
         }
         return frames;
      });
   }

   /** Light/dark checkerboard so a particle's true colours read against any background. */
   private static void drawChecker(class_332 ctx, int x, int y, int w, int h) {
      int cell = 4;
      for (int row = 0; row * cell < h; row++) {
         for (int col = 0; col * cell < w; col++) {
            if (((row + col) & 1) == 0) {
               continue;
            }
            int x0 = x + col * cell;
            int y0 = y + row * cell;
            ctx.method_25294(x0, y0, Math.min(x0 + cell, x + w), Math.min(y0 + cell, y + h), 0x22FFFFFF);
         }
      }
   }

   @Override
   public boolean method_25401(double mouseX, double mouseY, double h, double v) {
      this.scrollTarget = (float) Math.max(0, Math.min(this.maxScroll, this.scrollTarget - v * 30));
      return true;
   }

   @Override
   public boolean method_25400(class_11905 input) {
      char ch = (char) input.comp_4793();
      if (ch >= ' ' && ch != 127 && this.query.length() < 40) {
         this.query += ch;
         this.scrollTarget = 0;
         this.rebuild();
         return true;
      }
      return super.method_25400(input);
   }

   @Override
   public boolean method_25404(class_11908 input) {
      int key = input.comp_4795();
      if (key == 259 && !this.query.isEmpty()) {
         this.query = this.query.substring(0, this.query.length() - 1);
         this.rebuild();
         return true;
      }
      if (key == 256 && !this.query.isEmpty()) {
         this.query = "";
         this.rebuild();
         return true;
      }
      return super.method_25404(input);
   }

   @Override
   public void method_25419() {
      this.onSave.run();
      if (this.field_22787 != null) this.field_22787.method_1507(this.parent);
   }

   /** Don't pause the (singleplayer) world while open, so previewed particles tick and are visible. */
   @Override
   public boolean method_25421() {
      return false;
   }
}
