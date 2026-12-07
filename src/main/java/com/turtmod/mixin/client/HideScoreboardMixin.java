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
      if (config != null && config.misc.enabled && config.visual.scoreboardTweaksEnabled && config.visual.scoreboardHideNumbers) {
         return;
      }
      if (config != null && config.misc.enabled && config.visual.scoreboardTweaksEnabled && config.visual.scoreboardNumberColorOn) {
         text = net.minecraft.class_2561.method_43470(text.getString());   // drop the server's red so our colour shows
         color = 0xFF000000 | (config.visual.scoreboardNumberColor & 0xFFFFFF);
      }
      ctx.method_51439(font, text, x, y, color, shadow && !(config != null && config.visual.scoreboardTweaksEnabled && config.visual.scoreboardNoShadow));
   }

   // Title (ordinal 0) and names (ordinal 1): no shadow option.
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
