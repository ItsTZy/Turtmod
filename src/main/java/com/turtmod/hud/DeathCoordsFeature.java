package com.turtmod.hud;

import com.turtmod.TurtModClient;
import com.turtmod.config.TurtModConfig;
import com.turtmod.kit.KitPreviewScreen;
import com.turtmod.kit.KitSerializer;
import com.turtmod.ui.Palette;
import com.turtmod.ui.TurtChat;
import com.turtmod.ui.TurtUIUtils;
import java.awt.Color;
import java.util.Locale;
import net.minecraft.class_124;
import net.minecraft.class_2558;
import net.minecraft.class_2561;
import net.minecraft.class_310;
import net.minecraft.class_327;
import net.minecraft.class_332;
import net.minecraft.class_437;
import net.minecraft.class_4185;

/**
 * Death coordinates: on death, posts a branded click-to-copy chat line (with dimension) and shows a
 * compact panel + action buttons (copy / respawn&tp / view items) on the death screen. The inventory
 * the player had at death is snapshotted just before death so it can be previewed.
 */
public final class DeathCoordsFeature {
   private static boolean wasDead = false;
   private static boolean haveDeath = false;
   private static double deathX;
   private static double deathY;
   private static double deathZ;
   private static String deathDimId = "";    // e.g. "minecraft:overworld"
   private static String deathInvData = "";   // SNBT of inventory at death

   private static String liveInvSnapshot = ""; // rolling snapshot while alive (~every 10 ticks)
   private static float lastHealth = Float.MAX_VALUE;
   private static int snapTimer = 0;

   private static boolean pendingTp = false;
   private static int pendingTpDelay = 0;

   private DeathCoordsFeature() {
   }

   private static boolean reached;
   private static final String[] ARROWS = {"↑", "↗", "→", "↘", "↓", "↙", "←", "↖"};

   /** "Death 123m ↗" at the top of the screen until you get back to where you died (same dimension only). */
   public static void renderCompass(net.minecraft.class_332 ctx, class_310 mc, TurtModConfig cfg) {
      if (cfg == null || !cfg.misc.enabled || !cfg.misc.deathCoords || !cfg.misc.deathCompass || !haveDeath || reached) return;
      if (mc.field_1724 == null || mc.field_1687 == null || !mc.field_1724.method_5805() || mc.field_1690.field_1842) return;
      if (!mc.field_1687.method_27983().method_29177().toString().equals(deathDimId)) return;
      double dx = deathX - mc.field_1724.method_23317(), dz = deathZ - mc.field_1724.method_23321();
      double dist = Math.sqrt(dx * dx + dz * dz);
      if (dist < 4) {
         reached = true;
         return;
      }
      double target = Math.toDegrees(Math.atan2(-dx, dz));                 // Minecraft yaw of the direction to the death point
      double rel = net.minecraft.class_3532.method_15338(target - mc.field_1724.method_36454());   // wrap to -180..180
      int idx = (int) Math.floorMod(Math.round(rel / 45.0), 8L);
      String s = "☠ " + Math.round(dist) + "m " + ARROWS[idx];
      var f = mc.field_1772;
      int x = ctx.method_51421() / 2 - f.method_1727(s) / 2;
      ctx.method_25294(x - 3, 3, x + f.method_1727(s) + 3, 15, 0x88000000);
      ctx.method_51433(f, s, x, 5, 0xFFFF7070, true);
   }

   public static void tick(class_310 client, TurtModConfig config) {
      // Run a queued "teleport to death location" once we're back in the world after respawning.
      if (pendingTp) {
         if (client.field_1724 != null && client.field_1724.method_5805() && client.field_1724.method_6032() > 0.0F) {
            if (--pendingTpDelay <= 0) {
               sendTpCommand(client);
               pendingTp = false;
            }
         }
         return;
      }

      if (client.field_1724 == null) {
         wasDead = false;
         return;
      }
      boolean alive = client.field_1724.method_5805() && client.field_1724.method_6032() > 0.0F;
      if (alive && config != null && config.misc.enabled && config.misc.deathCoords) {
         // Keep a recent snapshot of the inventory for the "items at death" view: right after taking damage
         // (that's when death can happen) and otherwise only every 5 s. Nothing at all while the module is off.
         float hp = client.field_1724.method_6032();
         boolean hurt = hp < lastHealth;
         lastHealth = hp;
         ++snapTimer;
         if ((hurt && snapTimer >= 20) || snapTimer >= 100) {   // at most once a second while fighting (was every hit tick)
            snapTimer = 0;
            try {
               liveInvSnapshot = KitSerializer.serialize(client.field_1724.method_31548());
            } catch (Throwable ignored) {
            }
         }
      }
      boolean dead = !alive;
      if (dead && !wasDead && config != null && config.misc.enabled && config.misc.deathCoords) {
         deathX = client.field_1724.method_23317();
         deathY = client.field_1724.method_23318();
         deathZ = client.field_1724.method_23321();
         deathDimId = client.field_1724.method_73183().method_27983().method_29177().toString();
         // Prefer a fresh snapshot if items are still present, else the last live snapshot.
         String now = "";
         try {
            now = KitSerializer.serialize(client.field_1724.method_31548());
         } catch (Throwable ignored) {
         }
         deathInvData = hasItems(now) ? now : liveInvSnapshot;
         haveDeath = true;
         reached = false;
         postDeathChat(client);
      }
      wasDead = dead;
   }

