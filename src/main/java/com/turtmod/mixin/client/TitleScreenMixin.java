package com.turtmod.mixin.client;

import com.turtmod.cosmetics.SkinPreviewButton;
import com.turtmod.ui.TurtLogoButton;
import net.minecraft.class_2561;
import net.minecraft.class_4185;
import net.minecraft.class_437;
import net.minecraft.class_442;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({class_442.class})
public class TitleScreenMixin extends class_437 {
   @Shadow
   @Final
   private boolean field_18222;

   protected TitleScreenMixin(class_2561 title) {
      super(title);
   }

   @Inject(
      method = {"method_25426"},
      at = {@At("TAIL")}
   )
   private void turtmod$addTurtModButton(CallbackInfo ci) {
      // Anchor to the buttons that are REALLY there (Mod Menu and other mods add/move rows), not vanilla's fixed rows.
      int cx = this.field_22789 / 2;
      int colY = this.field_22790 / 4 + 48 + 48;      // fallback: vanilla's Realms row
      int optY = this.field_22790 / 4 + 48 + 84;      // fallback: vanilla's Options row
      int lastFull = Integer.MIN_VALUE, optRow = Integer.MIN_VALUE;
      for (net.minecraft.class_364 el : this.method_25396()) {
         if (!(el instanceof net.minecraft.class_339 w)) continue;
         int wx = w.method_46426(), wy = w.method_46427(), ww = w.method_25368();
         if (ww >= 150 && Math.abs(wx + ww / 2 - cx) <= 2) lastFull = Math.max(lastFull, wy);          // full-width column
         if (ww <= 100 && ww > 24 && wx < cx && wx + ww > cx - 101) optRow = Math.max(optRow, wy);   // Options... (half width)
      }
      if (lastFull != Integer.MIN_VALUE) colY = lastFull;
      if (optRow != Integer.MIN_VALUE) optY = optRow;

      int[] logo = this.turtmod$free(cx + 104, colY, 20, 24);
      this.method_37063(new TurtLogoButton(logo[0], logo[1], 20, 20, (button) -> this.field_22787.method_1507(new com.turtmod.ui.menu.TurtMenuScreen(this))));
      com.turtmod.config.TurtModConfig hc = com.turtmod.TurtModClient.getConfig();
      if (hc != null && hc.misc.turtTitleScreen && com.turtmod.ui.shell.home.HomeScreen.classicSession) {   // back from "Classic menu"
         this.method_37063(net.minecraft.class_4185.method_46430(net.minecraft.class_2561.method_43470("TurtMod Home"), b -> {
            com.turtmod.ui.shell.home.HomeScreen.classicSession = false;
            this.field_22787.method_1507(new com.turtmod.ui.shell.home.HomeScreen());
         }).method_46434(this.field_22789 - 94, 4, 90, 20).method_46431());
      }
      int[] cam = this.turtmod$free(cx - 124, colY, 20, -24);
      this.method_37063(new com.turtmod.ui.TurtIconButton(cam[0], cam[1], 20, 20, com.turtmod.ui.TurtIcons.camera(),
         (button) -> this.field_22787.method_1507(new com.turtmod.ui.menu.GalleryScreen(this))));
      com.turtmod.config.TurtModConfig cfg = com.turtmod.TurtModClient.getConfig();
      if (cfg == null || cfg.hud.skinChangerMenuButton) {
         int skinW = 96;
         // left of whatever sits left of Options (vanilla: the language globe)
         int right = cx - 100;
         for (net.minecraft.class_364 el : this.method_25396()) {
            if (el instanceof net.minecraft.class_339 w && w.method_46427() == optY && w.method_46426() < right) right = w.method_46426();
         }
         int skinX = right - 4 - skinW;
         if (skinX < 4) skinW = Math.max(20, right - 8);
         skinX = Math.max(4, right - 4 - skinW);
         if (!this.turtmod$taken(skinX, optY, skinW, 20)) {
            this.method_37063(new SkinPreviewButton(skinX, optY, skinW, 20,
               (button) -> this.field_22787.method_1507(new com.turtmod.ui.menu.SkinsScreen(this))));
         }
      }
   }

   /** First free 20x20 slot starting at (x,y), stepping {@code step} px sideways (kept on screen). */
   private int[] turtmod$free(int x, int y, int size, int step) {
      for (int i = 0; i < 6; i++) {
         int tx = x + step * i;
         if (tx < 2 || tx + size > this.field_22789 - 2) break;
         if (!this.turtmod$taken(tx, y, size, size)) return new int[]{tx, y};
      }
      return new int[]{x, y};
   }

   private boolean turtmod$taken(int x, int y, int w, int h) {
      for (net.minecraft.class_364 el : this.method_25396()) {
         if (!(el instanceof net.minecraft.class_339 o)) continue;
         if (x < o.method_46426() + o.method_25368() && x + w > o.method_46426() && y < o.method_46427() + o.method_25364() && y + h > o.method_46427()) return true;
      }
      return false;
   }
}
