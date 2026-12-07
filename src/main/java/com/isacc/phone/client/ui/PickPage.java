package com.isacc.phone.client.ui;

import com.isacc.phone.Numbers;
import com.isacc.phone.client.PhoneClient;
import com.isacc.phone.client.skin.PhoneSkin;
import com.isacc.phone.net.SyncPacket;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import org.jetbrains.annotations.Nullable;

public class PickPage extends Page {
    private final Page.Scroll scroll = new Page.Scroll();
    private final String title;
    private final Consumer<String> pick;
    private EditBox to;
    private String query = "";

    public PickPage(PhoneScreen phone, String title, Consumer<String> pick) {
        super(phone);
        this.title = title;
        this.pick = pick;
    }

    protected Set<String> taken() {
        return Set.of();
    }

    @Override
    protected void init() {
        int label = this.font.width(this.tr("isaacphone.compose.to", new Object[0])) + 16;
        this.to = this.phone.field(this.x + label, this.y + 27, this.w - label - 10, this.query, 32);
        this.to.setResponder(s -> this.query = s);
        this.phone.focus(this.to);
    }

    private List<PickPage.Pick> picks() {
        Set<String> taken = this.taken();
        List<PickPage.Pick> out = new ArrayList<>();
        String q = this.query.trim().toLowerCase(Locale.ROOT);
        String digits = Numbers.clean(q);
        boolean numeric = !q.isEmpty() && q.replaceAll("[0-9\\s-]", "").isEmpty();
        if (numeric && Numbers.valid(digits) && !taken.contains(digits)) {
            out.add(new PickPage.Pick(digits, "", PhoneClient.idFor(digits), true));
        }

        for (SyncPacket.Contact c : PhoneClient.contacts) {
            if (!taken.contains(c.number()) && matches(q, digits, numeric, c.name(), c.number())) {
                out.add(new PickPage.Pick(c.number(), c.name(), c.id(), false));
            }
        }

        for (SyncPacket.Person p : PhoneClient.people) {
            if (!taken.contains(p.number()) && !PhoneClient.saved(p.number()) && matches(q, digits, numeric, p.name(), p.number())) {
                out.add(new PickPage.Pick(p.number(), p.name(), p.id(), false));
            }
        }

        return out;
    }

    private static boolean matches(String q, String digits, boolean numeric, String name, String number) {
        if (q.isEmpty()) {
            return true;
        } else {
            return numeric ? number.contains(digits) : name.toLowerCase(Locale.ROOT).contains(q);
        }
    }

    private void choose(String number) {
        this.pick.accept(number);
        this.phone.back();
    }

    @Override
    protected void render(GuiGraphics g, int mx, int my, float partialTick) {
        PhoneSkin skin = this.skin();
        int top = this.header(g, this.tr(this.title, new Object[0]).getString(), true);
        skin.field(g, this.x + 6, top + 2, this.x + this.w - 6, top + 19, this.to.isFocused());
        Ui.text(g, this.tr("isaacphone.compose.to", new Object[0]), this.x + 12, top + 7, skin.dim());
        int listTop = top + 24;
        int bottom = this.y + this.h;
        List<PickPage.Pick> list = this.picks();
        int rowH = 24;
        this.scroll.content = list.size() * rowH;
        this.scroll.view = bottom - listTop;
        int off = this.scroll.at();
        this.phone.clip(g, this.x, listTop, this.x + this.w, bottom);

        for (int i = 0; i < list.size(); i++) {
            int ry = listTop + i * rowH - off;
            if (ry + rowH >= listTop && ry <= bottom) {
                PickPage.Pick p = list.get(i);
                boolean hot = this.phone.hit(this.x, ry, this.x + this.w, ry + rowH, () -> this.choose(p.number()));
                if (hot) {
                    skin.rowHover(g, this.x, ry, this.x + this.w, ry + rowH);
                }

                if (p.direct()) {
                    skin.button(g, this.x + 15, ry + 12, 9.0F, PhoneSkin.Button.ADD, false);
                    Ui.text(g, Ui.clip(Numbers.pretty(p.number()), this.w - 36), this.x + 30, ry + 8, skin.accent());
                } else {
                    skin.avatar(g, p.id(), p.name(), this.x + 6, ry + 3, 18, skin.page());
                    Ui.text(g, Ui.clip(p.name(), this.w - 36), this.x + 30, ry + 3, skin.text());
                    Ui.text(g, Numbers.pretty(p.number()), this.x + 30, ry + 13, skin.dim());
                }
            }
        }

        this.phone.unclip(g);
        this.scroll.bar(g, skin, this.x + this.w - 3, listTop, bottom - listTop);
    }

    @Override
    protected boolean scrolled(double mx, double my, double delta) {
        this.scroll.wheel(delta);
        return true;
    }

    @Override
    protected boolean key(int key, int scan, int mods) {
        if (key != 257 && key != 335) {
            return false;
        } else {
            List<PickPage.Pick> list = this.picks();
            if (!list.isEmpty()) {
                this.choose(list.get(0).number());
            }

            return true;
        }
    }

    private record Pick(String number, String name, @Nullable UUID id, boolean direct) {
    }
}
