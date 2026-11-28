package io.github.langqi99.aenx_mekanical_create.content;

final class CreateSifterIds {
   static final String NAMESPACE = "createsifter";

   private CreateSifterIds() {
   }

   static boolean isSifterModule(String var0, String var1) {
      return "createsifter".equals(var0) && ("sifter".equals(var1) || "brass_sifter".equals(var1));
   }

   static boolean isSiftingRecipeType(String var0, String var1) {
      return "createsifter".equals(var0) && ("sifting_type".equals(var1) || "sifting".equals(var1));
   }
}
