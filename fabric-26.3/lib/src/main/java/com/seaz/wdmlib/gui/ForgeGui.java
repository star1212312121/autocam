package com.seaz.wdmlib.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;

/** Handed to every {@link IGuiOverlay}, as Forge did. */
public final class ForgeGui {

    public static final ForgeGui INSTANCE = new ForgeGui();

    private ForgeGui() {
    }

    public Minecraft getMinecraft() {
        return Minecraft.getInstance();
    }

    public Font getFont() {
        return Minecraft.getInstance().font;
    }
}
