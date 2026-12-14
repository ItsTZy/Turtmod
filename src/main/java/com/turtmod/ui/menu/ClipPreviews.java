package com.turtmod.ui.menu;

import com.turtmod.config.TurtModConfigScreenFactory.ModuleKind;
import net.minecraft.class_2960;
import net.minecraft.class_332;

/**
 * Short looping clips for modules a still picture can't show (Freelook turning around you, Hurt Cam's softer hit).
 * Each clip is one PNG strip of frames recorded in game (dev "rec:" command, packed by ai-handoff/tools/make_clip.py):
 * a grid of {@code cols} x rows frames of FW x FH, played at {@code fps} and cropped to cover the box.
 */
public final class ClipPreviews {
   private ClipPreviews() {
   }

   static final int FW = 256, FH = 144;

   private record Clip(class_2960 tex, int frames, int cols, float fps) {
   }

   private static Clip clip(ModuleKind kind) {
      return switch (kind) {
         case FREELOOK -> new Clip(class_2960.method_60655("turtmod", "textures/preview/clip_freelook.png"), 24, 6, 8f);
         case CAMERA_SETTINGS -> new Clip(class_2960.method_60655("turtmod", "textures/preview/clip_hurtcam.png"), 16, 4, 10f);
         default -> null;
      };
   }

   public static boolean has(ModuleKind kind) {
      return clip(kind) != null;
   }

   /** Draws the frame for time {@code t} (seconds), cropped to cover the box like {@link ScenePreviews#shot}. */
   public static void render(class_332 ctx, ModuleKind kind, float x, float y, float w, float h, float t) {
      Clip c = clip(kind);
      if (c == null) return;
      int rows = (c.frames + c.cols - 1) / c.cols;
      int frame = Math.floorMod((int) (t * c.fps), c.frames);
      float ia = FW / (float) FH, ta = w / Math.max(1f, h);
      int rw = FW, rh = FH;
      if (ia > ta) rw = Math.round(FH * ta);
      else rh = Math.round(FW / ta);
      float u = (frame % c.cols) * FW + (FW - rw) / 2f, v = (frame / c.cols) * FH + (FH - rh) / 2f;
      ctx.method_25293(net.minecraft.class_10799.field_56883, c.tex, Math.round(x), Math.round(y), u, v, Math.round(w), Math.round(h), rw, rh,
         c.cols * FW, rows * FH, -1);
      if (kind == ModuleKind.CAMERA_SETTINGS) {   // split clip: vanilla shake left, Hurt Cam right
         net.minecraft.class_327 f = net.minecraft.class_310.method_1551().field_1772;
         Paint.rect(ctx, x + w / 2f, y, 1, h, 0xCCFFFFFF);
         label(ctx, f, "Normal", x + 4, y + 4);
         label(ctx, f, "Hurt Cam", x + w / 2f + 5, y + 4);
      }
   }

   private static void label(class_332 ctx, net.minecraft.class_327 f, String s, float x, float y) {
      int lw = Paint.uiWidth(f, s);
      Paint.rect(ctx, x, y, lw + 6, 11, 0xB0101412);
      Paint.uiText(ctx, f, s, x + 3, y + 2, TurtMenuScreen.TEXT);
   }
}
