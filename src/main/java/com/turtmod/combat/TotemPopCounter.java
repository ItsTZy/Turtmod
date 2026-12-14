package com.turtmod.combat;

import com.turtmod.TurtModClient;
import com.turtmod.config.TurtModConfig;
import com.turtmod.mixin.client.ChatHudAccessor;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.class_1109;
import net.minecraft.class_124;
import net.minecraft.class_1297;
import net.minecraft.class_1657;
import net.minecraft.class_1799;
import net.minecraft.class_1802;
import net.minecraft.class_2561;
import net.minecraft.class_2583;
import net.minecraft.class_2960;
import net.minecraft.class_303;
import net.minecraft.class_310;
import net.minecraft.class_332;
import net.minecraft.class_338;
import net.minecraft.class_5250;
import net.minecraft.class_7923;

/**
 * Totem Pop Counter. Built from what the most used counters do (uku's TotemCounter 5M downloads, Totem Tweaks,
 * Totem Plus, Better Totem Counter), own code:
 *  - "Name | -3" on nametags (+ optional tab list), colored 1-2 green, 3-4 dark green, 5-6 yellow, 7-8 gold, 9+ red;
 *  - chat "Name popped 3 totems." / "Name died after popping 4 totems.", one line per player edited in place;
 *  - resets: per life (death packet, death animation, or a chat death message naming them), until YOU die,
 *    or manual only; always on world/server change, round-end lines and the reset key;
 *  - optional message distance, pop sound, offhand warning and low-totem alert for yourself.
 * Only entity event 35 counts (one hook), keyed by UUID.
 */
public final class TotemPopCounter {
   private static final Map<UUID, Integer> POPS = new HashMap<>();
   private static final Map<UUID, String> NAMES = new HashMap<>();
   private static final Map<UUID, class_303> LINES = new HashMap<>();   // last chat line per player (edit in place)
   private static final Set<UUID> DEAD = new HashSet<>();               // already handled this death
   private static Object lastWorld;
   private static final String[] ROUND_END = {"has won the round", "has won the game", "winners:", "winner:", "match complete", "match result"};
   private static final String[] DEATH_WORDS = {" was ", " died", " fell ", " drowned", " burned", " blew up", " hit the ground",
      " starved", " suffocated", " withered", " froze", " went up in flames", " walked into", " tried to swim", " discovered the floor",
      " didn't want to live", " experienced kinetic", " left the confines", " went off with a bang"};

   public static boolean debug;           // /turtmod pops debug: print every pop/death/reset to chat
   private static boolean saying;          // our own debug lines must not feed onChat
   private static UUID lastHit;
   private static long lastHitMs;

   private static int ownTotems = -1;
   private static long alertUntil;
   private static String alertText;
   private static int alertColor;

   private TotemPopCounter() {
   }

   private static TurtModConfig active() {
      TurtModConfig c = TurtModClient.getConfig();
      return c != null && c.misc.enabled && c.combat.totemPopCounter ? c : null;
   }

   private static void checkWorld(class_310 mc) {
      if (mc.field_1687 != lastWorld) {   // new world / server: start over
         if (lastWorld != null || mc.field_1687 == null) dbg("reset: world / server changed");
         lastWorld = mc.field_1687;
         reset();
         ownTotems = -1;
      }
   }

   /** Menu live preview: the preview dummy "pops" (counted + set as your target, no chat line). */
   public static void previewPop(class_1657 p) {
      onAttack(p);
      POPS.merge(p.method_5667(), 1, Integer::sum);
      NAMES.put(p.method_5667(), p.method_7334().name());
   }

   /** Menu live preview ended: forget the dummy again. */
   public static void previewClear(UUID id) {
      POPS.remove(id);
      NAMES.remove(id);
      LINES.remove(id);
      if (id.equals(lastHit)) {
         lastHit = null;
         lastHitRef = new java.lang.ref.WeakReference<>(null);
      }
   }

   public static void reset() {
      POPS.clear();
      NAMES.clear();
      LINES.clear();
      DEAD.clear();
   }

