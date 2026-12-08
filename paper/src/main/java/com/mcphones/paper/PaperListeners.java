package com.mcphones.paper;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.EquipmentSlot;

public final class PaperListeners implements Listener {
    private final PaperPhoneService service;

    public PaperListeners(PaperPhoneService service) {
        this.service = service;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        service.onJoin(event.getPlayer());
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        service.onQuit(event.getPlayer());
    }

    @EventHandler
    public void onTrack(io.papermc.paper.event.player.PlayerTrackEntityEvent event) {
        if (event.getEntity() instanceof Player target) {
            // Wait a tick so the entity spawn reaches the client before the pose cue.
            org.bukkit.Bukkit.getScheduler().runTask(org.bukkit.plugin.java.JavaPlugin.getProvidingPlugin(PaperListeners.class), () -> {
                if (event.getPlayer().isOnline() && target.isOnline()) {
                    service.onTrack(event.getPlayer(), target);
                }
            });
        }
    }

    @EventHandler
    public void onBump(PlayerInteractEntityEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) {
            return;
        }
        if (event.getRightClicked() instanceof Player target) {
            Player me = event.getPlayer();
            if (PhoneItems.isPhone(me.getInventory().getItemInMainHand())) {
                service.onBump(me, target);
            }
        }
    }
}
