package dev.nyven.nyktos.downgrader.runtime;

import java.util.Iterator;
import java.util.Optional;
import java.util.ServiceLoader;

/** Replacements for {@link ServiceLoader}. */
@Replaces("java.util.ServiceLoader")
public final class ServiceLoaderMethods {

    private ServiceLoaderMethods() {
    }

    public static <S> Optional<S> findFirst(ServiceLoader<S> self) {
        Iterator<S> services = self.iterator();
        return services.hasNext() ? Optional.of(services.next()) : Optional.empty();
    }
}
