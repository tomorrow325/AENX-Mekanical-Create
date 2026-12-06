package io.github.langqi99.mekanicalcreate.content;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;

import java.util.Arrays;
import org.junit.jupiter.api.Test;

class MekanicalFactoryTierTest {
    @Test
    void tiersMatchSpecificationValues() {
        MekanicalFactoryTier[] tiers = MekanicalFactoryTier.values();

        assertArrayEquals(new int[]{1, 3, 5, 7, 9, 11, 13, 15, 17},
                Arrays.stream(tiers).mapToInt(MekanicalFactoryTier::parallelProcessCount).toArray());
        assertArrayEquals(new int[]{256, 512, 1_024, 2_048, 4_096, 8_192, 16_384, 32_768, 65_536},
                Arrays.stream(tiers).mapToInt(MekanicalFactoryTier::baseStressSu).toArray());
        assertArrayEquals(new int[]{1, 2, 4, 8, 16, 32, 64, 128, 256},
                Arrays.stream(tiers).mapToInt(MekanicalFactoryTier::energyCapacityMultiplier).toArray());
        assertArrayEquals(new int[]{64, 64, 64, 128, 256, 512, 1_024, 2_048, 4_096},
                Arrays.stream(tiers).mapToInt(MekanicalFactoryTier::stackLimit).toArray());
    }
}
