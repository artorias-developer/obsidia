package dev.artorias.obsidia.client.config;

import dev.artorias.obsidia.config.BallistaConfig;
import dev.artorias.obsidia.config.CannonConfig;
import dev.artorias.obsidia.config.ObsidiaConfig;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.ContainerObjectSelectionList;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.layouts.HeaderAndFooterLayout;
import net.minecraft.client.gui.layouts.LinearLayout;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * Settings screen of the mod, opened from Mod Menu. Edits a copy of {@link ObsidiaConfig} and applies it on Done,
 * so nothing changes until the player confirms. Fields with text that is not a number in the allowed range turn red
 * and disable Done.
 * <p>
 * The settings are read by the logical server: they take effect in single player and LAN worlds hosted by this
 * client; on a remote server its own file is used, which the screen points out.
 */
public class ObsidiaConfigScreen extends Screen {
    private static final int ROW_HEIGHT = 24;
    private static final int ROW_WIDTH = 310;
    private static final int FIELD_WIDTH = 80;
    private static final int FIELD_HEIGHT = 20;
    private static final int INVALID_COLOR = 0xFF5555;
    private static final int VALID_COLOR = 0xE0E0E0;

    private final Screen parent;
    private final HeaderAndFooterLayout layout = new HeaderAndFooterLayout(this);
    private final List<NumberEntry> numberEntries = new ArrayList<>();
    private ObsidiaConfig config;
    private SettingsList list;
    private Button doneButton;

    /**
     * Creates the screen.
     *
     * @param parent screen to return to when this one is closed
     */
    public ObsidiaConfigScreen(@Nullable Screen parent) {
        super(Component.translatable("config.obsidia.title"));
        this.parent = parent;
        this.config = ObsidiaConfig.get().copy();
    }

    /**
     * Builds the header (title and, on a remote server, a note that its settings apply), the list of settings and
     * the footer buttons.
     */
    @Override
    protected void init() {
        LinearLayout header = this.layout.addToHeader(LinearLayout.vertical().spacing(4));

        header.defaultCellSetting().alignHorizontallyCenter();
        header.addChild(new StringWidget(this.title, this.font));

        if (isOnRemoteServer())
            header.addChild(new StringWidget(Component.translatable("config.obsidia.remote_server").withStyle(ChatFormatting.GRAY), this.font));

        this.list = this.layout.addToContents(new SettingsList(this.minecraft));
        fillList();

        LinearLayout footer = this.layout.addToFooter(LinearLayout.horizontal().spacing(8));

        footer.addChild(Button.builder(Component.translatable("config.obsidia.reset"), button -> resetToDefaults()).width(100).build());
        footer.addChild(Button.builder(CommonComponents.GUI_CANCEL, button -> onClose()).width(100).build());
        this.doneButton = footer.addChild(Button.builder(CommonComponents.GUI_DONE, button -> save()).width(100).build());

        this.layout.visitWidgets(this::addRenderableWidget);
        repositionElements();
        updateDoneButton();
    }