   /** Called on the game thread for every entity status packet. */
   public static void onStatus(class_1297 entity, byte status) {
      class_310 mc = class_310.method_1551();
      checkWorld(mc);
      if (!(entity instanceof class_1657 player)) return;
      UUID id = player.method_5667();
      if (status == 3) {   // death
         dbg("status 3 (death) for " + player.method_5477().getString());
         died(id, player.method_5477().getString());
         return;
      }
      if (status != 35) return;   // 35 = death protection used (totem or any death_protection item)
      if (player != mc.field_1724) com.turtmod.visual.HitboxGradientRenderer.popGhost(player);
      TurtModConfig c = active();
      boolean self = player == mc.field_1724;
      if (c == null) dbg("status 35 for " + player.method_5477().getString() + " -> module OFF, counted silently");
      if (c != null && c.combat.totemPopIgnoreSelf && self) {
         dbg("status 35 for you -> ignored (Ignore Self is on)");
         return;
      }
      DEAD.remove(id);
      int n = POPS.merge(id, 1, Integer::sum);
      NAMES.put(id, player.method_5477().getString());
      if (c != null) dbg("status 35 for " + player.method_5477().getString() + " -> counted, now " + n
         + (mc.field_1724 != null && mc.field_1724 != player ? String.format(Locale.ROOT, " (%.0f blocks)", mc.field_1724.method_5739(player)) : ""));
      if (c == null) return;
      boolean near = self || c.combat.totemPopRange <= 0 || mc.field_1724 == null
         || mc.field_1724.method_5739(player) <= c.combat.totemPopRange;
      if (!near) return;   // still counted, just not announced
      if (c.combat.totemPopChat) {
         say(mc, id, self ? "You" : player.method_5477().getString(), " popped ", n, n == 1 ? " totem." : " totems.");
      }
      if (c.combat.totemPopSound && !self) sound(mc, "block.note_block.pling", 0.6F + Math.min(n, 10) * 0.08F);
   }

   private static void died(UUID id, String name) {
      if (!DEAD.add(id)) return;
      if (POPS.containsKey(id)) dbg("death of " + name + " -> handled (" + POPS.get(id) + " pops)");
      TurtModConfig c = active();
      class_310 mc = class_310.method_1551();
      boolean self = mc.field_1724 != null && mc.field_1724.method_5667().equals(id);
      Integer n = POPS.get(id);
      if (n != null && n > 0 && c != null && c.combat.totemPopChat && mc.field_1724 != null) {
         say(mc, id, self ? "You" : name, " died after popping ", n, n == 1 ? " totem." : " totems.");
      }
      TurtModConfig.PopReset mode = c == null || c.combat.totemPopReset == null ? TurtModConfig.PopReset.PER_LIFE : c.combat.totemPopReset;
      switch (mode) {
         case PER_LIFE -> {
            POPS.remove(id);
            NAMES.remove(id);
            LINES.remove(id);
         }
         case UNTIL_I_DIE -> {
            if (self) {
               POPS.clear();
               NAMES.clear();
               LINES.clear();
            }
         }
         case MANUAL -> {
         }
      }
   }

   /** One chat line per player that gets replaced instead of spamming new ones. */
   private static void say(class_310 mc, UUID id, String name, String middle, int n, String end) {
      if (mc.field_1724 == null) return;
      class_5250 msg = class_2561.method_43470(name).method_27692(class_124.field_1068)
         .method_10852(class_2561.method_43470(middle).method_27692(class_124.field_1080))
         .method_10852(class_2561.method_43470(String.valueOf(n)).method_10862(class_2583.field_24360.method_36139(color(n))))
         .method_10852(class_2561.method_43470(end).method_27692(class_124.field_1080));
      TurtModConfig c = active();
      class_338 chat = mc.field_1705 == null ? null : mc.field_1705.method_1743();
      if (chat instanceof ChatHudAccessor acc && c != null && c.combat.totemPopEditChat) {
         class_303 old = LINES.get(id);
         if (old != null && acc.turtmod$messages().remove(old)) acc.turtmod$refresh();
         mc.field_1724.method_7353(com.turtmod.ui.TurtChat.message(msg), false);
         if (!acc.turtmod$messages().isEmpty()) LINES.put(id, acc.turtmod$messages().get(0));   // newest is first
      } else {
         mc.field_1724.method_7353(com.turtmod.ui.TurtChat.message(msg), false);
      }
   }

   private static void sound(class_310 mc, String id, float pitch) {
      try {
         class_7923.field_41172.method_10223(class_2960.method_60656(id))
            .ifPresent(e -> mc.method_1483().method_4873(class_1109.method_4758(e.comp_349(), pitch)));
      } catch (RuntimeException ignored) {
      }
   }

