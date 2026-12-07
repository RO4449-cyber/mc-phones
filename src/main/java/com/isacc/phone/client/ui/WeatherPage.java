package com.isacc.phone.client.ui;

import com.isacc.phone.client.Alarms;
import com.isacc.phone.client.ClientConfig;
import com.isacc.phone.client.PhoneClient;
import com.isacc.phone.client.skin.PhoneSkin;
import com.isacc.phone.net.ActionPacket;
import com.isacc.phone.net.WeatherPacket;
import com.isacc.phone.server.Weather;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biome.Precipitation;

public class WeatherPage extends Page {
    private static final String[] MOONS = new String[]{
        "full", "waning_gibbous", "last_quarter", "waning_crescent", "new", "waxing_crescent", "first_quarter", "waxing_gibbous"
    };
    private final Page.Scroll scroll = new Page.Scroll();
    private int clock;

    public WeatherPage(PhoneScreen phone) {
        super(phone);
    }

    @Override
    protected void shown() {
        PhoneClient.act(ActionPacket.Op.WEATHER);
    }

    @Override
    protected void tick() {
        if (++this.clock % 100 == 0) {
            PhoneClient.act(ActionPacket.Op.WEATHER);
        }
    }

    @Override
    protected void render(GuiGraphics g, int mx, int my, float partialTick) {
        PhoneSkin skin = this.skin();
        int top = this.header(g, this.tr("isaacphone.app.weather", new Object[0]).getString(), true);
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null && mc.player != null) {
            WeatherPacket report = PhoneClient.weather;
            int bottom = this.y + this.h;
            if (report == null) {
                this.empty(g, Glyphs.CLOUD, "isaacphone.weather.loading", top, bottom);
            } else {
                BlockPos pos = mc.player.blockPosition();
                Holder<Biome> holder = mc.level.getBiome(pos);
                Biome biome = (Biome)holder.value();
                long day = mc.level.getDayTime();
                long time = Math.floorMod(day, 24000L);
                boolean night = time >= 12500L && time < 23500L;
                Precipitation fall = biome.getPrecipitationAt(pos, mc.level.getSeaLevel());
                int now = Weather.now(report);
                if (!report.sky()) {
                    this.empty(g, mc.level.dimension() == net.minecraft.world.level.Level.NETHER ? Glyphs.FLAME : Glyphs.SPARKLE, "isaacphone.weather.none", top, bottom);
                } else {
                    int off = this.scroll.at();
                    this.phone.clip(g, this.x, top, this.x + this.w, bottom);
                    int ry = top + 3 - off;
                    int x0 = this.x + 6;
                    int x1 = this.x + this.w - 6;
                    int condition = now == 2 ? 2 : (now == 1 ? (fall == Precipitation.SNOW ? 3 : (fall == Precipitation.NONE ? 0 : 1)) : 0);
                    skin.weatherHero(g, x0, ry, x1, ry + 66, condition, night && condition == 0);

                    Glyph icon = switch (condition) {
                        case 1 -> Glyphs.RAIN;
                        case 2 -> Glyphs.STORM;
                        case 3 -> Glyphs.SNOW;
                        default -> night ? Glyphs.MOON : Glyphs.SUN;
                    };
                    icon.center(g, x0 + 22, ry + 22, 22.0F, -1);

                    String state = switch (condition) {
                        case 1 -> "rain";
                        case 2 -> "storm";
                        case 3 -> "snow";
                        default -> now == 1 ? "dry" : (night ? "clear_night" : "clear");
                    };
                    Ui.text(g, Ui.bold(this.tr("isaacphone.weather." + state, new Object[0]).getString()), x0 + 9, ry + 41, -1);
                    Ui.text(g, Component.literal(Ui.clip(biomeName(holder), x1 - x0 - 18)), x0 + 9, ry + 52, -855638017);
                    String degrees = temperature(biome, pos, night, now != 0 && condition != 0);
                    Ui.numerals(g, degrees, x1 - 8 - Ui.numeralWidth(degrees, 20.0F) / 2.0F, ry + 12, 20.0F, -1);
                    ry += 72;
                    List<Weather.Change> changes = Weather.changes(report, Math.max(0L, mc.level.getGameTime() - PhoneClient.weatherAt));
                    int rows = Math.max(1, changes.size());
                    skin.panel(g, x0, ry, x1, ry + 16 + rows * 16, 10.0F, false);
                    Ui.text(g, this.tr("isaacphone.weather.next", new Object[0]), x0 + 8, ry + 5, skin.dim());
                    int fy = ry + 17;
                    if (!report.cycle()) {
                        Glyphs.PAUSE.center(g, x0 + 14, fy + 4, 9.0F, skin.accent());
                        Ui.text(g, this.tr("isaacphone.weather.hold", new Object[0]), x0 + 24, fy, skin.text());
                    } else if (changes.isEmpty()) {
                        Glyphs.CLOCK.center(g, x0 + 14, fy + 4, 9.0F, skin.accent());
                        Ui.text(g, this.tr("isaacphone.weather.soon", new Object[0]), x0 + 24, fy, skin.text());
                    }

                    for (Weather.Change c : changes) {
                        Glyph glyph = c.to() == 2
                            ? Glyphs.STORM
                            : (c.to() == 1 ? (fall == Precipitation.SNOW ? Glyphs.SNOW : Glyphs.RAIN) : (night ? Glyphs.MOON : Glyphs.SUN));
                        glyph.center(g, x0 + 14, fy + 4, 9.0F, skin.accent());
                        String what = c.to() == 2 ? "storm_in" : (c.to() == 1 ? (fall == Precipitation.SNOW ? "snow_in" : "rain_in") : "clears_in");
                        Ui.text(
                            g,
                            Component.literal(Ui.clip(this.tr("isaacphone.weather." + what, new Object[]{this.span(c.ticks())}).getString(), x1 - x0 - 30)),
                            x0 + 24,
                            fy,
                            skin.text()
                        );
                        fy += 16;
                    }

                    ry += 16 + rows * 16 + 6;
                    skin.panel(g, x0, ry, x1, ry + 104, 10.0F, false);
                    int minute = Alarms.gameMinute(day);
                    ry = this.stat(
                        g,
                        x0,
                        ry,
                        x1,
                        Glyphs.CLOCK,
                        this.tr("isaacphone.weather.day", new Object[]{day / 24000L + 1L}).getString(),
                        String.format("%02d:%02d", minute / 60, minute % 60),
                        true
                    );
                    String sky = time < 12000L ? "sunset_in" : (time < 13000L ? "night_in" : "sunrise_in");
                    long until = time < 12000L ? 12000L - time : (time < 13000L ? 13000L - time : 24000L - time);
                    ry = this.stat(
                        g,
                        x0,
                        ry,
                        x1,
                        time < 13000L ? Glyphs.SUNSET : Glyphs.SUN,
                        this.tr("isaacphone.weather." + sky, new Object[0]).getString(),
                        this.span(until),
                        true
                    );
                    int moon = (int)((mc.level.getDayTime() / 24000L % 8L + 8L) % 8L);
                    ry = this.stat(
                        g,
                        x0,
                        ry,
                        x1,
                        Glyphs.MOON,
                        this.tr("isaacphone.weather.moon", new Object[0]).getString(),
                        this.tr("isaacphone.weather.moon." + MOONS[moon], new Object[0]).getString(),
                        true
                    );
                    int wet = (biome.hasPrecipitation() ? 50 : 0);
                    if (now != 0 && fall != Precipitation.NONE) {
                        wet = Math.max(wet, 95);
                    }

                    ry = this.stat(g, x0, ry, x1, Glyphs.DROP, this.tr("isaacphone.weather.humidity", new Object[0]).getString(), wet + "%", false) + 6;
                    this.phone.unclip(g);
                    this.scroll.content = ry + off - top;
                    this.scroll.view = bottom - top;
                    this.scroll.bar(g, skin, this.x + this.w - 3, top, bottom - top);
                }
            }
        }
    }

    private int stat(GuiGraphics g, int x0, int y0, int x1, Glyph glyph, String label, String value, boolean line) {
        PhoneSkin skin = this.skin();
        glyph.center(g, x0 + 13, y0 + 13, 9.0F, skin.accent());
        Ui.text(g, Component.literal(Ui.clip(label, x1 - x0 - 32)), x0 + 26, y0 + 4, skin.dim());
        Ui.text(g, Ui.bold(Ui.clip(value, x1 - x0 - 32)), x0 + 26, y0 + 14, skin.text());
        if (line) {
            skin.panelSeparator(g, x0 + 26, y0 + 25, x1);
        }

        return y0 + 26;
    }

    static String biomeName(Holder<Biome> holder) {
        return holder.unwrapKey().<Identifier>map(ResourceKey::identifier).map(id -> {
            String key = "biome." + id.getNamespace() + "." + id.getPath();
            Component name = Component.translatable(key);
            return name.getString().equals(key) ? id.getPath().replace('_', ' ') : name.getString();
        }).orElse("");
    }

    static String temperature(Biome biome, BlockPos pos, boolean night, boolean wet) {
        float t = biome.getBaseTemperature();
        if (pos.getY() > 80) {
            t -= (pos.getY() - 80) * 0.05F / 40.0F;
        }

        float c = t > 1.0F ? 25.0F + (t - 1.0F) * 12.0F : 10.0F + (t - 0.4F) * 25.0F;
        if (night) {
            c -= 4.0F;
        }

        if (wet) {
            c -= 3.0F;
        }

        return ClientConfig.CELSIUS.get() ? Math.round(c) + "°" : Math.round(c * 9.0F / 5.0F + 32.0F) + "°";
    }

    String span(long ticks) {
        long seconds = Math.max(1L, ticks / 20L);
        if (seconds < 60L) {
            return this.tr("isaacphone.weather.seconds", new Object[]{seconds}).getString();
        } else {
            long minutes = (seconds + 30L) / 60L;
            return minutes < 60L
                ? this.tr("isaacphone.weather.minutes", new Object[]{minutes}).getString()
                : this.tr("isaacphone.weather.hours", new Object[]{minutes / 60L, minutes % 60L}).getString().toLowerCase(Locale.ROOT);
        }
    }

    @Override
    protected boolean scrolled(double mx, double my, double delta) {
        this.scroll.wheel(delta);
        return true;
    }
}
