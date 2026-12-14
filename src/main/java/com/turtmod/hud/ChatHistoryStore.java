package com.turtmod.hud;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.turtmod.TurtModClient;
import com.turtmod.config.TurtModConfig;
import com.turtmod.mixin.client.ChatHudAccessor;
import com.turtmod.utils.TurtLogger;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.class_124;
import net.minecraft.class_2561;
import net.minecraft.class_303;
import net.minecraft.class_310;
import net.minecraft.class_338;

/**
 * Chat Tweaks "Save Chat History" (round 9, ChatTweaks idea, own code): chat lines and the messages you sent
 * (up-arrow history) are kept per account and server in config/turtmod/chat-history/<uuid>/<server>.json. Saved when
 * you leave and when the game closes (written off-thread, atomically); restored on join above a dated divider.
 * Round 12: each line is saved as a full text component (vanilla's text codec as JSON), so colours, hover/click
 * text and chat heads come back exactly. Old plain-string files still load (as grey text). Capped at 500.
 */
public final class ChatHistoryStore {
   private static final int MAX_LINES = 500;
   private static String lastKey;

   /** True while restored lines are re-added (the chat-heads mixin must not add a second head). */
   public static boolean RESTORING;

   private ChatHistoryStore() {
   }

   /** Registry-aware JSON ops when a world is loaded (items/heads in hover text need registries). */
   private static com.mojang.serialization.DynamicOps<com.google.gson.JsonElement> ops(class_310 mc) {
      try {
         if (mc.field_1687 != null) return net.minecraft.class_6903.method_46632(com.mojang.serialization.JsonOps.INSTANCE, mc.field_1687.method_30349());
         if (mc.method_1562() != null) return net.minecraft.class_6903.method_46632(com.mojang.serialization.JsonOps.INSTANCE, mc.method_1562().method_29091());
      } catch (Throwable ignored) {
      }
      return com.mojang.serialization.JsonOps.INSTANCE;
   }

   private static boolean on() {
      TurtModConfig c = TurtModClient.getConfig();
      return c != null && c.misc.enabled && c.hud.chatTweaksEnabled && c.hud.chatSaveHistory;
   }

   private static Path file(class_310 mc) {
      String uuid = String.valueOf(mc.method_1548().method_44717());
      String server = mc.method_1558() != null && mc.method_1558().field_3761 != null ? mc.method_1558().field_3761 : "singleplayer";
      String safe = server.toLowerCase(java.util.Locale.ROOT).replaceAll("[^a-z0-9._-]", "_");
      if (safe.isEmpty() || safe.length() > 80) safe = Integer.toHexString(server.hashCode());
      return FabricLoader.getInstance().getConfigDir().resolve("turtmod").resolve("chat-history").resolve(uuid).resolve(safe + ".json");
   }

   /** Call on join (client thread). */
   public static void onJoin(class_310 mc) {
      if (!on() || mc.field_1705 == null) return;
      try {
         Path f = file(mc);
         lastKey = f.toString();
         if (!Files.exists(f)) return;
         class_338 chat = mc.field_1705.method_1743();
         if (!((ChatHudAccessor) chat).turtmod$messages().isEmpty()) return;   // chat kept from before: don't double it
         JsonObject o = JsonParser.parseString(Files.readString(f, StandardCharsets.UTF_8)).getAsJsonObject();
         for (var s : o.getAsJsonArray("sent")) chat.method_1803(s.getAsString());
         JsonArray lines = o.getAsJsonArray("lines");   // oldest first
         var ops = ops(mc);
         for (var l : lines) {
            class_2561 line = null;
            if (!l.isJsonPrimitive()) {   // round 12+: full component
               line = net.minecraft.class_8824.field_46597.parse(ops, l).result().orElse(null);
            }
            if (line == null) line = class_2561.method_43470(l.isJsonPrimitive() ? l.getAsString() : "").method_27692(class_124.field_1080);
            RESTORING = true;
            try {
               chat.method_1812(line);
            } finally {
               RESTORING = false;
            }
         }
         if (!lines.isEmpty()) {
            String when = o.has("savedAt") ? o.get("savedAt").getAsString() : "";
            chat.method_1812(class_2561.method_43470("— " + when + " —").method_27692(class_124.field_1063));
         }
      } catch (Exception e) {
         TurtLogger.error("Could not restore chat history: " + e);
      }
   }

   /** Call on leave and on game close (client thread): snapshot now, write on a background thread. */
   public static void save(class_310 mc) {
      if (!on() || mc.field_1705 == null) return;
      try {
         Path f = file(mc);
         class_338 chat = mc.field_1705.method_1743();
         List<class_303> msgs = ((ChatHudAccessor) chat).turtmod$messages();
         if (msgs.isEmpty() && Files.exists(f)) return;   // chat already cleared (late disconnect event): keep the saved history
         // only copy references here (fast); turning 500 lines into JSON happens on the save thread, so leaving
         // a server isn't held up by it
         java.util.List<class_2561> texts = new java.util.ArrayList<>();
         for (int i = Math.min(MAX_LINES, msgs.size()) - 1; i >= 0; i--) texts.add(msgs.get(i).comp_893());   // oldest first
         java.util.List<String> sentCopy = new java.util.ArrayList<>(chat.method_1809());
         var ops = ops(mc);
         String savedAt = java.time.LocalDateTime.now().format(java.time.format.DateTimeFormatter.ofPattern("d MMM HH:mm", java.util.Locale.ENGLISH));
         Thread t = new Thread(() -> {
            try {
               JsonObject o = new JsonObject();
               JsonArray lines = new JsonArray();
               for (class_2561 c : texts) {
                  var enc = net.minecraft.class_8824.field_46597.encodeStart(ops, c).result();
                  if (enc.isPresent()) lines.add(enc.get());
                  else lines.add(c.getString());
               }
               JsonArray sent = new JsonArray();
               for (String x : sentCopy) sent.add(x);
               o.add("lines", lines);
               o.add("sent", sent);
               o.addProperty("savedAt", savedAt);
               String json = o.toString();
               synchronized (ChatHistoryStore.class) {   // two saves (disconnect + close) must not share a temp file
                  Files.createDirectories(f.getParent());
                  Path tmp = f.resolveSibling(f.getFileName() + "." + System.nanoTime() + ".tmp");
                  Files.writeString(tmp, json, StandardCharsets.UTF_8);
                  Files.move(tmp, f, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
               }
            } catch (Exception e) {
               TurtLogger.error("Could not save chat history: " + e);
            }
         }, "TurtMod chat history");
         t.setContextClassLoader(ChatHistoryStore.class.getClassLoader());   // game classes on a new thread
         t.setDaemon(false);   // finish the write even while the game is closing
         t.start();
      } catch (Exception e) {
         TurtLogger.error("Could not save chat history: " + e);
      }
   }
}