   /** Once per tick: deaths the packet missed, and your own totem count for the warnings. */
   public static void tick(class_310 mc) {
      if (mc.field_1687 == null || mc.field_1724 == null) return;
      checkWorld(mc);
      if (!POPS.isEmpty() || !DEAD.isEmpty()) {
         for (class_1657 p : mc.field_1687.method_18456()) {
            UUID id = p.method_5667();
            if (p.field_6213 > 0) {
               if (POPS.containsKey(id)) died(id, p.method_5477().getString());
            } else if (p.method_5805()) {
               DEAD.remove(id);   // alive again: its next death counts
            }
         }
      }
      cachedOwnTotems = countOwnTotems(mc);   // once per tick (the Totems Left HUD reads this every frame)
      TurtModConfig c = active();
      if (c == null || (!c.combat.totemLowAlert && !c.combat.totemOffhandWarning)) {
         ownTotems = -1;
         return;
      }
      int now = cachedOwnTotems;   // already counted above (was a second inventory scan)
      if (c.combat.totemLowAlert && ownTotems > 0 && now < ownTotems && mc.field_1724.method_5805()) {
         if (now == 1) alert(mc, "LAST TOTEM", 0xFFFFAA00);
         else if (now == 0) alert(mc, "NO TOTEMS LEFT", 0xFFFF5555);
      }
      ownTotems = now;
   }

   private static void alert(class_310 mc, String text, int color) {
      alertText = text;
      alertColor = color;
      alertUntil = System.currentTimeMillis() + 1800L;
      sound(mc, "block.note_block.bass", 0.7F);
   }

   public static int cachedOwnTotems;

   public static int countOwnTotems(class_310 mc) {
      var inv = mc.field_1724.method_31548();
      int n = 0;
      for (int s = 0; s < inv.method_5439(); s++) {
         class_1799 st = inv.method_5438(s);
         if (!st.method_7960() && st.method_31574(class_1802.field_8288)) n += st.method_7947();
      }
      return n;
   }

   /** HUD: offhand warning (pulsing red screen edge) and the low-totem alert text. */
   public static void renderHud(class_332 ctx, class_310 mc) {
      TurtModConfig c = active();
      if (c == null || mc.field_1724 == null || mc.field_1690.field_1842) return;
      int sw = ctx.method_51421(), sh = ctx.method_51443();
      if (c.combat.totemOffhandWarning && mc.field_1724.method_5805() && ownTotems > 0
         && !mc.field_1724.method_6079().method_31574(class_1802.field_8288)
         && !mc.field_1724.method_6047().method_31574(class_1802.field_8288)) {
         float pulse = 0.55f + 0.45f * (float) Math.sin(System.currentTimeMillis() / 180.0);
         int a = Math.round(120 * pulse);
         int e = Math.max(8, sw / 40);
         ctx.method_25296(0, 0, sw, e, (a << 24) | 0xFF2020, 0x00FF2020);
         ctx.method_25296(0, sh - e, sw, sh, 0x00FF2020, (a << 24) | 0xFF2020);
         for (int i = 0; i < e; i++) {
            int ai = Math.round(a * (1f - i / (float) e));
            ctx.method_25294(i, 0, i + 1, sh, (ai << 24) | 0xFF2020);
            ctx.method_25294(sw - i - 1, 0, sw - i, sh, (ai << 24) | 0xFF2020);
         }
      }
      long left = alertUntil - System.currentTimeMillis();
      if (alertText != null && left > 0) {
         int a = Math.max(8, Math.round(255 * Math.min(1f, left / 400f)));
         var f = mc.field_1772;
         ctx.method_51448().pushMatrix();
         ctx.method_51448().translate(sw / 2f, sh / 2f - 40f);
         ctx.method_51448().scale(2f, 2f);
         ctx.method_51433(f, alertText, -f.method_1727(alertText) / 2, -4, (a << 24) | (alertColor & 0xFFFFFF), true);
         ctx.method_51448().popMatrix();
      }
   }

   /** Round-end lines reset everyone; a death message naming a tracked player counts as their death (works out of range). */
   public static void onChat(class_2561 message) {
      if (message == null || saying || (POPS.isEmpty() && DEAD.isEmpty())) return;
      String raw = message.getString();
      String s = raw.toLowerCase(Locale.ROOT);
      if (s.contains("popped")) return;   // our own lines
      for (String k : ROUND_END) {
         if (s.contains(k)) {
            dbg("reset: round-end line \"" + raw + "\"");
            reset();
            return;
         }
      }
      for (Map.Entry<UUID, String> e : NAMES.entrySet()) {
         String name = e.getValue();
         int at = raw.indexOf(name);
         if (at < 0) continue;
         String after = raw.substring(at + name.length());
         for (String w : DEATH_WORDS) {
            if (after.startsWith(w)) {
               UUID id = e.getKey();
               dbg("death from chat line \"" + raw + "\"");
               class_310.method_1551().execute(() -> died(id, name));   // not while the chat line is being added
               return;
            }
         }
      }
   }

