package com.seaz.wdmlib.config;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.function.UnaryOperator;
import org.apache.commons.lang3.tuple.Pair;

/**
 * Same calls as the Forge class of this name, so the mods keep their config code and the server keeps its files. Until
 * the file is read every value answers with its default.
 */
public final class ForgeConfigSpec {

    private final List<ConfigValue<?>> values;
    private final Map<String, List<String>> tableComments;
    private volatile Runnable saver = () -> {
    };

    private ForgeConfigSpec(List<ConfigValue<?>> values, Map<String, List<String>> tableComments) {
        this.values = values;
        this.tableComments = tableComments;
    }

    void onSave(Runnable newSaver) {
        saver = newSaver;
    }

    /** Writes the whole file. */
    public void save() {
        saver.run();
    }

    /** Takes over what the file holds; anything missing or out of range becomes the default. True if all was fine. */
    boolean read(String text) {
        Map<String, Object> found = Toml.parse(text);
        boolean complete = true;

        for (ConfigValue<?> value : values) {
            complete &= value.accept(found.get(value.name()));
        }

        return complete;
    }

    void reset() {
        for (ConfigValue<?> value : values) {
            value.accept(null);
        }
    }

    String write() {
        StringBuilder text = new StringBuilder();
        writeTable(text, "", "");
        return text.toString();
    }

    /** One table: its own values first, then the tables inside it. */
    private void writeTable(StringBuilder text, String prefix, String indent) {
        Map<String, Boolean> inner = new LinkedHashMap<>();

        for (ConfigValue<?> value : values) {
            if (!value.name().startsWith(prefix)) {
                continue;
            }

            String rest = value.name().substring(prefix.length());
            int dot = rest.indexOf('.');

            if (dot >= 0) {
                inner.put(rest.substring(0, dot), true);
                continue;
            }

            writeComments(text, indent, value.comments);
            text.append(indent).append(rest).append(" = ").append(Toml.write(value.stored())).append('\n');
        }

        for (String table : inner.keySet()) {
            String path = prefix + table;
            text.append('\n');
            writeComments(text, indent, tableComments.getOrDefault(path, List.of()));
            text.append(indent).append('[').append(path).append("]\n");
            writeTable(text, path + ".", indent + "\t");
        }
    }

    private static void writeComments(StringBuilder text, String indent, List<String> comments) {
        for (String comment : comments) {
            for (String line : comment.split("\n")) {
                text.append(indent).append('#').append(line).append('\n');
            }
        }
    }

    /** One setting. */
    public static class ConfigValue<T> implements Supplier<T> {

        private final List<String> path;
        private final List<String> comments;
        private final Supplier<T> defaultValue;
        private final Function<Object, T> reader;
        private ForgeConfigSpec spec;
        private volatile T value;

        ConfigValue(List<String> path, List<String> comments, Supplier<T> defaultValue, Function<Object, T> reader) {
            this.path = path;
            this.comments = comments;
            this.defaultValue = defaultValue;
            this.reader = reader;
        }

        String name() {
            return String.join(".", path);
        }

        public List<String> getPath() {
            return path;
        }

        @Override
        public T get() {
            T now = value;
            return now == null ? defaultValue.get() : now;
        }

        public T getDefault() {
            return defaultValue.get();
        }

        /** Whether the file may hold this for the setting; a list is fine as long as something of it can be used. */
        public boolean test(Object candidate) {
            return candidate != null && reader.apply(candidate) != null;
        }

        /** Also goes to the file at once, as Forge's files do; a value that is already so writes nothing. */
        public void set(T newValue) {
            boolean changed = !newValue.equals(get());
            value = newValue;

            if (changed) {
                save();
            }
        }

        /** Writes the whole file, like Forge. */
        public void save() {
            spec.saver.run();
        }

        public void clearCache() {
        }

        private boolean accept(Object found) {
            T read = found == null ? null : reader.apply(found);
            value = read;
            return read != null;
        }

        private Object stored() {
            T now = get();
            return now instanceof Enum<?> constant ? constant.name() : now;
        }
    }

