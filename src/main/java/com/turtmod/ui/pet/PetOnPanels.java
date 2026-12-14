package com.turtmod.ui.pet;

import com.turtmod.ui.kit.PanelSize;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.minecraft.class_11909;
import net.minecraft.class_332;
import net.minecraft.class_437;

/**
 * TurtPet on every TurtMod panel screen (menu, Settings, Mods, Wardrobe, Gallery, Packs, Profiles, Keybinds...):
 * it sits on the panel's top edge like a desktop pet on a window. Screens that draw the pet themselves (Home, the
 * setup guide, pause, joining) are skipped: they mark the pet as updated before this runs.
 */
public final class PetOnPanels {
   private PetOnPanels() {
   }

   private static long lastNs;
   /** Screen units per GUI unit for the current panel screen, and its size in those units. */
   private static float k = 1f;
   private static int sw, sh;
   private static class_437 active;
   private static final java.util.Map<class_437, Boolean> hooked = new java.util.WeakHashMap<>();
   /** Last panel each screen reported (some screens only lay out when their size changes). */
   private static final java.util.Map<class_437, float[]> seen = new java.util.WeakHashMap<>();
   private static long dbgNs, sadNs;
   private static boolean sadSaid;

   private static void sad(class_437 screen, class_332 ctx, int mx, int my, float delta) {
      TurtPet pet = TurtPet.INSTANCE;
      if (!TurtPet.enabled()) return;
      long now = System.nanoTime();
      float dt = sadNs == 0 || now - sadNs > 500_000_000L ? 0.016f : (now - sadNs) / 1e9f;
      if (sadNs == 0 || now - sadNs > 500_000_000L) sadSaid = false;
      sadNs = now;
      int w = screen.field_22789, h = screen.field_22790;
      pet.zone(10, w * 0.28f);
      pet.bubbleBounds(4, w - 4);
      if (pet.update(mx, my, dt, h - 6, 6, w * 0.3f, Math.max(40f, h * 0.3f) * 52f / 62f)) {
         if (!sadSaid) {
            sadSaid = true;
            pet.react("sad");
         }
         active = screen;
         k = 1f;
         pet.drawBack(ctx);
         pet.drawFront(ctx);
      }
   }

   public static void register() {
      ScreenEvents.AFTER_INIT.register((client, screen, w, h) -> {
         if (screen instanceof net.minecraft.class_419) {   // disconnected: sits sadly in the corner, a poke cheers it up
            ScreenEvents.afterRender(screen).register(PetOnPanels::sad);
            return;
         }
         if (!screen.getClass().getName().startsWith("com.turtmod.")) return;
         if (hooked.containsKey(screen)) return;   // init runs again on resize: hook once
         hooked.put(screen, Boolean.TRUE);
         ScreenEvents.beforeRender(screen).register((s, ctx, mx, my, d) -> {
            PanelSize.usedW = 0;
            PanelSize.markX = Float.NaN;
            TurtPet.INSTANCE.touched = false;
         });
         ScreenEvents.afterRender(screen).register(PetOnPanels::afterRender);
         ScreenMouseEvents.allowMouseClick(screen).register((s, c) -> {
            if (active != s) return true;
            double x = c.comp_4798() / k, y = c.comp_4799() / k;
            TurtPet p = TurtPet.INSTANCE;
            return !(p.wantsFirst(x, y) && p.mouseDown(x, y, c.comp_4800().comp_4801()));
         });
         ScreenMouseEvents.allowMouseDrag(screen).register((s, c, dx, dy) -> active != s || !TurtPet.INSTANCE.mouseDrag(c.comp_4798() / k, c.comp_4799() / k));
         ScreenMouseEvents.allowMouseRelease(screen).register((s, c) -> active != s || !TurtPet.INSTANCE.mouseUp(c.comp_4798() / k, c.comp_4799() / k));
      });
   }

   private static void afterRender(class_437 screen, class_332 ctx, int mx, int my, float delta) {
      TurtPet pet = TurtPet.INSTANCE;
      long now = System.nanoTime();
      float dt = lastNs == 0 ? 0.016f : Math.min(0.05f, (now - lastNs) / 1e9f);
      lastNs = now;
      int pw0 = PanelSize.usedW, ph0 = PanelSize.usedH;
      float[] mk;
      if (pw0 > 0 && ph0 > 0) {
         mk = new float[]{pw0, ph0, PanelSize.markX, PanelSize.markW, PanelSize.markY};
         seen.put(screen, mk);
      } else {
         mk = seen.get(screen);
         if (mk != null) {
            pw0 = (int) mk[0];
            ph0 = (int) mk[1];
         }
      }
      if (pet.touched || pw0 <= 0 || ph0 <= 0 || !TurtPet.enabled()) {
         if (active == screen) active = null;
         return;
      }
      try {
         float kk = screen.field_22789 / (float) pw0;   // GUI units per screen unit
         if (kk <= 0.05f) return;
         k = kk;
         sw = pw0;
         sh = ph0;
         float pw, px, py;
         if (mk != null && !Float.isNaN(mk[2])) {   // the page told us where its panel is
            px = mk[2];
            pw = mk[3];
            py = mk[4];
         } else {
            pw = PanelSize.w(sw);
            float ph = PanelSize.h(sh);
            px = (sw - pw) / 2f;
            py = (sh - ph) / 2f;
         }
         float room = mk != null && !Float.isNaN(mk[2]) ? PanelSize.petRoom() : py;   // space above the panel
         if (room < 24) {   // no room above the panel for it to sit
            if (active == screen) active = null;
            return;
         }
         // fits in the room above the panel: standing height = py - 8 (size setting divided out so it always fits)
         com.turtmod.config.TurtModConfig c = com.turtmod.TurtModClient.getConfig();
         float sizeK = c == null ? 1f : c.misc.turtPetSize == 1 ? 0.7f : c.misc.turtPetSize == 3 ? 1.25f : 1f;
         float tall = Math.max(30f, Math.min(room - 4, sh * 0.2f)) * 52f / 62f / Math.max(1f, sizeK);
         ctx.method_51448().pushMatrix();
         ctx.method_51448().scale(kk, kk);
         // the 3D model is drawn in a pass that ignores the pose: tell Paint our scale like ScaledScreen does
         com.turtmod.ui.menu.Paint.pxOverride = kk * (float) net.minecraft.class_310.method_1551().method_22683().method_4495();
         try {
            int smx = (int) Math.floor(mx / kk), smy = (int) Math.floor(my / kk);
            if (pet.updateOnWindow(smx, smy, dt, sw, sh, px + 30, px + pw - 30, py + 1, tall)) {
               active = screen;
               pet.drawBack(ctx);
               pet.drawFront(ctx);
            }
         } finally {
            com.turtmod.ui.menu.Paint.pxOverride = 0f;
            ctx.method_51448().popMatrix();
         }
      } catch (Throwable t) {
         active = null;
      }
   }
}