   private static boolean hasItems(String snbt) {
      return snbt != null && snbt.contains("\"id\"") || snbt != null && snbt.contains("id:");
   }

   private static String dimName() {
      String path = deathDimId.contains(":") ? deathDimId.substring(deathDimId.indexOf(':') + 1) : deathDimId;
      return switch (path) {
         case "overworld" -> "Overworld";
         case "the_nether" -> "Nether";
         case "the_end" -> "The End";
         default -> path.isEmpty() ? "?" : path;
      };
   }

   private static void postDeathChat(class_310 client) {
      String coords = String.format(Locale.ROOT, "%.0f %.0f %.0f", deathX, deathY, deathZ);
      class_2561 clickable = class_2561.method_43470(coords).method_27694(s -> s
         .method_10977(class_124.field_1060)
         .method_10958(new class_2558.class_10606(coords))
         .method_10949(new net.minecraft.class_2568.class_10613(class_2561.method_43470("Click to copy"))));
      class_2561 msg = TurtChat.prefix()
         .method_10852(class_2561.method_43470("Died at ").method_27692(class_124.field_1080))
         .method_10852(clickable)
         .method_10852(class_2561.method_43470(" in " + dimName()).method_27692(class_124.field_1080));
      client.field_1724.method_7353(msg, false);

      // Second line: the same actions as the death-screen buttons, as clickable chat links. These
      // run our client commands (/turtmod death …) so they work even after the death screen closes.
      class_2561 actions = TurtChat.prefix()
         .method_10852(chatButton("Copy", "/turtmod death copy", "Copy death coordinates", class_124.field_1075))
         .method_10852(class_2561.method_43470("  ").method_27692(class_124.field_1063))
         .method_10852(chatButton("Respawn + TP", "/turtmod death tp", "Respawn and teleport back to where you died", class_124.field_1060))
         .method_10852(class_2561.method_43470("  ").method_27692(class_124.field_1063))
         .method_10852(chatButton("View Items", "/turtmod death items", "Preview the items you had at death", class_124.field_1054));
      client.field_1724.method_7353(actions, false);
   }

   /** A bracketed, clickable "[Label]" chat link that runs a client command when clicked. */
   private static class_2561 chatButton(String label, String command, String hover, class_124 color) {
      return class_2561.method_43470("[" + label + "]").method_27694(s -> s
         .method_10977(color)
         .method_10958(new class_2558.class_10609(command))
         .method_10949(new net.minecraft.class_2568.class_10613(class_2561.method_43470(hover))));
   }

   /** True once a death has been recorded this session — guards the /turtmod death chat commands. */
   public static boolean hasDeath() {
      return haveDeath;
   }

   // ── Death-screen overlay (compact panel, between the score and the Respawn button) ───────────
   public static void render(class_332 ctx, class_310 client, int screenWidth, int screenHeight) {
      TurtModConfig cfg = TurtModClient.getConfig();
      if (cfg == null || !cfg.misc.enabled || !cfg.misc.deathCoords || !haveDeath || client.field_1772 == null) {
         return;
      }
      drawPanel(ctx, client.field_1772, previewText(), screenWidth, screenHeight);
   }

   /** Menu preview: your last death this session, or a sample. "coords|dimension", same as the death screen. */
   public static String previewText() {
      return haveDeath ? String.format(Locale.ROOT, "%.0f, %.0f, %.0f|%s", deathX, deathY, deathZ, dimName()) : "120, 64, -340|Overworld";
   }

