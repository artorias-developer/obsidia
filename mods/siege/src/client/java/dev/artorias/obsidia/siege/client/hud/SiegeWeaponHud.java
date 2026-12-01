package dev.artorias.obsidia.siege.client.hud;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import dev.artorias.obsidia.siege.client.siege.SiegeWeaponControls;
import dev.artorias.obsidia.siege.entity.siege.base.SiegeWeaponEntity;
import dev.artorias.obsidia.siege.entity.siege.base.SiegeWeaponProperties;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Client HUD of an operated siege weapon: the ammo bar in place of the hotbar (none for a weapon without ammo; with a propellant slot on its right for
 * weapons that need one, the charges loaded in a weapon holding several at once on its left, and the seats on its left for weapons with the ammo seat enabled), the weapon health in place of the food bar, drawn with vanilla sprites, and the reload
 * crosshair.
 */
public final class SiegeWeaponHud {
    private static final ResourceLocation HOTBAR = ResourceLocation.withDefaultNamespace("hud/hotbar");
    private static final ResourceLocation HOTBAR_SELECTION = ResourceLocation.withDefaultNamespace("hud/hotbar_selection");
    private static final ResourceLocation HOTBAR_OFFHAND_RIGHT = ResourceLocation.withDefaultNamespace("hud/hotbar_offhand_right");
    private static final ResourceLocation HOTBAR_OFFHAND_LEFT = ResourceLocation.withDefaultNamespace("hud/hotbar_offhand_left");
    private static final ResourceLocation CROSSHAIR = ResourceLocation.withDefaultNamespace("hud/crosshair");
    private static final ResourceLocation HEART_CONTAINER = ResourceLocation.withDefaultNamespace("hud/heart/vehicle_container");
    private static final ResourceLocation HEART_FULL = ResourceLocation.withDefaultNamespace("hud/heart/vehicle_full");
    private static final ResourceLocation HEART_HALF = ResourceLocation.withDefaultNamespace("hud/heart/vehicle_half");

    private static final int HOTBAR_TEXTURE_WIDTH = 182;
    private static final int HOTBAR_HEIGHT = 22;
    private static final int CELL = 20;
    private static final int HOTBAR_BORDER = 1;
    private static final int SELECTION_OVERHANG = 1;
    private static final int SELECTION_WIDTH = 24;
    private static final int SELECTION_HEIGHT = 23;
    private static final int ITEM_INSET = 3;
    private static final float BACKGROUND_Z = -90.0F;
    private static final float COUNT_TEXT_Z = 200.0F;
    private static final int COUNT_TEXT_RIGHT = 17;
    private static final int COUNT_TEXT_TOP = 9;
    private static final int COUNT_COLOR = 0xFFFFFF;
    private static final int PROPELLANT_SLOT_WIDTH = 29;
    private static final int PROPELLANT_SLOT_HEIGHT = 24;
    private static final int PROPELLANT_ITEM_X = 10;
    private static final int CHARGES_ITEM_X = 3;
    private static final int CROSSHAIR_SIZE = 15;
    private static final int RING_RADIUS = 5;
    private static final int RING_DONE_COLOR = 0xFFFFFFFF;
    private static final int RING_PENDING_COLOR = 0xFF404040;
    private static final int EMPTY_COUNT_COLOR = 0xFF5555;
    private static final int HEALTH_RIGHT_OFFSET = 91;
    private static final int HEALTH_BOTTOM_OFFSET = 39;
    private static final int HEART_SIZE = 9;
    private static final int HEART_SPACING = 8;
    private static final int HEART_ROW_SPACING = 10;
    private static final int HEARTS_PER_ROW = 10;
    private static final int MAX_HEART_ROWS = 2;
    private static final int HEALTH_PER_HEART = 2;
    private static final int SEAT_BAR_GAP = 6;
    private static final int SEAT_NUMBER_INSET = 1;
    private static final int FACE_SIZE = 8;
    private static final int FACE_INSET = 9;
    private static final int ICON_SIZE = 16;
    private static final int COOLDOWN_COLOR = 0x7FFFFFFF;
    private static final String[] SEAT_NUMBERS = {"1", "2"};
    private static final int[] RING = buildRing();
    private static ItemStack propellantIcon = ItemStack.EMPTY;
    private static int propellantTextCount = -1;
    private static String propellantText = "";
    private static int chargesTextCount = -1;
    private static String chargesText = "";

    /**
     * Prevents instantiation; the class only holds static drawing methods.
     */
    private SiegeWeaponHud() {
    }

