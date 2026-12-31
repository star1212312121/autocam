package com.seaz.wdmlib.event;

import com.mojang.brigadier.ParseResults;
import net.minecraft.commands.CommandSourceStack;

/** A command was read and is about to run, whoever gave it. */
public final class CommandEvent extends Event {

    private final ParseResults<CommandSourceStack> parseResults;

    public CommandEvent(ParseResults<CommandSourceStack> parseResults) {
        this.parseResults = parseResults;
    }

    public ParseResults<CommandSourceStack> getParseResults() {
        return parseResults;
    }
}
