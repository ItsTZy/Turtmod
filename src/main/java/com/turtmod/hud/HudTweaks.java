package com.turtmod.hud;

import com.turtmod.TurtModClient;
import com.turtmod.config.TurtModConfig;
import net.minecraft.class_310;
import net.minecraft.class_332;

/**
 * HUD Tweaks: changes to the whole vanilla HUD (ideas from Raised, VanillaHUD, HUD Manager, AutoHUD and the HUD
 * options of PvP clients; own code). Vanilla still draws everything; we wrap each part's draw call to hide it,
 * resize it around its own anchor, or move it by an offset from where vanilla puts it (so it survives GUI-scale
 * changes). The hotbar block can also be scaled / raised as a whole, the action bar follows.
 */
public final class HudTweaks {
   /** The vanilla HUD parts that are their own element. */
   public enum Part {
      HEARTS("Hearts"), FOOD("Food"), ARMOR("Armor"), AIR("Air"), XP_BAR("XP Bar"), XP_LEVEL("XP Level"),
      ITEM_NAME("Held Item Name"), EFFECTS("Effect Icons");

      public final String label;

      Part(String label) {
         this.label = label;
      }
   }

   private HudTweaks() {
   }

   public static TurtModConfig active() {
      TurtModConfig c = TurtModClient.getConfig();
      return c != null && c.misc.enabled && c.hud.hudTweaks ? c : null;
   }

   public static TurtModConfig.HudPart part(TurtModConfig c, Part p) {
      return c.hud.hudParts.computeIfAbsent(p.name(), k -> new TurtModConfig.HudPart());
   }

   // ------------------------------------------------------------------ whole hotbar block

   /** True when the hotbar block is moved or scaled at all. */
   public static boolean moved(TurtModConfig c) {
      return c != null && (c.hud.hudHotbarScale != 100 || c.hud.hudHotbarRaise != 0 || c.hud.hudHotbarX != 0);
   }

   /** Push the hotbar transform (scale around the bottom middle, then raise). Pair with {@link #pop}. */
   public static boolean push(class_332 ctx) {
      TurtModConfig c = active();
      if (!moved(c)) return false;
      float s = c.hud.hudHotbarScale / 100f;
      float w = ctx.method_51421() / 2f, h = ctx.method_51443();
      ctx.method_51448().pushMatrix();
      ctx.method_51448().translate(w + c.hud.hudHotbarX, h - c.hud.hudHotbarRaise);
      ctx.method_51448().scale(s, s);
      ctx.method_51448().translate(-w, -h);
      return true;
   }

   public static void pop(class_332 ctx, boolean pushed) {
      if (pushed) ctx.method_51448().popMatrix();
   }

   /** Extra height the action bar should move up so it clears a raised / bigger hotbar. */
   public static float actionBarLift() {
      TurtModConfig c = active();
      if (!moved(c)) return 0f;
      return c.hud.hudHotbarRaise + 68f * (c.hud.hudHotbarScale / 100f - 1f);
   }

   // ------------------------------------------------------------------ single parts

   /** -1 = hidden (auto-hide), else 0 = draw as is. Bars move with the hotbar block, not on their own. */
   public static int begin(class_332 ctx, Part p) {
      TurtModConfig c = active();
      if (c == null) return 0;
      return autoHidden(c, p) ? -1 : 0;
   }

   public static void end(class_332 ctx, int state) {
      if (state == 1) ctx.method_51448().popMatrix();
   }

   // ------------------------------------------------------------------ HUD editor: the whole hotbar block is ONE element

   public static boolean hotbarShown(TurtModConfig c) {
      return c != null && c.misc.enabled && c.hud.hudTweaks;
   }

   /** Vanilla box of the hotbar block: hotbar + xp bar + hearts / food + armor / air rows (182 x 49, bottom centre). */
   private static final int BW = 182, BH = 49;

   /** On-screen {x, y, w, h} of the hotbar block after your move / size. */
   public static float[] hotbarRect(class_310 mc, TurtModConfig c) {
      int w = mc.method_22683().method_4486(), h = mc.method_22683().method_4502();
      float s = c.hud.hudHotbarScale / 100f;
      float cx = w / 2f + c.hud.hudHotbarX, bottom = h - c.hud.hudHotbarRaise;
      return new float[]{cx - BW * s / 2f, bottom - BH * s, BW * s, BH * s};
   }

