package com.turtmod.mixin.client;

import com.turtmod.TurtModClient;
import com.turtmod.config.TurtModConfig;
import com.turtmod.ui.menu.TurtPackScreen;
import net.minecraft.class_310;
import net.minecraft.class_437;
import net.minecraft.class_5375;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * TurtMod Pack Screen: when the game opens vanilla's Resource Packs screen (exactly class_5375, not a subclass or a
 * pack-manager mod's screen), show TurtMod's screen instead. Vanilla's screen stays alive underneath and does the real
 * work (apply, order, compatibility), so nothing about how packs load changes. Steps aside when packed_packs is installed.
 */
@Mixin(class_310.class)
public abstract class PackScreenSwapMixin {
   @ModifyVariable(method = "method_1507", at = @At("HEAD"), argsOnly = true, require = 0)
   private class_437 turtmod$swapPackScreen(class_437 screen) {
      if (screen == null || screen.getClass() != class_5375.class || TurtPackScreen.bypass) return screen;
      TurtModConfig c = TurtModClient.getConfig();
      if (c == null || !c.misc.enabled || !c.misc.turtPackScreen) return screen;
      if (net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("packed_packs")) return screen;
      return new TurtPackScreen((class_5375) screen);
   }

   /** TurtMod Settings: catch the page a Settings sidebar button opens (to show it inside the panel). */
   @org.spongepowered.asm.mixin.injection.Inject(method = "method_1507", at = @At("HEAD"), cancellable = true, require = 0)
   private void turtmod$captureOptionsPage(class_437 screen, org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
      if (com.turtmod.ui.menu.TurtOptionsScreen.capturing) {
         com.turtmod.ui.menu.TurtOptionsScreen.captured = screen;
         ci.cancel();
      }
   }

   /** TurtMod Settings instead of vanilla's Options (exact class); a page we showed inside it comes back to it. */
   @ModifyVariable(method = "method_1507", at = @At("HEAD"), argsOnly = true, require = 0)
   private class_437 turtmod$swapOptions(class_437 screen) {
      if (screen == null || com.turtmod.ui.menu.TurtOptionsScreen.capturing) return screen;
      class_437 back = com.turtmod.ui.menu.TurtOptionsScreen.redirect(screen);
      if (back != screen) return back;
      if (screen.getClass() != net.minecraft.class_429.class || com.turtmod.ui.menu.TurtOptionsScreen.bypass) return screen;
      TurtModConfig c = TurtModClient.getConfig();
      if (c == null || !c.misc.enabled || !c.misc.turtOptionsScreen) return screen;
      return new com.turtmod.ui.menu.TurtOptionsScreen((net.minecraft.class_429) screen);
   }

   /** TurtMod pause screen instead of vanilla's (exact class; F3+Esc with no menu stays vanilla). */
   @ModifyVariable(method = "method_1507", at = @At("HEAD"), argsOnly = true, require = 0)
   private class_437 turtmod$swapPause(class_437 screen) {
      if (screen == null || screen.getClass() != net.minecraft.class_433.class || com.turtmod.ui.menu.TurtPauseScreen.bypass) return screen;
      if (com.turtmod.ui.menu.TurtOptionsScreen.capturing) return screen;
      TurtModConfig c = TurtModClient.getConfig();
      if (c == null || !c.misc.enabled || !c.misc.turtPauseScreen) return screen;
      return new com.turtmod.ui.menu.TurtPauseScreen((net.minecraft.class_433) screen);
   }

   /** TurtMod server browser instead of vanilla's multiplayer screen ("Vanilla list" lets vanilla's through once). */
   @ModifyVariable(method = "method_1507", at = @At("HEAD"), argsOnly = true, require = 0)
   private class_437 turtmod$swapServers(class_437 screen) {
      if (screen == null || screen.getClass() != net.minecraft.class_500.class) return screen;
      if (com.turtmod.ui.menu.TurtServersScreen.bypass) {
         com.turtmod.ui.menu.TurtServersScreen.bypass = false;
         return screen;
      }
      TurtModConfig c = TurtModClient.getConfig();
      if (c == null || !c.misc.enabled || !c.misc.turtServerScreen || com.turtmod.ui.menu.TurtServersScreen.failed) return screen;
      return new com.turtmod.ui.menu.TurtServersScreen(((com.turtmod.mixin.client.MultiplayerScreenAccessor) screen).turtmod$parent());
   }

   /** TurtMod Worlds instead of vanilla's world list (exact class; "Classic list" lets vanilla's through once). */
   @ModifyVariable(method = "method_1507", at = @At("HEAD"), argsOnly = true, require = 0)
   private class_437 turtmod$swapWorlds(class_437 screen) {
      if (screen == null || screen.getClass() != net.minecraft.class_526.class) return screen;
      if (com.turtmod.ui.shell.worlds.WorldsScreen.bypass) {
         com.turtmod.ui.shell.worlds.WorldsScreen.bypass = false;
         return screen;
      }
      TurtModConfig c = TurtModClient.getConfig();
      if (c == null || !c.misc.enabled || !c.misc.shellWorlds || com.turtmod.ui.shell.worlds.WorldsScreen.failed) return screen;
      return new com.turtmod.ui.shell.worlds.WorldsScreen(((com.turtmod.mixin.client.SelectWorldScreenAccessor) screen).turtmod$parent());
   }

   /**
    * TurtMod Home instead of vanilla's title screen (exact class only, so other mods' menus are left alone).
    * Vanilla's comes through when Home is off (General › Menus), after "Classic menu" (this session) or if Home broke.
    */
   @ModifyVariable(method = "method_1507", at = @At("HEAD"), argsOnly = true, require = 0)
   private class_437 turtmod$swapTitle(class_437 screen) {
      if (screen == null || screen.getClass() != net.minecraft.class_442.class) return screen;
      TurtModConfig c = TurtModClient.getConfig();
      if (c == null || !c.misc.enabled || !c.misc.turtTitleScreen) return screen;
      if (com.turtmod.ui.shell.home.HomeScreen.failed || com.turtmod.ui.shell.home.HomeScreen.classicSession) return screen;
      return new com.turtmod.ui.shell.home.HomeScreen();
   }
}
