package com.turtmod.mixin.client;

import com.turtmod.TurtModClient;
import com.turtmod.config.TurtModConfig;
import com.turtmod.ui.kit.PixelBox;
import com.turtmod.ui.kit.Tokens;
import com.turtmod.ui.menu.Paint;
import net.minecraft.class_2561;
import net.minecraft.class_332;
import net.minecraft.class_339;
import net.minecraft.class_357;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Vanilla sliders (FOV, volume, render distance, ...) in the TurtMod style when TurtMod Buttons is on: a flat face,
 * the filled part in a quiet accent, a solid accent handle, the label in TurtMod's font. Value and dragging are
 * untouched (vanilla still owns them). Verified 1.21.11: class_357.method_48579 draws it, field_22753 = value 0..1.
 */
@Mixin(class_357.class)
public abstract class TurtSliderStyleMixin extends class_339 {
   @Shadow
   protected double field_22753;

   protected TurtSliderStyleMixin(int x, int y, int w, int h, class_2561 msg) {
      super(x, y, w, h, msg);
   }

   @Inject(method = "method_48579", at = @At("HEAD"), cancellable = true)
   private void turtmod$drawSlider(class_332 ctx, int mx, int my, float delta, CallbackInfo ci) {
      TurtModConfig cfg = TurtModClient.getConfig();
      if (cfg == null || !cfg.misc.enabled || !cfg.misc.turtButtons) return;
      int x = this.method_46426(), y = this.method_46427(), w = this.method_25368(), h = this.method_25364();
      if (w < 16 || h < 8) return;
      Tokens t = Tokens.cur();
      int accent = com.turtmod.ui.menu.TurtMenuScreen.ACCENT;
      boolean on = this.field_22763;
      boolean hov = on && (this.method_49606() || this.method_25370());
      PixelBox.box(ctx, x, y, w, h, hov ? t.hoverOf(t.card) : t.card, hov ? t.lineStrong : t.line);
      // "Name: value" -> name on the left, value on the right, a thin track underneath
      net.minecraft.class_327 f = net.minecraft.class_310.method_1551().field_1772;
      String label = this.method_25369().getString();
      int cut = label.lastIndexOf(": ");
      String name = cut > 0 ? label.substring(0, cut) : label, value = cut > 0 ? label.substring(cut + 2) : "";
      int vw = value.isEmpty() ? 0 : Paint.uiWidth(f, value);
      int ty = y + Math.max(2, (h - 12) / 2 - 1);
      Paint.uiText(ctx, f, Paint.uiFit(f, name, w - vw - 18), x + 6, ty, on ? com.turtmod.ui.menu.TurtMenuScreen.TEXT : com.turtmod.ui.menu.TurtMenuScreen.FAINT);
      if (!value.isEmpty()) Paint.uiText(ctx, f, value, x + w - 6 - vw, ty, on ? com.turtmod.ui.menu.TurtMenuScreen.MUTED : com.turtmod.ui.menu.TurtMenuScreen.FAINT);
      int tx = x + 6, tw = w - 12, trackY = y + h - 5;
      PixelBox.shape(ctx, tx, trackY, tw, 2, 0, t.lineStrong);
      int fx = (int) Math.round(this.field_22753 * tw);
      if (fx > 0) PixelBox.shape(ctx, tx, trackY, fx, 2, 0, on ? accent : t.lineStrong);
      PixelBox.shape(ctx, tx + fx - 2, trackY - 2, 4, 6, 0, on ? (hov ? Paint.mix(accent, 0xFFFFFFFF, 0.2f) : accent) : t.lineStrong);
      if (this.method_49606()) ctx.method_74037(net.minecraft.class_11876.field_62455);
      ci.cancel();
   }
}
