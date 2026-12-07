package com.turtmod.mixin.client;

import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import net.minecraft.class_4267;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Round 12: vanilla's multiplayer list (Classic mode) pings on ScheduledThreadPoolExecutor(5) with an unbounded queue,
 * so 5 hung pings (slow DNS / connect) block every later one. TurtMod's own fix (idea from Server Pinger Fixer, not its
 * code): a bounded 16-thread pool whose idle threads exit. Queued tasks are never dropped (vanilla marks a server
 * "pinging" before queueing, so dropping one would leave it stuck). Steps aside when Server Pinger Fixer is installed.
 * Verified 1.21.11: class_4267.field_19105 = static final ThreadPoolExecutor, used only via submit().
 */
@Mixin(class_4267.class)
public abstract class ServerListPingPoolMixin {
   @Shadow
   @Final
   @Mutable
   static ThreadPoolExecutor field_19105;

   private static boolean turtmod$active() {
      return !net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("serverpingerfixer");
   }

   @Inject(method = "<clinit>", at = @At("RETURN"), require = 0)
   private static void turtmod$pool(CallbackInfo ci) {
      if (!turtmod$active()) return;
      ThreadPoolExecutor old = field_19105;
      ThreadPoolExecutor pool = new ThreadPoolExecutor(16, 16, 20, TimeUnit.SECONDS, new LinkedBlockingQueue<>(), r -> {
         Thread t = new Thread(r, "TurtMod Server Pinger");
         t.setContextClassLoader(com.turtmod.TurtModClient.class.getClassLoader());   // knot loader: vanilla ServiceLoaders (address resolver) need it
         t.setDaemon(true);
         return t;
      });
      pool.allowCoreThreadTimeOut(true);
      field_19105 = pool;
      if (old != null) old.shutdown();
   }

}
