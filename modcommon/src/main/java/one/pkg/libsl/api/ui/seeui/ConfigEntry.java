/*
 * Copyright (C) 2026  404Setup.
 *
 * This program is free software: you can redistribute it and/or modify it under the terms of the GNU General Public License as published by the Free Software Foundation, either version 3 of the License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License along with this program. If not, see <https://www.gnu.org/licenses/>.
 */

package one.pkg.libsl.api.ui.seeui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.TextAlignment;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import org.jspecify.annotations.NonNull;

import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Base class for configuration entries that can be displayed and edited in the UI.
 */
public abstract class ConfigEntry {
    protected static final Pattern TRAILING_ZEROS = Pattern.compile("\\.?0+$");
    protected final Field field;
    protected final String category;
    protected final String key;
    protected final String comment;
    protected final String keyword;

    /**
     * Constructs a new ConfigEntry.
     *
     * @param field    the field associated with this entry
     * @param category the category this entry belongs to
     * @param key      the unique key for this entry
     * @param comment  the comment/description for this entry
     * @param keyword  the mod's keyword/prefix used for translations
     */
    public ConfigEntry(Field field, String category, String key, String comment, String keyword) {
        this.field = field;
        this.category = category;
        this.key = key;
        this.comment = comment;
        this.keyword = keyword;
        this.field.setAccessible(true);
    }

    static String extractOptionKey(String option) {
        int sep = option.indexOf(':');
        return sep >= 0 ? option.substring(0, sep) : option;
    }

    static void saveOptionValue(Field field, String value) throws IllegalAccessException, NumberFormatException {
        Class<?> type = field.getType();
        if (type == String.class) {
            field.set(null, value);
        } else if (type.isEnum()) {
            try {
                @SuppressWarnings({"unchecked", "rawtypes"})
                Object enumVal = Enum.valueOf((Class) type, value);
                field.set(null, enumVal);
            } catch (IllegalArgumentException ex) {
                for (Object enumConstant : type.getEnumConstants()) {
                    if (enumConstant.toString().equals(value)) {
                        field.set(null, enumConstant);
                        break;
                    }
                }
            }
        } else if (type == int.class || type == Integer.class) {
            int val = Integer.parseInt(value);
            if (type == int.class) field.setInt(null, val);
            else field.set(null, val);
        } else if (type == long.class || type == Long.class) {
            long val = Long.parseLong(value);
            if (type == long.class) field.setLong(null, val);
            else field.set(null, val);
        } else if (type == double.class || type == Double.class) {
            double val = Double.parseDouble(value);
            if (!Double.isFinite(val)) return;
            if (type == double.class) field.setDouble(null, val);
            else field.set(null, val);
        } else if (type == float.class || type == Float.class) {
            float val = Float.parseFloat(value);
            if (!Float.isFinite(val)) return;
            if (type == float.class) field.setFloat(null, val);
            else field.set(null, val);
        } else if (type == boolean.class || type == Boolean.class) {
            if ("true".equalsIgnoreCase(value) || "false".equalsIgnoreCase(value)) {
                boolean val = Boolean.parseBoolean(value);
                if (type == boolean.class) field.setBoolean(null, val);
                else field.set(null, val);
            }
        }
    }

    static double clampSliderInitial(double rawValue, double min, double max) {
        if (!Double.isFinite(min) || !Double.isFinite(max) || max <= min) {
            return Double.isFinite(min) ? min : 0.0;
        }
        if (!Double.isFinite(rawValue)) {
            return min;
        }
        return Math.clamp(rawValue, min, max);
    }

    static double sliderRatio(double actualValue, double min, double max) {
        if (!Double.isFinite(min) || !Double.isFinite(max) || max <= min) {
            return 0.0;
        }
        return Math.clamp((actualValue - min) / (max - min), 0.0, 1.0);
    }

    static double roundSliderDouble(double newValue) {
        if (!Double.isFinite(newValue)) {
            return 0.0;
        }
        return BigDecimal.valueOf(newValue).setScale(8, RoundingMode.HALF_UP).doubleValue();
    }

