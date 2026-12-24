package dev.nyven.nyktos.downgrader.runtime;

import java.nio.Buffer;
import java.nio.LongBuffer;
import java.nio.ReadOnlyBufferException;

/** Replacements for {@link LongBuffer}. */
@Replaces("java.nio.LongBuffer")
public final class LongBufferMethods {

    private LongBufferMethods() {
    }

    public static LongBuffer slice(LongBuffer self, int index, int length) {
        ObjectsMethods.checkFromIndexSize(index, length, self.limit());
        LongBuffer view = self.duplicate();
        ((Buffer) view).limit(index + length);
        ((Buffer) view).position(index);
        return view.slice();
    }

    public static LongBuffer get(LongBuffer self, int index, long[] target) {
        return get(self, index, target, 0, target.length);
    }

    public static LongBuffer get(LongBuffer self, int index, long[] target, int offset, int length) {
        ObjectsMethods.checkFromIndexSize(index, length, self.limit());
        ObjectsMethods.checkFromIndexSize(offset, length, target.length);
        for (int i = 0; i < length; i++) {
            target[offset + i] = self.get(index + i);
        }
        return self;
    }

    public static LongBuffer put(LongBuffer self, int index, long[] source) {
        return put(self, index, source, 0, source.length);
    }

    public static LongBuffer put(LongBuffer self, int index, long[] source, int offset, int length) {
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

    public static LongBuffer put(LongBuffer self, int index, LongBuffer source, int offset, int length) {
        if (self.isReadOnly()) {
            throw new ReadOnlyBufferException();
        }
        ObjectsMethods.checkFromIndexSize(index, length, self.limit());
        ObjectsMethods.checkFromIndexSize(offset, length, source.limit());
        long[] copy = new long[length]; // both buffers can share the same memory
        get(source, offset, copy);
        return put(self, index, copy);
    }

    public static int mismatch(LongBuffer self, LongBuffer other) {
        int length = Math.min(self.remaining(), other.remaining());
        for (int i = 0; i < length; i++) {
            long a = self.get(self.position() + i);
            long b = other.get(other.position() + i);
            if (a != b) {
                return i;
            }
        }
        return self.remaining() == other.remaining() ? -1 : length;
    }
}
