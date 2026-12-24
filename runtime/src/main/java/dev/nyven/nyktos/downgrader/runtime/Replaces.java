package dev.nyven.nyktos.downgrader.runtime;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Marks a class whose static methods replace newer members of a JDK class.
 *
 * <p>A static method has the name and parameters of the original. An instance method gets the object as
 * additional first parameter. A constant becomes a method without parameters. A constructor becomes a
 * method with the name {@code create}. Every method behaves like the original, unless it has a
 * {@link Difference}.
 */
@Retention(RetentionPolicy.CLASS)
@Target(ElementType.TYPE)
@interface Replaces {
    /** The names of the JDK classes. */
    String[] value();
}