   /**
    * One plain line like vanilla's "Score: 0" under it: white label, coords in the score's yellow, dimension in grey,
    * vanilla text shadow, no box. {@code text} is "coords|dimension".
    */
   public static void drawPanel(class_332 ctx, class_327 font, String text, int screenWidth, int screenHeight) {
      int bar = text.indexOf('|');
      String label = "Died at ", coords = bar < 0 ? text : text.substring(0, bar), dim = bar < 0 ? "" : "  (" + text.substring(bar + 1) + ")";
      int w = font.method_1727(label) + font.method_1727(coords) + font.method_1727(dim);
      // vanilla (class_418): score at y 100 (fixed), Respawn button at h/4 + 72 (moves with height). Centre the line
      // in that gap; small windows have no gap, so then it goes to the top edge above the big title.
      int top = 111, bottom = screenHeight / 4 + 72 - 2;
      int y = bottom - top >= 9 ? top + (bottom - top - 9) / 2 : 6;
      int x = (screenWidth - w) / 2;
      ctx.method_51433(font, label, x, y, 0xFFFFFFFF, true);
      x += font.method_1727(label);
      ctx.method_51433(font, coords, x, y, 0xFFFFFF55, true);
      x += font.method_1727(coords);
      ctx.method_51433(font, dim, x, y, 0xFFAAAAAA, true);
   }

   /** Add the death-screen action buttons (called from TurtModClient on the death screen). */
   public static void addDeathScreenButtons(class_310 client, class_437 screen) {
      TurtModConfig cfg = TurtModClient.getConfig();
      if (cfg == null || !cfg.misc.enabled || !cfg.misc.deathCoords || !haveDeath) {
         return;
      }
      int w = 96;
      int gap = 4;
      int totalW = w * 3 + gap * 2;
      int x = (screen.field_22789 - totalW) / 2;
      int y = screen.field_22790 / 4 + 120; // below the vanilla Respawn / Title Screen buttons

      java.util.List<net.minecraft.class_339> buttons = net.fabricmc.fabric.api.client.screen.v1.Screens.getButtons(screen);
      buttons.add(class_4185.method_46430(class_2561.method_43470("Copy Coords"), b -> copyCoords(client))
         .method_46434(x, y, w, 20).method_46431());
      buttons.add(class_4185.method_46430(class_2561.method_43470("Respawn + TP"), b -> respawnAndTp(client))
         .method_46434(x + w + gap, y, w, 20).method_46431());
      buttons.add(class_4185.method_46430(class_2561.method_43470("View Items"), b -> {
         client.method_1507(new KitPreviewScreen(screen, "Items at Death", deathInvData, null));
      }).method_46434(x + (w + gap) * 2, y, w, 20).method_46431());
   }

   // ── Public actions, shared by the death-screen buttons and the /turtmod death chat commands ──

   /** Copy the death coordinates to the clipboard (chat-command entry point). */
   public static void copyCoordsAction() {
      class_310 client = class_310.method_1551();
      if (haveDeath && client != null) {
         copyCoords(client);
         feedback(client, "Copied death coordinates.");
      }
   }

   /** Respawn and teleport back to the death location (chat-command entry point). */
   public static void respawnAndTpAction() {
      class_310 client = class_310.method_1551();
      if (haveDeath && client != null) {
         respawnAndTp(client);
      }
   }

   /** Open the "items at death" preview screen (chat-command entry point). */
   public static void viewItemsAction() {
      class_310 client = class_310.method_1551();
      if (haveDeath && client != null) {
         client.method_1507(new KitPreviewScreen(null, "Items at Death", deathInvData, null));
      }
   }

   private static void feedback(class_310 client, String msg) {
      if (client.field_1724 != null) {
         client.field_1724.method_7353(TurtChat.prefix().method_10852(class_2561.method_43470(msg).method_27692(class_124.field_1080)), false);
      }
   }

   private static void copyCoords(class_310 client) {
      if (client.field_1774 != null) {
         client.field_1774.method_1455(String.format(Locale.ROOT, "%.0f %.0f %.0f", deathX, deathY, deathZ));
      }
   }

   private static void respawnAndTp(class_310 client) {
      if (client.field_1724 != null) {
         client.field_1724.method_7331(); // request respawn
      }
      pendingTp = true;
      pendingTpDelay = 10;
      client.method_1507(null); // close the death screen
   }

   private static void sendTpCommand(class_310 client) {
      if (client.field_1724 == null || client.field_1724.field_3944 == null) {
         return;
      }
      // /execute in <dim> run tp @s x y z — handles cross-dimension. Needs /tp permission.
      String cmd = String.format(Locale.ROOT, "execute in %s run tp @s %.2f %.2f %.2f", deathDimId, deathX, deathY, deathZ);
      client.field_1724.field_3944.method_45730(cmd);
   }

   /** Clears any pending respawn-teleport state (called on disconnect). */
   public static void resetPending() {
      pendingTp = false;
      pendingTpDelay = 0;
   }
}
