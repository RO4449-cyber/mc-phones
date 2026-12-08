package com.mcphones.client.ui;

import com.mcphones.client.Keys;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import com.mcphones.client.PhoneClient;
import com.mcphones.client.PhoneToast;
import com.mcphones.client.Photos;
import com.mcphones.client.Tones;
import com.mcphones.client.skin.PhoneSkin;
import com.mcphones.server.Calls;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import net.minecraft.util.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.MultiLineEditBox;
import net.minecraft.client.gui.components.Renderable;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

public class PhoneScreen extends Screen {
    private static final int STATUS = 13;
    private static final int HOME = 10;
    private static final long OPEN_MS = 240L;
    private static final long CLOSE_MS = 150L;
    private static final long SLIDE_MS = 170L;
    private final PhoneSkin skin;
    private final Deque<Page> stack = new ArrayDeque<>();
    private Page page;
    private int px;
    private int py;
    private int pw;
    private int ph;
    private int sx;
    private int sy;
    private int sw;
    private int sh;
    private long openedAt;
    private long closingAt;
    private long pageAt;
    private int slideDir;
    private int shiftX;
    private int shiftY;
    private int mouseX = -1;
    private int mouseY = -1;
    private double clickX;
    private double clickY;
    private final List<PhoneScreen.Hit> hits = new ArrayList<>();
    private List<PhoneScreen.Hit> live = List.of();
    private final Deque<int[]> clips = new ArrayDeque<>();
    @Nullable
    private Component notice;
    private long noticeAt;
    private boolean parked;
    private final ControlCenter control = new ControlCenter(this);
    private double pressY = -1.0;
    private double pull;
    /** When the phone was last put away; it locks again after a while. */
    private static long lastClosed;
    private final java.util.Set<KeyMapping> held = new java.util.HashSet<>();
    private static final long RELOCK_MS = 30000L;

    public PhoneScreen(PhoneSkin skin) {
        super(Component.translatable("item.mcphones.phone"));
        this.skin = skin;
        this.page = new HomePage(this);
    }

    public PhoneSkin skin() {
        return this.skin;
    }

    protected void init() {
        int bezel = this.skin.bezel();
        this.ph = Mth.clamp(Math.min(this.height - this.skin.margin(), Math.round(this.height * 0.8F)), 180, this.skin.dashboard() ? 340 : 300);
        this.pw = Math.round(this.ph * this.skin.aspect());
        // Held in your left hand: bottom-left corner, so you still see the world and can walk.
        this.px = Math.max(8, Math.min(Math.round(this.width * 0.17F), this.width / 2 - 95 - this.pw));
        this.py = Math.max(4, this.height - this.ph - 6);
        this.sx = this.px + bezel;
        this.sy = this.py + bezel;
        this.sw = this.pw - bezel * 2;
        this.sh = this.ph - bezel * 2;
        boolean first = this.openedAt == 0L;
        if (first) {
            this.openedAt = Util.getMillis();
            PhoneClient.requestSync();
            if (PhoneClient.call.active()) {
                this.stack.push(this.page);
                this.page = new CallPage(this);
            } else if (this.openedAt - lastClosed > RELOCK_MS) {
                this.page = new LockPage(this);
            }
        }

        this.mount();
        if (first) {
            this.page.shown();
        }
    }

    public void refresh() {
        this.mount();
    }

    public void park() {
        this.parked = true;
    }

    public void unpark() {
        this.parked = false;
        this.openedAt = Util.getMillis();
        this.closingAt = 0L;
    }

    public void abandon() {
        this.parked = false;
        this.page.hidden();
    }

    private void mount() {
        this.clearWidgets();
        this.setFocused(null);
        this.page.layout(this.sx, this.sy + 13, this.sw, this.sh - 13 - 10);
        this.page.init();
    }

    public Page page() {
        return this.page;
    }

    /** Opens or closes the Control Center overlay. */
    public void controlCenter(boolean show) {
        if (show) {
            this.control.show();
        } else {
            this.control.hide();
        }
    }

    public void push(Page next) {
        this.page.hidden();
        this.stack.push(this.page);
        this.page = next;
        this.slide(1);
    }

    public void replace(Page next) {
        this.page.hidden();
        this.page = next;
        this.slide(1);
    }

    public void swap(Page next) {
        this.page.hidden();
        this.page = next;
        this.mount();
        this.page.shown();
    }

    public void back() {
        if (this.stack.isEmpty()) {
            if (!(this.page instanceof HomePage home && home.leaveLibrary())) {
                this.onClose();
            }
        } else {
            this.page.hidden();
            this.page = this.stack.pop();
            this.slide(-1);
        }
    }

