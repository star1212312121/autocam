package com.seaz.wdmlib.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.seaz.wdmlib.data.EntityCapability;
import com.seaz.wdmlib.data.PersistentData;
import com.seaz.wdmlib.data.UnsavedVehicle;
import com.seaz.wdmlib.event.EntityMountEvent;
import com.seaz.wdmlib.event.MinecraftForge;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
public abstract class EntityMixin implements PersistentData.Holder, EntityCapability.Holder {

    @Unique
    private CompoundTag wdmlib$data;

    @Unique
    private EntityCapability.Kept wdmlib$kept;

    @Override
    public EntityCapability.Kept wdmlib$capabilities() {
        if (wdmlib$kept == null) {
            wdmlib$kept = new EntityCapability.Kept();
        }

        return wdmlib$kept;
    }

    @Override
    public CompoundTag wdmlib$persistentData() {
        if (wdmlib$data == null) {
            wdmlib$data = new CompoundTag();
        }

        return wdmlib$data;
    }

    @Override
    public void wdmlib$setPersistentData(CompoundTag data) {
        wdmlib$data = data;
    }

    @Inject(method = "saveWithoutId", at = @At("TAIL"))
    private void wdmlib$save(ValueOutput output, CallbackInfo callback) {
        if (wdmlib$data != null && !wdmlib$data.isEmpty()) {
            output.store(PersistentData.SAVED_AS, CompoundTag.CODEC, wdmlib$data.copy());
        }

        CompoundTag capabilities = wdmlib$kept == null ? new CompoundTag() : EntityCapability.saveAll(wdmlib$kept);

        if (!capabilities.isEmpty()) {
            output.store(EntityCapability.SAVED_AS, CompoundTag.CODEC, capabilities);
        }
    }

    @Inject(method = "load", at = @At("TAIL"))
    private void wdmlib$load(ValueInput input, CallbackInfo callback) {
        wdmlib$data = input.read(PersistentData.SAVED_AS, CompoundTag.CODEC).map(CompoundTag::copy).orElse(null);
        input.read(EntityCapability.SAVED_AS, CompoundTag.CODEC)
                .ifPresent(saved -> EntityCapability.loadAll(wdmlib$capabilities(), saved.copy()));
    }

    /** Here everything else has already agreed. */
    @Inject(method = "startRiding(Lnet/minecraft/world/entity/Entity;ZZ)Z", cancellable = true,
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;isPassenger()Z"))
    private void wdmlib$mount(Entity vehicle, boolean force, boolean emitEvent,
                              CallbackInfoReturnable<Boolean> callback) {
        if (MinecraftForge.EVENT_BUS.post(new EntityMountEvent((Entity) (Object) this, vehicle, true))) {
            callback.setReturnValue(false);
        }
    }

    @WrapOperation(method = "startRiding(Lnet/minecraft/world/entity/Entity;ZZ)Z", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/EntityType;canSerialize()Z"))
    private boolean wdmlib$rideUnsaved(EntityType<?> type, Operation<Boolean> original,
                                       @Local(argsOnly = true) Entity vehicle) {
        return original.call(type) || vehicle instanceof UnsavedVehicle;
    }

    @Inject(method = "removeVehicle", at = @At("HEAD"))
    private void wdmlib$dismount(CallbackInfo callback) {
        Entity self = (Entity) (Object) this;

        if (self.getVehicle() != null) {
            MinecraftForge.EVENT_BUS.post(new EntityMountEvent(self, self.getVehicle(), false));
        }
    }
}
