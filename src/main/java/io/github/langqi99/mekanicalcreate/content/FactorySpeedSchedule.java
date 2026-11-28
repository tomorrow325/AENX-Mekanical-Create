package io.github.langqi99.aenx_mekanical_create.content;

final class FactorySpeedSchedule {
   private static final long SPEED_DENOMINATOR = 4L;

   private FactorySpeedSchedule() {
   }

   static long workPerTick(int var0) {
      return 4L * (1L + (long)Math.max(0, var0));
   }

   static long workPerOperation(int var0) {
      return saturatedMultiply((long)Math.max(1, var0), 4L);
   }

   static long workToAdvance(long var0, long var2, long var4) {
      return Math.min(Math.max(0L, var4), Math.max(0L, var0 - var2));
   }

   static long operationEnergy(long var0, long var2) {
      return saturatedMultiply(Math.max(1L, var0), Math.max(1L, var2));
   }

   static long scaledEnergyPerTick(long var0, int var2) {
      return saturatedMultiply(Math.max(1L, var0), 1L + (long)Math.max(0, var2));
   }

   private static long saturatedMultiply(long var0, long var2) {
      try {
         return Math.multiplyExact(var0, var2);
      } catch (ArithmeticException var5) {
         return Long.MAX_VALUE;
      }
   }
}
