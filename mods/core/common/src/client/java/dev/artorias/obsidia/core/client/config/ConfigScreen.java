package dev.artorias.obsidia.core.client.config;

import dev.artorias.obsidia.core.ObsidiaCore;
import dev.artorias.obsidia.core.config.ConfigFile;
import dev.artorias.obsidia.core.config.ModConfig;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.ContainerObjectSelectionList;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.ObjectSelectionList;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.layouts.GridLayout;
import net.minecraft.client.gui.layouts.HeaderAndFooterLayout;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.function.ObjIntConsumer;
import java.util.function.Predicate;
import java.util.function.ToIntFunction;

/**
 * Base settings screen of an Obsidia mod, opened from its {@link ConfigMenuScreen}. Edits a copy of one {@link ConfigFile} of the mod
 * and applies it on Done, so nothing changes until the player confirms. Fields with text that is not a number in the
 * allowed range turn red, as does the tab holding them, and disable Done. A mod subclasses it and lists its settings
 * in {@link #addSettings()}.
 * <p>
 * Every section is a separate tab: the tabs are listed in a sidebar on the left, the rows of the selected one, with
 * their subsection headers, fill the list on the right. On/off buttons show their value in green or red.
 * <p>
 * The settings a mod lists are read by the logical server: they take effect in single player and LAN worlds hosted by
 * this client; on a remote server its own file is used, which the screen points out. Those of the player are in
 * {@link ClientConfigScreen}.
 * <p>
 * Translation keys: the title is {@code config.<mod id>.title} with the name of the server settings, every section and setting key is prefixed with
 * {@code config.<mod id>.}; the shared texts (reset, allowed range, remote server note) belong to the core.
 *
 * @param <T> settings class of the mod
 */
public abstract class ConfigScreen<T extends ModConfig> extends Screen {
    private static final String CORE_PREFIX = "config." + ObsidiaCore.MOD_ID + ".";
    private static final int ROW_HEIGHT = 24;
    private static final int HEADER_SPACING = 4;
    private static final int FOOTER_SPACING = 8;
    private static final int BUTTON_WIDTH = 100;
    private static final int MAX_INPUT_LENGTH = 16;
    private static final int ROW_WIDTH = 310;
    private static final int ROW_MARGIN = 20;
    private static final int FIELD_WIDTH = 80;
    private static final int FIELD_HEIGHT = 20;
    private static final int CHOICE_WIDTH = 110;
    private static final int SIDEBAR_WIDTH = 120;
    private static final int TAB_HEIGHT = 20;
    private static final int TAB_MARGIN = 6;
    private static final int TAB_TEXT_PADDING = 4;
    private static final int SCROLLBAR_WIDTH = 6;
    private static final int SCROLLBAR_GAP = 10;
    private static final int INVALID_COLOR = 0xFF5555;
    private static final int VALID_COLOR = 0xE0E0E0;
    private static final int LABEL_COLOR = 0xFFFFFF;
    private static final int TAB_COLOR = 0xA0A0A0;
    private static final int SUBSECTION_COLOR = 0xFFD37F;
    private static final Component ELLIPSIS = Component.literal("...");

    private final Screen parent;
    private final ConfigFile<T> file;
    private final String prefix;
    private final HeaderAndFooterLayout layout = new HeaderAndFooterLayout(this);
    private final List<Tab> tabs = new ArrayList<>();
    private final List<NumberEntry> numberEntries = new ArrayList<>();
    private T config;
    private int selectedTab;
    private TabList tabList;
    private SettingsList list;
    private Button doneButton;

    /**
     * Creates the screen of the server settings, editing a copy of the current ones.
     *
     * @param parent screen to return to when this one is closed
     * @param modId  id of the mod, the namespace of the translation keys
     * @param file   settings file of the mod
     */
    protected ConfigScreen(@Nullable Screen parent, String modId, ConfigFile<T> file) {
        this(parent, modId, "server", "config." + modId + ".", file);
    }

