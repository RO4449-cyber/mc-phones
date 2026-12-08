package com.mcphones.client.ui;

import com.mcphones.client.PhoneClient;
import com.mcphones.net.ActionPacket;
import com.mcphones.net.CallPacket;
import java.util.HashSet;
import java.util.Set;

public class AddCallPage extends PickPage {
    public AddCallPage(PhoneScreen phone) {
        super(phone, "mcphones.add.title", number -> PhoneClient.act(ActionPacket.Op.ADD, number));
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