    public static final class BooleanValue extends ConfigValue<Boolean> {

        BooleanValue(List<String> path, List<String> comments, Supplier<Boolean> defaultValue) {
            super(path, comments, defaultValue, found -> found instanceof Boolean flag ? flag : null);
        }
    }

    /** The smallest and the largest value a number may have. */
    public record Range<T>(T min, T max) {

        public T getMin() {
            return min;
        }

        public T getMax() {
            return max;
        }
    }

    public static final class IntValue extends ConfigValue<Integer> {

        private final Range<Integer> range;

        IntValue(List<String> path, List<String> comments, Supplier<Integer> defaultValue,
                 Function<Object, Integer> reader, Range<Integer> range) {
            super(path, comments, defaultValue, reader);
            this.range = range;
        }

        public Range<Integer> getRange() {
            return range;
        }
    }

    public static final class LongValue extends ConfigValue<Long> {

        LongValue(List<String> path, List<String> comments, Supplier<Long> defaultValue,
                  Function<Object, Long> reader) {
            super(path, comments, defaultValue, reader);
        }
    }

    public static final class DoubleValue extends ConfigValue<Double> {

        private final Range<Double> range;

        DoubleValue(List<String> path, List<String> comments, Supplier<Double> defaultValue,
                    Function<Object, Double> reader, Range<Double> range) {
            super(path, comments, defaultValue, reader);
            this.range = range;
        }

        public Range<Double> getRange() {
            return range;
        }
    }

    public static final class EnumValue<E extends Enum<E>> extends ConfigValue<E> {

        EnumValue(List<String> path, List<String> comments, Supplier<E> defaultValue, Function<Object, E> reader) {
            super(path, comments, defaultValue, reader);
        }
    }

    public static final class Builder {

        private final List<ConfigValue<?>> values = new ArrayList<>();
        private final Map<String, List<String>> tableComments = new LinkedHashMap<>();
        private final List<String> table = new ArrayList<>();
        private List<String> comments = new ArrayList<>();

        public Builder comment(String... lines) {
            for (String line : lines) {
                comments.add(line);
            }

            return this;
        }

        public Builder translation(String key) {
            return this;
        }

        public Builder worldRestart() {
            return this;
        }

        public Builder push(String path) {
            return push(split(path));
        }

        public Builder push(List<String> path) {
            table.addAll(path);
            tableComments.put(String.join(".", table), takeComments());
            return this;
        }

        public Builder pop() {
            return pop(1);
        }

        public Builder pop(int count) {
            for (int i = 0; i < count; i++) {
                table.removeLast();
            }

            return this;
        }

        public BooleanValue define(String path, boolean defaultValue) {
            return add(new BooleanValue(full(path), takeComments(), () -> defaultValue));
        }

        public <T> ConfigValue<T> define(String path, T defaultValue) {
            return define(path, defaultValue, found -> found != null && defaultValue.getClass().isInstance(found));
        }

        public <T> ConfigValue<T> define(String path, T defaultValue, Predicate<Object> valid) {
            return define(path, () -> defaultValue, valid);
        }

        @SuppressWarnings("unchecked")
        public <T> ConfigValue<T> define(String path, Supplier<T> defaultValue, Predicate<Object> valid) {
            return add(new ConfigValue<>(full(path), takeComments(), defaultValue,
                    found -> valid.test(found) ? (T) found : null));
        }

        public IntValue defineInRange(String path, int defaultValue, int min, int max) {
            comment("Range: " + min + " ~ " + max);
            return add(new IntValue(full(path), takeComments(), () -> defaultValue,
                    found -> found instanceof Number number && number.doubleValue() >= min
                            && number.doubleValue() <= max ? (Integer) number.intValue() : null,
                    new Range<>(min, max)));
        }

        public LongValue defineInRange(String path, long defaultValue, long min, long max) {
            comment("Range: " + min + " ~ " + max);
            return add(new LongValue(full(path), takeComments(), () -> defaultValue,
                    found -> found instanceof Number number && number.longValue() >= min && number.longValue() <= max
                            ? (Long) number.longValue() : null));
        }

