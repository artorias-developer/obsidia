package dev.artorias.obsidia.siege.entity;

/**
 * Living entity whose entangled state ({@link dev.artorias.obsidia.siege.registry.ModMobEffects#ENTANGLED}) is synced
 * to every client tracking it, so all players see the ropes on its legs. Every living entity implements it through
 * {@link dev.artorias.obsidia.siege.mixin.LivingEntityMixin}.
 */
public interface EntangledEntity {
    /**
     * Tells whether the entity has the entangled effect, on the server and on every client tracking it.
     *
     * @return whether the entity is entangled
     */
    boolean obsidia$isEntangled();
}
