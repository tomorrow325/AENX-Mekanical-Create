package io.github.langqi99.aenx_mekanical_create.content;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Function;

final class HighestPriorityRoundRobin {
   private static final String GROUP_SEPARATOR = "\u001f";

   private HighestPriorityRoundRobin() {
   }

   static <T> HighestPriorityRoundRobin.Selection<T> select(List<T> var0, Comparator<T> var1, Function<T, String> var2, RecipeRoundRobinState var3) {
      if (var0.isEmpty()) {
         throw new IllegalArgumentException("Cannot select from an empty candidate list");
      } else {
         Object var4 = null;
         ArrayList var5 = new ArrayList();

         for (Object var7 : var0) {
            if (var4 == null) {
               var4 = var7;
               var5.add(var7);
            } else {
               int var8 = var1.compare(var7, var4);
               if (var8 > 0) {
                  var4 = var7;
                  var5.clear();
                  var5.add(var7);
               } else if (var8 == 0) {
                  var5.add(var7);
               }
            }
         }

         var5.sort(Comparator.comparing(var2));
         if (var5.size() == 1) {
            return new HighestPriorityRoundRobin.Selection<>((T)var5.getFirst(), null, 1);
         } else {
            String var9 = var5.stream().<String>map(var2).reduce((var0x, var1x) -> var0x + "\u001f" + var1x).orElseThrow();
            int var10 = Math.floorMod(var3.cursor(var9), var5.size());
            return new HighestPriorityRoundRobin.Selection<>((T)var5.get(var10), var9, var5.size());
         }
      }
   }

   static record Selection<T>(T value, String group, int optionCount) {
      boolean rotates() {
         return this.group != null;
      }
   }
}
