package com.seaz.wdmlib.mixin.client;

import com.seaz.wdmlib.ModBus;
import com.seaz.wdmlib.client.event.TextureStitchEvent;
import net.minecraft.client.renderer.texture.SpriteLoader;
import net.minecraft.client.renderer.texture.TextureAtlas;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(TextureAtlas.class)
abstract class TextureAtlasMixin {

    @Inject(method = "upload", at = @At("RETURN"))
    private void wdmlib$uploaded(SpriteLoader.Preparations preparations, CallbackInfo info) {
        ModBus.postAll(new TextureStitchEvent.Post((TextureAtlas) (Object) this));
    }
}
