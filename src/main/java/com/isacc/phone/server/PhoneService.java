package com.isacc.phone.server;

import com.isacc.phone.Numbers;
import com.isacc.phone.PhoneConfig;
import com.isacc.phone.data.PhoneData;
import com.isacc.phone.item.ModItems;
import com.isacc.phone.net.ActionPacket;
import com.isacc.phone.net.HelloPacket;
import com.isacc.phone.net.Net;
import com.isacc.phone.net.NoticePacket;
import com.isacc.phone.net.RecentPacket;
import com.isacc.phone.net.SyncPacket;
import com.isacc.phone.voice.Voice;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

public final class PhoneService {
    private static final int MAX_CONTACTS = 300;

    public static void handle(ServerPlayer player, ActionPacket msg) {
        switch (msg.op()) {
            case SYNC:
                sync(player);
                break;
            case CHAT:
                Messaging.open(player, msg.a());
                break;
            case SEND:
                Messaging.send(player, msg.a(), msg.b());
                break;
            case READ:
                Messaging.read(player, msg.a());
                break;
            case SAVE:
                saveContact(player, msg.a(), msg.b());
                break;
            case DELETE:
                deleteContact(player, msg.a());
                break;
            case BLOCK:
                block(player, msg.a(), true);
                break;
            case UNBLOCK:
                block(player, msg.a(), false);
                break;
            case CLEAR:
                Messaging.clear(player, msg.a());
                break;
            case SEEN:
                PhoneData.get(player.level().getServer()).seenCalls(player.getUUID());
                break;
            case DIAL:
                Calls.dial(player, msg.a(), msg.b());
                break;
            case ANSWER:
                Calls.answer(player);
                break;
            case DECLINE:
                Calls.decline(player);
                break;
            case HANG_UP:
                Calls.hangUp(player);
                break;
            case MIC:
                Calls.mic(player, id(msg.a()));
                break;
            case OUTPUT:
                Calls.output(player, id(msg.a()));
                break;
            case ADD:
                Calls.add(player, msg.a());
                break;
            case HIDE_ON:
                hide(player, true);
                break;
            case HIDE_OFF:
                hide(player, false);
                break;
            case VM_START:
                Voicemails.start(player, msg.a());
                break;
            case VM_SEND:
                Voicemails.finish(player, true);
                break;
            case VM_CANCEL:
                Voicemails.finish(player, false);
                break;
            case VM_PLAY:
                Voicemails.play(player, id(msg.a()));
                break;
            case VM_STOP:
            case NOTE_STOP:
                Clips.stop(player.getUUID());
                break;
            case VM_DELETE:
                Voicemails.delete(player, id(msg.a()));
                sync(player);
                break;
            case TYPING:
                Messaging.typing(player, msg.a());
                break;
            case SHARE_PLACE:
                Messaging.place(player, msg.a());
                break;
            case SHARE_CARD:
                Messaging.card(player, msg.a(), msg.b());
                break;
            case REPORT:
                Messaging.report(player, msg.a(), msg.b());
                break;
            case NOTE_START:
                Notes.start(player, msg.a());
                break;
            case NOTE_SEND:
                Notes.finish(player, true);
                break;
            case NOTE_CANCEL:
                Notes.finish(player, false);
                break;
            case NOTE_PLAY:
                Notes.play(player, msg.a(), msg.b());
                break;
            case GROUP_NEW:
                Groups.create(player, msg.a(), msg.b());
                break;
            case GROUP_ADD:
                Groups.add(player, msg.a(), msg.b());
                break;
            case GROUP_KICK:
                Groups.kick(player, msg.a(), msg.b());
                break;
            case GROUP_LEAVE:
                Groups.leave(player, msg.a());
                break;
            case GROUP_RENAME:
                Groups.rename(player, msg.a(), msg.b());
                break;
            case FAVORITE:
                favorite(player, msg.a(), true);
                break;
            case UNFAVORITE:
                favorite(player, msg.a(), false);
                break;
            case BIRD_FEED:
                Bird.feed(player, msg.a());
                break;
            case BIRD_AUTHOR:
                Bird.author(player, msg.a(), msg.b());
                break;
            case BIRD_POST:
                Bird.post(player, msg.a(), msg.b());
                break;
            case BIRD_LIKE:
                Bird.like(player, msg.a(), true);
                break;
            case BIRD_UNLIKE:
                Bird.like(player, msg.a(), false);
                break;
            case BIRD_DELETE:
                Bird.delete(player, msg.a());
                break;
            case BIRD_THREAD:
                Bird.thread(player, msg.a());
                break;
            case BIRD_SEEN:
                Bird.seen(player, msg.a());
                break;
            case BIRD_REPORT:
                Bird.report(player, msg.a());
                break;
            case BIRD_SIGNUP:
                Bird.signup(player, msg.a(), msg.b());
                break;
            case BIRD_PROFILE:
                Bird.profile(player, msg.a(), msg.b());
                break;
            case BIRD_PHOTO_CLEAR:
                Bird.clearPhoto(player.level().getServer(), player.getUUID());
                break;
            case BIRD_PIN:
                Bird.pin(player, msg.a(), true);
                break;
            case BIRD_UNPIN:
                Bird.pin(player, msg.a(), false);
                break;
            case PHOTO_CLEAR:
                Images.clearPhoto(player.level().getServer(), player.getUUID());
                break;
            case NEWS_SEEN:
                News.seen(player, msg.a());
                break;
            case ADMIN_OPEN:
                Admin.open(player);
                break;
            case ADMIN_SET:
                Admin.set(player, msg.a(), msg.b());
                break;
            case ADMIN_ADD:
                Admin.add(player, msg.a(), msg.b());
                break;
            case ADMIN_REMOVE:
                Admin.remove(player, msg.a(), msg.b());
                break;
            case ADMIN_ANNOUNCE:
                Admin.announce(player, msg.a(), msg.b());
                break;
            case ADMIN_NEWS_DELETE:
                Admin.unannounce(player, msg.a());
                break;
            case ADMIN_MUTE:
                Admin.mute(player, msg.a(), msg.b());
                break;
            case ADMIN_DISMISS:
                Admin.dismiss(player, msg.a());
                break;
            case ADMIN_CLEAR_REPORTS:
                Admin.clearReports(player);
                break;
            case ADMIN_POST_DELETE:
                Admin.deletePost(player, msg.a());
                break;
            case ADMIN_PHOTO_RESET:
                Admin.resetPhoto(player, msg.a());
                break;
            case ADMIN_NUMBER:
                Admin.number(player, msg.a(), msg.b());
                break;
            case ADMIN_SERVICE:
                Admin.saveService(player, msg.a(), msg.b());
                break;
            case ADMIN_SERVICE_DELETE:
                Admin.deleteService(player, msg.a());
                break;
            case ADMIN_STAFF_ADD:
                Admin.staff(player, msg.a(), msg.b(), true);
                break;
            case ADMIN_STAFF_REMOVE:
                Admin.staff(player, msg.a(), msg.b(), false);
                break;
            case RINGING:
                Calls.ringing(player, id(msg.a()));
                break;
            case SEND_PHOTO:
                Messaging.photo(player, msg.a(), msg.b());
                break;
            case CAMERA:
                Cameras.pose(player, id(msg.a()));
                break;
            case SHUTTER:
                Cameras.shutter(player, "1".equals(msg.a()));
                break;
            case VIDEO:
                Videos.mode(player, id(msg.a()));
                break;
            case REACT:
                Videos.react(player, id(msg.a()));
                break;
            case REACT_MSG:
                Messaging.react(player, msg.a(), msg.b());
                break;
            case LIVE_START:
                Live.start(player, msg.a(), id(msg.b()));
                break;
            case LIVE_STOP:
                Live.stop(player);
                break;
            case LIVE_WATCH:
                Live.watch(player, msg.a(), id(msg.b()));
                break;
            case LIVE_UNWATCH:
                Live.unwatch(player);
                break;
            case WEATHER:
                Weather.send(player);
                break;
            case PINS:
                MapPins.send(player);
                break;
            case APP_RUN:
                ServerApps.run(player, id(msg.a()), id(msg.b()));
                break;
            case APP_DELETE:
                ServerApps.delete(player, id(msg.a()));
                break;
            case GAMES:
                Games.list(player);
                break;
            case GAME_INVITE:
                Games.invite(player, msg.a(), id(msg.b()));
                break;
            case GAME_ACCEPT:
                Games.accept(player, id(msg.a()));
                break;
            case GAME_DECLINE:
                Games.decline(player, id(msg.a()));
                break;
            case GAME_MOVE:
                Games.move(player, id(msg.a()), id(msg.b()));
        }
    }

