package ch.awae.binfiles;

import org.jetbrains.annotations.Nullable;

import java.util.BitSet;
import java.util.NoSuchElementException;

class Content {

    private final int size;
    private final byte[] byteValues;
    private final BitSet presenceMarkers;

    Content(int size) {
        if (size <= 0 || size > 65536) {
            throw new IllegalArgumentException("size must be between 1 and 65536");
        }
        this.size = size;
        this.byteValues = new byte[size];
        this.presenceMarkers = new BitSet(size);
    }

    private void validateAddress(int address) {
        if (address < 0 || address >= byteValues.length) {
            throw new IndexOutOfBoundsException();
        }
    }

    boolean isSet(int address) {
        validateAddress(address);
        return presenceMarkers.get(address);
    }

    void set(int address, byte value) {
        validateAddress(address);
        presenceMarkers.set(address);
        byteValues[address] = value;
    }

    void clear(int start, int end) {
        presenceMarkers.clear(start, end);
    }

    int currentSize() {
        return presenceMarkers.length();
    }

    byte get(int address) {
        if (isSet(address)) {
            return byteValues[address];
        } else {
            throw new NoSuchElementException("no value set at address " + address);
        }
    }

    @Nullable Byte getOrNull(int address) {
        if (isSet(address)) {
            return byteValues[address];
        } else {
            return null;
        }
    }

    int getSize() {
        return this.size;
    }
}
