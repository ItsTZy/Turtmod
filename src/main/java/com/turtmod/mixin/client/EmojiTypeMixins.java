package com.turtmod.mixin.client;

import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import com.turtmod.chat.EmojiType;
import java.util.concurrent.CompletableFuture;
import net.minecraft.class_342;
import net.minecraft.class_4717;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Emoji Type: ":code:" -> symbol in every text box, plus ":partial" suggestions in the chat popup. */
public final class EmojiTypeMixins {
   private EmojiTypeMixins() {
   }

   @Mixin(class_342.class)
   public abstract static class Field {
      @Shadow private String field_2092;
      @Shadow private int field_2102;
      @Shadow private int field_2101;

      // onValueChange: runs after every edit (typing, paste, picking a suggestion). Convert before listeners see it.
      @ModifyVariable(method = "method_1874", at = @At("HEAD"), argsOnly = true, require = 0)
      private String turtmod$emoji(String value) {
         if (!EmojiType.enabled() || this.field_2092 == null || this.field_2092.indexOf(':') < 0) return value;
         String now = this.field_2092;
         String conv = EmojiType.convert(now);
         if (conv.equals(now)) return value;
         int cur = Math.min(this.field_2102, now.length());
         int newCur = EmojiType.convert(now.substring(0, cur)).length();
         int sel = Math.min(this.field_2101, now.length());
         int newSel = EmojiType.convert(now.substring(0, sel)).length();
         this.field_2092 = conv;
         this.field_2102 = Math.min(newCur, conv.length());
         this.field_2101 = Math.min(newSel, conv.length());
         return conv;
      }
   }

   @Mixin(class_4717.class)
   public abstract static class Popup {
      @Shadow @Final class_342 field_21599;
      @Shadow private CompletableFuture<Suggestions> field_21611;

      @Shadow
      public abstract void method_23920(boolean bl);

      // updateCommandInfo TAIL: in plain chat, ":par" lists matching symbols in the vanilla popup
      @Inject(method = "method_23934", at = @At("TAIL"), require = 0)
      private void turtmod$emojiSuggest(CallbackInfo ci) {
         if (!EmojiType.enabled()) return;
         String s = this.field_21599.method_1882();
         int cur = this.field_21599.method_1881();
         if (s.startsWith("/") || cur > s.length()) return;
         String before = s.substring(0, cur);
         int colon = before.lastIndexOf(':');
         if (colon < 0) return;
         String part = before.substring(colon + 1);
         // a bare ":" lists everything right away, but only at the start of a word (not "12:30" or "http:")
         if (part.isEmpty() ? (colon > 0 && !Character.isWhitespace(before.charAt(colon - 1))) : !part.matches("[A-Za-z0-9_+-]+")) return;
         java.util.List<String> hits = EmojiType.suggest(part, 40);
         if (hits.isEmpty()) return;
         SuggestionsBuilder b = new SuggestionsBuilder(before, colon);
         for (String h : hits) b.suggest(h);
         this.field_21611 = b.buildFuture();
         this.method_23920(false);
      }
   }

   /** Books (and every multi-line box): class_7530 = multiline text field, method_44420 = insert text. */
   @org.spongepowered.asm.mixin.Mixin(net.minecraft.class_7530.class)
   public abstract static class Multiline {
      @org.spongepowered.asm.mixin.Shadow private String field_39515;
      @org.spongepowered.asm.mixin.Shadow private int field_39516;
      @org.spongepowered.asm.mixin.Shadow private int field_39517;

      @org.spongepowered.asm.mixin.Shadow
      private void method_44440() {
         throw new AssertionError();
      }

      @org.spongepowered.asm.mixin.injection.Inject(method = "method_44420", at = @org.spongepowered.asm.mixin.injection.At("TAIL"), require = 0)
      private void turtmod$emoji(String typed, org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
         if (!com.turtmod.chat.EmojiType.enabled() || this.field_39515 == null || this.field_39515.indexOf(':') < 0) return;
         String conv = com.turtmod.chat.EmojiType.convert(this.field_39515);
         if (conv.equals(this.field_39515)) return;
         int cur = Math.min(this.field_39516, this.field_39515.length());
         int newCur = com.turtmod.chat.EmojiType.convert(this.field_39515.substring(0, cur)).length();
         this.field_39515 = conv;
         this.field_39516 = this.field_39517 = Math.min(newCur, conv.length());
         this.method_44440();
      }
   }

   /** Signs: class_7743 = sign edit screen; after each typed char convert the current line. */
   @org.spongepowered.asm.mixin.Mixin(net.minecraft.class_7743.class)
   public abstract static class Sign {
      @org.spongepowered.asm.mixin.Shadow @org.spongepowered.asm.mixin.Final private String[] field_40425;
      @org.spongepowered.asm.mixin.Shadow private int field_40428;
      @org.spongepowered.asm.mixin.Shadow private net.minecraft.class_3728 field_40429;

      @org.spongepowered.asm.mixin.Shadow
      private void method_49913(String s) {
         throw new AssertionError();
      }

      @org.spongepowered.asm.mixin.injection.Inject(method = "method_25400", at = @org.spongepowered.asm.mixin.injection.At("TAIL"), require = 0)
      private void turtmod$emoji(net.minecraft.class_11905 ch, org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<Boolean> cir) {
         if (!com.turtmod.chat.EmojiType.enabled() || this.field_40429 == null) return;
         String line = this.field_40425[this.field_40428];
         if (line == null || line.indexOf(':') < 0) return;
         String conv = com.turtmod.chat.EmojiType.convert(line);
         if (conv.equals(line)) return;
         SelectionAccess sel = (SelectionAccess) this.field_40429;
         int newCur = com.turtmod.chat.EmojiType.convert(line.substring(0, Math.min(sel.turtmod$getCursor(), line.length()))).length();
         this.method_49913(conv);
         sel.turtmod$setCursor(Math.min(newCur, conv.length()));
         sel.turtmod$setAnchor(Math.min(newCur, conv.length()));
      }
   }

   /** class_3728 (text selection manager): field_16453 = cursor, field_16452 = selection anchor. */
   @org.spongepowered.asm.mixin.Mixin(net.minecraft.class_3728.class)
   public interface SelectionAccess {
      @org.spongepowered.asm.mixin.gen.Accessor("field_16453") int turtmod$getCursor();
      @org.spongepowered.asm.mixin.gen.Accessor("field_16453") void turtmod$setCursor(int v);
      @org.spongepowered.asm.mixin.gen.Accessor("field_16452") void turtmod$setAnchor(int v);
   }
}
