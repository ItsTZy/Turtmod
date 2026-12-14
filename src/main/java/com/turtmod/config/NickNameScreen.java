package com.turtmod.config;

import com.turtmod.TurtModClient;
import com.turtmod.ui.menu.Paint;
import com.turtmod.ui.menu.TurtMenuScreen;
import net.minecraft.class_11905;
import net.minecraft.class_11908;
import net.minecraft.class_2561;
import net.minecraft.class_327;
import net.minecraft.class_332;
import net.minecraft.class_437;

/** Small card to type the Nick Hider nickname. Enter saves, Esc cancels. */
public class NickNameScreen extends class_437 {
   private final class_437 parent;
   private String text;
   private float open;
   private long lastNs = System.nanoTime();

   private final boolean server;

   public NickNameScreen(class_437 parent) {
      this(parent, false);
   }

   /** server = edit the "server nickname" (a /nick the server gave you) instead of the nickname. */
   public NickNameScreen(class_437 parent, boolean server) {
      super(class_2561.method_43470("Nickname"));
      this.parent = parent;
      this.server = server;
      String cur = server ? TurtModClient.getConfig().misc.nickHiderServerNick : TurtModClient.getConfig().misc.nickHiderName;
      this.text = cur == null ? "" : cur;
   }

   @Override
   public void method_25394(class_332 ctx, int mx, int my, float delta) {
      com.turtmod.ui.shell.ShellTheme.refresh();   // kit theme colours
      long now = System.nanoTime();
      float dt = Math.min((now - this.lastNs) / 1e9f, 0.1f);
      this.lastNs = now;
      this.open = Paint.approach(this.open, 1f, dt, 14f);
      class_327 f = this.field_22793;
      ctx.method_25294(0, 0, this.field_22789, this.field_22790, Paint.alpha(0x99000000, this.open));
      float w = Math.min(this.field_22789 - 24, 240), h = 80;
      float x = (this.field_22789 - w) / 2f, y = (this.field_22790 - h) / 2f + (1f - this.open) * 6f;
      Paint.shadow(ctx, x, y, w, h, 10, 10, 0xFF000000);
      com.turtmod.ui.kit.PixelBox.round(ctx, x, y, w, h, 10, TurtMenuScreen.PANEL);
      Paint.uiText(ctx, f, this.server ? "Server Nickname" : "Nickname", x + 12, y + 11, TurtMenuScreen.TEXT);
      Paint.uiTextScaled(ctx, f, this.server ? "a /nick the server shows for you: hidden too" : "shown instead of your name, only on your screen",
         x + 12, y + 23, 0.75f, TurtMenuScreen.FAINT);
      com.turtmod.ui.kit.PixelBox.round(ctx, x + 10, y + 36, w - 20, 17, 5, Paint.mix(TurtMenuScreen.SURFACE, TurtMenuScreen.ACCENT, 0.18f));
      String shown = this.text + ((System.currentTimeMillis() / 500L) % 2L == 0L ? "_" : "");
      Paint.uiText(ctx, f, Paint.uiFit(f, shown, w - 34, 1f), x + 17, y + 41, TurtMenuScreen.TEXT);
      Paint.uiTextScaled(ctx, f, "Enter  save   ·   Esc  cancel", x + 12, y + h - 14, 0.75f, TurtMenuScreen.FAINT);
   }

   @Override
   public boolean method_25400(class_11905 input) {
      char ch = (char) input.comp_4793();
      if (ch >= ' ' && ch != 127 && ch != '§' && this.text.length() < 16) this.text += ch;
      return true;
   }

   @Override
   public boolean method_25404(class_11908 input) {
      int key = input.comp_4795();
      if (key == 259 && !this.text.isEmpty()) {
         this.text = this.text.substring(0, this.text.length() - 1);
      } else if (key == 257 || key == 335) {
         if (this.server) TurtModClient.getConfig().misc.nickHiderServerNick = this.text.trim();
         else TurtModClient.getConfig().misc.nickHiderName = this.text.trim();
         ConfigManager.save(TurtModClient.getConfig());
         this.method_25419();
      } else if (key == 256) {
         this.method_25419();
      }
      return true;
   }

   @Override
   public void method_25419() {
      if (this.field_22787 != null) this.field_22787.method_1507(this.parent);
   }
}