    public void pop(int count) {
        if (this.stack.isEmpty()) {
            this.onClose();
        } else {
            this.page.hidden();

            for (int i = 1; i < count && this.stack.size() > 1; i++) {
                this.stack.pop();
            }

            this.page = this.stack.pop();
            this.slide(-1);
        }
    }

    public void opened(String thread) {
        if (this.page instanceof GroupPage group && group.creating()) {
            this.page.hidden();
            if (this.stack.peek() instanceof ComposePage) {
                this.stack.pop();
            }

            this.page = new ChatPage(this, thread);
            this.slide(1);
        }
    }

    public void home() {
        if (this.stack.isEmpty()) {
            if (this.page instanceof HomePage home) {
                home.leaveLibrary();
            }
        } else {
            this.page.hidden();

            while (this.stack.size() > 1) {
                this.stack.pop();
            }

            this.page = this.stack.pop();
            this.slide(-1);
        }
    }

    private void slide(int dir) {
        this.slideDir = dir;
        this.pageAt = Util.getMillis();
        this.mount();
        this.page.shown();
    }

    public void callChanged(Calls.State before) {
        Calls.State now = PhoneClient.call.state();
        if (now == Calls.State.INCOMING && before != Calls.State.INCOMING && !(this.page instanceof CallPage)) {
            this.push(new CallPage(this));
        }
    }

    public void notice(Component text) {
        this.notice = text;
        this.noticeAt = Util.getMillis();
    }

    EditBox field(int x, int y, int w, String value, int max) {
        EditBox box = new EditBox(this.font, x, y, w, 10, Component.empty());
        box.setBordered(false);
        box.setMaxLength(max);
        box.setValue(value);
        box.setTextColor(this.skin.text() & 16777215);
        this.addRenderableWidget(box);
        return box;
    }

    <T extends GuiEventListener & Renderable & NarratableEntry> T widget(T widget) {
        return (T)this.addRenderableWidget(widget);
    }

    void focus(GuiEventListener widget) {
        this.setFocused(widget);
    }

    boolean typing() {
        GuiEventListener focused = this.getFocused();
        return (focused instanceof EditBox || focused instanceof MultiLineEditBox) && focused.isFocused();
    }

    public void onFilesDrop(List<Path> paths) {
        if (this.page instanceof Drops drops && this.interactive()) {
            for (Path path : paths) {
                if (Photos.supported(path)) {
                    drops.dropped(path);
                    return;
                }
            }
        }
    }

    private boolean interactive() {
        long now = Util.getMillis();
        return this.closingAt == 0L && now - this.openedAt >= 240L && now - this.pageAt >= 170L;
    }

    public boolean hit(int x0, int y0, int x1, int y1, Runnable action) {
        int[] c = this.clips.peek();
        if (c != null) {
            x0 = Math.max(x0, c[0]);
            y0 = Math.max(y0, c[1]);
            x1 = Math.min(x1, c[2]);
            y1 = Math.min(y1, c[3]);
        }

        if (x1 > x0 && y1 > y0) {
            this.hits.add(new PhoneScreen.Hit(x0, y0, x1, y1, action));
            return this.mouseX >= x0 && this.mouseX < x1 && this.mouseY >= y0 && this.mouseY < y1;
        } else {
            return false;
        }
    }

    public double clickX() {
        return this.clickX;
    }

    public double clickY() {
        return this.clickY;
    }

    public boolean hover(int x0, int y0, int x1, int y1) {
        int[] c = this.clips.peek();
        return c == null || this.mouseX >= c[0] && this.mouseX < c[2] && this.mouseY >= c[1] && this.mouseY < c[3]
            ? this.mouseX >= x0 && this.mouseX < x1 && this.mouseY >= y0 && this.mouseY < y1
            : false;
    }

    public void clip(GuiGraphics g, int x0, int y0, int x1, int y1) {
        int[] top = this.clips.peek();
        int[] rect = top == null
            ? new int[]{x0, y0, x1, y1}
            : new int[]{Math.max(x0, top[0]), Math.max(y0, top[1]), Math.min(x1, top[2]), Math.min(y1, top[3])};
        this.clips.push(rect);
        g.enableScissor(rect[0], rect[1], Math.max(rect[0], rect[2]), Math.max(rect[1], rect[3]));
    }

    public void unclip(GuiGraphics g) {
        this.clips.pop();
        g.disableScissor();
    }

