package me.desht.modularrouters.porting.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.apache.commons.lang3.tuple.Pair;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/** Lightweight functional equivalent of the NeoForge config spec used by Modular Routers. */
public class ModConfigSpec {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private final Map<String, ConfigValue<?>> values;

    private ModConfigSpec(Map<String, ConfigValue<?>> values) {
        this.values = values;
    }

    public void load(Path path) {
        if (Files.notExists(path)) {
            save(path);
            return;
        }
        try (Reader reader = Files.newBufferedReader(path)) {
            JsonObject root = JsonParser.parseReader(reader).getAsJsonObject();
            for (Map.Entry<String, ConfigValue<?>> entry : values.entrySet()) {
                JsonElement element = atPath(root, entry.getKey());
                if (element != null) entry.getValue().read(element);
            }
        } catch (Exception e) {
            values.values().forEach(ConfigValue::resetToDefault);
            System.err.println("Failed to load Modular Routers config " + path + "; falling back to defaults: " + e);
        }
    }

    public void save(Path path) {
        try {
            Files.createDirectories(path.getParent());
            JsonObject root = new JsonObject();
            for (Map.Entry<String, ConfigValue<?>> entry : values.entrySet()) {
                putPath(root, entry.getKey(), entry.getValue().write());
            }
            try (Writer writer = Files.newBufferedWriter(path)) {
                GSON.toJson(root, writer);
            }
        } catch (IOException e) {
            throw new RuntimeException("Failed to save Modular Routers config " + path, e);
        }
    }

    private static JsonElement atPath(JsonObject root, String path) {
        JsonElement current = root;
        for (String part : path.split("\\.")) {
            if (!(current instanceof JsonObject obj) || !obj.has(part)) return null;
            current = obj.get(part);
        }
        return current;
    }

    private static void putPath(JsonObject root, String path, JsonElement value) {
        String[] parts = path.split("\\.");
        JsonObject current = root;
        for (int i = 0; i < parts.length - 1; i++) {
            if (!current.has(parts[i]) || !current.get(parts[i]).isJsonObject()) current.add(parts[i], new JsonObject());
            current = current.getAsJsonObject(parts[i]);
        }
        current.add(parts[parts.length - 1], value);
    }

    public static class Builder {
        private final List<String> sections = new ArrayList<>();
        private final Map<String, ConfigValue<?>> values = new LinkedHashMap<>();

        public Builder push(String section) {
            sections.add(section);
            return this;
        }

        public Builder pop() {
            if (!sections.isEmpty()) sections.remove(sections.size() - 1);
            return this;
        }

        public Builder comment(String comment) {
            return this;
        }

        public Builder translation(String translation) {
            return this;
        }

        public BooleanValue define(String key, boolean defaultValue) {
            BooleanValue value = new BooleanValue(defaultValue);
            values.put(path(key), value);
            return value;
        }

        public IntValue defineInRange(String key, int defaultValue, int min, int max) {
            IntValue value = new IntValue(defaultValue, min, max);
            values.put(path(key), value);
            return value;
        }

        public DoubleValue defineInRange(String key, double defaultValue, double min, double max) {
            DoubleValue value = new DoubleValue(defaultValue, min, max);
            values.put(path(key), value);
            return value;
        }

        public ConfigValue<List<String>> define(String key, List<String> defaultValue) {
            ConfigValue<List<String>> value = new StringListValue(defaultValue);
            values.put(path(key), value);
            return value;
        }

        public <T> ConfigValue<T> define(String key, T defaultValue) {
            ConfigValue<T> value = new GenericValue<>(defaultValue);
            values.put(path(key), value);
            return value;
        }

        private String path(String key) {
            return sections.isEmpty() ? key : String.join(".", sections) + "." + key;
        }

        public <T> Pair<T, ModConfigSpec> configure(Function<Builder, T> factory) {
            T config = factory.apply(this);
            return Pair.of(config, new ModConfigSpec(values));
        }

        public ModConfigSpec build() {
            return new ModConfigSpec(values);
        }
    }

    public abstract static class ConfigValue<T> {
        protected T value;
        private final T defaultValue;

        ConfigValue(T defaultValue) {
            this.defaultValue = defaultValue;
            this.value = defaultValue;
        }

        public T get() {
            return value;
        }

        public void set(T value) {
            this.value = sanitize(value);
        }

        protected T sanitize(T value) {
            return value;
        }

        T defaultValue() {
            return defaultValue;
        }

        void resetToDefault() {
            value = defaultValue;
        }

        abstract JsonElement write();

        abstract void read(JsonElement element);
    }

    public static class BooleanValue extends ConfigValue<Boolean> {
        BooleanValue(boolean defaultValue) {
            super(defaultValue);
        }

        @Override
        JsonElement write() {
            return new com.google.gson.JsonPrimitive(value);
        }

        @Override
        void read(JsonElement element) {
            if (element.isJsonPrimitive() && element.getAsJsonPrimitive().isBoolean()) value = element.getAsBoolean();
        }
    }

    public static class IntValue extends ConfigValue<Integer> {
        private final int min;
        private final int max;

        IntValue(int defaultValue, int min, int max) {
            super(defaultValue);
            this.min = min;
            this.max = max;
        }

        @Override
        protected Integer sanitize(Integer value) {
            return Math.max(min, Math.min(max, value));
        }

        @Override
        JsonElement write() {
            return new com.google.gson.JsonPrimitive(value);
        }

        @Override
        void read(JsonElement element) {
            if (element.isJsonPrimitive() && element.getAsJsonPrimitive().isNumber()) set(element.getAsInt());
        }
    }

    public static class DoubleValue extends ConfigValue<Double> {
        private final double min;
        private final double max;

        DoubleValue(double defaultValue, double min, double max) {
            super(defaultValue);
            this.min = min;
            this.max = max;
        }

        @Override
        protected Double sanitize(Double value) {
            return Math.max(min, Math.min(max, value));
        }

        @Override
        JsonElement write() {
            return new com.google.gson.JsonPrimitive(value);
        }

        @Override
        void read(JsonElement element) {
            if (element.isJsonPrimitive() && element.getAsJsonPrimitive().isNumber()) set(element.getAsDouble());
        }
    }

    private static class StringListValue extends ConfigValue<List<String>> {
        StringListValue(List<String> defaultValue) {
            super(new ArrayList<>(defaultValue));
        }

        @Override
        JsonElement write() {
            JsonArray array = new JsonArray();
            value.forEach(array::add);
            return array;
        }

        @Override
        void read(JsonElement element) {
            if (element.isJsonArray()) {
                List<String> result = new ArrayList<>();
                element.getAsJsonArray().forEach(e -> result.add(e.getAsString()));
                value = result;
            }
        }
    }

    private static class GenericValue<T> extends ConfigValue<T> {
        GenericValue(T defaultValue) {
            super(defaultValue);
        }

        @Override
        JsonElement write() {
            return new com.google.gson.JsonPrimitive(String.valueOf(value));
        }

        @Override
        void read(JsonElement element) {
            // Generic values are not currently used for non-string types in this mod.
        }
    }
}
