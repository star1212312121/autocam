package com.seaz.wdmlib.mixin;

import com.mojang.brigadier.ParseResults;
import com.seaz.wdmlib.event.CommandEvent;
import com.seaz.wdmlib.event.MinecraftForge;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Commands.class)
public abstract class CommandsMixin {

    @Inject(method = "performCommand", at = @At("HEAD"), cancellable = true)
    private void wdmlib$command(ParseResults<CommandSourceStack> command, String text, CallbackInfo callback) {
        if (MinecraftForge.EVENT_BUS.post(new CommandEvent(command))) {
            callback.cancel();
        }
    }
}
