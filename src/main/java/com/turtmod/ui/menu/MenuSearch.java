package com.turtmod.ui.menu;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Ranked menu search (round 9). A light, library-free take on "smart search": normalise text, split camelCase and
 * glued words, a tiny stemmer, stop words, a hand-made synonym table and bounded typo tolerance. Each module gets
 * a score; the best setting match is remembered so the menu can jump straight to it.
 *
 * Points: title exact 10, title prefix 7, title contains 5, tag/synonym 6, description 3, setting 4, fuzzy x0.6;
 * +8 when the title starts with the whole query. A module is kept when at least 60% of the query words match.
 */
public final class MenuSearch {
   private MenuSearch() {
   }

   public record Result(float score, String setting) {
   }

   private static final Set<String> STOP = Set.of("a", "an", "the", "to", "of", "for", "and", "or", "my", "i", "me", "mod",
      "that", "makes", "make", "which", "with", "in", "on", "it", "is", "how", "do", "can", "show", "shows", "thing", "setting", "settings");

   /** Synonym groups: typing any word of a group also searches the others. */
   private static final String[][] SYN = {
      {"bright", "fullbright", "gamma", "night", "vision", "dark", "see", "light"},
      {"lag", "fps", "performance", "perf", "fast", "smooth", "frame", "frames"},
      {"pvp", "combat", "fight", "fighting", "duel"},
      {"red", "hurt", "hit", "damage", "color", "colour", "flash"},
      {"zoom", "optifine", "spyglass", "magnify"},
      {"crosshair", "aim", "reticle", "cursor"},
      {"keystroke", "keys", "wasd", "cps", "clicks", "click"},
      {"ping", "latency", "ms", "connection"},
      {"armor", "armour", "durability", "helmet", "chestplate"},
      {"potion", "effect", "effects", "buff"},
      {"totem", "pop", "pops", "undying"},
      {"hitbox", "hitboxes", "box", "f3b"},
      {"fog", "water", "lava", "nether", "distance"},
      {"fire", "burning", "flame", "onfire"},
      {"chat", "message", "messages", "text"},
      {"skin", "cape", "cosmetic", "wardrobe"},
      {"coords", "coordinates", "xyz", "position", "location"},
      {"f3", "debug", "clean"},
      {"sprint", "toggle", "run", "running"},
      {"shield", "block", "blocking"},
      {"outline", "selection", "block", "highlight"},
      {"particle", "particles", "crit", "crits", "sharpness", "enchant"},
      {"sound", "sounds", "audio", "volume", "mute", "music"},
      {"lyrics", "song", "spotify", "media", "player", "music"},
      {"hud", "overlay", "gui", "editor", "move"},
      {"tnt", "explosion", "fuse", "timer"},
      {"scoreboard", "sidebar", "score"},
      {"title", "subtitle", "actionbar"},
      {"boss", "bossbar", "bar", "health"},
      {"health", "hearts", "hp", "life"},
      {"hunger", "food", "saturation", "eat"},
      {"inventory", "inv", "items", "slots"},
      {"discord", "rpc", "presence", "status"},
      {"screenshot", "screenshots", "picture", "capture", "photo"},
      {"time", "clock", "day", "night"},
      {"weather", "rain", "snow"},
      {"elytra", "fly", "flying", "glide"},
      {"bow", "arrow", "boost", "arrows"},
      {"mace", "smash", "fall"},
      {"freelook", "perspective", "look", "camera", "360"},
      {"theme", "colors", "colours", "accent", "style", "look"},
      {"nick", "nickname", "name", "hide", "streamer"},
      {"kit", "kits", "loadout"},
      {"keybind", "keybinds", "hotkey", "hotkeys", "bind", "binds", "controls"},
      {"world", "grass", "leaves", "foliage", "sky", "recolor", "recolour"},
      {"cooldown", "cooldowns", "pearl", "enderpearl", "gapple"},
      {"reach", "range"},
      {"view", "bobbing", "bob", "shake"},
   };

   private static final Map<String, Set<String>> SYN_MAP = new HashMap<>();