    /**
     * Draws the ammo bar in place of the hotbar: {@link SiegeWeaponEntity#AMMO_BAR_SIZE} cells cut from the vanilla
     * hotbar texture, filled with the first matching ammo stacks of the inventory (cached per tick by
     * {@link SiegeWeaponControls#getAmmoSlots()}), with the vanilla selection frame. A weapon without ammo
     * ({@link dev.artorias.obsidia.siege.entity.siege.base.SiegeWeaponProperties#usesAmmo()} false) shows no bar.
     *
     * @param graphics    GUI graphics to draw with
     * @param player      local player whose inventory stacks fill the cells
     * @param weapon      the weapon the player operates
     * @param partialTick fraction of the current tick, for the seat cooldown overlay
     */
    public static void renderAmmoBar(GuiGraphics graphics, Player player, SiegeWeaponEntity weapon, float partialTick) {
        if (!weapon.getProperties().usesAmmo())
            return;

        int cells = SiegeWeaponEntity.AMMO_BAR_SIZE;
        int width = barWidth(cells);
        int left = graphics.guiWidth() / 2 - width / 2;
        int top = graphics.guiHeight() - HOTBAR_HEIGHT;

        renderBar(graphics, left, top, cells, SiegeWeaponControls.getSelectedAmmo());

        int[] slots = SiegeWeaponControls.getAmmoSlots();
        int count = SiegeWeaponControls.getAmmoSlotCount();

        for (int i = 0; i < count; i++) {
            ItemStack stack = player.getInventory().getItem(slots[i]);
            int x = left + ITEM_INSET + i * CELL;
            int y = top + ITEM_INSET;

            graphics.renderItem(player, stack, x, y, i + 1);
            graphics.renderItemDecorations(Minecraft.getInstance().font, stack, x, y);
        }

        Item propellant = weapon.getPropellant();

        if (propellant != null)
            renderPropellant(graphics, player, propellant, left + width, top);

        int leftEdge = left;

        if (weapon.getChargeCapacity() > 1) {
            renderCharges(graphics, player, weapon, left, top);
            leftEdge -= PROPELLANT_SLOT_WIDTH;
        }

        if (weapon.isAmmoSeatEnabled())
            renderSeats(graphics, player, weapon, leftEdge - SEAT_BAR_GAP, top, partialTick);
    }

    /**
     * Returns the width of a bar drawn by {@link #renderBar}.
     *
     * @param cells number of cells
     * @return width in GUI pixels, the cells and both borders
     */
    private static int barWidth(int cells) {
        return cells * CELL + 2 * HOTBAR_BORDER;
    }

    /**
     * Draws the background of a vanilla-looking hotbar with the given number of cells, cut from the hotbar sprite with
     * its right border, and the selection frame around one cell.
     *
     * @param graphics GUI graphics to draw with
     * @param left     left edge of the bar
     * @param top      top edge of the bar
     * @param cells    number of cells
     * @param selected index of the framed cell, or a negative value for none
     */
    private static void renderBar(GuiGraphics graphics, int left, int top, int cells, int selected) {
        int width = barWidth(cells);

        RenderSystem.enableBlend();
        graphics.pose().pushPose();
        graphics.pose().translate(0.0F, 0.0F, BACKGROUND_Z);
        graphics.blitSprite(HOTBAR, HOTBAR_TEXTURE_WIDTH, HOTBAR_HEIGHT, 0, 0, left, top, width - HOTBAR_BORDER, HOTBAR_HEIGHT);
        graphics.blitSprite(HOTBAR, HOTBAR_TEXTURE_WIDTH, HOTBAR_HEIGHT, HOTBAR_TEXTURE_WIDTH - HOTBAR_BORDER, 0,
                left + width - HOTBAR_BORDER, top, HOTBAR_BORDER, HOTBAR_HEIGHT);

        if (selected >= 0)
            graphics.blitSprite(HOTBAR_SELECTION, left - SELECTION_OVERHANG + selected * CELL, top - SELECTION_OVERHANG, SELECTION_WIDTH, SELECTION_HEIGHT);

        graphics.pose().popPose();
        RenderSystem.disableBlend();
    }

