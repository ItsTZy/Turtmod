package com.turtmod.mixin.client;

import com.turtmod.TurtModClient;
import com.turtmod.config.TurtModConfig;
import net.minecraft.class_266;
import net.minecraft.class_327;
import net.minecraft.class_329;
import net.minecraft.class_332;
import net.minecraft.class_2561;
import net.minecraft.class_9779;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Scoreboard Tweaks (and full hide). Hooks the sidebar render ({@code class_329.method_1757}):
 * <ul>
 *   <li>full hide — cancels the render;</li>
 *   <li>hide numbers — skips the right-aligned score draw ({@code comp_2132}, the 3rd text draw);</li>
 *   <li>hide background — skips both {@code method_25294} fills;</li>
 *   <li>scale + X/Y offset — pushes a 2D matrix anchored to the screen's right edge.</li>
 * </ul>
 */
@Mixin({class_329.class})
public abstract class HideScoreboardMixin {
   private static boolean turtmod$pushed = false;
   private static boolean turtmod$sequential = false;
   private static int turtmod$lastHash;
   private static long turtmod$changedAt;

   @Inject(
      method = {"method_55803"},
      at = {@At("HEAD")},
      cancellable = true,
      require = 0
   )
   private void turtmod$hideScoreboardRoot(class_332 context, class_9779 tickCounter, CallbackInfo ci) {
      TurtModConfig config = TurtModClient.getConfig();
      if (config != null && config.misc.enabled && config.visual.scoreboardTweaksEnabled) {
         net.minecraft.class_310 mc = net.minecraft.class_310.method_1551();
         if (config.visual.hideScoreboard || (config.visual.scoreboardHideWithF3 && mc.field_61504 != null && mc.field_61504.method_72776())) {
            ci.cancel();
         }
      }
   }

   @Inject(
      method = {"method_1757"},
      at = {@At("HEAD")},
      cancellable = true,
      require = 0
   )
   private void turtmod$scoreboardHead(class_332 context, class_266 objective, CallbackInfo ci) {
      turtmod$pushed = false;
      TurtModConfig config = TurtModClient.getConfig();
      if (config == null || !config.misc.enabled || !config.visual.scoreboardTweaksEnabled) {
         return;
      }
      if (config.visual.hideScoreboard) {
         ci.cancel();
         return;
      }
      if (config.visual.scoreboardShowSeconds > 0) {
         // "Show Only After A Change": visible N seconds after any line/score changes, or while Tab is held
         int hash = objective.method_1114().getString().hashCode();
         try {
            for (net.minecraft.class_9011 e : objective.method_1117().method_1184(objective)) hash = hash * 31 + e.comp_2127().hashCode() * 7 + e.comp_2128();
         } catch (RuntimeException ignored) {
         }
         long now = System.currentTimeMillis();
         if (hash != turtmod$lastHash) {
            turtmod$lastHash = hash;
            turtmod$changedAt = now;
         }
         net.minecraft.class_310 mc = net.minecraft.class_310.method_1551();
         boolean tab = mc.field_1690 != null && mc.field_1690.field_1907.method_1434();
         if (!tab && now - turtmod$changedAt > config.visual.scoreboardShowSeconds * 1000L) {
            ci.cancel();
            return;
         }
      }
      turtmod$sequential = false;
      if (config.visual.scoreboardHideNumbers && config.visual.scoreboardHideOnlySequential) {
         // "1, 2, 3..." counters (the usual server sidebar trick) carry no information; real scores do
         try {
            int[] v = objective.method_1117().method_1184(objective).stream().filter(e -> !e.method_55385())
               .mapToInt(net.minecraft.class_9011::comp_2128).sorted().toArray();
            boolean seq = v.length > 0;
            for (int i = 1; i < v.length && seq; i++) seq = v[i] == v[i - 1] + 1;
            turtmod$sequential = seq;
         } catch (RuntimeException ignored) {
         }
      }
      int scalePct = config.visual.scoreboardScalePercent;
      float s = scalePct <= 0 ? 1.0F : scalePct / 100.0F;
      int ox = config.visual.scoreboardOffsetX;
      int oy = config.visual.scoreboardOffsetY;
      if (s != 1.0F || ox != 0 || oy != 0) {
         // Anchor scaling to the right edge so the sidebar stays attached to the right side.
         int sw = context.method_51421();
         context.method_51448().pushMatrix();
         context.method_51448().translate((float)(sw + ox), (float)oy);
         context.method_51448().scale(s, s);
         context.method_51448().translate((float)(-sw), 0.0F);
         turtmod$pushed = true;
      }
   }

   @Inject(
      method = {"method_1757"},
      at = {@At("RETURN")},
      require = 0
   )
   private void turtmod$scoreboardReturn(class_332 context, class_266 objective, CallbackInfo ci) {
      if (turtmod$pushed) {
         context.method_51448().popMatrix();
         turtmod$pushed = false;
      }
   }