    static void saveSliderValue(Field field, double actualValue) throws IllegalAccessException {
        Class<?> type = field.getType();
        if (type == int.class) field.setInt(null, (int) actualValue);
        else if (type == Integer.class) field.set(null, (int) actualValue);
        else if (type == long.class) field.setLong(null, (long) actualValue);
        else if (type == Long.class) field.set(null, (long) actualValue);
        else if (type == double.class) field.setDouble(null, actualValue);
        else if (type == Double.class) field.set(null, actualValue);
        else if (type == float.class) field.setFloat(null, (float) actualValue);
        else if (type == Float.class) field.set(null, (float) actualValue);
    }

    private static EditBox createLabeledEditBox(int x, int y, int width, int height, Component label) {
        Font font = Minecraft.getInstance().font;
        return new EditBox(font, x, y, width, height, label) {
            private final int labelWidth = font.width(getMessage());
            private final Component activeLabel = getMessage().copy().withStyle(Style.EMPTY.withColor(0xFFFFFFFF));
            private final Component inactiveLabel = getMessage().copy().withStyle(Style.EMPTY.withColor(0xFF48494A));

            @Override
            public void extractWidgetRenderState(@NonNull GuiGraphicsExtractor extractor, int mouseX, int mouseY, float partialTick) {
                int x = getX();
                int y = getY();
                int width = getWidth();
                int height = getHeight();
                if (width <= 0 || height <= 0) return;

                int padding = 4;
                int maxLabelWidth = Math.max(0, width / 2);
                int drawnLabelWidth = Math.min(labelWidth, maxLabelWidth);
                int boxWidth = Math.min(width, Math.max(10, width - drawnLabelWidth - padding));
                int boxX = Math.min(x + drawnLabelWidth + padding, x + width - boxWidth);
                int availableLabelWidth = Math.max(0, boxX - x - padding);

                if (availableLabelWidth > 0) {
                    Component drawnLabel = labelWidth > availableLabelWidth
                            ? Component.literal(font.plainSubstrByWidth(getMessage().getString(), availableLabelWidth))
                                    .withStyle(Style.EMPTY.withColor(active ? 0xFFFFFFFF : 0xFF48494A))
                            : (active ? activeLabel : inactiveLabel);
                    extractor.textRendererForWidget(this, GuiGraphicsExtractor.HoveredTextEffects.NONE)
                            .accept(TextAlignment.LEFT, x, y + (height - 8) / 2, drawnLabel);
                }

                this.setX(boxX);
                this.setWidth(boxWidth);
                try {
                    super.extractWidgetRenderState(extractor, mouseX, mouseY, partialTick);
                } finally {
                    this.setX(x);
                    this.setWidth(width);
                }
            }
        };
    }

    /**
     * Creates a Minecraft UI widget for editing this configuration entry.
     *
     * @param x      the x position of the widget
     * @param y      the y position of the widget
     * @param width  the width of the widget
     * @param height the height of the widget
     * @return the created widget
     */
    public abstract AbstractWidget createWidget(int x, int y, int width, int height);

    /**
     * Saves the current value of the widget back to the associated field.
     */
    public abstract void save();

    /**
     * Returns the translated label for this configuration entry.
     *
     * @return the label component
     */
    public Component getLabel() {
        return Component.translatable(keyword + ".config.entry." + category + "." + key);
    }

    /**
     * Returns the category of this entry.
     *
     * @return the category name
     */
    public String getCategory() {
        return category;
    }

    /**
     * Returns the tooltip for this configuration entry, either from translations or the comment.
     *
     * @return the tooltip component, or null if no description is available
     */
    public Component getTooltip() {
        String tooltipKey = keyword + ".config.entry." + category + "." + key + ".desc";
        if (Language.getInstance().has(tooltipKey)) {
            return Component.translatable(tooltipKey);
        }
        if (comment == null || comment.isEmpty()) return null;
        return Component.literal(comment);
    }

