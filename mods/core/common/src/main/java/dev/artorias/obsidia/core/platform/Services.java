package dev.artorias.obsidia.core.platform;

import java.util.ServiceLoader;

/**
 * Loads the loader-specific implementations of the platform interfaces of the core. Every loader part of the core
 * names its implementation in {@code META-INF/services}.
 */
public final class Services {
    /**
     * Prevents instantiation; the class only holds static helpers.
     */
    private Services() {
    }

    /**
     * Loads the single implementation of a platform interface.
     *
     * @param type platform interface
     * @param <T>  platform interface class
     * @return the implementation provided by the running loader
     * @throws IllegalStateException if the loader part provides no implementation
     */
    public static <T> T load(Class<T> type) {
        return ServiceLoader.load(type, type.getClassLoader()).findFirst()
                .orElseThrow(() -> new IllegalStateException("No implementation of " + type.getName() + " for the running loader"));
    }
}
