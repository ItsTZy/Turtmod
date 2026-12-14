package com.turtmod.mixin.client;

import com.turtmod.visual.OldAnimations;
import net.minecraft.class_10055;
import net.minecraft.class_1007;
import net.minecraft.class_11890;
import net.minecraft.class_11901;
import net.minecraft.class_11902;
import net.minecraft.class_3532;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Old Animations "Old Cape Movement" (up to 1.12): the cape follows the body with a plain lerp (so a fast spin can
 * wrap it around), leans back as far as the movement asks (no damping, no 150 degree cap) and swings sideways
 * without the +-20 degree clamp. class_1007.method_62609 = AvatarRenderer.extractCapeState (1.21.11);
 * class_10055 fields 53536 / 53537 / 53538 = flap / lean / side lean.
 */
@Mixin(class_1007.class)
public abstract class OldCapeMixin {
   @Inject(method = "method_62609", at = @At("TAIL"), require = 0)
   private void turtmod$oldCape(class_11890 e, class_10055 s, float pt, CallbackInfo ci) {
      if (!OldAnimations.oldCape()) return;
      class_11902 cape = ((class_11901) e).method_74192();
      double d = cape.method_74200(pt) - class_3532.method_16436(pt, e.field_6014, e.method_23317());
      double y = cape.method_74201(pt) - class_3532.method_16436(pt, e.field_6036, e.method_23318());
      double g = cape.method_74202(pt) - class_3532.method_16436(pt, e.field_5969, e.method_23321());
      float body = class_3532.method_16439(pt, e.field_6220, e.field_6283);   // plain lerp, like the old game
      double sin = class_3532.method_15374(body * ((float) Math.PI / 180f));
      double cos = -class_3532.method_15362(body * ((float) Math.PI / 180f));
      float flap = class_3532.method_15363((float) y * 10f, -6f, 32f);
      float lean = Math.max(0f, (float) (d * sin + g * cos) * 100f);
      float side = (float) (d * cos - g * sin) * 100f;
      flap += class_3532.method_15374(cape.method_74206(pt) * 6f) * 32f * cape.method_74204(pt);
      s.field_53536 = flap;
      s.field_53537 = lean;
      s.field_53538 = side;
   }

   /**
    * Sword blocking in third person (you in F5 and other players): shield in the offhand + sword = the main arm in the
    * block pose and the shield hidden. class_1007.method_62604 = AvatarRenderer.extractRenderState (1.21.11).
    */
   @Inject(method = "method_62604(Lnet/minecraft/class_11890;Lnet/minecraft/class_10055;F)V", at = @At("TAIL"), require = 0)
   private void turtmod$swordBlock3p(class_11890 e, class_10055 s, float pt, CallbackInfo ci) {
      if (!((Object) e instanceof net.minecraft.class_1309 le)) return;
      boolean shield = OldAnimations.shieldSwordBlock(le);
      if (!shield && !OldAnimations.fakeSwordBlock(le)) return;
      boolean rightMain = le.method_6068() == net.minecraft.class_1306.field_6183;
      var block = net.minecraft.class_572.class_573.field_3406;
      var empty = net.minecraft.class_572.class_573.field_3409;
      if (rightMain) s.field_55304 = block; else s.field_55306 = block;
      if (!shield) return;
      if (rightMain) {
         s.field_55307.method_65605();
         s.field_63602 = net.minecraft.class_1799.field_8037;
         s.field_55306 = empty;
      } else {
         s.field_55305.method_65605();
         s.field_63601 = net.minecraft.class_1799.field_8037;
         s.field_55304 = empty;
      }
   }
}