    /**
     * Recreates the list rows from {@link #config}, one section per settings group.
     */
    private void fillList() {
        this.list.clear();
        this.numberEntries.clear();
        this.list.addSection(Component.translatable("config.obsidia.ballista"));
        addNumber("ballista.max_health", c -> c.ballista.maxHealth, (c, v) -> c.ballista.maxHealth = v,
                BallistaConfig.MIN_MAX_HEALTH, BallistaConfig.MAX_MAX_HEALTH);
        addNumber("ballista.break_hardness", c -> c.ballista.breakHardness, (c, v) -> c.ballista.breakHardness = v,
                BallistaConfig.MIN_BREAK_HARDNESS, BallistaConfig.MAX_BREAK_HARDNESS);
        addNumber("ballista.reload_seconds", c -> c.ballista.reloadSeconds, (c, v) -> c.ballista.reloadSeconds = v,
                BallistaConfig.MIN_RELOAD_SECONDS, BallistaConfig.MAX_RELOAD_SECONDS);
        addToggle("ballista.auto_reload", c -> c.ballista.autoReload, (c, v) -> c.ballista.autoReload = v);
        addNumber("ballista.bolt_speed", c -> c.ballista.boltSpeed, (c, v) -> c.ballista.boltSpeed = v,
                BallistaConfig.MIN_BOLT_SPEED, BallistaConfig.MAX_BOLT_SPEED);
        addNumber("ballista.bolt_inaccuracy", c -> c.ballista.boltInaccuracy, (c, v) -> c.ballista.boltInaccuracy = v,
                BallistaConfig.MIN_BOLT_INACCURACY, BallistaConfig.MAX_BOLT_INACCURACY);
        addNumber("ballista.arrow_damage", c -> c.ballista.arrowDamage, (c, v) -> c.ballista.arrowDamage = v,
                BallistaConfig.MIN_DAMAGE, BallistaConfig.MAX_DAMAGE);
        addNumber("ballista.ballista_arrow_damage", c -> c.ballista.ballistaArrowDamage, (c, v) -> c.ballista.ballistaArrowDamage = v,
                BallistaConfig.MIN_DAMAGE, BallistaConfig.MAX_DAMAGE);
        this.list.addSection(Component.translatable("config.obsidia.cannon"));
        addNumber("cannon.max_health", c -> c.cannon.maxHealth, (c, v) -> c.cannon.maxHealth = v,
                CannonConfig.MIN_MAX_HEALTH, CannonConfig.MAX_MAX_HEALTH);
        addNumber("cannon.break_hardness", c -> c.cannon.breakHardness, (c, v) -> c.cannon.breakHardness = v,
                CannonConfig.MIN_BREAK_HARDNESS, CannonConfig.MAX_BREAK_HARDNESS);
        addNumber("cannon.reload_seconds", c -> c.cannon.reloadSeconds, (c, v) -> c.cannon.reloadSeconds = v,
                CannonConfig.MIN_RELOAD_SECONDS, CannonConfig.MAX_RELOAD_SECONDS);
        addToggle("cannon.auto_reload", c -> c.cannon.autoReload, (c, v) -> c.cannon.autoReload = v);
        addNumber("cannon.ball_speed", c -> c.cannon.ballSpeed, (c, v) -> c.cannon.ballSpeed = v,
                CannonConfig.MIN_BALL_SPEED, CannonConfig.MAX_BALL_SPEED);
        addNumber("cannon.ball_inaccuracy", c -> c.cannon.ballInaccuracy, (c, v) -> c.cannon.ballInaccuracy = v,
                CannonConfig.MIN_BALL_INACCURACY, CannonConfig.MAX_BALL_INACCURACY);
        addNumber("cannon.ball_damage", c -> c.cannon.ballDamage, (c, v) -> c.cannon.ballDamage = v,
                CannonConfig.MIN_DAMAGE, CannonConfig.MAX_DAMAGE);
        addNumber("cannon.crater_size", c -> c.cannon.craterSize, (c, v) -> c.cannon.craterSize = v,
                CannonConfig.MIN_CRATER_SIZE, CannonConfig.MAX_CRATER_SIZE);
        addNumber("cannon.recoil_distance", c -> c.cannon.recoilDistance, (c, v) -> c.cannon.recoilDistance = v,
                CannonConfig.MIN_RECOIL_DISTANCE, CannonConfig.MAX_RECOIL_DISTANCE);
    }

    /**
     * Adds a row with a number field bound to one setting of {@link #config}. The label is
     * {@code config.obsidia.<key>}, the tooltip {@code config.obsidia.<key>.tooltip} followed by the allowed range.
     *
     * @param key    translation key suffix of the setting
     * @param getter reads the setting from the edited settings
     * @param setter writes a valid value into the edited settings
     * @param min    lowest allowed value
     * @param max    highest allowed value
     */
    private void addNumber(String key, Function<ObsidiaConfig, Float> getter, BiConsumer<ObsidiaConfig, Float> setter, float min, float max) {
        Component label = Component.translatable("config.obsidia." + key);
        Component tooltip = Component.translatable("config.obsidia." + key + ".tooltip")
                .append("\n")
                .append(Component.translatable("config.obsidia.range", format(min), format(max)).withStyle(ChatFormatting.GRAY));
        EditBox box = new EditBox(this.font, 0, 0, FIELD_WIDTH, FIELD_HEIGHT, label);

        box.setMaxLength(16);
        box.setValue(format(getter.apply(this.config)));
        box.setTooltip(Tooltip.create(tooltip));

        NumberEntry entry = new NumberEntry(label, box, min, max);

        box.setResponder(text -> {
            Float value = entry.parse();

            box.setTextColor(value != null ? VALID_COLOR : INVALID_COLOR);

            if (value != null)
                setter.accept(this.config, value);

            updateDoneButton();
        });
        this.numberEntries.add(entry);
        this.list.addRow(entry);
    }

