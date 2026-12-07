package com.isacc.phone.client;

import com.isacc.phone.client.skin.Skins;
import com.isacc.phone.client.ui.PhoneScreen;
import com.isacc.phone.net.ActionPacket;
import java.io.IOException;
import java.nio.file.Path;
import net.minecraft.client.Minecraft;

public final class ChatPhotos {
    public static void send(PhoneScreen phone, String thread, Path path) {
        if (!PhoneClient.images) {
            phone.notice(Skins.current().tr("isaacphone.notice.images_off"));
        } else {
            phone.notice(Skins.current().tr("isaacphone.chat.photo_sending"));
            Photos.prepare(path, false, PhoneClient.imageKB * 1024).thenAccept(prepared -> Minecraft.getInstance().execute(() -> {
                if (prepared == null) {
                    phone.notice(Skins.current().tr("isaacphone.notice.image_open"));
                } else {
                    Uploads.send(prepared.bytes(), 4, id -> {
                        if (id <= 0) {
                            prepared.preview().close();
                        } else {
                            Pictures.keep(id, prepared.preview());
                            PhoneClient.act(ActionPacket.Op.SEND_PHOTO, thread, String.valueOf(id));
                            Tones.sent();
                        }
                    });
                }
            }));
        }
    }

    public static void save(int image) {
        Pictures.bytes(image, bytes -> {
            try {
                Gallery.write(bytes);
                PhoneClient.notice("isaacphone.viewer.saved");
            } catch (IOException var2) {
                PhoneClient.notice("isaacphone.notice.image_open");
            }
        });
    }

    private ChatPhotos() {
    }
}