    /**
     * Creates a screen editing a copy of the current settings of any file.
     *
     * @param parent screen to return to when this one is closed
     * @param modId  id of the mod, whose title is shown
     * @param group  name of the group of settings, a core key, shown behind the title
     * @param prefix start of the translation keys of the settings
     * @param file   settings file
     */
    ConfigScreen(@Nullable Screen parent, String modId, String group, String prefix, ConfigFile<T> file) {
        super(Component.translatable("config." + modId + ".title").append(": ").append(Component.translatable(CORE_PREFIX + group)));
        this.parent = parent;
        this.file = file;
        this.prefix = prefix;
        this.config = file.copy();
    }

    /**
     * Tells whether the settings are read by the server, so those of this client do nothing on a remote one.
     *
     * @return true, false for the settings of the player
     */
    boolean isReadByServer() {
        return true;
    }

    /**
     * Builds the header (title and, on a remote server, a note that its settings apply), the sidebar of tabs, the list
     * of settings and the footer buttons. The selected tab is kept when the screen is rebuilt, for example on resize.
     */
    @Override
    protected void init() {
        GridLayout header = this.layout.addToHeader(new GridLayout().rowSpacing(HEADER_SPACING));

        header.defaultCellSetting().alignHorizontallyCenter();
        GridLayout.RowHelper headerRows = header.createRowHelper(1);
        headerRows.addChild(new StringWidget(this.title, this.font));

        if (isReadByServer() && isOnRemoteServer())
            headerRows.addChild(new StringWidget(Component.translatable(CORE_PREFIX + "remote_server").withStyle(ChatFormatting.GRAY), this.font));

        GridLayout.RowHelper footer = this.layout.addToFooter(new GridLayout().columnSpacing(FOOTER_SPACING)).createRowHelper(3);

        footer.addChild(Button.builder(Component.translatable(CORE_PREFIX + "reset"), button -> resetToDefaults()).width(BUTTON_WIDTH).build());
        footer.addChild(Button.builder(CommonComponents.GUI_CANCEL, button -> onClose()).width(BUTTON_WIDTH).build());
        this.doneButton = footer.addChild(Button.builder(CommonComponents.GUI_DONE, button -> save()).width(BUTTON_WIDTH).build());

        this.layout.arrangeElements();
        this.tabList = addRenderableWidget(new TabList(this.minecraft));
        this.list = addRenderableWidget(new SettingsList(this.minecraft));
        this.layout.visitWidgets(this::addRenderableWidget);
        fillList();
        repositionElements();
        updateDoneButton();
    }

    /**
     * Recreates the tabs and their rows from the edited settings and shows the selected tab again.
     */
    private void fillList() {
        this.tabs.clear();
        this.numberEntries.clear();
        addSettings();
        this.tabList.setTabs(this.tabs);
        selectTab(Mth.clamp(this.selectedTab, 0, Math.max(this.tabs.size() - 1, 0)));
    }

    /**
     * Shows the rows of a tab in the settings list, scrolled to the top, and marks the tab in the sidebar.
     *
     * @param index index of the tab
     */
    private void selectTab(int index) {
        if (index >= this.tabs.size())
            return;

        this.selectedTab = index;
        this.list.showRows(this.tabs.get(index).rows);
        this.tabList.markSelected(index);
    }

    /**
     * Adds the rows of the mod's settings in display order with {@link #addSection}, {@link #addSubsection},
     * {@link #addNumber}, {@link #addInteger} and {@link #addToggle}. Every section becomes a tab holding the rows
     * added after it up to the next section. Called whenever the rows are rebuilt.
     */
    protected abstract void addSettings();

    /**
     * Starts a section, a separate tab in the sidebar; the title is {@code config.<mod id>.<key>}.
     *
     * @param key translation key suffix of the section
     */
    protected void addSection(String key) {
        this.tabs.add(new Tab(Component.translatable(this.prefix + key)));
    }

