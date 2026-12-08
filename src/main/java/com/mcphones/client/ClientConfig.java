package com.mcphones.client;

import java.util.List;
import com.mcphones.SimpleConfig;
import com.mcphones.SimpleConfig.BooleanValue;
import com.mcphones.SimpleConfig.Builder;
import com.mcphones.SimpleConfig.ConfigValue;
import com.mcphones.SimpleConfig.IntValue;

public final class ClientConfig {
    public static final String AUTO = "auto";
    public static final List<String> LANGUAGES = List.of("en_us", "th_th", "auto");
    public static final SimpleConfig SPEC;
    public static final BooleanValue SILENT;
    public static final BooleanValue POPUPS;
    public static final IntValue RINGTONE;
    public static final BooleanValue REALISTIC;
    public static final BooleanValue MALI;
    public static final ConfigValue<String> LANGUAGE;
    public static final BooleanValue DND;
    public static final BooleanValue FOCUS;
    public static final IntValue DND_FROM;
    public static final IntValue DND_TO;
    public static final BooleanValue DND_FAVORITES;
    public static final ConfigValue<String> WALLPAPER;
    public static final ConfigValue<String> ANNOUNCE_FROM;
    public static final ConfigValue<List<? extends String>> ALARMS;
    public static final IntValue BEST_MERGE;
    public static final BooleanValue CELSIUS;

    private ClientConfig() {
    }

    static {
        Builder b = new Builder("mcphones-client.json");
        SILENT = b.comment("No ringtone or message sounds").define("silent", false);
        POPUPS = b.comment("Show a pop-up when a text arrives").define("messagePopups", true);
        RINGTONE = b.comment("Which ringtone plays for incoming calls (0-2)").defineInRange("ringtone", 0, 0, 2);
        REALISTIC = b.comment("Voices on a call sound like a phone and come from where you hold it").define("realisticCalls", true);
        MALI = b.comment("Write the phone's text in its own typeface instead of the game's font").define("maliFont", true);
        LANGUAGE = b.comment("Language inside the phone: en_us, th_th, or auto to follow the game")
            .define("language", "en_us", o -> o instanceof String s && LANGUAGES.contains(s));
        DND = b.comment("Keep the phone quiet between quietFrom and quietUntil every day").define("doNotDisturb", false);
        FOCUS = b.comment("Focus switched on from the Control Center: quiet until you turn it off").define("focus", false);
        DND_FROM = b.comment("When do not disturb starts, in minutes after midnight on your computer's clock").defineInRange("quietFrom", 1320, 0, 1439);
        DND_TO = b.comment("When it ends, in minutes after midnight").defineInRange("quietUntil", 420, 0, 1439);
        DND_FAVORITES = b.comment("Calls from favorites still ring during do not disturb").define("favoritesRing", true);
        WALLPAPER = b.comment("Home screen wallpaper: cave, bloom, glass, violet, aurora, dusk, ocean, meadow, nether, end or graphite")
            .define("wallpaper", "cave", o -> o instanceof String);
        ANNOUNCE_FROM = b.comment("The name your last announcement went out under, if you're a server admin")
            .define("announceFrom", "", o -> o instanceof String);
        ALARMS = b.comment("Alarms on the game's clock, written HHMM, with a - in front of the ones that are switched off")
            .defineListAllowEmpty(List.of("alarms"), List::of, o -> o instanceof String s && s.matches("-?\\d{4}"));
        BEST_MERGE = b.comment("Your best score in Ore Merge").defineInRange("bestMerge", 0, 0, Integer.MAX_VALUE);
        CELSIUS = b.comment("Show temperatures in Celsius instead of Fahrenheit").define("celsius", true);
        SPEC = b.build();
    }
}
