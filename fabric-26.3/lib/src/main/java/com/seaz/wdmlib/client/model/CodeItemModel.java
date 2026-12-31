package com.seaz.wdmlib.client.model;

import net.minecraft.world.entity.LivingEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.serialization.MapCodec;
import com.seaz.wdmlib.WdmLib;
import com.seaz.wdmlib.render.BlockEntityWithoutLevelRenderer;
import com.seaz.wdmlib.render.MultiBufferSource;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.item.ItemModel;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemModels;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.item.ModelRenderProperties;
import net.minecraft.client.renderer.special.SpecialModelRenderer;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ResolvedModel;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4fc;
import org.joml.Vector3f;
import org.joml.Vector3fc;

/** The item model "wdmlib:code": what it looks like is up to a {@link BlockEntityWithoutLevelRenderer}. */
public final class CodeItemModel implements ItemModel, SpecialModelRenderer<CodeItemModel.Drawing> {

    private static final Map<Item, Supplier<? extends BlockEntityWithoutLevelRenderer>> RENDERERS = new HashMap<>();
    private static final Vector3fc[] FULL_BLOCK = {new Vector3f(), new Vector3f(1.0F, 1.0F, 1.0F)};

    record Drawing(ItemStack stack, ItemDisplayContext context, LivingEntity holder) {
    }

    private record Unbaked(Identifier base) implements ItemModel.Unbaked {

        private static final MapCodec<Unbaked> CODEC =
                Identifier.CODEC.fieldOf("base").xmap(Unbaked::new, Unbaked::base);

        @Override
        public MapCodec<Unbaked> type() {
            return CODEC;
        }

        @Override
        public void resolveDependencies(Resolver resolver) {
            resolver.markDependency(base);
        }

        @Override
        public ItemModel bake(ItemModel.BakingContext context, Matrix4fc transformation) {
            ModelBaker baker = context.blockModelBaker();
            ResolvedModel model = baker.getModel(base);
            return new CodeItemModel(
                    ModelRenderProperties.fromResolvedModel(baker, model, model.getTopTextureSlots()), transformation);
        }
    }

    private final ModelRenderProperties properties;
    private final Matrix4fc transformation;

    private CodeItemModel(ModelRenderProperties properties, Matrix4fc transformation) {
        this.properties = properties;
        this.transformation = transformation;
    }

    public static void register() {
        ItemModels.ID_MAPPER.put(Identifier.fromNamespaceAndPath(WdmLib.MOD_ID, "code"), Unbaked.CODEC);
    }

    public static void register(Item item, Supplier<? extends BlockEntityWithoutLevelRenderer> renderer) {
        RENDERERS.put(item, renderer);
    }

    private static BlockEntityWithoutLevelRenderer renderer(ItemStack stack) {
        Supplier<? extends BlockEntityWithoutLevelRenderer> found = RENDERERS.get(stack.getItem());
        return found == null ? null : found.get();
    }

    @Override
    public void update(ItemStackRenderState output, ItemStack stack, ItemModelResolver resolver,
                       ItemDisplayContext context, ClientLevel level, ItemOwner owner, int seed) {
        BlockEntityWithoutLevelRenderer renderer = renderer(stack);
        output.appendModelIdentityElement(this);

        if (renderer == null) {
            return;
        }

        Object picture = context == ItemDisplayContext.GUI ? renderer.slotPicture(stack) : null;

        if (picture == null) {
            output.setAnimated();
        } else {
            output.appendModelIdentityElement(picture);
        }

        ItemStackRenderState.LayerRenderState layer = output.newLayer();
        layer.setExtents(() -> FULL_BLOCK);
        layer.setLocalTransform(transformation);
        layer.setupSpecialModel(this, new Drawing(stack, context, owner == null ? null : owner.asLivingEntity()));
        properties.applyToLayer(layer, context);
    }

    @Override
    public void submit(Drawing drawing, PoseStack pose, SubmitNodeCollector collector, int light, int overlay,
                       boolean hasFoil, int outlineColor) {
        BlockEntityWithoutLevelRenderer renderer = drawing == null ? null : renderer(drawing.stack());

        if (renderer != null) {
            MultiBufferSource buffers = new MultiBufferSource(collector);
            renderer.draw(drawing.holder(), drawing.stack(), drawing.context(), pose, buffers, light, overlay);
            buffers.endBatch();
        }
    }

    @Override
    public void getExtents(Consumer<Vector3fc> output) {
        for (Vector3fc corner : FULL_BLOCK) {
            output.accept(corner);
        }
    }

    @Override
    public Drawing extractArgument(ItemStack stack) {
        return new Drawing(stack, ItemDisplayContext.NONE, null);
    }
}
