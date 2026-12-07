package com.isacc.phone.server;

import com.isacc.phone.net.Net;
import com.isacc.phone.net.WeatherPacket;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.storage.ServerLevelData;

public final class Weather {
    public static final int CLEAR = 0;
    public static final int RAIN = 1;
    public static final int STORM = 2;

    public static int now(WeatherPacket w) {
        return !w.raining() ? 0 : (w.thundering() ? 2 : 1);
    }

    public static List<Weather.Change> changes(WeatherPacket w, long elapsed) {
        List<Weather.Change> out = new ArrayList<>();
        if (!w.sky() || !w.cycle()) {
            return out;
        } else if (w.clear() > 0) {
            long clear = w.clear() - elapsed;
            if (clear > 0L) {
                out.add(new Weather.Change(clear + 1L, 2));
            }

            return out;
        } else {
            long rain = w.rain() - elapsed;
            long thunder = w.thunder() - elapsed;
            if (rain > 0L && thunder > 0L) {
                boolean raining = w.raining();
                boolean thundering = w.thundering();
                int shown = now(w);
                if (thunder <= rain) {
                    thundering = !thundering;
                    if (thunder < rain) {
                        int next = state(raining, thundering);
                        if (next != shown) {
                            shown = next;
                            out.add(new Weather.Change(thunder, next));
                        }
                    }

                    boolean known = rain - thunder < (thundering ? 3600 : 12000);
                    int next = state(!raining, known && thundering);
                    if (next != shown) {
                        out.add(new Weather.Change(rain, next));
                    }

                    return out;
                } else {
                    raining = !raining;
                    int next = state(raining, thundering);
                    if (next != shown) {
                        shown = next;
                        out.add(new Weather.Change(rain, next));
                    }

                    if (thunder - rain < 12000L) {
                        next = state(raining, !thundering);
                        if (next != shown) {
                            out.add(new Weather.Change(thunder, next));
                        }
                    }

                    return out;
                }
            } else {
                return out;
            }
        }
    }

    private static int state(boolean raining, boolean thundering) {
        return !raining ? 0 : (thundering ? 2 : 1);
    }

    public static void send(ServerPlayer player) {
        Net.toPlayer(player, forecast(player.level()));
    }

    public static WeatherPacket forecast(ServerLevel level) {
        boolean sky = level.dimensionType().hasSkyLight() && !level.dimensionType().hasCeiling();
        boolean cycle = level.getGameRules().get(GameRules.ADVANCE_WEATHER);
        return level.getLevelData() instanceof ServerLevelData d
            ? new WeatherPacket(sky, cycle, d.getClearWeatherTime(), d.getRainTime(), d.getThunderTime(), d.isRaining(), d.isThundering())
            : new WeatherPacket(sky, false, 0, 0, 0, level.isRaining(), level.isThundering());
    }

    private Weather() {
    }

    public record Change(long ticks, int to) {
    }
}
