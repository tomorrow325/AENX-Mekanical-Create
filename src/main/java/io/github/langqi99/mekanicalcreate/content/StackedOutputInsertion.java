package io.github.langqi99.aenx_mekanical_create.content;

import java.util.List;
import java.util.Objects;
import java.util.function.BiFunction;
import java.util.function.BiPredicate;
import java.util.function.Predicate;

final class StackedOutputInsertion {
   private StackedOutputInsertion() {
   }

   static <S, R> R insert(List<S> var0, R var1, Predicate<R> var2, BiPredicate<S, R> var3, Predicate<S> var4, BiFunction<S, R, R> var5) {
      Object var6 = var1;

      for (Object var8 : var0) {
         if (var2.test(var6)) {
            return (R)var6;
         }

         if (var3.test(var8, var6)) {
            var6 = Objects.requireNonNull(var5.apply(var8, var6));
         }
      }

      for (Object var10 : var0) {
         if (var2.test(var6)) {
            return (R)var6;
         }

         if (var4.test(var10)) {
            var6 = Objects.requireNonNull(var5.apply(var10, var6));
         }
      }

      return (R)var6;
   }
}
