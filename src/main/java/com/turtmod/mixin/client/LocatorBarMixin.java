package com.turtmod.mixin.client;

import com.turtmod.TurtModClient;
import com.turtmod.config.TurtModConfig;
import net.minecraft.class_10799;
import net.minecraft.class_11200;
import net.minecraft.class_11208;
import net.minecraft.class_11223;
import net.minecraft.class_11226;
import net.minecraft.class_11326;
import net.minecraft.class_11728;
import net.minecraft.class_1297;
import net.minecraft.class_1937;
import net.minecraft.class_2960;
import net.minecraft.class_310;
import net.minecraft.class_327;
import net.minecraft.class_332;
import net.minecraft.class_3532;
import net.minecraft.class_640;
import net.minecraft.class_8921;
import net.minecraft.class_9779;
import net.minecraft.class_9848;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Locator Bar, Lunar Team-View style (round 10; idea from Lunar's Direction HUD heads, own code). Same maths as the
 * vanilla bar (class_11226.method_70868, 1.21.11): angle within +-60 degrees maps to 173 px, up/down arrows. Players
 * get their skin face instead of a dot, optionally with name and distance; anything else keeps its vanilla dot.
 */
@Mixin(class_11226.class)
public abstract class LocatorBarMixin {
   @Shadow
   @Final
   private class_310 field_59860;

   private static final class_2960 TURTMOD$UP = class_2960.method_60656("hud/locator_bar_arrow_up");
   private static final class_2960 TURTMOD$DOWN = class_2960.method_60656("hud/locator_bar_arrow_down");

   @Inject(method = "method_70868", at = @At("HEAD"), cancellable = true, require = 0)
   private void turtmod$heads(class_332 ctx, class_9779 tick, CallbackInfo ci) {
      TurtModConfig c = TurtModClient.getConfig();
      if (c == null || !c.misc.enabled || !c.visual.locatorHeads) return;
      class_310 mc = this.field_59860;
      class_1297 cam = mc.method_1560();
      if (cam == null || mc.field_1724 == null) return;
      ci.cancel();
      int barY = ((class_11223) (Object) this).method_70867(mc.method_22683());
      class_1937 world = cam.method_73183();
      class_8921 tm = world.method_54719();
      class_11728 pt = e -> tick.method_60637(!tm.method_54746(e));
      class_327 font = mc.field_1772;
      int center = class_3532.method_15386((ctx.method_51421() - 9) / 2.0f);
      mc.field_1724.field_3944.method_70936().method_70954(cam, w -> {
         if (w.method_70763().left().map(u -> u.equals(cam.method_5667())).orElse(false)) return;
         double ang = w.method_71153(world, mc.field_1773.method_19418(), pt);
         if (ang <= -60.0 || ang > 60.0) return;
         int x = center + class_3532.method_15357(ang * 173.0 / 2.0 / 60.0);
         class_11208.class_11209 icon = w.method_70772();
         float dist = class_3532.method_15355((float) w.method_70773(cam));
         class_640 entry = w.method_70763().left().map(u -> mc.method_1562() == null ? null : mc.method_1562().method_2871(u)).orElse(null);
         if (entry != null) {
            int sz = 9;
            // "Fade Far Players": full at 20 m or closer, down to 35% at 300 m+
            float fa = c.visual.locatorFadeFar ? 1f - 0.65f * Math.max(0f, Math.min(1f, (dist - 20f) / 280f)) : 1f;
            int ai = Math.round(fa * 255) << 24;
            ctx.method_25294(x - 1, barY - 3, x + sz + 1, barY - 3 + sz + 2, ai | (icon.field_59791.orElse(0x202020) & 0xFFFFFF));
            net.minecraft.class_7532.method_44443(ctx, entry.method_52810(), x, barY - 2, sz, ai | 0xFFFFFF);
            String label = (c.visual.locatorNames ? entry.method_2966().name() : "")
               + (c.visual.locatorDistance ? (c.visual.locatorNames ? " " : "") + Math.round(dist) + "m" : "");
            if (!label.isEmpty()) {
               float k = 0.5f;
               float lw = font.method_1727(label) * k;
               ctx.method_51448().pushMatrix();
               ctx.method_51448().translate(x + sz / 2f - lw / 2f, barY + sz + 1);
               ctx.method_51448().scale(k, k);
               ctx.method_51433(font, label, 0, 0, 0xFFFFFFFF, true);
               ctx.method_51448().popMatrix();
            }
         } else {
            class_11326 style = mc.method_71267().method_71326(icon.field_60166);
            class_2960 sprite = style.method_71321(dist);
            int col = icon.field_59791.orElseGet(() -> w.method_70763().map(
               u -> class_9848.method_70658(class_9848.method_61330(255, u.hashCode()), 0.9f),
               s -> class_9848.method_70658(class_9848.method_61330(255, s.hashCode()), 0.9f)));
            ctx.method_52707(class_10799.field_56883, sprite, x, barY - 2, 9, 9, col);
         }
         class_11200.class_11379 vert = w.method_71154(world, mc.field_1773, pt);
         if (vert != class_11200.class_11379.field_60423) {
            boolean below = vert == class_11200.class_11379.field_60425;
            ctx.method_52706(class_10799.field_56883, below ? TURTMOD$DOWN : TURTMOD$UP, x + 1, barY + (below ? 6 : -6) - (entry != null && !below ? 1 : 0), 7, 5);
         }
      });
   }
}