   private static void dbg(String text) {
      if (!debug) return;
      class_310 mc = class_310.method_1551();
      if (mc.field_1724 == null) return;
      saying = true;
      try {
         mc.field_1724.method_7353(class_2561.method_43470("[pop debug] ").method_27692(class_124.field_1065)
            .method_10852(class_2561.method_43470(text).method_27692(class_124.field_1080)), false);
      } finally {
         saying = false;
      }
   }

   /** Chat dump for /turtmod pops list. */
   public static String summary() {
      if (POPS.isEmpty()) return "No pops tracked.";
      StringBuilder b = new StringBuilder();
      for (Map.Entry<UUID, Integer> e : POPS.entrySet()) {
         if (b.length() > 0) b.append(", ");
         b.append(NAMES.getOrDefault(e.getKey(), "?")).append(" -").append(e.getValue());
      }
      return b.toString();
   }

   /** Melee hits remember the player, so the target line keeps showing them for a few seconds. */
   public static void onAttack(class_1297 target) {
      if (target instanceof class_1657 p) {
         lastHit = p.method_5667();
         lastHitRef = new java.lang.ref.WeakReference<>(p);
         lastHitMs = System.currentTimeMillis();
      }
   }

   // ------------------------------------------------------------------ Target Pops HUD (HUD editor element)

   private static java.lang.ref.WeakReference<class_1657> lastHitRef = new java.lang.ref.WeakReference<>(null);
   private static UUID cacheId;
   private static int cacheN = -1;
   private static boolean cacheSep;
   private static class_2561 cacheLine;
   private static int lastW = 60;

   public static boolean lineEnabled(TurtModConfig c) {
      return c != null && c.misc.enabled && c.combat.totemPopCounter && c.combat.totemPopTargetLine;
   }

   private static float lineScale(TurtModConfig c) {
      return Math.max(0.5f, Math.min(3f, c.hud.totemPopLineScalePercent / 100f));
   }

   public static int lineWidth(TurtModConfig c) {
      return Math.max(10, Math.round(lastW * lineScale(c)));
   }

   public static int lineHeight(TurtModConfig c) {
      return Math.round(9 * lineScale(c));
   }

   public static int lineX(class_310 mc, TurtModConfig c) {
      int w = lineWidth(c);
      if (c.hud.totemPopLineX < 0) return mc.method_22683().method_4486() / 2 - w / 2;
      return com.turtmod.hud.HudEditorFeature.placeX(mc, c.hud.totemPopLineX, w);
   }

   public static int lineY(class_310 mc, TurtModConfig c) {
      int h = lineHeight(c);
      if (c.hud.totemPopLineY < 0) return mc.method_22683().method_4502() / 2 + 12;
      return com.turtmod.hud.HudEditorFeature.placeY(mc, c.hud.totemPopLineY, h);
   }

   /** "Name | -3" for the player you aim at (or hit last): works when servers hide nametags. Movable in the HUD editor. */
   public static void renderTarget(class_332 ctx, class_310 mc) {
      TurtModConfig c = TurtModClient.getConfig();
      if (!lineEnabled(c) || mc.field_1724 == null || mc.field_1687 == null || mc.field_1690.field_1842) return;
      boolean edit = mc.field_1755 instanceof com.turtmod.hud.HudEditorScreen;
      class_1657 who = null;
      if (mc.field_1692 instanceof class_1657 p && p != mc.field_1724) who = p;
      if (who == null && System.currentTimeMillis() - lastHitMs < 5000) who = lastHitRef.get();
      class_2561 line;
      if (who != null && pops(who.method_5667()) > 0) {
         int n = pops(who.method_5667());
         if (!who.method_5667().equals(cacheId) || n != cacheN || cacheSep != c.combat.totemPopSeparator || cacheLine == null) {
            cacheId = who.method_5667();
            cacheN = n;
            cacheSep = c.combat.totemPopSeparator;
            cacheLine = withPops(who.method_5477(), n, cacheSep);
         }
         line = cacheLine;
      } else if (edit) {
         line = withPops(class_2561.method_43470("Steve"), 3, c.combat.totemPopSeparator);   // sample while editing
      } else {
         return;
      }
      var f = mc.field_1772;
      lastW = f.method_27525(line);
      float s = lineScale(c);
      ctx.method_51448().pushMatrix();
      ctx.method_51448().translate(lineX(mc, c), lineY(mc, c));
      ctx.method_51448().scale(s, s);
      ctx.method_51439(f, line, 0, 0, 0xFFFFFFFF, true);
      ctx.method_51448().popMatrix();
   }

