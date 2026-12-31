package com.seaz.wdmlib.client.event;

import com.seaz.wdmlib.event.Event;
import java.util.function.Consumer;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;

/** Loading of models. */
public abstract class ModelEvent extends Event {

    /** For models that no block or item names; {@link com.seaz.wdmlib.client.model.BakedModel#get} finds them later. */
    public static final class RegisterAdditional extends ModelEvent {

        private final ResourceManager resources;
        private final Consumer<Identifier> registry;

        public RegisterAdditional(ResourceManager resources, Consumer<Identifier> registry) {
            this.resources = resources;
            this.registry = registry;
        }

        /** The packs being loaded now. */
        public ResourceManager getResourceManager() {
            return resources;
        }

        /** The name of a file below models/, without the ending. */
        public void register(Identifier model) {
            registry.accept(model);
        }
    }

    /** All models are new. Comes on the render thread. */
    public static final class BakingCompleted extends ModelEvent {
    }
}
