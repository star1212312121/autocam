package com.seaz.wdmlib.client.event;

import com.seaz.wdmlib.event.Event;
import net.minecraft.client.renderer.texture.TextureAtlas;

public abstract class TextureStitchEvent extends Event {

    /** An atlas was made anew: sprites kept from before are useless. */
    public static final class Post extends TextureStitchEvent {

        private final TextureAtlas atlas;

        public Post(TextureAtlas atlas) {
            this.atlas = atlas;
        }

        public TextureAtlas getAtlas() {
            return atlas;
        }
    }
}
