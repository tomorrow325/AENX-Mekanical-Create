package io.github.langqi99.aenx_mekanical_create.content;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Map.Entry;

final class RecipeRoundRobinState {
   static final int MAX_GROUPS = 128;
   private final LinkedHashMap<String, Long> cursors = new LinkedHashMap<String, Long>(16, 0.75F, true) {
      @Override
      protected boolean removeEldestEntry(Entry<String, Long> var1) {
         return this.size() > 128;
      }
   };

   RecipeRoundRobinState() {
   }

   long cursor(String var1) {
      return this.cursors.getOrDefault(var1, 0L);
   }

   void advance(String var1) {
      this.cursors.compute(var1, (var0, var1x) -> var1x == null ? 1L : var1x + 1L);
   }

   Map<String, Long> snapshot() {
      return Map.copyOf(this.cursors);
   }

   void restore(Map<String, Long> var1) {
      this.cursors.clear();
      var1.entrySet().stream().sorted(Entry.comparingByKey()).limit(128L).forEach(var1x -> this.cursors.put((String)var1x.getKey(), (Long)var1x.getValue()));
   }
}
