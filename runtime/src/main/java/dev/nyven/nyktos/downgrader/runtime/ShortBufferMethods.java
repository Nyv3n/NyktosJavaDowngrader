package dev.nyven.nyktos.downgrader.runtime;

import java.nio.Buffer;
import java.nio.ShortBuffer;
import java.nio.ReadOnlyBufferException;

/** Replacements for {@link ShortBuffer}. */
@Replaces("java.nio.ShortBuffer")
public final class ShortBufferMethods {

    private ShortBufferMethods() {
    }

    public static ShortBuffer slice(ShortBuffer self, int index, int length) {
        ObjectsMethods.checkFromIndexSize(index, length, self.limit());
        ShortBuffer view = self.duplicate();
        ((Buffer) view).limit(index + length);
        ((Buffer) view).position(index);
        return view.slice();
    }

    public static ShortBuffer get(ShortBuffer self, int index, short[] target) {
        return get(self, index, target, 0, target.length);
    }

    public static ShortBuffer get(ShortBuffer self, int index, short[] target, int offset, int length) {
        ObjectsMethods.checkFromIndexSize(index, length, self.limit());
        ObjectsMethods.checkFromIndexSize(offset, length, target.length);
        for (int i = 0; i < length; i++) {
            target[offset + i] = self.get(index + i);
        }
        return self;
    }

    public static ShortBuffer put(ShortBuffer self, int index, short[] source) {
        return put(self, index, source, 0, source.length);
    }

    public static ShortBuffer put(ShortBuffer self, int index, short[] source, int offset, int length) {
        if (self.isReadOnly()) {
            throw new ReadOnlyBufferException();
        }
        ObjectsMethods.checkFromIndexSize(index, length, self.limit());
        ObjectsMethods.checkFromIndexSize(offset, length, source.length);
        for (int i = 0; i < length; i++) {
            self.put(index + i, source[offset + i]);
        }
        return self;
    }

    public static ShortBuffer put(ShortBuffer self, int index, ShortBuffer source, int offset, int length) {
        if (self.isReadOnly()) {
            throw new ReadOnlyBufferException();
        }
        ObjectsMethods.checkFromIndexSize(index, length, self.limit());
        ObjectsMethods.checkFromIndexSize(offset, length, source.limit());
        short[] copy = new short[length]; // both buffers can share the same memory
        get(source, offset, copy);
        return put(self, index, copy);
    }

    public static int mismatch(ShortBuffer self, ShortBuffer other) {
        int length = Math.min(self.remaining(), other.remaining());
        for (int i = 0; i < length; i++) {
            short a = self.get(self.position() + i);
            short b = other.get(other.position() + i);
            if (a != b) {
                return i;
            }
        }
        return self.remaining() == other.remaining() ? -1 : length;
    }
}
