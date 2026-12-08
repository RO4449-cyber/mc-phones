package com.mcphones;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import java.util.function.Supplier;
import net.fabricmc.loader.api.FabricLoader;

public final class SimpleConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private final Path file;
    private final Map<String, ConfigValue<?>> values = new LinkedHashMap<>();

    private SimpleConfig(Path file) {
        this.file = file;
    }

    public void load() {
        if (!Files.exists(this.file)) {
            this.save();
            return;
        }
        try {
            String raw = Files.readString(this.file, StandardCharsets.UTF_8);
            JsonElement parsed = JsonParser.parseString(raw);
            if (parsed.isJsonObject()) {
                JsonObject obj = parsed.getAsJsonObject();
                for (Map.Entry<String, ConfigValue<?>> e : this.values.entrySet()) {
                    if (obj.has(e.getKey())) {
                        e.getValue().readJson(obj.get(e.getKey()));
                    }
                }
            }
        } catch (Exception e) {
            MCPhones.LOG.warn("Failed to load config {}", this.file, e);
        }
    }

    public void save() {
        try {
            Files.createDirectories(this.file.getParent());
            JsonObject obj = new JsonObject();
            for (Map.Entry<String, ConfigValue<?>> e : this.values.entrySet()) {
                obj.add(e.getKey(), e.getValue().writeJson());
            }
            Files.writeString(this.file, GSON.toJson(obj), StandardCharsets.UTF_8);
        } catch (Exception e) {
            MCPhones.LOG.warn("Failed to save config {}", this.file, e);
        }
    }

    public static final class Builder {
        private final SimpleConfig config;

        public Builder(String fileName) {
            Path dir = FabricLoader.getInstance().getConfigDir();
            com.mcphones.Legacy.move(dir.resolve(fileName.replace(MCPhones.MODID, com.mcphones.Legacy.OLD_ID)), dir.resolve(fileName));
            this.config = new SimpleConfig(dir.resolve(fileName));
        }

        public Builder comment(String... lines) {
            return this;
        }

        public BooleanValue define(String key, boolean defaultValue) {
            BooleanValue v = new BooleanValue(this.config, key, defaultValue);
            this.config.values.put(key, v);
            return v;
        }

        public IntValue defineInRange(String key, int defaultValue, int min, int max) {
            IntValue v = new IntValue(this.config, key, defaultValue, min, max);
            this.config.values.put(key, v);
            return v;
        }

        public ConfigValue<String> define(String key, String defaultValue, Predicate<Object> validator) {
            ConfigValue<String> v = new StringValue(this.config, key, defaultValue, validator);
            this.config.values.put(key, v);
            return v;
        }

        public ConfigValue<List<? extends String>> defineListAllowEmpty(
            List<String> path, Supplier<List<? extends String>> defaultSupplier, Predicate<Object> elementValidator
        ) {
            String key = path.get(0);
            List<String> def = new ArrayList<>();
            for (String s : defaultSupplier.get()) {
                def.add(s);
            }
            StringListValue v = new StringListValue(this.config, key, def, elementValidator);
            this.config.values.put(key, v);
            return v;
        }

        public SimpleConfig build() {
            this.config.load();
            return this.config;
        }
    }

    public static abstract class ConfigValue<T> {
        protected final SimpleConfig parent;
        protected final String key;
        protected final T defaultValue;
        protected volatile T value;

        protected ConfigValue(SimpleConfig parent, String key, T defaultValue) {
            this.parent = parent;
            this.key = key;
            this.defaultValue = defaultValue;
            this.value = defaultValue;
        }

        public T get() {
            return this.value;
        }

        public T getDefault() {
            return this.defaultValue;
        }

        public void set(T value) {
            this.value = value;
        }

        public void save() {
            this.parent.save();
        }

        protected abstract void readJson(JsonElement el);

        protected abstract JsonElement writeJson();
    }

    public static final class BooleanValue extends ConfigValue<Boolean> {
        BooleanValue(SimpleConfig parent, String key, boolean def) {
            super(parent, key, def);
        }

        @Override
        protected void readJson(JsonElement el) {
            if (el.isJsonPrimitive() && el.getAsJsonPrimitive().isBoolean()) {
                this.value = el.getAsBoolean();
            }
        }

        @Override
        protected JsonElement writeJson() {
            return GSON.toJsonTree(this.value);
        }
    }

    public static final class IntValue extends ConfigValue<Integer> {
        private final int min;
        private final int max;

        IntValue(SimpleConfig parent, String key, int def, int min, int max) {
            super(parent, key, def);
            this.min = min;
            this.max = max;
        }

        @Override
        public void set(Integer value) {
            int clamped = Math.max(this.min, Math.min(this.max, value));
            super.set(clamped);
        }

        @Override
        protected void readJson(JsonElement el) {
            if (el.isJsonPrimitive() && el.getAsJsonPrimitive().isNumber()) {
                this.set(el.getAsInt());
            }
        }

        @Override
        protected JsonElement writeJson() {
            return GSON.toJsonTree(this.value);
        }
    }

    private static final class StringValue extends ConfigValue<String> {
        private final Predicate<Object> validator;

        StringValue(SimpleConfig parent, String key, String def, Predicate<Object> validator) {
            super(parent, key, def);
            this.validator = validator;
        }

        @Override
        protected void readJson(JsonElement el) {
            if (el.isJsonPrimitive() && el.getAsJsonPrimitive().isString()) {
                String s = el.getAsString();
                if (this.validator.test(s)) {
                    this.value = s;
                }
            }
        }

        @Override
        protected JsonElement writeJson() {
            return GSON.toJsonTree(this.value);
        }
    }

    private static final class StringListValue extends ConfigValue<List<? extends String>> {
        private final Predicate<Object> elementValidator;

        StringListValue(SimpleConfig parent, String key, List<String> def, Predicate<Object> elementValidator) {
            super(parent, key, List.copyOf(def));
            this.elementValidator = elementValidator;
        }

        @Override
        protected void readJson(JsonElement el) {
            if (el.isJsonArray()) {
                List<String> list = new ArrayList<>();
                for (JsonElement item : el.getAsJsonArray()) {
                    if (item.isJsonPrimitive() && item.getAsJsonPrimitive().isString()) {
                        String s = item.getAsString();
                        if (this.elementValidator.test(s)) {
                            list.add(s);
                        }
                    }
                }
                this.value = list;
            }
        }

        @Override
        protected JsonElement writeJson() {
            JsonArray arr = new JsonArray();
            for (String s : this.value) {
                arr.add(s);
            }
            return arr;
        }
    }
}
