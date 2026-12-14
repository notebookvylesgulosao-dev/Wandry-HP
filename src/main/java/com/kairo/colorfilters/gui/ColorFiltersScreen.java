package com.kairo.colorfilters.gui;

import com.kairo.colorfilters.config.ColorPreset;
import com.kairo.colorfilters.config.FilterConfig;
import com.kairo.colorfilters.gui.widget.FilterSliderWidget;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Style;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Supplier;

public final class ColorFiltersScreen extends Screen {
    private enum Tab {
        COLOR,
        DETAILS
    }

    private record SettingRow(
        String label,
        BooleanSupplier isModified,
        ClickableWidget controlWidget,
        ButtonWidget resetButton,
        Runnable syncFromConfig
    ) {
    }

    private final Screen parent;
    private final FilterConfig backupConfig;
    private Tab activeTab = Tab.COLOR;
    private String searchQuery = "";

    private TextFieldWidget searchField;
    private ButtonWidget prevArrowButton;
    private ButtonWidget colorTabButton;
    private ButtonWidget detailsTabButton;
    private ButtonWidget nextArrowButton;
    private ButtonWidget discardButton;
    private ButtonWidget saveQuitButton;

    private final List<SettingRow> rows = new ArrayList<>();
    private int scrollOffset = 0;

    public ColorFiltersScreen(Screen parent) {
        super(Text.translatable("screen.colorfilters.title"));
        this.parent = parent;
        this.backupConfig = FilterConfig.getInstance().copy();
    }

    @Override
    protected void init() {
        clearChildren();
        rows.clear();

        int topBarY = 26;
        int topBarHeight = 20;
        int sideMargin = 18;

        prevArrowButton = ButtonWidget.builder(Text.literal("◄"), btn -> switchTab(Tab.COLOR))
            .dimensions(4, topBarY, 12, topBarHeight)
            .build();
        addDrawableChild(prevArrowButton);

        colorTabButton = ButtonWidget.builder(Text.literal("Color"), btn -> switchTab(Tab.COLOR))
            .dimensions(sideMargin + 6, topBarY + 2, 42, topBarHeight - 4)
            .build();
        addDrawableChild(colorTabButton);

        detailsTabButton = ButtonWidget.builder(Text.literal("Details"), btn -> switchTab(Tab.DETAILS))
            .dimensions(sideMargin + 50, topBarY + 2, 48, topBarHeight - 4)
            .build();
        addDrawableChild(detailsTabButton);

        nextArrowButton = ButtonWidget.builder(Text.literal("►"), btn -> switchTab(Tab.DETAILS))
            .dimensions(width - 16, topBarY, 12, topBarHeight)
            .build();
        addDrawableChild(nextArrowButton);

        int searchWidth = Math.min(580, width - 120);
        int searchX = (width - searchWidth) / 2;
        int searchY = 56;
        searchField = new TextFieldWidget(textRenderer, searchX, searchY, searchWidth, 16, Text.literal("Search"));
        searchField.setPlaceholder(Text.literal("Search...").setStyle(Style.EMPTY.withColor(0x888888)));
        searchField.setText(searchQuery);
        searchField.setChangedListener(text -> {
            this.searchQuery = text;
            this.scrollOffset = 0;
            layoutRows();
        });
        addDrawableChild(searchField);

        if (activeTab == Tab.COLOR) {
            buildColorTabRows();
        } else {
            buildDetailsTabRows();
        }

        int footerY = height - 24;
        int footerBtnWidth = Math.min(230, (width - 60) / 2);
        int gap = 8;
        int totalFooterWidth = footerBtnWidth * 2 + gap;
        int footerStartX = (width - totalFooterWidth) / 2;

        discardButton = ButtonWidget.builder(Text.literal("Discard Changes"), btn -> discardAndClose())
            .dimensions(footerStartX, footerY, footerBtnWidth, 18)
            .build();
        addDrawableChild(discardButton);

        saveQuitButton = ButtonWidget.builder(Text.literal("Save & Quit"), btn -> saveAndClose())
            .dimensions(footerStartX + footerBtnWidth + gap, footerY, footerBtnWidth, 18)
            .build();
        addDrawableChild(saveQuitButton);

        layoutRows();
    }

