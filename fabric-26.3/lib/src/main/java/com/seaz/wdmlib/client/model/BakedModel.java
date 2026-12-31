package com.seaz.wdmlib.client.model;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.QuadInstance;
import com.seaz.wdmlib.ModBus;
import com.seaz.wdmlib.client.event.ModelEvent;
import com.seaz.wdmlib.render.MultiBufferSource;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import java.util.function.IntPredicate;
import net.fabricmc.fabric.api.client.model.loading.v1.ExtraModelKey;
import net.fabricmc.fabric.api.client.model.loading.v1.PreparableModelLoadingPlugin;
import net.fabricmc.fabric.api.client.model.loading.v1.SimpleUnbakedExtraModel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.dispatch.BlockModelRotation;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ResolvedModel;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;

/** The faces of a model, for mods that draw it themselves. */
public final class BakedModel {

    private static final int SEED = 42;
    private static final IntPredicate ALL = index -> true;

    private static volatile Map<Identifier, ExtraModelKey<BakedModel>> extra = Map.of();
    private static final Map<BlockState, BakedModel> BLOCKS = new IdentityHashMap<>();

    /** The faces by direction, then those of no direction, as 1.20.1 code went through them. */
    public final BakedQuad[] quads;

    private final RenderType sheet;

    private BakedModel(Function<Direction, List<BakedQuad>> faces) {
        List<BakedQuad> all = new ArrayList<>();

        for (Direction direction : Direction.values()) {
            all.addAll(faces.apply(direction));
        }

        all.addAll(faces.apply(null));
        quads = all.toArray(new BakedQuad[0]);
        sheet = quads.length == 0 ? null : RenderTypes.entityCutoutCull(quads[0].materialInfo().sprite().atlasLocation());
    }

    /** A model asked for with {@link ModelEvent.RegisterAdditional}; null if it was not or has no file. */
    public static BakedModel get(Identifier id) {
        ExtraModelKey<BakedModel> key = extra.get(id);
        return key == null ? null : Minecraft.getInstance().getModelManager().getModel(key);
    }

    /** What a block looks like in the world. */
    public static BakedModel of(BlockState state) {
        return BLOCKS.computeIfAbsent(state, BakedModel::collect);
    }

    private static BakedModel collect(BlockState state) {
        List<BlockStateModelPart> parts = new ArrayList<>();
        Minecraft.getInstance().getModelManager().getBlockStateModelSet().get(state)
                .collectParts(RandomSource.create(SEED), parts);

        return new BakedModel(direction -> {
            List<BakedQuad> faces = new ArrayList<>();

            for (BlockStateModelPart part : parts) {
                faces.addAll(part.getQuads(direction));
            }

            return faces;
        });
    }

    public void draw(PoseStack pose, MultiBufferSource buffers, int light) {
        draw(pose, buffers, light, ALL);
    }

    /** Only the faces somebody wants; asked while the picture is made, so later than this call. */
    public void draw(PoseStack pose, MultiBufferSource buffers, int light, IntPredicate wanted) {
        if (sheet == null) {
            return;
        }

        QuadInstance look = new QuadInstance();
        look.setColor(-1);
        look.setLightCoords(light);
        look.setOverlayCoords(OverlayTexture.NO_OVERLAY);

        buffers.collector().submitCustomGeometry(pose, sheet, (last, to) -> {
            for (int i = 0; i < quads.length; i++) {
                if (wanted.test(i)) {
                    to.putBakedQuad(last, quads[i], look);
                }
            }
        });
    }

    private static BakedModel bake(ResolvedModel model, ModelBaker baker) {
        var geometry = model.bakeTopGeometry(model.getTopTextureSlots(), baker, BlockModelRotation.IDENTITY);
        return new BakedModel(geometry::getQuads);
    }

    public static void register() {
        PreparableModelLoadingPlugin.<ResourceManager>register(
                (reload, executor) -> CompletableFuture.completedFuture(reload.resourceManager()),
                (resources, context) -> {
                    Map<Identifier, ExtraModelKey<BakedModel>> keys = new ConcurrentHashMap<>();
                    ModBus.postAll(new ModelEvent.RegisterAdditional(resources,
                            id -> keys.put(id, ExtraModelKey.create(id::toString))));
                    keys.forEach((id, key) -> context.addModel(key, new SimpleUnbakedExtraModel<>(id, BakedModel::bake)));
                    extra = keys;
                });
    }

    /** See ModelManagerMixin. */
    public static void reloaded() {
        BLOCKS.clear();
        ModBus.postAll(new ModelEvent.BakingCompleted());
    }
}