    /**
     * Adds a row with an on/off button bound to one setting of {@link #config}. The label is
     * {@code config.obsidia.<key>}, the tooltip {@code config.obsidia.<key>.tooltip}.
     *
     * @param key    translation key suffix of the setting
     * @param getter reads the setting from the edited settings
     * @param setter writes the new value into the edited settings
     */
    private void addToggle(String key, Predicate<ObsidiaConfig> getter, BiConsumer<ObsidiaConfig, Boolean> setter) {
        Component label = Component.translatable("config.obsidia." + key);
        Tooltip tooltip = Tooltip.create(Component.translatable("config.obsidia." + key + ".tooltip"));
        CycleButton<Boolean> button = CycleButton.onOffBuilder(getter.test(this.config))
                .displayOnlyValue()
                .withTooltip(value -> tooltip)
                .create(0, 0, FIELD_WIDTH, FIELD_HEIGHT, label, (cycle, value) -> setter.accept(this.config, value));

        this.list.addRow(new ToggleEntry(label, button));
    }

    /**
     * Formats a value without a trailing {@code .0} for whole numbers.
     *
     * @param value value to show
     * @return the value as text
     */
    private static String format(float value) {
        return value == (long) value ? Long.toString((long) value) : Float.toString(value);
    }

    /**
     * Enables Done only when every field holds a valid value.
     */
    private void updateDoneButton() {
        if (this.doneButton == null)
            return;

        boolean valid = true;

        for (NumberEntry entry : this.numberEntries)
            valid &= entry.parse() != null;

        this.doneButton.active = valid;
    }

    /**
     * Puts the default values into the fields; they are saved only on Done.
     */
    private void resetToDefaults() {
        this.config = new ObsidiaConfig();
        fillList();
        updateDoneButton();
    }

    /**
     * Applies and saves the edited settings, then closes the screen.
     */
    private void save() {
        ObsidiaConfig.apply(this.config);
        onClose();
    }

    /**
     * Checks whether the player is connected to a server that does not run in this client.
     *
     * @return whether the settings of another server are in effect right now
     */
    private boolean isOnRemoteServer() {
        return this.minecraft != null && this.minecraft.level != null && !this.minecraft.isLocalServer();
    }

    /**
     * Lays the header, list and footer out for the current window size.
     */
    @Override
    protected void repositionElements() {
        this.layout.arrangeElements();

        if (this.list != null)
            this.list.updateSize(this.width, this.layout);
    }

    /**
     * Returns to the parent screen without saving.
     */
    @Override
    public void onClose() {
        if (this.minecraft != null)
            this.minecraft.setScreen(this.parent);
    }

    /**
     * Scrollable list of section headers and setting rows.
     */
    private class SettingsList extends ContainerObjectSelectionList<SettingsList.Entry> {
        /**
         * Creates an empty list; its size is set by {@link ObsidiaConfigScreen#repositionElements()}.
         *
         * @param minecraft client instance
         */
        SettingsList(Minecraft minecraft) {
            super(minecraft, ObsidiaConfigScreen.this.width, ObsidiaConfigScreen.this.layout.getContentHeight(),
                    ObsidiaConfigScreen.this.layout.getHeaderHeight(), ROW_HEIGHT);
        }

        /**
         * Removes all rows.
         */
        void clear() {
            clearEntries();
        }

        /**
         * Adds a section header row.
         *
         * @param title section title
         */
        void addSection(Component title) {
            addEntry(new SectionEntry(title));
        }

        /**
         * Adds a setting row.
         *
         * @param entry row to add
         */
        void addRow(Entry entry) {
            addEntry(entry);
        }

        /**
         * Makes the rows wide enough for a label and a number field.
         *
         * @return row width in GUI pixels
         */
        @Override
        public int getRowWidth() {
            return ROW_WIDTH;
        }

        /**
         * Base row type of the list.
         */
        abstract static class Entry extends ContainerObjectSelectionList.Entry<Entry> {
            /**
             * Creates the row.
             */
            Entry() {
            }
        }
    }

    /**
     * Row with a centered, bold section title.
     */
    private class SectionEntry extends SettingsList.Entry {
        private final Component title;

        /**
         * Creates the row.
         *
         * @param title section title
         */
        SectionEntry(Component title) {
            this.title = title.copy().withStyle(ChatFormatting.BOLD);
        }

        /**
         * Draws the title centered in the row.
         *
         * @param graphics    graphics to draw with
         * @param index       unused
         * @param top         top of the row
         * @param left        left edge of the row
         * @param width       width of the row
         * @param height      height of the row
         * @param mouseX      unused
         * @param mouseY      unused
         * @param hovering    unused
         * @param partialTick unused
         */
        @Override
        public void render(GuiGraphics graphics, int index, int top, int left, int width, int height, int mouseX, int mouseY,
                           boolean hovering, float partialTick) {
            graphics.drawCenteredString(ObsidiaConfigScreen.this.font, this.title, left + width / 2,
                    top + (height - ObsidiaConfigScreen.this.font.lineHeight) / 2, 0xFFFFFF);
        }

