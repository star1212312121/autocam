package com.seaz.wdmlib.mixin.client;

import com.seaz.wdmlib.client.event.InputEvent;
import com.seaz.wdmlib.event.MinecraftForge;
import net.minecraft.client.KeyboardHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.KeyEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(KeyboardHandler.class)
public abstract class KeyboardHandlerMixin {

    @Inject(method = "keyPress", at = @At("RETURN"))
    private void wdmlib$key(long window, int action, KeyEvent event, CallbackInfo callback) {
        if (window == Minecraft.getInstance().getWindow().handle()) {
            MinecraftForge.EVENT_BUS.post(new InputEvent.Key(event, action));
        }
    }
}
