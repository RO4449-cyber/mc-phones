package com.isacc.phone.client;

import com.isacc.phone.client.skin.Skins;
import com.isacc.phone.client.ui.Glyphs;
import com.isacc.phone.client.ui.PhoneScreen;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.util.Util;
import net.minecraft.client.Minecraft;

public final class Alarms {
    public static final int COLOR = -12894638;
    private static final int RINGS = 5;
    private static final int PERIOD = 50;
    private static int lastMinute = -1;
    private static int ringsLeft;
    private static int ringClock;
    private static long timerEnd;
    private static long timerLeft;
    private static long timerSet = 300000L;
    private static long watchStart;
    private static long watchBanked;
    public static final List<Long> LAPS = new ArrayList<>();

    public static List<Alarms.Alarm> list() {
        List<Alarms.Alarm> out = new ArrayList<>();

        for (String s : ClientConfig.ALARMS.get()) {
            boolean on = !s.startsWith("-");
            String digits = on ? s : s.substring(1);

            try {
                int hh = Integer.parseInt(digits.substring(0, 2));
                int mm = Integer.parseInt(digits.substring(2, 4));
                if (hh < 24 && mm < 60) {
                    out.add(new Alarms.Alarm(hh * 60 + mm, on));
                }
            } catch (RuntimeException var7) {
            }
        }

        out.sort(Comparator.comparingInt(Alarms.Alarm::minutes));
        return out;
    }

    public static void save(List<Alarms.Alarm> alarms) {
        List<String> out = new ArrayList<>();

        for (Alarms.Alarm a : alarms) {
            out.add((a.on() ? "" : "-") + String.format("%02d%02d", a.minutes() / 60, a.minutes() % 60));
        }

        ClientConfig.ALARMS.set(out);
        ClientConfig.SPEC.save();
    }

    public static void put(int index, Alarms.Alarm alarm) {
        List<Alarms.Alarm> all = list();
        if (index >= 0 && index < all.size()) {
            all.set(index, alarm);
        } else {
            all.add(alarm);
        }

        save(all);
    }

    public static void remove(int index) {
        List<Alarms.Alarm> all = list();
        if (index >= 0 && index < all.size()) {
            all.remove(index);
        }

        save(all);
    }

    public static int gameMinute(long dayTime) {
        long t = Math.floorMod(dayTime + 6000L, 24000L);
        return (int)(t * 1440L / 24000L);
    }

    public static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            lastMinute = -1;
            ringsLeft = 0;
        } else {
            int minute = gameMinute(mc.level.getDayTime());
            if (lastMinute >= 0 && minute != lastMinute) {
                int ahead = Math.floorMod(minute - lastMinute, 1440);
                if (ahead > 0 && ahead < 720) {
                    for (Alarms.Alarm a : list()) {
                        if (a.on()) {
                            int after = Math.floorMod(a.minutes() - lastMinute, 1440);
                            if (after > 0 && after <= ahead) {
                                ring(Skins.current().tr("isaacphone.clock.alarm").getString(), a.label());
                                break;
                            }
                        }
                    }
                }
            }

            lastMinute = minute;
            if (timerEnd > 0L && Util.getMillis() >= timerEnd) {
                timerEnd = 0L;
                timerLeft = 0L;
                ring(Skins.current().tr("isaacphone.clock.timer").getString(), Skins.current().tr("isaacphone.clock.timer_done").getString());
            }

            if (ringsLeft > 0) {
                if (mc.screen instanceof PhoneScreen) {
                    ringsLeft = 0;
                    return;
                }

                if (--ringClock <= 0) {
                    Tones.ringtone((Integer)ClientConfig.RINGTONE.get());
                    ringClock = 50;
                    ringsLeft--;
                }
            }
        }
    }

    static void ring(String title, String text) {
        PhoneToast.app(Glyphs.ALARM, -12894638, title, text);
        ringsLeft = 5;
        ringClock = 0;
    }

    public static boolean ringing() {
        return ringsLeft > 0;
    }

    public static void quiet() {
        ringsLeft = 0;
    }

    public static boolean timerRunning() {
        return timerEnd > 0L;
    }

    public static long timerRemaining() {
        if (timerEnd > 0L) {
            return Math.max(0L, timerEnd - Util.getMillis());
        } else {
            return timerLeft > 0L ? timerLeft : timerSet;
        }
    }

    public static long timerSet() {
        return timerSet;
    }

    public static void setTimer(long millis) {
        if (timerEnd <= 0L) {
            timerSet = Math.max(10000L, Math.min(18000000L, millis));
            timerLeft = 0L;
        }
    }

    public static void startTimer() {
        if (timerEnd > 0L) {
            timerLeft = Math.max(0L, timerEnd - Util.getMillis());
            timerEnd = 0L;
        } else {
            timerEnd = Util.getMillis() + (timerLeft > 0L ? timerLeft : timerSet);
        }
    }

    public static void resetTimer() {
        timerEnd = 0L;
        timerLeft = 0L;
    }

    public static boolean timerPaused() {
        return timerEnd == 0L && timerLeft > 0L;
    }

    public static boolean watchRunning() {
        return watchStart > 0L;
    }

    public static long watchElapsed() {
        return watchBanked + (watchStart > 0L ? Util.getMillis() - watchStart : 0L);
    }

    public static void toggleWatch() {
        if (watchStart > 0L) {
            watchBanked = watchBanked + (Util.getMillis() - watchStart);
            watchStart = 0L;
        } else {
            watchStart = Util.getMillis();
        }
    }

    public static void lapOrReset() {
        if (watchStart > 0L) {
            LAPS.add(0, watchElapsed());
            if (LAPS.size() > 20) {
                LAPS.remove(LAPS.size() - 1);
            }
        } else {
            watchBanked = 0L;
            LAPS.clear();
        }
    }

    private Alarms() {
    }

    public record Alarm(int minutes, boolean on) {
        public String label() {
            return String.format("%02d:%02d", this.minutes / 60, this.minutes % 60);
        }
    }
}