    /**
     * A configuration entry for boolean values, represented as a toggle button.
     */
    public static class BooleanEntry extends ConfigEntry {
        private boolean value;

        /**
         * Constructs a new BooleanEntry.
         *
         * @param field    the boolean field associated with this entry
         * @param category the category this entry belongs to
         * @param key      the unique key for this entry
         * @param comment  the comment/description for this entry
         * @param keyword  the mod's keyword/prefix used for translations
         */
        public BooleanEntry(Field field, String category, String key, String comment, String keyword) {
            super(field, category, key, comment, keyword);
            try {
                Object val = field.get(null);
                this.value = val instanceof Boolean ? (Boolean) val : false;
            } catch (IllegalAccessException e) {
                this.value = false;
            }
        }

        @Override
        public AbstractWidget createWidget(int x, int y, int width, int height) {
            return CycleButton.onOffBuilder(value)
                    .create(x, y, width, height, getLabel(), (_, newValue) -> {
                        this.value = newValue;
                        this.save();
                    });
        }

        @Override
        public void save() {
            try {
                field.set(null, value);
            } catch (IllegalAccessException e) {
                e.printStackTrace();
            }
        }
    }

    /**
     * A configuration entry for integer values, represented as a text input field with range validation.
     */
    public static class IntegerEntry extends ConfigEntry {
        private final double min;
        private final double max;
        private int value;

        /**
         * Constructs a new IntegerEntry.
         *
         * @param field    the integer field associated with this entry
         * @param category the category this entry belongs to
         * @param key      the unique key for this entry
         * @param comment  the comment/description for this entry
         * @param keyword  the mod's keyword/prefix used for translations
         * @param min      the minimum allowed value
         * @param max      the maximum allowed value
         */
        public IntegerEntry(Field field, String category, String key, String comment, String keyword, double min, double max) {
            super(field, category, key, comment, keyword);
            this.min = min;
            this.max = max;
            try {
                Object val = field.get(null);
                this.value = val instanceof Number ? ((Number) val).intValue() : 0;
            } catch (IllegalAccessException e) {
                this.value = 0;
            }
        }

        @Override
        public AbstractWidget createWidget(int x, int y, int width, int height) {
            EditBox editBox = createLabeledEditBox(x, y, width, height, getLabel());
            editBox.setValue(String.valueOf(value));
            editBox.setResponder(s -> {
                if (s.isEmpty() || s.equals("-")) return;
                try {
                    int val = Integer.parseInt(s);
                    if (val >= min && val <= max) {
                        this.value = val;
                        this.save();
                    }
                } catch (NumberFormatException ignored) {
                }
            });
            return editBox;
        }

        @Override
        public void save() {
            try {
                if (field.getType() == int.class) field.setInt(null, value);
                else field.set(null, value);
            } catch (IllegalAccessException e) {
                e.printStackTrace();
            }
        }
    }

    /**
     * A configuration entry for long values, represented as a text input field with range validation.
     */
    public static class LongEntry extends ConfigEntry {
        private final double min;
        private final double max;
        private long value;

        /**
         * Constructs a new LongEntry.
         *
         * @param field    the long field associated with this entry
         * @param category the category this entry belongs to
         * @param key      the unique key for this entry
         * @param comment  the comment/description for this entry
         * @param keyword  the mod's keyword/prefix used for translations
         * @param min      the minimum allowed value
         * @param max      the maximum allowed value
         */
        public LongEntry(Field field, String category, String key, String comment, String keyword, double min, double max) {
            super(field, category, key, comment, keyword);
            this.min = min;
            this.max = max;
            try {
                Object val = field.get(null);
                this.value = val instanceof Number ? ((Number) val).longValue() : 0L;
            } catch (IllegalAccessException e) {
                this.value = 0L;
            }
        }

