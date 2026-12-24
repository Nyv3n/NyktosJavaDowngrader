package dev.nyven.nyktos.downgrader.runtime;

import java.nio.Buffer;
import java.nio.DoubleBuffer;
import java.nio.ReadOnlyBufferException;

/** Replacements for {@link DoubleBuffer}. */
@Replaces("java.nio.DoubleBuffer")
public final class DoubleBufferMethods {

    private DoubleBufferMethods() {
    }

    public static DoubleBuffer slice(DoubleBuffer self, int index, int length) {
        ObjectsMethods.checkFromIndexSize(index, length, self.limit());
        DoubleBuffer view = self.duplicate();
        ((Buffer) view).limit(index + length);
        ((Buffer) view).position(index);
        return view.slice();
    }

    public static DoubleBuffer get(DoubleBuffer self, int index, double[] target) {
        return get(self, index, target, 0, target.length);
    }

    public static DoubleBuffer get(DoubleBuffer self, int index, double[] target, int offset, int length) {
        ObjectsMethods.checkFromIndexSize(index, length, self.limit());
        ObjectsMethods.checkFromIndexSize(offset, length, target.length);
        for (int i = 0; i < length; i++) {
            target[offset + i] = self.get(index + i);
        }
        return self;
    }

    public static DoubleBuffer put(DoubleBuffer self, int index, double[] source) {
        return put(self, index, source, 0, source.length);
    }

    public static DoubleBuffer put(DoubleBuffer self, int index, double[] source, int offset, int length) {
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

    public static DoubleBuffer put(DoubleBuffer self, int index, DoubleBuffer source, int offset, int length) {
        if (self.isReadOnly()) {
            throw new ReadOnlyBufferException();
        }
        ObjectsMethods.checkFromIndexSize(index, length, self.limit());
        ObjectsMethods.checkFromIndexSize(offset, length, source.limit());
        double[] copy = new double[length]; // both buffers can share the same memory
        get(source, offset, copy);
        return put(self, index, copy);
    }

    public static int mismatch(DoubleBuffer self, DoubleBuffer other) {
        int length = Math.min(self.remaining(), other.remaining());
        for (int i = 0; i < length; i++) {
            double a = self.get(self.position() + i);
            double b = other.get(other.position() + i);
            if (a != b && !(a != a && b != b)) {
                return i;
            }
        }
        return self.remaining() == other.remaining() ? -1 : length;
    }
}
