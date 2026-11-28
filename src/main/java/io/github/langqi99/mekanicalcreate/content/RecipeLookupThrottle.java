package io.github.langqi99.aenx_mekanical_create.content;

final class RecipeLookupThrottle {
   static final int QUIET_TICKS = 1;
   static final int MAX_DEBOUNCE_TICKS = 2;
   private long quietUntil = Long.MIN_VALUE;
   private long deadline = Long.MIN_VALUE;
   private long explicitUntil = Long.MIN_VALUE;

   RecipeLookupThrottle() {
   }

   void inputChanged(long var1) {
      if (this.deadline == Long.MIN_VALUE) {
         this.deadline = var1 + 2L;
      }

      this.quietUntil = var1 + 1L;
   }

   void deferUntil(long var1) {
      this.explicitUntil = Math.max(this.explicitUntil, var1);
   }

   boolean shouldWait(long var1) {
      return this.isExplicitWait(var1) ? true : this.deadline != Long.MIN_VALUE && var1 < this.quietUntil && var1 < this.deadline;
   }

   boolean isExplicitWait(long var1) {
      return var1 < this.explicitUntil;
   }

   void resolved() {
      this.quietUntil = Long.MIN_VALUE;
      this.deadline = Long.MIN_VALUE;
      this.explicitUntil = Long.MIN_VALUE;
   }

   void clear() {
      this.resolved();
   }
}
