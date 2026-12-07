package ch.awae.binfiles;

import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Iterator;
import java.util.NoSuchElementException;

import static org.junit.jupiter.api.Assertions.*;

class BinaryFileSliceIteratorTest {

    @Test
    void testStandardIterator() {
        BinaryFile file = buildFile();

        List<DataSlice> slices = file.slices(64).toList();

        assertEquals(4, slices.size());

        assertEquals(64, slices.get(0).getSize());
        for (int i = 0; i < 64; i++) {
            assertNull(slices.getFirst().getData().get(i), "byte[" + i + "] must be null");
        }

        assertEquals(64, slices.get(1).getSize());
        for (int i = 0; i < 64; i++) {
            assertEquals((byte) i, slices.get(1).getData().get(i), "byte[" + (64 + i) + "] must be " + i);
        }

        assertEquals(64, slices.get(2).getSize());
        for (int i = 0; i < 32; i++) {
            assertEquals((byte) i, slices.get(2).getData().get(i), "byte[" + (128 + i) + "] must be " + i);
        }
        for (int i = 32; i < 42; i++) {
            assertNull(slices.get(2).getData().get(i), "byte[" + (128 + i) + "] must be null");
        }
        assertEquals((byte) 1, slices.get(2).getData().get(42), "byte[170] must be 1");
        assertEquals((byte) 2, slices.get(2).getData().get(43), "byte[171] must be 2");
        for (int i = 44; i < 63; i++) {
            assertNull(slices.get(2).getData().get(i), "byte[" + (128 + i) + "] must be null");
        }
        assertEquals((byte) 3, slices.get(2).getData().get(63), "byte[191] must be 3");

        assertEquals(64, slices.get(3).getSize());
        for (int i = 0; i < 63; i++) {
            assertNull(slices.get(3).getData().get(i), "byte[" + (192 + i) + "] must be null");
        }
        assertEquals((byte) 1, slices.get(3).getData().get(63), "byte[255] must be 1");
    }

    @Test
    void testPartialSliceExhaustionAndEdits() {
        BinaryFile file = new BinaryFile(8);
        file.setByte(1, (byte) 7);
        var projection = file.slices(3);
        Iterator<DataSlice> iterator = projection.iterator();
        DataSlice first = iterator.next();
        file.clearByte(1);
        file.setByte(7, (byte) 9);

        assertEquals((byte) 7, first.getData().get(1));
        assertEquals(3, iterator.next().getStartAddress());
        DataSlice last = iterator.next();
        assertEquals(6, last.getStartAddress());
        assertEquals(2, last.getSize());
        assertEquals((byte) 9, last.getData().get(1));
        assertFalse(iterator.hasNext());
        assertThrows(NoSuchElementException.class, iterator::next);
        assertNull(projection.iterator().next().getData().get(1));
    }

    private static @NotNull BinaryFile buildFile() {
        BinaryFile file = new BinaryFile(256);

        // "block 1" stays empty
        // fill "block 2" completely
        for (int i = 0; i < 64; i++) {
            file.setByte(64 + i, (byte) i);
        }

        // fill "block 3" with 3 disjoint sections
        for (int i = 0; i < 32; i++) {
            file.setByte(128 + i, (byte) i);
        }
        file.setByte(170, (byte) 1);
        file.setByte(171, (byte) 2);
        file.setByte(191, (byte) 3);

        // fill "block 4" at end only
        file.setByte(255, (byte) 1);
        return file;
    }

}
