package com.seaz.autocam;

import com.mojang.logging.LogUtils;
import net.minecraft.server.MinecraftServer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.IExtensionPoint;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.network.NetworkConstants;
import org.slf4j.Logger;

@Mod(AutocamMod.MODID)
public final class AutocamMod {
    public static final String MODID = "autocam";
    public static final Logger LOG = LogUtils.getLogger();

    public AutocamMod() {
        ModLoadingContext.get().registerConfig(ModConfig.Type.SERVER, Config.SPEC);
        ModLoadingContext.get().registerExtensionPoint(IExtensionPoint.DisplayTest.class,
                () -> new IExtensionPoint.DisplayTest(() -> NetworkConstants.IGNORESERVERONLY, (v, fromServer) -> true));
        Net.init();
        MinecraftForge.EVENT_BUS.register(this);
        if (!Fights.FAIR_ROLL) MinecraftForge.EVENT_BUS.register(OpenEvents.class);
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> com.seaz.autocam.client.ClientCam::init);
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
            if (!e.getEntity().level().isClientSide) OpenFights.hurt(e.getEntity(), e.getSource(), e.getAmount());
        }

        @SubscribeEvent(priority = EventPriority.LOWEST)
        public static void onDeath(LivingDeathEvent e) {
            if (!e.getEntity().level().isClientSide) OpenFights.died(e.getEntity(), e.getSource());
        }
    }
}
