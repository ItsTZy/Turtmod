package com.turtmod.ui.kit;

import com.turtmod.ui.menu.Paint;
import net.minecraft.class_11909;
import net.minecraft.class_2561;
import net.minecraft.class_332;
import net.minecraft.class_437;

/**
 * A TurtMod screen drawn at TurtMod's own pixel scale ({@link UiScale}): subclasses draw in menu pixels
 * ({@code field_22789} / {@code field_22790} are menu-px sizes while drawing) and get mouse input already converted.
 * Override the *Scaled methods instead of the vanilla ones; call their super for vanilla widget handling.
 */
public abstract class ScaledScreen extends class_437 {
   /** GUI units per menu px this frame (1 = the GUI Scale already matches). */
   protected float uiK = 1f;

   protected ScaledScreen(class_2561 title) {
      super(title);
   }

   @Override
   public void method_25394(class_332 ctx, int mx, int my, float delta) {
      float k = this.uiK = UiScale.factor();
      if (Math.abs(k - 1f) < 1e-4f) {
         this.uiK = 1f;
         this.renderScaled(ctx, mx, my, delta);
         return;
      }
      int w0 = this.field_22789, h0 = this.field_22790;
      ctx.method_51448().pushMatrix();
      ctx.method_51448().scale(k, k);
      this.field_22789 = (int) Math.floor(w0 / k);
      this.field_22790 = (int) Math.floor(h0 / k);
      Paint.pxOverride = UiScale.px();
      this.drawing = true;
      try {
         this.renderScaled(ctx, (int) Math.floor(mx / k), (int) Math.floor(my / k), delta);
      } finally {
         this.drawing = false;
         Paint.pxOverride = 0f;
         this.field_22789 = w0;
         this.field_22790 = h0;
         ctx.method_51448().popMatrix();
      }
   }

   /** Draw the screen, in menu px. Super draws the vanilla widgets. */
   protected void renderScaled(class_332 ctx, int mx, int my, float delta) {
      super.method_25394(ctx, mx, my, delta);
   }

   /** Screen width / height in menu px (valid outside rendering too). */
   protected int sw() {
      return this.drawing ? this.field_22789 : (int) Math.floor(this.field_22789 / UiScale.factor());
   }

   protected int sh() {
      return this.drawing ? this.field_22790 : (int) Math.floor(this.field_22790 / UiScale.factor());
   }

   /** True while renderScaled runs (field_22789 / field_22790 already hold menu px). */
   private boolean drawing;

   private class_11909 sc(class_11909 c) {
      float k = UiScale.factor();
      this.uiK = k;
      return k == 1f ? c : new class_11909(c.comp_4798() / k, c.comp_4799() / k, c.comp_4800());
   }

   @Override
   public boolean method_25402(class_11909 click, boolean doubled) {
      return this.clickScaled(this.sc(click), doubled);
   }

   protected boolean clickScaled(class_11909 click, boolean doubled) {
      return super.method_25402(click, doubled);
   }

   @Override
   public boolean method_25403(class_11909 click, double dx, double dy) {
      class_11909 c = this.sc(click);
      return this.dragScaled(c, dx / this.uiK, dy / this.uiK);
   }

   protected boolean dragScaled(class_11909 click, double dx, double dy) {
      return super.method_25403(click, dx, dy);
   }

   @Override
   public boolean method_25406(class_11909 click) {
      return this.releaseScaled(this.sc(click));
   }

   protected boolean releaseScaled(class_11909 click) {
      return super.method_25406(click);
   }

   @Override
   public boolean method_25401(double mx, double my, double h, double v) {
      float k = UiScale.factor();
      this.uiK = k;
      return this.scrollScaled(mx / k, my / k, h, v);
   }

   protected boolean scrollScaled(double mx, double my, double h, double v) {
      return super.method_25401(mx, my, h, v);
   }
}
