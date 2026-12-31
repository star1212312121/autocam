package com.seaz.wdmlib.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.seaz.wdmlib.event.EntityTeleportEvent;
import com.seaz.wdmlib.event.MinecraftForge;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownEnderpearl;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ThrownEnderpearl.class)
public abstract class ThrownEnderpearlMixin {

    @WrapOperation(method = "onHit", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/server/level/ServerPlayer;teleport(Lnet/minecraft/world/level/portal/TeleportTransition;)"
                    + "Lnet/minecraft/server/level/ServerPlayer;"))
    private ServerPlayer wdmlib$teleport(ServerPlayer player, TeleportTransition goal, Operation<ServerPlayer> original) {
        Vec3 target = goal.position();

        if (MinecraftForge.EVENT_BUS.post(new EntityTeleportEvent(player, target.x, target.y, target.z))) {
            return null;
        }

        return original.call(player, goal);
    }
}
