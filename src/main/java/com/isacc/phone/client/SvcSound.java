package com.isacc.phone.client;

import com.isacc.phone.voice.SimpleVoice;
import de.maxhenkel.voicechat.api.events.ClientReceiveSoundEvent;
import de.maxhenkel.voicechat.api.events.OpenALSoundEvent;
import org.lwjgl.openal.AL10;

public final class SvcSound {
    public static void heard(ClientReceiveSoundEvent event) {
        int kind = SimpleVoice.kind(event.getId());
        short[] audio = event.getRawAudio();
        if (kind != 0 && audio != null) {
            if (CallSound.shape(event.getId(), event.getId(), audio, 1, kind)) {
                event.setRawAudio(audio);
            }
        }
    }

    public static void placed(OpenALSoundEvent event) {
        if (event.getPosition() == null) {
            float[] at = CallSound.place(SimpleVoice.kind(event.getChannelId()));
            int source = event.getSource();
            if (at != null && AL10.alGetSourcei(source, 514) == 1) {
                AL10.alSource3f(source, 4100, at[0], at[1], at[2]);
            }
        }
    }

    private SvcSound() {
    }
}
