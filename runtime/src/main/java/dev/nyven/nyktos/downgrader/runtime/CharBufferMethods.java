package dev.nyven.nyktos.downgrader.runtime;

import java.nio.Buffer;
import java.nio.CharBuffer;
import java.nio.ReadOnlyBufferException;

/** Replacements for {@link CharBuffer}. */
@Replaces("java.nio.CharBuffer")
public final class CharBufferMethods {

    private CharBufferMethods() {
    }

    public static CharBuffer slice(CharBuffer self, int index, int length) {
        ObjectsMethods.checkFromIndexSize(index, length, self.limit());
        CharBuffer view = self.duplicate();
        ((Buffer) view).limit(index + length);
        ((Buffer) view).position(index);
        return view.slice();
    }

    public static CharBuffer get(CharBuffer self, int index, char[] target) {
        return get(self, index, target, 0, target.length);
    }

    public static CharBuffer get(CharBuffer self, int index, char[] target, int offset, int length) {
        ObjectsMethods.checkFromIndexSize(index, length, self.limit());
        ObjectsMethods.checkFromIndexSize(offset, length, target.length);
        for (int i = 0; i < length; i++) {
            target[offset + i] = self.get(index + i);
        }
        return self;
    }

    public static CharBuffer put(CharBuffer self, int index, char[] source) {
        return put(self, index, source, 0, source.length);
    }

    public static CharBuffer put(CharBuffer self, int index, char[] source, int offset, int length) {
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

    public static CharBuffer put(CharBuffer self, int index, CharBuffer source, int offset, int length) {
        if (self.isReadOnly()) {
            throw new ReadOnlyBufferException();
        }
        ObjectsMethods.checkFromIndexSize(index, length, self.limit());
        ObjectsMethods.checkFromIndexSize(offset, length, source.limit());
        char[] copy = new char[length]; // both buffers can share the same memory
        get(source, offset, copy);
        return put(self, index, copy);
    }

    public static int mismatch(CharBuffer self, CharBuffer other) {
        int length = Math.min(self.remaining(), other.remaining());
        for (int i = 0; i < length; i++) {
            char a = self.get(self.position() + i);
            char b = other.get(other.position() + i);
            if (a != b) {
                return i;
            }
        }
        return self.remaining() == other.remaining() ? -1 : length;
    }

    public static boolean isEmpty(CharBuffer self) {
        return self.remaining() == 0;
    }
}