    /**
     * Adds a row to the last section; rows added before any section go to a tab named like the screen.
     *
     * @param row row to add
     */
    private void addRow(Row row) {
        if (this.tabs.isEmpty())
            this.tabs.add(new Tab(this.title));

        this.tabs.get(this.tabs.size() - 1).rows.add(row);
    }

    /**
     * Adds a subsection header row inside a section, grouping the rows below it up to the next header; the title is
     * {@code config.<mod id>.<key>}.
     *
     * @param key translation key suffix of the subsection
     */
    protected void addSubsection(String key) {
        addRow(new SubsectionEntry(Component.translatable(this.prefix + key)));
    }

    /**
     * Adds a row with a number field bound to one setting. The label is {@code config.<mod id>.<key>}, the tooltip
     * {@code config.<mod id>.<key>.tooltip} followed by the allowed range.
     *
     * @param key    translation key suffix of the setting
     * @param getter reads the setting from the edited settings
     * @param setter writes a valid value into the edited settings
     * @param min    lowest allowed value
     * @param max    highest allowed value
     */
    protected void addNumber(String key, Function<T, Float> getter, BiConsumer<T, Float> setter, float min, float max) {
        addNumberRow(key, getter.apply(this.config), setter, min, max, false);
    }

    /**
     * Adds a row with a number field bound to a whole number setting; text with a fraction is invalid. The label and
     * tooltip are those of {@link #addNumber}.
     *
     * @param key    translation key suffix of the setting
     * @param getter reads the setting from the edited settings
     * @param setter writes a valid value into the edited settings
     * @param min    lowest allowed value
     * @param max    highest allowed value
     */
    protected void addInteger(String key, ToIntFunction<T> getter, ObjIntConsumer<T> setter, int min, int max) {
        addNumberRow(key, getter.applyAsInt(this.config), (config, value) -> setter.accept(config, value.intValue()), min, max, true);
    }

    /**
     * Adds a row with a number field, see {@link #addNumber} and {@link #addInteger}.
     *
     * @param key       translation key suffix of the setting
     * @param value     current value of the setting
     * @param setter    writes a valid value into the edited settings
     * @param min       lowest allowed value
     * @param max       highest allowed value
     * @param wholeOnly whether only whole numbers are valid
     */
    private void addNumberRow(String key, float value, BiConsumer<T, Float> setter, float min, float max, boolean wholeOnly) {
        Component label = Component.translatable(this.prefix + key);
        Component tooltip = Component.translatable(this.prefix + key + ".tooltip")
                .append("\n")
                .append(Component.translatable(CORE_PREFIX + "range", format(min), format(max)).withStyle(ChatFormatting.GRAY));
        EditBox box = new EditBox(this.font, 0, 0, FIELD_WIDTH, FIELD_HEIGHT, label);

        box.setMaxLength(MAX_INPUT_LENGTH);
        box.setValue(format(value));
        box.setTooltip(Tooltip.create(tooltip));

        NumberEntry entry = new NumberEntry(label, box, min, max, wholeOnly);

        box.setResponder(text -> {
            Float parsed = entry.parse();

            entry.valid = parsed != null;
            box.setTextColor(entry.valid ? VALID_COLOR : INVALID_COLOR);

            if (entry.valid)
                setter.accept(this.config, parsed);

            updateDoneButton();
        });
        this.numberEntries.add(entry);
        addRow(entry);
    }

    /**
     * Adds a row with a button that goes through named choices, wider than an on/off button. The label and tooltip are
     * those of {@link #addToggle}.
     *
     * @param key    translation key suffix of the setting
     * @param values the choices in order
     * @param namer  returns the name of a choice
     * @param getter reads the setting from the edited settings
     * @param setter writes the new value into the edited settings
     * @param <V>    type of the setting
     */
    protected <V> void addChoice(String key, V[] values, Function<V, Component> namer, Function<T, V> getter, BiConsumer<T, V> setter) {
        addButton(key, CHOICE_WIDTH, CycleButton.builder(namer).withValues(values), getter.apply(this.config), setter);
    }

