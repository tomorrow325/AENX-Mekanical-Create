package io.github.langqi99.mekanicalcreate.content;

import com.jerry.mekextras.common.block.attribute.ExtraAttributeTier;
import com.jerry.mekextras.common.block.attribute.ExtraAttributeUpgradeable;
import com.jerry.mekextras.common.tier.ExtraFactoryTier;
import java.util.function.Supplier;
import mekanism.common.block.attribute.Attribute;
import mekanism.common.registration.impl.BlockRegistryObject;

public final class ExtraTierBridge {
    private ExtraTierBridge() {
    }

    public static Attribute tierAttribute(MekanicalFactoryTier tier) {
        ExtraFactoryTier extraTier = switch (tier) {
            case ABSOLUTE -> ExtraFactoryTier.ABSOLUTE;
            case SUPREME -> ExtraFactoryTier.SUPREME;
            case COSMIC -> ExtraFactoryTier.COSMIC;
            case INFINITE -> ExtraFactoryTier.INFINITE;
            default -> throw new IllegalArgumentException("Not an Extras factory tier: " + tier);
        };
        return new ExtraAttributeTier<>(extraTier);
    }

    public static Attribute upgradeable(Supplier<BlockRegistryObject<?, ?>> nextBlock) {
        return new ExtraAttributeUpgradeable(nextBlock);
    }

    public static Attribute ultimateToAbsolute(Supplier<BlockRegistryObject<?, ?>> absoluteBlock) {
        return upgradeable(absoluteBlock);
    }
}
