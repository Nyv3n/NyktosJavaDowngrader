package dev.nyven.nyktos.downgrader.runtime;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.zip.ZipEntry;

/** Replacements for {@link ZipEntry}. */
@Replaces("java.util.zip.ZipEntry")
public final class ZipEntryMethods {

    private ZipEntryMethods() {
    }

    public static void setTimeLocal(ZipEntry self, LocalDateTime time) {
        self.setTime(time.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli());
    }

    public static LocalDateTime getTimeLocal(ZipEntry self) {
        return self.getTime() == -1 ? null
                : LocalDateTime.ofInstant(java.time.Instant.ofEpochMilli(self.getTime()), ZoneId.systemDefault());
    }
}
