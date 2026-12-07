package com.turtmod.ui.menu;

import com.mojang.authlib.GameProfile;
import com.turtmod.config.TurtModConfig;
import com.turtmod.config.TurtModConfigScreenFactory.ModuleKind;
import com.turtmod.mixin.client.BossBarHudAccessor;
import com.turtmod.mixin.client.InGameHudPreviewAccess;
import com.turtmod.mixin.client.PlayerListEntryInvoker;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.class_124;
import net.minecraft.class_1259;
import net.minecraft.class_1799;
import net.minecraft.class_2561;
import net.minecraft.class_2960;
import net.minecraft.class_266;
import net.minecraft.class_269;
import net.minecraft.class_274;
import net.minecraft.class_310;
import net.minecraft.class_327;
import net.minecraft.class_332;
import net.minecraft.class_337;
import net.minecraft.class_338;
import net.minecraft.class_345;
import net.minecraft.class_640;
import net.minecraft.class_9015;
import net.minecraft.class_9334;

/**
 * Round 12 phase 6.2: previews drawn by the REAL renderers - vanilla's own scoreboard, boss bar, title, chat and
 * tab list code (so every TurtMod mixin on them applies exactly as in game), and TurtMod's own HUD drawers.
 * In a world they show your real data where there is some; in the main menu they get sample data.
 */
public final class RealPreviews {
   private RealPreviews() {
   }

   /** Sample tab entries while the tab-list preview draws (read by TabPreviewMixin); null otherwise. */
   public static volatile List<class_640> TAB;

   public static boolean has(ModuleKind k) {
      return switch (k) {
         case SCOREBOARD, BOSS_BAR, TITLES, CHAT_TWEAKS, NICK_HIDER, TAB_TWEAKS, PING_DISPLAY, SATURATION, ITEM_COUNTER, POTION_COUNTER, ELYTRA_HUD,
            SLOT_LOCK, SHULKER_TOOLTIPS, ENCHANT_GLINT, DEATH_COORDS, TOTEM_POPS -> true;
         default -> false;
      };
   }

   /** Set by a preview when it shows your real game data (not the sample). */
   private static boolean live;

   public static void render(class_332 ctx, class_310 mc, TurtModConfig c, ModuleKind k, float x, float y, float w, float h, float t) {
      // just the HUD itself: no background picture, no labels (user: "only hud with every setting")
      live = mc.field_1724 != null && switch (k) {
         case SATURATION, ITEM_COUNTER, POTION_COUNTER, ELYTRA_HUD, SLOT_LOCK -> true;
         default -> false;
      };
      int ix = (int) x, iy = (int) y, iw = (int) w, ih = (int) h;
      switch (k) {
         case SCOREBOARD -> scoreboard(ctx, mc, c, x, y, w, h);
         case BOSS_BAR -> bossBar(ctx, mc, c, x, y, w, h, t);
         case TITLES -> titles(ctx, mc, c, x, y, w, h);
         case CHAT_TWEAKS, NICK_HIDER -> chat(ctx, mc, c, x, y, w, h);
         case TAB_TWEAKS, PING_DISPLAY -> tab(ctx, mc, c, x, y, w, h);
         case SATURATION -> saturation(ctx, mc, c, x, y, w, h, t);
         case ITEM_COUNTER -> com.turtmod.hud.ItemCounterFeature.renderPreview(ctx, mc, c, ix, iy, iw, ih - 12);
         case POTION_COUNTER -> com.turtmod.hud.PotionCounterFeature.renderPreview(ctx, mc, c, ix, iy, iw, ih - 12);
         case ELYTRA_HUD -> com.turtmod.hud.ElytraPitchFeature.renderPreview(ctx, mc, c, ix, iy, iw, ih - 12, t);
         case SLOT_LOCK -> slotLock(ctx, mc, c, x, y, w, h);
         case SHULKER_TOOLTIPS -> shulker(ctx, mc, x, y, w, h);
         case ENCHANT_GLINT -> glint(ctx, x, y, w, h);
         case DEATH_COORDS -> death(ctx, mc, c, x, y, w, h);
         case TOTEM_POPS -> pops(ctx, mc, c, x, y, w, h, t);
         default -> {
         }
      }
      boolean hidden = switch (k) {
         case SCOREBOARD -> c.visual.hideScoreboard;
         case BOSS_BAR -> c.visual.bossBarTweaks && c.visual.bossBarHide;
         case TITLES -> c.visual.titleHide && c.visual.subtitleHide && c.visual.actionBarHide;
         default -> false;
      };
      if (hidden) caption(ctx, mc.field_1772, "Hidden by your settings", x, y, w, h);   // otherwise the box would just be empty
   }

