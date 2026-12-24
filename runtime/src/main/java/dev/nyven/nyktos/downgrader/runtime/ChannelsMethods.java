package dev.nyven.nyktos.downgrader.runtime;

import java.io.Reader;
import java.io.Writer;
import java.nio.channels.Channels;
import java.nio.channels.ReadableByteChannel;
import java.nio.channels.WritableByteChannel;
import java.nio.charset.Charset;

/** Replacements for {@link Channels}. */
@Replaces("java.nio.channels.Channels")
public final class ChannelsMethods {

    private ChannelsMethods() {
    }

    public static Reader newReader(ReadableByteChannel channel, Charset charset) {
        return Channels.newReader(channel, charset.newDecoder(), -1);
    }

    public static Writer newWriter(WritableByteChannel channel, Charset charset) {
        return Channels.newWriter(channel, charset.newEncoder(), -1);
    }
}
