package com.seaz.wdmlib.gui;

@FunctionalInterface
public interface IGuiOverlay {

    void render(ForgeGui gui, GuiGraphics graphics, float partialTick, int width, int height);
}
