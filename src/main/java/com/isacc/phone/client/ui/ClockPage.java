package com.isacc.phone.client.ui;

import com.isacc.phone.client.Alarms;
import com.isacc.phone.client.skin.PhoneSkin;
import java.time.LocalTime;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

public class ClockPage extends Page {
    private static final String[] TABS = new String[]{"alarms", "timer", "stopwatch"};
    private static final int[] PRESETS = new int[]{1, 3, 5, 10};
    private final Page.Scroll scroll = new Page.Scroll();
    private int tab;
    private int editing = -2;
    private int minutes = 360;

    public ClockPage(PhoneScreen phone) {
        super(phone);
    }

    @Override
    protected void shown() {
        Alarms.quiet();
    }

    @Override
    protected void render(GuiGraphics g, int mx, int my, float partialTick) {
        PhoneSkin skin = this.skin();
        int top = this.header(g, this.tr("isaacphone.app.clock", new Object[0]).getString(), true);
        Minecraft mc = Minecraft.getInstance();
        long day = mc.level == null ? 0L : mc.level.getDayTime();
        int minute = Alarms.gameMinute(day);
        String now = String.format("%02d:%02d", minute / 60, minute % 60);
        Ui.numerals(g, now, this.x + this.w / 2.0F, top + 2, 24.0F, skin.text());
        LocalTime real = LocalTime.now();
        Ui.center(
            g,
            this.tr("isaacphone.clock.subtitle", new Object[]{day / 24000L + 1L, String.format("%02d:%02d", real.getHour(), real.getMinute())}),
            this.x + this.w / 2,
            top + 30,
            skin.dim()
        );
        int ty = top + 43;
        int x0 = this.x + 6;
        int x1 = this.x + this.w - 6;
        float cell = (x1 - x0 - 4) / 3.0F;

        for (int i = 0; i < TABS.length; i++) {
            int a = Math.round(x0 + i * (cell + 2.0F));
            int b = Math.round(a + cell);
            int pick = i;
            boolean hot = this.phone.hit(a, ty, b, ty + 14, () -> {
                this.tab = pick;
                this.editing = -2;
                this.scroll.top();
            });
            skin.segment(g, a, ty, b, ty + 14, this.tr("isaacphone.clock." + TABS[i], new Object[0]), this.tab == i, hot);
        }

        int body = ty + 19;
        switch (this.tab) {
            case 0:
                this.alarms(g, body);
                break;
            case 1:
                this.timer(g, body);
                break;
            default:
                this.watch(g, body);
        }
    }

    private void alarms(GuiGraphics g, int top) {
        PhoneSkin skin = this.skin();
        int x0 = this.x + 6;
        int x1 = this.x + this.w - 6;
        int bottom = this.y + this.h;
        if (this.editing != -2) {
            this.picker(g, top);
        } else {
            List<Alarms.Alarm> list = Alarms.list();
            int addTop = bottom - 22;
            boolean hot = this.phone.hit(x0, addTop, x1, addTop + 18, () -> {
                this.editing = -1;
                this.minutes = 360;
            });
            skin.wideButton(g, x0, addTop, x1, addTop + 18, this.tr("isaacphone.clock.new_alarm", new Object[0]), false, hot);
            if (list.isEmpty()) {
                this.empty(g, Glyphs.ALARM, "isaacphone.clock.no_alarms", top, addTop - 4);
            } else {
                int off = this.scroll.at();
                this.phone.clip(g, this.x, top, this.x + this.w, addTop - 4);
                int ry = top - off;

                for (int i = 0; i < list.size(); i++) {
                    Alarms.Alarm a = list.get(i);
                    int index = i;
                    boolean rowHot = this.phone.hit(x0, ry, x1 - 30, ry + 32, () -> {
                        this.editing = index;
                        this.minutes = a.minutes();
                    });
                    skin.panel(g, x0, ry, x1, ry + 32, 9.0F, rowHot);
                    Ui.numerals(g, a.label(), x0 + 8 + Ui.numeralWidth(a.label(), 12.0F) / 2.0F, ry + 5, 12.0F, a.on() ? skin.text() : skin.faint());
                    Ui.text(g, this.tr("isaacphone.clock.daily", new Object[0]), x0 + 8, ry + 20, skin.dim());
                    this.phone.hit(x1 - 28, ry + 8, x1 - 4, ry + 24, () -> Alarms.put(index, new Alarms.Alarm(a.minutes(), !a.on())));
                    skin.toggle(g, x1 - 26, ry + 11, a.on());
                    ry += 36;
                }

                this.phone.unclip(g);
                this.scroll.content = ry + off - top;
                this.scroll.view = addTop - 4 - top;
            }
        }
    }

