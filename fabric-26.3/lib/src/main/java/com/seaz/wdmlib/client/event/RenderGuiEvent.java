package com.seaz.wdmlib.client.event;

import com.seaz.wdmlib.event.Event;
import com.seaz.wdmlib.gui.GuiGraphics;

/** The HUD of one frame. */
public abstract class RenderGuiEvent extends Event {

    private final GuiGraphics graphics;
    private final float partialTick;

    private RenderGuiEvent(GuiGraphics graphics, float partialTick) {
        this.graphics = graphics;
        this.partialTick = partialTick;
    }

    public GuiGraphics getGuiGraphics() {
        return graphics;
    }

    public float getPartialTick() {
        return partialTick;
    }

    /** Before anything of it. */
    public static final class Pre extends RenderGuiEvent {
        public Pre(GuiGraphics graphics, float partialTick) {
            super(graphics, partialTick);
        }
    }

    /** On top of all of it. */
    public static final class Post extends RenderGuiEvent {
        public Post(GuiGraphics graphics, float partialTick) {
            super(graphics, partialTick);
        }
    }
}
