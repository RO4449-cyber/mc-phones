package com.mcphones.paper;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

public final class PaperCommand implements CommandExecutor, TabCompleter {
    private final PaperConfig config;
    private final PhoneStore store;
    private final PaperPhoneService service;

    public PaperCommand(PaperConfig config, PhoneStore store, PaperPhoneService service) {
        this.config = config;
        this.store = store;
        this.service = service;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command cmd, @NotNull String label, @NotNull String[] args) {
        if (args.length == 0) {
            sender.sendMessage(Component.text("Usage: /phone <number|give|lookup|setnumber|announce|admin|reload>", NamedTextColor.YELLOW));
            return true;
        }
        String sub = args[0].toLowerCase(Locale.ROOT);
        switch (sub) {
            case "number" -> {
                if (sender instanceof Player p) {
                    PhoneStore.Profile prof = store.join(p);
                    p.sendMessage(Component.text("Your phone number is: " + prof.number, NamedTextColor.GREEN));
                } else {
                    sender.sendMessage(Component.text("Only players have a phone number.", NamedTextColor.RED));
                }
            }
            case "give" -> {
                if (!sender.hasPermission("mcphones.admin")) {
                    sender.sendMessage(Component.text("No permission.", NamedTextColor.RED));
                    return true;
                }
                Player target = args.length >= 2 ? Bukkit.getPlayerExact(args[1]) : (sender instanceof Player p ? p : null);
                if (target == null) {
                    sender.sendMessage(Component.text("Player not found.", NamedTextColor.RED));
                    return true;
                }
                // Drop the phone at the player's feet instead of losing it when the inventory is full.
                target.getInventory().addItem(PhoneItems.createPhone())
                    .values().forEach(left -> target.getWorld().dropItem(target.getLocation(), left));
                sender.sendMessage(Component.text("Gave a Phone to " + target.getName() + ".", NamedTextColor.GREEN));
            }
            case "lookup" -> {
                if (!sender.hasPermission("mcphones.admin") || args.length < 2) {
                    sender.sendMessage(Component.text("Usage: /phone lookup <player>", NamedTextColor.RED));
                    return true;
                }
                Player target = Bukkit.getPlayerExact(args[1]);
                if (target == null) {
                    sender.sendMessage(Component.text("Player not online.", NamedTextColor.RED));
                    return true;
                }
                PhoneStore.Profile prof = store.join(target);
                sender.sendMessage(Component.text(target.getName() + "'s number: " + prof.number, NamedTextColor.AQUA));
            }
            case "setnumber" -> {
                if (!sender.hasPermission("mcphones.admin") || args.length < 3) {
                    sender.sendMessage(Component.text("Usage: /phone setnumber <player> <number>", NamedTextColor.RED));
                    return true;
                }
                Player target = Bukkit.getPlayerExact(args[1]);
                if (target == null) {
                    sender.sendMessage(Component.text("Player not online.", NamedTextColor.RED));
                    return true;
                }
                store.join(target);
                if (store.setNumber(target.getUniqueId(), args[2])) {
                    service.sendHello(target);
                    service.sendSync(target);
                    sender.sendMessage(Component.text("Updated " + target.getName() + "'s number to " + store.numberOf(target.getUniqueId()), NamedTextColor.GREEN));
                } else {
                    sender.sendMessage(Component.text("Number invalid or already in use.", NamedTextColor.RED));
                }
            }
            case "announce" -> {
                if (!sender.hasPermission("mcphones.admin") || args.length < 2) {
                    sender.sendMessage(Component.text("Usage: /phone announce <message>", NamedTextColor.RED));
                    return true;
                }
                String msg = String.join(" ", Arrays.copyOfRange(args, 1, args.length));
                service.broadcastNews(sender.getName(), msg);
                sender.sendMessage(Component.text("Announcement sent.", NamedTextColor.GREEN));
            }
            case "admin" -> {
                if (!sender.hasPermission("mcphones.superadmin") || args.length < 2) {
                    sender.sendMessage(Component.text("Usage: /phone admin <list|add|remove> [player]", NamedTextColor.RED));
                    return true;
                }
                String act = args[1].toLowerCase(Locale.ROOT);
                List<String> admins = config.admins();
                if ("list".equals(act)) {
                    sender.sendMessage(Component.text("Phone Admins: " + (admins.isEmpty() ? "(none)" : String.join(", ", admins)), NamedTextColor.AQUA));
                } else if ("add".equals(act) && args.length >= 3) {
                    if (admins.stream().noneMatch(s -> s.equalsIgnoreCase(args[2]))) {
                        admins.add(args[2]);
                        config.setList("admins", admins);
                        service.broadcastHello();
                    }
                    sender.sendMessage(Component.text("Added " + args[2] + " as a Phone Admin.", NamedTextColor.GREEN));
                } else if ("remove".equals(act) && args.length >= 3) {
                    admins.removeIf(s -> s.equalsIgnoreCase(args[2]));
                    config.setList("admins", admins);
                    service.broadcastHello();
                    sender.sendMessage(Component.text("Removed " + args[2] + " from Phone Admins.", NamedTextColor.YELLOW));
                } else {
                    sender.sendMessage(Component.text("Usage: /phone admin <list|add|remove> [player]", NamedTextColor.RED));
                }
            }
            case "reload" -> {
                if (!sender.hasPermission("mcphones.admin")) {
                    sender.sendMessage(Component.text("No permission.", NamedTextColor.RED));
                    return true;
                }
                config.reload();
                service.broadcastHello();
                sender.sendMessage(Component.text("MC Phones config reloaded (requirePhoneItem=" + config.requirePhoneItem() + ").", NamedTextColor.GREEN));
            }
            default -> sender.sendMessage(Component.text("Unknown subcommand. Try /phone number, give, lookup, setnumber, announce, admin, reload", NamedTextColor.RED));
        }
        return true;
    }

    @Override
    public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command cmd, @NotNull String label, @NotNull String[] args) {
        if (args.length == 1) {
            return List.of("number", "give", "lookup", "setnumber", "announce", "admin", "reload");
        }
        if (args.length == 2 && "admin".equalsIgnoreCase(args[0])) {
            return List.of("list", "add", "remove");
        }
        if (args.length == 2 || (args.length == 3 && "admin".equalsIgnoreCase(args[0]))) {
            List<String> names = new ArrayList<>();
            for (Player p : Bukkit.getOnlinePlayers()) {
                names.add(p.getName());
            }
            return names;
        }
        return List.of();
    }
}
