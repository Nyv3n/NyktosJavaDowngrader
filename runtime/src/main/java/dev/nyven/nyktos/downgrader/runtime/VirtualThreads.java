package dev.nyven.nyktos.downgrader.runtime;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** Marks replacements that turn virtual threads into platform threads. They need to be enabled. */
@Retention(RetentionPolicy.CLASS)
@Target(ElementType.METHOD)
@interface VirtualThreads {
}
