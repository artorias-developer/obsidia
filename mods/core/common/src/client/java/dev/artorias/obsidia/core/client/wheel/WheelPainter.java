package dev.artorias.obsidia.core.client.wheel;

import com.mojang.blaze3d.platform.NativeImage;
import dev.artorias.obsidia.core.ObsidiaCore;
import java.io.IOException;
import java.io.InputStream;
import java.util.Optional;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import org.jetbrains.annotations.Nullable;

/**
 * Paints the image of an {@link ActionWheelScreen}: {@code textures/gui/action_wheel/wheel.png}, painted by
 * {@code tools/textures/core/paint_wooden_wheel.py} from the lock of the lockpicking minigame in cells of 3 by 3 pixels,
 * a round lock plate (the lock's ring around the black hole, a band of plate, a narrow rim drawn as the lock's ring in
 * small), with one wooden inlay per choice laid into the band from {@code wood.png}: the band's
 * layers {@link #INLAY_FROM} to {@link #INLAY_TO} (read from {@code band_mask.png}, whose red is 1 + the layer of a cell)
 * without a strip of plate {@link #GAP} cells either side of the edge between two sectors, laid with the lock's own
 * plate from {@code plate.png} (its cells across the strip and along it) keeping the shade of the band under it. An inlay lies a little deeper
 * than the plate: along an edge whose plate is toward the light its wood is shaded for two cells, along an edge whose
 * plate is away from it the first cell is lighter. The picked inlay is lighter, keeping its grain. Painted once when the
 * wheel opens and again only when another sector is picked.
 */
final class WheelPainter {
    /**
     * Width and height of the image in pixels, one GUI pixel each.
     */
    static final int SIZE = 384;
    /**
     * Middle of the rings from the left of the image.
     */
    static final float CENTER_X = 192.0F;
    /**
     * Middle of the rings from the top of the image.
     */
    static final float CENTER_Y = 190.5F;
    /**
     * Side of a cell of the art in pixels: every pixel of the art and of the icons drawn on it is a cell.
     */
    static final int CELL = 3;

    private static final ResourceLocation WHEEL = ResourceLocation.fromNamespaceAndPath(ObsidiaCore.MOD_ID, "textures/gui/action_wheel/wheel.png");
    private static final ResourceLocation WOOD = ResourceLocation.fromNamespaceAndPath(ObsidiaCore.MOD_ID, "textures/gui/action_wheel/wood.png");
    private static final ResourceLocation PLATE = ResourceLocation.fromNamespaceAndPath(ObsidiaCore.MOD_ID, "textures/gui/action_wheel/plate.png");
    private static final ResourceLocation MASK = ResourceLocation.fromNamespaceAndPath(ObsidiaCore.MOD_ID, "textures/gui/action_wheel/band_mask.png");
    private static final int CELLS = SIZE / CELL;
    private static final float HOLE_X = 48.0F;
    private static final float HOLE_Y = 52.5F;
    private static final float RING_X = 82.5F;
    private static final float RING_Y = 87.0F;
    private static final int INLAY_FROM = 0;
    private static final int INLAY_TO = 27;
    private static final float GAP = 2.0F;
    private static final float POINTER_INSET = 9.0F;
    private static final float LIGHT_X = -0.33F;
    private static final float LIGHT_Y = -0.94F;
    private static final double TWO_PI = Math.PI * 2.0;
    private static final float[] SHADE = {0.5F, 0.22F};
    private static final float LIP = 28.0F;
    private static final float PICKED_SCALE = 1.15F;
    private static final float PICKED = 18.0F;

    private static @Nullable WheelPainter cached;
    private static boolean cacheFilled;

    private final int[] wheel;
    private final int[] wood;
    private final byte[] layers;
    private final int[] plate;
    private final int plateWidth;
    private final float plateLevel;

    /**
     * Creates the painter with the art read from the resources.
     *
     * @param wheel      the wheel's pixels, as {@link NativeImage} keeps them
     * @param wood       the pixels of the wood of the inlays
     * @param layers     layer of the band of every cell plus one, 0 off the band
     * @param plate      the lock's plate for the strips between the inlays, one pixel per cell
     * @param plateWidth width of the plate's picture
     */
    private WheelPainter(int[] wheel, int[] wood, byte[] layers, int[] plate, int plateWidth) {
        this.wheel = wheel;
        this.wood = wood;
        this.layers = layers;
        this.plate = plate;
        this.plateWidth = plateWidth;

        long sum = 0;

        for (int pixel : plate) {
            sum += pixel & 0xFF;
        }

        this.plateLevel = Math.max(1.0F, (float) sum / plate.length);
    }

