package com.turtmod.utils;

/** The last 40 distinct world sounds you heard (newest first), for Mute Sounds' "Pick From Recent Sounds". */
public final class RecentSounds {
   private static final java.util.LinkedHashSet<String> RECENT = new java.util.LinkedHashSet<>();
   private static String last;

   private RecentSounds() {
   }

   public static void add(String id) {
      if (id == null || id.equals(last)) return;   // same sound again: nothing to do (cheap path)
      last = id;
      synchronized (RECENT) {
         RECENT.remove(id);
         RECENT.add(id);
         if (RECENT.size() > 40) RECENT.remove(RECENT.iterator().next());
      }
   }

   public static java.util.List<String> newestFirst() {
      synchronized (RECENT) {
         java.util.List<String> l = new java.util.ArrayList<>(RECENT);
         java.util.Collections.reverse(l);
         return l;
      }
   }
}
