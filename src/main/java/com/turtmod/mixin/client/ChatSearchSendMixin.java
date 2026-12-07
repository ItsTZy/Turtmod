package com.turtmod.mixin.client;

import com.turtmod.TurtModClient;
import com.turtmod.chat.ChatSearch;
import com.turtmod.config.TurtModConfig;
import com.turtmod.ui.menu.Paint;
import com.turtmod.ui.menu.TurtMenuScreen;
import net.minecraft.class_11908;
import net.minecraft.class_11909;
import net.minecraft.class_2561;
import net.minecraft.class_310;
import net.minecraft.class_327;
import net.minecraft.class_332;
import net.minecraft.class_408;
import net.minecraft.class_437;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Chat search (Chat Patches style, made easy to find): a "Search" button always sits just above the right
 * end of the chat input. Clicking it (or Ctrl+F) opens a full-width search bar; the typed text turns green
 * when chat lines match and red when nothing does, with a live match count. Aa = match case, .* = regex
 * (also in a small menu when you right-click the button). Esc or the button closes it. Searches are never sent.
 * Verified 1.21.11 class_408: method_25394 render, method_25404 keyPressed, method_25402 mouseClicked,
 * method_25432 removed.
 */
@Mixin(class_408.class)
public abstract class ChatSearchSendMixin extends class_437 {
   @Unique private float turtmod$btnX, turtmod$btnY, turtmod$btnW;
   @Unique private float turtmod$barX, turtmod$barW, turtmod$caseX, turtmod$regexX;
   @Unique private float turtmod$menuX, turtmod$menuY;
   @Unique private float turtmod$openAnim;
   @Unique private long turtmod$lastNs;

   @Unique private static final float H = 15;   // row height of the button and the bar

   protected ChatSearchSendMixin(class_2561 title) {
      super(title);
   }

   @Unique
   private static boolean turtmod$enabled() {
      TurtModConfig cfg = TurtModClient.getConfig();
      return cfg != null && cfg.misc.enabled && cfg.hud.chatTweaksEnabled;
   }

