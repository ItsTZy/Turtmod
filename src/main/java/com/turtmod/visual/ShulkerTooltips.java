package com.turtmod.visual;

import com.turtmod.TurtModClient;
import com.turtmod.config.TurtModConfig;
import com.turtmod.ui.menu.Paint;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.class_1747;
import net.minecraft.class_1767;
import net.minecraft.class_1799;
import net.minecraft.class_1802;
import net.minecraft.class_2480;
import net.minecraft.class_2561;
import net.minecraft.class_310;
import net.minecraft.class_327;
import net.minecraft.class_332;
import net.minecraft.class_5632;
import net.minecraft.class_5684;
import net.minecraft.class_9288;
import net.minecraft.class_9334;

/**
 * Shulker Tooltips (ideas from ShulkerBoxTooltip, MiniShulkerTooltip, Lunar): hovering a shulker box (or any item
 * holding a container, like a creative-picked chest) shows its items as a 9x3 grid tinted with the box colour,
 * instead of vanilla's 5-line text list. Holding Shift switches between the slot layout and a compact merged list.
 * Ender chests show the contents you last saw (the server never sends them otherwise).
 */
public final class ShulkerTooltips {
   /** Contents of your ender chest the last time you opened it (cleared when you leave the world). */
   private static List<class_1799> enderCache;

   private ShulkerTooltips() {
   }

   public static TurtModConfig active() {
      TurtModConfig c = TurtModClient.getConfig();
      return c != null && c.misc.enabled && c.visual.shulkerTooltips ? c : null;
   }

   /** The grid to show for this stack, or empty for vanilla behaviour. */
   public static Optional<class_5632> dataFor(class_1799 stack) {
      TurtModConfig c = active();
      if (c == null || stack == null || stack.method_7960()) return Optional.empty();
      // "Only While Holding Alt" (ShulkerBoxTooltip's preview key): plain tooltip until Alt is held
      if (c.visual.shulkerNeedAlt && (com.turtmod.config.TurtKeys.heldMods() & com.turtmod.config.TurtKeys.ALT) == 0) return Optional.empty();
      if (stack.method_31574(class_1802.field_8466)) {   // ender chest item
         if (!c.visual.shulkerEnderChest || enderCache == null) return Optional.empty();
         return Optional.of(new Data(enderCache, 0xFF1F3D3A, true));
      }
      class_9288 container = stack.method_58694(class_9334.field_49622);
      if (container == null) return Optional.empty();
      List<class_1799> items = new ArrayList<>();
      for (class_1799 s : ((com.turtmod.mixin.client.ContainerComponentAccessor) (Object) container).turtmod$getStacks()) items.add(s);
      while (items.size() < 27) items.add(class_1799.field_8037);
      int color = 0xFF8E6A9E;   // plain shulker purple
      if (stack.method_7909() instanceof class_1747 bi && bi.method_7711() instanceof class_2480 box) {
         class_1767 dye = box.method_10528();
         if (dye != null) color = 0xFF000000 | dye.method_7787();
      } else {
         color = 0xFF6B5A3E;   // chests and other containers: wood brown
      }
      return Optional.of(new Data(items, color, false));
   }

   /** True when vanilla's "item x5 / and N more" lines should be hidden (we draw the grid instead). */
   public static boolean hideVanillaList() {
      TurtModConfig c = active();
      return c != null && c.visual.shulkerHideText;
   }

   public static void cacheEnderChest(List<class_1799> stacks) {
      List<class_1799> copy = new ArrayList<>();
      for (class_1799 s : stacks) copy.add(s.method_7972());
      enderCache = copy;
   }

   public static void clearCache() {
      enderCache = null;
   }

   // ------------------------------------------------------------------ tooltip data + component

   public record Data(List<class_1799> stacks, int color, boolean ender) implements class_5632 {
   }

   public static final class Component implements class_5684 {
      private final Data data;

      public Component(Data data) {
         this.data = data;
      }

      private boolean compact() {
         TurtModConfig c = active();
         boolean compact = c != null && c.visual.shulkerCompact;
         boolean shift = (com.turtmod.config.TurtKeys.heldMods() & com.turtmod.config.TurtKeys.SHIFT) != 0;
         return shift != compact;
      }