   static {
      for (String[] g : SYN) {
         for (String w : g) {
            Set<String> s = SYN_MAP.computeIfAbsent(stem(w), k -> new HashSet<>());
            for (String o : g) s.add(stem(o));
         }
      }
   }

   // ------------------------------------------------------------------ text helpers

   /** Lower-cases, splits camelCase / digits / punctuation, drops stop words, stems. */
   public static List<String> words(String s) {
      List<String> out = new ArrayList<>();
      if (s == null) return out;
      StringBuilder cur = new StringBuilder();
      char prev = 0;
      for (int i = 0; i <= s.length(); i++) {
         char c = i < s.length() ? s.charAt(i) : ' ';
         boolean split = !Character.isLetterOrDigit(c)
            || (Character.isUpperCase(c) && Character.isLowerCase(prev))
            || (Character.isDigit(c) != Character.isDigit(prev) && cur.length() > 0 && Character.isLetterOrDigit(prev));
         if (split && cur.length() > 0) {
            String w = cur.toString().toLowerCase(Locale.ROOT), st = stem(w);
            if (!STOP.contains(w) && !STOP.contains(st)) out.add(st);
            cur.setLength(0);
         }
         if (Character.isLetterOrDigit(c)) cur.append(c);
         prev = c;
      }
      return out;
   }

   /** Very small English stemmer: brighter -> bright, colours -> colour, effects -> effect, showing -> show. */
   static String stem(String w) {
      if (w.length() > 5 && w.endsWith("ing")) return w.substring(0, w.length() - 3);
      if (w.length() > 5 && w.endsWith("ness")) return w.substring(0, w.length() - 4);
      if (w.length() > 4 && w.endsWith("er") && !w.endsWith("eer")) return w.substring(0, w.length() - 2);
      if (w.length() > 4 && w.endsWith("ies")) return w.substring(0, w.length() - 3) + "y";
      if (w.length() > 3 && w.endsWith("es") && (w.endsWith("shes") || w.endsWith("ches") || w.endsWith("xes"))) return w.substring(0, w.length() - 2);
      if (w.length() > 3 && w.endsWith("s") && !w.endsWith("ss")) return w.substring(0, w.length() - 1);
      return w;
   }

   /** Levenshtein distance, giving up (returns max+1) once it is clearly over {@code max}. */
   static int lev(String a, String b, int max) {
      if (Math.abs(a.length() - b.length()) > max) return max + 1;
      int[] prev = new int[b.length() + 1], cur = new int[b.length() + 1];
      for (int j = 0; j <= b.length(); j++) prev[j] = j;
      for (int i = 1; i <= a.length(); i++) {
         cur[0] = i;
         int rowMin = cur[0];
         for (int j = 1; j <= b.length(); j++) {
            int cost = a.charAt(i - 1) == b.charAt(j - 1) ? 0 : 1;
            cur[j] = Math.min(Math.min(cur[j - 1] + 1, prev[j] + 1), prev[j - 1] + cost);
            rowMin = Math.min(rowMin, cur[j]);
         }
         if (rowMin > max) return max + 1;
         int[] t = prev; prev = cur; cur = t;
      }
      return prev[b.length()];
   }

   /** How well one query word matches a word list: 1 exact, 0.85 prefix, 0.7 inside a glued word, 0.6 one typo. */
   private static float wordHit(String q, List<String> words, String glued) {
      float best = 0;
      for (String w : words) {
         if (w.equals(q)) return 1f;
         if (w.startsWith(q) && q.length() >= 2) best = Math.max(best, 0.85f);
         else if (q.length() >= 3 && w.length() >= 3) {
            int max = q.length() >= 7 ? 2 : 1;
            // a typo anywhere, or a typo inside the start of a longer word ("zom" -> "zoom")
            if (lev(q, w, max) <= max || (w.length() > q.length() && lev(q, w.substring(0, Math.min(w.length(), q.length() + 1)), max) <= max)) {
               best = Math.max(best, 0.6f);
            }
         }
      }
      if (best < 0.7f && q.length() >= 3 && glued.contains(q)) best = 0.7f;   // "hitcolor" contains "color"
      return best;
   }

   // ------------------------------------------------------------------ scoring

