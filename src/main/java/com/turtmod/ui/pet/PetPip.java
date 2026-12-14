package com.turtmod.ui.pet;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.class_11239;
import net.minecraft.class_11256;
import net.minecraft.class_1921;
import net.minecraft.class_2960;
import net.minecraft.class_308;
import net.minecraft.class_310;
import net.minecraft.class_332;
import net.minecraft.class_4587;
import net.minecraft.class_4597;
import net.minecraft.class_4608;
import net.minecraft.class_591;
import net.minecraft.class_7833;
import net.minecraft.class_8030;
import org.joml.Matrix4fStack;

/**
 * TurtPet's own GUI picture-in-picture element. Vanilla's player-skin element has ONE render target per frame, so a
 * second draw in the same frame (the pet's wall shadow) overwrote the first. Registered through Fabric's special GUI
 * element registry, every draw of this type gets its own target from Fabric's pool.
 *
 * <p>Like vanilla, the model is placed with its origin at the BOTTOM-centre of the box (not the centre).
 */
public final class PetPip {
   private PetPip() {
   }

   private static boolean registered;

   public static void register() {
      if (registered) return;
      registered = true;
      net.fabricmc.fabric.api.client.rendering.v1.SpecialGuiElementRegistry.register(ctx -> new Renderer(ctx.vertexConsumers()));
   }

   static boolean available() {
      return registered;
   }

   /** Queues a draw: {@code x0..y1} in GUI units, {@code scale} GUI units per block, {@code yaw} body turn (deg). */
   static void draw(class_332 ctx, class_591 model, class_2960 tex, float scale, float yaw, int x0, int y0, int x1, int y1) {
      class_8030 scissor = ctx.field_44659.method_70863();
      ctx.field_59826.method_70922(new State(model, tex, yaw, x0, y0, x1, y1, scale, scissor, class_11256.method_71535(x0, y0, x1, y1, scissor)));
   }

   public static final class State implements class_11256 {
      final class_591 model;
      final class_2960 tex;
      final float yaw;
      private final int x0, y0, x1, y1;
      private final float scale;
      private final class_8030 scissor, bounds;

      State(class_591 model, class_2960 tex, float yaw, int x0, int y0, int x1, int y1, float scale, class_8030 scissor, class_8030 bounds) {
         this.model = model;
         this.tex = tex;
         this.yaw = yaw;
         this.x0 = x0;
         this.y0 = y0;
         this.x1 = x1;
         this.y1 = y1;
         this.scale = scale;
         this.scissor = scissor;
         this.bounds = bounds;
      }

      @Override
      public int comp_4122() {
         return this.x0;
      }

      @Override
      public int comp_4123() {
         return this.y0;
      }

      @Override
      public int comp_4124() {
         return this.x1;
      }

      @Override
      public int comp_4125() {
         return this.y1;
      }

      @Override
      public float comp_4133() {
         return this.scale;
      }

      @Override
      public class_8030 comp_4128() {
         return this.scissor;
      }

      @Override
      public class_8030 comp_4274() {
         return this.bounds;
      }
   }

   static final class Renderer extends class_11239<State> {
      Renderer(class_4597.class_4598 buffers) {
         super(buffers);
      }

      @Override
      public Class<State> method_70903() {
         return State.class;
      }

      @Override
      protected void method_70905(State s, class_4587 ms) {
         class_310.method_1551().field_1773.method_71114().method_71034(class_308.class_11274.field_60029);
         Matrix4fStack mv = RenderSystem.getModelViewStack();
         mv.pushMatrix();
         ms.method_22907(class_7833.field_40716.rotationDegrees(-s.yaw));
         ms.method_46416(0.0f, -1.6010001f, 0.0f);
         class_1921 rt = s.model.method_23500(s.tex);
         s.model.method_60879(ms, this.field_59933.method_73477(rt), 0xF000F0, class_4608.field_21444);
         this.field_59933.method_22993();
         mv.popMatrix();
      }

      @Override
      protected String method_70906() {
         return "turtpet";
      }
   }
}
