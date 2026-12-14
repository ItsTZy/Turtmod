package com.turtmod.visual;

import com.turtmod.event.OverlayReloadListener;

public class HitColorConfig {
   public boolean enabled = true;
   public int color = 1308557312;
   public int alpha = 73;
   /** Rainbow: the hit tint cycles through colours (64 steps over 3 s, so the tiny overlay texture rarely re-uploads). */
   public boolean rainbow = false;

   public int getTintColor() {
      if (this.rainbow) {
         float hue = (System.currentTimeMillis() % 3000L) / 3000f;
         hue = Math.round(hue * 64f) / 64f;
         return this.alpha << 24 | java.awt.Color.HSBtoRGB(hue, 0.9f, 1f) & 16777215;
      }
      return this.alpha << 24 | this.color & 16777215;
   }

   public void setColor(int argb) {
      this.color = argb;
      OverlayReloadListener.callEvent();
   }

   public void setAlpha(int a) {
      this.alpha = a;
      OverlayReloadListener.callEvent();
   }
}
