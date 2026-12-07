package com.isacc.phone.paper;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;

public final class PaperConfig {
    private final IsaacPhonePlugin plugin;

    public PaperConfig(IsaacPhonePlugin plugin) {
        this.plugin = plugin;
        this.plugin.saveDefaultConfig();
    }

    private FileConfiguration cfg() {
        return this.plugin.getConfig();
    }

    public void reload() {
        this.plugin.reloadConfig();
    }

    public void save() {
        this.plugin.saveConfig();
    }

    public boolean requirePhoneItem() {
        return cfg().getBoolean("requirePhoneItem", true);
    }

    public boolean onlinePlayerList() {
        return cfg().getBoolean("onlinePlayerList", false);
    }

    public int ringSeconds() {
        return clamp(cfg().getInt("ringSeconds", 30), 5, 120);
    }

    public int messagesPerChat() {
        return clamp(cfg().getInt("messagesPerChat", 200), 20, 2000);
    }

    public boolean logMessages() {
        return cfg().getBoolean("logMessages", false);
    }

    public List<String> services() {
        return new ArrayList<>(cfg().getStringList("services"));
    }

    public int maxCallSize() {
        return clamp(cfg().getInt("maxCallSize", 8), 2, 16);
    }

    public int roomMicRange() {
        return clamp(cfg().getInt("roomMicRange", 6), 2, 32);
    }

    public int voicemailSeconds() {
        return clamp(cfg().getInt("voicemailSeconds", 30), 5, 120);
    }

    public int voicemailsPerPlayer() {
        return clamp(cfg().getInt("voicemailsPerPlayer", 10), 0, 50);
    }

    public int maxGroupSize() {
        return clamp(cfg().getInt("maxGroupSize", 10), 3, 32);
    }

    public int voiceMessageSeconds() {
        return clamp(cfg().getInt("voiceMessageSeconds", 30), 0, 120);
    }

    public boolean shareLocation() {
        return cfg().getBoolean("shareLocation", true);
    }

    public int messageBurst() {
        return clamp(cfg().getInt("messageBurst", 5), 1, 50);
    }

    public int messagesPerMinute() {
        return clamp(cfg().getInt("messagesPerMinute", 80), 5, 600);
    }

    public boolean blockLinks() {
        return cfg().getBoolean("blockLinks", false);
    }

    public List<String> bannedWords() {
        return new ArrayList<>(cfg().getStringList("bannedWords"));
    }

    public boolean pinkBird() {
        return cfg().getBoolean("pinkBird", true);
    }

    public boolean allowImages() {
        return cfg().getBoolean("allowImages", true);
    }

    public int maxImageKB() {
        return clamp(cfg().getInt("maxImageKB", 96), 16, 512);
    }

    public int postsKept() {
        return clamp(cfg().getInt("postsKept", 300), 20, 5000);
    }

    public int uploadsPerHour() {
        return clamp(cfg().getInt("uploadsPerHour", 20), 1, 200);
    }

    public boolean allowVideo() {
        return cfg().getBoolean("allowVideo", true);
    }

    public int videoFps() {
        return clamp(cfg().getInt("videoFps", 6), 1, 15);
    }

    public int videoFrameKB() {
        return clamp(cfg().getInt("videoFrameKB", 12), 2, 60);
    }

    public boolean allowGames() {
        return cfg().getBoolean("allowGames", true);
    }

    public List<String> admins() {
        return new ArrayList<>(cfg().getStringList("admins"));
    }

    public boolean isAdmin(Player player) {
        return isAdmin(player.getName(), player.getUniqueId());
    }

    public boolean isAdmin(String name, UUID id) {
        for (String entry : admins()) {
            String s = entry.trim();
            if (s.equalsIgnoreCase(name) || s.equalsIgnoreCase(id.toString())) {
                return true;
            }
        }
        return false;
    }

    public void setBool(String key, boolean val) {
        cfg().set(key, val);
        save();
    }

    public void setInt(String key, int val) {
        cfg().set(key, val);
        save();
    }

    public void setList(String key, List<String> list) {
        cfg().set(key, list);
        save();
    }

    public record ServiceDef(String number, String duty, String name) {
    }

    public List<ServiceDef> parsedServices() {
        List<ServiceDef> out = new ArrayList<>();
        for (String raw : services()) {
            String[] parts = raw.split("\\|", 3);
            if (parts.length == 3) {
                String num = parts[0].replaceAll("\\D", "");
                String duty = parts[1].trim();
                String name = parts[2].trim();
                if (!num.isEmpty() && !duty.isEmpty() && !name.isEmpty()) {
                    out.add(new ServiceDef(num, duty, name));
                }
            }
        }
        return out;
    }

    private static int clamp(int v, int min, int max) {
        return Math.max(min, Math.min(max, v));
    }
}