    /**
     * Draws the seats of the weapon to the left of the ammo bar, cut from the vanilla hotbar texture like the ammo bar:
     * the gunner seat, then the ammo seat, each with its number in the upper left corner. A taken seat shows the face
     * of the player in it in its lower right corner, and the seat of the local player has the vanilla selection
     * frame. The empty ammo seat of an undrawn weapon is covered by the vanilla item cooldown overlay, which shrinks
     * downwards as the weapon reloads ({@link SiegeWeaponEntity#getReloadProgress}) and is gone once it can be taken.
     *
     * @param graphics    GUI graphics to draw with
     * @param player      local player, whose seat gets the selection frame
     * @param weapon      the weapon the player rides
     * @param right       right edge of the seats
     * @param top         top of the ammo bar
     * @param partialTick fraction of the current tick, so the overlay shrinks smoothly
     */
    private static void renderSeats(GuiGraphics graphics, Player player, SiegeWeaponEntity weapon, int right, int top, float partialTick) {
        Font font = Minecraft.getInstance().font;
        int seats = Math.min(weapon.getSeatCount(), SEAT_NUMBERS.length);
        int width = barWidth(seats);
        int left = right - width;
        int ownSeat = weapon.getSeat(player);

        renderBar(graphics, left, top, seats, ownSeat < seats ? ownSeat : -1);

        for (int seat = 0; seat < seats; seat++) {
            int x = left + ITEM_INSET + seat * CELL;
            int y = top + ITEM_INSET;
            Entity occupant = seat == SiegeWeaponEntity.SEAT_GUNNER ? weapon.getGunner() : weapon.getAmmoSeatPassenger();

            graphics.drawString(font, SEAT_NUMBERS[seat], x + SEAT_NUMBER_INSET, y + SEAT_NUMBER_INSET, COUNT_COLOR, true);

            if (occupant instanceof AbstractClientPlayer occupantPlayer)
                PlayerFaceRenderer.draw(graphics, occupantPlayer.getSkin(), x + FACE_INSET, y + FACE_INSET, FACE_SIZE);

            if (seat == SiegeWeaponEntity.SEAT_AMMO && occupant == null && !weapon.isLoaded())
                renderSeatCooldown(graphics, x, y, 1.0F - weapon.getReloadProgress(partialTick));
        }
    }

    /**
     * Draws the vanilla item cooldown overlay over a seat: a translucent white block over the lower part of the
     * icon area, as high as the share of the reload still to go.
     *
     * @param graphics  GUI graphics to draw with
     * @param x         left edge of the icon area
     * @param y         top of the icon area
     * @param remaining share of the reload still to go, from 0 to 1
     */
    private static void renderSeatCooldown(GuiGraphics graphics, int x, int y, float remaining) {
        if (remaining <= 0.0F)
            return;

        int top = y + Mth.floor(ICON_SIZE * (1.0F - remaining));

        graphics.fill(RenderType.guiOverlay(), x, top, x + ICON_SIZE, top + Mth.ceil(ICON_SIZE * remaining), COOLDOWN_COLOR);
    }

    /**
     * Draws the propellant slot to the right of the ammo bar, with the vanilla offhand slot frame: the propellant icon
     * and the total amount the player carries ({@link SiegeWeaponControls#getPropellantCount()}), in red when there is
     * none. The count may exceed a stack, so it is drawn as text like the vanilla stack count. The icon stack is
     * created once and reused while the propellant stays the same.
     *
     * @param graphics   GUI graphics to draw with
     * @param player     local player, used for the item model
     * @param propellant item spent on every shot
     * @param left       left edge of the slot, the right edge of the ammo bar
     * @param barTop     top of the ammo bar
     */
    private static void renderPropellant(GuiGraphics graphics, Player player, Item propellant, int left, int barTop) {
        Font font = Minecraft.getInstance().font;
        int count = SiegeWeaponControls.getPropellantCount();
        int x = left + PROPELLANT_ITEM_X;
        int y = barTop + ITEM_INSET;
        String text = getPropellantText(count);

        if (!propellantIcon.is(propellant))
            propellantIcon = new ItemStack(propellant);

        RenderSystem.enableBlend();
        graphics.pose().pushPose();
        graphics.pose().translate(0.0F, 0.0F, BACKGROUND_Z);
        graphics.blitSprite(HOTBAR_OFFHAND_RIGHT, left, barTop - SELECTION_OVERHANG, PROPELLANT_SLOT_WIDTH, PROPELLANT_SLOT_HEIGHT);
        graphics.pose().popPose();
        RenderSystem.disableBlend();

        graphics.renderItem(player, propellantIcon, x, y, SiegeWeaponEntity.AMMO_BAR_SIZE + 1);
        graphics.pose().pushPose();
        graphics.pose().translate(0.0F, 0.0F, COUNT_TEXT_Z);
        graphics.drawString(font, text, x + COUNT_TEXT_RIGHT - font.width(text), y + COUNT_TEXT_TOP,
                count > 0 ? COUNT_COLOR : EMPTY_COUNT_COLOR, true);
        graphics.pose().popPose();
    }

