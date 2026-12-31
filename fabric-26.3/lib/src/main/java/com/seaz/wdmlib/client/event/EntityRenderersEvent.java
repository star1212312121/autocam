package com.seaz.wdmlib.client.event;

import com.seaz.wdmlib.event.Event;
import com.seaz.wdmlib.render.BlockEntityRenderer;
import java.util.function.Function;
import java.util.function.Supplier;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;

/** What a mod tells the game about drawing entities and block entities. */
public abstract class EntityRenderersEvent extends Event {

    public static final class RegisterLayerDefinitions extends EntityRenderersEvent {

        public void registerLayerDefinition(ModelLayerLocation layer, Supplier<LayerDefinition> maker) {
            ModelLayerRegistry.registerModelLayer(layer, maker::get);
        }
    }

    public static final class RegisterRenderers extends EntityRenderersEvent {

        public <T extends Entity> void registerEntityRenderer(EntityType<? extends T> type,
                                                              EntityRendererProvider<T> maker) {
            EntityRenderers.register(type, maker);
        }

        public <T extends BlockEntity> void registerBlockEntityRenderer(
                BlockEntityType<T> type,
                Function<BlockEntityRendererProvider.Context, ? extends BlockEntityRenderer<T>> maker) {
            BlockEntityRenderers.register(type, maker::apply);
        }
    }
}
