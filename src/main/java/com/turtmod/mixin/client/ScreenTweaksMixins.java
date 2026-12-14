package com.turtmod.mixin.client;

import com.turtmod.config.TurtModConfig;
import com.turtmod.visual.ScreenTweaks;
import net.minecraft.class_10260;
import net.minecraft.class_11909;
import net.minecraft.class_1703;
import net.minecraft.class_1713;
import net.minecraft.class_1735;
import net.minecraft.class_2561;
import net.minecraft.class_310;
import net.minecraft.class_312;
import net.minecraft.class_332;
import net.minecraft.class_364;
import net.minecraft.class_3675;
import net.minecraft.class_408;
import net.minecraft.class_4185;
import net.minecraft.class_433;
import net.minecraft.class_437;
import net.minecraft.class_465;
import net.minecraft.class_507;
import net.minecraft.class_634;
import net.minecraft.class_746;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Screen Tweaks hooks (1.21.11, every target checked in the decompiled source). */
public final class ScreenTweaksMixins {
   private ScreenTweaksMixins() {
   }

   /** class_465 = container screen: slot clicks (method_2383), mouse clicks (method_25402), slot draw (method_2385), labels (method_2388), close (method_25432). */
   @Mixin(class_465.class)
   public abstract static class Handled {
      @Shadow protected class_1735 field_2787;
      @Shadow protected int field_2776;
      @Shadow protected int field_2800;
      @Shadow @Final protected class_1703 field_2797;

      @Shadow protected abstract boolean method_2381(double x, double y, int left, int top);

      @Inject(method = "method_2383", at = @At("HEAD"), cancellable = true, require = 0)
      private void turtmod$lockedClick(class_1735 slot, int slotId, int button, class_1713 action, CallbackInfo ci) {
         if (slot == null) return;
         boolean blocked = false;
         if (ScreenTweaks.isLocked(ScreenTweaks.invIndex(slot))) {
            // locked: no pickup, shift-click, swap, throw, drag-over or double-click collect on this slot
            blocked = action != class_1713.field_7796;   // only middle-click "clone" (creative) is harmless
         }
         if (!blocked && action == class_1713.field_7793 && !field_2797.method_34255().method_7960()) {
            // double-click collect would pull matching items OUT of locked slots: don't allow it while one holds that item
            for (class_1735 s : field_2797.field_7761) {
               if (ScreenTweaks.isLocked(ScreenTweaks.invIndex(s)) && !s.method_7677().method_7960()
                     && s.method_7677().method_7909() == field_2797.method_34255().method_7909()) {
                  blocked = true;
                  break;
               }
            }
         }
         if (!blocked && action == class_1713.field_7791 && button >= 0 && button < 9) blocked = ScreenTweaks.isLocked(button);   // number-key swap INTO a locked hotbar slot
         if (!blocked && action == class_1713.field_7791 && button == 40) blocked = ScreenTweaks.isLocked(40);                   // F swap with a locked offhand
         if (blocked) ci.cancel();
      }

      @Inject(method = "method_25402", at = @At("HEAD"), cancellable = true, require = 0)
      private void turtmod$click(class_11909 click, boolean doubled, CallbackInfoReturnable<Boolean> cir) {
         class_310 mc = class_310.method_1551();
         TurtModConfig lockCfg = com.turtmod.visual.SlotLock.active();
         if (lockCfg != null && lockCfg.hud.slotLockAltClick && click.method_74245() == 0 && field_2787 != null && ScreenTweaks.invIndex(field_2787) >= 0
               && (class_3675.method_15987(mc.method_22683(), 342) || class_3675.method_15987(mc.method_22683(), 346))) {   // Alt + click
            com.turtmod.visual.SlotLock.toggleLock(ScreenTweaks.invIndex(field_2787));
            cir.setReturnValue(true);
            return;
         }
         TurtModConfig c = ScreenTweaks.active();
         if (c == null) return;
         if (c.visual.screenClickOut && click.method_74245() == 0 && field_2787 == null && field_2797.method_34255().method_7960()
               && method_2381(click.comp_4798(), click.comp_4799(), field_2776, field_2800)
               && ((class_437) (Object) this).method_19355(click.comp_4798(), click.comp_4799()).isEmpty()) {
            ((class_437) (Object) this).method_25419();
            cir.setReturnValue(true);
         }
      }

