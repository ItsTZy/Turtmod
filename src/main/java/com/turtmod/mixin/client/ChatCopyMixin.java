package com.turtmod.mixin.client;

import com.turtmod.TurtModClient;
import com.turtmod.config.TurtModConfig;
import java.util.List;
import net.minecraft.class_11909;
import net.minecraft.class_303;
import net.minecraft.class_310;
import net.minecraft.class_408;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Chat Tweaks "Ctrl+Click To Copy": with chat open, Ctrl + left click a message copies the whole message (all its
 * wrapped lines) as plain text. The clicked row is worked out with chat's own layout (class_338.method_1805:
 * bottom = (screen height - 40) / scale, row height = font height * (line spacing + 1), plus the scroll), 1.21.11.
 */
@Mixin(class_408.class)
public abstract class ChatCopyMixin {
   @Inject(method = "method_25402", at = @At("HEAD"), cancellable = true, require = 0)
   private void turtmod$copy(class_11909 click, boolean doubled, CallbackInfoReturnable<Boolean> cir) {
      if (click.method_74245() == 0 && com.turtmod.chat.ChatTabs.click(click.comp_4798(), click.comp_4799())) {   // tab chips
         cir.setReturnValue(true);
         return;
      }
      if (click.method_74245() == 0 && com.turtmod.chat.ChatHover.click(click.comp_4798(), click.comp_4799())) {   // hover chips
         cir.setReturnValue(true);
         return;
      }
      TurtModConfig c = TurtModClient.getConfig();
      if (c == null || !c.misc.enabled || !c.hud.chatTweaksEnabled || !c.hud.chatCopy || click.method_74245() != 0) return;
      if ((com.turtmod.config.TurtKeys.heldMods() & com.turtmod.config.TurtKeys.CTRL) == 0) return;
      class_310 mc = class_310.method_1551();
      var chat = mc.field_1705.method_1743();
      ChatHudAccessor acc = (ChatHudAccessor) chat;
      List<class_303.class_7590> lines = acc.turtmod$visible();
      if (lines.isEmpty()) return;
      double scale = (Double) mc.field_1690.method_42554().method_41753();
      double spacing = (Double) mc.field_1690.method_42546().method_41753();
      int rowH = (int) (mc.field_1772.field_2000 * (spacing + 1.0));
      int bottom = (int) Math.floor((mc.method_22683().method_4502() - 40) / scale);
      double cy = click.comp_4799() / scale, cx = click.comp_4798() / scale;
      if (rowH <= 0 || cx < 0 || cx > net.minecraft.class_338.method_1806((Double) mc.field_1690.method_42556().method_41753()) + 12) return;
      int row = (int) Math.floor((bottom - cy) / rowH);
      int idx = row + acc.turtmod$scroll();
      if (row < 0 || idx < 0 || idx >= lines.size() || row >= chat.method_1813()) return;
      // a message = its "end of entry" line (newest-first list) and the older lines above it, up to the next end
      int start = idx;
      while (start > 0 && !lines.get(start).comp_898()) start--;
      int end = start + 1;
      while (end < lines.size() && !lines.get(end).comp_898()) end++;
      StringBuilder sb = new StringBuilder();
      for (int i = end - 1; i >= start; i--) {
         lines.get(i).comp_896().accept((index, style, cp) -> { sb.appendCodePoint(cp); return true; });
      }
      String text = sb.toString().trim();
      if (text.isEmpty()) return;
      mc.field_1774.method_1455(text);
      com.turtmod.hud.ModuleToastFeature.notifyKey("Copied message", true);
      cir.setReturnValue(true);
   }
}
