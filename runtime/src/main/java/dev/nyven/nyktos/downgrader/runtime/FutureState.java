package dev.nyven.nyktos.downgrader.runtime;

/** Replaces {@code Future.State}. */
@ReplacesType("java.util.concurrent.Future$State")
public enum FutureState {
    RUNNING, SUCCESS, FAILED, CANCELLED
}
