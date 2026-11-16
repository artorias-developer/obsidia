package dev.artorias.obsidia.siege.client.hud;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import dev.artorias.obsidia.siege.client.siege.SiegeWeaponControls;
import dev.artorias.obsidia.siege.entity.siege.SiegeWeaponEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Client HUD of an operated siege weapon: the ammo bar in place of the hotbar (with a propellant slot on its right for
 * weapons that need one), the weapon health in place of the food bar, drawn with vanilla sprites, and the reload
 * crosshair.
 */
public final class SiegeWeaponHud {
    private static final ResourceLocation HOTBAR = ResourceLocation.withDefaultNamespace("hud/hotbar");
    private static final ResourceLocation HOTBAR_SELECTION = ResourceLocation.withDefaultNamespace("hud/hotbar_selection");
    private static final ResourceLocation HOTBAR_OFFHAND_RIGHT = ResourceLocation.withDefaultNamespace("hud/hotbar_offhand_right");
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
    private static final int[] RING = buildRing();
    private static ItemStack propellantIcon = ItemStack.EMPTY;

    /**
     * Prevents instantiation; the class only holds static drawing methods.
     */
    private SiegeWeaponHud() {
    }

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
        int width = cells * CELL + 2 * HOTBAR_BORDER;
        int left = graphics.guiWidth() / 2 - width / 2;
        int top = graphics.guiHeight() - HOTBAR_HEIGHT;

        RenderSystem.enableBlend();
        graphics.pose().pushPose();
        graphics.pose().translate(0.0F, 0.0F, BACKGROUND_Z);
        graphics.blitSprite(HOTBAR, HOTBAR_TEXTURE_WIDTH, HOTBAR_HEIGHT, 0, 0, left, top, width - HOTBAR_BORDER, HOTBAR_HEIGHT);
        graphics.blitSprite(HOTBAR, HOTBAR_TEXTURE_WIDTH, HOTBAR_HEIGHT, HOTBAR_TEXTURE_WIDTH - HOTBAR_BORDER, 0,
                left + width - HOTBAR_BORDER, top, HOTBAR_BORDER, HOTBAR_HEIGHT);
        graphics.blitSprite(HOTBAR_SELECTION, left - SELECTION_OVERHANG + SiegeWeaponControls.getSelectedAmmo() * CELL,
                top - SELECTION_OVERHANG, SELECTION_WIDTH, SELECTION_HEIGHT);
        graphics.pose().popPose();
        RenderSystem.disableBlend();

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
        String text = Integer.toString(count);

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

        for (int dy = -RING_RADIUS - 1; dy <= RING_RADIUS + 1; dy++) {
            for (int dx = -RING_RADIUS - 1; dx <= RING_RADIUS + 1; dx++) {
                double distance = Math.sqrt(dx * dx + dy * dy);

                if (distance >= RING_RADIUS - 0.5 && distance < RING_RADIUS + 0.5)
                    pixels.add(new int[]{dx, dy});
            }
        }

        pixels.sort(Comparator.comparingDouble(p -> Mth.positiveModulo(Math.atan2(p[0], -p[1]), Math.PI * 2.0)));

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