        @Override
        public AbstractWidget createWidget(int x, int y, int width, int height) {
            EditBox editBox = createLabeledEditBox(x, y, width, height, getLabel());
            editBox.setValue(String.valueOf(value));
            editBox.setResponder(s -> {
                if (s.isEmpty() || s.equals("-")) return;
                try {
                    long val = Long.parseLong(s);
                    if (val >= min && val <= max) {
                        this.value = val;
                        this.save();
                    }
                } catch (NumberFormatException ignored) {
                }
            });
            return editBox;
        }

        @Override
        public void save() {
            try {
                if (field.getType() == long.class) field.setLong(null, value);
                else field.set(null, value);
            } catch (IllegalAccessException e) {
                e.printStackTrace();
            }
        }
    }

    /**
     * A configuration entry for double/float values, represented as a text input field with range validation.
     */
    public static class DoubleEntry extends ConfigEntry {
        private final double min;
        private final double max;
        private double value;

        /**
         * Constructs a new DoubleEntry.
         *
         * @param field    the double or float field associated with this entry
         * @param category the category this entry belongs to
         * @param key      the unique key for this entry
         * @param comment  the comment/description for this entry
         * @param keyword  the mod's keyword/prefix used for translations
         * @param min      the minimum allowed value
         * @param max      the maximum allowed value
         */
        public DoubleEntry(Field field, String category, String key, String comment, String keyword, double min, double max) {
            super(field, category, key, comment, keyword);
            this.min = min;
            this.max = max;
            boolean isFloat = field.getType() == float.class || field.getType() == Float.class;
            try {
                Object val = field.get(null);
                this.value = val instanceof Number num
                        ? (isFloat ? num.floatValue() : num.doubleValue())
                        : 0.0;
            } catch (IllegalAccessException e) {
                this.value = 0.0;
            }
        }

        @Override
        public AbstractWidget createWidget(int x, int y, int width, int height) {
            boolean isFloat = field.getType() == float.class || field.getType() == Float.class;
            EditBox editBox = createLabeledEditBox(x, y, width, height, getLabel());
            editBox.setValue(isFloat ? String.valueOf((float) value) : String.valueOf(value));
            editBox.setResponder(s -> {
                if (s.isEmpty() || s.equals("-") || s.equals(".") || s.equals("-.")) return;
                char last = s.charAt(s.length() - 1);
                if (last == 'd' || last == 'D' || last == 'f' || last == 'F') return;
                try {
                    double val = Double.parseDouble(s);
                    if (!Double.isFinite(val)) return;
                    if (isFloat && Math.abs(val) > Float.MAX_VALUE) return;
                    if (val >= min && val <= max) {
                        this.value = val;
                        this.save();
                    }
                } catch (NumberFormatException ignored) {
                }
            });
            return editBox;
        }

        @Override
        public void save() {
            try {
                if (field.getType() == double.class) field.setDouble(null, value);
                else if (field.getType() == float.class) field.setFloat(null, (float) value);
                else if (field.getType() == Float.class) field.set(null, (float) value);
                else field.set(null, value);
            } catch (IllegalAccessException e) {
                e.printStackTrace();
            }
        }
    }

    /**
     * A configuration entry that cycles through a set of predefined options.
     */
    public static class CycleEntry extends ConfigEntry {
        private final String[] options;
        private String value;

        /**
         * Constructs a new CycleEntry.
         *
         * @param field    the field associated with this entry
         * @param category the category this entry belongs to
         * @param key      the unique key for this entry
         * @param comment  the comment/description for this entry
         * @param keyword  the mod's keyword/prefix used for translations
         * @param options  the set of predefined options
         */
        public CycleEntry(Field field, String category, String key, String comment, String keyword, String[] options) {
            super(field, category, key, comment, keyword);
            this.options = options;
            String defaultOption = options.length == 0 ? "" : extractOptionKey(options[0]);
            try {
                Object obj = field.get(null);
                this.value = obj != null ? String.valueOf(obj) : defaultOption;
            } catch (IllegalAccessException e) {
                this.value = defaultOption;
            }
        }

