package dev.nyven.nyktos.downgrader.runtime;

import java.nio.Buffer;
import java.nio.IntBuffer;
import java.nio.ReadOnlyBufferException;

/** Replacements for {@link IntBuffer}. */
@Replaces("java.nio.IntBuffer")
public final class IntBufferMethods {

    private IntBufferMethods() {
    }

    public static IntBuffer slice(IntBuffer self, int index, int length) {
        ObjectsMethods.checkFromIndexSize(index, length, self.limit());
        IntBuffer view = self.duplicate();
        ((Buffer) view).limit(index + length);
        ((Buffer) view).position(index);
        return view.slice();
    }

    public static IntBuffer get(IntBuffer self, int index, int[] target) {
        return get(self, index, target, 0, target.length);
    }

    public static IntBuffer get(IntBuffer self, int index, int[] target, int offset, int length) {
        ObjectsMethods.checkFromIndexSize(index, length, self.limit());
        ObjectsMethods.checkFromIndexSize(offset, length, target.length);
        for (int i = 0; i < length; i++) {
            target[offset + i] = self.get(index + i);
        }
        return self;
    }

    public static IntBuffer put(IntBuffer self, int index, int[] source) {
        return put(self, index, source, 0, source.length);
    }

    public static IntBuffer put(IntBuffer self, int index, int[] source, int offset, int length) {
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

    public static IntBuffer put(IntBuffer self, int index, IntBuffer source, int offset, int length) {
        if (self.isReadOnly()) {
            throw new ReadOnlyBufferException();
        }
        ObjectsMethods.checkFromIndexSize(index, length, self.limit());
        ObjectsMethods.checkFromIndexSize(offset, length, source.limit());
        int[] copy = new int[length]; // both buffers can share the same memory
        get(source, offset, copy);
        return put(self, index, copy);
    }

    public static int mismatch(IntBuffer self, IntBuffer other) {
        int length = Math.min(self.remaining(), other.remaining());
        for (int i = 0; i < length; i++) {
            int a = self.get(self.position() + i);
            int b = other.get(other.position() + i);
            if (a != b) {
                return i;
            }
        }
        return self.remaining() == other.remaining() ? -1 : length;
    }
}
