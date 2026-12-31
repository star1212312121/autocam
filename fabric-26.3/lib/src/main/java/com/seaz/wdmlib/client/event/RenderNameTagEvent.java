package com.seaz.wdmlib.client.event;

import com.seaz.wdmlib.event.Event;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;

/** The name above an entity, once per frame. DENY leaves out the name and the line below it. */
public final class RenderNameTagEvent extends Event {

    private final Entity entity;
    private final Component original;
    private final float partialTick;
    private Component content;
    private Result result = Result.DEFAULT;

    public RenderNameTagEvent(Entity entity, Component content, float partialTick) {
        this.entity = entity;
        this.original = content;
        this.content = content;
        this.partialTick = partialTick;
    }

    public Entity getEntity() {
        return entity;
    }

    public Component getOriginalContent() {
        return original;
    }

    public Component getContent() {
        return content;
    }

    public void setContent(Component content) {
        this.content = content;
    }

    public float getPartialTick() {
        return partialTick;
    }

    public Result getResult() {
        return result;
    }

    public void setResult(Result result) {
        this.result = result;
    }
}
