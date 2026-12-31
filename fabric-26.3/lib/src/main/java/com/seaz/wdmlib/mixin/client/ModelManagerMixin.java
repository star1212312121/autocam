package com.seaz.wdmlib.mixin.client;

import com.seaz.wdmlib.client.model.BakedModel;
import net.minecraft.client.resources.model.ModelManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ModelManager.class)
abstract class ModelManagerMixin {

    @Inject(method = "apply", at = @At("TAIL"))
    private void wdmlib$reloaded(CallbackInfo info) {
        BakedModel.reloaded();
    }
}