   @Inject(method = "method_25394", at = @At("TAIL"))
   private void turtmod$drawSearch(class_332 ctx, int mx, int my, float delta, CallbackInfo ci) {
      if (!turtmod$enabled()) return;
      class_327 f = class_310.method_1551().field_1772;
      int w = this.field_22789, h = this.field_22790;
      long now = System.nanoTime();
      float dt = this.turtmod$lastNs == 0 ? 0 : Math.min((now - this.turtmod$lastNs) / 1e9f, 0.1f);
      this.turtmod$lastNs = now;
      this.turtmod$openAnim = Paint.approach(this.turtmod$openAnim, ChatSearch.open ? 1f : 0f, dt, 16f);

      // ---- the button: always visible, right side just above the chat input ----
      String label = ChatSearch.open ? "Close" : "Search";
      this.turtmod$btnW = f.method_1727(label) + 26;
      this.turtmod$btnX = w - 2 - this.turtmod$btnW;
      this.turtmod$btnY = h - 14 - 2 - H;
      float bx = this.turtmod$btnX, by = this.turtmod$btnY;
      boolean hov = mx >= bx && mx < bx + this.turtmod$btnW && my >= by && my < by + H;
      int fill = ChatSearch.open ? TurtMenuScreen.ACCENT : (hov ? 0xF02A313B : 0xE0151920);
      int ink = ChatSearch.open ? TurtMenuScreen.ACCENT_INK : TurtMenuScreen.ACCENT;
      if (!ChatSearch.open) com.turtmod.ui.kit.PixelBox.round(ctx, bx - 0.5f, by - 0.5f, this.turtmod$btnW + 1, H + 1, 5, Paint.alpha(TurtMenuScreen.ACCENT, hov ? 0.9f : 0.45f));
      com.turtmod.ui.kit.PixelBox.round(ctx, bx, by, this.turtmod$btnW, H, 4.5f, fill);
      turtmod$magnifier(ctx, bx + 8, by + 7f, ink);
      Paint.text(ctx, f, label, bx + 17, by + 4, ink);
      if (hov && !ChatSearch.open) {
         String tip = "Ctrl+F  ·  right-click for options";
         float tw = f.method_1727(tip) * 0.75f + 10;
         com.turtmod.ui.kit.PixelBox.round(ctx, w - 2 - tw, by - 13, tw, 11, 3, 0xE0151920);
         Paint.textScaled(ctx, f, tip, w - 2 - tw + 5, by - 10.5f, 0.75f, TurtMenuScreen.MUTED);
      }

      // ---- the bar ----
      if (this.turtmod$openAnim > 0.01f) {
         float k = this.turtmod$openAnim;
         float x = 2, y = by;
         float full = bx - 4 - x;
         float bw = full * (0.6f + 0.4f * k);
         this.turtmod$barX = x;
         this.turtmod$barW = bw;
         int state = ChatSearch.text.isEmpty() ? -1 : ChatSearch.lastResult;
         int edge = state == 0 ? TurtMenuScreen.DANGER : TurtMenuScreen.ACCENT;
         com.turtmod.ui.kit.PixelBox.round(ctx, x - 0.5f, y - 0.5f, bw + 1, H + 1, 5, Paint.alpha(edge, 0.85f * k));
         com.turtmod.ui.kit.PixelBox.round(ctx, x, y, bw, H, 4.5f, Paint.alpha(0xF0101318, k));
         turtmod$magnifier(ctx, x + 8, y + 7f, Paint.alpha(TurtMenuScreen.MUTED, k));

         // right side: count + Aa + .*
         this.turtmod$regexX = x + bw - 21;
         this.turtmod$caseX = this.turtmod$regexX - 21;
         turtmod$toggle(ctx, f, this.turtmod$caseX, y + 1.5f, "Aa", ChatSearch.matchCase, k);
         turtmod$toggle(ctx, f, this.turtmod$regexX, y + 1.5f, ".*", ChatSearch.regex, k);
         String count = state < 0 ? "" : (state == 0 ? "no matches" : ChatSearch.matchCount + (ChatSearch.matchCount == 1 ? " line" : " lines"));
         float cw = f.method_1727(count) * 0.75f;
         if (!count.isEmpty()) Paint.textScaled(ctx, f, count, this.turtmod$caseX - 6 - cw, y + 5f, 0.75f, Paint.alpha(state == 0 ? TurtMenuScreen.DANGER : TurtMenuScreen.MUTED, k));

         // the typed text: green = matches, red = nothing matches
         float textX = x + 17, textMax = this.turtmod$caseX - 10 - cw - textX;
         String shown;
         int color;
         if (ChatSearch.text.isEmpty()) {
            shown = "Search chat...";
            color = TurtMenuScreen.FAINT;
         } else {
            shown = ChatSearch.text + ((System.currentTimeMillis() / 500L) % 2L == 0L ? "_" : "");
            color = state == 0 ? 0xFFFF6B6B : 0xFF8CE05B;
         }
         Paint.text(ctx, f, Paint.fit(f, shown, Math.max(20, textMax), 1f), textX, y + 4, Paint.alpha(color, k));
      }

      // ---- right-click options menu ----
      if (ChatSearch.optionsOpen) {
         float mw = 112, mh = 40;
         this.turtmod$menuX = w - 2 - mw;
         this.turtmod$menuY = by - 4 - mh;
         float ox = this.turtmod$menuX, oy = this.turtmod$menuY;
         Paint.shadow(ctx, ox, oy, mw, mh, 6, 6, 0xFF000000);
         com.turtmod.ui.kit.PixelBox.round(ctx, ox, oy, mw, mh, 6, 0xF8121519);
         turtmod$check(ctx, f, mx, my, ox + 6, oy + 5, mw - 12, "Match case", ChatSearch.matchCase);
         turtmod$check(ctx, f, mx, my, ox + 6, oy + 21, mw - 12, "Regex", ChatSearch.regex);
      }
   }

   @Unique
   private static void turtmod$magnifier(class_332 ctx, float cx, float cy, int color) {
      com.turtmod.ui.kit.PixelBox.round(ctx, cx - 4, cy - 4, 6.5f, 6.5f, 3.25f, color);
      com.turtmod.ui.kit.PixelBox.round(ctx, cx - 2.8f, cy - 2.8f, 4.1f, 4.1f, 2.05f, 0xFF151920);
      Paint.line(ctx, cx + 1.6f, cy + 1.6f, cx + 4f, cy + 4f, 1.5f, color);
   }

   @Unique
   private static void turtmod$toggle(class_332 ctx, class_327 f, float x, float y, String label, boolean on, float k) {
      com.turtmod.ui.kit.PixelBox.round(ctx, x, y, 19, 12, 3, Paint.alpha(on ? TurtMenuScreen.ACCENT : 0xFF2A313B, k));
      Paint.text(ctx, f, label, x + 10 - f.method_1727(label) / 2f, y + 2, Paint.alpha(on ? TurtMenuScreen.ACCENT_INK : TurtMenuScreen.MUTED, k));
   }

