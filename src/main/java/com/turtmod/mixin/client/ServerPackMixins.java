package com.turtmod.mixin.client;

import com.turtmod.TurtModClient;
import com.turtmod.config.TurtModConfig;
import net.minecraft.class_1066;
import net.minecraft.class_2720;
import net.minecraft.class_2856;
import net.minecraft.class_3288;
import net.minecraft.class_5352;
import net.minecraft.class_8673;
import net.minecraft.class_9044;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Round 12 server resource pack tools (ideas from ResourcePackCached, Server Pack Unlocker, Skip Server Resource
 * Packs - own code). All verified against 1.21.11: class_1066 = server pack loader, class_8673 = common network
 * handler (pack packets), class_3288 = pack profile, class_5352.field_25350 = "server" pack source.
 */
public final class ServerPackMixins {
   private ServerPackMixins() {
   }

   /** Keep server packs after leaving: vanilla removes them on disconnect (= a full reload now AND on rejoin). */
   @Mixin(class_1066.class)
   public abstract static class Keep {
      @Redirect(method = "method_55541", at = @At(value = "INVOKE", target = "Lnet/minecraft/class_9044;method_55552()V"), require = 0)
      private void turtmod$keepOnLeave(class_9044 manager) {
         TurtModConfig c = com.turtmod.utils.ServerPacks.cfg();
         if (c != null && c.misc.serverPacksKeep && com.turtmod.utils.ServerPacks.keepOnLeave()) return;   // stays loaded: no reload
         manager.method_55552();
      }
   }

   /** Skip Server Resource Packs (opt-in): tell the server the pack was accepted and loaded, without downloading it. */
   @Mixin(class_8673.class)
   public abstract static class Skip {
      @Shadow
      protected net.minecraft.class_2535 field_45589;

      @Inject(method = "method_52784", at = @At(value = "INVOKE", target = "Lnet/minecraft/class_8673;method_52773(Ljava/lang/String;)Ljava/net/URL;"), cancellable = true, require = 0)
      private void turtmod$skip(class_2720 packet, CallbackInfo ci) {
         TurtModConfig c = com.turtmod.utils.ServerPacks.cfg();
         if (c == null || !c.misc.serverPacksSkip) return;
         java.util.UUID id = packet.comp_2158();
         this.field_45589.method_10743(new class_2856(id, class_2856.class_2857.field_13016));   // accepted
         this.field_45589.method_10743(new class_2856(id, class_2856.class_2857.field_47704));   // downloaded
         this.field_45589.method_10743(new class_2856(id, class_2856.class_2857.field_13017));   // successfully loaded
         com.turtmod.ui.shell.ShellToasts.push("Skipped the server's resource pack", 0);
         ci.cancel();
      }
   }

   /** Pack Unlocker: server packs are no longer locked to the top in the pack screen - move or turn them off. */
   @Mixin(class_3288.class)
   public abstract static class Unlock {
      @Inject(method = {"method_14464", "method_14465"}, at = @At("HEAD"), cancellable = true, require = 0)
      private void turtmod$unlock(CallbackInfoReturnable<Boolean> cir) {
         TurtModConfig c = com.turtmod.utils.ServerPacks.cfg();
         if (c != null && c.misc.serverPacksUnlock && ((class_3288) (Object) this).method_29483() == class_5352.field_25350) cir.setReturnValue(false);
      }
   }
}
