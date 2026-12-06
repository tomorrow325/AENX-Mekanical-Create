package io.github.langqi99.mekanicalcreate.content;

import mekanism.api.AutomationType;
import mekanism.api.IContentsListener;
import mekanism.api.functions.ConstantPredicates;
import mekanism.common.inventory.container.slot.ContainerSlotType;
import mekanism.common.inventory.slot.BasicInventorySlot;
import net.minecraft.world.item.ItemStack;

public final class TieredOutputInventorySlot extends BasicInventorySlot {
    private final int stackLimit;

    public TieredOutputInventorySlot(int stackLimit, IContentsListener listener, int x, int y) {
        super(ConstantPredicates.alwaysTrueBi(), ConstantPredicates.internalOnly(),
                ConstantPredicates.alwaysTrue(), listener, x, y);
        if (stackLimit < 1) {
            throw new IllegalArgumentException("Stack limit must be positive");
        }
        this.stackLimit = stackLimit;
        obeyStackLimit = false;
        setSlotType(ContainerSlotType.OUTPUT);
    }

    @Override
    public int getLimit(ItemStack stack) {
        return stackLimit;
    }
}
