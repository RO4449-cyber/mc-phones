package com.isacc.phone.client.skin;

import com.isacc.phone.client.Tones;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;

public class NoteSounds implements PhoneSounds {
    private static final int[][] BELL = new int[][]{{0, 0}, {3, 4}, {6, 7}, {9, 12}, {15, 7}, {18, 12}};
    private static final int[][] CHIME = new int[][]{{0, 12}, {4, 7}, {8, 4}, {12, 0}, {20, 4}, {24, 7}};
    private static final int[][] RETRO = new int[][]{{0, 7}, {2, 12}, {4, 7}, {6, 12}, {8, 7}, {10, 12}, {18, 7}, {20, 12}, {22, 7}, {24, 12}};

    @Override
    public void ring(int which) {
        switch (which) {
            case 1:
                Tones.melody(CHIME, (SoundEvent)SoundEvents.NOTE_BLOCK_CHIME.value(), 0.7F);
                break;
            case 2:
                Tones.melody(RETRO, (SoundEvent)SoundEvents.NOTE_BLOCK_BIT.value(), 0.45F);
                break;
            default:
                Tones.melody(BELL, (SoundEvent)SoundEvents.NOTE_BLOCK_BELL.value(), 0.6F);
        }
    }

    @Override
    public int ringPeriod() {
        return 46;
    }

    @Override
    public void ringback() {
        Tones.queue(0, (SoundEvent)SoundEvents.NOTE_BLOCK_FLUTE.value(), Tones.semis(-2), 0.45F);
        Tones.queue(2, (SoundEvent)SoundEvents.NOTE_BLOCK_FLUTE.value(), Tones.semis(-2), 0.3F);
    }

    @Override
    public int ringbackPeriod() {
        return 60;
    }

    @Override
    public void message() {
        Tones.queue(0, (SoundEvent)SoundEvents.NOTE_BLOCK_CHIME.value(), Tones.semis(7), 0.6F);
        Tones.queue(3, (SoundEvent)SoundEvents.NOTE_BLOCK_CHIME.value(), Tones.semis(12), 0.6F);
    }

    @Override
    public void bubble() {
        Tones.queue(0, (SoundEvent)SoundEvents.NOTE_BLOCK_CHIME.value(), Tones.semis(9), 0.35F);
    }

    @Override
    public void sent() {
        Tones.queue(0, (SoundEvent)SoundEvents.NOTE_BLOCK_XYLOPHONE.value(), Tones.semis(10), 0.3F);
    }

    @Override
    public void connected() {
        Tones.queue(0, (SoundEvent)SoundEvents.NOTE_BLOCK_CHIME.value(), Tones.semis(5), 0.5F);
        Tones.queue(3, (SoundEvent)SoundEvents.NOTE_BLOCK_CHIME.value(), Tones.semis(9), 0.5F);
    }

    @Override
    public void ended() {
        Tones.queue(0, (SoundEvent)SoundEvents.NOTE_BLOCK_BIT.value(), Tones.semis(5), 0.35F);
        Tones.queue(4, (SoundEvent)SoundEvents.NOTE_BLOCK_BIT.value(), Tones.semis(0), 0.35F);
        Tones.queue(8, (SoundEvent)SoundEvents.NOTE_BLOCK_BIT.value(), Tones.semis(-3), 0.35F);
    }

    @Override
    public void tap() {
        Tones.play((SoundEvent)SoundEvents.NOTE_BLOCK_HAT.value(), Tones.semis(12), 0.2F);
    }

    @Override
    public void key(int digit) {
        Tones.play((SoundEvent)SoundEvents.NOTE_BLOCK_BIT.value(), Tones.semis(digit - 2), 0.25F);
    }
}