        /**
         * Returns no children; the row is not interactive.
         *
         * @return an empty list
         */
        @Override
        public List<? extends GuiEventListener> children() {
            return List.of();
        }

        /**
         * Returns no narratable children; the title is narrated with the screen.
         *
         * @return an empty list
         */
        @Override
        public List<? extends NarratableEntry> narratables() {
            return List.of();
        }
    }

    /**
     * Row with a setting label on the left and an on/off button on the right.
     */
    private class ToggleEntry extends SettingsList.Entry {
        private final Component label;
        private final CycleButton<Boolean> button;

        /**
         * Creates the row.
         *
         * @param label  setting name
         * @param button on/off button
         */
        ToggleEntry(Component label, CycleButton<Boolean> button) {
            this.label = label;
            this.button = button;
        }

        /**
         * Draws the label and the button, which is moved to the row's right edge.
         *
         * @param graphics    graphics to draw with
         * @param index       unused
         * @param top         top of the row
         * @param left        left edge of the row
         * @param width       width of the row
         * @param height      height of the row
         * @param mouseX      mouse x, for hover highlighting of the button
         * @param mouseY      mouse y, for hover highlighting of the button
         * @param hovering    unused
         * @param partialTick partial tick, passed to the button
         */
        @Override
        public void render(GuiGraphics graphics, int index, int top, int left, int width, int height, int mouseX, int mouseY,
                           boolean hovering, float partialTick) {
            graphics.drawString(ObsidiaConfigScreen.this.font, this.label, left,
                    top + (height - ObsidiaConfigScreen.this.font.lineHeight) / 2, 0xFFFFFF);
            this.button.setPosition(left + width - FIELD_WIDTH, top + (height - FIELD_HEIGHT) / 2);
            this.button.render(graphics, mouseX, mouseY, partialTick);
        }

        /**
         * Returns the button as the only child, so it receives clicks and keys.
         *
         * @return the button
         */
        @Override
        public List<? extends GuiEventListener> children() {
            return List.of(this.button);
        }

        /**
         * Returns the button for narration.
         *
         * @return the button
         */
        @Override
        public List<? extends NarratableEntry> narratables() {
            return List.of(this.button);
        }
    }

    /**
     * Row with a setting label on the left and a number field on the right.
     */
    private class NumberEntry extends SettingsList.Entry {
        private final Component label;
        private final EditBox box;
        private final float min;
        private final float max;

        /**
         * Creates the row.
         *
         * @param label setting name
         * @param box   number field
         * @param min   lowest allowed value
         * @param max   highest allowed value
         */
        NumberEntry(Component label, EditBox box, float min, float max) {
            this.label = label;
            this.box = box;
            this.min = min;
            this.max = max;
        }

        /**
         * Parses the field text.
         *
         * @return the value, or null if the text is not a finite number within the allowed range
         */
        @Nullable
        Float parse() {
            try {
                float value = Float.parseFloat(this.box.getValue().trim().replace(',', '.'));

                return Float.isFinite(value) && value >= this.min && value <= this.max ? value : null;
            } catch (NumberFormatException e) {
                return null;
            }
        }

        /**
         * Draws the label and the field, which is moved to the row's right edge.
         *
         * @param graphics    graphics to draw with
         * @param index       unused
         * @param top         top of the row
         * @param left        left edge of the row
         * @param width       width of the row
         * @param height      height of the row
         * @param mouseX      mouse x, for hover highlighting of the field
         * @param mouseY      mouse y, for hover highlighting of the field
         * @param hovering    unused
         * @param partialTick partial tick, passed to the field
         */
        @Override
        public void render(GuiGraphics graphics, int index, int top, int left, int width, int height, int mouseX, int mouseY,
                           boolean hovering, float partialTick) {
            graphics.drawString(ObsidiaConfigScreen.this.font, this.label, left,
                    top + (height - ObsidiaConfigScreen.this.font.lineHeight) / 2, 0xFFFFFF);
            this.box.setPosition(left + width - FIELD_WIDTH, top + (height - FIELD_HEIGHT) / 2);
            this.box.render(graphics, mouseX, mouseY, partialTick);
        }

        /**
         * Returns the number field as the only child, so it receives clicks and keys.
         *
         * @return the field
         */
        @Override
        public List<? extends GuiEventListener> children() {
            return List.of(this.box);
        }

        /**
         * Returns the number field for narration.
         *
         * @return the field
         */
        @Override
        public List<? extends NarratableEntry> narratables() {
            return List.of(this.box);
        }
    }
}
