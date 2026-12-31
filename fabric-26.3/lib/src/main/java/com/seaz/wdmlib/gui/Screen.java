package com.seaz.wdmlib.gui;

import com.mojang.blaze3d.platform.InputConstants;
import java.lang.reflect.Method;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.network.chat.Component;

/**
 * A screen with the methods of 1.20.1. Mouse buttons keep their old numbers (0 left, 1 right, 2 middle); keys have the
 * numbers of 26.3, which the constants in {@link GLFW} hold under their old names.
 */
public abstract class Screen extends net.minecraft.client.gui.screens.Screen {

    private static final int DIM_TOP = 0xC0101010;
    private static final int DIM_BOTTOM = 0xD0101010;

    private int modifiers;
    private boolean doubleClick;
    private double sideways;

    /** Whether this kind of screen reads typed letters itself, not only through text boxes. */
    private final boolean readsTyping = overridesCharTyped(getClass());

    protected Screen(Component title) {
        super(title);
    }

    /** 0 left, 1 right, 2 middle, 3 and up the others. */
    public static int oldButton(int button) {
        return switch (button) {
            case InputConstants.MOUSE_BUTTON_LEFT -> 0;
            case InputConstants.MOUSE_BUTTON_RIGHT -> 1;
            case InputConstants.MOUSE_BUTTON_MIDDLE -> 2;
            default -> button - 1;
        };
    }

    public static int newButton(int button) {
        return switch (button) {
            case 0 -> InputConstants.MOUSE_BUTTON_LEFT;
            case 1 -> InputConstants.MOUSE_BUTTON_RIGHT;
            case 2 -> InputConstants.MOUSE_BUTTON_MIDDLE;
            default -> button + 1;
        };
    }

    public static boolean hasShiftDown() {
        return Minecraft.getInstance().hasShiftDown();
    }

    public static boolean hasControlDown() {
        return Minecraft.getInstance().hasControlDown();
    }

    public static boolean hasAltDown() {
        return Minecraft.getInstance().hasAltDown();
    }

    private static boolean overridesCharTyped(Class<?> type) {
        for (Class<?> at = type; at != Screen.class; at = at.getSuperclass()) {
            for (Method method : at.getDeclaredMethods()) {
                if (method.getName().equals("charTyped")) {
                    return true;
                }
            }
        }

        return false;
    }

    // drawing

    @Override
    public final void extractRenderState(GuiGraphicsExtractor extractor, int mouseX, int mouseY, float partialTick) {
        if (readsTyping) {
            // the keyboard sends letters only while something asks for them; a text box that loses the focus stops
            // them, so the screen asks again with every picture. The game itself stops them when the screen closes.
            minecraft.textInputManager().startTextInput(this);
        }

        GuiGraphics graphics = GuiGraphics.of(extractor);
        render(graphics, mouseX, mouseY, partialTick);
        graphics.flush();
    }

    /** By default the widgets. */
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.extractRenderState(graphics.extractor(), mouseX, mouseY, partialTick);
    }

    /** Nothing: like before, a screen draws its own background when it wants one. */
    @Override
    public void extractBackground(GuiGraphicsExtractor extractor, int mouseX, int mouseY, float partialTick) {
    }

    public void renderBackground(GuiGraphics graphics) {
        graphics.fillGradient(0, 0, width, height, DIM_TOP, DIM_BOTTOM);
    }

    // mouse

    private MouseButtonEvent event(double x, double y, int button) {
        return new MouseButtonEvent(x, y, new MouseButtonInfo(newButton(button), modifiers));
    }

    @Override
    public final boolean mouseClicked(MouseButtonEvent event, boolean twice) {
        modifiers = event.modifiers();
        doubleClick = twice;
        return mouseClicked(event.x(), event.y(), oldButton(event.button()));
    }

    public boolean mouseClicked(double x, double y, int button) {
        return super.mouseClicked(event(x, y, button), doubleClick);
    }

    @Override
    public final boolean mouseReleased(MouseButtonEvent event) {
        modifiers = event.modifiers();
        return mouseReleased(event.x(), event.y(), oldButton(event.button()));
    }

    public boolean mouseReleased(double x, double y, int button) {
        return super.mouseReleased(event(x, y, button));
    }

    @Override
    public final boolean mouseDragged(MouseButtonEvent event, double movedX, double movedY) {
        modifiers = event.modifiers();
        return mouseDragged(event.x(), event.y(), oldButton(event.button()), movedX, movedY);
    }

    public boolean mouseDragged(double x, double y, int button, double movedX, double movedY) {
        return super.mouseDragged(event(x, y, button), movedX, movedY);
    }

    @Override
    public final boolean mouseScrolled(double x, double y, double scrolledX, double scrolledY) {
        sideways = scrolledX;
        return mouseScrolled(x, y, scrolledY);
    }

    public boolean mouseScrolled(double x, double y, double scrolled) {
        return super.mouseScrolled(x, y, sideways, scrolled);
    }

    // keyboard

    @Override
    public final boolean keyPressed(KeyEvent event) {
        return keyPressed(event.key(), event.keycode(), event.modifiers());
    }

    public boolean keyPressed(int key, int keycode, int modifiers) {
        return super.keyPressed(new KeyEvent(key, keycode, modifiers));
    }

    @Override
    public final boolean keyReleased(KeyEvent event) {
        return keyReleased(event.key(), event.keycode(), event.modifiers());
    }

    public boolean keyReleased(int key, int keycode, int modifiers) {
        return super.keyReleased(new KeyEvent(key, keycode, modifiers));
    }

    @Override
    public final boolean charTyped(CharacterEvent event) {
        boolean used = false;

        for (char part : event.codepointAsString().toCharArray()) {
            used |= charTyped(part, 0);
        }

        return used;
    }

    public boolean charTyped(char typed, int modifiers) {
        return super.charTyped(new CharacterEvent(typed));
    }
}
