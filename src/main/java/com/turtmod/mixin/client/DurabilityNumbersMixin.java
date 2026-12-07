package com.turtmod.mixin.client;

import com.turtmod.TurtModClient;
import com.turtmod.config.TurtModConfig;
import net.minecraft.class_1799;
import net.minecraft.class_327;
import net.minecraft.class_332;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Slot tweaks "Durability Numbers": a small number (uses left, or %) on damaged items in every slot, hotbar and
 * inventory. class_332.method_51432 = draw the item overlay (count + durability bar), 1.21.11.
 */
@Mixin(class_332.class)
public abstract class DurabilityNumbersMixin {
   @Inject(method = "method_51432", at = @At("TAIL"), require = 0)
   private void turtmod$durability(class_327 font, class_1799 stack, int x, int y, @Nullable String count, CallbackInfo ci) {
      TurtModConfig c = TurtModClient.getConfig();
      if (c == null || !c.misc.enabled || c.hud.durabilityNumbers == 0 || stack == null || stack.method_7960() || !stack.method_7963() || !stack.method_7986()) return;
      int max = Math.max(1, stack.method_7936()), left = max - stack.method_7919();
      String t = c.hud.durabilityNumbers == 2 ? (left * 100 / max) + "%" : String.valueOf(left);
      float pct = left / (float) max;
      int color = pct > 0.5f ? 0xFF9BE58A : pct > 0.2f ? 0xFFFFD36B : 0xFFFF6B6B;
      class_332 ctx = (class_332) (Object) this;
      float k = 0.5f;
      ctx.method_51448().pushMatrix();
      ctx.method_51448().translate(x + 1, y + 1);
      ctx.method_51448().scale(k, k);
      ctx.method_51433(font, t, 0, 0, color, true);
      ctx.method_51448().popMatrix();
   }
}
