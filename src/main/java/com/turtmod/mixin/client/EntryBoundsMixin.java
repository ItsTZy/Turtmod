package com.turtmod.mixin.client;

import com.turtmod.ui.EntryBounds;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

/** class_350$class_351 = list entry (1.21.11): method_73380 x, method_73382 y, method_73387 width, method_73384 height. */
@Mixin(targets = "net.minecraft.class_350$class_351")
public abstract class EntryBoundsMixin implements EntryBounds {
   @Shadow public abstract int method_73380();
   @Shadow public abstract int method_73382();
   @Shadow public abstract int method_73387();
   @Shadow public abstract int method_73384();

   @Override
   public int turtmod$x() {
      return this.method_73380();
   }

   @Override
   public int turtmod$y() {
      return this.method_73382();
   }

   @Override
   public int turtmod$w() {
      return this.method_73387();
   }

   @Override
   public int turtmod$h() {
      return this.method_73384();
   }
}
