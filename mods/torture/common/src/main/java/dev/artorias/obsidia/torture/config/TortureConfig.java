package dev.artorias.obsidia.torture.config;

import dev.artorias.obsidia.core.config.ConfigFile;
import dev.artorias.obsidia.core.config.ModConfig;
import dev.artorias.obsidia.torture.ObsidiaTorture;

/**
 * Settings of Obsidia Torture stored in {@code config/obsidia_torture-server.json}, one section per device. Loading, saving
 * and the immutable current snapshot come from {@link ConfigFile}.
 */
public final class TortureConfig implements ModConfig {
    /**
     * File of the settings; its current snapshot is read with {@link #get()}.
     */
    public static final ConfigFile<TortureConfig> FILE = ConfigFile.createServer(ObsidiaTorture.MOD_ID, TortureConfig.class, TortureConfig::new);

    /**
     * Shackles settings.
     */
    public ShacklesConfig shackles = new ShacklesConfig();
    /**
     * Cage settings.
     */
    public CageConfig cage = new CageConfig();
    /**
     * Pillory settings.
     */
    public PilloryConfig pillory = new PilloryConfig();
    /**
     * Guillotine settings.
     */
    public GuillotineConfig guillotine = new GuillotineConfig();
    /**
     * Gallows settings.
     */
    public GallowsConfig gallows = new GallowsConfig();
    /**
     * Burning stake settings.
     */
    public BurningStakeConfig burningStake = new BurningStakeConfig();
    /**
     * Iron maiden settings.
     */
    public IronMaidenConfig ironMaiden = new IronMaidenConfig();

    /**
     * Whip settings.
     */
    public WhipConfig whip = new WhipConfig();

    /**
     * Creates settings with default values. Also used by Gson when reading the file.
     */
    public TortureConfig() {
    }

    /**
     * Returns the current settings. The returned object must not be modified.
     *
     * @return the current settings
     */
    public static TortureConfig get() {
        return FILE.get();
    }

    /**
     * Replaces missing sections with defaults and brings every value into its allowed range.
     */
    @Override
    public void validate() {
        if (this.shackles == null)
            this.shackles = new ShacklesConfig();

        if (this.cage == null)
            this.cage = new CageConfig();

        if (this.pillory == null)
            this.pillory = new PilloryConfig();

        if (this.guillotine == null)
            this.guillotine = new GuillotineConfig();

        if (this.gallows == null)
            this.gallows = new GallowsConfig();

        if (this.burningStake == null)
            this.burningStake = new BurningStakeConfig();

        if (this.ironMaiden == null)
            this.ironMaiden = new IronMaidenConfig();

        if (this.whip == null)
            this.whip = new WhipConfig();

        this.shackles.validate();
        this.cage.validate();
        this.pillory.validate();
        this.guillotine.validate();
        this.gallows.validate();
        this.burningStake.validate();
        this.ironMaiden.validate();
        this.whip.validate();
    }
}