      @Inject(method = "method_2385", at = @At("TAIL"), require = 0)
      private void turtmod$lockIcon(class_332 ctx, class_1735 slot, int mx, int my, CallbackInfo ci) {
         if (ScreenTweaks.isLocked(ScreenTweaks.invIndex(slot))) com.turtmod.visual.SlotLock.drawLock(ctx, slot.field_7873, slot.field_7872);
      }

      @ModifyArg(method = "method_2388", at = @At(value = "INVOKE", ordinal = 0,
         target = "Lnet/minecraft/class_332;method_51439(Lnet/minecraft/class_327;Lnet/minecraft/class_2561;IIIZ)V"), index = 4, require = 0)
      private int turtmod$titleColor(int color) {
         TurtModConfig c = ScreenTweaks.active();
         return c != null && c.visual.screenTitleColorOn ? 0xFF000000 | (c.visual.screenTitleColor & 0xFFFFFF) : color;
      }

      @ModifyArg(method = "method_2388", at = @At(value = "INVOKE", ordinal = 1,
         target = "Lnet/minecraft/class_332;method_51439(Lnet/minecraft/class_327;Lnet/minecraft/class_2561;IIIZ)V"), index = 4, require = 0)
      private int turtmod$invLabelColor(int color) {
         TurtModConfig c = ScreenTweaks.active();
         return c != null && c.visual.screenTitleColorOn ? 0xFF000000 | (c.visual.screenTitleColor & 0xFFFFFF) : color;
      }

      @Inject(method = "method_25432", at = @At("HEAD"), require = 0)
      private void turtmod$closed(CallbackInfo ci) {
         ScreenTweaks.onContainerClosed(class_310.method_1551());
      }
   }

   /** Container dim: class_437.method_52752 draws the dark gradient behind in-game screens. */
   @Mixin(class_437.class)
   public abstract static class Dim {
      @Inject(method = "method_52752", at = @At("HEAD"), cancellable = true, require = 0)
      private void turtmod$dim(class_332 ctx, CallbackInfo ci) {
         TurtModConfig c = ScreenTweaks.active();
         if (c == null || c.visual.screenDimPercent >= 100 || !(c.visual.screenDimAllMenus || (Object) this instanceof class_465)) return;
         float k = Math.max(0, c.visual.screenDimPercent) / 100f;
         int a1 = Math.round(0xC0 * k), a2 = Math.round(0xD0 * k);
         if (a1 > 0 || a2 > 0) ctx.method_25296(0, 0, ctx.method_51421(), ctx.method_51443(), (a1 << 24) | 0x101010, (a2 << 24) | 0x101010);
         ci.cancel();
      }
   }

   /** class_10260 = screens with a recipe book: its button is added in method_64512. Hidden = not added + book closed. */
   @Mixin(class_10260.class)
   public abstract static class RecipeBook {
      @Shadow @Final private class_507<?> field_54474;

      @Redirect(method = "method_64512", at = @At(value = "INVOKE",
         target = "Lnet/minecraft/class_10260;method_37063(Lnet/minecraft/class_364;)Lnet/minecraft/class_364;"), require = 0)
      private class_364 turtmod$recipeButton(class_10260<?> self, class_364 button) {
         if (!ScreenTweaks.on(v -> v.screenHideRecipeBook)) return ((ScreenAccessor) self).turtmod$addDrawableChild(button);
         if (field_54474.method_2605()) {
            field_54474.method_2591();
            HandledScreenAccessor h = (HandledScreenAccessor) self;
            h.turtmod$setLeft(field_54474.method_2595(((class_437) self).field_22789, h.turtmod$bgWidth()));
         }
         return button;
      }
   }

