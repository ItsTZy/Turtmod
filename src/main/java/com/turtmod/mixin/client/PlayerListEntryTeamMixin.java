package com.turtmod.mixin.client;

import net.minecraft.class_268;
import net.minecraft.class_310;
import net.minecraft.class_640;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** class_640.method_2955 (team) reads the world's scoreboard: no team when there is no world (tab preview in the main menu). */
@Mixin(class_640.class)
public abstract class PlayerListEntryTeamMixin {
   @Inject(method = "method_2955", at = @At("HEAD"), cancellable = true, require = 0)
   private void turtmod$noWorldNoTeam(CallbackInfoReturnable<class_268> cir) {
      if (class_310.method_1551().field_1687 == null) cir.setReturnValue(null);
   }
}
