package com.turtmod.ui.kit;

import com.google.gson.Gson;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.Collection;
import java.util.Map;

/**
 * Cancel / Save for editors that apply changes live: remembers a config section as JSON when the editor opens,
 * tells whether it changed since, and can put every field back (Cancel). Collections and nested objects held in
 * final fields are refilled in place, so other code holding those references keeps working.
 */
public final class EditSession {
   private static final Gson GSON = new Gson();
   private final Object target;
   private String base;
   private String lastJson;
   private long checkedAt;

   /** For a map section (e.g. the gradients map): {@code type} is its full generic type, for reading it back. */
   private java.lang.reflect.Type mapType;

   public EditSession(java.util.Map<?, ?> map, java.lang.reflect.Type type) {
      this((Object) map);
      this.mapType = type;
   }

   public EditSession(Object target) {
      this.target = target;
      this.base = GSON.toJson(target);
      this.lastJson = this.base;
   }

   /** True when the section differs from when the editor opened (or was last saved). Checked 4x a second. */
   public boolean dirty() {
      long now = System.currentTimeMillis();
      if (now - this.checkedAt > 250) {
         this.checkedAt = now;
         this.lastJson = GSON.toJson(this.target);
      }
      return !this.lastJson.equals(this.base);
   }

   /** Keep the current values as the new baseline. */
   public void saved() {
      this.base = GSON.toJson(this.target);
      this.lastJson = this.base;
   }

   /** Put every field back to the baseline. */
   @SuppressWarnings({"unchecked", "rawtypes"})
   public void revert() {
      if (this.mapType != null && this.target instanceof java.util.Map m) {
         m.clear();
         m.putAll((java.util.Map) GSON.fromJson(this.base, this.mapType));
         this.lastJson = this.base;
         return;
      }
      Object old = GSON.fromJson(this.base, this.target.getClass());
      copyInto(this.target, old);
      this.lastJson = this.base;
   }

   @SuppressWarnings({"unchecked", "rawtypes"})
   private static void copyInto(Object dst, Object src) {
      for (Class<?> c = dst.getClass(); c != null && c != Object.class; c = c.getSuperclass()) {
         for (Field f : c.getDeclaredFields()) {
            int mod = f.getModifiers();
            if (Modifier.isStatic(mod) || Modifier.isTransient(mod)) continue;
            try {
               f.setAccessible(true);
               Object v = f.get(src);
               if (!Modifier.isFinal(mod)) {
                  f.set(dst, v);
                  continue;
               }
               Object cur = f.get(dst);
               if (cur instanceof Collection col && v instanceof Collection nv) {
                  col.clear();
                  col.addAll(nv);
               } else if (cur instanceof Map map && v instanceof Map nv) {
                  map.clear();
                  map.putAll(nv);
               } else if (cur != null && v != null && !f.getType().isPrimitive() && !(cur instanceof String)) {
                  copyInto(cur, v);
               }
            } catch (ReflectiveOperationException | RuntimeException ignored) {
            }
         }
      }
   }
}
