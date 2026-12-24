package dev.nyven.nyktos.downgrader.runtime;

import java.util.zip.Checksum;

/** Replacements for {@link Checksum}. */
@Replaces("java.util.zip.Checksum")
public final class ChecksumMethods {

    private ChecksumMethods() {
    }

    public static void update(Checksum self, byte[] bytes) {
        self.update(bytes, 0, bytes.length);
    }
}
