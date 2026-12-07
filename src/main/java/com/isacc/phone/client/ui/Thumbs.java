package com.isacc.phone.client.ui;

import com.isacc.phone.IsaacPhone;
import com.isacc.phone.client.Photos;
import com.isacc.phone.client.Pictures;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.Nullable;

final class Thumbs {
    private static int seq;
    private final Map<Path, Identifier> ready = new HashMap<>();
    private final Set<Path> loading = new HashSet<>();
    private boolean closed;

    @Nullable
    Pictures.Slot get(Path path) {
        Identifier found = this.ready.get(path);
        if (found != null) {
            return new Pictures.Slot(found, 96, 96);
        } else if (!this.closed && this.loading.add(path)) {
            Photos.thumbnail(path).thenAccept(image -> Minecraft.getInstance().execute(() -> {
                if (image != null) {
                    if (this.closed) {
                        image.close();
                    } else {
                        Identifier location = IsaacPhone.id("thumb/" + seq++);
                        Minecraft.getInstance().getTextureManager().register(location, new DynamicTexture(() -> "isaacphone_tex", image));
                        this.ready.put(path, location);
                    }
                }
            }));
            return null;
        } else {
            return null;
        }
    }

    void open() {
        this.closed = false;
    }

    void close() {
        this.closed = true;

        for (Identifier location : this.ready.values()) {
            Minecraft.getInstance().getTextureManager().release(location);
        }

        this.ready.clear();
        this.loading.clear();
    }

    void forget(Path path) {
        Identifier location = this.ready.remove(path);
        this.loading.remove(path);
        if (location != null) {
            Minecraft.getInstance().getTextureManager().release(location);
        }
    }
}
