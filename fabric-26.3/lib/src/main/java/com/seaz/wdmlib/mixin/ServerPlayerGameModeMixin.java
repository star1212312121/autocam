package com.seaz.wdmlib.mixin;

import com.seaz.wdmlib.event.MinecraftForge;
import com.seaz.wdmlib.event.PlayerEvent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerPlayerGameMode;
import net.minecraft.world.level.GameType;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ServerPlayerGameMode.class)
public abstract class ServerPlayerGameModeMixin {

    @Shadow
    @Final
    protected ServerPlayer player;

    @Shadow
    private GameType gameModeForPlayer;

    @Inject(method = "changeGameModeForPlayer", at = @At("HEAD"), cancellable = true)
    private void wdmlib$gameMode(GameType next, CallbackInfoReturnable<Boolean> callback) {
        if (next != gameModeForPlayer && MinecraftForge.EVENT_BUS.post(
                new PlayerEvent.PlayerChangeGameModeEvent(player, gameModeForPlayer, next))) {
            callback.setReturnValue(false);
        }
    }
}