   /** Confirm Disconnect: the pause screen's leave button (field_40792) asks once ("Click again to leave"). */
   @Mixin(class_433.class)
   public abstract static class Pause {
      @Shadow private class_4185 field_40792;

      @Inject(method = "method_20543", at = @At("TAIL"), require = 0)
      private void turtmod$confirmLeave(CallbackInfo ci) {
         class_4185 orig = this.field_40792;
         if (orig == null || !ScreenTweaks.on(v -> v.screenConfirmDisconnect)) return;
         class_2561 label = orig.method_25369();
         boolean[] armed = {false};
         class_4185 ours = class_4185.method_46430(label, b -> {
            if (!armed[0]) {
               armed[0] = true;
               b.method_25355(class_2561.method_43470("Click again to leave").method_27692(net.minecraft.class_124.field_1061));
            } else {
               orig.method_25306(null);   // vanilla ignores the input argument
            }
         }).method_46434(orig.method_46426(), orig.method_46427(), orig.method_25368(), orig.method_25364()).method_46431();
         orig.field_22764 = false;
         orig.field_22763 = false;
         ((ScreenAccessor) this).turtmod$addDrawableChild(ours);
      }
   }

   /** Keep Chat Open: class_634.method_11102 (server "close screen") must not close your chat. */
   @Mixin(class_634.class)
   public abstract static class KeepChat {
      @Redirect(method = "method_11102", at = @At(value = "INVOKE", target = "Lnet/minecraft/class_746;method_3137()V"), require = 0)
      private void turtmod$keepChat(class_746 player) {
         if (class_310.method_1551().field_1755 instanceof class_408 && ScreenTweaks.on(v -> v.screenKeepChat)) {
            player.method_7346();   // still close the server-side container state, just not your chat screen
            return;
         }
         player.method_3137();
      }
   }

   /** Keep Cursor: class_312.method_1610 recentres the mouse when a screen opens; skip it right after a container closed. */
   @Mixin(class_312.class)
   public abstract static class KeepCursor {
      @Shadow private boolean field_1783;
      @Shadow private double field_1795;
      @Shadow private double field_1794;

      @Inject(method = "method_1610", at = @At("HEAD"), cancellable = true, require = 0)
      private void turtmod$keepCursor(CallbackInfo ci) {
         if (!this.field_1783 || !ScreenTweaks.keepCursorNow()) return;
         this.field_1783 = false;
         this.field_1795 = ScreenTweaks.lastMouseX;
         this.field_1794 = ScreenTweaks.lastMouseY;
         class_310 mc = class_310.method_1551();
         class_3675.method_15984(mc.method_22683(), 212993, this.field_1795, this.field_1794);
         ci.cancel();
      }
   }

   /** Numbers For Enchant Levels: class_1887.method_8179 builds "Sharpness" + "enchantment.level.N". */
   @Mixin(net.minecraft.class_1887.class)
   public abstract static class EnchantNumbers {
      @Redirect(method = "method_8179", at = @At(value = "INVOKE", target = "Lnet/minecraft/class_2561;method_43471(Ljava/lang/String;)Lnet/minecraft/class_5250;"), require = 0)
      private static net.minecraft.class_5250 turtmod$level(String key) {
         if (key.startsWith("enchantment.level.") && ScreenTweaks.on(v -> v.screenEnchantNumbers)) {
            return class_2561.method_43470(key.substring("enchantment.level.".length()));
         }
         return class_2561.method_43471(key);
      }
   }

   /** Slot Lock in game: Q on a locked hotbar slot does nothing (class_746.method_7290 = drop selected item). */
   @Mixin(class_746.class)
   public abstract static class NoDrop {
      @Inject(method = "method_7290", at = @At("HEAD"), cancellable = true, require = 0)
      private void turtmod$noDrop(boolean all, CallbackInfoReturnable<Boolean> cir) {
         class_746 p = (class_746) (Object) this;
         if (ScreenTweaks.isLocked(p.method_31548().method_67532())) cir.setReturnValue(false);
      }
   }
}