   // ------------------------------------------------------------------ helpers

   /** One of your real world pictures, dimmed (never a drawn scene); plain dark when you have none. */
   private static void backdrop(class_332 ctx, float x, float y, float w, float h) {
      class_2960 pic = null;
      for (com.turtmod.utils.PlayData.Recent r : com.turtmod.utils.PlayData.recent()) {
         pic = r.isWorld() ? com.turtmod.ui.shell.ShellImages.worldIcon(r.id) : com.turtmod.ui.shell.ShellImages.serverPicture(r.id);
         if (pic != null) break;
      }
      if (pic != null) {
         com.turtmod.ui.shell.ShellImages.drawCover(ctx, pic, x, y, w, h, -1);
         ctx.method_25294((int) x, (int) y, (int) (x + w), (int) (y + h), 0x55000000);
      } else {
         ctx.method_25294((int) x, (int) y, (int) (x + w), (int) (y + h), 0xFF161B22);
      }
   }

   private static void caption(class_332 ctx, class_327 f, String s, float x, float y, float w, float h) {
      float tw = f.method_1727(s) * 0.7f;
      com.turtmod.ui.kit.PixelBox.round(ctx, x + w - tw - 12, y + h - 13, tw + 8, 10, 3, 0xCC14171B);
      Paint.textScaled(ctx, f, s, x + w - tw - 8, y + h - 11.5f, 0.7f, TurtMenuScreen.MUTED);
   }

   private static class_1799 stack(String id) {
      return net.minecraft.class_7923.field_41178.method_10223(class_2960.method_60656(id))
         .map(r -> new class_1799(r.comp_349())).orElse(class_1799.field_8037);
   }

   private static final Map<String, class_1799> STACKS = new java.util.HashMap<>();

   private static class_1799 st(String id) {
      return STACKS.computeIfAbsent(id, RealPreviews::stack);
   }

   // ------------------------------------------------------------------ scoreboard: vanilla sidebar code

   private static class_269 board;
   private static class_266 objective;

   private static class_266 sampleObjective() {
      if (objective == null) {
         board = new class_269();
         objective = board.method_1168("turtmod_preview", class_274.field_1468,
            class_2561.method_43470("PvP Arena").method_27695(class_124.field_1054, class_124.field_1067),
            class_274.class_275.field_1472, false, null);
         String[] names = {"Kills", "Deaths", "Streak", "Coins", "Online"};
         int[] vals = {12, 3, 5, 1450, 87};
         for (int i = 0; i < names.length; i++) board.method_1180(class_9015.method_55422(names[i]), objective).method_55410(vals[i]);
      }
      return objective;
   }

   private static void scoreboard(class_332 ctx, class_310 mc, TurtModConfig c, float x, float y, float w, float h) {
      class_266 obj = sampleObjective();
      if (mc.field_1687 != null) {   // your server's real sidebar when it has one
         class_266 real = mc.field_1687.method_8428().method_1189(net.minecraft.class_8646.field_45157);
         if (real != null) {
            obj = real;
            live = true;
         }
      }
      int sw = ctx.method_51421(), sh = ctx.method_51443();
      ctx.method_51448().pushMatrix();
      ctx.method_51448().translate(x + w - 6 - sw, y + (h - 12) / 2f - sh / 2f);
      ((InGameHudPreviewAccess) mc.field_1705).turtmod$sidebar(ctx, obj);
      ctx.method_51448().popMatrix();
   }

   // ------------------------------------------------------------------ boss bar: vanilla boss bar HUD

   private static final UUID BAR1 = UUID.nameUUIDFromBytes("turtmod-preview-bar-1".getBytes());
   private static final UUID BAR2 = UUID.nameUUIDFromBytes("turtmod-preview-bar-2".getBytes());

