package com.isacc.phone.client;

import com.isacc.phone.client.skin.Skins;
import com.isacc.phone.net.ActionPacket;
import com.isacc.phone.net.BirdPacket;
import com.isacc.phone.net.Net;
import java.util.ArrayList;
import java.util.List;
import org.jetbrains.annotations.Nullable;

public final class BirdClient {
    public static final List<BirdPacket.Post> feed = new ArrayList<>();
    public static final List<BirdPacket.Post> authored = new ArrayList<>();
    public static final List<BirdPacket.Post> thread = new ArrayList<>();
    public static boolean feedMore;
    public static boolean feedLoaded;
    public static boolean authorMore;
    public static boolean authorLoaded;
    public static boolean threadLoaded;
    public static boolean threadGone;
    public static boolean watching;
    public static int unseen;
    public static int fresh;
    @Nullable
    public static BirdPacket.Account me;
    @Nullable
    public static BirdPacket.Account author;
    public static int authorId;
    public static int threadId = -1;
    private static boolean loading;

    public static void received(BirdPacket msg) {
        switch (msg.mode()) {
            case 0:
                if (msg.context() == 0) {
                    feed.clear();
                    fresh = 0;
                }

                append(feed, msg.posts());
                feedMore = msg.more();
                feedLoaded = true;
                loading = false;
                break;
            case 1:
                if (msg.account() == null || msg.account().id() != authorId) {
                    return;
                }

                author = msg.account();
                if (msg.context() == 0) {
                    authored.clear();
                }

                append(authored, msg.posts());
                authorMore = msg.more();
                authorLoaded = true;
                loading = false;
                break;
            case 2:
                if (msg.context() != threadId) {
                    return;
                }

                thread.clear();
                thread.addAll(msg.posts());
                threadLoaded = true;
                threadGone = false;
                break;
            case 3:
                if (msg.posts().isEmpty()) {
                    return;
                }

                BirdPacket.Post post = msg.posts().get(0);
                if (feedLoaded && indexOf(feed, post.id()) < 0) {
                    feed.add(pins(), post);
                    if (!post.mine()) {
                        fresh++;
                    }
                }

                if (authorLoaded && post.account() == authorId && indexOf(authored, post.id()) < 0) {
                    authored.add(0, post);
                }

                if (!post.mine() && !watching) {
                    unseen = Math.min(99, unseen + 1);
                }

                if (watching) {
                    PhoneClient.act(ActionPacket.Op.BIRD_SEEN, String.valueOf(post.id()));
                }
                break;
            case 4:
                for (BirdPacket.Post postx : msg.posts()) {
                    int before = replies(postx.id());
                    int at = indexOf(feed, postx.id());
                    if (feedLoaded && (at < 0 ? postx.pinned() : feed.get(at).pinned() != postx.pinned())) {
                        repin(postx);
                    }

                    replace(feed, postx);
                    replace(authored, postx);
                    replace(thread, postx);
                    if (postx.id() == threadId && before >= 0 && before != postx.replies()) {
                        Net.toServer(ActionPacket.of(ActionPacket.Op.BIRD_THREAD, String.valueOf(threadId)));
                    }
                }
                break;
            case 5:
                feed.removeIf(p -> p.id() == msg.context());
                authored.removeIf(p -> p.id() == msg.context());
                thread.removeIf(p -> p.id() == msg.context());
                if (msg.context() == threadId) {
                    threadGone = true;
                }
                break;
            case 6:
                if (msg.posts().isEmpty() || !PhoneClient.hasPhone()) {
                    return;
                }

                BirdPacket.Post reply = msg.posts().get(0);
                Tones.message();
                if ((Boolean)ClientConfig.POPUPS.get() && !PhoneClient.dnd()) {
                    PhoneToast.bird(Skins.current().tr("isaacphone.bird.replied", reply.name()).getString(), reply.text(), reply.photo());
                }
                break;
            case 7:
                BirdPacket.Account who = msg.account();
                if (who == null) {
                    return;
                }

                if (me != null && me.id() == who.id()) {
                    me = who;
                }

                if (author != null && author.id() == who.id()) {
                    author = who;
                }

                restyle(feed, who);
                restyle(authored, who);
                restyle(thread, who);
        }
    }