    private void switchTab(Tab target) {
        if (this.activeTab != target) {
            this.activeTab = target;
            this.scrollOffset = 0;
            init();
        }
    }

    private void buildColorTabRows() {
        FilterConfig cfg = FilterConfig.getInstance();

        addSliderRow(
            "Vibrance",
            FilterConfig.MIN_VIBRANCE, FilterConfig.MAX_VIBRANCE, FilterConfig.DEFAULT_VIBRANCE,
            () -> cfg.vibrance,
            val -> { cfg.vibrance = val; cfg.markCustomIfModified(); },
            val -> Math.round(val * 100f) + "%"
        );

        addSliderRow(
            "Saturation",
            FilterConfig.MIN_SATURATION, FilterConfig.MAX_SATURATION, FilterConfig.DEFAULT_SATURATION,
            () -> cfg.saturation,
            val -> { cfg.saturation = val; cfg.markCustomIfModified(); },
            val -> Math.round(val * 100f) + "%"
        );

        addSliderRow(
            "Brightness",
            FilterConfig.MIN_BRIGHTNESS, FilterConfig.MAX_BRIGHTNESS, FilterConfig.DEFAULT_BRIGHTNESS,
            () -> cfg.brightness,
            val -> { cfg.brightness = val; cfg.markCustomIfModified(); },
            val -> Math.round(val * 100f) + "%"
        );

        addSliderRow(
            "Contrast",
            FilterConfig.MIN_CONTRAST, FilterConfig.MAX_CONTRAST, FilterConfig.DEFAULT_CONTRAST,
            () -> cfg.contrast,
            val -> { cfg.contrast = val; cfg.markCustomIfModified(); },
            val -> Math.round(val * 100f) + "%"
        );

        addSliderRow(
            "Temperature",
            FilterConfig.MIN_TEMPERATURE, FilterConfig.MAX_TEMPERATURE, FilterConfig.DEFAULT_TEMPERATURE,
            () -> cfg.temperature,
            val -> { cfg.temperature = val; cfg.markCustomIfModified(); },
            val -> {
                int pct = Math.round(val * 100f);
                if (pct == 0) return "neutral";
                return (pct > 0 ? "+" : "") + pct + "%";
            }
        );

        addSliderRow(
            "Highlights",
            FilterConfig.MIN_HIGHLIGHTS, FilterConfig.MAX_HIGHLIGHTS, FilterConfig.DEFAULT_HIGHLIGHTS,
            () -> cfg.highlights,
            val -> { cfg.highlights = val; cfg.markCustomIfModified(); },
            val -> Math.round(val * 100f) + "%"
        );

        addSliderRow(
            "Shadows",
            FilterConfig.MIN_SHADOWS, FilterConfig.MAX_SHADOWS, FilterConfig.DEFAULT_SHADOWS,
            () -> cfg.shadows,
            val -> { cfg.shadows = val; cfg.markCustomIfModified(); },
            val -> Math.round(val * 100f) + "%"
        );

        addSliderRow(
            "Gamma",
            FilterConfig.MIN_GAMMA, FilterConfig.MAX_GAMMA, FilterConfig.DEFAULT_GAMMA,
            () -> cfg.gamma,
            val -> { cfg.gamma = val; cfg.markCustomIfModified(); },
            val -> Math.round(val * 100f) + "%"
        );
    }

