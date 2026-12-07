package com.turtmod.hud;

import com.turtmod.config.TurtModConfig;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.class_1309;
import net.minecraft.class_1495;
import net.minecraft.class_1496;
import net.minecraft.class_1498;
import net.minecraft.class_1500;
import net.minecraft.class_1501;
import net.minecraft.class_2561;
import net.minecraft.class_327;
import net.minecraft.class_332;
import net.minecraft.class_5134;

/**
 * Horse stats (own code; the idea and layout follow lilgallon's Horse Statistics): health, jump height (blocks),
 * speed (blocks/s) and llama slots, each coloured red / orange / yellow / green by where it sits between the game's
 * own min and max for that kind of mount.
 */
public final class MountStats {
   /** Player reference speeds in blocks/s (walk, sprint, sprint-jump). */
   public static final double WALK = 4.317, SPRINT = 5.612, SPRINT_JUMP = 7.143;

   public record Stat(String name, double value, double min, double max, String unit, int decimals) {
      boolean ranged() {
         return max > min + 1e-6;
      }

      float frac() {
         return ranged() ? (float) Math.max(0, Math.min(1, (value - min) / (max - min))) : -1f;
      }

      String fmt(double v) {
         return com.turtmod.utils.Fmt.num(v, decimals);
      }
   }

   public static boolean isMount(Object e) {
      return e instanceof class_1496;
   }

   public static double jumpHeight(double j) {
      return -0.1817584952 * j * j * j + 3.689713992 * j * j + 2.128599134 * j - 0.343930367;
   }

   private static double attr(class_1309 m, net.minecraft.class_6880<net.minecraft.class_1320> a, boolean modifiers) {
      if (modifiers) return m.method_45325(a);
      var inst = m.method_5996(a);
      return inst == null ? m.method_45325(a) : inst.method_6201();
   }

   public static List<Stat> of(class_1309 m, TurtModConfig c) {
      boolean mods = c != null && c.visual.mountStatsModifiers;
      List<Stat> out = new ArrayList<>(4);
      double hp = attr(m, class_5134.field_23716, mods);
      double speed = attr(m, class_5134.field_23719, mods) * 42.16;
      double jump = jumpHeight(attr(m, class_5134.field_23728, mods));
      // vanilla ranges (AbstractHorse: health 15..30, jump strength 0.4..1.0, speed 0.1125..0.3375)
      boolean horse = m instanceof class_1498, chested = m instanceof class_1495 || m instanceof class_1500;
      boolean llama = m instanceof class_1501;
      double hpMin = horse || chested || llama ? 15 : hp, hpMax = horse || chested || llama ? 30 : hp;
      double spMin = horse ? 0.1125 * 42.16 : speed, spMax = horse ? 0.3375 * 42.16 : speed;
      double jMin = horse ? jumpHeight(0.4) : jump, jMax = horse ? jumpHeight(1.0) : jump;
      out.add(new Stat("Health", hp, hpMin, hpMax, "hp", 2));
      if (!llama) out.add(new Stat("Jump", jump, jMin, jMax, "blocks", 2));
      out.add(new Stat("Speed", speed, spMin, spMax, "blocks/s", 2));
      if (llama) out.add(new Stat("Slots", ((class_1501) m).method_6803() * 3, 3, 15, "", 0));
      return out;
   }

   /** Overall quality 0..100 (average of the ranged stats), or -1 when nothing is ranged. */
   public static int percent(List<Stat> stats) {
      float sum = 0;
      int n = 0;
      for (Stat s : stats) {
         if (!s.ranged()) continue;
         sum += s.frac();
         n++;
      }
      return n == 0 ? -1 : Math.round(sum / n * 100);
   }

   public static int color(float frac, TurtModConfig c) {
      if (frac < 0 || (c != null && !c.visual.mountStatsColors)) return 0xFFFFFF55;
      if (frac < 0.25f) return 0xFFFF5555;
      if (frac < 0.5f) return 0xFFFFAA00;
      if (frac < 0.75f) return 0xFFFFFF55;
      return 0xFF55FF55;
   }

   /** "Health: 19.00 Jump: 3.57 Speed: 9.63", centred on cx; returns its width. */
   public static int drawLine(class_332 ctx, class_327 f, List<Stat> stats, int cx, int y, TurtModConfig c) {
      int w = 0;
      for (int i = 0; i < stats.size(); i++) {
         Stat s = stats.get(i);
         w += f.method_1727((i > 0 ? " " : "") + s.name() + ": ") + f.method_1727(s.fmt(s.value()));
      }
      int x = cx - w / 2;
      for (int i = 0; i < stats.size(); i++) {
         Stat s = stats.get(i);
         String label = (i > 0 ? " " : "") + s.name() + ": ";
         ctx.method_51433(f, label, x, y, 0xFFFFFFFF, true);
         x += f.method_1727(label);
         String v = s.fmt(s.value());
         ctx.method_51433(f, v, x, y, color(s.frac(), c), true);
         x += f.method_1727(v);
      }
      return w;
   }

   /** Tooltip for one stat: value, min, max and (speed) the player's own speeds. */
   public static List<class_2561> tooltip(Stat s) {
      List<class_2561> t = new ArrayList<>();
      t.add(class_2561.method_43470(s.name() + (s.unit().isEmpty() ? "" : " (" + s.unit() + ")") + ": " + s.fmt(s.value())));
      if (s.ranged()) {
         t.add(class_2561.method_43470("min: " + s.fmt(s.min())).method_54663(0xFF5555));
         t.add(class_2561.method_43470("max: " + s.fmt(s.max())).method_54663(0x55FF55));
      }
      if (s.name().equals("Speed")) {
         t.add(class_2561.method_43470(String.format(Locale.ROOT, "Player: %.3f (Walk)", WALK)));
         t.add(class_2561.method_43470(String.format(Locale.ROOT, "Player: %.3f (Sprint)", SPRINT)));
         t.add(class_2561.method_43470(String.format(Locale.ROOT, "Player: %.3f (Sprint+Jump)", SPRINT_JUMP)));
      }
      if (s.name().equals("Jump")) t.add(class_2561.method_43470("Player: 1.25 (Jump)"));
      return t;
   }

   private MountStats() {}
}
