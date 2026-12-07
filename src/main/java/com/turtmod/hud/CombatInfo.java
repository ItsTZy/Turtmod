package com.turtmod.hud;

import com.turtmod.config.TurtModConfig;
import net.minecraft.class_1297;
import net.minecraft.class_1657;
import net.minecraft.class_1799;
import net.minecraft.class_1802;
import net.minecraft.class_238;
import net.minecraft.class_243;
import net.minecraft.class_310;
import net.minecraft.class_327;
import net.minecraft.class_332;
import net.minecraft.class_746;

/**
 * Combat Info: a small, quiet readout under the crosshair that only shows what matters right now (info only,
 * nothing is automated):
 * <ul>
 *   <li>Fall Meter: with a mace while falling, how far you've fallen and the smash bonus (1.21.11 formula,
 *       class_9362.method_58403: 4/block up to 3, 2/block up to 8, then 1/block; smash needs > 1.5 blocks, not gliding)</li>
 *   <li>Target Distance: the visible player you're looking at and how far away (red when in reach)</li>
 *   <li>Spear Charge: while charging a spear, whether you're fast enough to deal damage and how long the window lasts</li>
 * </ul>
 */
public final class CombatInfo {
   private CombatInfo() {
   }

   private static final int W = 110, LINE = 10;
   private static final int GOOD = 0xFF6BE675, WARN = 0xFFFFC14D, BAD = 0xFFFF6B6B;
   private static String fallLine, targetLine;
   private static int fallColor, targetColor;
   private static float spearFill = -1;
   private static int spearColor;
   private static double lastX, lastY, lastZ;
   private static double speed;   // blocks/second along where you look

   public static boolean enabled(TurtModConfig c) {
      return c != null && c.misc.enabled && c.hud.combatInfo;
   }

   public static void tick(class_310 mc, TurtModConfig c) {
      fallLine = null;
      targetLine = null;
      spearFill = -1;
      class_746 p = mc.field_1724;
      if (!enabled(c) || p == null || mc.field_1687 == null) return;
      double x = p.method_23317(), y = p.method_23318(), z = p.method_23321();
      class_243 look = p.method_5720();
      speed = ((x - lastX) * look.field_1352 + (y - lastY) * look.field_1351 + (z - lastZ) * look.field_1350) * 20.0;
      lastX = x;
      lastY = y;
      lastZ = z;

      // fall meter: mace in hand, in the air, going down
      if (c.hud.combatFallMeter && p.method_6047().method_31574(class_1802.field_49814) && !p.method_24828() && p.method_18798().field_1351 < 0) {
         double g = p.field_6017;
         if (g > 0.3) {
            double bonus = g <= 3.0 ? 4.0 * g : (g <= 8.0 ? 12.0 + 2.0 * (g - 3.0) : 22.0 + g - 8.0);
            boolean smash = g > 1.5 && !p.method_6128();
            fallLine = String.format(java.util.Locale.ROOT, "▼ %.1f  %s", g, smash ? String.format(java.util.Locale.ROOT, "+%.0f smash", bonus) : "too low");
            fallColor = smash ? (g > 8 ? GOOD : WARN) : 0xFFB0B0B0;
            // mace extra: the target under your crosshair — would this hit break through to a totem pop?
            if (smash && c.hud.combatMaceEstimate && mc.field_1765 instanceof net.minecraft.class_3966 ehr
                  && ehr.method_17782() instanceof net.minecraft.class_1309 t) {
               double raw = 6.0 + bonus;   // mace base damage + smash bonus (no strength / enchants)
               double armor = t.method_6096();
               double after = raw * (1.0 - Math.min(20.0, Math.max(armor / 5.0, armor - 4.0 * raw / 8.0)) / 25.0);   // vanilla armour formula, toughness ignored
               double life = t.method_6032() + t.method_6067();
               boolean pops = after >= life;
               fallLine += String.format(java.util.Locale.ROOT, "  ≈%.0f%s", after, pops ? " POP" : "");
               if (pops) fallColor = BAD;
            }
         }
      }

      // target distance: the closest visible player near the crosshair
      if (c.hud.combatTargetDistance) {
         class_243 eye = p.method_5836(1.0F);
         class_1657 best = null;
         double bestAng = Math.toRadians(4.0), bestDist = 0;
         for (class_1657 o : mc.field_1687.method_18456()) {
            if (o == p || o.method_7325() || !o.method_5805()) continue;
            class_243 to = o.method_5829().method_1005().method_1020(eye);
            double d = to.method_1033();
            if (d > 40 || d < 0.01) continue;
            double ang = Math.acos(Math.max(-1, Math.min(1, to.method_1029().method_1026(look))));
            if (ang < bestAng && p.method_6057(o)) {   // must be in view: never through walls
               best = o;
               bestAng = ang;
               bestDist = boxDistance(eye, o.method_5829());
            }
         }
         if (best != null) {
            boolean inReach = bestDist <= p.method_55755();
            targetLine = best.method_5477().getString() + String.format(java.util.Locale.ROOT, "  %.1fm", bestDist);
            targetColor = inReach ? BAD : CustomThemeRenderer.getTextColor(c);
         }
      }

      // spear charge: damage window time left + whether you're fast enough
      if (c.hud.combatSpear && p.method_6115()) {
         class_1799 st = p.method_6030();
         net.minecraft.class_12123 kw = st.method_58694(net.minecraft.class_9334.field_63632);
         if (kw != null && kw.comp_4960().isPresent()) {
            int j = p.method_6048() - kw.comp_4957();
            net.minecraft.class_12123.class_12124 dmg = kw.comp_4960().get();
            if (j >= 0) {
               spearFill = Math.max(0f, 1f - j / (float) Math.max(1, dmg.comp_4965()));
               boolean fast = speed >= dmg.comp_4966();
               spearColor = spearFill <= 0 ? 0xFF7A7A7A : fast ? GOOD : WARN;
            } else {
               spearFill = 1f;
               spearColor = 0xFFB0B0B0;   // still winding up
            }
         }
      }
   }

