package com.isacc.phone.client.skin;

import com.isacc.phone.client.ui.PhoneScreen;
import net.minecraft.client.gui.GuiGraphics;

public interface Dialer {
    void render(GuiGraphics var1, PhoneScreen var2, PhoneSkin var3, Dialer.Dial var4, int var5, int var6, int var7, int var8);

    public interface Dial {
        String digits();

        void press(char var1);

        void erase();

        void call();
    }
}
