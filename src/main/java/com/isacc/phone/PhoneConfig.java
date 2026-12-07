package com.isacc.phone;

import com.isacc.phone.server.Services;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import com.isacc.phone.SimpleConfig;
import com.isacc.phone.SimpleConfig.BooleanValue;
import com.isacc.phone.SimpleConfig.Builder;
import com.isacc.phone.SimpleConfig.ConfigValue;
import com.isacc.phone.SimpleConfig.IntValue;

public final class PhoneConfig {
    private static final Map<IntValue, int[]> RANGES = new HashMap<>();
    public static final SimpleConfig SPEC;
    public static final BooleanValue NEED_PHONE;
    public static final BooleanValue DIRECTORY;
    public static final IntValue RING_SECONDS;
    public static final IntValue CHAT_LIMIT;
    public static final BooleanValue LOG_MESSAGES;
    public static final ConfigValue<List<? extends String>> SERVICES;
    public static final IntValue MAX_CALL;
    public static final IntValue ROOM_RANGE;
    public static final IntValue VOICEMAIL_SECONDS;
    public static final IntValue VOICEMAILS;
    public static final IntValue GROUP_SIZE;
    public static final IntValue NOTE_SECONDS;
    public static final BooleanValue PLACES;
    public static final IntValue BURST;
    public static final IntValue PER_MINUTE;
    public static final BooleanValue BLOCK_LINKS;
    public static final ConfigValue<List<? extends String>> BANNED_WORDS;
    public static final BooleanValue BIRD;
    public static final BooleanValue IMAGES;
    public static final IntValue IMAGE_KB;
    public static final IntValue POSTS;
    public static final IntValue UPLOADS;
    public static final BooleanValue VIDEO;
    public static final IntValue VIDEO_FPS;
    public static final IntValue VIDEO_KB;
    public static final BooleanValue GAMES;
    public static final ConfigValue<List<? extends String>> ADMINS;

    private static IntValue range(Builder b, String key, int value, int min, int max) {
        IntValue made = b.defineInRange(key, value, min, max);
        RANGES.put(made, new int[]{min, max});
        return made;
    }

    public static int[] range(IntValue value) {
        return RANGES.getOrDefault(value, new int[]{0, Integer.MAX_VALUE});
    }

    private PhoneConfig() {
    }

    static {
        Builder b = new Builder("isaacphone-server.json");
        NEED_PHONE = b.comment("Players need a phone somewhere in their inventory to call, text and get notified").define("requirePhoneItem", true);
        DIRECTORY = b.comment(
                new String[]{
                    "List online players and their numbers in everyone's contacts, so nobody has to trade numbers first.",
                    "Off means a number shows up as just a number until you save it, like a real phone"
                }
            )
            .define("onlinePlayerList", false);
        RING_SECONDS = range(b.comment("How long a call rings before it counts as missed"), "ringSeconds", 30, 5, 120);
        CHAT_LIMIT = range(b.comment("How many messages each conversation keeps"), "messagesPerChat", 200, 20, 2000);
        LOG_MESSAGES = b.comment("Print every text message to the server log").define("logMessages", false);
        SERVICES = b.comment(
                new String[]{
                    "Service numbers written as number|duty|name, like 911|police|Police.",
                    "Calling one rings every online player whose scoreboard tag or team is the duty name.",
                    "The first one to pick up takes the call"
                }
            )
            .defineListAllowEmpty(
                List.of("services"), () -> List.of("911|police|Police", "112|medic|Medic"), o -> o instanceof String s && Services.parse(s) != null
            );
        MAX_CALL = range(b.comment("Most people that can be on one group call"), "maxCallSize", 8, 2, 16);
        ROOM_RANGE = range(b.comment("With the room mic on, voices within this many blocks of the phone go down the line too"), "roomMicRange", 6, 2, 32);
        VOICEMAIL_SECONDS = range(b.comment("Longest voicemail someone can leave, in seconds"), "voicemailSeconds", 30, 5, 120);
        VOICEMAILS = range(b.comment("How many voicemails each player keeps. 0 turns voicemail off"), "voicemailsPerPlayer", 10, 0, 50);
        GROUP_SIZE = range(b.comment("Most people in one group chat, counting whoever made it"), "maxGroupSize", 10, 3, 32);
        NOTE_SECONDS = range(b.comment("Longest voice message in a chat, in seconds. 0 turns voice messages off"), "voiceMessageSeconds", 30, 0, 120);
        PLACES = b.comment("Let players send their location in a chat").define("shareLocation", true);
        BURST = range(b.comment("How many messages someone can fire off back to back before the spam guard kicks in"), "messageBurst", 5, 1, 50);
        PER_MINUTE = range(b.comment("How fast that allowance refills, in messages per minute"), "messagesPerMinute", 80, 5, 600);
        BLOCK_LINKS = b.comment("Replace web links in texts with ***").define("blockLinks", false);
        BANNED_WORDS = b.comment("Words that get starred out of texts and group names")
            .defineListAllowEmpty(List.of("bannedWords"), List::of, o -> o instanceof String s && !s.isBlank());
        BIRD = b.comment("Turn on Pink Bird, the public posting app everyone on the server shares").define("pinkBird", true);
        IMAGES = b.comment("Let players upload profile photos and attach photos to Pink Bird posts").define("allowImages", true);
        IMAGE_KB = range(b.comment("Largest photo the server accepts after the phone shrinks it, in kilobytes"), "maxImageKB", 96, 16, 512);
        POSTS = range(b.comment("How many Pink Bird posts the server keeps. Older ones and their replies and photos get deleted"), "postsKept", 300, 20, 5000);
        UPLOADS = range(b.comment("How many photos one player can upload per hour"), "uploadsPerHour", 20, 1, 200);
        VIDEO = b.comment("Let players turn their camera on during calls").define("allowVideo", true);
        VIDEO_FPS = range(b.comment("Most frames per second one player's back camera sends during a video call"), "videoFps", 6, 1, 15);
        VIDEO_KB = range(b.comment("Largest single video frame the server passes on, in kilobytes"), "videoFrameKB", 12, 2, 60);
        GAMES = b.comment("Let players challenge each other to games on their phones").define("allowGames", true);
        ADMINS = b.comment("Players who can open the Admin app, by name or UUID. Admins can add more from inside the app")
            .defineListAllowEmpty(List.of("admins"), List::of, o -> o instanceof String s && !s.isBlank());
        SPEC = b.build();
    }
}
