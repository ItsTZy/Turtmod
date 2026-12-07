package com.turtmod.mixin.client;

import com.turtmod.TurtModClient;
import com.turtmod.config.TurtModConfig;
import net.minecraft.class_11909;
import net.minecraft.class_332;
import net.minecraft.class_34;
import net.minecraft.class_528;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * World cards + favourites (round 10c; ideas from Reimagined World Select and Cherished Worlds, own code).
 * class_528$class_4272 = one world row (1.21.11), field_19138 = its level summary (class_34: method_248 folder id,
 * method_252 name). Rounded card behind the row, a star to favourite it; favourites are listed first (WorldSortMixin).
 */
@Mixin(targets = "net.minecraft.class_528$class_4272")
public abstract class WorldCardMixin {
   @Shadow @Final private class_528 field_62205;
   @Shadow @Final class_34 field_19138;

   private com.turtmod.ui.EntryBounds turtmod$b() {
      return (com.turtmod.ui.EntryBounds) (Object) this;
   }

   private static boolean turtmod$on() {
      TurtModConfig c = TurtModClient.getConfig();
      return c != null && c.misc.enabled && c.misc.worldCards;
   }

   private boolean turtmod$fav() {
      TurtModConfig c = TurtModClient.getConfig();
      return c != null && c.misc.favoriteWorlds != null && this.field_19138 != null && c.misc.favoriteWorlds.contains(this.field_19138.method_248());
   }

   @Inject(method = "method_25343", at = @At("HEAD"), require = 0)
   private void turtmod$card(class_332 ctx, int mx, int my, boolean hovered, float delta, CallbackInfo ci) {
      if (!turtmod$on()) return;
      int x = this.turtmod$b().turtmod$x(), y = this.turtmod$b().turtmod$y(), w = this.turtmod$b().turtmod$w(), h = this.turtmod$b().turtmod$h();
      boolean fav = this.turtmod$fav();
      com.turtmod.ui.kit.PixelBox.round(ctx, x - 2, y - 2, w + 4, h + 4, 6, hovered ? 0x40FFFFFF : 0x26000000);
      if (fav) com.turtmod.ui.kit.PixelBox.round(ctx, x - 2, y + 4, 2, h - 8, 1, 0xFFF0C040);
      if (hovered || fav) {
         var f = net.minecraft.class_310.method_1551().field_1772;
         ctx.method_51433(f, fav ? "★" : "☆", x + w - 12, y + 1, fav ? 0xFFF0C040 : 0xFF9AA3AF, true);
      }
   }

   @Inject(method = "method_25402", at = @At("HEAD"), cancellable = true, require = 0)
   private void turtmod$star(class_11909 click, boolean doubled, CallbackInfoReturnable<Boolean> cir) {
      if (!turtmod$on() || click.method_74245() != 0 || this.field_19138 == null) return;
      int x = this.turtmod$b().turtmod$x(), y = this.turtmod$b().turtmod$y(), w = this.turtmod$b().turtmod$w();
      double mx = click.comp_4798(), my = click.comp_4799();
      if (mx < x + w - 14 || mx >= x + w || my < y || my >= y + 11) return;
      TurtModConfig c = TurtModClient.getConfig();
      if (c.misc.favoriteWorlds == null) c.misc.favoriteWorlds = new java.util.ArrayList<>();
      String id = this.field_19138.method_248();
      if (!c.misc.favoriteWorlds.remove(id)) c.misc.favoriteWorlds.add(id);
      com.turtmod.config.ConfigManager.save(c);
      com.turtmod.utils.WorldSort.refresh(this.field_62205);
      com.turtmod.ui.TurtSounds.click();
      cir.setReturnValue(true);
   }
}
