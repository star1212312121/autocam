package com.seaz.wdmlib.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.seaz.wdmlib.data.ItemOnGround;
import com.seaz.wdmlib.event.EntityItemPickupEvent;
import com.seaz.wdmlib.event.MinecraftForge;
import com.seaz.wdmlib.event.PlayerEvent;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemEntity.class)
public abstract class ItemEntityMixin {

    @Shadow
    public abstract ItemStack getItem();

    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private void wdmlib$onGround(CallbackInfo callback) {
        ItemStack stack = getItem();

        if (stack.getItem() instanceof ItemOnGround item && item.onEntityItemUpdate(stack, (ItemEntity) (Object) this)) {
            callback.cancel();
        }
    }

    @WrapOperation(method = "playerTouch", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/player/Inventory;add(Lnet/minecraft/world/item/ItemStack;)Z"))
    private boolean wdmlib$pickedUp(Inventory inventory, ItemStack stack, Operation<Boolean> original) {
        if (MinecraftForge.EVENT_BUS.post(new EntityItemPickupEvent(inventory.player, (ItemEntity) (Object) this))) {
            return false;
        }

        ItemStack picked = stack.copy();
        boolean added = original.call(inventory, stack);

        if (added) {
            picked.shrink(stack.getCount());
            MinecraftForge.EVENT_BUS.post(
                    new PlayerEvent.ItemPickupEvent(inventory.player, (ItemEntity) (Object) this, picked));
        }

        return added;
    }
}
