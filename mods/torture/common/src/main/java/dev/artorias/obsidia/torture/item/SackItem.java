package dev.artorias.obsidia.torture.item;

import dev.artorias.obsidia.torture.capture.Sacks;
import net.minecraft.core.Holder;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Equipable;
import net.minecraft.world.item.Item;

/**
 * Sack put over the head of a prisoner with a right click; the rules live in {@link Sacks}. Worn, it is an ordinary item
 * in the head slot, so vanilla saves it, sends it to every client, plays its sound and drops it on death.
 */
public class SackItem extends Item implements Equipable {
    /**
     * Creates the item.
     *
     * @param properties item properties
     */
    public SackItem(Properties properties) {
        super(properties);
    }

    /**
     * Returns the slot the sack is worn in.
     *
     * @return the head slot
     */
    @Override
    public EquipmentSlot getEquipmentSlot() {
        return EquipmentSlot.HEAD;
    }

    /**
     * Returns the sound vanilla plays for everyone when the sack is put on.
     *
     * @return the sound of leather armor
     */
    @Override
    public Holder<SoundEvent> getEquipSound() {
        return SoundEvents.ARMOR_EQUIP_LEATHER;
    }
}
