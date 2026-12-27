package one.pkg.libsl.api.ui.seeui;

import one.pkg.config.annotation.config.ConfigTarget;
import one.pkg.libsl.api.ui.seeui.annotations.DisplayMode;
import one.pkg.libsl.api.ui.seeui.annotations.Entry;
import one.pkg.libsl.api.ui.seeui.annotations.Range;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Cache for configuration parsing to avoid repeated reflection overhead.
 */
class ConfigParserCache {
    private static final ClassValue<List<ParsedField>> CACHE = new ClassValue<>() {
        @Override
        protected List<ParsedField> computeValue(Class<?> cls) {
            List<ParsedField> parsedFields = new ArrayList<>();
            for (Field field : cls.getDeclaredFields()) {
                ConfigTarget target = field.getAnnotation(ConfigTarget.class);
                if (target == null) continue;
                int modifiers = field.getModifiers();
                if (!Modifier.isStatic(modifiers) || Modifier.isFinal(modifiers)) continue;

                field.setAccessible(true);
                String[] groups = target.group();
                String group = groups.length > 0 ? groups[0] : "general";
                String key = target.value().isEmpty() ? field.getName() : target.value();
                String comment = target.comment();

                Entry entryAnn = field.getAnnotation(Entry.class);
                if (entryAnn != null) group = entryAnn.category();

                Range range = field.getAnnotation(Range.class);
                double min = range != null ? range.min() : Double.NEGATIVE_INFINITY;
                double max = range != null ? range.max() : Double.POSITIVE_INFINITY;

                DisplayMode displayMode = field.getAnnotation(DisplayMode.class);
                EntryMode mode = displayMode != null ? displayMode.value() : EntryMode.TEXT;

                parsedFields.add(new ParsedField(field, group, key, comment, min, max, mode, displayMode));
            }
            return List.copyOf(parsedFields);
        }
    };

    /**
     * Parses and caches the configuration fields for a given configuration class.
     *
     * @param configClass The configuration class.
     * @return A list of parsed fields containing reflection and annotation data.
     */
    public static List<ParsedField> getParsedFields(Class<?> configClass) {
        return CACHE.get(Objects.requireNonNull(configClass, "configClass must not be null"));
    }

    public record ParsedField(Field field, String group, String key, String comment, double min, double max,
                              EntryMode mode, DisplayMode displayMode) {
    }
}
