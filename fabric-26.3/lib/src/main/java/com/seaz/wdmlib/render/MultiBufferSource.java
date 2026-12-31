package com.seaz.wdmlib.render;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;

/** Collects old-style vertices per render type and hands them to the 26.3 renderer with {@link #endBatch}. */
public final class MultiBufferSource {

    private final SubmitNodeCollector collector;
    private final Map<RenderType, VertexConsumer> open = new LinkedHashMap<>();

    public MultiBufferSource(SubmitNodeCollector collector) {
        this.collector = collector;
    }

    /** For things the game draws itself, such as items. */
    public SubmitNodeCollector collector() {
        return collector;
    }

    public VertexConsumer getBuffer(RenderType type) {
        return open.computeIfAbsent(type, key -> new VertexConsumer());
    }

    public void endBatch() {
        open.forEach(this::submit);
        open.clear();
    }

    public void endBatch(RenderType type) {
        VertexConsumer vertices = open.remove(type);

        if (vertices != null) {
            submit(type, vertices);
        }
    }

    private void submit(RenderType type, VertexConsumer vertices) {
        if (vertices.size() > 0) {
            // the old code already moved its vertices with the pose
            collector.submitCustomGeometry(new PoseStack(), Lines.typeFor(type, vertices), (pose, to) -> vertices.replay(to));
        }
    }
}
