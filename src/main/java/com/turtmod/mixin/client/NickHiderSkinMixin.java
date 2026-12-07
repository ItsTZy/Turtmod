package com.turtmod.mixin.client;

import com.mojang.authlib.GameProfile;
import com.turtmod.config.TurtModConfig;
import com.turtmod.visual.NickHider;
import net.minecraft.class_1068;
import net.minecraft.class_310;
import net.minecraft.class_640;
import net.minecraft.class_8685;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Nick Hider "Use Default Skin": your own tab entry returns the default skin (no cape). class_640.method_52810 = getSkin (1.21.11). */
@Mixin(class_640.class)
public abstract class NickHiderSkinMixin {
   @Shadow
   public abstract GameProfile method_2966();

   @com.llamalad7.mixinextras.injector.ModifyReturnValue(method = "method_52810", at = @At("RETURN"))
   private class_8685 turtmod$defaultSkin(class_8685 original) {
      if (!com.turtmod.utils.Hot.nickHider) return original;
      TurtModConfig c = NickHider.active();
      if (c == null || !c.misc.nickHiderSkin) return original;
      class_310 mc = class_310.method_1551();
      GameProfile p = method_2966();
      if (mc.method_1548() == null || p == null || !p.id().equals(mc.method_1548().method_44717())) return original;
      return class_1068.method_52854(p);
   }
}
