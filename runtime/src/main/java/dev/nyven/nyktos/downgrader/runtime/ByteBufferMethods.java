package dev.nyven.nyktos.downgrader.runtime;

import java.nio.Buffer;
import java.nio.ByteBuffer;
import java.nio.ReadOnlyBufferException;

/** Replacements for {@link ByteBuffer}. */
@Replaces("java.nio.ByteBuffer")
public final class ByteBufferMethods {

    private ByteBufferMethods() {
    }

    public static ByteBuffer slice(ByteBuffer self, int index, int length) {
        ObjectsMethods.checkFromIndexSize(index, length, self.limit());
        ByteBuffer view = self.duplicate();
        ((Buffer) view).limit(index + length);
        ((Buffer) view).position(index);
        return view.slice();
    }

    public static ByteBuffer get(ByteBuffer self, int index, byte[] target) {
        return get(self, index, target, 0, target.length);
    }

    public static ByteBuffer get(ByteBuffer self, int index, byte[] target, int offset, int length) {
        ObjectsMethods.checkFromIndexSize(index, length, self.limit());
        ObjectsMethods.checkFromIndexSize(offset, length, target.length);
        for (int i = 0; i < length; i++) {
            target[offset + i] = self.get(index + i);
        }
        return self;
    }

    public static ByteBuffer put(ByteBuffer self, int index, byte[] source) {
        return put(self, index, source, 0, source.length);
    }

    public static ByteBuffer put(ByteBuffer self, int index, byte[] source, int offset, int length) {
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

    public static ByteBuffer put(ByteBuffer self, int index, ByteBuffer source, int offset, int length) {
        if (self.isReadOnly()) {
            throw new ReadOnlyBufferException();
        }
        ObjectsMethods.checkFromIndexSize(index, length, self.limit());
        ObjectsMethods.checkFromIndexSize(offset, length, source.limit());
        byte[] copy = new byte[length]; // both buffers can share the same memory
        get(source, offset, copy);
        return put(self, index, copy);
    }

    public static int mismatch(ByteBuffer self, ByteBuffer other) {
        int length = Math.min(self.remaining(), other.remaining());
        for (int i = 0; i < length; i++) {
            byte a = self.get(self.position() + i);
            byte b = other.get(other.position() + i);
            if (a != b) {
                return i;
            }
        }
        return self.remaining() == other.remaining() ? -1 : length;
    }
}