   private static void bossBar(class_332 ctx, class_310 mc, TurtModConfig c, float x, float y, float w, float h, float t) {
      class_337 hud = mc.field_1705.method_1740();
      Map<UUID, class_345> bars = ((BossBarHudAccessor) hud).turtmod$bars();
      boolean sample = bars.isEmpty();
      live = !sample;
      if (sample) {
         float p = 0.35f + 0.6f * (0.5f + 0.5f * (float) Math.sin(t * 0.7f));
         bars.put(BAR1, new class_345(BAR1, class_2561.method_43470("Ender Dragon"), p, class_1259.class_1260.field_5788, class_1259.class_1261.field_5795, false, false, false));
         bars.put(BAR2, new class_345(BAR2, class_2561.method_43470("Wave 3 of 5"), 0.6f, class_1259.class_1260.field_5785, class_1259.class_1261.field_5791, false, false, false));
      }
      int sw = ctx.method_51421();
      try {
         ctx.method_51448().pushMatrix();
         ctx.method_51448().translate(x + w / 2f - sw / 2f, y + 4);
         hud.method_1796(ctx);
         ctx.method_51448().popMatrix();
      } finally {
         if (sample) {
            bars.remove(BAR1);
            bars.remove(BAR2);
         }
      }
   }

   // ------------------------------------------------------------------ titles: vanilla title + action bar code

   private static void titles(class_332 ctx, class_310 mc, TurtModConfig c, float x, float y, float w, float h) {
      InGameHudPreviewAccess a = (InGameHudPreviewAccess) mc.field_1705;
      class_2561 t0 = a.turtmod$getTitle(), s0 = a.turtmod$getSubtitle(), o0 = a.turtmod$getOverlay();
      int tt = a.turtmod$getTitleTicks(), fi = a.turtmod$getFadeIn(), st = a.turtmod$getStay(), fo = a.turtmod$getFadeOut();
      int ot = a.turtmod$getOverlayTicks();
      boolean tint = a.turtmod$getOverlayTinted();
      float sw = ctx.method_51421(), sh = ctx.method_51443();
      try {
         a.turtmod$setTitle(class_2561.method_43470("Victory!").method_27692(class_124.field_1065));
         a.turtmod$setSubtitle(class_2561.method_43470("You won the duel"));
         a.turtmod$setFadeIn(10);
         a.turtmod$setStay(70);
         a.turtmod$setFadeOut(20);
         a.turtmod$setTitleTicks(50);   // middle of "stay": fully visible
         a.turtmod$setOverlay(class_2561.method_43470("+3 kills").method_27692(class_124.field_1060));
         a.turtmod$setOverlayTicks(60);
         a.turtmod$setOverlayTinted(false);
         // the whole screen in miniature, so a moved / resized title shows where it really sits
         float k = Math.min(w / sw, (h - 12) / sh);
         ctx.method_25294((int) (x + w / 2f - sw * k / 2f), (int) y, (int) (x + w / 2f + sw * k / 2f), (int) (y + sh * k), 0x30000000);
         ctx.method_51448().pushMatrix();
         ctx.method_51448().translate(x + w / 2f - sw * k / 2f, y);
         ctx.method_51448().scale(k, k);
         a.turtmod$title(ctx, mc.method_61966());
         a.turtmod$overlay(ctx, mc.method_61966());
         ctx.method_51448().popMatrix();
      } finally {
         a.turtmod$setTitle(t0);
         a.turtmod$setSubtitle(s0);
         a.turtmod$setTitleTicks(tt);
         a.turtmod$setFadeIn(fi);
         a.turtmod$setStay(st);
         a.turtmod$setFadeOut(fo);
         a.turtmod$setOverlay(o0);
         a.turtmod$setOverlayTicks(ot);
         a.turtmod$setOverlayTinted(tint);
      }
   }

   // ------------------------------------------------------------------ chat: a second, real vanilla chat HUD

   private static class_338 chat;
   private static int chatSig;
   private static long chatSigAt;
   private static final com.google.gson.Gson GSON = new com.google.gson.Gson();

