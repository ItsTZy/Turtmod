package com.turtmod.config;

import com.turtmod.mixin.client.ControlsKeyEntryAccessor;
import com.turtmod.mixin.client.ControlsScreenAccessor;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.class_2561;
import net.minecraft.class_304;
import net.minecraft.class_310;
import net.minecraft.class_342;
import net.minecraft.class_4185;
import net.minecraft.class_459;
import net.minecraft.class_6599;

/**
 * Adds a search box to vanilla Options → Controls → Key Binds (like Controlling). Matches the action name, the key
 * name or the category; "@conflicts" shows only clashing keys and "@unbound" only unbound ones. Also adds a
 * "TurtMod Keys" button that opens TurtMod's own Keybinds page (combos + module toggle keys).
 */
public final class ControlsSearch {
   private ControlsSearch() {
   }

   public static void attach(class_310 client, class_6599 screen, int width) {
      class_459 list = ((ControlsScreenAccessor) screen).turtmod$getList();
      if (list == null) return;
      List<class_459.class_461> all = new ArrayList<>(list.method_25396());

      class_342 box = new class_342(client.field_1772, width - 8 - 150, 8, 150, 16, class_2561.method_43470("Search"));
      box.method_47404(class_2561.method_43470("Search..."));
      box.method_47400(net.minecraft.class_7919.method_47407(class_2561.method_43470("Type a key or action name.\n@conflicts = keys that share a key\n@unbound = keys with no key")));
      box.method_1863(q -> filter(list, all, q));
      Screens.getButtons(screen).add(com.turtmod.ui.ForeignButtons.ours(box));

      Screens.getButtons(screen).add(com.turtmod.ui.ForeignButtons.ours(class_4185.method_46430(class_2561.method_43470("TurtMod Keys"),
            b -> client.method_1507(new KeybindsScreen(screen)))
         .method_46434(8, 8, 84, 16).method_46431()));
   }

   private static void filter(class_459 list, List<class_459.class_461> all, String raw) {
      String q = raw == null ? "" : raw.trim().toLowerCase(Locale.ROOT);
      if (q.isEmpty()) {
         list.method_25314(all);
         return;
      }
      boolean conflicts = q.equals("@conflicts"), unbound = q.equals("@unbound");
      List<class_459.class_461> out = new ArrayList<>();
      class_459.class_461 header = null;
      boolean headerAdded = false;
      for (class_459.class_461 e : all) {
         if (!(e instanceof ControlsKeyEntryAccessor k)) {   // category header row
            header = e;
            headerAdded = false;
            continue;
         }
         class_304 b = k.turtmod$getBinding();
         boolean match;
         if (conflicts) {
            match = k.turtmod$isDuplicate() || TurtKeys.clashesInControls(b);
         } else if (unbound) {
            match = b.method_1415();
         } else {
            String name = k.turtmod$getName().getString().toLowerCase(Locale.ROOT);
            String key = KeyBindingHelper.getBoundKeyOf(b).method_27445().getString().toLowerCase(Locale.ROOT);
            // the binding's CATEGORY label (class_304.method_1423 -> class_11900.method_74697), e.g. "Movement"
            String cat = b.method_1423().method_74697().getString().toLowerCase(Locale.ROOT);
            match = name.contains(q) || key.equals(q) || key.contains(q) && q.length() > 1 || cat.contains(q);
         }
         if (!match) continue;
         if (header != null && !headerAdded) {
            out.add(header);
            headerAdded = true;
         }
         out.add(e);
      }
      list.method_25314(out);
   }
}
