package com.turtmod.mixin.client;

import com.turtmod.TurtModClient;
import com.turtmod.config.TurtModConfig;
import net.minecraft.class_1011;
import net.minecraft.class_10539;
import net.minecraft.class_2960;
import net.minecraft.class_3300;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * World Colors "Enchant Glint Color": the purple glint textures (enchanted_glint_item / _armor) are repainted by
 * brightness onto your colour when they load (class_10539.method_65871 = read a texture's contents, 1.21.11).
 * Applies on the next texture reload. Glint speed and strength are vanilla options (Accessibility).
 */
@Mixin(class_10539.class)
public abstract class GlintColorMixin {
   @Inject(method = "method_65871", at = @At("RETURN"), cancellable = true, require = 0)
   private static void turtmod$glint(class_3300 manager, class_2960 id, CallbackInfoReturnable<class_10539> cir) {
      if (id == null || !"minecraft".equals(id.method_12836())) return;
      String p = id.method_12832();
      if (!p.equals("textures/misc/enchanted_glint_item.png") && !p.equals("textures/misc/enchanted_glint_armor.png")) return;
      TurtModConfig c = TurtModClient.getConfig();
      if (c == null || !c.misc.enabled || !c.visual.glintColorOn) return;
      if (c.visual.oldGlint && p.equals("textures/misc/enchanted_glint_armor.png")) {
         // Old glint (minecraft.wiki "Glint" history): 23w04a/23w05a darkened the ARMOUR glint; the item glint still
         // uses the 1.15-pre1..23w03a texture. So the pre-1.19.4 look = armour uses the item pattern again.
         class_10539 armour = cir.getReturnValue();
         if (armour != null && armour.comp_3447() != null) {
            try {
               class_10539 item = class_10539.method_65871(manager, class_2960.method_60656("textures/misc/enchanted_glint_item.png"));
               if (item != null && item.comp_3447() != null) {
                  class_1011 dst = armour.comp_3447(), src = item.comp_3447();
                  int dw = dst.method_4307(), dh = dst.method_4323(), sw = src.method_4307(), sh = src.method_4323();
                  for (int y = 0; y < dh; y++) {
                     for (int x = 0; x < dw; x++) dst.method_61941(x, y, src.method_61940(x * sw / dw, y * sh / dh));
                  }
                  item.close();   // the nested load already applied your colour to it if Custom Colour is on
                  return;
               }
            } catch (Exception ignored) {
            }
         }
      }
      if (!c.visual.glintCustomColor) return;
      class_10539 contents = cir.getReturnValue();
      if (contents == null || contents.comp_3447() == null) return;
      turtmod$recolor(contents.comp_3447(), c.visual.glintColor, c);
   }

   /** Repaint by brightness: the pattern is kept, its brightest pixel becomes the colour (vanilla glint is additive). */
   private static void turtmod$recolor(class_1011 img, int color, com.turtmod.config.TurtModConfig c) {
      int cr = (color >> 16) & 0xFF, cg = (color >> 8) & 0xFF, cb = color & 0xFF;
      com.turtmod.config.TurtModConfig.GlintPattern pat = c.visual.glintPattern;
      int w = Math.max(1, img.method_4307()), hh = Math.max(1, img.method_4323());
      // the vanilla glint is a dark texture added on top: normalise to its brightest pixel so the colour shows
      float max = 0.01f;
      for (int y = 0; y < img.method_4323(); y++) {
         for (int x = 0; x < img.method_4307(); x++) {
            int px = img.method_61940(x, y);
            max = Math.max(max, (0.299f * ((px >> 16) & 0xFF) + 0.587f * ((px >> 8) & 0xFF) + 0.114f * (px & 0xFF)) / 255f);
         }
      }
      for (int y = 0; y < img.method_4323(); y++) {
         for (int x = 0; x < img.method_4307(); x++) {
            int px = img.method_61940(x, y);
            int a = px >>> 24;
            float l = (0.299f * ((px >> 16) & 0xFF) + 0.587f * ((px >> 8) & 0xFF) + 0.114f * (px & 0xFF)) / 255f;
            float k = l / max;   // additive: brightness pattern kept, peak = your colour
            if (pat != null && pat != com.turtmod.config.TurtModConfig.GlintPattern.SOLID) {
               // diagonal bands across the texture: they slide along with vanilla's moving glint
               float t = ((x / (float) w) + (y / (float) hh)) * 0.5f;
               int col = pat == com.turtmod.config.TurtModConfig.GlintPattern.RAINBOW
                  ? java.awt.Color.HSBtoRGB(t, 0.85f, 1f)
                  : turtmod$mix(color, c.visual.glintColor2, (float) (0.5 - 0.5 * Math.cos(t * Math.PI * 2)));
               cr = (col >> 16) & 0xFF; cg = (col >> 8) & 0xFF; cb = col & 0xFF;
            }
            int r = Math.min(255, Math.round(cr * k)), g = Math.min(255, Math.round(cg * k)), b = Math.min(255, Math.round(cb * k));
            img.method_61941(x, y, (a << 24) | (r << 16) | (g << 8) | b);
         }
      }
   }

   private static int turtmod$mix(int a, int b, float t) {
      int r = Math.round(((a >> 16) & 0xFF) + (((b >> 16) & 0xFF) - ((a >> 16) & 0xFF)) * t);
      int g = Math.round(((a >> 8) & 0xFF) + (((b >> 8) & 0xFF) - ((a >> 8) & 0xFF)) * t);
      int bl = Math.round((a & 0xFF) + ((b & 0xFF) - (a & 0xFF)) * t);
      return (r << 16) | (g << 8) | bl;
   }
}