   private static class_338 sampleChat(class_310 mc, TurtModConfig c) {
      long now = System.currentTimeMillis();
      if (chat == null || now - chatSigAt > 600) {   // settings change -> rebuild (lines are styled as they are added)
         chatSigAt = now;
         int sig = GSON.toJson(c).hashCode();
         if (chat == null || sig != chatSig) {
            chatSig = sig;
            class_338 ch = new class_338(mc);
            String me = mc.method_1548().method_1676();
            ch.method_1812(class_2561.method_43470("Welcome to the arena!").method_27692(class_124.field_1065));
            ch.method_1812(class_2561.method_43470(me + " joined the game").method_27692(class_124.field_1054));
            ch.method_1812(class_2561.method_43470("<Alex> gl hf"));
            ch.method_1812(class_2561.method_43470("<" + me + "> gg"));
            ch.method_1812(com.turtmod.combat.TotemPopCounter.sampleChat("Alex", 3));
            chat = ch;
         }
      }
      return chat;
   }

   private static void chat(class_332 ctx, class_310 mc, TurtModConfig c, float x, float y, float w, float h) {
      class_338 ch = sampleChat(mc, c);
      int sh = ctx.method_51443();
      ctx.method_51448().pushMatrix();
      ctx.method_51448().translate(x + 2, y + h - 16 - (sh - 40));
      ch.method_75804(ctx, mc.field_1772, mc.field_1705.method_1738(), -1000, -1000, true, false);
      ctx.method_51448().popMatrix();
   }

   // ------------------------------------------------------------------ tab list: vanilla tab list code

   private static List<class_640> sampleTab;

   private static List<class_640> sampleTab(class_310 mc) {
      if (sampleTab == null) {
         List<class_640> l = new ArrayList<>();
         String[] names = {mc.method_1548().method_1676(), "Alex", "Steve", "Notch", "Builder_42"};
         int[] ping = {12, 48, 96, 180, 320};
         for (int i = 0; i < names.length; i++) {
            class_640 e = new class_640(new GameProfile(UUID.nameUUIDFromBytes(("turtmod-preview-" + names[i]).getBytes()), names[i]), false);
            ((PlayerListEntryInvoker) e).turtmod$setLatency(ping[i]);
            l.add(e);
         }
         sampleTab = l;
      }
      return sampleTab;
   }

   private static void tab(class_332 ctx, class_310 mc, TurtModConfig c, float x, float y, float w, float h) {
      boolean live = mc.method_1562() != null && mc.field_1687 != null && mc.method_1562().method_45732().size() > 1;
      if (live) RealPreviews.live = true;
      else TAB = sampleTab(mc);
      try {
         class_269 sb = live ? mc.field_1687.method_8428() : (sampleObjective() != null ? board : null);
         ctx.method_51448().pushMatrix();
         ctx.method_51448().translate(x - 25, y);
         mc.field_1705.method_1750().method_1919(ctx, (int) w + 50, sb, null);
         ctx.method_51448().popMatrix();
      } finally {
         TAB = null;
      }
   }

   // ------------------------------------------------------------------ saturation: vanilla food bar + the real overlay

   private static void saturation(class_332 ctx, class_310 mc, TurtModConfig c, float x, float y, float w, float h, float t) {
      int food = 17;
      float sat = 20f * (0.5f + 0.5f * (float) Math.sin(t * 0.8f));
      net.minecraft.class_4174 held = st("golden_apple").method_58694(class_9334.field_50075);
      if (mc.field_1724 != null) {
         food = mc.field_1724.method_7344().method_7586();
         sat = mc.field_1724.method_7344().method_7589();
         held = com.turtmod.hud.SaturationFeature.heldFood(mc);
      }
      if (!c.hud.saturationFoodPreview) held = null;
      float k = Math.max(1f, Math.min(2.5f, (w - 20) / 85f));
      ctx.method_51448().pushMatrix();
      ctx.method_51448().translate(x + w / 2f, y + (h - 12) / 2f);
      ctx.method_51448().scale(k, k);
      com.turtmod.hud.SaturationFeature.renderPreview(ctx, mc, c, 41, -4, food, sat, held);
      ctx.method_51448().popMatrix();
   }

