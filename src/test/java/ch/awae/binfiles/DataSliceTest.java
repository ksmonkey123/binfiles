package ch.awae.binfiles;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class DataSliceTest {
    @Test
    void testDefensiveCopyAndSparseData() {
        List<Byte> input = new ArrayList<>(Arrays.asList((byte) 1, null, (byte) 3));
        DataSlice slice = new DataSlice(10, input);
        input.set(0, (byte) 9);
        assertEquals(10, slice.getStartAddress());
        assertEquals(3, slice.getSize());
        assertEquals(Arrays.asList((byte) 1, null, (byte) 3), slice.getData());
        assertThrows(UnsupportedOperationException.class, () -> slice.getData().set(0, (byte) 2));
    }

    @Test
    void testInvalidArguments() {
        assertThrows(NullPointerException.class, () -> new DataSlice(0, null));
        assertThrows(IllegalArgumentException.class, () -> new DataSlice(0, List.of()));
        assertThrows(IllegalArgumentException.class, () -> new DataSlice(-1, List.of((byte) 1)));
        assertThrows(IllegalArgumentException.class, () -> new DataSlice(65535, List.of((byte) 1, (byte) 2)));
        assertThrows(IllegalArgumentException.class, () -> new DataSlice(65536, List.of((byte) 1)));
        assertThrows(IllegalArgumentException.class, () -> new DataSlice(Integer.MAX_VALUE, List.of((byte) 1)));
    }

    @Test
    void testLastAddressAndFullAddressSpace() {
        DataSlice last = new DataSlice(65535, List.of((byte) 42));
        assertEquals(65535, last.getStartAddress());
        assertEquals((byte) 42, last.getData().getFirst());
        assertEquals(65536, new DataSlice(0, java.util.Collections.nCopies(65536, null)).getSize());
    }
}