   /** Menu preview: the real "Name | -N" line and chat message, for a sample player. */
   public static class_2561 sampleLine(String name, int n, boolean separator) {
      return buildWithPops(class_2561.method_43470(name), n, separator);
   }

   public static class_2561 sampleChat(String name, int n) {
      return com.turtmod.ui.TurtChat.message(class_2561.method_43470(name).method_27692(class_124.field_1068)
         .method_10852(class_2561.method_43470(" popped ").method_27692(class_124.field_1080))
         .method_10852(class_2561.method_43470(String.valueOf(n)).method_10862(class_2583.field_24360.method_36139(color(n))))
         .method_10852(class_2561.method_43470(n == 1 ? " totem." : " totems.").method_27692(class_124.field_1080)));
   }

   public static float lineScalePublic(TurtModConfig c) {
      return lineScale(c);
   }

   public static int pops(UUID id) {
      Integer n = POPS.get(id);
      return n == null ? 0 : n;
   }

   /** green, dark green, yellow, gold, red (1-2 / 3-4 / 5-6 / 7-8 / 9+). */
   public static int color(int n) {
      if (n <= 2) return 0x55FF55;
      if (n <= 4) return 0x00AA00;
      if (n <= 6) return 0xFFFF55;
      if (n <= 8) return 0xFFAA00;
      return 0xFF5555;
   }

   // nametags + tab ask for the same decorated names every frame: cache by (visible name, pops, separator)
   private static final Map<String, class_2561> DECORATED = new java.util.LinkedHashMap<>(64, 0.75f, true) {
      @Override
      protected boolean removeEldestEntry(Map.Entry<String, class_2561> e) {
         return size() > 256;
      }
   };

   /** Same name object + same count -> same result, without building a String key every frame. */
   private static final java.util.Map<class_2561, Object[]> LAST = new java.util.WeakHashMap<>();

   private static class_2561 withPops(class_2561 name, int n, boolean separator) {
      Object[] last = LAST.get(name);
      if (last != null && (int) last[0] == n && (boolean) last[1] == separator) return (class_2561) last[2];
      class_2561 r = withPopsKeyed(name, n, separator);
      LAST.put(name, new Object[]{n, separator, r});
      return r;
   }

   private static class_2561 withPopsKeyed(class_2561 name, int n, boolean separator) {
      String key = name.getString() + '\u0000' + n + (separator ? '|' : ' ') + name.method_10866().hashCode();
      class_2561 hit = DECORATED.get(key);
      if (hit != null) return hit;
      class_2561 built = buildWithPops(name, n, separator);
      DECORATED.put(key, built);
      return built;
   }

   private static class_2561 buildWithPops(class_2561 name, int n, boolean separator) {
      class_5250 out = name.method_27661();
      if (separator) out.method_10852(class_2561.method_43470(" | ").method_27692(class_124.field_1080));
      else out.method_10852(class_2561.method_43470(" "));
      out.method_10852(class_2561.method_43470("-" + n).method_10862(class_2583.field_24360.method_36139(color(n))));
      return out;
   }

   /** Nametag: the name with " | -N", or unchanged when no pops / module off. */
   public static class_2561 decorate(class_1297 player, class_2561 name) {
      TurtModConfig c = active();
      if (name == null || c == null) return name;
      int n = pops(player.method_5667());
      return n <= 0 ? name : withPops(name, n, c.combat.totemPopSeparator);
   }

   /** Tab list entry (only when "Show In Tab List" is on). */
   public static class_2561 decorateTab(UUID id, class_2561 name) {
      TurtModConfig c = active();
      if (name == null || c == null || !c.combat.totemPopInTab || id == null) return name;
      int n = pops(id);
      return n <= 0 ? name : withPops(name, n, c.combat.totemPopSeparator);
   }
}