    /**
     * Draws the charges loaded in a weapon that holds several at once ({@link SiegeWeaponEntity#getChargeCapacity()})
     * in a slot left of the ammo bar, with the vanilla offhand slot frame: the loaded ammo and the number of charges
     * left, drawn as text like the vanilla stack count, also for a single charge; an empty slot with a red 0 when none
     * is left. The count is the loaded ammo stack's, synced by the server.
     *
     * @param graphics GUI graphics to draw with
     * @param player   local player, used for the item model
     * @param weapon   the weapon the player operates
     * @param barLeft  left edge of the ammo bar, the right edge of the slot
     * @param barTop   top of the ammo bar
     */
    private static void renderCharges(GuiGraphics graphics, Player player, SiegeWeaponEntity weapon, int barLeft, int barTop) {
        Font font = Minecraft.getInstance().font;
        ItemStack loaded = weapon.getLoadedAmmo();
        int count = loaded.getCount();
        int left = barLeft - PROPELLANT_SLOT_WIDTH;
        int x = left + CHARGES_ITEM_X;
        int y = barTop + ITEM_INSET;
        String text = getChargesText(count);

        RenderSystem.enableBlend();
        graphics.pose().pushPose();
        graphics.pose().translate(0.0F, 0.0F, BACKGROUND_Z);
        graphics.blitSprite(HOTBAR_OFFHAND_LEFT, left, barTop - SELECTION_OVERHANG, PROPELLANT_SLOT_WIDTH, PROPELLANT_SLOT_HEIGHT);
        graphics.pose().popPose();
        RenderSystem.disableBlend();

        if (!loaded.isEmpty())
            graphics.renderItem(player, loaded, x, y, 0);

        graphics.pose().pushPose();
        graphics.pose().translate(0.0F, 0.0F, COUNT_TEXT_Z);
        graphics.drawString(font, text, x + COUNT_TEXT_RIGHT - font.width(text), y + COUNT_TEXT_TOP,
                count > 0 ? COUNT_COLOR : EMPTY_COUNT_COLOR, true);
        graphics.pose().popPose();
    }

    /**
     * Returns the number of charges as text, built again only when it changes rather than every frame.
     *
     * @param count charges left
     * @return the count as text
     */
    private static String getChargesText(int count) {
        if (count != chargesTextCount) {
            chargesTextCount = count;
            chargesText = Integer.toString(count);
        }

        return chargesText;
    }

    /**
     * Returns the propellant count as text, built again only when the count changes rather than every frame.
     *
     * @param count number of propellant items the gunner carries
     * @return the count as text
     */
    private static String getPropellantText(int count) {
        if (count != propellantTextCount) {
            propellantTextCount = count;
            propellantText = Integer.toString(count);
        }

        return propellantText;
    }

    /**
     * Draws the reload crosshair of the operated weapon: the vanilla cross inside a ring that fills clockwise from the
     * top while the weapon reloads and is full when it is ready. The ring's radius of {@link #RING_RADIUS} pixels puts
     * it right against the tips of the cross, whose arms reach 4 pixels from its centre. It is drawn with the vanilla crosshair blending, which inverts the colours behind it, so it stays
     * visible on any background; the part of the ring still to fill is a faint inversion. The ring pixels are drawn
     * as one batch of quads.
     *
     * @param graphics    GUI graphics to draw with
     * @param weapon      the weapon the player operates
     * @param partialTick fraction of the current tick, so the ring fills smoothly
     */
    public static void renderReloadCrosshair(GuiGraphics graphics, SiegeWeaponEntity weapon, float partialTick) {
        int left = (graphics.guiWidth() - CROSSHAIR_SIZE) / 2;
        int top = (graphics.guiHeight() - CROSSHAIR_SIZE) / 2;
        int centerX = left + CROSSHAIR_SIZE / 2;
        int centerY = top + CROSSHAIR_SIZE / 2;
        int pixels = RING.length / 2;
        int filled = Math.round(weapon.getReloadProgress(partialTick) * pixels);

        graphics.flush();
        RenderSystem.enableBlend();
        RenderSystem.blendFuncSeparate(GlStateManager.SourceFactor.ONE_MINUS_DST_COLOR, GlStateManager.DestFactor.ONE_MINUS_SRC_COLOR,
                GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ZERO);
        graphics.blitSprite(CROSSHAIR, left, top, CROSSHAIR_SIZE, CROSSHAIR_SIZE);

        Matrix4f pose = graphics.pose().last().pose();
        BufferBuilder buffer = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);

