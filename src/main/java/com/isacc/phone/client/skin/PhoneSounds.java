package com.isacc.phone.client.skin;

import com.isacc.phone.client.Tones;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;

public interface PhoneSounds {
    void ring(int var1);

    int ringPeriod();

    void ringback();

    int ringbackPeriod();

    void message();

    void bubble();

    void sent();

    void connected();

    void ended();

    void tap();

    void key(int var1);

    default void beep() {
        Tones.queue(0, (SoundEvent)SoundEvents.NOTE_BLOCK_BIT.value(), Tones.semis(12), 0.4F);
    }

    default void joined() {
        Tones.queue(0, (SoundEvent)SoundEvents.NOTE_BLOCK_PLING.value(), Tones.semis(0), 0.35F);
        Tones.queue(3, (SoundEvent)SoundEvents.NOTE_BLOCK_PLING.value(), Tones.semis(7), 0.35F);
    }

    default void left() {
        Tones.queue(0, (SoundEvent)SoundEvents.NOTE_BLOCK_PLING.value(), Tones.semis(7), 0.35F);
        Tones.queue(3, (SoundEvent)SoundEvents.NOTE_BLOCK_PLING.value(), Tones.semis(0), 0.35F);
    }

    default void shutter() {
        Tones.queue(0, (SoundEvent)SoundEvents.NOTE_BLOCK_HAT.value(), 1.9F, 0.55F);
        Tones.queue(0, (SoundEvent)SoundEvents.UI_BUTTON_CLICK.value(), 1.7F, 0.3F);
        Tones.queue(2, (SoundEvent)SoundEvents.NOTE_BLOCK_HAT.value(), 1.45F, 0.45F);
    }

    default void countdown(int seconds) {
        Tones.queue(0, (SoundEvent)SoundEvents.NOTE_BLOCK_BIT.value(), Tones.semis(seconds <= 1 ? 19 : 12), 0.3F);
    }

    default void cameraOpen() {
        Tones.queue(0, (SoundEvent)SoundEvents.NOTE_BLOCK_HAT.value(), 1.3F, 0.25F);
    }

    default void react() {
        Tones.queue(0, (SoundEvent)SoundEvents.NOTE_BLOCK_CHIME.value(), Tones.semis(7), 0.3F);
        Tones.queue(2, (SoundEvent)SoundEvents.NOTE_BLOCK_CHIME.value(), Tones.semis(12), 0.25F);
    }

    default String ringtoneKey(int which) {
        return "isaacphone.ringtone." + which;
    }
}