    static int id(String raw) {
        try {
            return Integer.parseInt(raw.trim());
        } catch (NumberFormatException var2) {
            return -1;
        }
    }

    private static void hide(ServerPlayer player, boolean on) {
        PhoneData.get(player.level().getServer()).setHidden(player.getUUID(), on);
        sync(player);
    }

    public static boolean lacksPhone(ServerPlayer player) {
        return (Boolean)PhoneConfig.NEED_PHONE.get() && !player.getInventory().contains(ModItems.PHONES);
    }

    static boolean reveal(PhoneData.Profile viewer, boolean directory, String number) {
        return directory || viewer.contacts.containsKey(number);
    }

    public static void hello(ServerPlayer player) {
        PhoneData.Profile me = PhoneData.get(player.level().getServer()).join(player);
        List<HelloPacket.Service> services = new ArrayList<>();

        for (Services.Service s : Services.all()) {
            services.add(new HelloPacket.Service(s.number(), s.name(), Services.onDuty(player, s)));
        }

        Net.toPlayer(
            player,
            new HelloPacket(
                me.number,
                (Boolean)PhoneConfig.NEED_PHONE.get(),
                (Boolean)PhoneConfig.DIRECTORY.get(),
                Voice.installed(),
                Voicemails.enabled(),
                services,
                Notes.enabled() ? (Integer)PhoneConfig.NOTE_SECONDS.get() : 0,
                (Integer)PhoneConfig.GROUP_SIZE.get(),
                (Boolean)PhoneConfig.PLACES.get(),
                Bird.enabled(),
                Images.enabled(),
                (Integer)PhoneConfig.IMAGE_KB.get(),
                Admin.allowed(player),
                Videos.enabled(),
                (Integer)PhoneConfig.VIDEO_FPS.get(),
                (Integer)PhoneConfig.VIDEO_KB.get(),
                Games.enabled()
            )
        );
        ServerApps.send(player);
    }