   private static double boxDistance(class_243 p, class_238 b) {
      double dx = Math.max(Math.max(b.field_1323 - p.field_1352, 0), p.field_1352 - b.field_1320);
      double dy = Math.max(Math.max(b.field_1322 - p.field_1351, 0), p.field_1351 - b.field_1325);
      double dz = Math.max(Math.max(b.field_1321 - p.field_1350, 0), p.field_1350 - b.field_1324);
      return Math.sqrt(dx * dx + dy * dy + dz * dz);
   }

   // ------------------------------------------------------------------ HUD

   private static float scale(TurtModConfig c) {
      return CustomThemeRenderer.getHudScale(c, c.hud.combatInfoScalePercent);
   }

   public static int getScaledWidth(TurtModConfig c) {
      return Math.round(W * scale(c));
   }

   public static int getScaledHeight(TurtModConfig c) {
      return Math.round(LINE * (4 + (c.hud.combatCombo ? 1 : 0) + (c.hud.combatStats ? 1 : 0)) * scale(c));
   }

   public static int x(class_310 mc, TurtModConfig c) {
      if (c.hud.combatInfoX < 0) return mc.method_22683().method_4486() / 2 - getScaledWidth(c) / 2;
      return HudEditorFeature.placeX(mc, c.hud.combatInfoX, getScaledWidth(c));
   }

   public static int y(class_310 mc, TurtModConfig c) {
      if (c.hud.combatInfoY < 0) return mc.method_22683().method_4502() / 2 + 40;
      return HudEditorFeature.placeY(mc, c.hud.combatInfoY, getScaledHeight(c));
   }

   public static void render(class_332 ctx, class_310 mc, TurtModConfig c) {
      if (!enabled(c)) return;
      boolean sample = HudPanelsFeature.editing(mc);
      if (!sample && (mc.field_1724 == null || mc.field_1690.field_1842)) return;
      String a = sample ? "▼ 9.2  +23 smash" : fallLine, b = sample ? "Steve  2.8m" : targetLine;
      float fill = sample ? 0.6f : spearFill;
      int combo = sample ? 4 : com.turtmod.combat.PvpTracker.combo();
      String comboLine = c.hud.combatCombo && combo >= 2 ? combo + " combo" : null;
      String stats = c.hud.combatStats && (sample || com.turtmod.combat.PvpTracker.swings > 0) ? (sample ? "12 hits \u00b7 80% \u00b7 34 dealt" : com.turtmod.combat.PvpTracker.statsLine()) : null;
      if (a == null && b == null && fill < 0 && comboLine == null && stats == null
            && com.turtmod.combat.PvpTracker.scoreMe + com.turtmod.combat.PvpTracker.scoreThem == 0) return;
      int x = x(mc, c), y = y(mc, c);
      float s = scale(c);
      class_327 f = mc.field_1772;
      ctx.method_51448().pushMatrix();
      ctx.method_51448().translate((float) x, (float) y);
      ctx.method_51448().scale(s, s);
      int ty = 0;
      if (a != null) {
         ctx.method_51433(f, a, (W - f.method_1727(a)) / 2, ty, sample ? GOOD : fallColor, true);
         ty += LINE;
      }
      if (b != null) {
         ctx.method_51433(f, b, (W - f.method_1727(b)) / 2, ty, sample ? BAD : targetColor, true);
         ty += LINE;
      }
      int sm = com.turtmod.combat.PvpTracker.scoreMe, st = com.turtmod.combat.PvpTracker.scoreThem;
      if (sm + st > 0) {   // first-to score
         String sc = "Me " + sm + " - " + st + " Them";
         ctx.method_51433(f, sc, (W - f.method_1727(sc)) / 2, ty, sm > st ? GOOD : sm < st ? BAD : CustomThemeRenderer.getTextColor(c), true);
         ty += LINE;
      }
      if (comboLine != null) {
         ctx.method_51433(f, comboLine, (W - f.method_1727(comboLine)) / 2, ty, combo >= 5 ? 0xFFFFC94A : CustomThemeRenderer.getTextColor(c), true);
         ty += LINE;
      }
      if (stats != null) {
         float k = Math.min(0.7f, (W + 40f) / Math.max(1, f.method_1727(stats)));
         ctx.method_51448().pushMatrix();
         ctx.method_51448().translate(W / 2f - f.method_1727(stats) * k / 2f, ty + 1);
         ctx.method_51448().scale(k, k);
         ctx.method_51433(f, stats, 0, 0, 0xFFB7C0CC, true);
         ctx.method_51448().popMatrix();
         ty += LINE;
      }
      if (fill >= 0) {
         int bw = 40, bx = (W - bw) / 2, by = ty + 2;
         ctx.method_25294(bx, by, bx + bw, by + 3, 0x80000000);
         ctx.method_25294(bx, by, bx + Math.round(bw * fill), by + 3, sample ? GOOD : spearColor);
      }
      ctx.method_51448().popMatrix();
   }
}
