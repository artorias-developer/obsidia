package dev.artorias.obsidia.siege.entity.siege.base;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import org.jetbrains.annotations.Nullable;

/**
 * The sounds each client plays while a siege weapon reloads, derived from its synced state (see
 * {@link SiegeWeaponEntity#getReloadSounds()}): a repeating sound every {@code interval} ticks while drawing, a
 * finishing sound {@link SiegeWeaponEntity#DRAW_END_SOUND_TICKS} ticks before the end and a closing sound when the
 * weapon is drawn. The finishing and the closing sound may be left out.
 *
 * @param repeat        sound repeated while drawing
 * @param repeatPitch   pitch of the repeated sound
 * @param interval      ticks between two repeated sounds, at least 1
 * @param finish        sound played shortly before drawing ends, or null for none
 * @param finishPitch   pitch of the finishing sound
 * @param closing       sound played when the weapon is drawn, or null for none
 * @param closingPitch  pitch of the closing sound
 */
public record ReloadSounds(SoundEvent repeat, float repeatPitch, int interval, @Nullable SoundEvent finish, float finishPitch,
        @Nullable SoundEvent closing, float closingPitch) {
    /**
     * A string weapon drawn with a winch: the crossbow loading sounds, low.
     */
    public static final ReloadSounds STRING = new ReloadSounds(SoundEvents.CROSSBOW_LOADING_START.value(), 0.6F,
            SiegeWeaponEntity.DRAW_SOUND_INTERVAL, SoundEvents.CROSSBOW_LOADING_MIDDLE.value(), 0.8F,
            SoundEvents.CROSSBOW_LOADING_END.value(), 0.6F);
    /**
     * An iron cannon swabbed and rammed: the deep scrubbing of a brush while swabbing, the heavy thud of a netherite
     * block as the ball goes down the barrel before the end and the clunk of an iron trapdoor when it is loaded.
     */
    public static final ReloadSounds IRON = new ReloadSounds(SoundEvents.BRUSH_GENERIC, 0.5F, 20,
            SoundEvents.NETHERITE_BLOCK_PLACE, 0.6F, SoundEvents.IRON_TRAPDOOR_CLOSE, 0.6F);
    /**
     * A beam pulled back on ropes by hand: only a deep crossbow creak while pulling, nothing at the end.
     */
    public static final ReloadSounds ROPE = new ReloadSounds(SoundEvents.CROSSBOW_LOADING_START.value(), 0.4F,
            SiegeWeaponEntity.DRAW_SOUND_INTERVAL, null, 0.0F, null, 0.0F);
}