    private void picker(GuiGraphics g, int top) {
        PhoneSkin skin = this.skin();
        int x0 = this.x + 6;
        int x1 = this.x + this.w - 6;
        int cx = this.x + this.w / 2;
        skin.panel(g, x0, top, x1, top + 62, 10.0F, false);
        String hh = String.format("%02d", this.minutes / 60);
        String mm = String.format("%02d", this.minutes % 60);
        float left = cx - 20;
        float right = cx + 20;
        Ui.numerals(g, hh, left, top + 19, 22.0F, skin.text());
        Ui.numerals(g, ":", cx, top + 19, 22.0F, skin.dim());
        Ui.numerals(g, mm, right, top + 19, 22.0F, skin.text());
        this.step(g, left, top + 9, true, () -> this.minutes = Math.floorMod(this.minutes + 60, 1440));
        this.step(g, left, top + 53, false, () -> this.minutes = Math.floorMod(this.minutes - 60, 1440));
        this.step(g, right, top + 9, true, () -> this.minutes = Math.floorMod(this.minutes + 5, 1440));
        this.step(g, right, top + 53, false, () -> this.minutes = Math.floorMod(this.minutes - 5, 1440));
        Ui.center(g, this.tr("isaacphone.clock.game_time", new Object[0]), cx, top + 67, skin.dim());
        int by = top + 82;
        boolean save = this.phone.hit(x0, by, x1, by + 18, () -> {
            Alarms.put(this.editing, new Alarms.Alarm(this.minutes, true));
            this.editing = -2;
        });
        skin.wideButton(g, x0, by, x1, by + 18, this.tr("isaacphone.clock.save", new Object[0]), true, save);
        by += 22;
        int half = (x1 - x0 - 4) / 2;
        boolean cancel = this.phone.hit(x0, by, x0 + half, by + 18, () -> this.editing = -2);
        skin.wideButton(g, x0, by, x0 + half, by + 18, this.tr("isaacphone.clock.cancel", new Object[0]), false, cancel);
        if (this.editing >= 0) {
            boolean remove = this.phone.hit(x1 - half, by, x1, by + 18, () -> {
                Alarms.remove(this.editing);
                this.editing = -2;
            });
            skin.chip(g, x1 - half, by, x1, by + 18, true, remove);
            this.fit(g, this.tr("isaacphone.clock.delete", new Object[0]), x1 - half / 2.0F, by + 5, half - 4, skin.chipText(true), false);
        }
    }

    private void step(GuiGraphics g, float cx, int cy, boolean up, Runnable run) {
        boolean hot = this.phone.hit(Math.round(cx - 9.0F), cy - 7, Math.round(cx + 9.0F), cy + 7, run);
        Ui.circle(g, cx, cy, 6.5F, hot ? 872415231 : 352321535);
        int color = hot ? this.skin().text() : this.skin().dim();
        if (up) {
            Glyphs.PLUS.center(g, cx, cy, 7.0F, color);
        } else {
            Ui.round(g, cx - 3.0F, cy - 0.7F, cx + 3.0F, cy + 0.7F, 0.7F, color);
        }
    }

