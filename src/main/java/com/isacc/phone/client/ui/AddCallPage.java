package com.isacc.phone.client.ui;

import com.isacc.phone.client.PhoneClient;
import com.isacc.phone.net.ActionPacket;
import com.isacc.phone.net.CallPacket;
import java.util.HashSet;
import java.util.Set;

public class AddCallPage extends PickPage {
    public AddCallPage(PhoneScreen phone) {
        super(phone, "isaacphone.add.title", number -> PhoneClient.act(ActionPacket.Op.ADD, number));
    }

    @Override
    protected Set<String> taken() {
        Set<String> taken = new HashSet<>();
        taken.add(PhoneClient.number);

        for (CallPacket.Member m : PhoneClient.call.members()) {
            taken.add(m.number());
        }

        return taken;
    }

    @Override
    protected void tick() {
        if (!PhoneClient.call.active() && this.phone.page() == this) {
            this.phone.back();
        }
    }
}
