package dev.nyven.nyktos.downgrader.runtime;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** Marks a class that replaces a JDK class. */
@Retention(RetentionPolicy.CLASS)
@Target(ElementType.TYPE)
@interface ReplacesType {
    /** The binary name of the JDK class, e.g. {@code java.lang.Runtime$Version}. */
    String value();
}