   /** Editor drag: top-left of the block to (sx, sy). */
   public static void moveHotbar(class_310 mc, TurtModConfig c, int sx, int sy) {
      int w = mc.method_22683().method_4486(), h = mc.method_22683().method_4502();
      float s = c.hud.hudHotbarScale / 100f;
      c.hud.hudHotbarX = Math.round(sx + BW * s / 2f - w / 2f);
      c.hud.hudHotbarRaise = Math.round(h - (sy + BH * s));
   }

   public static void resetHotbar(TurtModConfig c) {
      c.hud.hudHotbarX = 0;
      c.hud.hudHotbarRaise = 0;
      c.hud.hudHotbarScale = 100;
      c.hud.hudParts.clear();
   }

   // ------------------------------------------------------------------ auto-hide (unchanged bars fade away)

   private static float lastHp = -1, lastAbs = -1;
   private static int lastFood = -1, lastArmor = -1;
   private static long hpChanged, foodChanged, armorChanged;

   public static void tick(class_310 mc) {
      if (mc.field_1724 == null) return;
      long now = System.currentTimeMillis();
      float hp = mc.field_1724.method_6032(), abs = mc.field_1724.method_6067();
      int food = mc.field_1724.method_7344().method_7586(), armor = mc.field_1724.method_6096();
      if (hp != lastHp || abs != lastAbs) hpChanged = now;
      if (food != lastFood) foodChanged = now;
      if (armor != lastArmor) armorChanged = now;
      lastHp = hp;
      lastAbs = abs;
      lastFood = food;
      lastArmor = armor;
   }

   private static boolean autoHidden(TurtModConfig c, Part p) {
      if (!c.hud.hudAutoHide) return false;
      class_310 mc = class_310.method_1551();
      if (mc.field_1724 == null || mc.field_1755 != null) return false;
      long idle = Math.max(1, c.hud.hudAutoHideSeconds) * 1000L, now = System.currentTimeMillis();
      return switch (p) {
         case HEARTS -> lastHp >= mc.field_1724.method_6063() && lastAbs <= 0 && now - hpChanged > idle;
         case FOOD -> lastFood >= 20 && now - foodChanged > idle;
         case ARMOR -> now - armorChanged > idle;
         default -> false;
      };
   }

   // ------------------------------------------------------------------ smooth hotbar selection

   private static float selX = Float.NaN;
   private static long selLast;

   /** Slides the selection frame to the new slot instead of jumping. */
   public static int smoothSelection(int targetX) {
      TurtModConfig c = active();
      long now = System.currentTimeMillis();
      float dt = Math.min(0.1f, (now - selLast) / 1000f);
      selLast = now;
      if (c == null || !c.hud.hudSmoothSelection || Float.isNaN(selX) || Math.abs(selX - targetX) > 200) {
         selX = targetX;
         return targetX;
      }
      selX += (targetX - selX) * Math.min(1f, dt * 18f);
      if (Math.abs(selX - targetX) < 0.5f) selX = targetX;
      return Math.round(selX);
   }

   // ------------------------------------------------------------------ extras

   public static boolean noHeartShake() {
      TurtModConfig c = active();
      return c != null && c.hud.hudNoHeartShake;
   }

   public static boolean noHeartFlash() {
      TurtModConfig c = active();
      return c != null && c.hud.hudNoHeartFlash;
   }

   public static boolean noHungerShake() {
      TurtModConfig c = active();
      return c != null && c.hud.hudNoHungerShake;
   }

   /** "18/20" left of the hearts (drawn inside the hotbar transform). */
   public static void drawNumbers(class_332 ctx, class_310 mc) {
      TurtModConfig c = active();
      if (c == null || !c.hud.hudHealthNumbers || mc.field_1724 == null || mc.field_1761 == null || !mc.field_1761.method_2908()) return;
      float hp = mc.field_1724.method_6032(), abs = mc.field_1724.method_6067();
      String s = Math.round(hp) + "/" + Math.round(mc.field_1724.method_6063()) + (abs > 0 ? " +" + Math.round(abs) : "");
      int state = begin(ctx, Part.HEARTS);
      if (state < 0) return;
      int x = ctx.method_51421() / 2 - 91 - 4 - mc.field_1772.method_1727(s);
      int y = ctx.method_51443() - 39 + 1;
      ctx.method_51433(mc.field_1772, s, x, y, hp <= 6 ? 0xFFFF5555 : 0xFFFFFFFF, true);
      end(ctx, state);
   }
}
