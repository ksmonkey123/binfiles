package ch.awae.binfiles;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * A representation of a binary data file with a size of up to 65,536 bytes (16-bit address space).
 *
 * @author Andreas Wälchli
 * @since 0.1.0
 */
public class BinaryFile {

    private final @NotNull Content content;
    private int currentSize = 0;

    /**
     * Creates a new empty file with a max size of 65,536 bytes.
     */
    public BinaryFile() {
        this(65536);
    }

    /**
     * Creates a new file with the given data.
     * <p>
     * The size of the file is the same as the size of the given data.
     *
     * @since 0.2.5
     */
    public BinaryFile(byte @NotNull [] data) {
        this(data.length, data);
    }

    /**
     * Creates a new file with the given size limit and initializes it with the provided data.
     *
     * @param sizeLimit the max size of the file. must be between 1 and 65,536.
     * @param data      the data to add to the start of the file
     * @throws IndexOutOfBoundsException if the data does not fit into the file.
     * @since 0.2.5
     */
    public BinaryFile(int sizeLimit, byte @NotNull [] data) {
        this(sizeLimit);

        for (int i = 0; i < data.length; i++) {
            this.setByte(i, data[i]);
        }
    }

    /**
     * Creates a new empty file with a size limit of 65,536 bytes.
     *
     * @param sizeLimit the max size of the file. must be between 1 and 65,536.
     */
    public BinaryFile(int sizeLimit) {
        this.content = new Content(sizeLimit);
    }

    /**
     * Creates a new file with a size limit of 65,536 bytes and initializes it with the provided fragments.
     * Later fragments replace earlier data where they overlap.
     *
     * @param fragments the fragments to add
     */
    public BinaryFile(@NotNull List<@NotNull DataFragment> fragments) {
        this(65536, fragments);
    }

    /**
     * Creates a new file with a given size limit and initializes it with the provided fragments.
     * Later fragments replace earlier data where they overlap.
     *
     * @param sizeLimit the max size of the file. must be between 1 and 65,536.
     * @param fragments the fragments to add
     * @throws IndexOutOfBoundsException if any fragment does not fit into this file.
     */
    public BinaryFile(int sizeLimit, @NotNull List<@NotNull DataFragment> fragments) {
        this(sizeLimit);
        for (DataFragment fragment : fragments) {
            this.setFragment(fragment);
        }
    }

    /**
     * Sets a byte, replacing any data already present at the address.
     *
     * @param address the address of the byte to set
     * @param value   the value to set
     * @throws IndexOutOfBoundsException if the address is out of bounds for this file
     * @deprecated Use {@link #setByte(int, byte)} instead.
     */
    @Deprecated(since = "0.2.6", forRemoval = true)
    public void addByte(int address, byte value) {
        setByte(address, value);
    }

    /**
     * Sets a byte, replacing any data already present at the address.
     *
     * @param address the address to set
     * @param value   the value to write
     * @throws IndexOutOfBoundsException if the address is out of bounds
     * @since 0.2.6
     */
    public void setByte(int address, byte value) {
        this.content.set(address, value);
        this.currentSize = Math.max(this.currentSize, address + 1);
    }

    /**
     * Removes the byte at an address, leaving it unset.
     *
     * @param address the address to clear
     * @throws IndexOutOfBoundsException if the address is out of bounds
     */
    public void clearByte(int address) {
        clear(address, 1);
    }

    /**
     * Clears a range of addresses, including any unset addresses in that range.
     *
     * @param start  the first address to clear
     * @param length the number of addresses to clear, must be greater than zero
     * @throws IllegalArgumentException  if length is not positive
     * @throws IndexOutOfBoundsException if the range is out of bounds
     */
    public void clear(int start, int length) {
        if (length < 1) {
            throw new IllegalArgumentException("length must be greater than zero");
        }
        if (start < 0 || start >= getSizeLimit() || length > getSizeLimit() - start) {
            throw new IndexOutOfBoundsException();
        }
        this.content.clear(start, start + length);
        this.currentSize = this.content.currentSize();
    }

    /**
     * Clears all data from this file.
     */
    public void clear() {
        clear(0, getSizeLimit());
    }

    /**
     * Writes a fragment, replacing any data already present in its address range.
     *
     * @param fragment the fragment to add to the file. may not be null
     * @throws IndexOutOfBoundsException if the fragment does not fit into this file.
     * @deprecated Use {@link #setFragment(DataFragment)} instead.
     */
    @Deprecated(since = "0.2.6", forRemoval = true)
    public void addFragment(@NotNull DataFragment fragment) {
        setFragment(fragment);
    }

    /**
     * Writes a fragment, replacing any data already present in its address range.
     * The file is unchanged if the fragment does not fit.
     *
     * @param fragment the fragment to write
     * @throws NullPointerException      if fragment is null
     * @throws IndexOutOfBoundsException if the fragment does not fit
     * @since 0.2.6
     */
    public void setFragment(@NotNull DataFragment fragment) {
        Objects.requireNonNull(fragment, "fragment must not be null");
        int offset = fragment.getPosition();
        byte[] data = fragment.getData();
        if (offset >= getSizeLimit() || data.length > getSizeLimit() - offset) {
            throw new IndexOutOfBoundsException();
        }
        for (int i = 0; i < data.length; i++) {
            setByte(offset + i, data[i]);
        }
    }