    private void timer(GuiGraphics g, int top) {
        PhoneSkin skin = this.skin();
        int x0 = this.x + 6;
        int x1 = this.x + this.w - 6;
        long left = Alarms.timerRemaining();
        String shown = clockOf(left, false);
        Ui.numerals(g, shown, this.x + this.w / 2.0F, top + 8, 28.0F, Alarms.timerRunning() ? skin.text() : skin.dim());
        int ry = top + 46;
        boolean idle = !Alarms.timerRunning() && !Alarms.timerPaused();
        if (idle) {
            float cell = (x1 - x0 - 6) / 4.0F;

            for (int i = 0; i < PRESETS.length; i++) {
                int a = Math.round(x0 + i * (cell + 2.0F));
                int b = Math.round(a + cell);
                long value = PRESETS[i] * 60000L;
                boolean hot = this.phone.hit(a, ry, b, ry + 14, () -> Alarms.setTimer(value));
                skin.segment(g, a, ry, b, ry + 14, this.tr("isaacphone.clock.minutes_short", new Object[]{PRESETS[i]}), Alarms.timerSet() == value, hot);
            }

            ry += 18;
            int half = (x1 - x0 - 4) / 2;
            boolean less = this.phone.hit(x0, ry, x0 + half, ry + 14, () -> Alarms.setTimer(Alarms.timerSet() - 60000L));
            skin.segment(g, x0, ry, x0 + half, ry + 14, Component.literal("−1:00"), false, less);
            boolean more = this.phone.hit(x1 - half, ry, x1, ry + 14, () -> Alarms.setTimer(Alarms.timerSet() + 60000L));
            skin.segment(g, x1 - half, ry, x1, ry + 14, Component.literal("+1:00"), false, more);
            ry += 22;
        }

        String startKey = Alarms.timerRunning() ? "pause" : (Alarms.timerPaused() ? "resume" : "start");
        boolean start = this.phone.hit(x0, ry, x1, ry + 18, Alarms::startTimer);
        skin.wideButton(g, x0, ry, x1, ry + 18, this.tr("isaacphone.clock." + startKey, new Object[0]), true, start);
        if (!idle) {
            ry += 22;
            boolean reset = this.phone.hit(x0, ry, x1, ry + 18, Alarms::resetTimer);
            skin.wideButton(g, x0, ry, x1, ry + 18, this.tr("isaacphone.clock.reset", new Object[0]), false, reset);
        }
    }

    private void watch(GuiGraphics g, int top) {
        PhoneSkin skin = this.skin();
        int x0 = this.x + 6;
        int x1 = this.x + this.w - 6;
        String shown = clockOf(Alarms.watchElapsed(), true);
        Ui.numerals(g, shown, this.x + this.w / 2.0F, top + 8, 24.0F, skin.text());
        int ry = top + 42;
        int half = (x1 - x0 - 4) / 2;
        boolean run = Alarms.watchRunning();
        boolean start = this.phone.hit(x0, ry, x0 + half, ry + 18, Alarms::toggleWatch);
        skin.wideButton(g, x0, ry, x0 + half, ry + 18, this.tr("isaacphone.clock." + (run ? "stop" : "start"), new Object[0]), true, start);
        boolean lap = this.phone.hit(x1 - half, ry, x1, ry + 18, Alarms::lapOrReset);
        skin.wideButton(g, x1 - half, ry, x1, ry + 18, this.tr("isaacphone.clock." + (run ? "lap" : "reset"), new Object[0]), false, lap);
        ry += 24;
        int bottom = this.y + this.h;
        int off = this.scroll.at();
        this.phone.clip(g, this.x, ry, this.x + this.w, bottom);
        int ly = ry - off;
        int n = Alarms.LAPS.size();

        for (int i = 0; i < n; i++) {
            Ui.text(g, this.tr("isaacphone.clock.lap_n", new Object[]{n - i}), x0 + 4, ly + 2, skin.dim());
            Ui.right(g, Component.literal(clockOf(Alarms.LAPS.get(i), true)), x1 - 4, ly + 2, skin.text());
            skin.separator(g, x0, ly + 13, x1);
            ly += 15;
        }

        this.phone.unclip(g);
        this.scroll.content = ly + off - ry;
        this.scroll.view = bottom - ry;
    }

    static String clockOf(long millis, boolean fine) {
        long total = millis / 1000L;
        long h = total / 3600L;
        long m = total / 60L % 60L;
        long s = total % 60L;
        if (fine) {
            long cs = millis / 10L % 100L;
            return h > 0L ? String.format("%d:%02d:%02d", h, m, s) : String.format("%02d:%02d.%02d", m, s, cs);
        } else {
            if (millis % 1000L > 0L) {
                total = (millis + 999L) / 1000L;
                h = total / 3600L;
                m = total / 60L % 60L;
                s = total % 60L;
            }

            return h > 0L ? String.format("%d:%02d:%02d", h, m, s) : String.format("%02d:%02d", m, s);
        }
    }

    @Override
    protected boolean scrolled(double mx, double my, double delta) {
        if (this.tab == 0 && this.editing != -2) {
            int cx = this.x + this.w / 2;
            int step = mx < cx ? 60 : 1;
            this.minutes = Math.floorMod(this.minutes + (delta > 0.0 ? step : -step), 1440);
            return true;
        } else {
            this.scroll.wheel(delta);
            return true;
        }
    }
}
