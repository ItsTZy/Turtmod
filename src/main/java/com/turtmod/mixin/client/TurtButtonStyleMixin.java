package com.turtmod.mixin.client;

import com.turtmod.TurtModClient;
import com.turtmod.config.TurtModConfig;
import com.turtmod.ui.menu.Paint;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.class_332;
import net.minecraft.class_339;
import net.minecraft.class_4264;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Draws every vanilla button (title screen, pause menu, options, ...) in the TurtMod style: the menu's dark rounded
 * surface with a clear outline and top highlight (a framed look, inspired by a pack the user likes) that takes the
 * theme accent on hover. Only the background changes; the label
 * is still vanilla. Toggle: Utility -> TurtMod Buttons.
 *
 * <p>Verified 1.21.11: class_4264 (PressableWidget).method_75794(class_332) draws the button background
 * sprite; class_339 getters: method_46426/46427 = x/y, method_25368/25364 = width/height,
 * method_49606 = hovered, method_25370 = focused, field_22763 = active.
 */
@Mixin(class_4264.class)
public abstract class TurtButtonStyleMixin extends class_339 {
   protected TurtButtonStyleMixin(int x, int y, int w, int h, net.minecraft.class_2561 msg) {
      super(x, y, w, h, msg);
   }

   // per button: hover amount + its own last-frame time (a shared timer made the speed depend on button count)
   @Unique
   private float turtmod$hover;
   @Unique
   private long turtmod$lastNs;
   /** This frame's label was already drawn as "name ... value" (cycling options). */
   @Unique
   private boolean turtmod$labelDone;

   @Inject(method = "method_75794", at = @At("HEAD"), cancellable = true)
   private void turtmod$drawButton(class_332 ctx, CallbackInfo ci) {
      TurtModConfig cfg = TurtModClient.getConfig();
      if (cfg == null || !cfg.misc.enabled) return;
      if (!cfg.misc.turtButtons && !(cfg.misc.turtPauseButtons
            && net.minecraft.class_310.method_1551().field_1755 instanceof net.minecraft.class_433)) {
         return;
      }
      class_339 w = (class_339) (Object) this;
      long now = System.nanoTime();
      float dt = this.turtmod$lastNs == 0L ? 0f : Math.min((now - this.turtmod$lastNs) / 1e9f, 0.05f);
      this.turtmod$lastNs = now;
      boolean active = w.field_22763;
      boolean hov = active && (w.method_49606() || w.method_25370());
      float k = this.turtmod$hover = Paint.approach(this.turtmod$hover, hov ? 1f : 0f, Math.max(dt, 1f / 240f), 16f);

      int x = w.method_46426(), y = w.method_46427(), bw = w.method_25368(), bh = w.method_25364();
      if (bw < 8 || bh < 8) return;   // tiny widgets keep vanilla
      // TurtMod button = the kit's bevel button (pixel corners, 2 px bottom bevel, pressed = 1 px down).
      // Always the dark Night Pond face: vanilla draws its label in white on top.
      com.turtmod.ui.kit.VanillaButtonLook.draw(ctx, x, y, bw, bh, active, hov, w.method_25370(), k,
         com.turtmod.hud.CustomThemeRenderer.getAccentColor(cfg) | 0xFF000000);
      this.turtmod$labelDone = false;
      if ((Object) this instanceof net.minecraft.class_5676<?>) {   // "Name: value" options: name left, value right
         String label = w.method_25369().getString();
         int cut = label.lastIndexOf(": ");
         if (cut > 0 && bw >= 90) {
            net.minecraft.class_327 f = net.minecraft.class_310.method_1551().field_1772;
            String name = label.substring(0, cut), value = label.substring(cut + 2);
            boolean onOff = value.equalsIgnoreCase("on") || value.equalsIgnoreCase("off");
            int vcol = !active ? 0xFF7C8E85 : onOff && value.equalsIgnoreCase("on") ? com.turtmod.ui.menu.TurtMenuScreen.ACCENT : 0xFFB7C6BF;
            int vw = Paint.uiWidth(f, value);
            int ty = Math.round(y + (bh - 7) / 2f);
            Paint.uiText(ctx, f, Paint.uiFit(f, name, bw - vw - 18), x + 6, ty, active ? 0xFFE4ECE8 : 0xFF7C8E85);
            Paint.uiText(ctx, f, value, x + bw - 6 - vw, ty, vcol);
            this.turtmod$labelDone = true;
         }
      }
      ci.cancel();
   }

   /**
    * The standard label path only (buttons that draw their own text never come here): same text, same vanilla
    * centring / scrolling, just in TurtMod's smooth font. Colours inside the label are kept.
    */
   @Inject(method = "method_75793", at = @At("HEAD"), cancellable = true)
   private void turtmod$smoothLabel(net.minecraft.class_12225 drawer, CallbackInfo ci) {
      TurtModConfig cfg = TurtModClient.getConfig();
      if (cfg == null || !cfg.misc.enabled) return;
      if (!cfg.misc.turtButtons && !(cfg.misc.turtPauseButtons
            && net.minecraft.class_310.method_1551().field_1755 instanceof net.minecraft.class_433)) return;
      if (this.method_25368() < 8 || this.method_25364() < 8) return;
      if (this.turtmod$labelDone) {
         ci.cancel();
         return;
      }
      net.minecraft.class_11719 font = Paint.uiFont();
      this.method_75799(drawer, this.method_25369().method_27661().method_27694(st -> st.method_27704(font)), 2);
      ci.cancel();
   }
}
