package com.turtmod.kit;

import com.turtmod.ui.menu.Paint;
import com.turtmod.ui.menu.TurtMenuScreen;
import net.minecraft.class_11909;
import net.minecraft.class_1799;
import net.minecraft.class_2561;
import net.minecraft.class_310;
import net.minecraft.class_327;
import net.minecraft.class_332;
import net.minecraft.class_437;

/**
 * Read-only view of a saved kit (or the items you had at death) in the TurtMod menu style: armor + offhand,
 * inventory and hotbar laid out like the real inventory, with item tooltips. Does not touch your inventory.
 */
public class KitPreviewScreen extends class_437 {
   private static final int SLOT = 18;
   private final class_437 parent;
   private final String titleText;
   private final String data;
   private final String equipName;   // kit to equip, or null for read-only (e.g. death items)
   private class_1799[] kit;
   private String error;
   private class_1799 hovered;
   private float open;
   private long lastNs = System.nanoTime();
   private float bEquipX, bBackX, bY, bEquipW, bBackW;

   public KitPreviewScreen(class_437 parent, String title, String data, String equipName) {
      super(class_2561.method_43470(title));
      this.parent = parent;
      this.titleText = title;
      this.data = data;
      this.equipName = equipName;
   }

   /** Preview a saved kit (with an Equip button). */
   public static KitPreviewScreen ofKit(class_437 parent, String name) {
      return new KitPreviewScreen(parent, name, KitIO.load(name), name);
   }

   @Override
   protected void method_25426() {
      if (this.data == null || !KitSerializer.isValid(this.data)) {
         this.error = "This data is damaged or missing.";
      } else {
         this.kit = KitSerializer.deserializeIcons(this.data);
      }
   }

   @Override
   public void method_25394(class_332 ctx, int mx, int my, float delta) {
      com.turtmod.ui.shell.ShellTheme.refresh();   // kit theme colours
      long now = System.nanoTime();
      float dt = Math.min((now - this.lastNs) / 1e9f, 0.1f);
      this.lastNs = now;
      this.open = Paint.approach(this.open, 1f, dt, 14f);
      this.hovered = null;
      class_327 f = this.field_22793;
      float pw = 9 * SLOT + 28, ph = 5 * SLOT + 92;
      float px = (this.field_22789 - pw) / 2f, py = (this.field_22790 - ph) / 2f + (1f - this.open) * 6f;
      Paint.shadow(ctx, px, py, pw, ph, 10, 10, 0xFF000000);
      com.turtmod.ui.kit.PixelBox.round(ctx, px, py, pw, ph, 10, TurtMenuScreen.PANEL);
      Paint.uiText(ctx, f, Paint.uiFit(f, this.titleText, pw - 24, 1f), px + 12, py + 10, TurtMenuScreen.TEXT);
      Paint.rect(ctx, px, py + 26, pw, 1, TurtMenuScreen.LINE);
      float gx = px + 14, gy = py + 34;
      if (this.error != null) {
         Paint.uiText(ctx, f, this.error, gx, gy + 30, TurtMenuScreen.DANGER);
      } else {
         for (int i = 0; i < 4; i++) this.slot(ctx, f, 39 - i, gx + i * SLOT, gy, mx, my);
         this.slot(ctx, f, 40, gx + 5 * SLOT, gy, mx, my);
         Paint.uiTextScaled(ctx, f, "armor · offhand", gx + 6 * SLOT + 4, gy + 6, 0.75f, TurtMenuScreen.FAINT);
         float iy = gy + SLOT + 6;
         for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) this.slot(ctx, f, 9 + row * 9 + col, gx + col * SLOT, iy + row * SLOT, mx, my);
         }
         float hy = iy + 3 * SLOT + 4;
         for (int col = 0; col < 9; col++) this.slot(ctx, f, col, gx + col * SLOT, hy, mx, my);
      }
      this.bY = py + ph - 21;
      Paint.rect(ctx, px, this.bY - 5, pw, 1, TurtMenuScreen.LINE);
      float bx = px + pw - 10;
      this.bBackW = Paint.uiWidth(f, "Back") + 14;
      bx -= this.bBackW;
      this.bBackX = bx;
      this.button(ctx, f, mx, my, bx, "Back", TurtMenuScreen.SURFACE, TurtMenuScreen.TEXT);
      if (this.equipName != null && this.error == null) {
         this.bEquipW = Paint.uiWidth(f, "Equip") + 14;
         bx -= this.bEquipW + 4;
         this.bEquipX = bx;
         this.button(ctx, f, mx, my, bx, "Equip", TurtMenuScreen.ACCENT, TurtMenuScreen.ACCENT_INK);
      } else {
         this.bEquipW = 0;
      }
      if (this.hovered != null) ctx.method_51446(f, this.hovered, mx, my);
   }

   private void button(class_332 ctx, class_327 f, int mx, int my, float x, String label, int fill, int text) {
      float w = Paint.uiWidth(f, label) + 14;
      boolean hov = mx >= x && mx < x + w && my >= this.bY && my < this.bY + 15;
      com.turtmod.ui.kit.TurtButton.legacy(ctx, f, x, this.bY, w, 15, label, fill, mx, my, 1f);
   }

   private void slot(class_332 ctx, class_327 f, int index, float x, float y, int mx, int my) {
      com.turtmod.ui.kit.PixelBox.round(ctx, x + 0.5f, y + 0.5f, SLOT - 1, SLOT - 1, 3, TurtMenuScreen.SURFACE);
      if (this.kit != null && index < this.kit.length && this.kit[index] != null && !this.kit[index].method_7960()) {
         class_1799 st = this.kit[index];
         ctx.method_51427(st, Math.round(x + 1), Math.round(y + 1));
         ctx.method_51431(f, st, Math.round(x + 1), Math.round(y + 1));
         if (mx >= x && mx < x + SLOT && my >= y && my < y + SLOT) this.hovered = st;
      }
   }

   @Override
   public boolean method_25402(class_11909 click, boolean doubled) {
      double mx = click.comp_4798(), my = click.comp_4799();
      if (my >= this.bY && my < this.bY + 15) {
         if (mx >= this.bBackX && mx < this.bBackX + this.bBackW) {
            this.method_25419();
            return true;
         }
         if (this.bEquipW > 0 && mx >= this.bEquipX && mx < this.bEquipX + this.bEquipW) {
            String err = KitManager.loadKit(this.equipName);
            class_310 mc = class_310.method_1551();
            if (mc.field_1724 != null) {
               mc.field_1724.method_7353(com.turtmod.ui.TurtChat.message(class_2561.method_43470(err == null ? "Equipping kit: " + this.equipName : err)), false);
            }
            this.method_25419();
            return true;
         }
      }
      return super.method_25402(click, doubled);
   }

   @Override
   public void method_25419() {
      if (this.field_22787 != null) this.field_22787.method_1507(this.parent);
   }
}
