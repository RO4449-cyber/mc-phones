package com.isacc.phone.client;

import com.isacc.phone.item.ModItems;
import com.isacc.phone.net.LinePacket;
import com.isacc.phone.voice.Handset;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.HumanoidArm;
import org.jetbrains.annotations.Nullable;

public final class CallSound {
    private static final long IDLE_MS = 30000L;
    private static final Map<Object, CallSound.Line> LINES = new ConcurrentHashMap<>();
    private static final Map<UUID, Float> LEVELS = new ConcurrentHashMap<>();
    private static volatile boolean on = true;
    private static volatile boolean loud;
    private static volatile float[] ear = aim(0.87F, 0.02F, -0.5F);
    private static volatile float[] hand = aim(0.3F, -0.55F, -0.78F);
    private static volatile float[] screen = aim(0.18F, -0.4F, -0.9F);

    public static void tick() {
        on = (Boolean)ClientConfig.REALISTIC.get();
        loud = PhoneClient.call.speaker();
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null) {
            boolean main = player.getMainHandItem().is(ModItems.PHONES);
            boolean off = player.getOffhandItem().is(ModItems.PHONES);
            HumanoidArm arm = off && !main ? player.getMainArm().getOpposite() : player.getMainArm();
            float side = arm == HumanoidArm.RIGHT ? 1.0F : -1.0F;
            ear = aim(side * 0.87F, 0.02F, -0.5F);
            hand = !main && !off ? aim(side * 0.3F, -0.95F, -0.08F) : aim(side * 0.3F, -0.55F, -0.78F);
            screen = aim(side * 0.18F, -0.4F, -0.9F);
            long now = System.currentTimeMillis();
            LINES.values().removeIf(line -> now - line.used > 30000L);
        }
    }

    public static void levels(List<LinePacket.Level> list) {
        for (LinePacket.Level l : list) {
            LEVELS.put(l.key(), l.level());
        }
    }

    public static void forget() {
        LEVELS.clear();
    }

    public static boolean shape(Object stream, @Nullable UUID key, short[] pcm, int channels, int kind) {
        float target = kind == 1 && key != null ? LEVELS.getOrDefault(key, 1.0F) : 1.0F;
        int preset = kind == 1 && !loud ? 0 : 1;
        CallSound.Line line = LINES.compute(
            stream,
            (k, old) -> old == null ? new CallSound.Line(preset, target) : (old.handset.preset() != preset ? new CallSound.Line(preset, old.level) : old)
        );
        line.used = System.currentTimeMillis();
        if (on) {
            line.handset.process(pcm, channels);
        }

        float from = line.level;
        line.level = target;
        if (from >= 1.0F && target >= 1.0F) {
            return on;
        } else {
            for (int i = 0; i < pcm.length; i++) {
                pcm[i] = (short)Math.round(pcm[i] * (from + (target - from) * (i + 1) / pcm.length));
            }

            return true;
        }
    }

    @Nullable
    public static float[] place(int kind) {
        if (!on) {
            return null;
        } else if (kind == 3) {
            return screen;
        } else if (kind != 1) {
            return null;
        } else {
            return loud ? hand : ear;
        }
    }

    public static void reset() {
        LINES.clear();
    }

    private static float[] aim(float x, float y, float z) {
        float length = (float)Math.sqrt(x * x + y * y + z * z);
        return new float[]{x / length, y / length, z / length};
    }

    private CallSound() {
    }

    private static final class Line {
        private final Handset handset;
        private float level;
        private volatile long used = System.currentTimeMillis();

        private Line(int preset, float level) {
            this.handset = new Handset(preset);
            this.level = level;
        }
    }
}
