package com.turtmod.mixin.client;

import com.turtmod.TurtModClient;
import com.turtmod.config.TurtModConfig;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.class_124;
import net.minecraft.class_2561;
import net.minecraft.class_303;
import net.minecraft.class_338;
import net.minecraft.class_5250;
import net.minecraft.class_7469;
import net.minecraft.class_7591;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Chat Tweaks: timestamps + stacking duplicate messages ("Hello x3"), done in ONE hook so the two
 * features can't fight (no double timestamps, timestamps don't stop duplicates from stacking).
 *
 * <p>Verified 1.21.11: class_338 = ChatHud, method_44811(Text, MessageSignatureData, MessageIndicator) = addMessage,
 * field_2061 = messages (class_303 lines, newest first), field_2064 = visible wrapped lines,
 * class_303.comp_893() = content, class_303$class_7590.comp_898() = endOfEntry.
 */
@Mixin(class_338.class)
public abstract class ChatLinesMixin {
   @Unique private static final Pattern SPACES = Pattern.compile("\\s+");
   @Unique private static final Pattern STACK_SUFFIX = Pattern.compile(" x(\\d+)$");
   @Unique private static final Pattern TIME_PREFIX = Pattern.compile("^\\[\\d{1,2}[:.]\\d{2}(?:[:.]\\d{2})?(?:\\s?[AaPp][Mm])?\\] ");
   @Unique private static boolean turtmod$reentry = false;
   @Unique private static String turtmod$fmtPattern;
   @Unique private static DateTimeFormatter turtmod$fmt;

   @Shadow @Final private List<class_303> field_2061;
   @Shadow @Final private List<class_303.class_7590> field_2064;

   @Shadow
   public abstract void method_44811(class_2561 message, @Nullable class_7469 signature, @Nullable class_7591 indicator);

   @Inject(method = "method_44811", at = @At("HEAD"), cancellable = true)
   private void turtmod$chatLines(class_2561 message, @Nullable class_7469 signature, @Nullable class_7591 indicator, CallbackInfo ci) {
      if (turtmod$reentry || message == null || com.turtmod.hud.ChatHistoryStore.RESTORING) {
         return;
      }
      TurtModConfig config = TurtModClient.getConfig();
      if (config == null || !config.misc.enabled || !config.hud.chatTweaksEnabled || (!config.hud.compactChat && !config.hud.chatTimestamps)) {
         return;
      }

      class_2561 shown = message;
      if (config.hud.chatTimestamps) {
         class_5250 withTime = class_2561.method_43473();
         withTime.method_10852(class_2561.method_43470("[" + LocalTime.now().format(turtmod$formatter(config.hud.chatTimestampFormat)) + "] ").method_10862(net.minecraft.class_2583.field_24360.method_36139(config.hud.chatTimestampColor & 0xFFFFFF)));
         withTime.method_10852(message);
         shown = withTime;
      }

      if (config.hud.compactChat && !this.field_2061.isEmpty()) {
         String key = turtmod$comparable(message.getString(), false);   // new message: no timestamp of ours yet
         int look = config.hud.compactChatDistance <= 0 ? this.field_2061.size() : Math.min(config.hud.compactChatDistance, this.field_2061.size());
         for (int i = 0; i < look; i++) {
            class_2561 previous = this.field_2061.get(i).comp_893();
            String prevRaw = previous.getString();
            if (!key.isEmpty() && key.equals(turtmod$comparable(prevRaw, config.hud.chatTimestamps))
                  && (!config.hud.compactChatCheckStyle || turtmod$sameStyle(message, previous))) {
               int total = turtmod$count(prevRaw) + 1;
               this.turtmod$removeVisible(i);
               this.field_2061.remove(i);
               class_2561 merged = shown.method_27661().method_10852(class_2561.method_43470(" x" + total).method_27692(class_124.field_1080));
               this.turtmod$add(merged, signature, indicator);
               ci.cancel();
               return;
            }
         }
      }

      if (shown != message) {
         this.turtmod$add(shown, signature, indicator);
         ci.cancel();
      }
   }

   @Unique
   private void turtmod$add(class_2561 text, @Nullable class_7469 signature, @Nullable class_7591 indicator) {
      turtmod$reentry = true;
      try {
         this.method_44811(text, signature, indicator);
      } finally {
         turtmod$reentry = false;
      }
   }

   @Unique
   private static DateTimeFormatter turtmod$formatter(String pattern) {
      if (pattern == null || pattern.isBlank()) {
         pattern = "HH:mm";
      }
      if (!pattern.equals(turtmod$fmtPattern)) {
         turtmod$fmtPattern = pattern;
         try {
            turtmod$fmt = DateTimeFormatter.ofPattern(pattern);
         } catch (IllegalArgumentException e) {
            turtmod$fmt = DateTimeFormatter.ofPattern("HH:mm");
         }
      }
      return turtmod$fmt;
   }

   /** Whole message (sender included) without our timestamp prefix / stack suffix, whitespace-normalized. */
   @Unique
   private static String turtmod$comparable(String raw, boolean stripTime) {
      if (raw == null) {
         return "";
      }
      String s = stripTime ? TIME_PREFIX.matcher(raw).replaceFirst("") : raw;
      Matcher m = STACK_SUFFIX.matcher(s);
      if (m.find()) {
         s = s.substring(0, m.start());
      }
      return SPACES.matcher(s.trim()).replaceAll(" ");
   }

   @Unique
   private static int turtmod$count(String raw) {
      Matcher m = STACK_SUFFIX.matcher(raw);
      if (m.find()) {
         try {
            return Integer.parseInt(m.group(1));
         } catch (NumberFormatException ignored) {
         }
      }
      return 1;
   }

   @Unique
   private static boolean turtmod$sameStyle(class_2561 a, class_2561 b) {
      return a.method_10866().equals(b.method_10866());
   }

   /** Removes the wrapped visible lines that belong to message index {@code messageIndex}. */
   @Unique
   private void turtmod$removeVisible(int messageIndex) {
      int entry = -1;
      int start = -1;
      for (int i = 0; i < this.field_2064.size(); i++) {
         if (this.field_2064.get(i).comp_898()) {
            entry++;
            if (entry == messageIndex) {
               start = i;
               break;
            }
         }
      }
      if (start < 0) {
         return;
      }
      // visible list is newest-first; an entry's lines run from its endOfEntry line until the next endOfEntry
      this.field_2064.remove(start);
      while (start < this.field_2064.size() && !this.field_2064.get(start).comp_898()) {
         this.field_2064.remove(start);
      }
   }
}
