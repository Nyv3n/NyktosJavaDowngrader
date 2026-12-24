package dev.nyven.nyktos.downgrader.runtime;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** Marks a replacement that is only used if the caller accepts ordinary threads as virtual threads. */
@Retention(RetentionPolicy.CLASS)
@Target(ElementType.METHOD)
@interface VirtualThreads {
}
