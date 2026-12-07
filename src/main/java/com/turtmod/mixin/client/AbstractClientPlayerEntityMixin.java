package com.turtmod.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.turtmod.cosmetics.CosmeticManager;
import net.minecraft.class_12079;
import net.minecraft.class_2960;
import net.minecraft.class_742;
import net.minecraft.class_7920;
import net.minecraft.class_8685;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Skin preview (menus): class_742.method_52814 = getSkin (1.21.11; was method_52810, which no longer exists), asked per player per frame -> return-value hook, skin cached per texture. */
@Mixin({class_742.class})
public abstract class AbstractClientPlayerEntityMixin {
   private static class_2960 turtmod$lastId;
   private static class_8685 turtmod$lastSkin;
   private static class_2960 turtmod$localId;
   private static class_8685 turtmod$localSkin, turtmod$localBase;
   private static boolean turtmod$localSlim;

   @ModifyReturnValue(method = {"method_52814"}, at = {@At("RETURN")}, require = 0)
   private class_8685 turtmod$overrideSkinTexture(class_8685 original) {
      if (!CosmeticManager.isUiPreviewMode()) {
         // Wardrobe "Only me": your own player wears the chosen file (cape/elytra stay your real ones)
         com.turtmod.config.TurtModConfig c = com.turtmod.TurtModClient.getConfig();
         if (c == null || c.hud.localSkinFile == null || (Object) this != net.minecraft.class_310.method_1551().field_1724) return original;
         class_2960 tex = com.turtmod.cosmetics.skin.SkinLoader.getTexture(java.nio.file.Paths.get(c.hud.localSkinFile));
         if (tex == null) return original;
         if (tex != turtmod$localId || turtmod$localSkin == null || turtmod$localSlim != c.hud.localSkinSlim || turtmod$localBase != original) {
            turtmod$localId = tex;
            turtmod$localSlim = c.hud.localSkinSlim;
            turtmod$localBase = original;
            turtmod$localSkin = new class_8685(new class_12079.class_10726(tex, tex), original.comp_1627(), original.comp_1628(),
               c.hud.localSkinSlim ? class_7920.field_41122 : class_7920.field_41123, original.comp_1630());
         }
         return turtmod$localSkin;
      }
      class_2960 skinId = CosmeticManager.getPreviewSkinTexture();
      if (skinId == null) return original;
      if (skinId != turtmod$lastId || turtmod$lastSkin == null) {
         turtmod$lastId = skinId;
         turtmod$lastSkin = new class_8685(new class_12079.class_10726(skinId, skinId), (class_12079.class_12081) null, (class_12079.class_12081) null, class_7920.field_41123, true);
      }
      return turtmod$lastSkin;
   }
}