   // ------------------------------------------------------------------ slot lock: hotbar + the real padlock

   private static final String[] HOTBAR = {"totem_of_undying", "netherite_sword", "end_crystal", "obsidian", "respawn_anchor", "glowstone", "golden_apple", "ender_pearl", "experience_bottle"};

   private static void slotLock(class_332 ctx, class_310 mc, TurtModConfig c, float x, float y, float w, float h) {
      float k = Math.min(2f, (w - 12) / 182f);
      ctx.method_51448().pushMatrix();
      ctx.method_51448().translate(x + w / 2f - 91 * k, y + (h - 12) / 2f - 11 * k);
      ctx.method_51448().scale(k, k);
      ctx.method_52706(net.minecraft.class_10799.field_56883, class_2960.method_60656("hud/hotbar"), 0, 0, 182, 22);
      for (int i = 0; i < 9; i++) {
         class_1799 s = mc.field_1724 != null ? mc.field_1724.method_31548().method_5438(i) : st(HOTBAR[i]);
         int sx = 3 + i * 20, sy = 3;
         ctx.method_51427(s, sx, sy);
         ctx.method_51431(mc.field_1772, s, sx, sy);
         boolean locked = mc.field_1724 != null ? com.turtmod.visual.SlotLock.isLocked(i) : (i == 0 || i == 2);
         if (locked) com.turtmod.visual.SlotLock.drawLock(ctx, sx, sy);
      }
      ctx.method_51448().popMatrix();
   }

   // ------------------------------------------------------------------ shulker tooltip: the real tooltip

   private static class_1799 shulkerStack;

   private static void shulker(class_332 ctx, class_310 mc, float x, float y, float w, float h) {
      if (shulkerStack == null) {
         class_1799 box = stack("shulker_box");
         List<class_1799> items = new ArrayList<>();
         String[] ids = {"totem_of_undying", "end_crystal", "obsidian", "ender_pearl", "golden_apple", "respawn_anchor", "glowstone", "experience_bottle", "cobweb"};
         for (int i = 0; i < 27; i++) {
            class_1799 s = i % 4 == 3 ? class_1799.field_8037 : stack(ids[i % ids.length]);
            if (!s.method_7960()) s.method_7939(Math.min(s.method_7914(), 1 + (i * 7) % 64));
            items.add(s);
         }
         box.method_57379(class_9334.field_49622, net.minecraft.class_9288.method_57493(items));
         box.method_57379(class_9334.field_50239, class_2561.method_43470("PvP Kit"));
         shulkerStack = box;
      }
      // the item in a slot, and its real tooltip (vanilla tooltip code + TurtMod's grid) next to it
      int sx = (int) (x + 10), sy = (int) (y + 12);
      ctx.method_25294(sx - 1, sy - 1, sx + 17, sy + 17, 0xFF8B8B8B);
      ctx.method_25294(sx, sy, sx + 16, sy + 16, 0xFF373737);
      ctx.method_51427(shulkerStack, sx, sy);
      class_327 f = mc.field_1772;
      List<net.minecraft.class_5684> parts = new ArrayList<>();
      for (class_2561 l : net.minecraft.class_437.method_25408(mc, shulkerStack)) parts.add(net.minecraft.class_5684.method_32662(l.method_30937()));
      shulkerStack.method_32347().ifPresent(d -> parts.add(parts.isEmpty() ? 0 : 1, net.minecraft.class_5684.method_32663(d)));
      int tw = 0, th = parts.size() == 1 ? -2 : 0;
      for (net.minecraft.class_5684 p : parts) {
         tw = Math.max(tw, p.method_32664(f));
         th += p.method_32661(f);
      }
      float ox = sx + 22, oy = sy + 4;
      float k = Math.min(1f, Math.min((x + w - 8 - ox) / (tw + 8f), (y + h - 18 - oy) / (th + 8f)));
      ctx.method_51448().pushMatrix();
      ctx.method_51448().translate(ox + 4 * k, oy + 4 * k);
      ctx.method_51448().scale(k, k);
      ctx.method_51435(f, parts, 0, 0, (scrW, scrH, px, py, ww, hh) -> new org.joml.Vector2i(px, py), null);   // vanilla tooltip drawer
      ctx.method_51448().popMatrix();
   }

