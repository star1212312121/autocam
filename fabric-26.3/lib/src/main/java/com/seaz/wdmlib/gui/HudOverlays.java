package com.seaz.wdmlib.gui;

import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;

/** Parts of the HUD registered like Forge's GUI overlays. */
public final class HudOverlays {

    @FunctionalInterface
    public interface Overlay {
        void render(Minecraft minecraft, GuiGraphics graphics, float partialTick, int width, int height);
    }

    private HudOverlays() {
    }

    public static void registerBelowAll(String modId, String name, Overlay overlay) {
        HudElementRegistry.addFirst(Identifier.fromNamespaceAndPath(modId, name), element(overlay));
    }

    public static void registerAboveAll(String modId, String name, Overlay overlay) {
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath(modId, name), element(overlay));
    }

    public static void registerBelow(Identifier other, String modId, String name, Overlay overlay) {
        HudElementRegistry.attachElementBefore(other, Identifier.fromNamespaceAndPath(modId, name), element(overlay));
    }

    public static void registerAbove(Identifier other, String modId, String name, Overlay overlay) {
        HudElementRegistry.attachElementAfter(other, Identifier.fromNamespaceAndPath(modId, name), element(overlay));
    }

    private static HudElement element(Overlay overlay) {
        return (extractor, time) -> {
            GuiGraphics graphics = GuiGraphics.of(extractor);
            overlay.render(Minecraft.getInstance(), graphics, time.getGameTimeDeltaPartialTick(false),
                    extractor.guiWidth(), extractor.guiHeight());
            graphics.flush();
        };
    }
}