    private void buildDetailsTabRows() {
        FilterConfig cfg = FilterConfig.getInstance();

        addBooleanRow(
            "Mod Enabled",
            FilterConfig.DEFAULT_MOD_ENABLED,
            () -> cfg.modEnabled,
            val -> cfg.modEnabled = val
        );

        addSliderRow(
            "Sharpness",
            FilterConfig.MIN_SHARPNESS, FilterConfig.MAX_SHARPNESS, FilterConfig.DEFAULT_SHARPNESS,
            () -> cfg.sharpness,
            val -> { cfg.sharpness = val; cfg.markCustomIfModified(); },
            val -> Math.round(val * 100f) + "%"
        );

        addBooleanRow(
            "Whole Screen",
            FilterConfig.DEFAULT_WHOLE_SCREEN,
            () -> cfg.wholeScreen,
            val -> cfg.wholeScreen = val
        );

        addBooleanRow(
            "Toggle Messages",
            FilterConfig.DEFAULT_TOGGLE_MESSAGES,
            () -> cfg.toggleMessages,
            val -> cfg.toggleMessages = val
        );

        ButtonWidget presetBtn = ButtonWidget.builder(
            Text.literal(cfg.getPresetEnum().getDisplayName()),
            btn -> {
                ColorPreset next = cfg.getPresetEnum().nextSelectable();
                cfg.applyPreset(next);
                btn.setMessage(Text.literal(next.getDisplayName()));
                syncAllRowsFromConfig();
            }
        ).dimensions(0, 0, 132, 16).build();

        ButtonWidget resetPresetBtn = ButtonWidget.builder(
            Text.literal("Reset"),
            btn -> {
                cfg.resetToVanilla();
                presetBtn.setMessage(Text.literal(cfg.getPresetEnum().getDisplayName()));
                syncAllRowsFromConfig();
            }
        ).dimensions(0, 0, 42, 16).build();

        addDrawableChild(presetBtn);
        addDrawableChild(resetPresetBtn);

        rows.add(new SettingRow(
            "Apply Preset",
            () -> cfg.getPresetEnum() != ColorPreset.VANILLA,
            presetBtn,
            resetPresetBtn,
            () -> presetBtn.setMessage(Text.literal(cfg.getPresetEnum().getDisplayName()))
        ));
    }

    private void addSliderRow(
        String label,
        float min,
        float max,
        float defaultValue,
        Supplier<Float> getter,
        Consumer<Float> setter,
        java.util.function.Function<Float, String> formatter
    ) {
        FilterSliderWidget slider = new FilterSliderWidget(
            0, 0, 132, 16,
            min, max, getter.get(), defaultValue,
            formatter,
            setter
        );

        ButtonWidget resetBtn = ButtonWidget.builder(
            Text.literal("Reset"),
            btn -> slider.setActualValue(defaultValue, true)
        ).dimensions(0, 0, 42, 16).build();

        addDrawableChild(slider);
        addDrawableChild(resetBtn);

        rows.add(new SettingRow(
            label,
            slider::isModified,
            slider,
            resetBtn,
            () -> slider.setActualValue(getter.get(), false)
        ));
    }

    private void addBooleanRow(
        String label,
        boolean defaultValue,
        BooleanSupplier getter,
        Consumer<Boolean> setter
    ) {
        ButtonWidget toggleBtn = ButtonWidget.builder(
            formatBooleanText(getter.getAsBoolean()),
            btn -> {
                boolean next = !getter.getAsBoolean();
                setter.accept(next);
                btn.setMessage(formatBooleanText(next));
            }
        ).dimensions(0, 0, 132, 16).build();

        ButtonWidget resetBtn = ButtonWidget.builder(
            Text.literal("Reset"),
            btn -> {
                setter.accept(defaultValue);
                toggleBtn.setMessage(formatBooleanText(defaultValue));
            }
        ).dimensions(0, 0, 42, 16).build();

        addDrawableChild(toggleBtn);
        addDrawableChild(resetBtn);

        rows.add(new SettingRow(
            label,
            () -> getter.getAsBoolean() != defaultValue,
            toggleBtn,
            resetBtn,
            () -> toggleBtn.setMessage(formatBooleanText(getter.getAsBoolean()))
        ));
    }

    private static Text formatBooleanText(boolean value) {
        return value
            ? Text.literal("Yes").setStyle(Style.EMPTY.withColor(0x55FF55))
            : Text.literal("No").setStyle(Style.EMPTY.withColor(0xFF5555));
    }

    private void syncAllRowsFromConfig() {
        for (SettingRow row : rows) {
            row.syncFromConfig().run();
        }
    }

