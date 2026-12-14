package com.turtmod.mixin.client;

import com.turtmod.TurtModClient;
import com.turtmod.chat.ChatSearch;
import com.turtmod.config.TurtModConfig;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.class_303;
import net.minecraft.class_310;
import net.minecraft.class_338;
import net.minecraft.class_408;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Chat search: while the search bar has text, only matching chat lines are drawn. The visible-lines list is
 * filtered just for the draw call and restored right after. Verified 1.21.11: class_338.method_1805 = chat
 * render, field_2064 = visible lines, class_303$class_7590.comp_896 = line text (OrderedText).
 */
@Mixin(class_338.class)
public abstract class ChatSearchMixin {
   @Shadow @Final private List<class_303.class_7590> field_2064;
   @Unique private List<class_303.class_7590> turtmod$backup;   // made on first use: some chat mods build the chat box without running our field setup
   @Unique private boolean turtmod$filtered;

   /** Chat lines never change, so their plain text is built once (search runs every frame while typing). */
   @Unique
   private static final java.util.Map<class_303.class_7590, String> TURTMOD$LINE_TEXT = new java.util.WeakHashMap<>();

   @Unique
   private static String turtmod$text(class_303.class_7590 line) {
      return TURTMOD$LINE_TEXT.computeIfAbsent(line, ChatSearchMixin::turtmod$buildText);
   }

   @Unique
   private static String turtmod$buildText(class_303.class_7590 line) {
      StringBuilder sb = new StringBuilder();
      line.comp_896().accept((index, style, codePoint) -> {
         sb.appendCodePoint(codePoint);
         return true;
      });
      return sb.toString();
   }

   @Inject(method = "method_1805", at = @At("HEAD"))
   private void turtmod$filterForSearch(CallbackInfo ci) {
      TurtModConfig cfg = TurtModClient.getConfig();
      boolean on = cfg != null && cfg.misc.enabled && cfg.hud.chatTweaksEnabled && ChatSearch.active()
         && class_310.method_1551().field_1755 instanceof class_408;
      this.turtmod$filtered = on;
      if (on) {
         if (this.turtmod$backup == null) this.turtmod$backup = new ArrayList<>();
         this.turtmod$backup.clear();
         this.turtmod$backup.addAll(this.field_2064);
         this.field_2064.removeIf(line -> !ChatSearch.matches(turtmod$text(line)));
         ChatSearch.matchCount = this.field_2064.size();
         ChatSearch.lastResult = this.field_2064.isEmpty() ? 0 : 1;
      }
   }

   @Inject(method = "method_1805", at = @At("RETURN"))
   private void turtmod$restoreAfterSearch(CallbackInfo ci) {
      if (this.turtmod$filtered && this.turtmod$backup != null) {
         this.field_2064.clear();
         this.field_2064.addAll(this.turtmod$backup);
         this.turtmod$backup.clear();
         this.turtmod$filtered = false;
      }
   }
}