    private static float ease(float t) {
        float u = 1.0F - t;
        return 1.0F - u * u * u;
    }

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float partialTick) {
        // Phone draws its own backdrop gradient; suppress vanilla 1.21 blur/dim overlay.
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partialTick) {
        long now = Util.getMillis();
        if (this.closingAt > 0L && now - this.closingAt >= 150L) {
            if (this.minecraft != null) {
                this.minecraft.setScreen(null);
            }
        } else {
            float open = ease(Mth.clamp((float)(now - this.openedAt) / 240.0F, 0.0F, 1.0F));
            float close = this.closingAt > 0L ? Mth.clamp((float)(now - this.closingAt) / 150.0F, 0.0F, 1.0F) : 0.0F;
            float shown = open * (1.0F - close * close);
            int lift = Math.round((1.0F - shown) * (this.height - this.py + 8));
            boolean active = this.interactive();
            this.mouseX = active ? mx : -1;
            this.mouseY = active ? my : -1;
            g.fillGradient(0, this.height / 2, this.width / 2, this.height, 0, Ui.alpha(0x40000000, shown));
            g.pose().pushMatrix();
            g.pose().translate((float)(0.0F), (float)(lift));
            this.shiftY = lift;
            this.shiftX = 0;
            this.hits.clear();
            this.skin.body(g, this.px, this.py, this.pw, this.ph, now);
            this.clip(g, this.sx, this.sy, this.sx + this.sw, this.sy + this.sh);
            this.page.paint(g, this.sx, this.sy, this.sw, this.sh);
            float t = Mth.clamp((float)(now - this.pageAt) / 170.0F, 0.0F, 1.0F);
            int offset = Math.round((1.0F - ease(t)) * 22.0F * this.slideDir);
            this.shiftX = offset;
            g.pose().pushMatrix();
            g.pose().translate((float)(offset), (float)(0.0F));
            this.page.render(g, this.mouseX, this.mouseY, partialTick);
            super.render(g, this.mouseX, this.mouseY, partialTick);
            g.pose().popMatrix();
            this.shiftX = 0;
            this.unclip(g);
            this.clip(g, this.sx, this.sy, this.sx + this.sw, this.sy + this.sh);
            this.control.render(g, this.sx, this.sy, this.sw, this.sh, now);
            this.unclip(g);
            this.statusBar(g, now);
            this.homeBar(g);
            this.noticeBar(g, now);
            this.skin.mask(g, this.sx, this.sy, this.sw, this.sh);
            g.pose().popMatrix();
            this.shiftY = 0;
            this.live = new ArrayList<>(this.hits);
        }
    }

    private void statusBar(GuiGraphics g, long now) {
        String time = this.page instanceof LockPage ? "" : Ui.clock(System.currentTimeMillis());
        Calls.State state = PhoneClient.call.state();
        int[] pill = null;
        boolean hot = false;
        if ((state == Calls.State.LIVE || state == Calls.State.OUTGOING) && !(this.page instanceof CallPage)) {
            pill = this.skin.islandRect(this.sx, this.sy, this.sw);
            hot = this.hit(pill[0], pill[1], pill[2], pill[3], () -> {
                this.control.hide();
                this.push(new CallPage(this));
            });
        }

        // Top-right corner of the status bar pulls down the Control Center.
        this.hit(this.sx + this.sw - 46, this.sy, this.sx + this.sw, this.sy + 13, () -> this.controlCenter(!this.control.blocking()));
        this.skin.statusBar(g, this.sx, this.sy, this.sw, time, pill, hot, this.page.dark() && !this.control.visible(), now);
    }

    private void homeBar(GuiGraphics g) {
        int cx = this.sx + this.sw / 2;
        int y = this.sy + this.sh - 10;
        boolean sheet = this.control.blocking();
        boolean away = sheet || !this.stack.isEmpty() || this.page instanceof HomePage home && home.inLibrary();
        boolean hot = away && this.hit(cx - 26, y, cx + 26, this.sy + this.sh, () -> {
            if (sheet) {
                this.control.hide();
            } else {
                this.home();
            }
        });
        this.skin.homeIndicator(g, cx, y, hot, this.page.dark() && !this.control.visible());
    }

    private void noticeBar(GuiGraphics g, long now) {
        if (this.notice != null) {
            long age = now - this.noticeAt;
            if (age > 2100L) {
                this.notice = null;
            } else {
                // Grows out of the Dynamic Island, then shrinks back into it.
                float grow = ease(Mth.clamp(age / 260.0F, 0.0F, 1.0F));
                float shrink = age > 1800L ? 1.0F - ease(Mth.clamp((age - 1800L) / 300.0F, 0.0F, 1.0F)) : 1.0F;
                float t = grow * shrink;
                int full = Math.min(this.sw - 12, this.font.width(this.notice) + 18);
                int w = Math.round(36 + (full - 36) * t);
                int h = Math.round(9 + 8 * t);
                int x = this.sx + (this.sw - w) / 2;
                int y = this.sy + 2;
                this.skin.notice(g, x, y, x + w, y + h, t > 0.85F ? this.notice : Component.empty());
            }
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double mx = event.x();
        double my = event.y();
        int button = event.button();
        this.pressY = my;
        this.pull = 0.0;
        if (!this.interactive()) {
            return true;
        } else if (!this.control.blocking() && super.mouseClicked(event, doubleClick)) {
            return true;
        } else if (button != 0) {
            return false;
        } else {
            this.clickX = mx;
            this.clickY = my;

            for (int i = this.live.size() - 1; i >= 0; i--) {
                PhoneScreen.Hit hit = this.live.get(i);
                if (hit.contains(mx, my)) {
                    Tones.tap();
                    hit.action().run();
                    return true;
                }
            }

            if (mx < this.px || mx >= this.px + this.pw || my < this.py || my >= this.py + this.ph) {
                this.onClose();
            }

            return true;
        }
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double scrollX, double scrollY) {
        if (this.control.visible()) {
            this.control.hide();
            return true;
        }

        return this.interactive() && this.page.scrolled(mx, my, scrollY);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (event.button() == 0 && this.interactive()) {
            boolean fromTop = this.pressY >= this.sy && this.pressY < this.sy + 13;
            if (fromTop || this.control.blocking()) {
                this.pull += dy;
                if (fromTop && this.pull > 8.0) {
                    this.control.show();
                } else if (this.control.blocking() && this.pull < -12.0) {
                    this.control.hide();
                }

                return true;
            }
        }

        return event.button() == 0 && this.interactive() && this.page.dragged(event.x(), event.y(), dx, dy)
            ? true
            : super.mouseDragged(event, dx, dy);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (event.button() == 0) {
            this.page.released();
        }

        return super.mouseReleased(event);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.key() == 256) {
            if (this.control.blocking()) {
                this.control.hide();
            } else if (this.interactive()) {
                this.back();
            }

            return true;
        } else if (this.control.blocking() && !Keys.OPEN.matches(event)) {
            return true;
        } else if (this.page.key(event.key(), event.scancode(), event.modifiers())) {
            return true;
        } else if (super.keyPressed(event)) {
            return true;
        } else if (Keys.OPEN.matches(event) && !this.typing()) {
            this.onClose();
            return true;
        } else {
            return false;
        }
    }

    @Override
    public boolean charTyped(CharacterEvent event) {
        if (this.control.blocking()) {
            return true;
        }

        return super.charTyped(event) ? true : this.page.typed((char)event.codepoint());
    }

    @Override
    public void tick() {
        this.page.tick();
        this.walk();
        if (!PhoneClient.hasPhone()) {
            this.onClose();
        }
    }

    /** Keeps WASD, jump, sneak and sprint working while the phone is up (but not while typing). */
    private void walk() {
        Minecraft mc = this.minecraft;
        if (mc == null || mc.player == null || this.closingAt > 0L) {
            return;
        }

        boolean typing = this.typing() || this.page.usesMoveKeys();
        KeyMapping[] keys = {mc.options.keyUp, mc.options.keyDown, mc.options.keyLeft, mc.options.keyRight, mc.options.keyJump, mc.options.keyShift, mc.options.keySprint};
        for (KeyMapping key : keys) {
            InputConstants.Key bound = KeyBindingHelper.getBoundKeyOf(key);
            boolean down = !typing && bound.getType() == InputConstants.Type.KEYSYM && bound.getValue() > 0
                && InputConstants.isKeyDown(mc.getWindow(), bound.getValue());
            // Only pass on changes, so toggle-sprint/sneak don't flip every tick.
            if (down != this.held.contains(key)) {
                key.setDown(down);
                if (down) {
                    this.held.add(key);
                } else {
                    this.held.remove(key);
                }
            }
        }
    }

    public void onClose() {
        if (this.closingAt == 0L) {
            this.closingAt = Util.getMillis();
        }
    }

    public void removed() {
        lastClosed = Util.getMillis();
        if (!this.parked) {
            this.page.hidden();
            if (PhoneClient.call.state() == Calls.State.INCOMING) {
                PhoneToast.ringing();
            }
        }
    }

    public boolean isPauseScreen() {
        return false;
    }

    private record Hit(int x0, int y0, int x1, int y1, Runnable action) {
        boolean contains(double x, double y) {
            return x >= this.x0 && x < this.x1 && y >= this.y0 && y < this.y1;
        }
    }
}