    /**
     * Adds a row with a button that goes through the values of one setting. The label is {@code config.<mod id>.<key>},
     * the tooltip {@code config.<mod id>.<key>.tooltip}.
     *
     * @param key     translation key suffix of the setting
     * @param width   width of the button
     * @param builder the button with its values
     * @param value   value shown first
     * @param setter  writes a chosen value into the edited settings
     * @param <V>     type of the setting
     */
    private <V> void addButton(String key, int width, CycleButton.Builder<V> builder, V value, BiConsumer<T, V> setter) {
        Component label = Component.translatable(this.prefix + key);
        Tooltip tooltip = Tooltip.create(Component.translatable(this.prefix + key + ".tooltip"));

        addRow(new ButtonEntry(label, builder.withInitialValue(value)
                .displayOnlyValue()
                .withTooltip(shown -> tooltip)
                .create(0, 0, width, FIELD_HEIGHT, label, (button, chosen) -> setter.accept(this.config, chosen))));
    }

    /**
     * Adds a row with an on/off button bound to one setting, showing its value in green or red. The label is
     * {@code config.<mod id>.<key>}, the tooltip {@code config.<mod id>.<key>.tooltip}.
     *
     * @param key    translation key suffix of the setting
     * @param getter reads the setting from the edited settings
     * @param setter writes the new value into the edited settings
     */
    protected void addToggle(String key, Predicate<T> getter, BiConsumer<T, Boolean> setter) {
        addButton(key, FIELD_WIDTH, CycleButton.booleanBuilder(CommonComponents.OPTION_ON.copy().withStyle(ChatFormatting.GREEN),
                CommonComponents.OPTION_OFF.copy().withStyle(ChatFormatting.RED)), getter.test(this.config), setter);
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

        for (NumberEntry entry : this.numberEntries) {
            valid &= entry.valid;
        }

        this.doneButton.active = valid;
    }

    /**
     * Puts the default values into the fields; they are saved only on Done.
     */
    private void resetToDefaults() {
        this.config = this.file.createDefaults();
        fillList();
        updateDoneButton();
    }

    /**
     * Applies and saves the edited settings, tells the subclass about them ({@link #onSaved}), then closes the screen.
     */
    private void save() {
        T previous = this.file.get();

        this.file.apply(this.config);
        onSaved(previous, this.config);
        onClose();
    }

