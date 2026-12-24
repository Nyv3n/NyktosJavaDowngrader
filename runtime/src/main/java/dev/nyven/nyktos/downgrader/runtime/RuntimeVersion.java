package dev.nyven.nyktos.downgrader.runtime;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/** Replaces {@code Runtime.Version}. Java 8 reports itself as version 8, not 1.8. */
@ReplacesType("java.lang.Runtime$Version")
public final class RuntimeVersion implements Comparable<RuntimeVersion> {

    private static final Pattern FORMAT = Pattern.compile(
            "([1-9][0-9]*(?:\\.(?:0|[1-9][0-9]*))*)(?:-([a-zA-Z0-9]+))?(?:(\\+)(0|[1-9][0-9]*)?)?(?:-([-a-zA-Z0-9.]+))?");

    private final List<Integer> version;
    private final Optional<String> pre;
    private final Optional<Integer> build;
    private final Optional<String> optional;

    private RuntimeVersion(List<Integer> version, Optional<String> pre, Optional<Integer> build,
                           Optional<String> optional) {
        this.version = version;
        this.pre = pre;
        this.build = build;
        this.optional = optional;
    }

    /** For {@link RuntimeMethods}, which can be in another package. */
    public static RuntimeVersion current() {
        String text = System.getProperty("java.runtime.version");
        Matcher old = Pattern.compile("1\\.(\\d+)\\.0(?:_(\\d+))?(?:-.*?b(\\d+))?.*").matcher(text);
        if (old.matches()) {
            text = old.group(1) + (old.group(2) == null ? "" : ".0." + Integer.parseInt(old.group(2)))
                    + (old.group(3) == null ? "" : "+" + Integer.parseInt(old.group(3)));
        }
        return parse(text);
    }

    public static RuntimeVersion parse(String text) {
        Matcher matcher = FORMAT.matcher(text);
        if (!matcher.matches()) {
            throw new IllegalArgumentException("Invalid version string: '" + text + "'");
        }
        List<Integer> version = new ArrayList<>();
        for (String number : matcher.group(1).split("\\.")) {
            version.add(Integer.valueOf(number));
        }
        return new RuntimeVersion(Collections.unmodifiableList(version), Optional.ofNullable(matcher.group(2)),
                Optional.ofNullable(matcher.group(4)).map(Integer::valueOf), Optional.ofNullable(matcher.group(5)));
    }

    public int feature() {
        return part(0);
    }

    public int interim() {
        return part(1);
    }

    public int update() {
        return part(2);
    }

    public int patch() {
        return part(3);
    }

    public int major() {
        return feature();
    }

    public int minor() {
        return interim();
    }

    public int security() {
        return update();
    }

    private int part(int index) {
        return index < version.size() ? version.get(index) : 0;
    }

    public List<Integer> version() {
        return version;
    }

    public Optional<String> pre() {
        return pre;
    }

    public Optional<Integer> build() {
        return build;
    }

    public Optional<String> optional() {
        return optional;
    }

    @Override
    public int compareTo(RuntimeVersion other) {
        int result = compareToIgnoreOptional(other);
        if (result != 0 || optional.equals(other.optional)) {
            return result;
        }
        return !optional.isPresent() ? -1 : !other.optional.isPresent() ? 1
                : optional.get().compareTo(other.optional.get());
    }

    public int compareToIgnoreOptional(RuntimeVersion other) {
        for (int i = 0; i < Math.min(version.size(), other.version.size()); i++) {
            int result = version.get(i) - other.version.get(i);
            if (result != 0) {
                return result;
            }
        }
        int result = version.size() - other.version.size();
        if (result == 0) {
            result = comparePre(other);
        }
        if (result == 0) {
            result = Integer.compare(build.orElse(-1), other.build.orElse(-1));
        }
        return result;
    }

    private int comparePre(RuntimeVersion other) {
        if (!pre.isPresent() || !other.pre.isPresent()) {
            return Boolean.compare(!pre.isPresent(), !other.pre.isPresent());
        }
        boolean number = pre.get().matches("[0-9]+");
        boolean otherNumber = other.pre.get().matches("[0-9]+");
        if (number && otherNumber) {
            return new BigInteger(pre.get()).compareTo(new BigInteger(other.pre.get()));
        }
        return number ? -1 : otherNumber ? 1 : pre.get().compareTo(other.pre.get());
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof RuntimeVersion && compareTo((RuntimeVersion) o) == 0;
    }

    public boolean equalsIgnoreOptional(Object o) {
        return o instanceof RuntimeVersion && compareToIgnoreOptional((RuntimeVersion) o) == 0;
    }

    @Override
    public int hashCode() {
        return toString().hashCode();
    }

    @Override
    public String toString() {
        String text = version.stream().map(String::valueOf).collect(Collectors.joining("."))
                + pre.map(value -> "-" + value).orElse("");
        if (build.isPresent()) {
            return text + "+" + build.get() + optional.map(value -> "-" + value).orElse("");
        }
        return text + optional.map(value -> (pre.isPresent() ? "-" : "+-") + value).orElse("");
    }
}
