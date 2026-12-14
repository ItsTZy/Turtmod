package com.turtmod.ui;

import net.minecraft.class_332;
import net.minecraft.class_339;
import net.minecraft.class_364;
import net.minecraft.class_437;

/**
 * The small vanilla dialogs TurtMod keeps (Add Server, Direct Connect, Edit World): over the menu background they get
 * a TurtMod panel behind their own buttons and fields, so they match the rest. Their widgets, labels and actions stay
 * vanilla (other mods' buttons included). Drawn from the menu-background hook, i.e. before the widgets.
 */
public final class VanillaFrame {
   private VanillaFrame() {
   }

   private static boolean wanted(class_437 s) {
      return s instanceof net.minecraft.class_422 || s instanceof net.minecraft.class_420 || s instanceof net.minecraft.class_524;
   }

   public static void draw(class_332 ctx, class_437 s) {
      try {
         if (!wanted(s)) return;
         float x0 = Float.MAX_VALUE, y0 = Float.MAX_VALUE, x1 = -1, y1 = -1;
         for (class_364 c : s.method_25396()) {
            if (!(c instanceof class_339 w) || !w.field_22764) continue;
            x0 = Math.min(x0, w.method_46426());
            y0 = Math.min(y0, w.method_46427());
            x1 = Math.max(x1, w.method_46426() + w.method_25368());
            y1 = Math.max(y1, w.method_46427() + w.method_25364());
         }
         if (x1 < 0) return;
         float pad = 14, top = 26;   // room for the field labels vanilla draws above its text boxes
         float x = Math.max(4, x0 - pad), y = Math.max(4, y0 - top), w = Math.min(s.field_22789 - 8, x1 - x0 + pad * 2), h = Math.min(s.field_22790 - 8, y1 - y0 + top + pad);
         com.turtmod.ui.kit.Tokens t = com.turtmod.ui.kit.Tokens.cur();
         com.turtmod.ui.menu.Paint.shadow(ctx, x, y, w, h, 10, 10, 0xFF000000);
         com.turtmod.ui.kit.PixelBox.box(ctx, x, y, w, h, com.turtmod.ui.menu.Paint.alpha(t.bg, 0.94f), t.line);
      } catch (Throwable ignored) {
      }
   }
}
