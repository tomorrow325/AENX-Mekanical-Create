package io.github.langqi99.mekanicalcreate.content;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class StackedOutputCapacityTest {
    @Test
    void supportsOversizedStacksAndLeavesFailedReservationsUntouched() {
        var capacity = new StackedOutputCapacity<>(1,
                List.of(new StackedOutputCapacity.Stack<>("product", 200, 256)));

        assertTrue(capacity.tryReserve(List.of(
                new StackedOutputCapacity.Stack<>("product", 56, 256))));
        assertFalse(capacity.tryReserve(List.of(
                new StackedOutputCapacity.Stack<>("product", 1, 256))));
        assertEquals(List.of(new StackedOutputCapacity.Stack<>("product", 256, 256)),
                capacity.snapshot());
    }
}
