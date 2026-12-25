package dev.nyven.nyktos.downgrader.runtime;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Marks a class with static replacement methods.
 *
 * <p>Names and parameters match the original, with these exceptions:
 * <ul>
 * <li>Instance methods take the object as first parameter.
 * <li>Constants are methods without parameters.
 * <li>Constructors are methods named {@code create}.
 * </ul>
 */
@Retention(RetentionPolicy.CLASS)
@Target(ElementType.TYPE)
@interface Replaces {
    /** The names of the replaced classes. */
    String[] value();
}
