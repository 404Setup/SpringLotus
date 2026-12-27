/*
 * Copyright (C) 2026  404Setup.
 *
 * This program is free software: you can redistribute it and/or modify it under the terms of the GNU General Public License as published by the Free Software Foundation, either version 3 of the License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License along with this program. If not, see <https://www.gnu.org/licenses/>.
 */

package one.pkg.libsl.api.ui.oreui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.TextAlignment;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import org.jspecify.annotations.NonNull;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * A widget that displays a group of buttons where only one can be selected at a time.
 */
public class OreUIButtonGroup extends AbstractWidget {
    private final List<Component> options;
    private final List<Component> cachedOptions;
    private final Consumer<Integer> onSelect;
    private int selectedIndex;

    /**
     * Constructs a new {@code OreUIButtonGroup}.
     *
     * @param x             The x-position.
     * @param y             The y-position.
     * @param width         The total width of the group.
     * @param height        The height of the buttons.
     * @param options       The list of components representing each button's text.
     * @param selectedIndex The initially selected index.
     * @param onSelect      The callback when a button is selected.
     */
    protected OreUIButtonGroup(int x, int y, int width, int height, List<Component> options,
                               int selectedIndex, Consumer<Integer> onSelect) {
        super(x, y, width, height, Component.empty());
        this.options = options == null ? List.of() : List.copyOf(options);
        this.cachedOptions = new ArrayList<>(this.options.size());
        for (Component opt : this.options) {
            this.cachedOptions.add(opt.copy().withStyle(Style.EMPTY.withColor(0xFFFFFFFF).withBold(false)));
        }
        this.selectedIndex = this.options.isEmpty() ? -1 : Math.clamp(selectedIndex, -1, this.options.size() - 1);
        this.onSelect = onSelect;
    }

    /**
     * Creates a new builder for an {@code OreUIButtonGroup}.
     *
     * @return A new {@link Builder} instance.
     */
    public static Builder builder() {
        return new Builder();
    }

    private int segmentStart(int index) {
        int count = options.size();
        int baseWidth = width / count;
        int remainder = width % count;
        return getX() + index * baseWidth + Math.min(index, remainder);
    }

    private int segmentWidth(int index) {
        int count = options.size();
        int baseWidth = width / count;
        int remainder = width % count;
        return baseWidth + (index < remainder ? 1 : 0);
    }

    @Override
    public void extractWidgetRenderState(@NonNull GuiGraphicsExtractor extractor, int mouseX, int mouseY,
                                         float partialTick) {
        if (options.isEmpty() || width <= 0 || height <= 0) return;
        boolean disabled = !active;
        var textCollector = extractor.textRendererForWidget(this, GuiGraphicsExtractor.HoveredTextEffects.NONE);
        for (int i = 0; i < options.size(); i++) {
            int btnX = segmentStart(i);
            int btnWidth = segmentWidth(i);
            boolean isSelected = i == selectedIndex;
            boolean isHovered = !disabled && mouseX >= btnX &&
                    mouseX < btnX + btnWidth && mouseY >= getY() && mouseY < getY() + height;

            int bgColor = disabled ? (isSelected ? 0xFF8C8D90 : 0xFFD0D1D4)
                    : (isSelected ? 0xFF3C8527 : (isHovered ? 0xFFB1B2B5 : 0xFFD0D1D4));
            int borderColor = disabled ? 0xFF8C8D90 : 0xFF1E1E1F;

            extractor.fill(btnX, getY(), btnX + btnWidth, getY() + height, borderColor);
            if (btnWidth > 2 && height > 2) {
                extractor.fill(btnX + 1, getY() + 1, btnX + btnWidth - 1, getY() + height - 1, bgColor);
            }

            textCollector.accept(
                    TextAlignment.CENTER,
                    btnX + btnWidth / 2,
                    getY() + (height - 8) / 2,
                    cachedOptions.get(i)
            );
        }
    }

    @Override
    public boolean mouseClicked(@NonNull MouseButtonEvent event, boolean isDouble) {
        if (!this.active || !this.visible || !this.isValidClickButton(event.button()) || options.isEmpty()) {
            return false;
        }
        double mouseX = event.x();
        double mouseY = event.y();
        if (!this.isMouseOver(mouseX, mouseY)) {
            return false;
        }
        for (int i = 0; i < options.size(); i++) {
            int btnX = segmentStart(i);
            int btnWidth = segmentWidth(i);
            if (mouseX >= btnX && mouseX < btnX + btnWidth) {
                if (i != selectedIndex) {
                    selectedIndex = i;
                    if (onSelect != null) onSelect.accept(selectedIndex);
                    this.playDownSound(Minecraft.getInstance().getSoundManager());
                }
                return true;
            }
        }
        return false;
    }

    @Override
    protected void updateWidgetNarration(@NonNull NarrationElementOutput output) {
    }

    /**
     * A builder class for creating {@link OreUIButtonGroup} instances.
     */
    public static class Builder {
        private int x, y, width = 150, height = 24;
        private List<Component> options = new ArrayList<>();
        private int selectedIndex = 0;
        private Consumer<Integer> onSelect;

        /**
         * Sets the position of the button group.
         *
         * @param x The x-position.
         * @param y The y-position.
         * @return This builder instance.
         */
        public Builder pos(int x, int y) {
            this.x = x;
            this.y = y;
            return this;
        }

        /**
         * Sets the size of the button group.
         *
         * @param width  The total width.
         * @param height The height.
         * @return This builder instance.
         */
        public Builder size(int width, int height) {
            this.width = width;
            this.height = height;
            return this;
        }

        /**
         * Sets the options for the button group.
         *
         * @param options The list of button labels.
         * @return This builder instance.
         */
        public Builder options(List<Component> options) {
            this.options = options;
            return this;
        }

        /**
         * Sets the initially selected index.
         *
         * @param index The selected index.
         * @return This builder instance.
         */
        public Builder selectedIndex(int index) {
            this.selectedIndex = index;
            return this;
        }

        /**
         * Sets the callback for when a selection is made.
         *
         * @param onSelect The callback.
         * @return This builder instance.
         */
        public Builder onSelect(Consumer<Integer> onSelect) {
            this.onSelect = onSelect;
            return this;
        }

        /**
         * Builds the {@link OreUIButtonGroup} instance.
         *
         * @return A new {@link OreUIButtonGroup}.
         */
        public OreUIButtonGroup build() {
            return new OreUIButtonGroup(x, y, width, height, options, selectedIndex, onSelect);
        }
    }
}
