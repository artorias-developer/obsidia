package dev.artorias.obsidia.furniture.block;

/**
 * What a right click on a table does with its cloth.
 */
public enum ClothAction {
    /**
     * Lays the held cloth, the old one goes back to the player.
     */
    COVER,
    /**
     * Takes the cloth off.
     */
    UNCOVER,
    /**
     * Dyes the cloth with the held dye.
     */
    DYE
}
