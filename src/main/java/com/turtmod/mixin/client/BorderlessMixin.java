package com.turtmod.mixin.client;

import com.turtmod.TurtModClient;
import com.turtmod.config.TurtModConfig;
import net.minecraft.class_1041;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.glfw.GLFWVidMode;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Borderless Fullscreen: F11 / the Fullscreen option makes a window without borders that covers the monitor instead
 * of exclusive fullscreen (alt-tab is instant, no screen flash). class_1041 = Window; method_4479 applies the
 * fullscreen state (field_5191), field_5187 = GLFW handle; x/y/w/h = field_5183/5198/5182/5197, saved windowed
 * values = field_5175/5185/5174/5184 (1.21.11).
 */
@Mixin(class_1041.class)
public abstract class BorderlessMixin {
   @Shadow @org.spongepowered.asm.mixin.Final private long field_5187;
   @Shadow private boolean field_5191;
   @Shadow private int field_5183, field_5198, field_5182, field_5197;
   @Shadow private int field_5175, field_5185, field_5174, field_5184;
   @Unique private boolean turtmod$borderless;

   @Inject(method = "method_4479", at = @At("HEAD"), cancellable = true, require = 0)
   private void turtmod$borderless(CallbackInfo ci) {
      TurtModConfig c = TurtModClient.getConfig();
      boolean want = c != null && c.misc.enabled && c.misc.borderlessFullscreen;
      if (!want && !this.turtmod$borderless) return;   // vanilla fullscreen as usual
      if (this.field_5191 && want) {
         long mon = GLFW.glfwGetWindowMonitor(this.field_5187);
         if (mon == 0L) mon = turtmod$monitorUnderWindow();
         GLFWVidMode mode = GLFW.glfwGetVideoMode(mon);
         if (mode == null) return;
         int[] mx = new int[1], my = new int[1];
         GLFW.glfwGetMonitorPos(mon, mx, my);
         if (!this.turtmod$borderless) {   // remember the windowed size
            this.field_5175 = this.field_5183;
            this.field_5185 = this.field_5198;
            this.field_5174 = this.field_5182;
            this.field_5184 = this.field_5197;
         }
         this.turtmod$borderless = true;
         GLFW.glfwSetWindowAttrib(this.field_5187, GLFW.GLFW_DECORATED, GLFW.GLFW_FALSE);
         this.field_5183 = mx[0];
         this.field_5198 = my[0];
         this.field_5182 = mode.width();
         this.field_5197 = mode.height();
         GLFW.glfwSetWindowMonitor(this.field_5187, 0L, this.field_5183, this.field_5198, this.field_5182, this.field_5197, -1);
         ci.cancel();
      } else if (this.turtmod$borderless) {   // leaving borderless: back to the old window
         this.turtmod$borderless = false;
         GLFW.glfwSetWindowAttrib(this.field_5187, GLFW.GLFW_DECORATED, GLFW.GLFW_TRUE);
         this.field_5183 = this.field_5175;
         this.field_5198 = this.field_5185;
         this.field_5182 = this.field_5174;
         this.field_5197 = this.field_5184;
         GLFW.glfwSetWindowMonitor(this.field_5187, 0L, this.field_5183, this.field_5198, this.field_5182, this.field_5197, -1);
         ci.cancel();
      }
   }

   /** The monitor the window's centre is on (falls back to the primary monitor). */
   @Unique
   private long turtmod$monitorUnderWindow() {
      int[] wx = new int[1], wy = new int[1], ww = new int[1], wh = new int[1];
      GLFW.glfwGetWindowPos(this.field_5187, wx, wy);
      GLFW.glfwGetWindowSize(this.field_5187, ww, wh);
      int cx = wx[0] + ww[0] / 2, cy = wy[0] + wh[0] / 2;
      var mons = GLFW.glfwGetMonitors();
      if (mons != null) {
         for (int i = 0; i < mons.limit(); i++) {
            long m = mons.get(i);
            GLFWVidMode v = GLFW.glfwGetVideoMode(m);
            int[] mx = new int[1], my = new int[1];
            GLFW.glfwGetMonitorPos(m, mx, my);
            if (v != null && cx >= mx[0] && cx < mx[0] + v.width() && cy >= my[0] && cy < my[0] + v.height()) return m;
         }
      }
      return GLFW.glfwGetPrimaryMonitor();
   }
}
