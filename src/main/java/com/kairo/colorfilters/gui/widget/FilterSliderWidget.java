package com.kairo.colorfilters.gui.widget;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.narration.NarrationMessageBuilder;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;

import java.util.function.Consumer;
import java.util.function.Function;

public final class FilterSliderWidget extends ClickableWidget {
    private final float min;
    private final float max;
    private final float defaultValue;
    private final Function<Float, String> formatter;
    private final Consumer<Float> onValueChanged;

    private double normalizedValue;
    private boolean dragging;

    public FilterSliderWidget(
        int x,
        int y,
        int width,
        int height,
        float min,
        float max,
        float initialValue,
        float defaultValue,
        Function<Float, String> formatter,
        Consumer<Float> onValueChanged
    ) {
        super(x, y, width, height, Text.empty());
        this.min = min;
        this.max = max;
        this.defaultValue = defaultValue;
        this.formatter = formatter;
        this.onValueChanged = onValueChanged;
        setActualValue(initialValue, false);
    }

    public float getActualValue() {
        return MathHelper.lerp((float) normalizedValue, min, max);
    }

    public void setActualValue(float value, boolean notify) {
        float clamped = MathHelper.clamp(value, min, max);
        this.normalizedValue = (clamped - min) / (max - min);
        if (notify && onValueChanged != null) {
            onValueChanged.accept(clamped);
        }
    }

    public boolean isModified() {
        return Math.abs(getActualValue() - defaultValue) > 0.004f;
    }

    private void updateFromMouse(double mouseX) {
        double rel = (mouseX - (getX() + 3)) / (double) Math.max(1, width - 6);
        this.normalizedValue = MathHelper.clamp(rel, 0.0, 1.0);
        if (onValueChanged != null) {
            onValueChanged.accept(getActualValue());
        }
    }

    @Override
    protected void renderWidget(DrawContext context, int mouseX, int mouseY, float delta) {
        int x = getX();
        int y = getY();
        int w = getWidth();
        int h = getHeight();

        int bgColor = isHovered() ? 0xCC2A2A2A : 0xCC1E1E1E;
        int borderColor = isHovered() ? 0xFF8A8A8A : 0xFF4A4A4A;
        context.fill(x, y, x + w, y + h, bgColor);
        context.drawBorder(x, y, w, h, borderColor);

        int handleWidth = 6;
        int trackWidth = w - 2 - handleWidth;
        int handleX = x + 1 + (int) Math.round(normalizedValue * trackWidth);
        int handleColor = (isHovered() || dragging) ? 0xFFD8D8D8 : 0xFFA8A8A8;
        context.fill(handleX, y + 1, handleX + handleWidth, y + h - 1, handleColor);
        context.drawBorder(handleX, y + 1, handleWidth, h - 2, 0xFF202020);

        String label = formatter.apply(getActualValue());
        var textRenderer = MinecraftClient.getInstance().textRenderer;
        int textX = x + (w - textRenderer.getWidth(label)) / 2;
        int textY = y + (h - 8) / 2;
        context.drawTextWithShadow(textRenderer, label, textX, textY, 0xFFFFFFFF);
    }

    @Override
    public void onClick(double mouseX, double mouseY) {
        this.dragging = true;
        updateFromMouse(mouseX);
    }

    @Override
    protected void onDrag(double mouseX, double mouseY, double deltaX, double deltaY) {
        if (this.dragging) {
            updateFromMouse(mouseX);
        }
    }

    @Override
    public void onRelease(double mouseX, double mouseY) {
        this.dragging = false;
    }

    @Override
    protected void appendClickableNarrations(NarrationMessageBuilder builder) {
        appendDefaultNarrations(builder);
    }
}
