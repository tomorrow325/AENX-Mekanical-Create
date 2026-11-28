package io.github.langqi99.aenx_mekanical_create.content;

import java.util.LinkedHashMap;
import java.util.Map.Entry;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;

final class RecipeRoundRobinNbt {
   private static final String ENTRIES = "RecipeRoundRobin";
   private static final String GROUP = "Group";
   private static final String CURSOR = "Cursor";

   private RecipeRoundRobinNbt() {
   }

   static void write(CompoundTag var0, RecipeRoundRobinState var1) {
      ListTag var2 = new ListTag();
      var1.snapshot().entrySet().stream().sorted(Entry.comparingByKey()).forEach(var1x -> {
         CompoundTag var2x = new CompoundTag();
         var2x.putString("Group", var1x.getKey());
         var2x.putLong("Cursor", var1x.getValue());
         var2.add(var2x);
      });
      var0.put("RecipeRoundRobin", var2);
   }

   static void read(CompoundTag var0, RecipeRoundRobinState var1) {
      ListTag var2 = var0.getList("RecipeRoundRobin", 10);
      LinkedHashMap var3 = new LinkedHashMap();

      for (int var4 = 0; var4 < var2.size() && var3.size() < 128; var4++) {
         CompoundTag var5 = var2.getCompound(var4);
         String var6 = var5.getString("Group");
         if (!var6.isEmpty()) {
            var3.put(var6, var5.getLong("Cursor"));
         }
      }

      var1.restore(var3);
   }
}
