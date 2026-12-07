package com.isacc.phone.client;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.Reader;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import org.jetbrains.annotations.Nullable;

public final class PhoneLang {
    private static final String FALLBACK = "en_us";
    private static final Map<String, Map<String, String>> TABLES = new ConcurrentHashMap<>();
    private static final Set<String> PREFIXES = ConcurrentHashMap.newKeySet();

    public static void prefix(String namespace) {
        if (PREFIXES.add(namespace + ".")) {
            TABLES.clear();
        }
    }

    public static void reload() {
        TABLES.clear();
    }

    @Nullable
    public static String code() {
        String code = (String)ClientConfig.LANGUAGE.get();
        return "auto".equals(code) ? null : code;
    }

    public static String name(String code) {
        return switch (code) {
            case "en_us" -> "English";
            case "th_th" -> "ไทย";
            default -> code;
        };
    }

    public static Locale locale() {
        String code = code();
        String[] parts = (code != null ? code : Minecraft.getInstance().options.languageCode).split("_");
        return parts.length == 2 ? new Locale(parts[0], parts[1].toUpperCase(Locale.ROOT)) : Locale.ROOT;
    }

    public static boolean has(@Nullable String code, String key) {
        return code == null ? I18n.exists(key) : table(code).containsKey(key) || table("en_us").containsKey(key);
    }

    public static MutableComponent tr(String key, Object... args) {
        return tr(code(), key, args);
    }

    public static MutableComponent tr(@Nullable String code, String key, Object... args) {
        if (code == null) {
            return Component.translatable(key, args);
        } else {
            String template = table(code).get(key);
            if (template == null) {
                template = table("en_us").get(key);
            }

            return template == null ? Component.translatable(key, args) : format(template, args);
        }
    }

    private static Map<String, String> table(String code) {
        return TABLES.computeIfAbsent(code, PhoneLang::load);
    }

    private static Map<String, String> load(String code) {
        Map<String, String> out = new HashMap<>();
        ResourceManager resources = Minecraft.getInstance().getResourceManager();

        for (String namespace : resources.getNamespaces()) {
            for (Resource resource : resources.getResourceStack(Identifier.fromNamespaceAndPath(namespace, "lang/" + code + ".json"))) {
                try (Reader reader = resource.openAsReader()) {
                    JsonObject json = JsonParser.parseReader(reader).getAsJsonObject();

                    for (Entry<String, JsonElement> entry : json.entrySet()) {
                        if (ours(entry.getKey())) {
                            out.put(entry.getKey(), entry.getValue().getAsString());
                        }
                    }
                } catch (Exception var13) {
                }
            }
        }

        return out;
    }

    private static boolean ours(String key) {
        for (String prefix : PREFIXES) {
            if (key.startsWith(prefix)) {
                return true;
            }
        }

        return false;
    }

    private static MutableComponent format(String template, Object[] args) {
        MutableComponent out = Component.empty();
        StringBuilder text = new StringBuilder();
        int next = 0;
        int i = 0;

        while (i < template.length()) {
            char c = template.charAt(i);
            if (c == '%' && i + 1 < template.length()) {
                if (template.charAt(i + 1) == '%') {
                    text.append('%');
                    i += 2;
                    continue;
                }

                int j = i + 1;

                while (j < template.length() && Character.isDigit(template.charAt(j))) {
                    j++;
                }

                int index = -1;
                if (j > i + 1 && j < template.length() && template.charAt(j) == '$') {
                    index = Integer.parseInt(template.substring(i + 1, j)) - 1;
                    j++;
                }

                if (j < template.length() && (template.charAt(j) == 's' || template.charAt(j) == 'd')) {
                    if (index < 0) {
                        index = next++;
                    }

                    if (!text.isEmpty()) {
                        out.append(text.toString());
                        text.setLength(0);
                    }

                    out.append(arg(args, index));
                    i = j + 1;
                    continue;
                }
            }

            text.append(c);
            i++;
        }

        if (!text.isEmpty()) {
            out.append(text.toString());
        }

        return out;
    }

    private static Component arg(Object[] args, int index) {
        if (index >= 0 && index < args.length) {
            return (Component)(args[index] instanceof Component component ? component : Component.literal(String.valueOf(args[index])));
        } else {
            return Component.empty();
        }
    }

    private PhoneLang() {
    }

    static {
        PREFIXES.add("isaacphone.");
    }
}
