package com.turtmod.combat;

import com.turtmod.TurtModClient;
import com.turtmod.config.TurtModConfig;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.class_1109;
import net.minecraft.class_1297;
import net.minecraft.class_1309;
import net.minecraft.class_2960;
import net.minecraft.class_310;
import net.minecraft.class_7923;

/**
 * PvP tracker (round 9): only counts what the server confirms. A swing at an entity is "pending"; it becomes a hit
 * when that entity's hurt timer starts within a few ticks, and a kill when it dies soon after. From that:
 * <ul>
 *   <li>Combo: hits on the same target without you getting hurt (3 s timeout); a new target restarts it.</li>
 *   <li>Session stats: hits, accuracy (hits / swings at entities), damage dealt / taken, best combo, kills.</li>
 *   <li>Hit &amp; kill sounds: a soft tick on each confirmed hit (pitch rises with your combo) and a chime on a kill.</li>
 * </ul>
 * Info only: nothing is automated.
 */
public final class PvpTracker {
   private PvpTracker() {
   }

   private record Pending(class_1309 target, long tick, float hpBefore, boolean crit) {
   }

   private static final List<Pending> PENDING = new ArrayList<>();
   private static final List<Object[]> RECENT = new ArrayList<>();   // {target, tick of hit} for kill detection
   private static class_1309 comboTarget;
   private static long comboAt, tick;
   private static int combo;
   public static int hits, swings, kills, bestCombo, crits;
   /** First-to score (keys): your wins vs theirs, shown in Combat Info while not 0 - 0. */
   public static int scoreMe, scoreThem;
   public static float dealt, taken;
   private static float lastOwnHp = -1;
   private static Object world;

   public static int combo() {
      return System.currentTimeMillis() - comboAt < 3000 ? combo : 0;
   }

   public static void reset() {
      hits = swings = kills = bestCombo = combo = crits = 0;
      dealt = taken = 0;
   }

   /** Called when you attack an entity (client side). */
   public static void onAttack(class_1297 target) {
      if (!(target instanceof class_1309 l)) return;
      swings++;
      net.minecraft.class_746 me = class_310.method_1551().field_1724;
      // same test as vanilla's private crit check (class_1657.method_75197) + a charged swing
      boolean crit = me != null && me.method_7261(0.5f) > 0.9f && me.field_6017 > 0.0 && !me.method_24828() && !me.method_6101()
         && !me.method_5799() && !me.method_74025() && !me.method_5765() && !me.method_5624();
      PENDING.add(new Pending(l, tick, l.method_6032() + l.method_6067(), crit));
   }

   public static void tick(class_310 mc) {
      TurtModConfig c = TurtModClient.getConfig();
      if (mc.field_1724 == null || c == null) return;
      tick++;
      if (world != mc.field_1687) {   // new world / server: new session
         world = mc.field_1687;
         reset();
         PENDING.clear();
         RECENT.clear();
         lastOwnHp = -1;
      }
      // you got hurt: combo ends, damage taken counts
      float hp = mc.field_1724.method_6032() + mc.field_1724.method_6067();
      if (lastOwnHp >= 0 && hp < lastOwnHp - 0.01f) {
         taken += lastOwnHp - hp;
         combo = 0;
      }
      lastOwnHp = hp;
      // confirm pending swings
      for (int i = PENDING.size() - 1; i >= 0; i--) {
         Pending p = PENDING.get(i);
         if (tick - p.tick() > 6) {
            PENDING.remove(i);
            continue;
         }
         if (p.target().field_6235 >= 8) {   // its hurt timer just started: the server confirmed the hit
            PENDING.remove(i);
            hits++;
            if (p.crit()) crits++;
            float now = p.target().method_6032() + p.target().method_6067();
            if (p.hpBefore() > now) dealt += p.hpBefore() - now;
            combo = (p.target() == comboTarget && combo() > 0) ? combo + 1 : 1;
            comboTarget = p.target();
            comboAt = System.currentTimeMillis();
            bestCombo = Math.max(bestCombo, combo);
            RECENT.add(new Object[]{p.target(), tick});
            if (c.misc.enabled && c.combat.hitSounds) play(mc, "block.note_block.hat", 1.0f + Math.min(10, combo - 1) * 0.08f, 0.6f);
         }
      }
      for (int i = RECENT.size() - 1; i >= 0; i--) {
         class_1309 t = (class_1309) RECENT.get(i)[0];
         long at = (long) RECENT.get(i)[1];
         if (t.method_29504() || t.method_31481() && t.method_6032() <= 0) {
            RECENT.remove(i);
            kills++;
            if (c.misc.enabled && c.combat.hitSounds) play(mc, "block.note_block.bell", 1.5f, 0.7f);
         } else if (tick - at > 30) {
            RECENT.remove(i);
         }
      }
   }

   private static void play(class_310 mc, String id, float pitch, float volume) {
      try {
         class_7923.field_41172.method_10223(class_2960.method_60656(id))
            .ifPresent(e -> mc.method_1483().method_4873(class_1109.method_4757(e.comp_349(), pitch, volume)));
      } catch (RuntimeException ignored) {
      }
   }

   /** "12 hits · 80% · 34 dealt · best 5" */
   public static String statsLine() {
      int acc = swings == 0 ? 0 : Math.round(hits * 100f / swings);
      return hits + " hits · " + acc + "% · " + Math.round(dealt) + " dealt · " + Math.round(taken) + " taken · best " + bestCombo + (crits > 0 ? " · " + crits + " crits" : "")
         + (kills > 0 ? " · " + kills + " kills" : "");
   }
}
