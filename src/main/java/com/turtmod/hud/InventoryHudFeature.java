package com.turtmod.hud;

import com.turtmod.config.TurtModConfig;
import net.minecraft.class_1799;
import net.minecraft.class_310;
import net.minecraft.class_332;

public final class InventoryHudFeature {
   private static final int PANEL_PADDING = 4;
   private static final int TITLE_HEIGHT = 0;
   private static final int SLOT_SIZE = 18;
   private static final int SLOT_GAP = 2;

   private InventoryHudFeature() {
   }

   private static class_1799[] samples;

   /** A few items for the menu preview when there is no player (built on first use). */
   private static class_1799 sample(int i) {
      if (samples == null) {
         samples = new class_1799[27];
         java.util.Arrays.fill(samples, class_1799.field_8037);
         samples[0] = new class_1799(net.minecraft.class_1802.field_8634, 16);
         samples[1] = new class_1799(net.minecraft.class_1802.field_8463, 12);
         samples[2] = new class_1799(net.minecraft.class_1802.field_8176, 48);
         samples[10] = new class_1799(net.minecraft.class_1802.field_8288);
         samples[11] = new class_1799(net.minecraft.class_1802.field_8288);
      }
      return samples[i];
   }

   public static void render(class_332 context, class_310 client, TurtModConfig config) {
      if (config.misc.enabled && config.hud.inventoryHudEnabled && (client.field_1724 != null || HudPanelsFeature.previewing)) {
         if (config.hud.inventoryHudHideEmpty && client.field_1724 != null && !HudPanelsFeature.editing(client)) {
            boolean any = false;
            for (int i = 9; i < 36 && !any; i++) any = !client.field_1724.method_31548().method_5438(i).method_7960();
            if (!any) return;   // nothing in the inventory: nothing to show
         }
         int x = HudEditorFeature.placeX(client, config.hud.inventoryHudX, getScaledWidth(config));
         int y = HudEditorFeature.placeY(client, config.hud.inventoryHudY, getScaledHeight(config));
         float scale = CustomThemeRenderer.getHudScale(config, config.hud.inventoryHudScalePercent);
         PanelSize size = getBaseSize();
         context.method_51448().pushMatrix();
         context.method_51448().translate((float)x, (float)y);
         context.method_51448().scale(scale, scale);
         context.method_51448().translate((float)(-x), (float)(-y));
         if (config.hud.inventoryHudBackground) {
            CustomThemeRenderer.renderThemedBox(context, x, y, size.width, size.height, config);
         }

         int startX = x + 4;
         int startY = y + 4 + (config.hud.inventoryHudBackground ? 0 : 0);

         class_1799[] stacks = STACKS;
         for (int i = 0; i < 27; ++i) stacks[i] = client.field_1724 != null ? client.field_1724.method_31548().method_5438(i + 9) : sample(i);
         GuiBatch.begin();   // all 27 slot backgrounds as one piece, before any item (items must stay on top)
         try {
            for (int i = 0; i < 27; ++i) {
               CustomThemeRenderer.renderSlotCell(context, startX + i % 9 * 20, startY + i / 9 * 20, 18, 18, config, !stacks[i].method_7960());
            }
         } finally {
            GuiBatch.end(context);
         }
         for (int i = 0; i < 27; ++i) {
            class_1799 stack = stacks[i];
            if (stack.method_7960()) continue;
            int slotX = startX + i % 9 * 20, slotY = startY + i / 9 * 20;
            context.method_51427(stack, slotX + 1, slotY + 1);
            context.method_51432(client.field_1772, stack, slotX + 1, slotY + 1, countText(stack.method_7947()));
         }
         java.util.Arrays.fill(stacks, null);

         context.method_51448().popMatrix();
      }
   }

   private static final class_1799[] STACKS = new class_1799[27];
   private static final String[] COUNTS = new String[100];

   /** The count label vanilla would build (String.valueOf) every frame, made once; null = no label (count 1). */
   static String countText(int n) {
      if (n == 1) return null;
      if (n < 0 || n >= COUNTS.length) return String.valueOf(n);
      String t = COUNTS[n];
      if (t == null) COUNTS[n] = t = String.valueOf(n);
      return t;
   }

   public static int getScaledWidth(TurtModConfig config) {
      return Math.round((float)getBaseSize().width * CustomThemeRenderer.getHudScale(config, config.hud.inventoryHudScalePercent));
   }

   public static int getScaledHeight(TurtModConfig config) {
      return Math.round((float)getBaseSize().height * CustomThemeRenderer.getHudScale(config, config.hud.inventoryHudScalePercent));
   }

   private static PanelSize getBaseSize() {
      int gridWidth = 178;
      int gridHeight = getGridHeight();
      return new PanelSize(8 + gridWidth, 8 + gridHeight);
   }

   private static int getGridHeight() {
      return 58;
   }

   private static record PanelSize(int width, int height) {
   }
}
