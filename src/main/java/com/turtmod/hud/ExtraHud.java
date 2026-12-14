package com.turtmod.hud;

import com.turtmod.config.TurtModConfig;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.class_1799;
import net.minecraft.class_1802;
import net.minecraft.class_310;
import net.minecraft.class_332;

/**
 * Small round-9 HUD extras (all off by default):
 * <ul>
 *   <li><b>No totem in offhand</b>: a crossed totem + short flash when you carry totems but none is in your offhand
 *       (only warns, never moves anything).</li>
 *   <li><b>Pickup toasts</b>: "+12 Ender Pearl" on the right when items enter your inventory; repeats merge.</li>
 * </ul>
 */
public final class ExtraHud {
   private ExtraHud() {
   }

   // ------------------------------------------------------------------ no totem in offhand

   private static boolean totemMissing;
   private static long missingSince;

   // ------------------------------------------------------------------ pickup toasts

   private static final Map<String, Integer> LAST = new HashMap<>();
   private static boolean primed;
   private static Object primedWorld;
   private static final List<Object[]> PICKUPS = new ArrayList<>();   // {item stack (icon), name, count, lastAt}

   public static void tick(class_310 mc, TurtModConfig c) {
      if (c == null || !c.misc.enabled || mc.field_1724 == null) {
         primed = false;
         return;
      }
      var inv = mc.field_1724.method_31548();
      if (c.combat.noTotemWarning) {
         boolean hasTotem = false;
         for (int i = 0; i < inv.method_5439(); i++) {
            if (inv.method_5438(i).method_31574(class_1802.field_8288)) { hasTotem = true; break; }
         }
         boolean offhand = mc.field_1724.method_6079().method_31574(class_1802.field_8288);
         boolean missing = hasTotem && !offhand;
         if (missing && !totemMissing) missingSince = System.currentTimeMillis();
         totemMissing = missing;
      } else {
         totemMissing = false;
      }
      if (c.hud.pickupToasts) {
         // count everything you carry; a rise that isn't from you moving items around is a pickup
         Map<String, Integer> now = new HashMap<>();
         Map<String, class_1799> icon = new HashMap<>();
         for (int i = 0; i < inv.method_5439(); i++) {
            class_1799 st = inv.method_5438(i);
            if (st.method_7960()) continue;
            String key = net.minecraft.class_7923.field_41178.method_10221(st.method_7909()).toString();
            now.merge(key, st.method_7947(), Integer::sum);
            icon.putIfAbsent(key, st);
         }
         if (mc.field_1755 != null && !(mc.field_1755 instanceof net.minecraft.class_408)) {
            primed = false;   // in a screen (crafting, chests) changes aren't pickups
         } else if (!primed || primedWorld != mc.field_1687) {
            primed = true;
            primedWorld = mc.field_1687;
         } else {
            long t = System.currentTimeMillis();
            for (Map.Entry<String, Integer> e : now.entrySet()) {
               int gained = e.getValue() - LAST.getOrDefault(e.getKey(), 0);
               if (gained <= 0) continue;
               Object[] found = null;
               for (Object[] p : PICKUPS) if (p[1].equals(e.getKey()) && t - (long) p[3] < 3000) found = p;
               if (found != null) {
                  found[2] = (int) found[2] + gained;
                  found[3] = t;
               } else {
                  PICKUPS.add(new Object[]{icon.get(e.getKey()).method_7972(), e.getKey(), gained, t});
                  if (PICKUPS.size() > 5) PICKUPS.remove(0);
               }
            }
         }
         LAST.clear();
         LAST.putAll(now);
      }
   }

   // ------------------------------------------------------------------ axe then mace hint

   private static long shieldDownAt;

   /** You hit a blocking player with an axe while a mace is in your hotbar: their shield is down, swap now. */
   public static void onAttack(net.minecraft.class_1657 me, net.minecraft.class_1297 target) {
      TurtModConfig c = com.turtmod.TurtModClient.getConfig();
      if (c == null || !c.misc.enabled || !c.visual.axeMaceHint) return;
      if (!(target instanceof net.minecraft.class_1309 t) || !t.method_6039()) return;
      String id = net.minecraft.class_7923.field_41178.method_10221(me.method_6047().method_7909()).method_12832();
      if (!id.endsWith("_axe")) return;
      var inv = me.method_31548();
      for (int i = 0; i < 9; i++) {
         if (inv.method_5438(i).method_31574(class_1802.field_49814)) { shieldDownAt = System.currentTimeMillis(); return; }
      }
   }