   // ------------------------------------------------------------------ glint: real enchanted items

   private static List<class_1799> glintStacks;

   private static void glint(class_332 ctx, float x, float y, float w, float h) {
      if (glintStacks == null) {
         glintStacks = new ArrayList<>();
         for (String id : new String[]{"netherite_sword", "netherite_chestplate", "bow", "mace"}) {
            class_1799 s = stack(id);
            s.method_57379(class_9334.field_49641, true);
            glintStacks.add(s);
         }
      }
      int n = glintStacks.size();
      float k = Math.max(1.5f, Math.min(3f, (w - 20) / (n * 20f)));
      float total = n * 20 * k;
      for (int i = 0; i < n; i++) {
         ctx.method_51448().pushMatrix();
         ctx.method_51448().translate(x + w / 2f - total / 2f + i * 20 * k + 2 * k, y + (h - 12) / 2f - 8 * k);
         ctx.method_51448().scale(k, k);
         ctx.method_51427(glintStacks.get(i), 0, 0);
         ctx.method_51448().popMatrix();
      }
   }

   // ------------------------------------------------------------------ death coords: vanilla death screen look + the real panel

   private static void death(class_332 ctx, class_310 mc, TurtModConfig c, float x, float y, float w, float h) {
      ctx.method_25296((int) x, (int) y, (int) (x + w), (int) (y + h), 0x60500000, 0xA0803030);   // vanilla death screen gradient
      class_327 f = mc.field_1772;
      class_2561 title = class_2561.method_43471("deathScreen.title");
      ctx.method_51448().pushMatrix();
      ctx.method_51448().translate(x + w / 2f, y + 14);
      ctx.method_51448().scale(2f, 2f);
      ctx.method_27534(f, title, 0, 0, 0xFFFFFFFF);
      ctx.method_51448().popMatrix();
      if (!c.misc.deathCoords) return;
      ctx.method_51448().pushMatrix();
      ctx.method_51448().translate(x, y + 42 - h / 4f - 30);
      com.turtmod.hud.DeathCoordsFeature.drawPanel(ctx, f, com.turtmod.hud.DeathCoordsFeature.previewText(), (int) w, (int) h);
      ctx.method_51448().popMatrix();
   }

   // ------------------------------------------------------------------ totem pops: the real line + chat message

   private static void pops(class_332 ctx, class_310 mc, TurtModConfig c, float x, float y, float w, float h, float t) {
      class_327 f = mc.field_1772;
      int n = 1 + (int) (t / 1.2f) % 10;
      class_2561 line = com.turtmod.combat.TotemPopCounter.sampleLine("Alex", n, c.combat.totemPopSeparator);
      float s = com.turtmod.combat.TotemPopCounter.lineScalePublic(c);
      // nametag (vanilla nametag background) + the under-crosshair line, both the module's real text
      int lw = f.method_27525(line);
      float cx = x + w / 2f;
      ctx.method_25294(Math.round(cx - lw / 2f - 1), (int) y + 15, Math.round(cx + lw / 2f + 1), (int) y + 25, 0x40000000);
      ctx.method_51439(f, line, Math.round(cx - lw / 2f), (int) y + 16, 0xFFFFFFFF, false);
      if (c.combat.totemPopTargetLine) {
         ctx.method_51448().pushMatrix();
         ctx.method_51448().translate(cx - lw * s / 2f, y + (h - 12) / 2f);
         ctx.method_51448().scale(s, s);
         ctx.method_51439(f, line, 0, 0, 0xFFFFFFFF, true);
         ctx.method_51448().popMatrix();
      }
      if (c.combat.totemPopChat) {
         class_2561 msg = com.turtmod.combat.TotemPopCounter.sampleChat("Alex", n);
         int mw = f.method_27525(msg);
         ctx.method_25294((int) x + 4, (int) (y + h - 32), (int) x + 8 + mw, (int) (y + h - 22), 0x80000000);
         ctx.method_51439(f, msg, (int) x + 6, (int) (y + h - 31), 0xFFFFFFFF, true);
      }
   }
}
