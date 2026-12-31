package com.seaz.wdmlib.gui;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;

/** A button that draws itself through the old renderWidget; without its own it looks like those of the game. */
public class Button extends net.minecraft.client.gui.components.Button {

    private boolean gameDraws;

    protected Button(int x, int y, int width, int height, Component label, OnPress onPress,
                     CreateNarration narration) {
        super(x, y, width, height, label, onPress, narration);
    }

    @Override
    protected final void extractContents(GuiGraphicsExtractor extractor, int mouseX, int mouseY, float partialTick) {
        GuiGraphics graphics = GuiGraphics.of(extractor);
        renderWidget(graphics, mouseX, mouseY, partialTick);
        graphics.flush();
    }

    protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        graphics.posed(() -> {
            GuiGraphicsExtractor extractor = graphics.extractor();
            gameDraws = true;
            extractDefaultSprite(extractor);
            extractDefaultLabel(extractor.textRendererForWidget(this, GuiGraphicsExtractor.HoveredTextEffects.NONE));
            gameDraws = false;
        });
    }

    /** The label as it was given. The game hands out a gray one while the button is off, whatever color is asked for. */
    @Override
    public Component getMessage() {
        return gameDraws ? super.getMessage() : message;
    }
}