   @Unique
   private static void turtmod$check(class_332 ctx, class_327 f, int mx, int my, float x, float y, float w, String label, boolean on) {
      boolean hov = mx >= x && mx < x + w && my >= y && my < y + 14;
      if (hov) com.turtmod.ui.kit.PixelBox.round(ctx, x - 2, y - 1, w + 4, 16, 4, 0x14FFFFFF);
      com.turtmod.ui.kit.PixelBox.round(ctx, x, y + 2, 10, 10, 3, on ? TurtMenuScreen.ACCENT : TurtMenuScreen.TRACK_OFF);
      if (on) {
         Paint.line(ctx, x + 2.2f, y + 7.2f, x + 4.3f, y + 9.3f, 1.4f, TurtMenuScreen.ACCENT_INK);
         Paint.line(ctx, x + 4.3f, y + 9.3f, x + 8f, y + 4.8f, 1.4f, TurtMenuScreen.ACCENT_INK);
      }
      Paint.text(ctx, f, label, x + 15, y + 3, TurtMenuScreen.TEXT);
   }

   @Unique
   private static boolean turtmod$in(double mx, double my, float x, float y, float w, float h) {
      return mx >= x && mx < x + w && my >= y && my < y + h;
   }

   @Inject(method = "method_25402", at = @At("HEAD"), cancellable = true)
   private void turtmod$clickSearch(class_11909 click, boolean doubled, CallbackInfoReturnable<Boolean> cir) {
      if (!turtmod$enabled()) return;
      double mx = click.comp_4798(), my = click.comp_4799();
      int button = click.method_74245();
      // options menu
      if (ChatSearch.optionsOpen) {
         float ox = this.turtmod$menuX + 6, oy = this.turtmod$menuY;
         if (turtmod$in(mx, my, ox - 2, oy + 4, 104, 16)) {
            ChatSearch.matchCase = !ChatSearch.matchCase;
         } else if (turtmod$in(mx, my, ox - 2, oy + 20, 104, 16)) {
            ChatSearch.regex = !ChatSearch.regex;
         } else {
            ChatSearch.optionsOpen = false;
         }
         cir.setReturnValue(true);
         return;
      }
      // the button: left = open/close, right = options
      if (turtmod$in(mx, my, this.turtmod$btnX, this.turtmod$btnY, this.turtmod$btnW, H)) {
         if (button == 1) {
            ChatSearch.optionsOpen = true;
         } else if (ChatSearch.open) {
            ChatSearch.close();
         } else {
            ChatSearch.open = true;
         }
         cir.setReturnValue(true);
         return;
      }
      // Aa / .* inside the bar
      if (ChatSearch.open && my >= this.turtmod$btnY && my < this.turtmod$btnY + H) {
         if (turtmod$in(mx, my, this.turtmod$caseX, this.turtmod$btnY, 19, H)) {
            ChatSearch.matchCase = !ChatSearch.matchCase;
            cir.setReturnValue(true);
         } else if (turtmod$in(mx, my, this.turtmod$regexX, this.turtmod$btnY, 19, H)) {
            ChatSearch.regex = !ChatSearch.regex;
            cir.setReturnValue(true);
         } else if (turtmod$in(mx, my, this.turtmod$barX, this.turtmod$btnY, this.turtmod$barW, H)) {
            cir.setReturnValue(true);   // clicking the bar itself just keeps focus on the search
         }
      }
   }

   @Inject(method = "method_25404", at = @At("HEAD"), cancellable = true)
   private void turtmod$keys(class_11908 input, CallbackInfoReturnable<Boolean> cir) {
      if (!turtmod$enabled()) return;
      int key = input.comp_4795();
      boolean ctrl = (input.comp_4797() & 2) != 0;   // GLFW_MOD_CONTROL
      if (ctrl && key == 70) {   // Ctrl+F
         if (ChatSearch.open) ChatSearch.close(); else ChatSearch.open = true;
         cir.setReturnValue(true);
         return;
      }
      if (!ChatSearch.open) return;
      if (key == 256) { ChatSearch.close(); cir.setReturnValue(true); return; }                 // Esc: close the search only
      if (key == 259) {                                                                          // Backspace
         if (!ChatSearch.text.isEmpty()) ChatSearch.text = ChatSearch.text.substring(0, ChatSearch.text.length() - 1);
         cir.setReturnValue(true);
         return;
      }
      if (key == 257 || key == 335) { cir.setReturnValue(true); }                              // Enter: never send
   }

   @Inject(method = "method_25432", at = @At("HEAD"))
   private void turtmod$closeSearch(CallbackInfo ci) {
      ChatSearch.close();
   }
}
