package dev.nyven.nyktos.downgrader.runtime;

/** Replaces the nested interfaces of {@code java.util.concurrent.Flow}. */
final class FlowTypes {

    private FlowTypes() {
    }

    /** Replaces {@code Flow.Publisher}. */
    @FunctionalInterface
    @ReplacesType("java.util.concurrent.Flow$Publisher")
    public interface Publisher<T> {
        void subscribe(Subscriber<? super T> subscriber);
    }

    /** Replaces {@code Flow.Subscriber}. */
    @ReplacesType("java.util.concurrent.Flow$Subscriber")
    public interface Subscriber<T> {
        void onSubscribe(Subscription subscription);

        void onNext(T item);

        void onError(Throwable failure);

        void onComplete();
    }

    /** Replaces {@code Flow.Subscription}. */
    @ReplacesType("java.util.concurrent.Flow$Subscription")
    public interface Subscription {
        void request(long count);

        void cancel();
    }

    /** Replaces {@code Flow.Processor}. */
    @ReplacesType("java.util.concurrent.Flow$Processor")
    public interface Processor<T, R> extends Subscriber<T>, Publisher<R> {
    }
}
