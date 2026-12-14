package com.turtmod.mixin.client;

import com.turtmod.ui.BrandingRenderer;
import com.turtmod.ui.TurtUIUtils;
import net.minecraft.class_310;
import net.minecraft.class_332;
import net.minecraft.class_425;
import java.awt.Color;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({class_425.class})
public abstract class SplashScreenMixin {
   @Shadow
   private float field_17770;   // smoothed load progress (class_425, 1.21.11)

   private static final String[] TURTMOD$TIPS = {
      "Right Shift opens the TurtMod menu",
      "Press \\ for quick search of every setting",
      "Every module has a live preview in the menu",
      "Profiles: save your whole setup and share it as a code",
      "Hover a chat message to copy it, as text or as a picture",
      "Ctrl + F in chat searches your chat history"
   };
   private static final int TURTMOD$TIP = (int) (System.nanoTime() % TURTMOD$TIPS.length + TURTMOD$TIPS.length) % TURTMOD$TIPS.length;

   private static boolean turtmod$on() {
      com.turtmod.config.TurtModConfig c = com.turtmod.TurtModClient.getConfig();
      return c != null && c.misc.turtLoadingScreen;
   }

   /** Background colour: TurtMod's dark panel colour instead of Mojang red (keeps vanilla's fade alpha). */
   @Redirect(method = "method_25394", at = @At(value = "INVOKE", target = "Ljava/util/function/IntSupplier;getAsInt()I"), require = 0)
   private int turtmod$bg(java.util.function.IntSupplier s) {
      return turtmod$on() ? 0xFF0F1513 : s.getAsInt();
   }

   /** Progress bar: a thin rounded bar in the TurtMod accent colour (vanilla's white box bar otherwise). */
   @Redirect(method = "method_25394", at = @At(value = "INVOKE", target = "Lnet/minecraft/class_425;method_18103(Lnet/minecraft/class_332;IIIIF)V"), require = 0)
   private void turtmod$bar(class_425 self, class_332 ctx, int x1, int y1, int x2, int y2, float opacity) {
      if (!turtmod$on()) {
         ((SplashScreenInvoker) self).turtmod$drawBar(ctx, x1, y1, x2, y2, opacity);
         return;
      }
      float a = Math.max(0f, Math.min(1f, opacity));
      float w = x2 - x1, h = 4, y = (y1 + y2) / 2f - h / 2f;
      float p = Math.max(0f, Math.min(1f, this.field_17770));
      com.turtmod.ui.kit.PixelBox.shape(ctx, x1, y, w, h, 0, com.turtmod.ui.menu.Paint.alpha(0xFF1D2622, a));
      if (p > 0) com.turtmod.ui.kit.PixelBox.shape(ctx, x1, y, Math.max(2, Math.round(w * p)), h, 0, com.turtmod.ui.menu.Paint.alpha(com.turtmod.ui.menu.TurtMenuScreen.ACCENT, a));
      if (a > 0.5f) com.turtmod.ui.JoinScreenArt.turtle(ctx, x1 + (w - 10) * p, y - 5, com.turtmod.ui.menu.TurtMenuScreen.ACCENT, 0xFFB8D99A);   // walks to the REAL %
      class_310 mc = class_310.method_1551();
      if (mc.field_1687 == null && mc.field_1755 == null) return;   // first start-up load: text shaders aren't ready yet
      net.minecraft.class_327 f = mc.field_1772;
      String tip = TURTMOD$TIPS[TURTMOD$TIP];
      String pct = "Loading resources  " + Math.round(p * 100) + "%  \u00b7  " + net.fabricmc.loader.api.FabricLoader.getInstance().getAllMods().size() + " mods";   // vanilla's own reload progress
      com.turtmod.ui.menu.Paint.textScaled(ctx, f, pct, (x1 + x2) / 2f - f.method_1727(pct) * 0.7f / 2f, y + 8, 0.7f, com.turtmod.ui.menu.Paint.alpha(0xFF66776F, a));
      com.turtmod.ui.menu.Paint.text(ctx, f, tip, (x1 + x2) / 2f - f.method_1727(tip) / 2f, y + 18, com.turtmod.ui.menu.Paint.alpha(0xFF92A89D, a));
   }

   private float turtmod$fade = 0f;
   private long turtmod$lastNs = System.nanoTime();

   @Inject(method = {"method_25394"}, at = {@At("TAIL")})
   private void turtmod$renderLogoOnLoading(class_332 context, int mouseX, int mouseY, float delta, CallbackInfo ci) {
      long now = System.nanoTime();
      float dt = Math.min((now - turtmod$lastNs) / 1_000_000_000f, 0.1f);
      turtmod$lastNs = now;
      turtmod$fade = TurtUIUtils.lerp01(turtmod$fade, 1f, dt, 6f);

      int w = context.method_51421();

      // Logo in the space ABOVE Mojang's logo (vanilla: logo height = min(w * 0.75, h) * 0.25, centred on h / 2),
      // shrunk to fit so it never sits on top of it in small windows / big GUI scales
      int h = context.method_51443();
      float mojTop = h / 2f - (float) (Math.min(w * 0.75, h) * 0.25) / 2f;
      boolean sub = mojTop >= 70;   // room for the "Made by" line too
      int text = sub ? 26 : 14;
      int logoH = (int) Math.max(16, Math.min(76, mojTop - text - 10));
      int logoW = logoH;
      int lx = w / 2 - logoW / 2;
      int ly = (int) Math.max(2, (mojTop - logoH - text) / 2f);

      int alpha = (int)(turtmod$fade * 220);
      if (alpha <= 0) return;

      // Logo
      BrandingRenderer.drawLogo(context, lx, ly, logoW, logoH);

      // name + subtitle, fading in with the logo (plain accent, no gradient)
      net.minecraft.class_327 font = class_310.method_1551().field_1772;
      float k = alpha / 220f;
      com.turtmod.ui.menu.Paint.text(context, font, "TurtMod", w / 2f - font.method_1727("TurtMod") / 2f, ly + logoH + 4,
         com.turtmod.ui.menu.Paint.alpha(com.turtmod.ui.menu.TurtMenuScreen.ACCENT, k));
      if (sub) com.turtmod.ui.menu.Paint.text(context, font, "Made by Tzy", w / 2f - font.method_1727("Made by Tzy") / 2f, ly + logoH + 16,
         com.turtmod.ui.menu.Paint.alpha(0xFF92A89D, k));
   }
}
