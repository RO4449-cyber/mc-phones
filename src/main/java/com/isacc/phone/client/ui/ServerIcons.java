package com.isacc.phone.client.ui;

import com.isacc.phone.net.AppsPacket;

public final class ServerIcons {
    static final Glyph[] GLYPHS = new Glyph[]{
        Glyphs.STAR,
        Glyphs.FLAG,
        Glyphs.GLOBE,
        Glyphs.HOME,
        Glyphs.MAP,
        Glyphs.BOOK,
        Glyphs.TROPHY,
        Glyphs.BAG,
        Glyphs.SWORD,
        Glyphs.SHIELD,
        Glyphs.MEGAPHONE,
        Glyphs.BELL,
        Glyphs.CHAT,
        Glyphs.GROUP,
        Glyphs.CAMERA,
        Glyphs.PHOTO,
        Glyphs.HEART,
        Glyphs.SPARKLE,
        Glyphs.BOLT,
        Glyphs.FLAME,
        Glyphs.CLOCK,
        Glyphs.GAMEPAD,
        Glyphs.PIN,
        Glyphs.COMPASS
    };

    public static Glyph glyph(int index) {
        return GLYPHS[AppsPacket.icon(index) % GLYPHS.length];
    }

    public static int color(int index) {
        return AppsPacket.COLORS[AppsPacket.color(index)];
    }

    private ServerIcons() {
    }
}
