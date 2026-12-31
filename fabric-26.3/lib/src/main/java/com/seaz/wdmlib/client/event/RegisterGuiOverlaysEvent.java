package com.seaz.wdmlib.client.event;

import com.seaz.wdmlib.event.Event;
import com.seaz.wdmlib.gui.ForgeGui;
import com.seaz.wdmlib.gui.GuiGraphics;
import com.seaz.wdmlib.gui.HudOverlays;
import com.seaz.wdmlib.gui.IGuiOverlay;
import net.minecraft.resources.Identifier;

public final class RegisterGuiOverlaysEvent extends Event {

    private final String modId;

    public RegisterGuiOverlaysEvent(String modId) {
        this.modId = modId;
    }

    public void registerBelowAll(String name, IGuiOverlay overlay) {
        HudOverlays.registerBelowAll(modId, name, plain(overlay));
    }

    public void registerAboveAll(String name, IGuiOverlay overlay) {
        HudOverlays.registerAboveAll(modId, name, plain(overlay));
    }

    public void registerBelow(Identifier other, String name, IGuiOverlay overlay) {
        HudOverlays.registerBelow(other, modId, name, plain(overlay));
    }

    public void registerAbove(Identifier other, String name, IGuiOverlay overlay) {
        HudOverlays.registerAbove(other, modId, name, plain(overlay));
    }

    private static HudOverlays.Overlay plain(IGuiOverlay overlay) {
        return (minecraft, graphics, partialTick, width, height) ->
                overlay.render(ForgeGui.INSTANCE, graphics, partialTick, width, height);
    }
}
