package com.isacc.phone.client.ui;

import com.isacc.phone.client.BirdClient;
import com.isacc.phone.client.Camera;
import com.isacc.phone.client.PhoneClient;
import com.isacc.phone.client.skin.PhoneSkin;
import com.isacc.phone.client.skin.Skins;
import com.isacc.phone.net.AppsPacket;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.IntSupplier;
import java.util.function.Supplier;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

public final class Apps {
    private static final List<Apps.App> BUILT_IN = List.of(
        new Apps.App(
            "camera",
            () -> tr("isaacphone.app.camera"),
            Glyphs.CAMERA,
            -11183247,
            () -> 0,
            () -> true,
            phone -> Camera.open(phone, null),
            (g, skin, cx, top, cell, label, badge, hot) -> skin.cameraApp(g, cx, top, cell, label, badge, hot)
        ),
        new Apps.App(
            "photos",
            () -> tr("isaacphone.app.photos"),
            Glyphs.PHOTO,
            -10245988,
            () -> 0,
            () -> true,
            phone -> phone.push(new PhotosPage(phone)),
            (g, skin, cx, top, cell, label, badge, hot) -> skin.photosApp(g, cx, top, cell, label, badge, hot)
        ),
        new Apps.App(
            "bird",
            () -> tr("isaacphone.app.bird"),
            Glyphs.BIRD,
            -3902040,
            () -> BirdClient.unseen,
            () -> PhoneClient.bird,
            phone -> phone.push(BirdPage.open(phone)),
            (g, skin, cx, top, cell, label, badge, hot) -> skin.homeApp(g, cx, top, cell, label, badge, hot)
        ),
        new Apps.App("maps", () -> tr("isaacphone.app.maps"), Glyphs.MAP, -11558036, () -> 0, () -> true, phone -> phone.push(new MapPage(phone))),
        new Apps.App("weather", () -> tr("isaacphone.app.weather"), Glyphs.SUN, -11759655, () -> 0, () -> true, phone -> phone.push(new WeatherPage(phone))),
        new Apps.App("clock", () -> tr("isaacphone.app.clock"), Glyphs.ALARM, -12894638, () -> 0, () -> true, phone -> phone.push(new ClockPage(phone))),
        new Apps.App(
            "games",
            () -> tr("isaacphone.app.games"),
            Glyphs.GAMEPAD,
            -2068390,
            () -> PhoneClient.gameInvites(),
            () -> PhoneClient.games,
            phone -> phone.push(new GamesPage(phone))
        ),
        new Apps.App(
            "admin",
            () -> tr("isaacphone.app.admin"),
            Glyphs.SHIELD,
            -7896616,
            () -> 0,
            () -> PhoneClient.admin,
            phone -> phone.push(new AdminPage(phone)),
            (g, skin, cx, top, cell, label, badge, hot) -> skin.adminApp(g, cx, top, cell, label, badge, hot)
        )
    );
    private static final List<Apps.App> ADDED = new ArrayList<>();

    private static Component tr(String key) {
        return Skins.current().tr(key);
    }

    public static void register(Apps.App app) {
        ADDED.removeIf(a -> a.id().equals(app.id()));
        ADDED.add(app);
    }

    public static List<Apps.App> all() {
        List<Apps.App> out = new ArrayList<>();

        for (Apps.App app : BUILT_IN) {
            if (app.shown().getAsBoolean()) {
                out.add(app);
            }
        }

        for (AppsPacket.Entry entry : PhoneClient.serverApps) {
            out.add(server(entry));
        }

        for (Apps.App appx : ADDED) {
            if (appx.shown().getAsBoolean()) {
                out.add(appx);
            }
        }

        return out;
    }

    public static List<Apps.App> home() {
        List<Apps.App> all = all();
        return all.subList(0, Math.min(4, all.size()));
    }

    static Apps.App server(AppsPacket.Entry entry) {
        Glyph icon = ServerIcons.glyph(entry.icon());
        int color = ServerIcons.color(entry.color());
        return new Apps.App(
            "server:" + entry.id(),
            () -> Component.literal(entry.name()),
            icon,
            color,
            () -> 0,
            () -> true,
            phone -> phone.push(new ServerAppPage(phone, entry.id()))
        );
    }

    private Apps() {
    }

    public record App(
        String id, Supplier<Component> label, Glyph icon, int color, IntSupplier badge, BooleanSupplier shown, Consumer<PhoneScreen> open, Apps.Painter painter
    ) {
        public App(String id, Supplier<Component> label, Glyph icon, int color, IntSupplier badge, BooleanSupplier shown, Consumer<PhoneScreen> open) {
            this(id, label, icon, color, badge, shown, open, null);
        }

        public void paint(GuiGraphics g, PhoneSkin skin, float cx, int top, int cell, Component label, int badge, boolean hot) {
            if (this.painter != null) {
                this.painter.paint(g, skin, cx, top, cell, label, badge, hot);
            } else {
                skin.homeApp(g, cx, top, cell, this.color, this.icon, label, badge, hot);
            }
        }
    }

    public interface Painter {
        void paint(GuiGraphics var1, PhoneSkin var2, float var3, int var4, int var5, Component var6, int var7, boolean var8);
    }
}