    /**
     * Returns the painter, reading the art of the wheel from the resources the first time a wheel opens after they
     * were loaded, so opening a wheel again reads and decodes no image.
     *
     * @param resources the client's resources
     * @return the painter, or {@code null} if the art is missing
     */
    static @Nullable WheelPainter get(ResourceManager resources) {
        if (!cacheFilled) {
            cached = load(resources);
            cacheFilled = true;
        }

        return cached;
    }

    /**
     * Forgets the art read so far, so the next wheel reads it again from the reloaded resources.
     */
    static void clearCache() {
        cached = null;
        cacheFilled = false;
    }

    /**
     * Reads the art of the wheel from the resources.
     *
     * @param resources the client's resources
     * @return the painter, or {@code null} if the art is missing
     */
    private static @Nullable WheelPainter load(ResourceManager resources) {
        try (NativeImage wheel = read(resources, WHEEL); NativeImage wood = read(resources, WOOD); NativeImage mask = read(resources, MASK);
             NativeImage plate = read(resources, PLATE)) {
            if (wheel == null || wood == null || mask == null || plate == null || wheel.getWidth() != SIZE || wood.getWidth() != SIZE
                    || mask.getWidth() != SIZE || plate.getWidth() < 2 * GAP)
                return null;

            int[] wheelPixels = new int[SIZE * SIZE];
            int[] woodPixels = new int[SIZE * SIZE];

            for (int y = 0; y < SIZE; y++) {
                for (int x = 0; x < SIZE; x++) {
                    wheelPixels[y * SIZE + x] = wheel.getPixelRGBA(x, y);
                    woodPixels[y * SIZE + x] = wood.getPixelRGBA(x, y);
                }
            }

            byte[] layers = new byte[CELLS * CELLS];

            for (int y = 0; y < CELLS; y++) {
                for (int x = 0; x < CELLS; x++) {
                    layers[y * CELLS + x] = (byte) (mask.getPixelRGBA(x * CELL, y * CELL) & 0xFF);
                }
            }

            int[] platePixels = new int[plate.getWidth() * plate.getHeight()];

            for (int y = 0; y < plate.getHeight(); y++) {
                for (int x = 0; x < plate.getWidth(); x++) {
                    platePixels[y * plate.getWidth() + x] = plate.getPixelRGBA(x, y);
                }
            }

            return new WheelPainter(wheelPixels, woodPixels, layers, platePixels, plate.getWidth());
        } catch (IOException exception) {
            ObsidiaCore.LOGGER.error("Could not read the action wheel", exception);
            return null;
        }
    }

    /**
     * Reads one picture of the resources.
     *
     * @param resources the client's resources
     * @param location  where it is
     * @return the picture, or {@code null} if there is none
     * @throws IOException if it cannot be read
     */
    private static @Nullable NativeImage read(ResourceManager resources, ResourceLocation location) throws IOException {
        Optional<Resource> resource = resources.getResource(location);

        if (resource.isEmpty())
            return null;

        try (InputStream stream = resource.get().open()) {
            return NativeImage.read(stream);
        }
    }

    /**
     * Returns the index of the sector at an angle: sector 0 is at the top, the others follow clockwise; of two
     * sectors the first is on the left and the second on the right.
     *
     * @param angle angle on the screen in radians, {@code atan2} of y down and x right
     * @param count number of sectors
     * @return the index
     */
    static int sectorAt(double angle, int count) {
        double step = TWO_PI / count;

        return (int) Math.floor(wrap(angle - firstAngle(count) + step / 2.0) / step) % count;
    }

    /**
     * Returns the angle of the middle of a sector on the screen.
     *
     * @param index index of the sector
     * @param count number of sectors
     * @return the angle in radians, {@code atan2} of y down and x right
     */
    static double sectorAngle(int index, int count) {
        return firstAngle(count) + index * (TWO_PI / count);
    }

    /**
     * Returns how far from the middle an icon stands at an angle: halfway across the inlays, on an ellipse a little
     * taller than wide.
     *
     * @param angle angle on the screen in radians
     * @return the distance in pixels
     */
    static float iconRadius(double angle) {
        float middle = (INLAY_FROM + INLAY_TO) / 2.0F * CELL;

        return ellipse(angle, RING_X + middle, RING_Y + middle);
    }

