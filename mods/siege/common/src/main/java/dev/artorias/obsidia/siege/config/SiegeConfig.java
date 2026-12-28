package dev.artorias.obsidia.siege.config;

import dev.artorias.obsidia.core.config.ConfigFile;
import dev.artorias.obsidia.core.config.ModConfig;
import dev.artorias.obsidia.siege.ObsidiaSiege;

/**
 * Settings of Obsidia Siege stored in {@code config/obsidia_siege-server.json}, one section per weapon (the mantlet
 * and the cloud ladder included) and one for the repair hammer. Loading, saving and the immutable current snapshot come from {@link ConfigFile}.
 */
public final class SiegeConfig implements ModConfig {
    /**
     * File of the settings; its current snapshot is read with {@link #get()}.
     */
    public static final ConfigFile<SiegeConfig> FILE = ConfigFile.createServer(ObsidiaSiege.MOD_ID, SiegeConfig.class, SiegeConfig::new);

    /**
     * Ballista settings.
     */
    public BallistaConfig ballista = new BallistaConfig();
    /**
     * Cannon settings.
     */
    public CannonConfig cannon = new CannonConfig();
    /**
     * Multi-barrel cannon settings.
     */
    public MultiBarrelCannonConfig multiBarrelCannon = new MultiBarrelCannonConfig();
    /**
     * Catapult settings.
     */
    public CatapultConfig catapult = new CatapultConfig();
    /**
     * Battering ram settings.
     */
    public BatteringRamConfig batteringRam = new BatteringRamConfig();
    /**
     * Mantlet settings.
     */
    public MantletConfig mantlet = new MantletConfig();
    /**
     * Cloud ladder settings.
     */
    public CloudLadderConfig cloudLadder = new CloudLadderConfig();
    /**
     * Repair hammer settings.
     */
    public RepairHammerConfig repairHammer = new RepairHammerConfig();

    /**
     * Creates settings with default values. Also used by Gson when reading the file.
     */
    public SiegeConfig() {
    }

    /**
     * Returns the current settings. The returned object must not be modified.
     *
     * @return the current settings
     */
    public static SiegeConfig get() {
        return FILE.get();
    }

    /**
     * Replaces missing sections with defaults and brings every value into its allowed range.
     */
    @Override
    public void validate() {
        if (this.ballista == null)
            this.ballista = new BallistaConfig();

        this.ballista.validate();

        if (this.cannon == null)
            this.cannon = new CannonConfig();

        this.cannon.validate();

        if (this.multiBarrelCannon == null)
            this.multiBarrelCannon = new MultiBarrelCannonConfig();

        this.multiBarrelCannon.validate();

        if (this.catapult == null)
            this.catapult = new CatapultConfig();

        this.catapult.validate();

        if (this.batteringRam == null)
            this.batteringRam = new BatteringRamConfig();

        this.batteringRam.validate();

        if (this.mantlet == null)
            this.mantlet = new MantletConfig();

        this.mantlet.validate();

        if (this.cloudLadder == null)
            this.cloudLadder = new CloudLadderConfig();

        this.cloudLadder.validate();

        if (this.repairHammer == null)
            this.repairHammer = new RepairHammerConfig();

        this.repairHammer.validate();
    }
}
