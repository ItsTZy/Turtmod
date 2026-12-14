package com.turtmod.ui.kit;

/**
 * The ONE panel size every TurtMod panel screen uses (the TurtMod menu, Settings, Mods, Wardrobe, Gallery, Packs,
 * Profiles, What's new, Keybinds, Kits, Hitbox colours, Command keys, Crosshair editor, pickers...), so moving
 * between them never jumps. Sizes in the screen's own units: up to 920 x 520, 24 px margins, never below 360 x 240.
 */
public final class PanelSize {
   private PanelSize() {
   }

   public static float w(int sw) {
      usedW = sw;
      return Math.min(sw - 16, Math.max(360, Math.min(sw - 48, 920)));
   }

   /** The last panel screen size asked for this frame (for the pet sitting on top of the panel), 0 = none. */
   public static int usedW, usedH;
   /** A page with its own panel (Servers, Worlds) says where the panel's top edge is: x, width, top (NaN = centred). */
   public static float markX = Float.NaN, markW, markY;

   public static void mark(int sw, int sh, float x, float w, float top) {
      usedW = sw;
      usedH = sh;
      markX = x;
      markW = w;
      markY = top;
   }

   /** Extra space a page should leave above its panel for the pet. */
   public static float petRoom() {
      return com.turtmod.ui.pet.TurtPet.enabled() ? 64 : 0;
   }

   public static float h(int sh) {
      usedH = sh;
      int room = com.turtmod.ui.pet.TurtPet.enabled() ? 72 : 0;   // space above (and below) the panel for the pet to sit
      return Math.min(sh - 16, Math.max(240, Math.min(sh - 48 - room, 520)));
   }
}
