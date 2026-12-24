package dev.nyven.nyktos.downgrader.runtime;

import java.nio.Buffer;
import java.nio.FloatBuffer;
import java.nio.ReadOnlyBufferException;

/** Replacements for {@link FloatBuffer}. */
@Replaces("java.nio.FloatBuffer")
public final class FloatBufferMethods {

    private FloatBufferMethods() {
    }

    public static FloatBuffer slice(FloatBuffer self, int index, int length) {
        ObjectsMethods.checkFromIndexSize(index, length, self.limit());
        FloatBuffer view = self.duplicate();
        ((Buffer) view).limit(index + length);
        ((Buffer) view).position(index);
        return view.slice();
    }

    public static FloatBuffer get(FloatBuffer self, int index, float[] target) {
        return get(self, index, target, 0, target.length);
    }

    public static FloatBuffer get(FloatBuffer self, int index, float[] target, int offset, int length) {
        ObjectsMethods.checkFromIndexSize(index, length, self.limit());
        ObjectsMethods.checkFromIndexSize(offset, length, target.length);
        for (int i = 0; i < length; i++) {
            target[offset + i] = self.get(index + i);
        }
        return self;
    }

    public static FloatBuffer put(FloatBuffer self, int index, float[] source) {
        return put(self, index, source, 0, source.length);
    }

    public static FloatBuffer put(FloatBuffer self, int index, float[] source, int offset, int length) {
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

    public static FloatBuffer put(FloatBuffer self, int index, FloatBuffer source, int offset, int length) {
        if (self.isReadOnly()) {
            throw new ReadOnlyBufferException();
        }
        ObjectsMethods.checkFromIndexSize(index, length, self.limit());
        ObjectsMethods.checkFromIndexSize(offset, length, source.limit());
        float[] copy = new float[length]; // both buffers can share the same memory
        get(source, offset, copy);
        return put(self, index, copy);
    }

    public static int mismatch(FloatBuffer self, FloatBuffer other) {
        int length = Math.min(self.remaining(), other.remaining());
        for (int i = 0; i < length; i++) {
            float a = self.get(self.position() + i);
            float b = other.get(other.position() + i);
            if (a != b && !(a != a && b != b)) {
                return i;
            }
        }
        return self.remaining() == other.remaining() ? -1 : length;
    }
}
