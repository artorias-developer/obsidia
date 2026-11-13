package dev.artorias.obsidia.registry;

import dev.artorias.obsidia.Obsidia;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;

public final class ModCreativeTabs {
	public static final CreativeModeTab OBSIDIA = Registry.register(
			BuiltInRegistries.CREATIVE_MODE_TAB,
			Obsidia.id("obsidia"),
			FabricItemGroup.builder()
					.title(Component.translatable("itemGroup.obsidia"))
					.icon(() -> new ItemStack(ModItems.BALLISTA))
					.displayItems((params, output) -> {
						output.accept(ModItems.BALLISTA);
						output.accept(ModItems.BALLISTA_ARROW);
						output.accept(ModItems.WOODEN_BEAM);
						output.accept(ModItems.IRON_RING);
					})
					.build()
	);

	private ModCreativeTabs() {}

	/**
	 * Forces class loading so the static registrations run during mod initialization.
	 */
	public static void init() {}
}
