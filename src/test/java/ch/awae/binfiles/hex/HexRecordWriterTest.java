package ch.awae.binfiles.hex;

import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class HexRecordWriterTest {

    @Test
    void testCloseFlushesAndClosesStream() throws IOException {
        ByteArrayOutputStream stream = spy(new ByteArrayOutputStream());
        HexRecordWriter writer = new HexRecordWriter(stream);
        writer.write(new HexRecord(1, 0, new byte[0]));
        writer.close();

        assertEquals(":00000001FF\n", stream.toString(StandardCharsets.US_ASCII));
        var order = inOrder(stream);
        order.verify(stream).flush();
        order.verify(stream).close();
    }

    @Test
    void testWritingSingleRecord() throws IOException {
        ByteArrayOutputStream stream = new ByteArrayOutputStream();
        HexRecordWriter writer = new HexRecordWriter(stream, new byte[0]);
        HexRecord rec = new HexRecord(0, 0x1234, new byte[]{1, 2, 3, 4, 5, 6, 7, 8});
        writer.write(rec);
        String string = new String(stream.toByteArray());

        assertEquals(":0812340001020304050607088E", string);
    }

    @Test
    void testWritingSingleRecordWithLineBreak() throws IOException {
        ByteArrayOutputStream stream = new ByteArrayOutputStream();
        HexRecordWriter writer = new HexRecordWriter(stream);
        HexRecord rec = new HexRecord(0, 0x1234, new byte[]{1, 2, 3, 4, 5, 6, 7, 8});
        writer.write(rec);
        String string = new String(stream.toByteArray());

        assertEquals(":0812340001020304050607088E\n", string);
    }

    @Test
    void testWritingSingleRecordWithCustomString() throws IOException {
        ByteArrayOutputStream stream = new ByteArrayOutputStream();
        HexRecordWriter writer = new HexRecordWriter(stream, "myseparator");
        HexRecord rec = new HexRecord(0, 0x1234, new byte[]{1, 2, 3, 4, 5, 6, 7, 8});
        writer.write(rec);
        String string = new String(stream.toByteArray());

        assertEquals(":0812340001020304050607088Emyseparator", string);
    }

    @Test
    void testWritingSingleRecordWithCustomBytes() throws IOException {
        ByteArrayOutputStream stream = new ByteArrayOutputStream();
        HexRecordWriter writer = new HexRecordWriter(stream, new byte[] {40, 41});
        HexRecord rec = new HexRecord(0, 0x1234, new byte[]{1, 2, 3, 4, 5, 6, 7, 8});
        writer.write(rec);
        String string = new String(stream.toByteArray());

        assertEquals(":0812340001020304050607088E()", string);
    }

    @Test
    void testAbsentAndInvalidSeparators() throws IOException {
        HexRecord record = new HexRecord(1, 0, new byte[0]);
        for (String separator : new String[]{null, ""}) {
            ByteArrayOutputStream stream = new ByteArrayOutputStream();
            new HexRecordWriter(stream, separator).write(record);
            assertEquals(":00000001FF", stream.toString(StandardCharsets.US_ASCII));
        }
        ByteArrayOutputStream stream = new ByteArrayOutputStream();
        new HexRecordWriter(stream, (byte[]) null).write(record);
        assertEquals(":00000001FF", stream.toString(StandardCharsets.US_ASCII));
        assertThrows(IllegalArgumentException.class, () -> new HexRecordWriter(stream, "a:b"));
        assertThrows(IllegalArgumentException.class, () -> new HexRecordWriter(stream, new byte[]{'a', ':'}));
        assertThrows(NullPointerException.class, () -> new HexRecordWriter(null, (String) null));
        assertThrows(NullPointerException.class, () -> new HexRecordWriter(null, (byte[]) null));
        assertThrows(NullPointerException.class, () -> new HexRecordWriter(stream).write(null));
    }

    @Test
    void testSeparatorIsCopied() throws IOException {
        byte[] separator = {'!'};
        ByteArrayOutputStream stream = new ByteArrayOutputStream();
        HexRecordWriter writer = new HexRecordWriter(stream, separator);
        separator[0] = ':';
        writer.write(new HexRecord(1, 0, new byte[0]));
        assertEquals(":00000001FF!", stream.toString(StandardCharsets.US_ASCII));
    }

    @Test
    void testFlushAndCloseEvenWhenFlushFails() throws IOException {
        int[] calls = new int[2];
        IOException failure = new IOException("flush failed");
        OutputStream stream = new OutputStream() {
            @Override
            public void write(int b) { }

            @Override
            public void flush() throws IOException {
                calls[0]++;
                if (calls[0] == 2) throw failure;
            }

            @Override
            public void close() {
                calls[1]++;
            }
        };
        HexRecordWriter writer = new HexRecordWriter(stream);
        writer.flush();
        assertSame(failure, assertThrows(IOException.class, writer::close));
        assertEquals(2, calls[0]);
        assertEquals(1, calls[1]);
    }

}
