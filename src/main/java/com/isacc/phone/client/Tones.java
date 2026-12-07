package com.isacc.phone.client;

import com.isacc.phone.client.skin.PhoneSounds;
import com.isacc.phone.client.skin.Skins;
import com.isacc.phone.net.ActionPacket;
import com.isacc.phone.server.Calls;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.EntityBoundSoundInstance;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class Tones {
    public static final int RINGTONES = 3;
    private static final List<Tones.Note> QUEUE = new ArrayList<>();
    private static long clock;
    private static long nextRing;
    private static long nextBack;
    @Nullable
    private static Entity from;
    @Nullable
    private static Vec3 spot;

    public static void tick() {
        clock++;
        Iterator<Tones.Note> it = QUEUE.iterator();

        while (it.hasNext()) {
            Tones.Note note = it.next();
            if (note.at() <= clock) {
                it.remove();
                if (note.from() == null || !note.from().isRemoved()) {
                    play(note.sound(), note.pitch(), note.volume(), note.from(), note.spot());
                }
            }
        }

        Calls.State state = PhoneClient.call.state();
        PhoneSounds sounds = sounds();
        if (state != Calls.State.INCOMING || PhoneClient.ringQuiet() || !PhoneClient.hasPhone()) {
            nextRing = clock;
        } else if (clock >= nextRing) {
            int tone = (Integer)ClientConfig.RINGTONE.get();
            sounds.ring(tone);
            PhoneClient.act(ActionPacket.Op.RINGING, String.valueOf(tone));
            nextRing = clock + sounds.ringPeriod();
        }

        if (state == Calls.State.OUTGOING) {
            if (clock >= nextBack) {
                sounds.ringback();
                nextBack = clock + sounds.ringbackPeriod();
            }
        } else {
            nextBack = clock + 14L;
        }
    }

    private static PhoneSounds sounds() {
        return Skins.current().sounds();
    }

    private static boolean quiet() {
        return (Boolean)ClientConfig.SILENT.get();
    }

    public static void ringtone(int which) {
        sounds().ring(which);
    }

    public static void ringFrom(int entity, int which) {
        Minecraft mc = Minecraft.getInstance();
        Entity phone = mc.level == null ? null : mc.level.getEntity(entity);
        if (phone != null) {
            from = phone == mc.player ? null : phone;

            try {
                sounds().ring(which);
            } finally {
                from = null;
            }
        }
    }

    public static void ringAt(BlockPos pos, int which) {
        spot = Vec3.atCenterOf(pos);

        try {
            sounds().ring(which);
        } finally {
            spot = null;
        }
    }

    public static void message() {
        if (!quiet() && !PhoneClient.dnd()) {
            sounds().message();
        }
    }

    public static void bubble() {
        if (!quiet()) {
            sounds().bubble();
        }
    }

    public static void sent() {
        if (!quiet()) {
            sounds().sent();
        }
    }

    public static void connected() {
        sounds().connected();
    }

    public static void ended() {
        QUEUE.removeIf(note -> note.from() == null);
        sounds().ended();
    }

    public static void beep() {
        sounds().beep();
    }

    public static void joined() {
        sounds().joined();
    }

    public static void left() {
        sounds().left();
    }

    public static void tap() {
        if (!quiet()) {
            sounds().tap();
        }
    }

    public static void shutter() {
        sounds().shutter();
    }

    public static void shutterFrom(Entity at) {
        if (at != Minecraft.getInstance().player) {
            from = at;

            try {
                sounds().shutter();
            } finally {
                from = null;
            }
        }
    }

    public static void countdown(int seconds) {
        sounds().countdown(seconds);
    }

    public static void cameraOpen() {
        if (!quiet()) {
            sounds().cameraOpen();
        }
    }

    public static void react() {
        if (!quiet()) {
            sounds().react();
        }
    }

    public static void key(int digit) {
        if (!quiet()) {
            sounds().key(digit);
        }
    }

    public static float semis(int semis) {
        return (float)Math.pow(2.0, semis / 12.0);
    }

    public static void melody(int[][] notes, SoundEvent sound, float volume) {
        for (int[] n : notes) {
            queue(n[0], sound, semis(n[1]), volume);
        }
    }

    public static void queue(int delay, SoundEvent sound, float pitch, float volume) {
        QUEUE.add(new Tones.Note(clock + delay, sound, pitch, volume, from, spot));
    }

    public static void play(SoundEvent sound, float pitch, float volume) {
        play(sound, pitch, volume, from, spot);
    }

    private static void play(SoundEvent sound, float pitch, float volume, @Nullable Entity at, @Nullable Vec3 where) {
        SoundInstance instance;
        if (at != null) {
            instance = new EntityBoundSoundInstance(sound, SoundSource.PLAYERS, volume, pitch, at, at.level().getRandom().nextLong());
        } else if (where != null) {
            instance = new SimpleSoundInstance(
                sound, SoundSource.PLAYERS, volume, pitch, RandomSource.create(), where.x, where.y, where.z
            );
        } else {
            instance = SimpleSoundInstance.forUI(sound, pitch, volume);
        }

        Minecraft.getInstance().getSoundManager().play(instance);
    }

    private Tones() {
    }

    private record Note(long at, SoundEvent sound, float pitch, float volume, @Nullable Entity from, @Nullable Vec3 spot) {
    }
}