    public static void sync(ServerPlayer player) {
        PhoneData data = PhoneData.get(player.level().getServer());
        PhoneData.Profile me = data.join(player);
        boolean dir = (Boolean)PhoneConfig.DIRECTORY.get();
        List<SyncPacket.Contact> contacts = new ArrayList<>();
        me.contacts.forEach((number, name) -> contacts.add(new SyncPacket.Contact(number, name, data.owner(number))));
        List<SyncPacket.Recent> recents = new ArrayList<>();

        for (PhoneData.CallLog log : me.calls) {
            recents.add(recent(data, me, dir, log));
        }

        List<SyncPacket.Person> people = new ArrayList<>();
        if (dir) {
            for (ServerPlayer other : player.level().getServer().getPlayerList().getPlayers()) {
                if (other != player) {
                    people.add(new SyncPacket.Person(other.getGameProfile().name(), data.join(other).number, other.getUUID()));
                }
            }

            people.sort(Comparator.comparing(p -> p.name().toLowerCase()));
        }

        List<SyncPacket.Voicemail> voicemails = new ArrayList<>();

        for (PhoneData.Voicemail vm : me.voicemails) {
            voicemails.add(Voicemails.entry(data, me, vm));
        }

        Net.toPlayer(
            player,
            new SyncPacket(
                contacts,
                new ArrayList<>(me.blocked),
                Messaging.convos(data, me, dir),
                recents,
                people,
                me.missed,
                me.hidden,
                voicemails,
                new ArrayList<>(me.favorites),
                me.photo,
                Bird.card(data, data.accountOf(me.id)),
                Bird.enabled() ? data.unseenPosts(me.id) : 0
            )
        );
    }

