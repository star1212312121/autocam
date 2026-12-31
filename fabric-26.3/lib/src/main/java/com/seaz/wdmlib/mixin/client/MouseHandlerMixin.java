package com.seaz.wdmlib.mixin.client;

import com.seaz.wdmlib.client.event.InputEvent;
import com.seaz.wdmlib.event.MinecraftForge;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MouseHandler.class)
public abstract class MouseHandlerMixin {

    @Inject(method = "onButton", at = @At("HEAD"), cancellable = true)
    private void wdmlib$beforeButton(long window, MouseButtonInfo button, int action, CallbackInfo callback) {
        if (window == Minecraft.getInstance().getWindow().handle()
                && MinecraftForge.EVENT_BUS.wants(InputEvent.MouseButton.Pre.class)) {
            MouseHandler self = (MouseHandler) (Object) this;

            if (MinecraftForge.EVENT_BUS.post(new InputEvent.MouseButton.Pre(
                    new MouseButtonEvent(self.xpos(), self.ypos(), button), action))) {
                callback.cancel();
            }
        }
    }

    @Inject(method = "onButton", at = @At("RETURN"))
    private void wdmlib$button(long window, MouseButtonInfo button, int action, CallbackInfo callback) {
        if (window == Minecraft.getInstance().getWindow().handle()) {
            MouseHandler self = (MouseHandler) (Object) this;
            MinecraftForge.EVENT_BUS.post(
                    new InputEvent.MouseButton(new MouseButtonEvent(self.xpos(), self.ypos(), button), action));
        }
    }
}