   /** A searchable field: its words plus a glued form ("hit color" -> "hitcolor"). */
   private record Field(List<String> words, String glued) {
      static Field of(String s) {
         List<String> w = MenuSearch.words(s);
         return new Field(w, String.join("", w) + "|" + (s == null ? "" : s.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]", "")));
      }
   }

   /** One module's index, built once (names never change while the game runs). */
   public static final class Entry {
      final Field title, name, desc;
      final List<String> settings = new ArrayList<>();
      final List<Field> settingFields = new ArrayList<>();
      final String titleLower;

      public Entry(String title, String name, String desc, List<String> settingNames) {
         this.title = Field.of(title);
         this.name = Field.of(name);
         this.desc = Field.of(desc);
         this.titleLower = title == null ? "" : title.toLowerCase(Locale.ROOT);
         for (String s : settingNames) {
            this.settings.add(s);
            this.settingFields.add(Field.of(s));
         }
      }
   }

   /** Scores a module for a query, or null when it doesn't match well enough. */
   public static Result score(Entry e, String query) {
      String rawQ = query.trim().toLowerCase(Locale.ROOT);
      if (rawQ.isEmpty()) return null;
      List<String> qw = words(rawQ);
      if (qw.isEmpty()) qw = List.of(rawQ);
      float total = 0;
      int matched = 0;
      float ownBest = 0, settingBest = 0;   // summed over words: module text vs its best setting
      float[] settingScore = new float[e.settings.size()];
      for (String q : qw) {
         float best = 0, wordSetting = 0;
         float t = wordHit(q, e.title.words(), e.title.glued());
         if (t > 0) best = Math.max(best, t >= 1f ? 10 : t >= 0.85f ? 7 : t >= 0.7f ? 5 : 10 * 0.6f);
         float n = wordHit(q, e.name.words(), e.name.glued());
         if (n > 0) best = Math.max(best, (n >= 1f ? 9 : n >= 0.85f ? 6 : 4) * (n < 0.7f ? 0.6f : 1f));
         float d = wordHit(q, e.desc.words(), e.desc.glued());
         if (d > 0) best = Math.max(best, 3 * (d < 0.7f ? 0.6f : 1f));
         // synonyms count as tags
         float own = Math.max(t >= 1f ? 10 : t >= 0.85f ? 7 : t >= 0.7f ? 5 : t > 0 ? 6 : 0, n > 0 ? 4 : 0);   // literal title/name hit
         Set<String> syn = SYN_MAP.get(q);
         if (syn != null) {
            for (String s : syn) {
               if (s.equals(q)) continue;
               if (e.title.words().contains(s) || e.name.words().contains(s)) { best = Math.max(best, 6); own = Math.max(own, 3); break; }
               if (e.desc.words().contains(s)) best = Math.max(best, 2.5f);
            }
         }
         for (int i = 0; i < e.settingFields.size(); i++) {
            Field sf = e.settingFields.get(i);
            float s = wordHit(q, sf.words(), sf.glued());
            if (s <= 0 && syn != null) {
               for (String w : syn) if (sf.words().contains(w)) { s = 0.7f; break; }
            }
            if (s > 0) {
               float pts = 4 * (s < 0.7f ? 0.6f : s);
               settingScore[i] += pts;
               wordSetting = Math.max(wordSetting, pts);
            }
         }
         ownBest += own;
         settingBest += wordSetting;
         best = Math.max(best, wordSetting);
         if (best >= 3) matched++;   // weak hits (a synonym somewhere in a description) don't count on their own
         total += best;
      }
      if (matched < Math.ceil(qw.size() * 0.6)) return null;
      if (e.titleLower.startsWith(rawQ)) total += 8 * qw.size();   // divided by the word count below
      // which setting matched best (only reported when it beat the module's own text)
      String via = "";
      float bestSetting = 0;
      for (int i = 0; i < settingScore.length; i++) {
         if (settingScore[i] > bestSetting) { bestSetting = settingScore[i]; via = e.settings.get(i); }
      }
      if (ownBest >= settingBest) via = "";   // the module itself is the better answer
      return new Result(total / Math.max(1, qw.size()), via);
   }
}
