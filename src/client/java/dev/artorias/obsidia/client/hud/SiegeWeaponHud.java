package dev.artorias.obsidia.client.hud;

import com.mojang.blaze3d.systems.RenderSystem;
import dev.artorias.obsidia.client.siege.SiegeWeaponControls;
import dev.artorias.obsidia.entity.siege.SiegeWeaponEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * Client HUD of an operated siege weapon: the ammo bar in place of the hotbar and the weapon health in place of the
 * food bar, drawn with vanilla sprites.
 */
public final class SiegeWeaponHud {
	private static final ResourceLocation HOTBAR = ResourceLocation.withDefaultNamespace("hud/hotbar");
	private static final ResourceLocation HOTBAR_SELECTION = ResourceLocation.withDefaultNamespace("hud/hotbar_selection");
	private static final ResourceLocation HEART_CONTAINER = ResourceLocation.withDefaultNamespace("hud/heart/vehicle_container");
	private static final ResourceLocation HEART_FULL = ResourceLocation.withDefaultNamespace("hud/heart/vehicle_full");
	private static final ResourceLocation HEART_HALF = ResourceLocation.withDefaultNamespace("hud/heart/vehicle_half");

	private static final int HOTBAR_TEXTURE_WIDTH = 182;
	private static final int HOTBAR_HEIGHT = 22;
	private static final int CELL = 20;

	/**
	 * Prevents instantiation; the class only holds static drawing methods.
	 */
	private SiegeWeaponHud() {}

	/**
	 * Draws the ammo bar in place of the hotbar: {@link SiegeWeaponEntity#AMMO_BAR_SIZE} cells cut from the vanilla
	 * hotbar texture, filled with the first matching ammo stacks of the inventory (cached per tick by
	 * {@link SiegeWeaponControls#getAmmoSlots()}), with the vanilla selection frame.
	 *
	 * @param graphics GUI graphics to draw with
	 * @param player   local player whose inventory stacks fill the cells
	 * @param weapon   the weapon the player operates
	 */
	public static void renderAmmoBar(GuiGraphics graphics, Player player, SiegeWeaponEntity weapon) {
		int cells = SiegeWeaponEntity.AMMO_BAR_SIZE;
		int width = cells * CELL + 2;
		int left = graphics.guiWidth() / 2 - width / 2;
		int top = graphics.guiHeight() - HOTBAR_HEIGHT;

		RenderSystem.enableBlend();
		graphics.pose().pushPose();
		graphics.pose().translate(0.0F, 0.0F, -90.0F);
		graphics.blitSprite(HOTBAR, HOTBAR_TEXTURE_WIDTH, HOTBAR_HEIGHT, 0, 0, left, top, width - 1, HOTBAR_HEIGHT);
		graphics.blitSprite(HOTBAR, HOTBAR_TEXTURE_WIDTH, HOTBAR_HEIGHT, HOTBAR_TEXTURE_WIDTH - 1, 0, left + width - 1, top, 1, HOTBAR_HEIGHT);
		graphics.blitSprite(HOTBAR_SELECTION, left - 1 + SiegeWeaponControls.getSelectedAmmo() * CELL, top - 1, 24, 23);
		graphics.pose().popPose();
		RenderSystem.disableBlend();

		int[] slots = SiegeWeaponControls.getAmmoSlots();
		int count = SiegeWeaponControls.getAmmoSlotCount();

		for (int i = 0; i < count; i++) {
			ItemStack stack = player.getInventory().getItem(slots[i]);
			int x = left + 3 + i * CELL;
			int y = top + 3;

			graphics.renderItem(player, stack, x, y, i + 1);
			graphics.renderItemDecorations(Minecraft.getInstance().font, stack, x, y);
		}
	}

	/**
	 * Draws the weapon health with vanilla mount hearts in place of the food bar, exactly like a horse:
	 * rows of 10 hearts growing upwards, 2 health points per heart.
	 *
	 * @param graphics GUI graphics to draw with
	 * @param weapon   weapon whose current and maximum health are drawn
	 */
	public static void renderHealth(GuiGraphics graphics, SiegeWeaponEntity weapon) {
		int health = Mth.ceil(weapon.getHealth());
		int hearts = Mth.ceil(weapon.getMaxHealth() / 2.0F);
		int right = graphics.guiWidth() / 2 + 91;
		int y = graphics.guiHeight() - 39;

		RenderSystem.enableBlend();

		for (int rowStart = 0; hearts > 0; rowStart += 20) {
			int inRow = Math.min(hearts, 10);

			hearts -= inRow;

			for (int i = 0; i < inRow; i++) {
				int x = right - i * 8 - 9;
				int point = i * 2 + 1 + rowStart;

				graphics.blitSprite(HEART_CONTAINER, x, y, 9, 9);

				if (point < health)
					graphics.blitSprite(HEART_FULL, x, y, 9, 9);
				else if (point == health)
					graphics.blitSprite(HEART_HALF, x, y, 9, 9);
			}

			y -= 10;
		}

		RenderSystem.disableBlend();
	}
}
