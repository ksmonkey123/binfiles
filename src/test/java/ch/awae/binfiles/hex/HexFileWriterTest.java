package ch.awae.binfiles.hex;

import ch.awae.binfiles.BinaryFile;
import ch.awae.binfiles.DataFragment;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

class HexFileWriterTest {

    @Test
    void testCustomRecordWriterAndStreamLifecycle() throws IOException {
        ByteArrayOutputStream stream = spy(new ByteArrayOutputStream());
        HexFileWriter writer = new HexFileWriter(new HexRecordWriter(stream, "!"));
        BinaryFile file = new BinaryFile();
        file.setFragment(new DataFragment(0, new byte[]{1, 2}));

        writer.write(file, 255);
        writer.flush();
        verify(stream).flush();
        writer.close();

        assertEquals(":020000000102FB!:00000001FF!", stream.toString(StandardCharsets.US_ASCII));
        verify(stream, times(2)).flush();
        verify(stream).close();
    }

    @Test
    void testNullConstructors() {
        assertThrows(NullPointerException.class, () -> new HexFileWriter((OutputStream) null));
        assertThrows(NullPointerException.class, () -> new HexFileWriter((HexRecordWriter) null));
    }

    @Test
    void testPropagatesRecordWriterFailures() throws IOException {
        HexRecordWriter records = mock(HexRecordWriter.class);
        HexFileWriter writer = new HexFileWriter(records);
        IOException failure = new IOException("failed");
        doThrow(failure).when(records).flush();
        doThrow(failure).when(records).close();

        assertSame(failure, assertThrows(IOException.class, writer::flush));
        assertSame(failure, assertThrows(IOException.class, writer::close));
    }

    @Test
    void testWrite8() throws IOException {
        BinaryFile file = new BinaryFile();
        file.setFragment(new DataFragment(0, new byte[]{1, 2, 3, 4, 5, 6, 7, 8}));
        file.setFragment(new DataFragment(8, new byte[]{1, 2, 3, 4, 5, 6, 7, 8}));
        file.setFragment(new DataFragment(20, new byte[]{1, 2, 3, 4, 5, 6, 7, 8}));

        ByteArrayOutputStream stream = new ByteArrayOutputStream();
        HexFileWriter writer = new HexFileWriter(stream);
        writer.write(file, 8);

        String output = stream.toString();

        String reference = """
                :080000000102030405060708D4
                :080008000102030405060708CC
                :0400140001020304DE
                :0400180005060708CA
                :00000001FF
                """;
        assertEquals(reference, output);
    }

    @Test
    void testWrite16() throws IOException {
        BinaryFile file = new BinaryFile();
        file.setFragment(new DataFragment(0, new byte[]{1, 2, 3, 4, 5, 6, 7, 8}));
        file.setFragment(new DataFragment(8, new byte[]{1, 2, 3, 4, 5, 6, 7, 8}));
        file.setFragment(new DataFragment(20, new byte[]{1, 2, 3, 4, 5, 6, 7, 8}));

        ByteArrayOutputStream stream = new ByteArrayOutputStream();
        HexFileWriter writer = new HexFileWriter(stream);
        writer.write(file);

        String output = stream.toString();

        String reference = """
                :1000000001020304050607080102030405060708A8
                :080014000102030405060708C0
                :00000001FF
                """;
        assertEquals(reference, output);
    }

    @Test
    void testWrite32() throws IOException {
        BinaryFile file = new BinaryFile();
        file.setFragment(new DataFragment(0, new byte[]{1, 2, 3, 4, 5, 6, 7, 8}));
        file.setFragment(new DataFragment(8, new byte[]{1, 2, 3, 4, 5, 6, 7, 8}));
        file.setFragment(new DataFragment(20, new byte[]{1, 2, 3, 4, 5, 6, 7, 8}));

        ByteArrayOutputStream stream = new ByteArrayOutputStream();
        HexFileWriter writer = new HexFileWriter(stream);
        writer.write(file, 32);

        String output = stream.toString();

        String reference = """
                :1000000001020304050607080102030405060708A8
                :080014000102030405060708C0
                :00000001FF
                """;
        assertEquals(reference, output);
    }

    @Test
    void testWrite1() throws IOException {
        BinaryFile file = new BinaryFile();
        file.setFragment(new DataFragment(0, new byte[]{1, 2, 3, 4, 5, 6, 7, 8}));
        file.setFragment(new DataFragment(8, new byte[]{1, 2, 3, 4, 5, 6, 7, 8}));
        file.setFragment(new DataFragment(20, new byte[]{1, 2, 3, 4, 5, 6, 7, 8}));

        ByteArrayOutputStream stream = new ByteArrayOutputStream();
        HexFileWriter writer = new HexFileWriter(stream);
        writer.write(file, 1);

        String output = stream.toString();

        String reference = """
                :0100000001FE
                :0100010002FC
                :0100020003FA
                :0100030004F8
                :0100040005F6
                :0100050006F4
                :0100060007F2
                :0100070008F0
                :0100080001F6
                :0100090002F4
                :01000A0003F2
                :01000B0004F0
                :01000C0005EE
                :01000D0006EC
                :01000E0007EA
                :01000F0008E8
                :0100140001EA
                :0100150002E8
                :0100160003E6
                :0100170004E4
                :0100180005E2
                :0100190006E0
                :01001A0007DE
                :01001B0008DC
                :00000001FF
                """;
        assertEquals(reference, output);
    }

    @ParameterizedTest
    @ValueSource(ints = {-1, 0, 256, 300})
    void testWriteErrorBadSize(final int size) {
        BinaryFile file = new BinaryFile();
        file.setFragment(new DataFragment(0, new byte[]{1, 2, 3, 4, 5, 6, 7, 8}));
        file.setFragment(new DataFragment(8, new byte[]{1, 2, 3, 4, 5, 6, 7, 8}));
        file.setFragment(new DataFragment(20, new byte[]{1, 2, 3, 4, 5, 6, 7, 8}));

        ByteArrayOutputStream stream = new ByteArrayOutputStream();
        HexFileWriter writer = new HexFileWriter(stream);

        assertThrows(IllegalArgumentException.class, () -> writer.write(file, size));
    }

}
