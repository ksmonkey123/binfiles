package ch.awae.binfiles;

import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class BinaryFileTest {

    @Test
    void testExtractionRangeValidation() {
        BinaryFile file = new BinaryFile(8, new byte[]{1, 2});

        assertThrows(IllegalArgumentException.class, () -> file.getFragments(0, 0));
        assertThrows(IllegalArgumentException.class, () -> file.getSlice(0, -1));
        assertThrows(IndexOutOfBoundsException.class, () -> file.getFragments(-1, 1));
        assertThrows(IndexOutOfBoundsException.class, () -> file.getFragments(7, 2));
        assertThrows(IndexOutOfBoundsException.class, () -> file.getSlice(-1, 1));
        assertThrows(IndexOutOfBoundsException.class, () -> file.getSlice(7, 2));
        assertTrue(file.getFragments(7, 1).isEmpty());
        assertNotNull(file.getSlice(7, 1));
    }

    @Test
    void testProjectionStepSizeValidation() {
        BinaryFile file = new BinaryFile(8);
        assertThrows(IllegalArgumentException.class, () -> file.fragments(0));
        assertThrows(IllegalArgumentException.class, () -> file.slices(-1));
        assertNotNull(file.fragments(1));
        assertNotNull(file.slices(1));
    }

    @Test
    void testEditingAndClearingBytes() {
        BinaryFile file = new BinaryFile(8);
        file.setByte(1, (byte) 1);
        file.setByte(6, (byte) 6);
        file.setByte(1, (byte) 2);
        file.setByte(4, (byte) 4);
        assertEquals((byte) 2, file.getByte(1));
        assertEquals(7, file.getCurrentSize());

        file.clearByte(4);
        assertNull(file.getByte(4));
        assertEquals(7, file.getCurrentSize());
        file.clearByte(6);
        assertEquals(2, file.getCurrentSize());
        file.clearByte(6);
        file.clearByte(1);
        assertEquals(0, file.getCurrentSize());
        file.setByte(1, (byte) 3);
        assertEquals((byte) 3, file.getByte(1));
        assertThrows(IndexOutOfBoundsException.class, () -> file.setByte(8, (byte) 1));
        assertThrows(IndexOutOfBoundsException.class, () -> file.clearByte(-1));
    }

    @Test
    void testOverwriteFragmentAndClearRange() {
        BinaryFile file = new BinaryFile(8, new byte[]{1, 2, 3, 4});
        file.setFragment(new DataFragment(2, new byte[]{8, 9, 10}));
        assertEquals((byte) 2, file.getByte(1));
        assertEquals((byte) 8, file.getByte(2));
        assertEquals((byte) 10, file.getByte(4));
        assertEquals(5, file.getCurrentSize());
        assertThrows(IndexOutOfBoundsException.class,
                () -> file.setFragment(new DataFragment(7, new byte[]{5, 6})));
        assertNull(file.getByte(7));
        file.clear(2, 3);
        assertEquals(2, file.getCurrentSize());
        assertNull(file.getByte(2));
        assertThrows(IndexOutOfBoundsException.class, () -> file.clear(7, 2));
        assertThrows(IllegalArgumentException.class, () -> file.clear(0, 0));
        file.clear();
        assertEquals(0, file.getCurrentSize());
        assertNull(file.getByte(0));
    }

    @Test
    void testInvalidEditsLeaveFileUnchanged() {
        BinaryFile file = new BinaryFile(8);
        file.setByte(7, (byte) 42);

        assertThrows(NullPointerException.class, () -> file.setFragment(null));
        assertThrows(IndexOutOfBoundsException.class,
                () -> file.setFragment(new DataFragment(7, new byte[]{5, 6})));
        assertThrows(IndexOutOfBoundsException.class,
                () -> file.setFragment(new DataFragment(8, new byte[]{5})));
        assertThrows(IndexOutOfBoundsException.class, () -> file.clear(-1, 1));
        assertThrows(IndexOutOfBoundsException.class, () -> file.clear(8, 1));
        assertThrows(IndexOutOfBoundsException.class, () -> file.clear(1, Integer.MAX_VALUE));
        assertThrows(IllegalArgumentException.class, () -> file.clear(0, -1));
        assertThrows(IndexOutOfBoundsException.class, () -> file.setByte(-1, (byte) 1));
        assertThrows(IndexOutOfBoundsException.class, () -> file.clearByte(8));
        assertEquals((byte) 42, file.getByte(7));
        assertEquals(8, file.getCurrentSize());
    }

    @Test
    void testClearRangePreservesDataOutsideRange() {
        BinaryFile file = new BinaryFile(8, new byte[]{1, 2, 3, 4, 5, 6, 7, 8});
        file.clear(2, 3);
        assertEquals((byte) 2, file.getByte(1));
        for (int i = 2; i < 5; i++) {
            assertNull(file.getByte(i));
        }
        assertEquals((byte) 6, file.getByte(5));
        assertEquals(8, file.getCurrentSize());
        file.clear(5, 3);
        assertEquals(2, file.getCurrentSize());
        file.setByte(7, (byte) 0);
        assertEquals((byte) 0, file.getByte(7));
        assertEquals(8, file.getCurrentSize());
    }

    @Test
    void testEmptyFileCreation() {
        BinaryFile file = new BinaryFile();
        assertEquals(0, file.getCurrentSize());
        for (int i = 0; i < 65536; i++) {
            assertNull(file.getByte(i), "file[" + i + "] must be null");
        }
    }

    @Test
    void testAddingFragments() {
        BinaryFile file = new BinaryFile();

        DataFragment fragment = new DataFragment(100, new byte[]{12, 13, 14, 15});
        file.setFragment(fragment);

        assertEquals((byte) 12, file.getByte(100));
        assertEquals((byte) 13, file.getByte(101));
        assertEquals((byte) 14, file.getByte(102));
        assertEquals((byte) 15, file.getByte(103));

        for (int i = 0; i < 65536; i++) {
            if (i >= 100 && i < 104) continue;
            assertNull(file.getByte(i), "file[" + i + "] must be null");
        }
    }

    @Test
    void testAddingCollidingFragments() {
        BinaryFile file = new BinaryFile();

        DataFragment fragment1 = new DataFragment(100, new byte[]{12, 13, 14, 15});
        DataFragment fragment2 = new DataFragment(102, new byte[]{12, 13, 14, 15});
        file.setFragment(fragment1);
        file.setFragment(fragment2);
        assertEquals((byte) 12, file.getByte(102));
        assertEquals((byte) 15, file.getByte(105));
        assertEquals(106, file.getCurrentSize());
        file.setByte(102, (byte) 42);
        assertEquals((byte) 42, file.getByte(102));

        BinaryFile constructed = new BinaryFile(List.of(fragment1, fragment2));
        assertEquals((byte) 12, constructed.getByte(102));
        assertEquals((byte) 15, constructed.getByte(105));
        assertEquals(106, constructed.getCurrentSize());
    }

    @Test
    void testAddingNonCollidingFragments() {
        BinaryFile file = new BinaryFile();

        DataFragment fragment1 = new DataFragment(100, new byte[]{12, 13, 14, 15});
        DataFragment fragment2 = new DataFragment(104, new byte[]{22, 23, 24, 25});
        file.setFragment(fragment1);
        file.setFragment(fragment2);

        assertEquals(108, file.getCurrentSize());
        assertEquals((byte) 12, file.getByte(100));
        assertEquals((byte) 13, file.getByte(101));
        assertEquals((byte) 14, file.getByte(102));
        assertEquals((byte) 15, file.getByte(103));
        assertEquals((byte) 22, file.getByte(104));
        assertEquals((byte) 23, file.getByte(105));
        assertEquals((byte) 24, file.getByte(106));
        assertEquals((byte) 25, file.getByte(107));
    }

    @Test
    void testFragmentConstructor() {
        DataFragment fragment1 = new DataFragment(100, new byte[]{12, 13, 14, 15});
        DataFragment fragment2 = new DataFragment(104, new byte[]{22, 23, 24, 25});

        BinaryFile file = new BinaryFile(List.of(fragment1, fragment2));
        assertEquals(108, file.getCurrentSize());

        BinaryFile file2 = new BinaryFile();
        file2.setFragment(fragment2);
        file2.setFragment(fragment1);

        for (int i = 0; i < 65536; i++) {
            assertEquals(file.getByte(i), file2.getByte(i), "files must be identical at position " + i);
        }

    }

    @Test
    void testEmptyFragmentExtraction() {
        BinaryFile file = new BinaryFile();

        List<@NotNull DataFragment> fragments = file.getFragments(32, 64);
        assertNotNull(fragments);
        assertEquals(0, fragments.size());
    }

    @Test
    void testDenseFragmentExtraction() {
        DataFragment fragment1 = new DataFragment(100, new byte[]{12, 13, 14, 15});
        DataFragment fragment2 = new DataFragment(104, new byte[]{22, 23, 24, 25});

        BinaryFile file = new BinaryFile(List.of(fragment1, fragment2));

        List<@NotNull DataFragment> fragments = file.getFragments(102, 4);
        assertNotNull(fragments);
        assertEquals(1, fragments.size());

        DataFragment fragment = fragments.getFirst();
        assertEquals(102, fragment.getPosition());
        byte[] data = fragment.getData();
        assertEquals(4, data.length);

        assertEquals(14, data[0]);
        assertEquals(15, data[1]);
        assertEquals(22, data[2]);
        assertEquals(23, data[3]);
    }

    @Test
    void testSparseFragmentExtraction() {
        DataFragment fragment1 = new DataFragment(100, new byte[]{12, 13, 14, 15});
        DataFragment fragment2 = new DataFragment(105, new byte[]{23, 24, 25});

        BinaryFile file = new BinaryFile(List.of(fragment1, fragment2));

        List<@NotNull DataFragment> fragments = file.getFragments(102, 4);
        assertNotNull(fragments);
        assertEquals(2, fragments.size());

        DataFragment f1 = fragments.getFirst();
        assertEquals(102, f1.getPosition());
        byte[] d1 = f1.getData();
        assertEquals(2, d1.length);
        assertEquals(14, d1[0]);
        assertEquals(15, d1[1]);

        DataFragment f2 = fragments.get(1);
        assertEquals(105, f2.getPosition());
        byte[] d2 = f2.getData();
        assertEquals(1, d2.length);
        assertEquals(23, d2[0]);
    }

    @Test
    void testFileFromByteArray() {
        byte[] bytes = {1, 2, 3, 4};

        BinaryFile file = new BinaryFile(bytes);

        assertEquals(4, file.getCurrentSize());
        assertEquals(4, file.getSizeLimit());

        for (int i = 0; i < bytes.length; i++) {
            assertEquals(bytes[i], file.getByte(i));
        }
    }

    @Test
    void testFileFromByteArrayLargerLimit() {
        byte[] bytes = {1, 2, 3, 4};

        BinaryFile file = new BinaryFile(8, bytes);

        assertEquals(4, file.getCurrentSize());
        assertEquals(8, file.getSizeLimit());

        assertEquals((byte) 1, file.getByte(0));
        assertEquals((byte) 2, file.getByte(1));
        assertEquals((byte) 3, file.getByte(2));
        assertEquals((byte) 4, file.getByte(3));
        assertNull(file.getByte(4));
        assertNull(file.getByte(5));
        assertNull(file.getByte(6));
        assertNull(file.getByte(7));
    }

    @Test
    void testFileFromByteArraySmallerLimit() {
        byte[] bytes = {1, 2, 3, 4};

        assertThrows(IndexOutOfBoundsException.class, () -> new BinaryFile(3, bytes));
    }

}
