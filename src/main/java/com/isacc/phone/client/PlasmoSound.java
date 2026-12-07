package com.isacc.phone.client;

import java.util.Collections;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import org.lwjgl.openal.AL10;
import su.plo.voice.api.addon.AddonInitializer;
import su.plo.voice.api.addon.AddonLoaderScope;
import su.plo.voice.api.addon.InjectPlasmoVoice;
import su.plo.voice.api.addon.annotation.Addon;
import su.plo.voice.api.client.PlasmoVoiceClient;
import su.plo.voice.api.client.audio.device.source.AlSource;
import su.plo.voice.api.client.audio.source.ClientAudioSource;
import su.plo.voice.api.client.event.audio.device.source.AlSourceUpdateParamEvent;
import su.plo.voice.api.client.event.audio.source.AudioSourceInitializedEvent;
import su.plo.voice.api.client.event.audio.source.AudioSourceWriteEvent;
import su.plo.voice.api.event.EventSubscribe;
import su.plo.voice.proto.data.audio.line.SourceLine;
import su.plo.voice.proto.data.audio.source.DirectSourceInfo;
import su.plo.voice.proto.data.audio.source.SourceInfo;

@Addon(
    id = "pv-addon-isaacphone-sound",
    name = "Isaac Phone",
    version = "1.12.0",
    authors = {"RowletDev"},
    scope = AddonLoaderScope.CLIENT
)
public final class PlasmoSound implements AddonInitializer {
    private final Map<AlSource, Integer> kinds = Collections.synchronizedMap(new WeakHashMap<>());
    @InjectPlasmoVoice
    private PlasmoVoiceClient voice;

    public static void load() {
        PlasmoVoiceClient.getAddonsLoader().load(new PlasmoSound());
    }

    public void onAddonInitialize() {
    }

    public void onAddonShutdown() {
        this.kinds.clear();
    }

    @EventSubscribe
    public void onStart(AudioSourceInitializedEvent event) {
        this.remember(event.getSource());
    }

    @EventSubscribe
    public void onWrite(AudioSourceWriteEvent event) {
        int kind = this.remember(event.getSource());
        if (kind != 0) {
            SourceInfo info = event.getSource().getSourceInfo();
            UUID sender = info instanceof DirectSourceInfo direct && direct.getSender() != null ? direct.getSender().getId() : null;
            CallSound.shape(info.getId(), sender, event.getSamples(), event.getSource().getSource().getChannels(), kind);
        }
    }

    @EventSubscribe
    public void onParam(AlSourceUpdateParamEvent event) {
        if (event.getParam() == 4100 || event.getParam() == 514) {
            Integer kind = this.kinds.get(event.getSource());
            float[] at = kind == null ? null : CallSound.place(kind);
            if (at != null) {
                event.setCancelled(true);
                int source = (int)event.getSource().getPointer();
                AL10.alSourcei(source, 514, 1);
                AL10.alSource3f(source, 4100, at[0], at[1], at[2]);
            }
        }
    }

    private int remember(ClientAudioSource<?> source) {
        SourceInfo info = source.getSourceInfo();
        boolean ours = this.voice.getSourceLineManager().getLineByName("isaacphone").<UUID>map(SourceLine::getId).filter(info.getLineId()::equals).isPresent();
        if (!ours) {
            return 0;
        } else {
            int kind = info instanceof DirectSourceInfo direct ? (direct.getSender() != null ? 1 : 3) : 2;
            this.kinds.put(source.getSource(), kind);
            return kind;
        }
    }
}
