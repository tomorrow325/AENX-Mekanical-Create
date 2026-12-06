package io.github.langqi99.mekanicalcreate.content;

import mekanism.api.IContentsListener;
import mekanism.api.functions.ConstantPredicates;
import mekanism.common.inventory.slot.InputInventorySlot;
import net.minecraft.world.item.ItemStack;

public final class TieredInputInventorySlot extends InputInventorySlot {
    private final int stackLimit;

    public TieredInputInventorySlot(int stackLimit, IContentsListener listener, int x, int y) {
        super(ConstantPredicates.alwaysTrue(), ConstantPredicates.alwaysTrue(), listener, x, y);
        if (stackLimit < 1) {
            throw new IllegalArgumentException("Stack limit must be positive");
        }
        this.stackLimit = stackLimit;
        obeyStackLimit = false;
    }

    @Override
    public int getLimit(ItemStack stack) {
        return stackLimit;
    }
}
