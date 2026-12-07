package com.turtmod.mixin.client;

import com.turtmod.TurtModClient;
import com.turtmod.config.TurtModConfig;
import net.minecraft.class_332;
import net.minecraft.class_359;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Titles "Subtitles": size and position of vanilla's subtitles (bottom right). The whole subtitle box is scaled
 * around its corner and moved by the offset. class_359.method_1957 = draw subtitles (1.21.11; was wrongly on class_365, the spectator hotbar).
 */
@Mixin(class_359.class)
public abstract class SubtitlesMixin {
   @Unique private boolean turtmod$pushed;

   @Inject(method = "method_1957", at = @At("HEAD"), require = 0)
   private void turtmod$before(class_332 ctx, CallbackInfo ci) {
      TurtModConfig c = TurtModClient.getConfig();
      this.turtmod$pushed = false;
      if (c == null || !c.misc.enabled || (c.visual.subtitleScalePercent == 100 && c.visual.subtitleOffsetX == 0 && c.visual.subtitleOffsetY == 0)) return;
      float k = Math.max(0.5f, Math.min(2f, c.visual.subtitleScalePercent / 100f));
      int sw = ctx.method_51421(), sh = ctx.method_51443();
      ctx.method_51448().pushMatrix();
      ctx.method_51448().translate(sw + c.visual.subtitleOffsetX, sh + c.visual.subtitleOffsetY);
      ctx.method_51448().scale(k, k);
      ctx.method_51448().translate(-sw, -sh);
      this.turtmod$pushed = true;
   }

   /** Subtitle text colour: keeps vanilla's fade (it fades by brightness) and tints it with your colour. */
   @org.spongepowered.asm.mixin.injection.ModifyArg(method = "method_1957", at = @At(value = "INVOKE", target = "Lnet/minecraft/class_332;method_27535(Lnet/minecraft/class_327;Lnet/minecraft/class_2561;III)V"), index = 4, require = 0)
   private int turtmod$color(int argb) {
      TurtModConfig c = TurtModClient.getConfig();
      if (c == null || !c.misc.enabled || !c.visual.subtitleColorOn) return argb;
      float k = (argb & 0xFF) / 255f;
      int col = c.visual.subtitleColor;
      int r = (int) (((col >> 16) & 0xFF) * k), g = (int) (((col >> 8) & 0xFF) * k), b = (int) ((col & 0xFF) * k);
      return (argb & 0xFF000000) | r << 16 | g << 8 | b;
   }

   @Inject(method = "method_1957", at = @At("RETURN"), require = 0)
   private void turtmod$after(class_332 ctx, CallbackInfo ci) {
      if (this.turtmod$pushed) {
         ctx.method_51448().popMatrix();
         this.turtmod$pushed = false;
      }
   }
}
