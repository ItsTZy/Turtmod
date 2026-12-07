package com.turtmod.mixin.client;

import com.turtmod.TurtModClient;
import com.turtmod.config.TurtModConfig;
import net.minecraft.class_11909;
import net.minecraft.class_332;
import net.minecraft.class_500;
import net.minecraft.class_642;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Server cards + favourites (round 10b; card/favourite ideas from ServerGrid and Not Enough Servers, own code).
 * class_4267$class_4270 = one saved-server row (1.21.11): method_25343 renders it (x = method_73380, y = method_73382,
 * w = method_73387, h = method_73384), method_25402 = click. A rounded card is drawn behind vanilla's row; the star
 * toggles a favourite and moves that server to the TOP of your real saved list (class_641 swaps + save), so vanilla's
 * own move/delete keep working on the same order.
 */
@Mixin(targets = "net.minecraft.class_4267$class_4270")
public abstract class ServerCardMixin {
   @Shadow @Final private class_500 field_19118;
   @Shadow @Final private class_642 field_19120;

   private com.turtmod.ui.EntryBounds turtmod$b() {
      return (com.turtmod.ui.EntryBounds) (Object) this;
   }

   private static boolean turtmod$on() {
      TurtModConfig c = TurtModClient.getConfig();
      return c != null && c.misc.enabled && c.misc.serverCards;
   }

   private boolean turtmod$fav() {
      TurtModConfig c = TurtModClient.getConfig();
      return c != null && c.misc.favoriteServers != null && this.field_19120 != null && c.misc.favoriteServers.contains(this.field_19120.field_3761);
   }

   @Inject(method = "method_25343", at = @At("HEAD"), require = 0)
   private void turtmod$card(class_332 ctx, int mx, int my, boolean hovered, float delta, CallbackInfo ci) {
      if (!turtmod$on()) return;
      int x = this.turtmod$b().turtmod$x(), y = this.turtmod$b().turtmod$y(), w = this.turtmod$b().turtmod$w(), h = this.turtmod$b().turtmod$h();
      boolean fav = this.turtmod$fav();
      int fill = hovered ? 0x40FFFFFF : 0x26000000;
      com.turtmod.ui.kit.PixelBox.round(ctx, x - 2, y - 2, w + 4, h + 4, 6, fill);
      if (fav) com.turtmod.ui.kit.PixelBox.round(ctx, x - 2, y + 4, 2, h - 8, 1, 0xFFF0C040);
      if (hovered || fav) {
         var f = net.minecraft.class_310.method_1551().field_1772;
         ctx.method_51433(f, fav ? "\u2605" : "\u2606", x + w - 26, y + 1, fav ? 0xFFF0C040 : 0xFF9AA3AF, true);
      }
   }

   @Inject(method = "method_25402", at = @At("HEAD"), cancellable = true, require = 0)
   private void turtmod$star(class_11909 click, boolean doubled, CallbackInfoReturnable<Boolean> cir) {
      if (!turtmod$on() || click.method_74245() != 0 || this.field_19120 == null) return;
      int x = this.turtmod$b().turtmod$x(), y = this.turtmod$b().turtmod$y(), w = this.turtmod$b().turtmod$w();
      double mx = click.comp_4798(), my = click.comp_4799();
      if (mx < x + w - 28 || mx >= x + w - 16 || my < y || my >= y + 11) return;
      TurtModConfig c = TurtModClient.getConfig();
      if (c.misc.favoriteServers == null) c.misc.favoriteServers = new java.util.ArrayList<>();
      String addr = this.field_19120.field_3761;
      if (c.misc.favoriteServers.remove(addr)) {
         com.turtmod.config.ConfigManager.save(c);
      } else {
         c.misc.favoriteServers.add(addr);
         com.turtmod.config.ConfigManager.save(c);
         net.minecraft.class_641 list = this.field_19118.method_2529();
         int idx = -1;
         for (int i = 0; i < list.method_2984(); i++) if (list.method_2982(i) == this.field_19120) idx = i;
         // favourites sit at the top: move it above every non-favourite
         int dest = 0;
         while (dest < idx && c.misc.favoriteServers.contains(list.method_2982(dest).field_3761)) dest++;
         for (int k = idx; k > dest; k--) list.method_2985(k, k - 1);
         list.method_2987();
         ((MultiplayerScreenAccessor) this.field_19118).turtmod$list().method_20125(list);
      }
      com.turtmod.ui.TurtSounds.click();
      cir.setReturnValue(true);
   }
}