    /**
     * Returns the current file size.
     * <p>
     * The current size is defined as the smallest size that fits all data currently present.
     *
     * @return the file size
     */
    public int getCurrentSize() {
        return this.currentSize;
    }

    /**
     * Returns a single byte of data for a given address.
     *
     * @param address the address of the byte to read
     * @return the data at the given address or null if no data is present
     * @throws IndexOutOfBoundsException if the address is out of bounds for this file
     */
    public @Nullable Byte getByte(int address) {
        return content.getOrNull(address);
    }

    /**
     * Extracts a list of fragments covering the requested memory space.
     * <p>
     * If the space is continuous (all bytes in the space are filled), a single fragment will be returned.
     * If not, a list with the smallest number of fragments possible to cover the entire space is provided.
     * If there's no data in the space, an empty list will be returned.
     *
     * @param start  starting address of the memory space to extract
     * @param length length of the memory space to extract. must be larger than 0.
     * @return a list with 0-n fragments
     * @throws IndexOutOfBoundsException if the memory space is "invalid" (any byte outside the range of this file)
     */
    public @NotNull List<@NotNull DataFragment> getFragments(int start, int length) {
        if (length < 1) {
            throw new IllegalArgumentException("length must be greater than zero");
        }
        if (start < 0 || start + length > this.content.getSize()) {
            throw new IndexOutOfBoundsException();
        }

        List<DataFragment> fragments = new ArrayList<>();
        List<@NotNull Byte> buffer = new ArrayList<>();
        int bufferStart = start;
        for (int i = start; i < start + length; i++) {
            Byte nextByte = content.getOrNull(i);
            if (nextByte != null) {
                buffer.add(nextByte);
            } else {
                if (!buffer.isEmpty()) {
                    // "flush" buffer to new fragment.
                    fragments.add(buildFragment(bufferStart, buffer));
                    buffer.clear();
                }
                bufferStart = i + 1;
            }
        }
        // if there's still data in the buffer, "flush" it again
        if (!buffer.isEmpty()) {
            fragments.add(buildFragment(bufferStart, buffer));
        }
        return fragments;
    }

    /**
     * Extracts a range of bytes from the requested memory space.
     * *
     *
     * @param start  starting address of the memory space to extract
     * @param length length of the memory space to extract. must be larger than 0.
     * @throws IndexOutOfBoundsException if the memory space is "invalid" (any byte outside the range of this file)
     * @since 0.2.0
     */
    public @NotNull DataSlice getSlice(int start, int length) {
        if (length < 1) {
            throw new IllegalArgumentException("length must be greater than zero");
        }
        if (start < 0 || start + length > this.content.getSize()) {
            throw new IndexOutOfBoundsException();
        }

        List<@Nullable Byte> buffer = new ArrayList<>(length);
        for (int i = 0; i < length; i++) {
            buffer.add(content.getOrNull(start + i));
        }

        return new DataSlice(start, buffer);
    }

    private static @NotNull DataFragment buildFragment(int start, @NotNull List<@NotNull Byte> data) {
        byte[] bytes = new byte[data.size()];
        for (int i = 0; i < data.size(); i++) {
            bytes[i] = data.get(i);
        }
        return new DataFragment(start, bytes);
    }

    /**
     * Returns the file size limit for this file.
     *
     * @return the size limit
     */
    public int getSizeLimit() {
        return this.content.getSize();
    }

    /**
     * Returns an iterable "projection" of this file that separates the file into continuous data fragments.
     * <p>
     * The provided iterator goes over the file with the set step size.
     * If one "slice" is not representable in a single fragment, the iterator will provide multiple smaller fragments
     * for the same "slice".
     * <p>
     * Internally the iterator calls {@link #getFragments(int, int)} repeatedly and returns the resulting list items one
     * by one.
     *
     * @param stepSize the step size. must be larger than 0.
     * @since 0.2.0
     */
    public BinaryFileProjection<DataFragment> fragments(int stepSize) {
        if (stepSize < 1) {
            throw new IllegalArgumentException("stepSize must be greater than zero");
        }
        return new BinaryFileProjection<>(() -> new BinaryFileFragmentIterator(this, stepSize));
    }

    /**
     * Returns an iterable "projection" of this file that separates the file into "slices" of a fixed size.
     * <p>
     * The provided iterator goes over the file with the set step size.
     * For each "slice" a list is returned that contains the bytes of that address range. Any byte that is not set is
     * represented by a {@code null} value in the list.
     * <p>
     * Internally the iterator extracts the bytes using {@link #getSlice(int, int)}
     *
     * @param stepSize the step size. must be larger than 0.
     * @since 0.2.0
     */
    public BinaryFileProjection<DataSlice> slices(int stepSize) {
        if (stepSize < 1) {
            throw new IllegalArgumentException("stepSize must be greater than zero");
        }
        return new BinaryFileProjection<>(() -> new BinaryFileSliceIterator(this, stepSize));
    }

}
