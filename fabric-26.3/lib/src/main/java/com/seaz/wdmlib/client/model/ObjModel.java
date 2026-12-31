package com.seaz.wdmlib.client.model;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonObject;
import com.seaz.wdmlib.WdmLib;
import java.io.BufferedReader;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.client.model.loading.v1.UnbakedModelDeserializer;
import net.fabricmc.fabric.api.client.renderer.v1.Renderer;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.MutableMesh;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.MutableQuadView;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.QuadEmitter;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.ShadeMode;
import net.fabricmc.fabric.api.client.renderer.v1.model.MeshQuadCollection;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.dispatch.ModelState;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ModelDebugName;
import net.minecraft.client.resources.model.UnbakedModel;
import net.minecraft.client.resources.model.cuboid.CuboidModel;
import net.minecraft.client.resources.model.geometry.QuadCollection;
import net.minecraft.client.resources.model.geometry.UnbakedGeometry;
import net.minecraft.client.resources.model.sprite.TextureSlots;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import org.joml.Matrix4fc;
import org.joml.Vector3f;

/**
 * Models with <code>"fabric:type": "wdmlib:obj"</code>, the replacement of Forge's OBJ loader with the same keys:
 * model, flip_v, emissive_ambient and mtl_override, next to the usual textures and display.
 */
public final class ObjModel implements UnbakedGeometry {

    private static final Identifier TYPE = Identifier.fromNamespaceAndPath(WdmLib.MOD_ID, "obj");
    private static final String TYPE_KEY = "fabric:type";
    private static final int CORNERS = 4;

    private final Identifier model;
    private final Identifier materials;
    private final boolean flipTexture;
    private final boolean glowing;

    private ObjModel(JsonObject json) {
        model = Identifier.parse(json.get("model").getAsString());
        materials = json.has("mtl_override") ? Identifier.parse(json.get("mtl_override").getAsString()) : null;
        flipTexture = json.has("flip_v") && json.get("flip_v").getAsBoolean();
        glowing = !json.has("emissive_ambient") || json.get("emissive_ambient").getAsBoolean();
    }

    public static void register() {
        UnbakedModelDeserializer.register(TYPE, ObjModel::read);
    }

    private static UnbakedModel read(JsonObject json, JsonDeserializationContext context) {
        JsonObject usual = json.deepCopy();
        usual.remove(TYPE_KEY);
        CuboidModel rest = context.deserialize(usual, CuboidModel.class);
        return new CuboidModel(new ObjModel(json), rest.guiLight(), rest.ambientOcclusion(), rest.transforms(),
                rest.textureSlots(), rest.parent());
    }

    @Override
    public QuadCollection bake(TextureSlots textures, ModelBaker baker, ModelState state, ModelDebugName name) {
        ObjFile file;
        Map<String, ObjFile.Look> looks;

        try (BufferedReader reader = open(model)) {
            file = ObjFile.read(reader);
        } catch (IOException e) {
            WdmLib.LOG.error("cannot read model {}", model, e);
            return QuadCollection.EMPTY;
        }

        try (BufferedReader reader = open(materials == null ? beside(file.materialFile) : materials)) {
            looks = ObjFile.readMaterials(reader);
        } catch (IOException e) {
            WdmLib.LOG.error("cannot read the materials of {}", model, e);
            return QuadCollection.EMPTY;
        }

        MutableMesh mesh = Renderer.get().mutableMesh();
        QuadEmitter quad = mesh.emitter();
        Matrix4fc turn = state.transformation().getMatrix();

        for (ObjFile.Face face : file.faces) {
            ObjFile.Look look = looks.getOrDefault(face.material(), ObjFile.Look.PLAIN);
            emit(quad, face, look, turn, textures, baker, name);
        }

        return new MeshQuadCollection(mesh.immutableCopy());
    }

    private void emit(QuadEmitter quad, ObjFile.Face face, ObjFile.Look look, Matrix4fc turn, TextureSlots textures,
                      ModelBaker baker, ModelDebugName name) {
        List<ObjFile.Corner> corners = face.corners();
        Vector3f flat = faceNormal(corners);
        turn.transformDirection(flat).normalize();

        for (int i = 0; i < CORNERS; i++) {
            // a triangle repeats its last corner
            ObjFile.Corner corner = corners.get(Math.min(i, corners.size() - 1));
            Vector3f position = new Vector3f(corner.position()).sub(0.5F, 0.5F, 0.5F);
            turn.transformPosition(position).add(0.5F, 0.5F, 0.5F);
            quad.pos(i, position);
            quad.color(i, look.color());

            Vector3f normal = corner.normal() == null ? flat
                    : turn.transformDirection(new Vector3f(corner.normal())).normalize();
            quad.normal(i, normal);

            float u = corner.texture() == null ? 0.0F : corner.texture().x;
            float v = corner.texture() == null ? 0.0F : corner.texture().y;
            quad.uv(i, u, flipTexture ? 1.0F - v : v);
        }

        quad.nominalFace(Direction.getApproximateNearest(flat.x, flat.y, flat.z));
        quad.shadeMode(ShadeMode.VANILLA);
        quad.materialBake(baker.materials().resolveSlot(textures, look.texture(), name), MutableQuadView.BAKE_NORMALIZED);

        if (glowing && look.glow() > 0) {
            quad.minLightmap(LightCoordsUtil.pack(look.glow(), look.glow()));
            quad.shadeDirectionOverride(Direction.UP);
        }

        quad.emit();
    }

    private static Vector3f faceNormal(List<ObjFile.Corner> corners) {
        Vector3f first = corners.get(0).position();
        Vector3f along = new Vector3f(corners.get(1).position()).sub(first);
        Vector3f across = new Vector3f(corners.get(2).position()).sub(first);
        Vector3f normal = along.cross(across);
        return normal.lengthSquared() < 1.0E-12F ? new Vector3f(0.0F, 1.0F, 0.0F) : normal.normalize();
    }

    /** Material files are named relative to the model. */
    private Identifier beside(String file) throws IOException {
        if (file == null) {
            throw new IOException("no mtllib in " + model);
        }

        if (file.contains(":")) {
            return Identifier.parse(file);
        }

        return model.withPath(path -> path.substring(0, path.lastIndexOf('/') + 1) + file);
    }

    private static BufferedReader open(Identifier file) throws IOException {
        return Minecraft.getInstance().getResourceManager().openAsReader(file);
    }
}
