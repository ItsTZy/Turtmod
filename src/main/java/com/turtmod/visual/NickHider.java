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
   public static String replace(String s) {
      TurtModConfig c = active();
      if (c == null || s == null || s.isEmpty()) return s;
      String nick = nick(c);
      String r = swap(s, own(), nick);
      String server = c.misc.nickHiderServerNick;
      if (server != null && !server.isBlank()) r = swap(r, server.trim(), nick);
      return r;
   }

   /** Kept for callers that pass whole Text (the text hook already covers drawing). */
   public static class_2561 apply(class_2561 text) {
      return text;
   }
}
