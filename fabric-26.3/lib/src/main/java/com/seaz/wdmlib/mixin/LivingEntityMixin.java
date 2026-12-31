package com.seaz.wdmlib.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.seaz.wdmlib.event.LivingAttackEvent;
import com.seaz.wdmlib.event.LivingEntityUseItemEvent;
import com.seaz.wdmlib.event.LivingFallEvent;
import com.seaz.wdmlib.event.LivingHealEvent;
import com.seaz.wdmlib.event.LivingHurtEvent;
import com.seaz.wdmlib.event.LivingKnockBackEvent;
import com.seaz.wdmlib.event.MinecraftForge;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Early, so that whoever listens hears of an attack before another mod (Epic Fight) answers it. */
@Mixin(value = LivingEntity.class, priority = 900)
public abstract class LivingEntityMixin {

    /** Players are asked in {@link PlayerMixin}, before their armor and the difficulty count. */
    @Inject(method = "hurtServer", at = @At("HEAD"), cancellable = true)
    private void wdmlib$attack(ServerLevel level, DamageSource source, float amount,
                               CallbackInfoReturnable<Boolean> callback) {
        LivingEntity self = (LivingEntity) (Object) this;

        if (!(self instanceof Player) && MinecraftForge.EVENT_BUS.post(new LivingAttackEvent(self, source, amount))) {
            callback.setReturnValue(false);
        }
    }

    @WrapMethod(method = "actuallyHurt")
    private void wdmlib$hurt(ServerLevel level, DamageSource source, float amount, Operation<Void> original) {
        LivingEntity self = (LivingEntity) (Object) this;

        if (self.isInvulnerableTo(level, source)) {
            return;
        }

        LivingHurtEvent event = new LivingHurtEvent(self, source, amount);

        if (!MinecraftForge.EVENT_BUS.post(event) && event.getAmount() > 0.0F) {
            original.call(level, source, event.getAmount());
        }
    }

    @WrapMethod(method = "causeFallDamage")
    private boolean wdmlib$fall(double distance, float multiplier, DamageSource source, Operation<Boolean> original) {
        LivingFallEvent event = new LivingFallEvent((LivingEntity) (Object) this, (float) distance, multiplier);

        if (MinecraftForge.EVENT_BUS.post(event)) {
            return false;
        }

        // an unchanged distance keeps its full precision
        double wanted = event.getDistance() == (float) distance ? distance : event.getDistance();
        return original.call(wanted, event.getDamageMultiplier(), source);
    }

    @WrapMethod(method = "knockback(DDDLnet/minecraft/world/damagesource/DamageSource;FZ)V")
    private void wdmlib$knockback(double strength, double ratioX, double ratioZ, DamageSource source, float damage,
                                  boolean last, Operation<Void> original) {
        if (!MinecraftForge.EVENT_BUS.wants(LivingKnockBackEvent.class)) {
            original.call(strength, ratioX, ratioZ, source, damage, last);
            return;
        }

        LivingKnockBackEvent event = new LivingKnockBackEvent((LivingEntity) (Object) this, strength, ratioX, ratioZ);

        if (!MinecraftForge.EVENT_BUS.post(event)) {
            original.call(event.getStrength(), event.getRatioX(), event.getRatioZ(), source, damage, last);
        }
    }

    @WrapMethod(method = "heal")
    private void wdmlib$heal(float amount, Operation<Void> original) {
        LivingHealEvent event = new LivingHealEvent((LivingEntity) (Object) this, amount);

        if (!MinecraftForge.EVENT_BUS.post(event) && event.getAmount() > 0.0F) {
            original.call(event.getAmount());
        }
    }

    @WrapOperation(method = "completeUsingItem", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/ItemStack;finishUsingItem(Lnet/minecraft/world/level/Level;"
                    + "Lnet/minecraft/world/entity/LivingEntity;)Lnet/minecraft/world/item/ItemStack;"))
    private ItemStack wdmlib$finishUsing(ItemStack stack, Level level, LivingEntity user, Operation<ItemStack> original) {
        if (!MinecraftForge.EVENT_BUS.wants(LivingEntityUseItemEvent.Finish.class)) {
            return original.call(stack, level, user);
        }

        ItemStack before = stack.copy();
        LivingEntityUseItemEvent.Finish event =
                new LivingEntityUseItemEvent.Finish(user, before, original.call(stack, level, user));
        MinecraftForge.EVENT_BUS.post(event);
        return event.getResultStack();
    }
}
