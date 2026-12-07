package com.turtmod.utils;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import net.fabricmc.loader.api.FabricLoader;

/**
 * Checks Modrinth once per launch (in the background) for a newer TurtMod build for this Minecraft
 * version. Silent when offline or when the project is not published yet.
 */
public final class UpdateChecker {
   private static final String PROJECT = "turtmod";
   private static volatile String latest;

   private UpdateChecker() {
   }

   /** Newer version number if one exists, else null. */
   public static String newerVersion() {
      return latest;
   }

   public static String currentVersion() {
      return FabricLoader.getInstance().getModContainer("turtmod")
         .map(c -> c.getMetadata().getVersion().getFriendlyString()).orElse("0");
   }

   public static void checkAsync() {
      TurtAsync.NET.execute(() -> {
         try {
            String mc = FabricLoader.getInstance().getModContainer("minecraft")
               .map(c -> c.getMetadata().getVersion().getFriendlyString()).orElse("");
            String url = "https://api.modrinth.com/v2/project/" + PROJECT + "/version?loaders="
               + URLEncoder.encode("[\"fabric\"]", StandardCharsets.UTF_8)
               + "&game_versions=" + URLEncoder.encode("[\"" + mc + "\"]", StandardCharsets.UTF_8);
            HttpRequest req = HttpRequest.newBuilder(URI.create(url)).timeout(TurtAsync.REQUEST_TIMEOUT)
               .header("User-Agent", "ItsTZy/turtmod/" + currentVersion()).GET().build();
            HttpResponse<String> res = TurtAsync.HTTP.send(req, HttpResponse.BodyHandlers.ofString());
            if (res.statusCode() != 200) {
               return;
            }
            JsonElement root = JsonParser.parseString(res.body());
            if (!root.isJsonArray()) return;
            JsonArray versions = root.getAsJsonArray();
            if (versions.isEmpty()) return;
            String newest = versions.get(0).getAsJsonObject().get("version_number").getAsString();
            if (compare(base(newest), base(currentVersion())) > 0) {
               latest = base(newest);
               TurtLogger.info("TurtMod update available: " + latest);
            }
         } catch (Exception ignored) {
            // offline / not published: stay quiet
         }
      });
   }

   private static String base(String v) {
      int plus = v.indexOf('+');
      return plus >= 0 ? v.substring(0, plus) : v;
   }

   /** Compares dotted numeric versions ("1.2.10" > "1.2.9"). */
   static int compare(String a, String b) {
      String[] x = a.split("[.-]"), y = b.split("[.-]");
      for (int i = 0; i < Math.max(x.length, y.length); i++) {
         int p = i < x.length ? num(x[i]) : 0, q = i < y.length ? num(y[i]) : 0;
         if (p != q) return Integer.compare(p, q);
      }
      return 0;
   }

   private static int num(String s) {
      try {
         return Integer.parseInt(s.replaceAll("\\D", ""));
      } catch (NumberFormatException e) {
         return 0;
      }
   }
}
