package com.isacc.phone.client.ui;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.components.MultiLineEditBox;
import net.minecraft.network.chat.Component;

final class BirdEditor {
    static MultiLineEditBox create(Font font, int x, int y, int w, int h, Component placeholder) {
        return MultiLineEditBox.builder()
            .setX(x)
            .setY(y)
            .setPlaceholder(placeholder)
            .setShowBackground(false)
            .setShowDecorations(false)
            .build(font, w, h, Component.empty());
    }

    private BirdEditor() {
    }
}
