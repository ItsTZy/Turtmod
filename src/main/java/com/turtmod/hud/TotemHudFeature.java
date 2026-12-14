package com.turtmod.hud;

import com.turtmod.combat.TotemPopCounter;
import com.turtmod.config.TurtModConfig;
import net.minecraft.class_1799;
import net.minecraft.class_1802;
import net.minecraft.class_310;
import net.minecraft.class_332;

/**
 * "Totems left" HUD, like uku's TotemCounter: a totem icon with how many totems you carry (inventory + offhand),
 * colored low = red .. high = green, hidden at 0 (or a red 0). Sits in the gap between hearts and food above
 * the hotbar by default and moves up when your XP level number shows. Optional: show your own pops instead,
 * and tint the XP bar with the count color when you're running low (10 or fewer).
 * A normal HUD-editor element (anchor TOTEM).
 */
public final class TotemHudFeature {
   private static final class_1799 ICON = new class_1799(class_1802.field_8288);
   private static final int SIZE = 16;

   private TotemHudFeature() {
   }

   private static boolean on(TurtModConfig c) {
      return c != null && c.misc.enabled && c.combat.totemPopCounter && c.combat.totemCounterHud;
   }

   public static boolean isEnabled(TurtModConfig c) {
      return on(c);
   }

   /** 1-2 red, 3-4 gold, 5-6 yellow, 7-8 dark green, 9+ green. */
   public static int countColor(int n) {
      if (n <= 0) return 0xFF5555;
      if (n <= 2) return 0xFF5555;
      if (n <= 4) return 0xFFAA00;
      if (n <= 6) return 0xFFFF55;
      if (n <= 8) return 0x00AA00;
      return 0x55FF55;
   }

   private static float scale(TurtModConfig c) {
      return Math.max(0.5f, Math.min(4f, c.hud.totemHudScalePercent / 100f));
   }

   public static int scaledSize(TurtModConfig c) {
      return Math.round(SIZE * scale(c));
   }

   public static int displayX(class_310 mc, TurtModConfig c) {
      int s = scaledSize(c);
      if (c.hud.totemHudX < 0) return mc.method_22683().method_4486() / 2 - s / 2;
      return HudEditorFeature.placeX(mc, c.hud.totemHudX, s);
   }

   public static int displayY(class_310 mc, TurtModConfig c) {
      int s = scaledSize(c);
      if (c.hud.totemHudY < 0) {
         boolean level = mc.field_1724 != null && mc.field_1724.field_7520 > 0 && mc.field_1761 != null && mc.field_1761.method_2908();
         return mc.method_22683().method_4502() - 30 - s - (level ? 6 : 0);
      }
      return HudEditorFeature.placeY(mc, c.hud.totemHudY, s);
   }

   public static void render(class_332 ctx, class_310 mc, TurtModConfig c) {
      if (!on(c) || mc.field_1724 == null || mc.field_1690.field_1842) return;
      boolean edit = mc.field_1755 instanceof HudEditorScreen;
      int totems = TotemPopCounter.cachedOwnTotems;
      int value = c.combat.totemHudShowPops ? TotemPopCounter.pops(mc.field_1724.method_5667()) : totems;
      int color = c.combat.totemHudShowPops ? TotemPopCounter.color(Math.max(1, value)) : countColor(value);

      if (c.combat.totemHudXpBar && !c.combat.totemHudShowPops && totems > 0 && totems <= 10
         && mc.field_1761 != null && mc.field_1761.method_2908() && mc.field_1724.method_5854() == null) {
         int sw = ctx.method_51421(), sh = ctx.method_51443();
         int w = Math.round(mc.field_1724.field_7510 * 182f);
         if (w > 0) ctx.method_25294(sw / 2 - 91, sh - 29, sw / 2 - 91 + w, sh - 24, 0xB0000000 | color);
      }

      if (value <= 0 && !c.combat.totemHudShowZero && !edit) return;
      String text = c.combat.totemHudShowPops ? (value > 0 ? "-" + value : "0") : CustomThemeRenderer.num(value);
      float s = scale(c);
      ctx.method_51448().pushMatrix();
      ctx.method_51448().translate(displayX(mc, c), displayY(mc, c));
      ctx.method_51448().scale(s, s);
      ctx.method_51427(ICON, 0, 0);
      var f = mc.field_1772;
      ctx.method_51433(f, text, SIZE + 1 - f.method_1727(text), SIZE - 8, 0xFF000000 | color, true);
      ctx.method_51448().popMatrix();
   }
}
