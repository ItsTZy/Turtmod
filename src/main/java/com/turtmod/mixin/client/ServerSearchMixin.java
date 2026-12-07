package com.turtmod.mixin.client;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import net.minecraft.class_4267;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * Server list search (round 10): class_4267 = the multiplayer server list (1.21.11). method_20131 rebuilds the
 * entries (saved servers, LAN header, LAN servers) and hands them to method_25314 (replace entries); while a search
 * is typed only saved servers whose name or address match are kept.
 */
@Mixin(class_4267.class)
public abstract class ServerSearchMixin {
   @ModifyArg(method = "method_20131", at = @At(value = "INVOKE", target = "Lnet/minecraft/class_4267;method_25314(Ljava/util/Collection;)V"), require = 0)
   private Collection<?> turtmod$filter(Collection<?> entries) {
      String q = com.turtmod.utils.ServerSearch.query();
      if (q.isEmpty()) return entries;
      List<Object> out = new ArrayList<>();
      for (Object e : entries) {
         if (e instanceof class_4267.class_4270 s) {
            net.minecraft.class_642 info = s.method_20133();
            String hay = ((info.field_3752 == null ? "" : info.field_3752) + " " + (info.field_3761 == null ? "" : info.field_3761)).toLowerCase(java.util.Locale.ROOT);
            if (hay.contains(q)) out.add(e);
         }
      }
      return out;
   }
}
