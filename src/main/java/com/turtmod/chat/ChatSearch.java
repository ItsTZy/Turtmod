package com.turtmod.chat;

import java.util.Locale;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

/** Shared state of the chat search bar (opened from the chat screen, read by the chat renderer). */
public final class ChatSearch {
   public static boolean open = false;
   public static String text = "";
   public static boolean matchCase = false;
   public static boolean regex = false;
   /** Result of the last filter pass, for the bar color: -1 = nothing typed, 0 = no match, 1 = matches. */
   public static int lastResult = -1;
   /** How many visible chat lines matched in the last frame (shown in the bar). */
   public static int matchCount = 0;
   /** Small options menu opened by right-clicking the search button. */
   public static boolean optionsOpen = false;

   private static String cachedKey;
   private static Pattern cachedPattern;

   private ChatSearch() {
   }

   public static boolean active() {
      return open && !text.isEmpty();
   }

   public static void close() {
      open = false;
      optionsOpen = false;
      text = "";
      lastResult = -1;
      matchCount = 0;
   }

   /** True when {@code line} matches the search (invalid regex matches nothing). */
   public static boolean matches(String line) {
      if (regex) {
         String key = text + "|" + matchCase;
         if (!key.equals(cachedKey)) {
            cachedKey = key;
            try {
               cachedPattern = Pattern.compile(text, matchCase ? 0 : Pattern.CASE_INSENSITIVE);
            } catch (PatternSyntaxException e) {
               cachedPattern = null;
            }
         }
         return cachedPattern != null && cachedPattern.matcher(line).find();
      }
      return matchCase ? line.contains(text) : line.toLowerCase(Locale.ROOT).contains(text.toLowerCase(Locale.ROOT));
   }
}