    private static int pins() {
        int n = 0;

        while (n < feed.size() && feed.get(n).pinned()) {
            n++;
        }

        return n;
    }

    private static void repin(BirdPacket.Post post) {
        feed.removeIf(p -> p.id() == post.id());
        if (post.pinned()) {
            feed.add(0, post);
        } else {
            int at = pins();

            while (at < feed.size() && feed.get(at).id() > post.id()) {
                at++;
            }

            if (at < feed.size() || !feedMore) {
                feed.add(at, post);
            }
        }
    }

    private static void restyle(List<BirdPacket.Post> list, BirdPacket.Account who) {
        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).account() == who.id()) {
                list.set(i, list.get(i).as(who));
            }
        }
    }

    private static int replies(int id) {
        for (BirdPacket.Post p : thread) {
            if (p.id() == id) {
                return p.replies();
            }
        }

        return -1;
    }

    private static void append(List<BirdPacket.Post> list, List<BirdPacket.Post> page) {
        for (BirdPacket.Post post : page) {
            if (indexOf(list, post.id()) < 0) {
                list.add(post);
            }
        }
    }

    private static int indexOf(List<BirdPacket.Post> list, int id) {
        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).id() == id) {
                return i;
            }
        }

        return -1;
    }

    private static void replace(List<BirdPacket.Post> list, BirdPacket.Post post) {
        int at = indexOf(list, post.id());
        if (at >= 0) {
            list.set(at, post);
        }
    }

    public static void openFeed() {
        loading = true;
        unseen = 0;
        Net.toServer(ActionPacket.of(ActionPacket.Op.BIRD_FEED, ""));
    }

    public static void more() {
        if (!loading && feedMore && !feed.isEmpty()) {
            loading = true;
            Net.toServer(ActionPacket.of(ActionPacket.Op.BIRD_FEED, String.valueOf(feed.get(feed.size() - 1).id())));
        }
    }

    public static void openAuthor(int id) {
        authorId = id;
        if (author != null && author.id() != id) {
            author = null;
        }

        authored.clear();
        authorLoaded = false;
        authorMore = false;
        loading = true;
        Net.toServer(ActionPacket.of(ActionPacket.Op.BIRD_AUTHOR, String.valueOf(id)));
    }

    public static void moreAuthor() {
        if (!loading && authorMore && !authored.isEmpty()) {
            loading = true;
            Net.toServer(new ActionPacket(ActionPacket.Op.BIRD_AUTHOR, String.valueOf(authorId), String.valueOf(authored.get(authored.size() - 1).id())));
        }
    }

    public static void openThread(int id) {
        threadId = id;
        thread.clear();
        threadLoaded = false;
        threadGone = false;
        Net.toServer(ActionPacket.of(ActionPacket.Op.BIRD_THREAD, String.valueOf(id)));
    }

    public static void like(BirdPacket.Post post) {
        BirdPacket.Post flipped = post.liking(!post.liked());
        replace(feed, flipped);
        replace(authored, flipped);
        replace(thread, flipped);
        Net.toServer(ActionPacket.of(flipped.liked() ? ActionPacket.Op.BIRD_LIKE : ActionPacket.Op.BIRD_UNLIKE, String.valueOf(post.id())));
    }

    public static void reset() {
        feed.clear();
        authored.clear();
        thread.clear();
        feedLoaded = false;
        authorLoaded = false;
        threadLoaded = false;
        threadGone = false;
        watching = false;
        unseen = 0;
        fresh = 0;
        me = null;
        author = null;
        authorId = 0;
        threadId = -1;
        loading = false;
    }

    private BirdClient() {
    }
}
