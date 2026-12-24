package dev.nyven.nyktos.downgrader.runtime;

import java.io.UnsupportedEncodingException;
import java.net.URLDecoder;
import java.nio.charset.Charset;

/** Replacements for {@link URLDecoder}. */
@Replaces("java.net.URLDecoder")
public final class UrlDecoderMethods {

    private UrlDecoderMethods() {
    }

    public static String decode(String text, Charset charset) {
        try {
            return URLDecoder.decode(text, charset.name());
        } catch (UnsupportedEncodingException e) {
            throw new IllegalStateException(e);
        }
    }
}
