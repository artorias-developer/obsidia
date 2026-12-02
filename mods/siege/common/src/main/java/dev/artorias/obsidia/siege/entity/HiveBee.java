package dev.artorias.obsidia.siege.entity;

/**
 * Bee whose age as a bee released by a catapult beehive ({@link HiveBees}) is saved with it, so its lifetime goes on
 * after the bee is read from disk instead of starting again. Every bee implements it through
 * {@link dev.artorias.obsidia.siege.mixin.BeeMixin}.
 */
public interface HiveBee {
    /**
     * Returns how long the bee has existed in total: the ticks saved with it plus the ticks since it was loaded.
     *
     * @return the age of the bee, in ticks
     */
    int obsidia$getHiveAge();
}