    /**
     * Returns how far from the middle the pointer stands at an angle: in the hole, just inside its edge.
     *
     * @param angle angle on the screen in radians
     * @return the distance in pixels
     */
    static float pointerRadius(double angle) {
        return ellipse(angle, HOLE_X, HOLE_Y) - POINTER_INSET;
    }

    /**
     * Returns the distance from the middle of an ellipse around it to its edge at an angle.
     *
     * @param angle   the angle
     * @param radiusX half its width
     * @param radiusY half its height
     * @return the distance
     */
    private static float ellipse(double angle, float radiusX, float radiusY) {
        double cos = Math.cos(angle) / radiusX;
        double sin = Math.sin(angle) / radiusY;

        return (float) (1.0 / Math.sqrt(cos * cos + sin * sin));
    }

    /**
     * Returns the angle of the middle of the first sector: the left for two sectors, so they lie side by side, the top
     * otherwise.
     *
     * @param count number of sectors
     * @return the angle in radians
     */
    private static double firstAngle(int count) {
        return count == 2 ? Math.PI : -Math.PI / 2.0;
    }

    /**
     * Paints the wheel with its inlays into an image of {@link #SIZE} by {@link #SIZE} pixels, every pixel of it, cell
     * by cell.
     *
     * @param image    the image
     * @param count    number of choices, at least one
     * @param selected index of the picked choice, or -1 for none
     */
    void paint(NativeImage image, int count, int selected) {
        float[] cos = new float[count];
        float[] sin = new float[count];

        for (int k = 0; k < count; k++) {
            double angle = sectorAngle(k, count) + Math.PI / count;

            cos[k] = (float) Math.cos(angle);
            sin[k] = (float) Math.sin(angle);
        }

        for (int cy = 0; cy < CELLS; cy++) {
            for (int cx = 0; cx < CELLS; cx++) {
                int layer = (this.layers[cy * CELLS + cx] & 0xFF) - 1;
                boolean inlay = layer >= INLAY_FROM && layer < INLAY_TO
                        && paintInlay(image, cx, cy, layer, cos, sin, selected);

                if (!inlay)
                    copy(image, this.wheel, cx, cy, 1.0F, 0.0F);
            }
        }
    }

    /**
     * Paints a cell of the band's inlay layers with the wood, or with the strip of plate if it lies along an edge
     * between two sectors; the wood is shaded along edges whose plate is toward the light, lighter on the first cell along the
     * others, lighter still in the picked sector.
     *
     * @param image    the image
     * @param cx       column of the cell
     * @param cy       row of the cell
     * @param layer    layer of the band the cell lies on
     * @param cos      cosine of the angle of every edge between two sectors
     * @param sin      sine of the angle of every edge between two sectors
     * @param selected index of the picked choice, or -1
     * @return whether the cell was painted, as wood or as the strip of plate between two inlays
     */
    private boolean paintInlay(NativeImage image, int cx, int cy, int layer, float[] cos, float[] sin, int selected) {
        float u = cx + 0.5F - CENTER_X / CELL;
        float v = cy + 0.5F - CENTER_Y / CELL;
        float length = (float) Math.sqrt(u * u + v * v);
        float radialX = u / length;
        float radialY = v / length;
        float scale = 1.0F;
        float light = 0.0F;

        light += edge(layer - INLAY_FROM, -radialX, -radialY);
        scale *= shade(layer - INLAY_FROM, -radialX, -radialY);
        light += edge(INLAY_TO - 1 - layer, radialX, radialY);
        scale *= shade(INLAY_TO - 1 - layer, radialX, radialY);

        if (cos.length > 1) {
            for (int k = 0; k < cos.length; k++) {
                if (u * cos[k] + v * sin[k] <= 0.0F)
                    continue;

                float across = (-u * sin[k] + v * cos[k]) / Math.max(Math.abs(cos[k]), Math.abs(sin[k]));
                float distance = Math.abs(across);

                if (distance < GAP) {
                    paintGap(image, cx, cy, (int) Math.floor(across + GAP), (int) Math.floor(u * cos[k] + v * sin[k]));
                    return true;
                }

                float side = across > 0.0F ? -1.0F : 1.0F;
                int cells = (int) Math.floor(distance - GAP);

                light += edge(cells, side * -sin[k], side * cos[k]);
                scale *= shade(cells, side * -sin[k], side * cos[k]);
            }
        }

        if (sectorAt(Math.atan2(v, u), cos.length) == selected) {
            light = light * PICKED_SCALE + PICKED;
            scale *= PICKED_SCALE;
        }

        copy(image, this.wood, cx, cy, scale, light);
        return true;
    }