        public DoubleValue defineInRange(String path, double defaultValue, double min, double max) {
            comment("Range: " + min + " ~ " + max);
            return add(new DoubleValue(full(path), takeComments(), () -> defaultValue,
                    found -> found instanceof Number number && number.doubleValue() >= min
                            && number.doubleValue() <= max ? (Double) number.doubleValue() : null,
                    new Range<>(min, max)));
        }

        public <T> ConfigValue<T> defineInList(String path, T defaultValue, Collection<? extends T> allowed) {
            comment("Allowed Values: " + String.join(", ", allowed.stream().map(String::valueOf).toList()));
            return define(path, defaultValue, allowed::contains);
        }

        public <E extends Enum<E>> EnumValue<E> defineEnum(String path, E defaultValue) {
            E[] constants = defaultValue.getDeclaringClass().getEnumConstants();
            comment("Allowed Values: " + String.join(", ", Arrays.stream(constants).map(Enum::name).toList()));
            return add(new EnumValue<>(full(path), takeComments(), () -> defaultValue,
                    found -> Arrays.stream(constants)
                            .filter(constant -> constant.name().equalsIgnoreCase(String.valueOf(found)))
                            .findFirst().orElse(null)));
        }

        public <T> ConfigValue<List<? extends T>> defineList(String path, List<? extends T> defaultValue,
                                                             Predicate<Object> validElement) {
            return defineList(split(path), () -> defaultValue, validElement, false);
        }

        public <T> ConfigValue<List<? extends T>> defineList(String path, Supplier<List<? extends T>> defaultValue,
                                                             Predicate<Object> validElement) {
            return defineList(split(path), defaultValue, validElement, false);
        }

        public <T> ConfigValue<List<? extends T>> defineListAllowEmpty(String path, List<? extends T> defaultValue,
                                                                       Predicate<Object> validElement) {
            return defineList(split(path), () -> defaultValue, validElement, true);
        }

        public <T> ConfigValue<List<? extends T>> defineListAllowEmpty(List<String> path,
                                                                       Supplier<List<? extends T>> defaultValue,
                                                                       Predicate<Object> validElement) {
            return defineList(path, defaultValue, validElement, true);
        }

        /** Bad elements are dropped, as Forge does; a list with nothing left is refused unless that is allowed. */
        @SuppressWarnings("unchecked")
        private <T> ConfigValue<List<? extends T>> defineList(List<String> path,
                                                              Supplier<List<? extends T>> defaultValue,
                                                              Predicate<Object> validElement, boolean allowEmpty) {
            UnaryOperator<List<?>> clean = list -> list.stream().filter(validElement).toList();
            return add(new ConfigValue<>(full(path), takeComments(), defaultValue, found -> {
                if (!(found instanceof List<?> list)) {
                    return null;
                }

                List<?> kept = clean.apply(list);
                return kept.isEmpty() && !allowEmpty ? null : (List<? extends T>) kept;
            }));
        }

        public <T> Pair<T, ForgeConfigSpec> configure(Function<Builder, T> consumer) {
            T result = consumer.apply(this);
            return Pair.of(result, build());
        }

        public ForgeConfigSpec build() {
            ForgeConfigSpec spec = new ForgeConfigSpec(List.copyOf(values), Map.copyOf(tableComments));
            values.forEach(value -> value.spec = spec);
            return spec;
        }

        private <V extends ConfigValue<?>> V add(V value) {
            values.add(value);
            return value;
        }

        private List<String> takeComments() {
            List<String> taken = List.copyOf(comments);
            comments = new ArrayList<>();
            return taken;
        }

        private List<String> full(String path) {
            return full(split(path));
        }

        private List<String> full(List<String> path) {
            List<String> whole = new ArrayList<>(table);
            whole.addAll(path);
            return List.copyOf(whole);
        }

        private static List<String> split(String path) {
            return List.of(path.split("\\."));
        }
    }
}
