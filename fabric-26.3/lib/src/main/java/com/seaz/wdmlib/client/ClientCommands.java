package com.seaz.wdmlib.client;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.ParseResults;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import com.mojang.brigadier.tree.CommandNode;
import com.seaz.wdmlib.client.event.RegisterClientCommandsEvent;
import com.seaz.wdmlib.event.MinecraftForge;
import java.util.concurrent.CompletableFuture;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSource;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.server.permissions.PermissionSet;

/**
 * Client commands written for a CommandSourceStack, as Forge had them. They keep their own dispatcher; Fabric only
 * knows their first word and hands over the rest of the line.
 */
public final class ClientCommands {

    private static final String REST = "rest";

    private static CommandDispatcher<CommandSourceStack> own = new CommandDispatcher<>();

    private record Chat(FabricClientCommandSource source) implements CommandSource {

        @Override
        public void sendSystemMessage(Component text) {
            source.sendFeedback(text);
        }

        @Override
        public boolean acceptsSuccess() {
            return true;
        }

        @Override
        public boolean acceptsFailure() {
            return true;
        }

        @Override
        public boolean shouldInformAdmins() {
            return false;
        }
    }

    private ClientCommands() {
    }

    static void register() {
        ClientCommandRegistrationCallback.EVENT.register(ClientCommands::collect);
    }

    private static void collect(CommandDispatcher<FabricClientCommandSource> fabric, CommandBuildContext context) {
        own = new CommandDispatcher<>();
        MinecraftForge.EVENT_BUS.post(new RegisterClientCommandsEvent(own, context));

        for (CommandNode<CommandSourceStack> command : own.getRoot().getChildren()) {
            fabric.register(net.fabricmc.fabric.api.client.command.v2.ClientCommands.literal(command.getName())
                    .executes(ClientCommands::run)
                    .then(net.fabricmc.fabric.api.client.command.v2.ClientCommands
                            .argument(REST, StringArgumentType.greedyString())
                            .suggests(ClientCommands::suggest)
                            .executes(ClientCommands::run)));
        }
    }

    private static int run(CommandContext<FabricClientCommandSource> context) throws CommandSyntaxException {
        return own.execute(line(context.getInput()), stack(context.getSource()));
    }

    private static CompletableFuture<Suggestions> suggest(CommandContext<FabricClientCommandSource> context,
                                                          SuggestionsBuilder builder) {
        String line = line(builder.getInput());
        int moved = builder.getInput().length() - line.length();
        ParseResults<CommandSourceStack> parsed = own.parse(line, stack(context.getSource()));
        return own.getCompletionSuggestions(parsed).thenApply(found -> {
            SuggestionsBuilder here = found.getList().isEmpty() ? builder
                    : builder.createOffset(found.getRange().getStart() + moved);
            found.getList().forEach(one -> here.suggest(one.getText()));
            return here.build();
        });
    }

    private static String line(String input) {
        return input.startsWith("/") ? input.substring(1) : input;
    }

    private static CommandSourceStack stack(FabricClientCommandSource source) {
        LocalPlayer player = source.getPlayer();
        return new CommandSourceStack(new Chat(source), player.position(), player.getRotationVector(), null,
                PermissionSet.ALL_PERMISSIONS, player.getName(), null);
    }
}
