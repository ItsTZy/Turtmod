package com.turtmod.ui.menu;

import com.turtmod.ui.shell.ShellCommands;
import com.turtmod.ui.shell.ShellPalette;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.class_11905;
import net.minecraft.class_11908;
import net.minecraft.class_11909;
import net.minecraft.class_2561;
import net.minecraft.class_332;
import net.minecraft.class_437;

/**
 * Quick search (the \ key): the same Ctrl+K palette as every TurtMod screen, over the game. Modules and settings,
 * module on / off, servers, profiles and actions; recent commands first. Right Shift still opens the full menu.
 */
public class QuickSearchScreen extends class_437 {
   private ShellPalette palette;

   public QuickSearchScreen() {
      super(class_2561.method_43470("Quick Search"));
   }

   @Override
   protected void method_25426() {
      if (this.palette == null) {
         List<ShellPalette.Source> src = new ArrayList<>();
         ShellCommands.addAll(src, null, true);
         this.palette = new ShellPalette(src);
      }
   }

   private void closeIfDone() {
      if (this.palette.closed() && this.field_22787 != null && this.field_22787.field_1755 == this) this.field_22787.method_1507(null);
   }

   @Override
   public void method_25394(class_332 ctx, int mx, int my, float delta) {
      com.turtmod.ui.shell.ShellTheme.refresh();
      this.palette.render(ctx, this.field_22793, this.field_22789, this.field_22790, mx, my);
      com.turtmod.ui.shell.ShellToasts.render(ctx, this.field_22793, this.field_22789 / 2f, this.field_22790 - 20);
      this.closeIfDone();
   }

   @Override
   public boolean method_25400(class_11905 input) {
      int cp = input.comp_4793();
      if (cp == '\\') return true;   // the key that opened us
      if (cp >= 32) this.palette.chr((char) cp);
      return true;
   }

   @Override
   public boolean method_25404(class_11908 input) {
      this.palette.key(input.comp_4795());
      this.closeIfDone();
      return true;
   }

   @Override
   public boolean method_25402(class_11909 click, boolean doubled) {
      this.palette.click(click.comp_4798(), click.comp_4799());
      this.closeIfDone();
      return true;
   }

   @Override
   public boolean method_25421() {   // don't pause singleplayer
      return false;
   }

   @Override
   public void method_25420(class_332 ctx, int mouseX, int mouseY, float delta) {
      // the palette dims the game itself
   }
}
