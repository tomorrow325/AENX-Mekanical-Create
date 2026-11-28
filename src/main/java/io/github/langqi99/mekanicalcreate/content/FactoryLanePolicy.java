package io.github.langqi99.aenx_mekanical_create.content;

import java.util.List;
import java.util.function.Predicate;

final class FactoryLanePolicy {
   private FactoryLanePolicy() {
   }

   static int processCount(int var0) {
      return Math.max(1, var0);
   }

   static <T> boolean[] reserveInOrder(List<T> var0, Predicate<T> var1) {
      boolean[] var2 = new boolean[var0.size()];

      for (int var3 = 0; var3 < var0.size(); var3++) {
         var2[var3] = var1.test(var0.get(var3));
      }

      return var2;
   }
}