        for (int i = 0; i < pixels; i++) {
            int x = centerX + RING[i * 2];
            int y = centerY + RING[i * 2 + 1];
            int color = i < filled ? RING_DONE_COLOR : RING_PENDING_COLOR;

            buffer.addVertex(pose, x, y, 0.0F).setColor(color);
            buffer.addVertex(pose, x, y + 1, 0.0F).setColor(color);
            buffer.addVertex(pose, x + 1, y + 1, 0.0F).setColor(color);
            buffer.addVertex(pose, x + 1, y, 0.0F).setColor(color);
        }

        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        BufferUploader.drawWithShader(buffer.buildOrThrow());
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
    }

    /**
     * Computes the pixels of the crosshair ring once: every pixel whose centre lies within half a pixel of
     * {@link #RING_RADIUS} from the centre pixel, ordered clockwise from straight up, so a prefix of the list is the
     * filled arc.
     *
     * @return x and y offsets from the centre pixel, interleaved
     */
    private static int[] buildRing() {
        List<int[]> pixels = new ArrayList<>();

        for (int offsetY = -RING_RADIUS - 1; offsetY <= RING_RADIUS + 1; offsetY++) {
            for (int offsetX = -RING_RADIUS - 1; offsetX <= RING_RADIUS + 1; offsetX++) {
                double distance = Math.sqrt(offsetX * offsetX + offsetY * offsetY);

                if (distance >= RING_RADIUS - 0.5 && distance < RING_RADIUS + 0.5)
                    pixels.add(new int[]{offsetX, offsetY});
            }
        }

        pixels.sort(Comparator.comparingDouble(pixel -> Mth.positiveModulo(Math.atan2(pixel[0], -pixel[1]), Mth.TWO_PI)));

        int[] ring = new int[pixels.size() * 2];

        for (int i = 0; i < pixels.size(); i++) {
            ring[i * 2] = pixels.get(i)[0];
            ring[i * 2 + 1] = pixels.get(i)[1];
        }

        return ring;
    }

    /**
     * Draws the weapon health with vanilla mount hearts in place of the food bar, like a horse: rows of
     * {@link #HEARTS_PER_ROW} hearts growing upwards, 2 health points per heart, but at most {@link #MAX_HEART_ROWS}
     * rows, so a weapon with a large maximum health from the settings does not cover the screen. Above that each
     * half heart stands for an equal share of the maximum health, so the hearts still show the share of health left;
     * any health left shows at least half a heart.
     *
     * @param graphics GUI graphics to draw with
     * @param weapon   weapon whose current and maximum health are drawn
     */
    public static void renderHealth(GuiGraphics graphics, SiegeWeaponEntity weapon) {
        float maxHealth = weapon.getMaxHealth();
        int hearts = Math.min(Mth.ceil(maxHealth / HEALTH_PER_HEART), MAX_HEART_ROWS * HEARTS_PER_ROW);
        int shownPoints = hearts * HEALTH_PER_HEART;
        int health = maxHealth > shownPoints
                ? Mth.ceil(weapon.getHealth() * shownPoints / maxHealth)
                : Mth.ceil(weapon.getHealth());
        int right = graphics.guiWidth() / 2 + HEALTH_RIGHT_OFFSET;
        int y = graphics.guiHeight() - HEALTH_BOTTOM_OFFSET;

        RenderSystem.enableBlend();

        for (int rowStart = 0; hearts > 0; rowStart += HEARTS_PER_ROW * HEALTH_PER_HEART) {
            int inRow = Math.min(hearts, HEARTS_PER_ROW);

            hearts -= inRow;

            for (int i = 0; i < inRow; i++) {
                int x = right - i * HEART_SPACING - HEART_SIZE;
                int point = i * HEALTH_PER_HEART + 1 + rowStart;

                graphics.blitSprite(HEART_CONTAINER, x, y, HEART_SIZE, HEART_SIZE);

                if (point < health)
                    graphics.blitSprite(HEART_FULL, x, y, HEART_SIZE, HEART_SIZE);
                else if (point == health)
                    graphics.blitSprite(HEART_HALF, x, y, HEART_SIZE, HEART_SIZE);
            }

            y -= HEART_ROW_SPACING;
        }

        RenderSystem.disableBlend();
    }
}