    private static SyncPacket.Recent recent(PhoneData data, PhoneData.Profile me, boolean dir, PhoneData.CallLog log) {
        if (log.hidden()) {
            return new SyncPacket.Recent("", null, null, log.kind(), log.time(), log.seconds());
        } else if (log.number().startsWith("g")) {
            PhoneData.Chat chat = data.group(id(log.number().substring(1)));
            return new SyncPacket.Recent(log.number(), chat != null ? chat.name : null, null, log.kind(), log.time(), log.seconds());
        } else {
            Services.Service service = Services.find(log.number());
            if (service != null) {
                return new SyncPacket.Recent(service.number(), service.name(), null, log.kind(), log.time(), log.seconds());
            } else {
                String now = data.numberOf(log.other());
                String number = now.isEmpty() ? log.number() : now;
                return new SyncPacket.Recent(
                    number, dir ? data.nameOf(log.other()) : null, reveal(me, dir, number) ? log.other() : null, log.kind(), log.time(), log.seconds()
                );
            }
        }
    }

    static void log(MinecraftServer server, UUID owner, UUID other, String number, int kind, int seconds, boolean hidden) {
        PhoneData data = PhoneData.get(server);
        data.log(owner, other, number, kind, seconds, hidden);
        ServerPlayer player = server.getPlayerList().getPlayer(owner);
        if (player != null) {
            PhoneData.Profile me = data.profile(owner);
            Net.toPlayer(player, new RecentPacket(recent(data, me, (Boolean)PhoneConfig.DIRECTORY.get(), me.calls.peekFirst())));
        }
    }

    private static void saveContact(ServerPlayer player, String raw, String name) {
        String number = Numbers.clean(raw);
        if (!Numbers.valid(number)) {
            notice(player, "isaacphone.notice.bad_number");
        } else {
            PhoneData data = PhoneData.get(player.level().getServer());
            PhoneData.Profile me = data.profile(player.getUUID());
            if (!me.contacts.containsKey(number) && me.contacts.size() >= 300) {
                notice(player, "isaacphone.notice.full");
            } else {
                String clean = tidy(name, 32);
                data.saveContact(player.getUUID(), number, clean.isEmpty() ? Numbers.pretty(number) : clean);
                sync(player);
                Calls.resend(player);
            }
        }
    }

    private static void deleteContact(ServerPlayer player, String raw) {
        PhoneData.get(player.level().getServer()).removeContact(player.getUUID(), Numbers.clean(raw));
        sync(player);
        Calls.resend(player);
    }

    private static void block(ServerPlayer player, String raw, boolean on) {
        String number = Numbers.clean(raw);
        if (Numbers.valid(number)) {
            PhoneData.get(player.level().getServer()).setBlocked(player.getUUID(), number, on);
            sync(player);
            notice(player, on ? "isaacphone.notice.blocked" : "isaacphone.notice.unblocked");
        }
    }

    private static void favorite(ServerPlayer player, String raw, boolean on) {
        String number = Numbers.clean(raw);
        PhoneData data = PhoneData.get(player.level().getServer());
        if (!on || data.profile(player.getUUID()).contacts.containsKey(number)) {
            data.setFavorite(player.getUUID(), number, on);
            sync(player);
        }
    }

    static void notice(ServerPlayer player, String key) {
        Net.toPlayer(player, new NoticePacket(key));
    }

    static void notice(ServerPlayer player, String key, String arg) {
        Net.toPlayer(player, new NoticePacket(key, arg));
    }

    static boolean addContact(ServerPlayer player, String number, String name) {
        PhoneData data = PhoneData.get(player.level().getServer());
        PhoneData.Profile me = data.profile(player.getUUID());
        if (!me.contacts.containsKey(number) && me.contacts.size() < 300) {
            data.saveContact(player.getUUID(), number, tidy(name, 32));
            sync(player);
            Calls.resend(player);
            return true;
        } else {
            return false;
        }
    }

    static String tidy(String text, int max) {
        StringBuilder sb = new StringBuilder();
        boolean space = false;

        for (int i = 0; i < text.length() && sb.length() < max; i++) {
            char c = text.charAt(i);
            if (c != 167 && c != 127) {
                if (!Character.isWhitespace(c) && c >= ' ') {
                    if (space) {
                        sb.append(' ');
                        space = false;
                    }

                    sb.append(c);
                } else {
                    space = sb.length() > 0;
                }
            }
        }

        return sb.toString();
    }

    public static void forget(UUID id) {
        Messaging.forget(id);
    }

    private PhoneService() {
    }
}