      /** Stacks to draw: the 27 slots as they are, or merged by item and sorted by amount (compact). */
      private List<class_1799> shown() {
         if (!this.compact()) return this.data.stacks();
         List<class_1799> merged = new ArrayList<>();
         outer:
         for (class_1799 s : this.data.stacks()) {
            if (s.method_7960()) continue;
            for (class_1799 m : merged) {
               if (class_1799.method_31577(m, s)) {
                  m.method_7939(m.method_7947() + s.method_7947());
                  continue outer;
               }
            }
            merged.add(s.method_7972());
         }
         merged.sort((a, b) -> Integer.compare(b.method_7947(), a.method_7947()));
         return merged;
      }

      private int rows() {
         List<class_1799> s = this.shown();
         if (!this.compact()) return 3;
         return Math.max(1, (s.size() + 8) / 9);
      }

      private boolean empty() {
         for (class_1799 s : this.data.stacks()) if (!s.method_7960()) return false;
         return true;
      }

      @Override
      public int method_32661(class_327 font) {   // height
         if (this.empty()) return 12;
         return this.rows() * 18 + 6 + (this.data.ender() ? 10 : 0) + 2;
      }

      @Override
      public int method_32664(class_327 font) {   // width
         if (this.empty()) return font.method_1727(this.data.ender() ? "Ender chest: empty" : "Empty") + 2;
         return 9 * 18 + 6;
      }

      @Override
      public void method_32666(class_327 font, int x, int y, int w, int h, class_332 ctx) {   // draw items
         if (this.empty()) {
            ctx.method_51433(font, this.data.ender() ? "Ender chest: empty" : "Empty", x, y + 2, 0xFFA0A0A0, true);
            return;
         }
         int top = y;
         if (this.data.ender()) {
            ctx.method_51433(font, "Last time you opened it", x, y, 0xFF8A8A8A, true);
            top += 10;
         }
         TurtModConfig c = active();
         boolean tint = c == null || c.visual.shulkerTint;
         int base = tint ? this.data.color() : 0xFF8B8B8B;
         int rows = this.rows();
         int gw = 9 * 18 + 6, gh = rows * 18 + 6;
         com.turtmod.ui.kit.PixelBox.round(ctx, x, top, gw, gh, 3, Paint.mix(base, 0xFF000000, 0.35f));
         List<class_1799> items = this.shown();
         for (int i = 0; i < rows * 9; i++) {
            int sx = x + 3 + (i % 9) * 18, sy = top + 3 + (i / 9) * 18;
            ctx.method_25294(sx, sy, sx + 18, sy + 18, Paint.mix(base, 0xFF000000, 0.6f));
            ctx.method_25294(sx + 1, sy + 1, sx + 17, sy + 17, Paint.mix(base, 0xFF000000, 0.45f));
            if (i < items.size() && !items.get(i).method_7960()) {
               ctx.method_51427(items.get(i), sx + 1, sy + 1);
               class_1799 it = items.get(i);
               com.turtmod.config.TurtModConfig sc = com.turtmod.TurtModClient.getConfig();
               if (sc != null && sc.visual.shulkerShortCounts && it.method_7947() >= 1000) {
                  int n = it.method_7947();   // compact mode adds stacks up: 1234 -> "1.2k"
                  String lbl = n >= 10000 ? (n / 1000) + "k" : String.format(java.util.Locale.ROOT, "%.1fk", n / 1000f);
                  ctx.method_51432(font, it, sx + 1, sy + 1, lbl);
               } else ctx.method_51431(font, it, sx + 1, sy + 1);
            }
         }
      }
   }

   /** The Fabric tooltip hook turns our data into the grid component. */
   public static class_5684 component(class_5632 data) {
      return data instanceof Data d ? new Component(d) : null;
   }

   /** Ender chest screens are titled with the "container.enderchest" translation. */
   public static boolean isEnderChestTitle(class_2561 title) {
      return title != null && title.equals(class_2561.method_43471("container.enderchest"));
   }

   public static boolean inWorld() {
      return class_310.method_1551().field_1687 != null;
   }
}
