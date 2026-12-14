package com.turtmod.visual;

import com.turtmod.TurtModClient;
import com.turtmod.config.TurtModConfig;
import net.minecraft.class_2561;
import net.minecraft.class_310;

/**
 * Nick Hider: swaps YOUR name (and an optional server /nick) for a nickname everywhere text is drawn on your
 * own screen - nametag, tab, chat, scoreboard, boss bars, titles, signs - keeping colors and styles, because it
 * works on each styled piece of text (TextVisitFactory hook). Typing boxes are untouched. Whole-word,
 * case-insensitive matching, so "Bob" never breaks "Bobby". Optional: show your skin as the default skin.
 */
public final class NickHider {
   private NickHider() {
   }

   private static String own() {
      class_310 mc = class_310.method_1551();
      return mc == null || mc.method_1548() == null ? null : mc.method_1548().method_1676();
   }

   public static TurtModConfig active() {
      TurtModConfig c = TurtModClient.getConfig();
      return c != null && c.misc.enabled && c.misc.nickHider ? c : null;
   }

   private static String nick(TurtModConfig c) {
      return c.misc.nickHiderName == null || c.misc.nickHiderName.isBlank() ? "You" : c.misc.nickHiderName;
   }

   private static boolean word(char ch) {
      return Character.isLetterOrDigit(ch) || ch == '_';
   }

   /** Replaces whole-word, case-insensitive matches of {@code name} in {@code s}; returns s itself when none. */
   private static String swap(String s, String name, String nick) {
      if (name == null || name.isEmpty() || s.length() < name.length()) return s;
      StringBuilder out = null;
      int from = 0, n = name.length(), last = s.length() - n;
      for (int i = 0; i <= last; i++) {
         if (!s.regionMatches(true, i, name, 0, n)) continue;
         if (i > 0 && word(s.charAt(i - 1))) continue;
         if (i + n < s.length() && word(s.charAt(i + n))) continue;
         if (out == null) out = new StringBuilder(s.length() + 8);
         out.append(s, from, i).append(nick);
         from = i + n;
         i += n - 1;
      }
      if (out == null) return s;
      return out.append(s, from, s.length()).toString();
   }

   /** Raw text piece (called for every piece of drawn text: must be cheap when there's nothing to do). */
   // The same texts (HUD labels, tab list, chat lines) are drawn every frame: remember each result. Cleared when the
   // nick settings change and once a second (the same rate the online-name table refreshes).
   private static final java.util.concurrent.ConcurrentHashMap<String, String> RESULTS = new java.util.concurrent.ConcurrentHashMap<>();
   private static long resultsAt;
   private static String rNick, rServer;
   private static boolean rOthers;

   public static String replace(String s) {
      TurtModConfig c = active();
      if (c == null || s == null || s.isEmpty()) return s;
      String nick = nick(c);
      String server0 = c.misc.nickHiderServerNick;
      boolean others0 = c.misc.nickHiderOthers;
      long now = System.currentTimeMillis();
      if (!java.util.Objects.equals(nick, rNick) || !java.util.Objects.equals(server0, rServer) || others0 != rOthers
            || RESULTS.size() > 4096 || (others0 && now - resultsAt > 1000 && refreshNames(now))) {
         RESULTS.clear();
         resultsAt = now;
         rNick = nick;
         rServer = server0;
         rOthers = others0;
      }
      String hit = RESULTS.get(s);
      if (hit != null) return hit;
      String out = replaceUncached(c, s, nick);
      RESULTS.put(s, out);
      return out;
   }

   private static String replaceUncached(TurtModConfig c, String s, String nick) {
      String r = swap(s, own(), nick);
      String server = c.misc.nickHiderServerNick;
      if (server != null && !server.isBlank()) r = swap(r, server.trim(), nick);
      if (c.misc.nickHiderOthers) r = others(r);
      return r;
   }

   // "Hide Other Players' Names": every online name -> "Player". One pass over the text with a name lookup,
   // so the cost doesn't grow with the player count. The name table is rebuilt at most once a second.
   private static java.util.Set<String> names = java.util.Set.of();
   private static long namesAt;

   /** Rebuilds the online-name table; true when it changed (so cached results must go). */
   private static boolean refreshNames(long now) {
      resultsAt = now;
      java.util.Set<String> before = names;
      namesAt = 0;
      others("");
      return !before.equals(names);
   }

   private static String others(String s) {
      long now = System.currentTimeMillis();
      if (now - namesAt > 1000) {
         namesAt = now;
         java.util.Set<String> n = new java.util.HashSet<>();
         class_310 mc = class_310.method_1551();
         String me = own();
         if (mc.method_1562() != null) {
            for (net.minecraft.class_640 e : mc.method_1562().method_2880()) {
               String nm = e.method_2966().name();
               if (nm != null && nm.length() >= 3 && !nm.equalsIgnoreCase(me)) n.add(nm.toLowerCase(java.util.Locale.ROOT));
            }
         }
         names = n;
      }
      if (names.isEmpty()) return s;
      StringBuilder out = null;
      int i = 0, len = s.length(), from = 0;
      while (i < len) {
         if (!word(s.charAt(i))) { i++; continue; }
         int j = i;
         while (j < len && word(s.charAt(j))) j++;
         if (j - i >= 3 && names.contains(s.substring(i, j).toLowerCase(java.util.Locale.ROOT))) {
            if (out == null) out = new StringBuilder(len);
            out.append(s, from, i).append("Player");
            from = j;
         }
         i = j;
      }
      return out == null ? s : out.append(s, from, len).toString();
   }

   /** Kept for callers that pass whole Text (the text hook already covers drawing). */
   public static class_2561 apply(class_2561 text) {
      return text;
   }
}
