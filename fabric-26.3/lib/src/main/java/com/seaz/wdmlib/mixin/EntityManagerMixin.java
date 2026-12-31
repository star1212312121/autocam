package com.seaz.wdmlib.mixin;

import com.seaz.wdmlib.event.EntityJoinLevelEvent;
import com.seaz.wdmlib.event.MinecraftForge;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.entity.EntityAccess;
import net.minecraft.world.level.entity.PersistentEntitySectionManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Every entity of a server world comes in here, new ones and those from the disk. */
@Mixin(PersistentEntitySectionManager.class)
public abstract class EntityManagerMixin {

    @Inject(method = "addEntity", at = @At("HEAD"), cancellable = true)
    private void wdmlib$join(EntityAccess access, boolean loaded, CallbackInfoReturnable<Boolean> callback) {
        if (access instanceof Entity entity && MinecraftForge.EVENT_BUS.wants(EntityJoinLevelEvent.class)
                && MinecraftForge.EVENT_BUS.post(new EntityJoinLevelEvent(entity, loaded))) {
            callback.setReturnValue(false);
        }
    }
}
