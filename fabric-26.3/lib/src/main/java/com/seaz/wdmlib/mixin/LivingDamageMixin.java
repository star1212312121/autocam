package com.seaz.wdmlib.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import com.seaz.wdmlib.event.LivingDamageEvent;
import com.seaz.wdmlib.event.MinecraftForge;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** What is left after armor, effects and extra hearts, right before the health goes down. A player has its own copy. */
@Mixin({LivingEntity.class, Player.class})
public abstract class LivingDamageMixin {

    /** The seventh time the game looks at it is "is anything left at all". */
    @ModifyVariable(method = "actuallyHurt", argsOnly = true, at = @At(value = "LOAD", ordinal = 6))
    private float wdmlib$damage(float amount, @Local(argsOnly = true) DamageSource source) {
        if (!MinecraftForge.EVENT_BUS.wants(LivingDamageEvent.class)) {
            return amount;
        }

        LivingDamageEvent event = new LivingDamageEvent((LivingEntity) (Object) this, source, amount);
        return MinecraftForge.EVENT_BUS.post(event) ? 0.0F : event.getAmount();
    }
}
