package com.turtmod.mixin.client;

import com.turtmod.ui.BrandingRenderer;
import com.turtmod.ui.menu.Paint;
import com.turtmod.ui.menu.TurtMenuScreen;
import com.turtmod.utils.UpdateChecker;
import net.minecraft.class_310;
import net.minecraft.class_327;
import net.minecraft.class_332;
import net.minecraft.class_442;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Title screen brand: a small pill (logo, "TurtMod", real version) top-left that never covers the Minecraft logo. */
@Mixin({class_442.class})
public abstract class TitleScreenVisualsMixin {
   @Unique
   private static String turtmod$version;

   @Inject(method = {"method_25394"}, at = {@At("TAIL")})
   private void turtmod$renderBranding(class_332 context, int mouseX, int mouseY, float delta, CallbackInfo ci) {
      class_327 f = class_310.method_1551().field_1772;
      int sw = context.method_51421();
      if (turtmod$version == null) {
         String v = UpdateChecker.currentVersion();
         int plus = v == null ? -1 : v.indexOf('+');
         turtmod$version = v == null || v.isEmpty() ? "" : "v" + (plus > 0 ? v.substring(0, plus) : v);
      }
      int x = 8, y = 8, logo = 18;
      String name = "TurtMod";
      float textW = Math.max(f.method_1727(name), f.method_1727(turtmod$version) * 0.75f);
      float pillW = 6 + logo + 6 + textW + 8;
      // the vanilla MINECRAFT logo is ~274 px wide, centred: shrink to the icon if the pill would touch it
      boolean compact = x + pillW > sw / 2f - 140;
      if (compact) pillW = logo + 12;
      com.turtmod.ui.kit.PixelBox.round(context, x, y, pillW, logo + 8, 7, 0xB0121519);
      BrandingRenderer.drawLogo(context, x + 6, y + 4, logo, logo);
      if (!compact) {
         Paint.text(context, f, name, x + 6 + logo + 6, y + 4, TurtMenuScreen.ACCENT);
         Paint.textScaled(context, f, turtmod$version, x + 6 + logo + 6, y + 15, 0.75f, TurtMenuScreen.MUTED);
      }
   }
}
