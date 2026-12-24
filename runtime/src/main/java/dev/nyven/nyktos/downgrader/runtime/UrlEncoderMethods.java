package dev.nyven.nyktos.downgrader.runtime;

import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;
import java.nio.charset.Charset;

/** Replacements for {@link URLEncoder}. */
@Replaces("java.net.URLEncoder")
public final class UrlEncoderMethods {

    private UrlEncoderMethods() {
    }

    public static String encode(String text, Charset charset) {
        try {
            return URLEncoder.encode(text, charset.name());
        } catch (UnsupportedEncodingException e) {
            throw new IllegalStateException(e);
        }
    }
}
