package com.turtmod.utils;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.class_2960;

/**
 * Fast "is this id in the user's list" check for hot paths (every particle spawn / every sound).
 * The config keeps ids as a List of strings; this keeps a HashSet of parsed ids and only rebuilds it when
 * the list object or its size changes, or at most once a second (edits that keep the size).
 */
public final class IdSet {
   private List<String> source;
   private int size = -1;
   private long builtAt;
   private Set<class_2960> ids = new HashSet<>();

   private int builtVersion = -1;

   public boolean contains(List<String> list, class_2960 id) {
      if (list == null || list.isEmpty() || id == null) return false;
      int ver = com.turtmod.utils.Hot.version;
      if (list != this.source || list.size() != this.size || ver != this.builtVersion) {
         Set<class_2960> next = new HashSet<>();
         for (String s : list) {
            class_2960 parsed = s == null ? null : class_2960.method_12829(s);
            if (parsed != null) next.add(parsed);
         }
         this.ids = next;
         this.source = list;
         this.size = list.size();
         this.builtVersion = ver;
      }
      return this.ids.contains(id);
   }
}
