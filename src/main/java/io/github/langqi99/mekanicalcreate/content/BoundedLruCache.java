package io.github.langqi99.aenx_mekanical_create.content;

import java.util.LinkedHashMap;
import java.util.Map;

final class BoundedLruCache<K, V> {
   private final int maximumSize;
   private final LinkedHashMap<K, V> entries = new LinkedHashMap<>(16, 0.75F, true);

   BoundedLruCache(int var1) {
      if (var1 < 1) {
         throw new IllegalArgumentException("maximumSize must be positive");
      } else {
         this.maximumSize = var1;
      }
   }

   V get(K var1) {
      return this.entries.get(var1);
   }

   boolean containsKey(K var1) {
      return this.entries.containsKey(var1);
   }

   void put(K var1, V var2) {
      this.entries.put((K)var1, (V)var2);

      while (this.entries.size() > this.maximumSize) {
         Object var3 = this.entries.keySet().iterator().next();
         this.entries.remove(var3);
      }
   }

   void remove(K var1) {
      this.entries.remove(var1);
   }

   int size() {
      return this.entries.size();
   }

   void clear() {
      this.entries.clear();
   }

   Map<K, V> snapshot() {
      return Map.copyOf(this.entries);
   }
}
