package io.github.langqi99.mekanicalcreate.content;

import mekanism.common.block.attribute.Attribute;

public enum MekanicalFactoryTier implements Attribute {
    SIMULATION(1, 256, 1, 64),
    BASIC(3, 512, 2, 64),
    ADVANCED(5, 1_024, 4, 64),
    ELITE(7, 2_048, 8, 128),
    ULTIMATE(9, 4_096, 16, 256),
    ABSOLUTE(11, 8_192, 32, 512),
    SUPREME(13, 16_384, 64, 1_024),
    COSMIC(15, 32_768, 128, 2_048),
    INFINITE(17, 65_536, 256, 4_096);

    private final int parallelProcessCount;
    private final int baseStressSu;
    private final int energyCapacityMultiplier;
    private final int stackLimit;

    MekanicalFactoryTier(int parallelProcessCount, int baseStressSu,
                         int energyCapacityMultiplier, int stackLimit) {
        this.parallelProcessCount = parallelProcessCount;
        this.baseStressSu = baseStressSu;
        this.energyCapacityMultiplier = energyCapacityMultiplier;
        this.stackLimit = stackLimit;
    }

    public int parallelProcessCount() {
        return parallelProcessCount;
    }

    public int baseStressSu() {
        return baseStressSu;
    }

    public int energyCapacityMultiplier() {
        return energyCapacityMultiplier;
    }

    public int stackLimit() {
        return stackLimit;
    }
}
