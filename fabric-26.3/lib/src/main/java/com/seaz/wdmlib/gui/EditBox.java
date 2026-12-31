package com.seaz.wdmlib.gui;

import net.minecraft.client.gui.Font;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.network.chat.Component;

/** A text box that also has the methods of 1.20.1, for screens that draw and feed their boxes themselves. */
public class EditBox extends net.minecraft.client.gui.components.EditBox {

    public EditBox(Font font, int x, int y, int width, int height, Component message) {
        super(font, x, y, width, height, message);
    }

    /** The cursor blinks by itself now. */
    public void tick() {
    }

    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        graphics.posed(() -> extractRenderState(graphics.extractor(), mouseX, mouseY, partialTick));
    }

    private static MouseButtonEvent event(double x, double y, int button) {
        return new MouseButtonEvent(x, y, new MouseButtonInfo(Screen.newButton(button), 0));
    }

    public boolean mouseClicked(double x, double y, int button) {
        return mouseClicked(event(x, y, button), false);
    }

    public boolean mouseReleased(double x, double y, int button) {
        return mouseReleased(event(x, y, button));
    }

    public boolean mouseDragged(double x, double y, int button, double movedX, double movedY) {
        return mouseDragged(event(x, y, button), movedX, movedY);
    }

    public boolean keyPressed(int key, int keycode, int modifiers) {
        return keyPressed(new KeyEvent(key, keycode, modifiers));
    }

    public boolean charTyped(char typed, int modifiers) {
        return charTyped(new CharacterEvent(typed));
    }
}