   private static class_1799 totemIcon;

   public static void render(class_332 ctx, class_310 mc, TurtModConfig c) {
      if (c == null || !c.misc.enabled || mc.field_1724 == null || mc.field_1690.field_1842) return;
      var f = mc.field_1772;
      int sw = ctx.method_51421(), sh = ctx.method_51443();
      if (totemMissing && c.combat.noTotemWarning) {
         long age = System.currentTimeMillis() - missingSince;
         float flash = com.turtmod.ui.Motion.reduced() || age > 1500 ? 1f : 0.55f + 0.45f * (float) Math.abs(Math.sin(age / 120.0));
         int x = sw / 2 - 8, y = sh / 2 - 44;
         if (totemIcon == null) totemIcon = new class_1799(class_1802.field_8288);   // made once (not in a static init)
         ctx.method_51427(totemIcon, x, y);
         int red = com.turtmod.ui.menu.Paint.alpha(0xFFE5574D, flash);
         GuiBatch.begin();
         for (int i = 0; i < 16; i++) GuiBatch.fill(ctx, x + i, y + i, x + i + 2, y + i + 1, red);   // cross line
         GuiBatch.end(ctx);
         String s = "No totem in offhand";
         com.turtmod.ui.menu.Paint.textScaled(ctx, f, s, sw / 2f - f.method_1727(s) * 0.35f, y + 18, 0.7f, red);
      }
      if (c.visual.axeMaceHint && System.currentTimeMillis() - shieldDownAt < 1500) {
         String s = "Shield down - swap to mace";
         com.turtmod.ui.menu.Paint.textScaled(ctx, f, s, sw / 2f - f.method_1727(s) * 0.4f, sh / 2f + 14, 0.8f, 0xFFFFC94A);
      }
      // Horse stats: while riding, or while sneaking and looking at a mount (like Horse Statistics' action-bar line)
      net.minecraft.class_1309 mount = null;
      if (c.visual.mountInfo && MountStats.isMount(mc.field_1724.method_5854())) mount = (net.minecraft.class_1309) mc.field_1724.method_5854();
      else if (c.visual.mountStatsLook && mc.field_1724.method_5715() && MountStats.isMount(mc.field_1692)) mount = (net.minecraft.class_1309) mc.field_1692;
      if (mount != null) {
         int y = sh - 68;
         if (((com.turtmod.mixin.client.InGameHudPreviewAccess) mc.field_1705).turtmod$getOverlayTicks() > 0) y -= 12;   // vanilla action-bar text showing
         MountStats.drawLine(ctx, f, MountStats.of(mount, c), sw / 2, y, c);
      }
      if (c.hud.pickupToasts && !PICKUPS.isEmpty()) {
         long t = System.currentTimeMillis();
         PICKUPS.removeIf(p -> t - (long) p[3] > 3500);
         int y = sh / 2 - PICKUPS.size() * 9;
         for (Object[] p : PICKUPS) {
            float a = Math.min(1f, (3500 - (t - (long) p[3])) / 500f);
            class_1799 st = (class_1799) p[0];
            String s = "+" + p[2] + " " + st.method_7964().getString();
            int w = f.method_1727(s) + 24;
            int x = sw - w - 6;
            CustomThemeRenderer.smoothRound(ctx, x, y, w, 16, Math.min(4, c.theme.hudRoundness), com.turtmod.ui.menu.Paint.alpha(CustomThemeRenderer.getBackground(c) | 0xC0000000, a));
            ctx.method_51448().pushMatrix();
            ctx.method_51448().translate(x + 3, y + 2);
            ctx.method_51448().scale(0.75f, 0.75f);
            ctx.method_51427(st, 0, 0);
            ctx.method_51448().popMatrix();
            com.turtmod.ui.menu.Paint.text(ctx, f, s, x + 18, y + 4, com.turtmod.ui.menu.Paint.alpha(CustomThemeRenderer.getTextColor(c) | 0xFF000000, a));
            y += 18;
         }
      }
   }
}
