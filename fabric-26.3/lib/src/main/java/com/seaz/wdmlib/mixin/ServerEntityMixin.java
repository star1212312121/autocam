package com.seaz.wdmlib.mixin;

import com.seaz.wdmlib.WdmLib;
import com.seaz.wdmlib.data.IEntityAdditionalSpawnData;
import java.util.function.Consumer;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.server.level.ServerEntity;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerEntity.class)
public abstract class ServerEntityMixin {

    @Shadow
    @Final
    private Entity entity;

    /** Right behind the packet that makes the entity, and in the same bundle. */
    @Inject(method = "sendPairingData", at = @At(value = "INVOKE", target = "Ljava/util/function/Consumer;accept(Ljava/lang/Object;)V",
            ordinal = 0, shift = At.Shift.AFTER))
    private void wdmlib$spawnData(ServerPlayer player, Consumer<Packet<ClientGamePacketListener>> output,
                                  CallbackInfo callback) {
        if (entity instanceof IEntityAdditionalSpawnData more) {
            output.accept(WdmLib.spawnData(entity, more));
        }
    }
}
