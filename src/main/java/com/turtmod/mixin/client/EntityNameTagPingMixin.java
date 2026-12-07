package com.turtmod.mixin.client;

import com.turtmod.TurtModClient;
import com.turtmod.config.TurtModConfig;
import com.turtmod.utils.PingColors;
import java.util.UUID;
import net.minecraft.class_1297;
import net.minecraft.class_2561;
import net.minecraft.class_310;
import net.minecraft.class_5250;
import net.minecraft.class_634;
import net.minecraft.class_640;
import net.minecraft.class_742;
import net.minecraft.class_897;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Appends the player's ping (ms) to their over-head nametag. class_897 = EntityRenderer,
 * method_62426 = getNameTag (returns @Nullable class_2561). Ported from repos/pingnametag-26.1.
 */
@Mixin({class_897.class})
public class EntityNameTagPingMixin {
   // per labelled entity per frame: return-value hook (no callback object); result cached per player until ping or name changes
   private static final java.util.Map<class_1297, Object[]> TURTMOD$CACHE = new java.util.WeakHashMap<>();

   @com.llamalad7.mixinextras.injector.ModifyReturnValue(method = {"method_62426"}, at = {@At("RETURN")}, require = 0)
   private class_2561 turtmod$appendPing(class_2561 original, class_1297 entity) {
      if (original == null || !(entity instanceof class_742 player)) return original;
      TurtModConfig config = TurtModClient.getConfig();
      if (config == null || !config.misc.enabled || !config.visual.pingOnNametag) return original;
      class_310 client = class_310.method_1551();
      if (client == null || client.method_1562() == null) return original;
      class_640 listEntry = client.method_1562().method_2871(player.method_5667());
      if (listEntry == null) return original;
      int latency = listEntry.method_2959();
      Object[] c = TURTMOD$CACHE.get(entity);
      if (c != null && (int) c[0] == latency && c[1] == original && c[3] == config.visual.pingNametagPosition) return (class_2561) c[2];
      int color = config.visual.pingNametagAutoColor ? PingColors.getColor(latency) : 0xFFFFFF;
      class_2561 pingText = class_2561.method_43470(com.turtmod.utils.PingColors.safeFormat(config.visual.pingNametagFormat, latency)).method_54663(color);
      class_5250 result = class_2561.method_43473();
      if (config.visual.pingNametagPosition == TurtModConfig.PingTextPosition.LEFT) {
         result.method_10852(pingText).method_10852(class_2561.method_43470(" ")).method_10852(original);
      } else {
         result.method_10852(original).method_10852(class_2561.method_43470(" ")).method_10852(pingText);
      }
      TURTMOD$CACHE.put(entity, new Object[]{latency, original, result, config.visual.pingNametagPosition});
      return result;
   }
}
