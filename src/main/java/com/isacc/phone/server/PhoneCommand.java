package com.isacc.phone.server;

import com.isacc.phone.Numbers;
import com.isacc.phone.PhoneConfig;
import com.isacc.phone.data.PhoneData;
import net.minecraft.server.players.NameAndId;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.GameProfileArgument;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.ClickEvent.Action;
import net.minecraft.server.level.ServerPlayer;

public final class PhoneCommand {
    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(
            (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(
                                                        "phone"
                                                    )
                                                    .then(Commands.literal("number").executes(ctx -> mine((CommandSourceStack)ctx.getSource()))))
                                                .then(
                                                    ((LiteralArgumentBuilder)Commands.literal("lookup").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS)))
                                                        .then(
                                                            Commands.argument("player", EntityArgument.player())
                                                                .executes(
                                                                    ctx -> lookup((CommandSourceStack)ctx.getSource(), EntityArgument.getPlayer(ctx, "player"))
                                                                )
                                                        )
                                                ))
                                            .then(
                                                ((LiteralArgumentBuilder)Commands.literal("setnumber").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS)))
                                                    .then(
                                                        Commands.argument("player", EntityArgument.player())
                                                            .then(
                                                                Commands.argument("number", StringArgumentType.word())
                                                                    .executes(
                                                                        ctx -> set(
                                                                            (CommandSourceStack)ctx.getSource(),
                                                                            EntityArgument.getPlayer(ctx, "player"),
                                                                            StringArgumentType.getString(ctx, "number")
                                                                        )
                                                                    )
                                                            )
                                                    )
                                            ))
                                        .then(
                                            ((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("reports").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS)))
                                                    .executes(ctx -> reports((CommandSourceStack)ctx.getSource())))
                                                .then(Commands.literal("clear").executes(ctx -> clearReports((CommandSourceStack)ctx.getSource())))
                                        ))
                                    .then(
                                        ((LiteralArgumentBuilder)Commands.literal("mute").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS)))
                                            .then(
                                                Commands.argument("player", GameProfileArgument.gameProfile())
                                                    .then(
                                                        Commands.argument("minutes", IntegerArgumentType.integer(1, 10080))
                                                            .executes(
                                                                ctx -> mute(
                                                                    (CommandSourceStack)ctx.getSource(),
                                                                    GameProfileArgument.getGameProfiles(ctx, "player"),
                                                                    IntegerArgumentType.getInteger(ctx, "minutes")
                                                                )
                                                            )
                                                    )
                                            )
                                    ))
                                .then(
                                    ((LiteralArgumentBuilder)Commands.literal("unmute").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS)))
                                        .then(
                                            Commands.argument("player", GameProfileArgument.gameProfile())
                                                .executes(ctx -> mute((CommandSourceStack)ctx.getSource(), GameProfileArgument.getGameProfiles(ctx, "player"), 0))
                                        )
                                ))
                            .then(
                                ((LiteralArgumentBuilder)Commands.literal("post").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS)))
                                    .then(
                                        Commands.literal("delete")
                                            .then(
                                                Commands.argument("id", IntegerArgumentType.integer(1))
                                                    .executes(ctx -> deletePost((CommandSourceStack)ctx.getSource(), IntegerArgumentType.getInteger(ctx, "id")))
                                            )
                                    )
                            ))
                        .then(
                            ((LiteralArgumentBuilder)Commands.literal("photo").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS)))
                                .then(
                                    Commands.literal("reset")
                                        .then(
                                            Commands.argument("player", GameProfileArgument.gameProfile())
                                                .executes(ctx -> resetPhoto((CommandSourceStack)ctx.getSource(), GameProfileArgument.getGameProfiles(ctx, "player")))
                                        )
                                )
                        ))
                    .then(
                        ((LiteralArgumentBuilder)Commands.literal("announce").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS)))
                            .then(
                                Commands.argument("message", StringArgumentType.greedyString())
                                    .executes(ctx -> announce((CommandSourceStack)ctx.getSource(), StringArgumentType.getString(ctx, "message")))
                            )
                    ))
                .then(
                    ((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("admin").requires(Commands.hasPermission(Commands.LEVEL_ADMINS)))
                                .then(Commands.literal("list").executes(ctx -> admins((CommandSourceStack)ctx.getSource()))))
                            .then(
                                Commands.literal("add")
                                    .then(
                                        Commands.argument("player", GameProfileArgument.gameProfile())
                                            .executes(ctx -> addAdmins((CommandSourceStack)ctx.getSource(), GameProfileArgument.getGameProfiles(ctx, "player")))
                                    )
                            ))
                        .then(
                            Commands.literal("remove")
                                .then(
                                    Commands.argument("name", StringArgumentType.word())
                                        .executes(ctx -> removeAdmin((CommandSourceStack)ctx.getSource(), StringArgumentType.getString(ctx, "name")))
                                )
                        )
                )
        );
    }

    private static int announce(CommandSourceStack source, String message) {
        if (!News.post(source.getServer(), "", message)) {
            return 0;
        } else {
            source.sendSuccess(() -> Component.translatable("isaacphone.command.announced"), true);
            return 1;
        }
    }

    private static int admins(CommandSourceStack source) {
        List<? extends String> list = (List<? extends String>)PhoneConfig.ADMINS.get();
        source.sendSuccess(
            () -> list.isEmpty()
                ? Component.translatable("isaacphone.command.admins.none")
                : Component.translatable("isaacphone.command.admins", new Object[]{String.join(", ", list)}),
            false
        );
        return list.size();
    }

    private static int addAdmins(CommandSourceStack source, Collection<NameAndId> targets) {
        List<String> list = new ArrayList<>((Collection<? extends String>)PhoneConfig.ADMINS.get());

        for (NameAndId profile : targets) {
            if (!Admin.listed(profile.name(), profile.id())) {
                list.add(profile.name());
                source.sendSuccess(() -> Component.translatable("isaacphone.command.admin_added", new Object[]{profile.name()}), true);
            }
        }

        PhoneConfig.ADMINS.set(list);
        Admin.touch();
        Admin.refresh(source.getServer(), false);
        return targets.size();
    }

    private static int removeAdmin(CommandSourceStack source, String name) {
        List<String> list = new ArrayList<>((Collection<? extends String>)PhoneConfig.ADMINS.get());
        if (!list.removeIf(s -> s.trim().equalsIgnoreCase(name))) {
            source.sendFailure(Component.translatable("isaacphone.command.admin_missing", new Object[]{name}));
            return 0;
        } else {
            PhoneConfig.ADMINS.set(list);
            Admin.touch();
            Admin.refresh(source.getServer(), false);
            source.sendSuccess(() -> Component.translatable("isaacphone.command.admin_removed", new Object[]{name}), true);
            return 1;
        }
    }

    private static int deletePost(CommandSourceStack source, int id) {
        if (!Bird.remove(source.getServer(), id)) {
            source.sendFailure(Component.translatable("isaacphone.command.post_missing", new Object[]{id}));
            return 0;
        } else {
            source.sendSuccess(() -> Component.translatable("isaacphone.command.post_deleted", new Object[]{id}), true);
            return 1;
        }
    }

    private static int resetPhoto(CommandSourceStack source, Collection<NameAndId> targets) {
        for (NameAndId profile : targets) {
            Images.clearPhoto(source.getServer(), profile.id());
            Images.clearFace(source.getServer(), profile.id());
            Bird.clearPhoto(source.getServer(), profile.id());
            source.sendSuccess(() -> Component.translatable("isaacphone.command.photo_reset", new Object[]{profile.name()}), true);
        }

        return targets.size();
    }

    private static int mine(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        String number = PhoneData.get(source.getServer()).join(player).number;
        source.sendSuccess(() -> Component.translatable("isaacphone.command.number", new Object[]{Numbers.pretty(number)}), false);
        return 1;
    }

    private static int lookup(CommandSourceStack source, ServerPlayer target) {
        String number = PhoneData.get(source.getServer()).join(target).number;
        source.sendSuccess(() -> Component.translatable("isaacphone.command.lookup", new Object[]{target.getDisplayName(), Numbers.pretty(number)}), false);
        return 1;
    }

    private static int set(CommandSourceStack source, ServerPlayer target, String raw) {
        String number = Numbers.clean(raw);
        if (!Numbers.valid(number) || number.length() != raw.replace("-", "").length()) {
            source.sendFailure(Component.translatable("isaacphone.command.invalid"));
            return 0;
        } else if (Services.find(number) != null) {
            source.sendFailure(Component.translatable("isaacphone.command.service"));
            return 0;
        } else if (!PhoneData.get(source.getServer()).setNumber(target.getUUID(), number)) {
            source.sendFailure(Component.translatable("isaacphone.command.taken"));
            return 0;
        } else {
            PhoneService.hello(target);
            source.sendSuccess(() -> Component.translatable("isaacphone.command.set", new Object[]{target.getDisplayName(), Numbers.pretty(number)}), true);
            return 1;
        }
    }

    private static int reports(CommandSourceStack source) {
        PhoneData data = PhoneData.get(source.getServer());
        List<PhoneData.Report> list = data.reports();
        if (list.isEmpty()) {
            source.sendSuccess(() -> Component.translatable("isaacphone.command.reports.none"), false);
            return 0;
        } else {
            long now = System.currentTimeMillis();

            for (int i = list.size() - 1; i >= Math.max(0, list.size() - 10); i--) {
                PhoneData.Report r = list.get(i);
                String sender = data.nameOf(r.sender());
                MutableComponent line = Component.translatable(
                    "isaacphone.command.reports.line", new Object[]{r.id(), ago(now - r.time()), data.nameOf(r.reporter()), sender, r.text()}
                );
                String command = "/phone mute " + sender + " 60";
                line.withStyle(
                    style -> style.withClickEvent(new ClickEvent.SuggestCommand(command))
                        .withHoverEvent(new HoverEvent.ShowText(Component.literal(command)))
                );
                source.sendSuccess(() -> line, false);
            }

            return list.size();
        }
    }

    private static String ago(long millis) {
        long minutes = millis / 60000L;
        if (minutes < 60L) {
            return minutes + "m";
        } else {
            long hours = minutes / 60L;
            return hours < 48L ? hours + "h" : hours / 24L + "d";
        }
    }

    private static int clearReports(CommandSourceStack source) {
        PhoneData.get(source.getServer()).clearReports();
        source.sendSuccess(() -> Component.translatable("isaacphone.command.reports.cleared"), true);
        return 1;
    }

    private static int mute(CommandSourceStack source, Collection<NameAndId> targets, int minutes) {
        PhoneData data = PhoneData.get(source.getServer());
        long until = minutes > 0 ? System.currentTimeMillis() + minutes * 60000L : 0L;

        for (NameAndId profile : targets) {
            data.mute(profile.id(), until);
            String name = profile.name();
            source.sendSuccess(
                () -> minutes > 0
                    ? Component.translatable("isaacphone.command.muted", new Object[]{name, minutes})
                    : Component.translatable("isaacphone.command.unmuted", new Object[]{name}),
                true
            );
        }

        return targets.size();
    }

    private PhoneCommand() {
    }
}
