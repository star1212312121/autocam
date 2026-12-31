package com.seaz.wdmlib.client.event;

import com.mojang.brigadier.CommandDispatcher;
import com.seaz.wdmlib.event.Event;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;

/** Commands the server never sees, see {@link com.seaz.wdmlib.client.ClientCommands}. */
public final class RegisterClientCommandsEvent extends Event {

    private final CommandDispatcher<CommandSourceStack> dispatcher;
    private final CommandBuildContext context;

    public RegisterClientCommandsEvent(CommandDispatcher<CommandSourceStack> dispatcher, CommandBuildContext context) {
        this.dispatcher = dispatcher;
        this.context = context;
    }

    public CommandDispatcher<CommandSourceStack> getDispatcher() {
        return dispatcher;
    }

    public CommandBuildContext getBuildContext() {
        return context;
    }
}