    /**
     * Called on the client thread right after the edited settings became current and were saved, so a mod can apply
     * a changed value to objects that already exist. Does nothing by default.
     *
     * @param previous the settings in effect before; must not be modified
     * @param saved    the settings now in effect; must not be modified
     */
    protected void onSaved(T previous, T saved) {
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
     * Lays the header and footer out for the current window size, puts the sidebar of tabs on the left of the space
     * between them and the settings list on the rest.
     */
    @Override
    protected void repositionElements() {
        this.layout.arrangeElements();

        int top = this.layout.getHeaderHeight();
        int bottom = this.height - this.layout.getFooterHeight();

        if (this.tabList != null)
            this.tabList.updateSize(SIDEBAR_WIDTH, this.height, top, bottom);

        if (this.list != null) {
            this.list.updateSize(this.width - SIDEBAR_WIDTH, this.height, top, bottom);
            this.list.setLeftPos(SIDEBAR_WIDTH);
        }
    }

    /**
     * Draws the screen background under the widgets; in this version a screen draws it itself.
     *
     * @param graphics    graphics to draw with
     * @param mouseX      mouse x
     * @param mouseY      mouse y
     * @param partialTick partial tick
     */
    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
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
     * One section of the settings, shown as a tab: its title and its rows, the first of them the title again, built
     * once per {@link #fillList()} and kept while other tabs are shown, so edits and invalid text survive switching
     * tabs.
     */
    private final class Tab {
        private final Component title;
        private final List<Row> rows = new ArrayList<>();

        /**
         * Creates an empty tab.
         *
         * @param title section title shown in the sidebar
         */
        Tab(Component title) {
            this.title = title;
            this.rows.add(new TitleEntry(title));
        }

        /**
         * Checks whether a number field of this tab holds invalid text.
         *
         * @return whether the tab has an invalid field
         */
        boolean hasInvalidField() {
            for (Row row : this.rows) {
                if (row.isInvalid())
                    return true;
            }

            return false;
        }
    }

    /**
     * Sidebar listing the tabs; selecting one by click or keys shows its rows in the settings list.
     */
    private class TabList extends ObjectSelectionList<TabEntry> {
        private boolean marking;

        /**
         * Creates an empty sidebar; its size is set by {@link ConfigScreen#repositionElements()}.
         *
         * @param minecraft client instance
         */
        TabList(Minecraft minecraft) {
            super(minecraft, SIDEBAR_WIDTH, ConfigScreen.this.height, ConfigScreen.this.layout.getHeaderHeight(),
                    ConfigScreen.this.height - ConfigScreen.this.layout.getFooterHeight(), TAB_HEIGHT);
        }

        /**
         * Replaces the entries with one per tab.
         *
         * @param tabs tabs in display order
         */
        void setTabs(List<Tab> tabs) {
            List<TabEntry> entries = new ArrayList<>(tabs.size());

            for (int i = 0; i < tabs.size(); i++) {
                entries.add(new TabEntry(tabs.get(i), i));
            }

            replaceEntries(entries);
        }

        /**
         * Marks the entry of a tab as selected without switching tabs again.
         *
         * @param index index of the tab
         */
        void markSelected(int index) {
            this.marking = true;
            setSelected(getEntry(index));
            this.marking = false;
        }

        /**
         * Selects an entry and, when the player chose it, shows its tab.
         *
         * @param entry entry to select, or null
         */
        @Override
        public void setSelected(@Nullable TabEntry entry) {
            super.setSelected(entry);

            if (entry != null && !this.marking)
                selectTab(entry.index);
        }

        /**
         * Makes the entries as wide as the sidebar without its margins.
         *
         * @return row width in GUI pixels
         */
        @Override
        public int getRowWidth() {
            return this.width - TAB_MARGIN * 2;
        }

        /**
         * Puts the scroll bar at the sidebar's right edge, so it stays inside the sidebar.
         *
         * @return left edge of the scroll bar
         */
        @Override
        protected int getScrollbarPosition() {
            return this.x1 - SCROLLBAR_WIDTH;
        }
    }

    /**
     * Sidebar entry of one tab: its title, white when selected or hovered, gray otherwise, red while the tab holds an
     * invalid field; a title too long for the entry is cut and ended with {@link ConfigScreen#ELLIPSIS}.
     */
    private class TabEntry extends ObjectSelectionList.Entry<TabEntry> {
        private final Tab tab;
        private final int index;
        private FormattedCharSequence text = FormattedCharSequence.EMPTY;
        private int textWidth = -1;

        /**
         * Creates the entry.
         *
         * @param tab   tab it selects
         * @param index index of the tab
         */
        TabEntry(Tab tab, int index) {
            this.tab = tab;
            this.index = index;
        }

        /**
         * Draws the title at the left of the entry, fitted to its width ({@link #fitTitle}), which is measured again
         * only when it changes.
         *
         * @param graphics    graphics to draw with
         * @param index       unused
         * @param top         top of the entry
         * @param left        left edge of the entry
         * @param width       width of the entry
         * @param height      height of the entry
         * @param mouseX      unused
         * @param mouseY      unused
         * @param hovering    whether the mouse is over the entry
         * @param partialTick unused
         */
        @Override
        public void render(GuiGraphics graphics, int index, int top, int left, int width, int height, int mouseX, int mouseY,
                           boolean hovering, float partialTick) {
            int available = width - TAB_TEXT_PADDING * 2;

            if (available != this.textWidth) {
                this.textWidth = available;
                this.text = Language.getInstance().getVisualOrder(fitTitle(available));
            }

            int color = this.tab.hasInvalidField() ? INVALID_COLOR
                    : this.index == ConfigScreen.this.selectedTab || hovering ? LABEL_COLOR : TAB_COLOR;

            graphics.drawString(ConfigScreen.this.font, this.text, left + TAB_TEXT_PADDING,
                    top + (height - ConfigScreen.this.font.lineHeight) / 2, color);
        }

        /**
         * Returns the title as it fits the given width: whole when it fits, otherwise cut and ended with
         * {@link ConfigScreen#ELLIPSIS}.
         *
         * @param available width the title may take, in GUI pixels
         * @return the title to draw
         */
        private FormattedText fitTitle(int available) {
            Font font = ConfigScreen.this.font;

            if (font.width(this.tab.title) <= available)
                return this.tab.title;

            FormattedText cut = font.substrByWidth(this.tab.title, Math.max(0, available - font.width(ELLIPSIS)));

            return FormattedText.composite(cut, ELLIPSIS);
        }

        /**
         * Accepts every click, so the list selects the entry.
         *
         * @param mouseX unused
         * @param mouseY unused
         * @param button unused
         * @return true
         */
        @Override
        public boolean mouseClicked(double mouseX, double mouseY, int button) {
            return true;
        }

        /**
         * Narrates the tab title.
         *
         * @return the title
         */
        @Override
        public Component getNarration() {
            return this.tab.title;
        }
    }

    /**
     * Scrollable list of the selected tab's subsection headers and setting rows.
     */
    private class SettingsList extends ContainerObjectSelectionList<Row> {
        /**
         * Creates an empty list; its size is set by {@link ConfigScreen#repositionElements()}.
         *
         * @param minecraft client instance
         */
        SettingsList(Minecraft minecraft) {
            super(minecraft, ConfigScreen.this.width - SIDEBAR_WIDTH, ConfigScreen.this.height,
                    ConfigScreen.this.layout.getHeaderHeight(),
                    ConfigScreen.this.height - ConfigScreen.this.layout.getFooterHeight(), ROW_HEIGHT);
        }

        /**
         * Replaces the rows and scrolls to the top.
         *
         * @param rows rows of the selected tab
         */
        void showRows(List<Row> rows) {
            replaceEntries(rows);
            setScrollAmount(0.0);
        }

        /**
         * Makes the rows wide enough for a label and a number field, narrower when the list leaves no room for that.
         *
         * @return row width in GUI pixels
         */
        @Override
        public int getRowWidth() {
            return Math.min(ROW_WIDTH, this.width - ROW_MARGIN * 2);
        }

        /**
         * Puts the scroll bar just right of the rows, as later versions do by default; the default of this version
         * ignores the list's left edge.
         *
         * @return left edge of the scroll bar
         */
        @Override
        protected int getScrollbarPosition() {
            return this.x0 + this.width / 2 + getRowWidth() / 2 + SCROLLBAR_GAP;
        }
    }

    /**
     * Base row type of the list.
     */
    private abstract static class Row extends ContainerObjectSelectionList.Entry<Row> {
        /**
         * Creates the row.
         */
        Row() {
        }

        /**
         * Checks whether the row holds a value that cannot be saved.
         *
         * @return false; rows with a field override it
         */
        boolean isInvalid() {
            return false;
        }
    }

    /**
     * First row of every tab: the tab's title again, bold, white and centred, so the whole title shows even when the
     * sidebar has to cut it.
     */
    private class TitleEntry extends Row {
        private final Component title;

        /**
         * Creates the row.
         *
         * @param title tab title
         */
        TitleEntry(Component title) {
            this.title = title.copy().withStyle(ChatFormatting.BOLD);
        }

        /**
         * Draws the title in the middle of the row.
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
            graphics.drawCenteredString(ConfigScreen.this.font, this.title, left + width / 2,
                    top + (height - ConfigScreen.this.font.lineHeight) / 2, LABEL_COLOR);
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
         * Returns no narratable children; the title is narrated with the tab.
         *
         * @return an empty list
         */
        @Override
        public List<? extends NarratableEntry> narratables() {
            return List.of();
        }
    }

    /**
     * Row with a left-aligned subsection title, underlined in a warm colour, so it stands apart from the white setting
     * labels.
     */
    private class SubsectionEntry extends Row {
        private final Component title;

        /**
         * Creates the row.
         *
         * @param title subsection title
         */
        SubsectionEntry(Component title) {
            this.title = title.copy().withStyle(ChatFormatting.UNDERLINE);
        }

        /**
         * Draws the title at the left edge of the row.
         *
         * @param graphics    graphics to draw with
         * @param index       unused
         * @param top         top of the row
         * @param left        left edge of the row
         * @param width       unused
         * @param height      height of the row
         * @param mouseX      unused
         * @param mouseY      unused
         * @param hovering    unused
         * @param partialTick unused
         */
        @Override
        public void render(GuiGraphics graphics, int index, int top, int left, int width, int height, int mouseX, int mouseY,
                           boolean hovering, float partialTick) {
            graphics.drawString(ConfigScreen.this.font, this.title, left,
                    top + (height - ConfigScreen.this.font.lineHeight) / 2, SUBSECTION_COLOR);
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
     * Row with a setting label on the left and a button that changes the value on the right.
     */
    private class ButtonEntry extends Row {
        private final Component label;
        private final CycleButton<?> button;

        /**
         * Creates the row.
         *
         * @param label  setting name
         * @param button on/off button or one that goes through the choices
         */
        ButtonEntry(Component label, CycleButton<?> button) {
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
            graphics.drawString(ConfigScreen.this.font, this.label, left,
                    top + (height - ConfigScreen.this.font.lineHeight) / 2, LABEL_COLOR);
            this.button.setPosition(left + width - this.button.getWidth(), top + (height - FIELD_HEIGHT) / 2);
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
    private class NumberEntry extends Row {
        private final Component label;
        private final EditBox box;
        private final float min;
        private final float max;
        private final boolean wholeOnly;
        private boolean valid = true;

        /**
         * Creates the row.
         *
         * @param label     setting name
         * @param box       number field
         * @param min       lowest allowed value
         * @param max       highest allowed value
         * @param wholeOnly whether only whole numbers are valid
         */
        NumberEntry(Component label, EditBox box, float min, float max, boolean wholeOnly) {
            this.label = label;
            this.box = box;
            this.min = min;
            this.max = max;
            this.wholeOnly = wholeOnly;
        }

        /**
         * Checks whether the field text is not a valid value, as found when it last changed.
         *
         * @return whether the field is invalid
         */
        @Override
        boolean isInvalid() {
            return !this.valid;
        }

        /**
         * Parses the field text.
         *
         * @return the value, or null if the text is not a finite number within the allowed range, or has a fraction
         * where only whole numbers are valid
         */
        @Nullable
        Float parse() {
            try {
                float value = Float.parseFloat(this.box.getValue().trim().replace(',', '.'));
                boolean whole = !this.wholeOnly || value == Math.rint(value);

                return Float.isFinite(value) && whole && value >= this.min && value <= this.max ? value : null;
            } catch (NumberFormatException exception) {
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
            graphics.drawString(ConfigScreen.this.font, this.label, left,
                    top + (height - ConfigScreen.this.font.lineHeight) / 2, LABEL_COLOR);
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