   // Hide background: skip both translucent fills.
   @Redirect(
      method = {"method_1757"},
      at = @At(value = "INVOKE", target = "Lnet/minecraft/class_332;method_25294(IIIII)V"),
      require = 0
   )
   private void turtmod$scoreboardBackground(class_332 ctx, int x1, int y1, int x2, int y2, int color) {
      com.turtmod.hud.HudPanelsFeature.captureScoreboard(x1, y1, x2, y2); // feed HUD-editor sync
      TurtModConfig config = TurtModClient.getConfig();
      if (config != null && config.misc.enabled && config.visual.scoreboardTweaksEnabled && config.visual.scoreboardHideBackground) {
         return;
      }
      // "Title Background Colour": the title row is the fill drawn with vanilla's 40% text background
      if (config != null && config.misc.enabled && config.visual.scoreboardTweaksEnabled && config.visual.scoreboardTitleBgOn
            && color == net.minecraft.class_310.method_1551().field_1690.method_19345(0.4f)) {
         int ta = config.visual.scoreboardTitleBgColor >>> 24;
         ctx.method_25294(x1, y1, x2, y2, ((ta == 0 ? 0x80 : ta) << 24) | (config.visual.scoreboardTitleBgColor & 0xFFFFFF));
         return;
      }
      if (config != null && config.misc.enabled && config.visual.scoreboardTweaksEnabled && config.visual.scoreboardCustomBg) {
         int a = config.visual.scoreboardBgColor >>> 24;
         if (a == 0) a = 0x66;
         TurtModConfig.GradientDef g = config.gradients.get(com.turtmod.config.GradientKeys.SCOREBOARD_BG);
         if (g != null && g.isGradient()) {   // vertical gradient over the whole sidebar (top stop -> bottom stop)
            int top = com.turtmod.hud.HudPanelsFeature.scoreboardTop(), bot = com.turtmod.hud.HudPanelsFeature.scoreboardBottom();
            float span = Math.max(1, bot - top);
            int c1 = (a << 24) | (g.colorAt(Math.max(0f, Math.min(1f, (y1 - top) / span))) & 0xFFFFFF);
            int c2 = (a << 24) | (g.colorAt(Math.max(0f, Math.min(1f, (y2 - top) / span))) & 0xFFFFFF);
            ctx.method_25296(x1, y1, x2, y2, c1, c2);
         } else {
            ctx.method_25294(x1, y1, x2, y2, (a << 24) | (config.visual.scoreboardBgColor & 0xFFFFFF));
         }
         return;
      }
      ctx.method_25294(x1, y1, x2, y2, color);
   }

   // Hide numbers: skip the right-aligned score draw (3rd method_51439: title, name, score).
   @Redirect(
      method = {"method_1757"},
      at = @At(value = "INVOKE", target = "Lnet/minecraft/class_332;method_51439(Lnet/minecraft/class_327;Lnet/minecraft/class_2561;IIIZ)V", ordinal = 2),
      require = 0
   )
   private void turtmod$scoreboardNumber(class_332 ctx, class_327 font, class_2561 text, int x, int y, int color, boolean shadow) {
      TurtModConfig config = TurtModClient.getConfig();
      if (config != null && config.misc.enabled && config.visual.scoreboardTweaksEnabled && config.visual.scoreboardHideNumbers
            && (!config.visual.scoreboardHideOnlySequential || turtmod$sequential)) {
         return;
      }
      if (config != null && config.misc.enabled && config.visual.scoreboardTweaksEnabled && config.visual.scoreboardNumberColorOn) {
         text = net.minecraft.class_2561.method_43470(text.getString());   // drop the server's red so our colour shows
         color = 0xFF000000 | (config.visual.scoreboardNumberColor & 0xFFFFFF);
      }
      ctx.method_51439(font, text, x, y, color, shadow && !(config != null && config.visual.scoreboardTweaksEnabled && config.visual.scoreboardNoShadow));
   }

   // Title (ordinal 0) and names (ordinal 1): no shadow option.
   // Hide Title: an empty title line (the row stays so the layout doesn't jump)
   @org.spongepowered.asm.mixin.injection.ModifyArg(method = {"method_1757"}, at = @At(value = "INVOKE",
      target = "Lnet/minecraft/class_332;method_51439(Lnet/minecraft/class_327;Lnet/minecraft/class_2561;IIIZ)V", ordinal = 0), index = 1, require = 0)
   private class_2561 turtmod$hideTitle(class_2561 title) {
      TurtModConfig c = TurtModClient.getConfig();
      return c != null && c.misc.enabled && c.visual.scoreboardTweaksEnabled && c.visual.scoreboardHideTitle ? class_2561.method_43473() : title;
   }

   @org.spongepowered.asm.mixin.injection.ModifyArg(method = {"method_1757"}, at = @At(value = "INVOKE",
      target = "Lnet/minecraft/class_332;method_51439(Lnet/minecraft/class_327;Lnet/minecraft/class_2561;IIIZ)V", ordinal = 0), index = 5, require = 0)
   private boolean turtmod$titleShadow(boolean shadow) {
      TurtModConfig c = TurtModClient.getConfig();
      return shadow && !(c != null && c.misc.enabled && c.visual.scoreboardTweaksEnabled && c.visual.scoreboardNoShadow);
   }

   @org.spongepowered.asm.mixin.injection.ModifyArg(method = {"method_1757"}, at = @At(value = "INVOKE",
      target = "Lnet/minecraft/class_332;method_51439(Lnet/minecraft/class_327;Lnet/minecraft/class_2561;IIIZ)V", ordinal = 1), index = 5, require = 0)
   private boolean turtmod$nameShadow(boolean shadow) {
      TurtModConfig c = TurtModClient.getConfig();
      return shadow && !(c != null && c.misc.enabled && c.visual.scoreboardTweaksEnabled && c.visual.scoreboardNoShadow);
   }
}
