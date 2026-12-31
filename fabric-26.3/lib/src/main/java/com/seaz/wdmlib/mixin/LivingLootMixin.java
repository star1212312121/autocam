package com.seaz.wdmlib.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.seaz.wdmlib.data.DropCapture;
import com.seaz.wdmlib.event.ItemTossEvent;
import com.seaz.wdmlib.event.LivingDropsEvent;
import com.seaz.wdmlib.event.LivingEntityUseItemEvent;
import com.seaz.wdmlib.event.LivingEquipmentChangeEvent;
import com.seaz.wdmlib.event.LivingExperienceDropEvent;
import com.seaz.wdmlib.event.MinecraftForge;
import java.util.List;
import java.util.Map;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** What a living entity throws, leaves behind, puts on and begins to use. */
@Mixin(LivingEntity.class)
public abstract class LivingLootMixin {

    @Shadow
    @Final
    private Map<EquipmentSlot, ItemStack> lastEquipmentItems;

    @WrapMethod(method = "dropAllDeathLoot")
    private void wdmlib$drops(ServerLevel level, DamageSource source, Operation<Void> original) {
        if (!MinecraftForge.EVENT_BUS.wants(LivingDropsEvent.class)) {
            original.call(level, source);
            return;
        }

        List<ItemEntity> drops = DropCapture.during(() -> original.call(level, source));

        if (!MinecraftForge.EVENT_BUS.post(new LivingDropsEvent((LivingEntity) (Object) this, source, drops))) {
            drops.forEach(level::addFreshEntity);
        }
    }

    @WrapOperation(method = "dropExperience", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/ExperienceOrb;award(Lnet/minecraft/server/level/ServerLevel;"
                    + "Lnet/minecraft/world/phys/Vec3;I)V"))
    private void wdmlib$experience(ServerLevel level, Vec3 pos, int amount, Operation<Void> original) {
        LivingExperienceDropEvent event = new LivingExperienceDropEvent((LivingEntity) (Object) this, amount);

        if (!MinecraftForge.EVENT_BUS.post(event)) {
            original.call(level, pos, event.getDroppedExperience());
        }
    }

    @Inject(method = "drop(Lnet/minecraft/world/item/ItemStack;ZLnet/minecraft/util/Prediction;)"
            + "Lnet/minecraft/world/entity/item/ItemEntity;", cancellable = true,
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;addFreshEntity(Lnet/minecraft/world/entity/Entity;)Z"))
    private void wdmlib$toss(CallbackInfoReturnable<ItemEntity> callback, @Local ItemEntity item) {
        if ((Object) this instanceof Player player && MinecraftForge.EVENT_BUS.post(new ItemTossEvent(item, player))) {
            callback.setReturnValue(null);
        }
    }

    @Inject(method = "startUsingItem", at = @At("HEAD"), cancellable = true)
    private void wdmlib$startUsing(InteractionHand hand, CallbackInfo callback) {
        LivingEntity self = (LivingEntity) (Object) this;
        ItemStack stack = self.getItemInHand(hand);

        if (!stack.isEmpty() && !self.isUsingItem()
                && MinecraftForge.EVENT_BUS.post(new LivingEntityUseItemEvent.Start(self, stack))) {
            callback.cancel();
        }
    }

    @Inject(method = "detectEquipmentUpdates", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/LivingEntity;handleHandSwap(Ljava/util/Map;)V"))
    private void wdmlib$equipment(CallbackInfo callback, @Local Map<EquipmentSlot, ItemStack> changed) {
        if (!MinecraftForge.EVENT_BUS.wants(LivingEquipmentChangeEvent.class)) {
            return;
        }

        changed.forEach((slot, stack) -> MinecraftForge.EVENT_BUS.post(new LivingEquipmentChangeEvent(
                (LivingEntity) (Object) this, slot, lastEquipmentItems.getOrDefault(slot, ItemStack.EMPTY), stack)));
    }
}
