package com.turtmod.mixin.client;

import com.turtmod.TurtModClient;
import com.turtmod.config.TurtModConfig;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.class_2535;
import net.minecraft.class_2561;
import net.minecraft.class_310;
import net.minecraft.class_332;
import net.minecraft.class_355;
import net.minecraft.class_640;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Tab Tweaks (ideas from VanillaHUD's tab list options and PvP clients; own code). class_355 = player list HUD (1.21.11):
 *  method_48213 = sorted entries (max 80), method_1919 = render, method_1923 = ping icon (class_640.method_2959 = ping),
 *  heads are drawn when class_310.method_1542 (singleplayer) || connection.method_10771 (encrypted),
 *  field_2153 / field_2154 = header (top) / footer text, backgrounds = method_25294 with 0x80000000 (blocks) and the row colour.
 */
@Mixin(class_355.class)
public abstract class TabTweaksMixin {
   private static TurtModConfig turtmod$cfg() {
      TurtModConfig c = TurtModClient.getConfig();
      return c != null && c.misc.enabled && c.hud.tabTweaks ? c : null;
   }

   @Inject(method = "method_48213", at = @At("RETURN"), cancellable = true, require = 0)
   private void turtmod$order(CallbackInfoReturnable<List<class_640>> cir) {
      TurtModConfig c = turtmod$cfg();
      if (c == null) return;
      List<class_640> list = new ArrayList<>(cir.getReturnValue());
      class_310 mc = class_310.method_1551();
      // Sort: server order (default) / name / ping (low first)
      switch (c.hud.tabSort) {
         case NAME -> list.sort(java.util.Comparator.comparing(e -> e.method_2966().name().toLowerCase(java.util.Locale.ROOT)));
         case PING -> list.sort(java.util.Comparator.comparingInt(e -> e.method_2959() <= 0 ? Integer.MAX_VALUE : e.method_2959()));
         default -> { }
      }
      if (c.hud.tabSelfOnTop && mc.field_1724 != null) {
         java.util.UUID me = mc.field_1724.method_5667();
         for (int i = 0; i < list.size(); i++) {
            if (me.equals(list.get(i).method_2966().id())) {
               list.add(0, list.remove(i));
               break;
            }
         }
      }
      int max = Math.max(1, Math.min(80, c.hud.tabMaxPlayers));
      cir.setReturnValue(list.size() > max ? list.subList(0, max) : list);
   }

   @Inject(method = "method_1923", at = @At("HEAD"), cancellable = true, require = 0)
   private void turtmod$ping(class_332 ctx, int width, int x, int y, class_640 entry, CallbackInfo ci) {
      TurtModConfig c = turtmod$cfg();
      if (c == null) return;
      if (c.hud.tabHidePing) {
         ci.cancel();
         return;
      }
      if (!c.hud.tabPingNumbers) return;
      ci.cancel();
      int ping = entry.method_2959();
      String s = ping < 0 ? "?" : String.valueOf(ping);
      int[] pc = c.hud.tabPingColors;
      int col = ping <= 0 && c.hud.tabHideFakePing ? 0 : ping < 0 ? 0xFFAAAAAA
         : 0xFF000000 | ((ping < 75 ? pc[0] : ping < 145 ? pc[1] : ping < 200 ? pc[2] : ping < 300 ? pc[3] : ping < 400 ? pc[4] : pc[5]) & 0xFFFFFF);
      if (col == 0) return;
      var f = class_310.method_1551().field_1772;
      float k = 0.75f;   // a little smaller so 3 digits fit where the bars were
      ctx.method_51448().pushMatrix();
      ctx.method_51448().translate(x + width - 1 - f.method_1727(s) * k, y + 1);
      ctx.method_51448().scale(k, k);
      ctx.method_51433(f, s, 0, 0, col, true);
      ctx.method_51448().popMatrix();
   }

   @Redirect(method = "method_1919", at = @At(value = "INVOKE", target = "Lnet/minecraft/class_310;method_1542()Z"), require = 0)
   private boolean turtmod$headsSp(class_310 mc) {
      TurtModConfig c = turtmod$cfg();
      if (com.turtmod.ui.menu.RealPreviews.TAB != null) return c == null || !c.hud.tabHideHeads;   // menu preview: heads like a server
      return (c == null || !c.hud.tabHideHeads) && mc.method_1542();
   }

   @Redirect(method = "method_1919", at = @At(value = "INVOKE", target = "Lnet/minecraft/class_2535;method_10771()Z"), require = 0)
   private boolean turtmod$headsMp(class_2535 conn) {
      TurtModConfig c = turtmod$cfg();
      return conn != null && (c == null || !c.hud.tabHideHeads) && conn.method_10771();
   }

   @Redirect(method = "method_1919", at = @At(value = "FIELD", target = "Lnet/minecraft/class_355;field_2153:Lnet/minecraft/class_2561;"), require = 0)
   private class_2561 turtmod$header(class_355 self) {
      TurtModConfig c = turtmod$cfg();
      return c != null && c.hud.tabHideHeader ? null : ((PlayerListHudAccessor) self).turtmod$header();
   }

   @Redirect(method = "method_1919", at = @At(value = "FIELD", target = "Lnet/minecraft/class_355;field_2154:Lnet/minecraft/class_2561;"), require = 0)
   private class_2561 turtmod$footer(class_355 self) {
      TurtModConfig c = turtmod$cfg();
      return c != null && c.hud.tabHideFooter ? null : ((PlayerListHudAccessor) self).turtmod$footer();
   }

   // method_25294 fills in method_1919: 0 = header block, 1 = list block, 2 = each row stripe, 3 = footer block
   @Redirect(method = "method_1919", at = @At(value = "INVOKE", target = "Lnet/minecraft/class_332;method_25294(IIIII)V", ordinal = 0), require = 0)
   private void turtmod$headerBg(class_332 ctx, int x1, int y1, int x2, int y2, int color) {
      TurtModConfig c = turtmod$cfg();
      turtmod$fill(ctx, x1, y1, x2, y2, c == null ? color : c.hud.tabHeaderColor, c, com.turtmod.config.GradientKeys.TAB_HEADER);
   }

   @Redirect(method = "method_1919", at = @At(value = "INVOKE", target = "Lnet/minecraft/class_332;method_25294(IIIII)V", ordinal = 1), require = 0)
   private void turtmod$bodyBg(class_332 ctx, int x1, int y1, int x2, int y2, int color) {
      TurtModConfig c = turtmod$cfg();
      turtmod$fill(ctx, x1, y1, x2, y2, c == null ? color : c.hud.tabBgColor, c, com.turtmod.config.GradientKeys.TAB_BG);
   }

   @Redirect(method = "method_1919", at = @At(value = "INVOKE", target = "Lnet/minecraft/class_332;method_25294(IIIII)V", ordinal = 2), require = 0)
   private void turtmod$rowBg(class_332 ctx, int x1, int y1, int x2, int y2, int color) {
      TurtModConfig c = turtmod$cfg();
      turtmod$fill(ctx, x1, y1, x2, y2, c == null ? color : c.hud.tabRowColor, c, com.turtmod.config.GradientKeys.TAB_ROW);
   }

   @Redirect(method = "method_1919", at = @At(value = "INVOKE", target = "Lnet/minecraft/class_332;method_25294(IIIII)V", ordinal = 3), require = 0)
   private void turtmod$footerBg(class_332 ctx, int x1, int y1, int x2, int y2, int color) {
      TurtModConfig c = turtmod$cfg();
      turtmod$fill(ctx, x1, y1, x2, y2, c == null ? color : c.hud.tabFooterColor, c, com.turtmod.config.GradientKeys.TAB_FOOTER);
   }

   /** Tab fill in the chosen colour, or a top-to-bottom gradient when that colour has one (alpha from the colour). */
   @org.spongepowered.asm.mixin.Unique
   private static void turtmod$fill(class_332 ctx, int x1, int y1, int x2, int y2, int color, TurtModConfig c, String key) {
      TurtModConfig.GradientDef g = c == null ? null : c.gradients.get(key);
      if (g != null && g.isGradient()) {
         int a = color & 0xFF000000;
         ctx.method_25296(x1, y1, x2, y2, a | (g.colorAt(0f) & 0xFFFFFF), a | (g.colorAt(1f) & 0xFFFFFF));
      } else {
         ctx.method_25294(x1, y1, x2, y2, color);
      }
   }

   @org.spongepowered.asm.mixin.Unique private boolean turtmod$tabPushed;

   @Inject(method = "method_1919", at = @At("HEAD"), require = 0)
   private void turtmod$tabIn(class_332 ctx, int width, net.minecraft.class_269 sb, net.minecraft.class_266 obj, CallbackInfo ci) {
      TurtModConfig c = turtmod$cfg();
      this.turtmod$tabPushed = c != null && (c.hud.tabScalePercent != 100 || c.hud.tabOffsetY != 0 || c.hud.tabOffsetX != 0);
      if (!this.turtmod$tabPushed) return;
      float s = c.hud.tabScalePercent / 100f;
      ctx.method_51448().pushMatrix();
      ctx.method_51448().translate(width / 2f + c.hud.tabOffsetX, 10 + c.hud.tabOffsetY);
      ctx.method_51448().scale(s, s);
      ctx.method_51448().translate(-width / 2f, -10);
   }

   @Inject(method = "method_1919", at = @At("RETURN"), require = 0)
   private void turtmod$tabOut(class_332 ctx, int width, net.minecraft.class_269 sb, net.minecraft.class_266 obj, CallbackInfo ci) {
      if (this.turtmod$tabPushed) ctx.method_51448().popMatrix();
      this.turtmod$tabPushed = false;
   }
}
