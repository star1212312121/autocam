package com.seaz.autocam;

import com.seaz.wdmlib.WdmLib;
import net.minecraft.world.entity.player.Player;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

public final class CamCommand {
    private CamCommand() {}

    public static LiteralArgumentBuilder<CommandSourceStack> build() {
        return Commands.literal("autocam").requires(s -> WdmLib.hasPermissions(s, 2))
                .then(Commands.literal("on").executes(CamCommand::on))
                .then(Commands.literal("off").executes(CamCommand::off))
                .then(Commands.literal("status").executes(CamCommand::status))
                .then(Commands.literal("pin")
                        .then(Commands.argument("player", EntityArgument.player())
                                .executes(CamCommand::pin)))
                .then(Commands.literal("release").executes(CamCommand::release))
                .then(Commands.literal("reload").executes(CamCommand::reload))
                .then(Commands.literal("style")
                        .then(Commands.literal("action").executes(c -> style(c, "action")))
                        .then(Commands.literal("broadcast").executes(c -> style(c, "broadcast")))
                        .then(Commands.literal("tower").executes(c -> style(c, "tower"))))
                .then(Commands.literal("preview")
                        .then(Commands.literal("stop").executes(CamCommand::previewStop))
                        .then(Commands.argument("target", EntityArgument.entity())
                                .executes(c -> preview(c, Cam.styleFlag()))
                                .then(Commands.literal("hero").executes(c -> preview(c, Net.HERO)))
                                .then(Commands.literal("tower").executes(c -> preview(c, Net.TOWER)))
                                .then(Commands.literal("action").executes(c -> preview(c, Net.ACTION)))
                                .then(Commands.literal("broadcast").executes(c -> preview(c, 0)))
                                .then(Commands.literal("big").executes(c -> preview(c, Net.BIG | Cam.styleFlag())))
                                .then(Commands.literal("overview").executes(CamCommand::previewOverview))));
    }

    private static ServerPlayer previewer(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        ServerPlayer sp = c.getSource().getPlayerOrException();
        if (!Net.CLIENTS.contains(sp.getUUID())) {
            throw new SimpleCommandExceptionType(Component.literal("Your game does not have the autocam mod")).create();
        }
        return sp;
    }

    private static int preview(CommandContext<CommandSourceStack> c, int flags) throws CommandSyntaxException {
        ServerPlayer sp = previewer(c);
        if (!sp.isSpectator()) {
            throw new SimpleCommandExceptionType(Component.literal("Switch to spectator first")).create();
        }
        Net.send(sp, EntityArgument.getEntity(c, "target").getId(), flags);
        return 1;
    }

    private static int previewOverview(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        ServerPlayer sp = previewer(c);
        if (!sp.isSpectator()) {
            throw new SimpleCommandExceptionType(Component.literal("Switch to spectator first")).create();
        }
        if (Net.version(sp.getUUID()) < 2) {
            throw new SimpleCommandExceptionType(Component.literal("Your autocam mod is older than 1.3.0")).create();
        }
        net.minecraft.world.entity.Entity t = EntityArgument.getEntity(c, "target");
        Net.sendField(sp, t.getX(), t.getY(), t.getZ(), 24f);
        return 1;
    }

    private static int style(CommandContext<CommandSourceStack> c, String style) {
        Config.STYLE.set(style);
        Config.SPEC.save();
        c.getSource().sendSuccess(() -> Component.literal("Camera style: " + style).withStyle(ChatFormatting.GREEN), true);
        return 1;
    }

    private static int previewStop(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        Net.send(previewer(c), -1, 0);
        return 1;
    }

    private static int on(CommandContext<CommandSourceStack> c) {
        Config.ENABLED.set(true);
        Config.SPEC.save();
        c.getSource().sendSuccess(() -> Component.literal("Autocam ON").withStyle(ChatFormatting.GREEN), true);
        return 1;
    }

    private static int off(CommandContext<CommandSourceStack> c) {
        Config.ENABLED.set(false);
        Config.SPEC.save();
        c.getSource().sendSuccess(() -> Component.literal("Autocam OFF").withStyle(ChatFormatting.GREEN), true);
        return 1;
    }

    private static int status(CommandContext<CommandSourceStack> c) {
        String s = Cam.status(c.getSource().getServer());
        c.getSource().sendSuccess(() -> Component.literal(s).withStyle(ChatFormatting.AQUA), false);
        return 1;
    }

    private static int pin(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        ServerPlayer target = EntityArgument.getPlayer(c, "player");
        if (!Cam.pin(c.getSource().getServer(), target.getUUID())) {
            throw new SimpleCommandExceptionType(Component.literal("Player not online")).create();
        }
        c.getSource().sendSuccess(() -> Component.literal("Pinned to " + target.getGameProfile().name()).withStyle(ChatFormatting.GREEN), true);
        return 1;
    }

    private static int release(CommandContext<CommandSourceStack> c) {
        Cam.release();
        c.getSource().sendSuccess(() -> Component.literal("Camera released").withStyle(ChatFormatting.GREEN), true);
        return 1;
    }

    private static int reload(CommandContext<CommandSourceStack> c) {
        Cam.reload();
        c.getSource().sendSuccess(() -> Component.literal("Config reloaded").withStyle(ChatFormatting.GREEN), true);
        return 1;
    }
}