        @Override
        public AbstractWidget createWidget(int x, int y, int width, int height) {
            java.util.List<String> optionKeys = new java.util.ArrayList<>();
            Map<String, Component> optionComponents = new LinkedHashMap<>();
            for (String opt : options) {
                if (opt.contains(":")) {
                    String[] split = opt.split(":", 2);
                    optionKeys.add(split[0]);
                    optionComponents.put(split[0], Component.literal(split[1]));
                } else {
                    optionKeys.add(opt);
                    optionComponents.put(opt, Component.literal(opt));
                }
            }
            return CycleButton.<String>builder(val ->
                            optionComponents.getOrDefault(val, Component.literal(val)), () -> value)
                    .withValues(optionKeys)
                    .create(x, y, width, height, getLabel(), (_, newValue) -> {
                        this.value = newValue;
                        this.save();
                    });
        }

        @Override
        public void save() {
            try {
                saveOptionValue(field, value);
            } catch (IllegalAccessException | NumberFormatException e) {
                e.printStackTrace();
            }
        }
    }

    /**
     * A configuration entry that uses a slider to select a numerical value within a range.
     */
    public static class SliderEntry extends ConfigEntry {
        private final double min;
        private final double max;
        private final boolean isInteger;
        private double actualValue;

        /**
         * Constructs a new SliderEntry.
         *
         * @param field    the numerical field associated with this entry
         * @param category the category this entry belongs to
         * @param key      the unique key for this entry
         * @param comment  the comment/description for this entry
         * @param keyword  the mod's keyword/prefix used for translations
         * @param min      the minimum allowed value
         * @param max      the maximum allowed value
         */
        public SliderEntry(Field field, String category, String key, String comment, String keyword, double min, double max) {
            super(field, category, key, comment, keyword);
            this.min = min;
            this.max = max;
            Class<?> type = field.getType();
            this.isInteger = type == int.class || type == Integer.class || type == long.class || type == Long.class;
            try {
                Object raw = field.get(null);
                double rawVal = raw instanceof Number num ? num.doubleValue() : min;
                this.actualValue = clampSliderInitial(rawVal, min, max);
            } catch (IllegalAccessException e) {
                this.actualValue = clampSliderInitial(min, min, max);
            }
        }

        @Override
        public AbstractWidget createWidget(int x, int y, int width, int height) {
            return new AbstractSliderButton(x, y, width, height, getLabel(), sliderRatio(actualValue, min, max)) {
                {
                    updateMessage();
                }

                @Override
                protected void updateMessage() {
                    String valStr;
                    if (isInteger) {
                        valStr = String.valueOf((long) actualValue);
                    } else {
                        valStr = TRAILING_ZEROS.matcher(String.format(Locale.ROOT, "%.8f", actualValue)).replaceAll("");
                    }
                    setMessage(getLabel().copy().append(": ").append(valStr));
                }

                @Override
                protected void applyValue() {
                    if (!Double.isFinite(min) || !Double.isFinite(max) || max <= min) return;
                    double newValue = min + (max - min) * this.value;
                    if (isInteger) {
                        actualValue = Math.clamp(Math.round(newValue), min, max);
                        this.value = sliderRatio(actualValue, min, max);
                    } else {
                        actualValue = Math.clamp(roundSliderDouble(newValue), min, max);
                    }
                    updateMessage();
                    save();
                }

                @Override
                public void extractWidgetRenderState(@NonNull GuiGraphicsExtractor extractor, int mouseX, int mouseY, float partialTick) {
                    super.extractWidgetRenderState(extractor, mouseX, mouseY, partialTick);
                }

                @Override
                public void updateWidgetNarration(@NonNull NarrationElementOutput output) {
                }
            };
        }

        @Override
        public void save() {
            try {
                saveSliderValue(field, actualValue);
            } catch (IllegalAccessException e) {
                e.printStackTrace();
            }
        }
    }
}