    private List<SettingRow> getFilteredRows() {
        String q = searchQuery == null ? "" : searchQuery.trim().toLowerCase(Locale.ROOT);
        if (q.isEmpty()) {
            return rows;
        }
        List<SettingRow> filtered = new ArrayList<>();
        for (SettingRow row : rows) {
            if (row.label().toLowerCase(Locale.ROOT).contains(q)) {
                filtered.add(row);
            }
        }
        return filtered;
    }

    private void layoutRows() {
        for (SettingRow row : rows) {
            row.controlWidget().visible = false;
            row.resetButton().visible = false;
        }

        List<SettingRow> visibleRows = getFilteredRows();
        int startY = 82;
        int endY = height - 34;
        int rowPitch = 20;
        int maxVisible = Math.max(1, (endY - startY) / rowPitch);
        int maxScroll = Math.max(0, visibleRows.size() - maxVisible);
        if (scrollOffset > maxScroll) {
            scrollOffset = maxScroll;
        }

        int rightMargin = 46;
        int resetWidth = 40;
        int controlWidth = 132;
        int controlX = width - rightMargin - resetWidth - 3 - controlWidth;
        int resetX = width - rightMargin - resetWidth;

        for (int i = scrollOffset; i < visibleRows.size(); i++) {
            int visualIndex = i - scrollOffset;
            int rowY = startY + visualIndex * rowPitch;
            if (rowY + 16 > endY) {
                break;
            }
            SettingRow row = visibleRows.get(i);
            row.controlWidget().setX(controlX);
            row.controlWidget().setY(rowY);
            row.controlWidget().setWidth(controlWidth);
            row.controlWidget().visible = true;

            row.resetButton().setX(resetX);
            row.resetButton().setY(rowY);
            row.resetButton().setWidth(resetWidth);
            row.resetButton().visible = true;
        }
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        List<SettingRow> visibleRows = getFilteredRows();
        int startY = 82;
        int endY = height - 34;
        int maxVisible = Math.max(1, (endY - startY) / 20);
        int maxScroll = Math.max(0, visibleRows.size() - maxVisible);
        if (maxScroll > 0) {
            scrollOffset = Math.max(0, Math.min(maxScroll, scrollOffset - (int) Math.signum(verticalAmount)));
            layoutRows();
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        renderBackground(context, mouseX, mouseY, delta);
        context.fill(0, 0, width, height, 0x45121A08);

        context.drawCenteredTextWithShadow(textRenderer, this.title, width / 2, 10, 0xFFFFFFFF);

        int topBarY = 26;
        int topBarHeight = 20;
        int sideMargin = 18;
        context.fill(sideMargin, topBarY, width - sideMargin, topBarY + topBarHeight, 0x55101808);
        context.drawBorder(sideMargin, topBarY, width - sideMargin * 2, topBarHeight, 0x885A7A32);

        ButtonWidget activeBtn = activeTab == Tab.COLOR ? colorTabButton : detailsTabButton;
        context.drawBorder(activeBtn.getX() - 1, activeBtn.getY() - 1, activeBtn.getWidth() + 2, activeBtn.getHeight() + 2, 0xFFAAAAAA);

        super.render(context, mouseX, mouseY, delta);

        int leftMargin = 48;
        for (SettingRow row : getFilteredRows()) {
            if (!row.controlWidget().visible) {
                continue;
            }
            int textY = row.controlWidget().getY() + 4;
            boolean modified = row.isModified().getAsBoolean();
            Text labelText = Text.literal(row.label())
                .setStyle(Style.EMPTY.withItalic(modified).withColor(modified ? 0xFFFFFFFF : 0xFFB0B0B0));
            context.drawTextWithShadow(textRenderer, labelText, leftMargin, textY, 0xFFFFFFFF);
        }
    }

    private void discardAndClose() {
        FilterConfig.getInstance().copyFrom(this.backupConfig);
        closeScreen();
    }

    private void saveAndClose() {
        FilterConfig.getInstance().save();
        closeScreen();
    }

    private void closeScreen() {
        if (this.client != null) {
            this.client.setScreen(this.parent);
        }
    }

    @Override
    public void close() {
        discardAndClose();
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
