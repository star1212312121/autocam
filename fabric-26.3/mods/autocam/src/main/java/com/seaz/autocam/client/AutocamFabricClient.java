package com.seaz.autocam.client;

import com.seaz.autocam.AutocamMod;
import com.seaz.wdmlib.ModBus;
import net.fabricmc.api.ClientModInitializer;

public final class AutocamFabricClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        ClientCam.init();
        ModBus.startClient(AutocamMod.MODID);
    }
}
