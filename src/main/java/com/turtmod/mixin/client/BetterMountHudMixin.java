package com.turtmod.mixin.client;

import com.turtmod.TurtModClient;
import com.turtmod.config.TurtModConfig;
import net.minecraft.class_1309;
import net.minecraft.class_1657;
import net.minecraft.class_310;
import net.minecraft.class_329;
import net.minecraft.class_332;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Better Mount HUD (own code, idea from Lortseam's Better Mount HUD / Shamanalle's Mount HUD): while riding, the food
 * bar stays, the mount's hearts move one row up above it, air bubbles go above the mount hearts, and the XP bar stays
 * until you actually charge a jump (or the option says otherwise).
 */
@Mixin(class_329.class)
public abstract class BetterMountHudMixin {
   @Shadow @Final private class_310 field_2035;

   @Shadow
   private int method_1744(class_1309 e) {
      throw new AssertionError();
   }

   @Shadow
   private class_1309 method_1734() {
      throw new AssertionError();
   }

   @Shadow
   private void method_65022(class_332 ctx, class_1657 p, int hearts, int y, int right) {
      throw new AssertionError();
   }

   private static boolean turtmod$on() {
      TurtModConfig c = TurtModClient.getConfig();
      return c != null && c.misc.enabled && c.visual.betterMountHud;
   }

   // status bars: pretend there are no mount hearts so vanilla keeps drawing the food bar
   @Redirect(method = "method_1760", at = @At(value = "INVOKE", target = "Lnet/minecraft/class_329;method_1744(Lnet/minecraft/class_1309;)I"), require = 0)
   private int turtmod$keepFood(class_329 self, class_1309 mount) {
      return turtmod$on() ? 0 : this.method_1744(mount);
   }

   // air bubbles: above the mount hearts (which now sit one row above food)
   @Redirect(method = "method_1760", at = @At(value = "INVOKE", target = "Lnet/minecraft/class_329;method_65022(Lnet/minecraft/class_332;Lnet/minecraft/class_1657;III)V"), require = 0)
   private void turtmod$air(class_329 self, class_332 ctx, class_1657 p, int hearts, int y, int right) {
      int mh = turtmod$on() ? this.method_1744(this.method_1734()) : 0;
      if (mh > 0) {
         int rows = (mh + 9) / 10;
         // mount hearts fill rows n-10 .. n-10-(rows-1)*10; bubbles go one row above the top one
         y -= rows * 10;
      }
      this.method_65022(ctx, p, hearts, y, right);
   }

   // mount hearts: one row higher, so they sit above the food bar instead of replacing it
   @ModifyVariable(method = "method_1741", at = @At("STORE"), ordinal = 2, require = 0)
   private int turtmod$mountHeartsUp(int k) {
      return turtmod$on() ? k - 10 : k;
   }

   // jump bar only while charging a jump (AUTO), never (ALWAYS_XP), or vanilla (ALWAYS_JUMP)
   @Inject(method = "method_70842", at = @At("RETURN"), cancellable = true, require = 0)
   private void turtmod$jumpBar(CallbackInfoReturnable<Object> cir) {
      // class_11220 is package-private: EMPTY(0), EXPERIENCE(1), LOCATOR(2), JUMPABLE_VEHICLE(3)
      Object bar = cir.getReturnValue();
      if (!turtmod$on() || !(bar instanceof Enum<?> e) || e.ordinal() != 3) return;
      TurtModConfig c = TurtModClient.getConfig();
      if (c.visual.mountJumpBar == TurtModConfig.MountJumpBar.ALWAYS_JUMP) return;
      if (this.field_2035.field_1761 == null || !this.field_2035.field_1761.method_2913()) return;   // no XP to show
      boolean charging = this.field_2035.field_1724 != null
         && (this.field_2035.field_1724.method_3151() > 0f || this.field_2035.field_1690.field_1903.method_1434());
      if (c.visual.mountJumpBar == TurtModConfig.MountJumpBar.ALWAYS_XP || !charging) {
         cir.setReturnValue(e.getDeclaringClass().getEnumConstants()[1]);
      }
   }
}
