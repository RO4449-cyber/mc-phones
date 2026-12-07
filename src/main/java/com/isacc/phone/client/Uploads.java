package com.isacc.phone.client;

import com.isacc.phone.net.Net;
import com.isacc.phone.net.UploadPacket;
import com.isacc.phone.net.UploadedPacket;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.function.IntConsumer;

public final class Uploads {
    private static final Map<Integer, IntConsumer> WAITING = new HashMap<>();
    private static int token;

    public static void send(byte[] data, int purpose, IntConsumer done) {
        if (data.length == 0) {
            done.accept(0);
        } else {
            int id = ++token;
            WAITING.put(id, done);
            int parts = (data.length + 30000 - 1) / 30000;

            for (int i = 0; i < parts; i++) {
                int from = i * 30000;
                Net.toServer(new UploadPacket(id, i, parts, purpose, Arrays.copyOfRange(data, from, Math.min(data.length, from + 30000))));
            }
        }
    }

    public static void done(UploadedPacket msg) {
        IntConsumer callback = WAITING.remove(msg.token());
        if (callback != null) {
            callback.accept(msg.image());
        }
    }

    public static void reset() {
        WAITING.clear();
    }

    private Uploads() {
    }
}
