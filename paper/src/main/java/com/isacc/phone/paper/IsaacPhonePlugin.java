package com.isacc.phone.paper;

import org.bukkit.Bukkit;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

public final class IsaacPhonePlugin extends JavaPlugin {
    private PaperConfig config;
    private PhoneStore store;
    private PaperVoice voice;
    private PaperPhoneService service;
    private PaperNet net;

    @Override
    public void onEnable() {
        this.config = new PaperConfig(this);
        this.store = new PhoneStore(this);
        this.voice = new PaperVoice(this);
        this.service = new PaperPhoneService(this, this.config, this.store, this.voice);
        this.net = new PaperNet(this, this.service);
        this.service.setNet(this.net);

        this.net.register();
        this.voice.tryHook();
        PhoneItems.registerRecipe();

        Bukkit.getPluginManager().registerEvents(new PaperListeners(this.service), this);

        PluginCommand cmd = getCommand("phone");
        if (cmd != null) {
            PaperCommand executor = new PaperCommand(this.config, this.store, this.service);
            cmd.setExecutor(executor);
            cmd.setTabCompleter(executor);
        }

        Bukkit.getScheduler().runTaskTimer(this, this.service::tick, 1L, 1L);
        getLogger().info("IsaacPhone Paper 1.21.11+ enabled (requirePhoneItem=" + this.config.requirePhoneItem() + ")");
    }

    @Override
    public void onDisable() {
        if (this.service != null) {
            this.service.shutdown();
        }
        if (this.net != null) {
            this.net.unregister();
        }
    }
}
