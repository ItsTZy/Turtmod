package com.turtmod.ui;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.minecraft.class_11909;
import net.minecraft.class_2588;
import net.minecraft.class_332;
import net.minecraft.class_339;
import net.minecraft.class_364;
import net.minecraft.class_4185;
import net.minecraft.class_437;

/**
 * Buttons other mods add to vanilla's pause and title screens. TurtMod shows its own versions of those screens, so the
 * real vanilla screen is init'ed (Fabric's after-init event and other mods' init mixins run), and every widget that is
 * not vanilla's own and not TurtMod's is collected here. TurtMod's screens then lay them out in their own style.
 * Label-less (icon-only) widgets and widgets that are not plain buttons are kept too: they're drawn as themselves.
 */
public final class ForeignButtons {
   /** Vanilla's own pause buttons (Back to Game / Disconnect are matched separately by the pause screen). */
   public static final Set<String> PAUSE = Set.of("menu.returnToGame", "gui.advancements", "gui.stats", "menu.sendFeedback",
      "menu.reportBugs", "menu.feedback", "menu.options", "menu.shareToLan", "menu.playerReporting", "menu.returnToMenu",
      "menu.disconnect", "menu.server_links", "menu.game", "menu.paused", "menu.custom_options", "menu.quit");
   /** Vanilla's own title-screen widgets. */
   public static final Set<String> TITLE = Set.of("menu.singleplayer", "menu.multiplayer", "menu.online", "menu.options",
      "menu.quit", "options.language", "options.accessibility", "accessibility.onboarding.accessibility.button",
      "menu.playdemo", "menu.resetdemo");

   private ForeignButtons() {
   }

   /** Translation key of the widget's label, or null for literal / empty labels. */
   public static String key(class_339 w) {
      try {
         return w.method_25369().method_10851() instanceof class_2588 t ? t.method_11022() : null;
      } catch (RuntimeException e) {
         return null;
      }
   }

   public static String label(class_339 w) {
      try {
         return w.method_25369().getString().replace("...", "").replace("…", "").trim();
      } catch (RuntimeException e) {
         return "";
      }
   }

   public static boolean isVanilla(class_339 w, Set<String> vanillaKeys) {
      String k = key(w);
      if (k != null && (vanillaKeys.contains(k) || k.startsWith("menu.server_links") || k.startsWith("menu.custom_options"))) return true;
      if (serverOptions(w)) return true;   // the server's own quick-action button (labelled with the server's text)
      return w instanceof net.minecraft.class_7077   // title copyright text
         || "Create Test World".equals(label(w));     // dev-only vanilla button
   }

   /** Vanilla's "custom options" button: its label is whatever the server sends, its tooltip is vanilla's. */
   private static boolean serverOptions(class_339 w) {
      try {
         net.minecraft.class_7919 tip = ((com.turtmod.mixin.client.WidgetTooltipAccessor) w).turtmod$tooltipHolder().method_56137();
         if (tip == null) return false;
         net.minecraft.class_2561 m = ((com.turtmod.mixin.client.WidgetTooltipAccessor.Tip) (Object) tip).turtmod$message();
         return m != null && m.method_10851() instanceof class_2588 t && t.method_11022().startsWith("menu.custom_options");
      } catch (RuntimeException | LinkageError e) {
         return false;
      }
   }

   private static final java.util.Set<Object> OURS = java.util.Collections.newSetFromMap(new java.util.WeakHashMap<>());

   /** Marks a widget TurtMod itself added to a vanilla screen (never listed under "From your mods"). */
   public static <T> T ours(T w) {
      OURS.add(w);
      return w;
   }

   public static boolean isTurtMod(class_339 w) {
      if (OURS.contains(w)) return true;
      return w.getClass().getName().startsWith("com.turtmod.") || "TurtMod Home".equals(label(w));
   }

   /** The visible widgets on an already init'ed screen that came from other mods, in the screen's order. */
   public static List<class_339> collect(class_437 screen, Set<String> vanillaKeys) {
      List<class_339> out = new ArrayList<>();
      com.turtmod.utils.Guard.run("foreign buttons", () -> {
         for (class_364 el : screen.method_25396()) {
            if (!(el instanceof class_339 w) || !w.field_22764) continue;
            if (isTurtMod(w) || isVanilla(w, vanillaKeys)) continue;
            out.add(w);
         }
      });
      return out;
   }

   /** A throwaway vanilla title screen, init'ed so other mods add their buttons, then harvested. */
   public static List<class_339> fromTitle(int w, int h) {
      List<class_339> out = new ArrayList<>();
      com.turtmod.utils.Guard.run("foreign buttons", () -> {
         net.minecraft.class_442 t = new net.minecraft.class_442();
         t.method_25423(w, h);
         out.addAll(collect(t, TITLE));
         try {
            t.method_25432();   // stops the realms notification helper it started; buttons keep working
         } catch (RuntimeException ignored) {
         }
      });
      return out;
   }

   /** Icon-only widget (no label to show): drawn as itself inside a tile. */
   public static boolean iconOnly(class_339 w) {
      return label(w).isEmpty() || w instanceof net.minecraft.class_8662;
   }

   /** Moves the widget onto TurtMod's rectangle (so its own drawing and click test line up with ours). */
   public static void place(class_339 w, float x, float y, float width, float height) {
      try {
         w.method_48229(Math.round(x), Math.round(y));
         w.method_25358(Math.max(1, Math.round(width)));
         w.method_53533(Math.max(1, Math.round(height)));
      } catch (RuntimeException ignored) {
      }
   }

   /** Draws the real widget where {@link #place} put it. A widget that throws is hidden from then on. */
   public static void draw(class_332 ctx, class_339 w, int mx, int my, float delta, List<class_339> owner) {
      try {
         w.method_25394(ctx, mx, my, delta);
      } catch (RuntimeException e) {
         com.turtmod.utils.TurtLogger.error("A mod's menu button failed to draw, hiding it: " + e);
         owner.remove(w);
      }
   }

   /** Does exactly what clicking the real widget does. */
   public static void press(class_339 w, class_11909 click, boolean doubled) {
      try {
         if (w instanceof class_4185 b) b.method_25306(null);
         else w.method_25402(click, doubled);
      } catch (RuntimeException e) {
         com.turtmod.utils.TurtLogger.error("A mod's menu button failed: " + e);
      }
   }
}
