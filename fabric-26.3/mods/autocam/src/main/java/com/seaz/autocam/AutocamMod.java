package com.seaz.autocam;

import com.seaz.wdmlib.ModBus;
import net.fabricmc.api.ModInitializer;
import com.mojang.logging.LogUtils;
import net.minecraft.server.MinecraftServer;
import com.seaz.wdmlib.event.MinecraftForge;
import com.seaz.wdmlib.event.RegisterCommandsEvent;
import com.seaz.wdmlib.event.TickEvent;
import com.seaz.wdmlib.event.PlayerEvent;
import com.seaz.wdmlib.event.LivingDamageEvent;
import com.seaz.wdmlib.event.LivingDeathEvent;
import com.seaz.wdmlib.event.ServerStoppedEvent;
import com.seaz.wdmlib.event.EventPriority;
import com.seaz.wdmlib.event.SubscribeEvent;
import com.seaz.wdmlib.config.ModConfig;
import org.slf4j.Logger;

public final class AutocamMod implements ModInitializer {
    public static final String MODID = "autocam";
    public static final Logger LOG = LogUtils.getLogger();

    @Override
    public void onInitialize() {
        ModConfig.register(MODID, ModConfig.Type.SERVER, Config.SPEC);
        Net.init();
        MinecraftForge.EVENT_BUS.register(this);
        if (!Fights.FAIR_ROLL) MinecraftForge.EVENT_BUS.register(OpenEvents.class);
        ModBus.start(MODID);
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public void onServerTick(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        MinecraftServer server = e.getServer();
        if (server.getTickCount() % 20 == 0) {
            Cam.second(server);
        }
    }

    @SubscribeEvent
    public void onRegisterCommands(RegisterCommandsEvent e) {
        e.getDispatcher().register(CamCommand.build());
    }

    @SubscribeEvent
    public void onLogout(PlayerEvent.PlayerLoggedOutEvent e) {
        Net.forget(e.getEntity().getUUID());
        OpenFights.forget(e.getEntity().getUUID());
    }

    @SubscribeEvent
    public void onServerStopped(ServerStoppedEvent e) {
        Cam.serverStopped();
        Net.forgetAll();
        OpenFights.forgetAll();
    }

    /** Only listened to without Fair Roll, which counts by itself. */
    public static final class OpenEvents {
        private OpenEvents() {}

        @SubscribeEvent(priority = EventPriority.LOWEST)
        public static void onDamage(LivingDamageEvent e) {
            if (!e.getEntity().level().isClientSide()) OpenFights.hurt(e.getEntity(), e.getSource(), e.getAmount());
        }

        @SubscribeEvent(priority = EventPriority.LOWEST)
        public static void onDeath(LivingDeathEvent e) {
            if (!e.getEntity().level().isClientSide()) OpenFights.died(e.getEntity(), e.getSource());
        }
    }
}
