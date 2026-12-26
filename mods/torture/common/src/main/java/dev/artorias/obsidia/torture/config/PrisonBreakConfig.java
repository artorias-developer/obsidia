package dev.artorias.obsidia.torture.config;

import dev.artorias.obsidia.core.config.ModConfig;
import dev.artorias.obsidia.torture.capture.Prisons;
import dev.artorias.obsidia.torture.network.s2c.BreakHardness;

/**
 * Breaking settings every prison block section of {@link TortureConfig} has: whether players can break it and its
 * hardness while empty and while someone is held in it.
 */
public abstract class PrisonBreakConfig {
    /**
     * Lowest allowed hardness, that of the weakest vanilla blocks such as torches: broken at once.
     */
    public static final float MIN_BREAK_HARDNESS = 0.0F;
    /**
     * Highest allowed hardness, that of the hardest breakable vanilla block, reinforced deepslate.
     */
    public static final float MAX_BREAK_HARDNESS = 55.0F;
    /**
     * Default {@link #breakHardness}, a few seconds by bare hand.
     */
    public static final float DEFAULT_BREAK_HARDNESS = 4.0F;
    /**
     * Default {@link #occupiedBreakHardness}, a minute by bare hand.
     */
    public static final float DEFAULT_OCCUPIED_BREAK_HARDNESS = 40.0F;

    /**
     * Lowest allowed {@link #escapeTime}, nobody gets out alone.
     */
    public static final float MIN_ESCAPE_TIME = 0.0F;
    /**
     * Highest allowed {@link #escapeTime}.
     */
    public static final float MAX_ESCAPE_TIME = 120.0F;
    /**
     * Default {@link #escapeTime}.
     */
    public static final float DEFAULT_ESCAPE_TIME = 10.0F;
    /**
     * Lowest allowed {@link #escapeCooldown}, the next attempt can follow at once.
     */
    public static final float MIN_ESCAPE_COOLDOWN = 0.0F;
    /**
     * Highest allowed {@link #escapeCooldown}.
     */
    public static final float MAX_ESCAPE_COOLDOWN = 600.0F;
    /**
     * Default {@link #escapeCooldown}.
     */
    public static final float DEFAULT_ESCAPE_COOLDOWN = 30.0F;
    /**
     * Lowest allowed {@link #mobEscapeChance}, no mob tries to get out.
     */
    public static final int MIN_MOB_ESCAPE_CHANCE = 0;
    /**
     * Highest allowed {@link #mobEscapeChance}, every mob tries to get out.
     */
    public static final int MAX_MOB_ESCAPE_CHANCE = 100;
    /**
     * Default {@link #mobEscapeChance}.
     */
    public static final int DEFAULT_MOB_ESCAPE_CHANCE = 30;

    /**
     * Whether players can break the block; creative players always can. Its prisoner never can.
     */
    public boolean breakable = true;
    /**
     * Block hardness used when nobody is held in the block.
     */
    public float breakHardness = DEFAULT_BREAK_HARDNESS;
    /**
     * Block hardness used while someone is held in the block.
     */
    public float occupiedBreakHardness = DEFAULT_OCCUPIED_BREAK_HARDNESS;
    /**
     * Seconds a player held in the unlocked block has to hold the sneak key to get out, and a mob to struggle; 0 for
     * never.
     */
    public float escapeTime = DEFAULT_ESCAPE_TIME;
    /**
     * Seconds a player has to wait after a failed attempt to get out.
     */
    public float escapeCooldown = DEFAULT_ESCAPE_COOLDOWN;
    /**
     * Whether mobs can try to get out too.
     */
    public boolean mobEscape = true;
    /**
     * Chance that a mob tries to get out when it is put in, in percent.
     */
    public int mobEscapeChance = DEFAULT_MOB_ESCAPE_CHANCE;

    /**
     * Creates settings with default values.
     */
    protected PrisonBreakConfig() {
    }

    /**
     * Returns the hardness breaking uses.
     *
     * @param occupied whether someone is held in the block
     * @return {@link #occupiedBreakHardness} or {@link #breakHardness}, or {@link Prisons#UNBREAKABLE} when not
     *         {@link #breakable}
     */
    public float getHardness(boolean occupied) {
        if (!this.breakable)
            return Prisons.UNBREAKABLE;

        return occupied ? this.occupiedBreakHardness : this.breakHardness;
    }

    /**
     * Returns both hardnesses breaking uses, sent to clients.
     *
     * @return the hardness while empty and while occupied, see {@link #getHardness(boolean)}
     */
    public BreakHardness getHardness() {
        return new BreakHardness(getHardness(false), getHardness(true));
    }

    /**
     * Brings every value into its allowed range.
     */
    public void validate() {
        this.breakHardness = ModConfig.clamp(this.breakHardness, DEFAULT_BREAK_HARDNESS, MIN_BREAK_HARDNESS, MAX_BREAK_HARDNESS);
        this.occupiedBreakHardness = ModConfig.clamp(this.occupiedBreakHardness, DEFAULT_OCCUPIED_BREAK_HARDNESS, MIN_BREAK_HARDNESS,
                MAX_BREAK_HARDNESS);
        this.escapeTime = ModConfig.clamp(this.escapeTime, DEFAULT_ESCAPE_TIME, MIN_ESCAPE_TIME, MAX_ESCAPE_TIME);
        this.escapeCooldown = ModConfig.clamp(this.escapeCooldown, DEFAULT_ESCAPE_COOLDOWN, MIN_ESCAPE_COOLDOWN, MAX_ESCAPE_COOLDOWN);
        this.mobEscapeChance = ModConfig.clamp(this.mobEscapeChance, MIN_MOB_ESCAPE_CHANCE, MAX_MOB_ESCAPE_CHANCE);
    }
}