    /**
     * Paints a cell of the strip of plate between two inlays with the lock's plate, darkened as much as the band under
     * it is darker than the plate.
     *
     * @param image  the image
     * @param cx     column of the cell
     * @param cy     row of the cell
     * @param column cell across the strip, from 0
     * @param row    cell along the strip, from the middle of the wheel
     */
    private void paintGap(NativeImage image, int cx, int cy, int column, int row) {
        int rows = this.plate.length / this.plateWidth;
        int pixel = this.plate[Math.floorMod(row, rows) * this.plateWidth + Math.min(this.plateWidth - 1, Math.max(0, column))];

        for (int y = cy * CELL; y < cy * CELL + CELL; y++) {
            for (int x = cx * CELL; x < cx * CELL + CELL; x++) {
                image.setPixelRGBA(x, y, adjust(pixel, Math.min(1.0F, (this.wheel[y * SIZE + x] & 0xFF) / this.plateLevel), 0.0F));
            }
        }
    }

    /**
     * Returns how much darker the wood is so far from an edge of its inlay whose plate lies in a direction: shaded for
     * {@link #SHADE} cells when the plate is toward the light.
     *
     * @param cells  whole cells between the cell and the edge
     * @param plateX direction of the plate beyond the edge, right
     * @param plateY direction of the plate beyond the edge, down
     * @return factor of the wood's brightness
     */
    private static float shade(int cells, float plateX, float plateY) {
        float toward = plateX * LIGHT_X + plateY * LIGHT_Y;

        return cells < SHADE.length && toward > 0.0F ? 1.0F - toward * SHADE[cells] : 1.0F;
    }

    /**
     * Returns how much lighter the wood is right at an edge of its inlay whose plate lies away from the light.
     *
     * @param cells  whole cells between the cell and the edge
     * @param plateX direction of the plate beyond the edge, right
     * @param plateY direction of the plate beyond the edge, down
     * @return amount added to every channel
     */
    private static float edge(int cells, float plateX, float plateY) {
        float toward = plateX * LIGHT_X + plateY * LIGHT_Y;

        return cells == 0 && toward < 0.0F ? -toward * LIP : 0.0F;
    }

    /**
     * Writes one cell of a picture of the art into the image, every channel scaled and then shifted.
     *
     * @param image  the image
     * @param source the picture's pixels, as {@link NativeImage} keeps them
     * @param cx     column of the cell
     * @param cy     row of the cell
     * @param scale  factor of every channel
     * @param amount amount added to every channel after scaling
     */
    private static void copy(NativeImage image, int[] source, int cx, int cy, float scale, float amount) {
        for (int y = cy * CELL; y < cy * CELL + CELL; y++) {
            for (int x = cx * CELL; x < cx * CELL + CELL; x++) {
                int pixel = source[y * SIZE + x];

                image.setPixelRGBA(x, y, scale == 1.0F && amount == 0.0F ? pixel : adjust(pixel, scale, amount));
            }
        }
    }

    /**
     * Scales every channel of a pixel and shifts it, keeping it opaque.
     *
     * @param pixel  the pixel, as {@link NativeImage} keeps it
     * @param scale  factor of every channel
     * @param amount amount added to every channel after scaling
     * @return the changed pixel
     */
    private static int adjust(int pixel, float scale, float amount) {
        int red = channel((pixel & 0xFF) * scale + amount);
        int green = channel((pixel >> 8 & 0xFF) * scale + amount);
        int blue = channel((pixel >> 16 & 0xFF) * scale + amount);

        return 0xFF000000 | blue << 16 | green << 8 | red;
    }

    /**
     * Rounds a channel and keeps it between 0 and 255.
     *
     * @param value the channel
     * @return the channel as a byte value
     */
    private static int channel(float value) {
        return Math.max(0, Math.min(255, Math.round(value)));
    }

    /**
     * Brings an angle into 0 to a full turn.
     *
     * @param angle angle in radians
     * @return the same angle between 0 and 2 pi
     */
    private static double wrap(double angle) {
        double wrapped = angle % TWO_PI;

        return wrapped < 0.0 ? wrapped + TWO_PI : wrapped;
    }
}
