package dev.artorias.obsidia.siege.mixin;

import dev.artorias.obsidia.siege.entity.HiveBee;
import dev.artorias.obsidia.siege.entity.HiveBees;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.animal.Bee;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Common mixin into bees: saves the age of a bee released by a catapult beehive ({@link HiveBees#TAG}), since vanilla
 * does not save the tick counter of an entity, so the configured lifetime of such a bee is counted across saves. Other
 * bees save nothing more.
 */
@Mixin(Bee.class)
public abstract class BeeMixin implements HiveBee {
    @Unique
    private int obsidia$savedHiveAge;

    /**
     * Never called: Mixin does not instantiate mixin classes, it merges their members into the target class.
     */
    private BeeMixin() {
    }

    /**
     * Returns the saved age plus the ticks since the bee was loaded.
     *
     * @return the age of the bee, in ticks
     */
    @Override
    public int obsidia$getHiveAge() {
        return this.obsidia$savedHiveAge + ((Bee) (Object) this).tickCount;
    }

    /**
     * Saves the age of a bee released by a beehive.
     *
     * @param tag  entity data to write into
     * @param info callback info, unused
     */
    @Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
    private void obsidia$saveHiveAge(CompoundTag tag, CallbackInfo info) {
        if (((Bee) (Object) this).getTags().contains(HiveBees.TAG))
            tag.putInt(HiveBees.AGE_TAG, obsidia$getHiveAge());
    }

    /**
     * Restores the age of a bee released by a beehive; other bees read 0.
     *
     * @param tag  saved entity data
     * @param info callback info, unused
     */
    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
    private void obsidia$loadHiveAge(CompoundTag tag, CallbackInfo info) {
        this.obsidia$savedHiveAge = Math.max(0, tag.getInt(HiveBees.AGE_TAG));
    }
}
