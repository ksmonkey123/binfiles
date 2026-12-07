package ch.awae.binfiles;

import org.junit.jupiter.api.Test;

import java.util.NoSuchElementException;

import static org.junit.jupiter.api.Assertions.*;

class ContentTest {

    @Test
    void testEmptyContentHasNothingSet() {
        Content content = new Content(64);

        for (int i = 0; i < content.getSize(); i++) {
            assertFalse(content.isSet(i));
            assertNull(content.getOrNull(i), "content[" + i + "] must be null");
        }
    }

    @Test
    void testAccessOutOfBounds() {
        Content content = new Content(64);
        assertThrows(IndexOutOfBoundsException.class, () -> content.get(-1));
        assertThrows(IndexOutOfBoundsException.class, () -> content.get(64));
    }

    @Test
    void testSetOutOfBounds() {
        Content content = new Content(64);
        assertThrows(IndexOutOfBoundsException.class, () -> content.set(-1, (byte) 1));
        assertThrows(IndexOutOfBoundsException.class, () -> content.set(64, (byte) 1));
    }

    @Test
    void testSettingData() {
        for (int i = 0; i < 64; i++) {
            Content content = new Content(64);

            content.set(i, (byte) 1);
            assertEquals((byte) 1, content.getOrNull(i), "page[" + i + "] must be 1 after write");
            for (int j = 0; j < 64; j++) {
                if (i == j) continue;
                assertNull(content.getOrNull(j), "content[" + j + "] must still be null, when content[" + i + "] is set");
            }
        }
    }

    @Test
    void testWritesDontCollide() {
        for (int i = 0; i < 64; i++) {
            for (int j = 0; j < 64; j++) {
                if (i == j) continue;
                Content content = new Content(64);
                content.set(i, (byte) 1);
                content.set(j, (byte) 2);
                assertEquals((byte) 1, content.get(i), "content[" + i + "] must be 1 after write");
                assertEquals((byte) 2, content.get(j), "content[" + j + "] must be 2 after write");
            }
        }
    }

    @Test
    void testSecondWriteReplacesValue() {
        Content content = new Content(64);
        content.set(1, (byte) 1);
        content.set(1, (byte) 2);
        assertEquals((byte) 2, content.get(1));
    }

    @Test
    void testClearAndUnsetAccess() {
        Content content = new Content(4);
        content.set(0, (byte) 0);
        content.set(3, (byte) 3);
        content.clear(1, 4);
        assertTrue(content.isSet(0));
        assertEquals((byte) 0, content.get(0));
        assertFalse(content.isSet(3));
        assertThrows(NoSuchElementException.class, () -> content.get(3));
        assertEquals(1, content.currentSize());
        content.clear(0, 1);
        assertEquals(0, content.currentSize());
    }

    @Test
    void testInitBadSize() {
        assertThrows(IllegalArgumentException.class, () -> new Content(-1));
        assertThrows(IllegalArgumentException.class, () -> new Content(0));
        assertThrows(IllegalArgumentException.class, () -> new Content(65537));
    }

}
