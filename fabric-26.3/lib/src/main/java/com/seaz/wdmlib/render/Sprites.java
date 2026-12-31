package com.seaz.wdmlib.render;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.data.AtlasIds;
import net.minecraft.resources.Identifier;

/** Finds pictures that 1.20.1 kept in its one block atlas; those of items have an atlas of their own now. */
public final class Sprites {

    private Sprites() {
    }

    /** Draw it with a render type of {@code sprite.atlasLocation()}. */
    public static TextureAtlasSprite get(Identifier name) {
        Identifier atlas = name.getPath().startsWith("item/") ? AtlasIds.ITEMS : AtlasIds.BLOCKS;
        return Minecraft.getInstance().getAtlasManager().getAtlasOrThrow(atlas).getSprite(name);
    }

    /** Across the picture in the old sixteenths. */
    public static float u(TextureAtlasSprite sprite, double sixteenths) {
        return sprite.getU((float) sixteenths / 16.0F);
    }

    public static float v(TextureAtlasSprite sprite, double sixteenths) {
        return sprite.getV((float) sixteenths / 16.0F);
    }
}
