package com.seaz.wdmlib.data;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;

/** An object that a mod keeps on entities of one kind. Saved where Forge saved its capabilities, so old worlds keep theirs. */
public final class EntityCapability<T> {

    public static final String SAVED_AS = "ForgeCaps";

    private static final List<EntityCapability<?>> ALL = new CopyOnWriteArrayList<>();

    /** Every entity is one, see EntityMixin. */
    public interface Holder {

        Kept wdmlib$capabilities();
    }

    /** What one entity has. */
    public static final class Kept {

        private final Map<EntityCapability<?>, Object> objects = new HashMap<>();
        private CompoundTag saved = new CompoundTag();
    }

    private final String key;
    private final Class<? extends Entity> owner;
    private final Function<Entity, T> maker;
    private final Function<T, CompoundTag> save;
    private final BiConsumer<T, CompoundTag> load;

    private EntityCapability(String key, Class<? extends Entity> owner, Function<Entity, T> maker,
                             Function<T, CompoundTag> save, BiConsumer<T, CompoundTag> load) {
        this.key = key;
        this.owner = owner;
        this.maker = maker;
        this.save = save;
        this.load = load;
    }

    public static <T> EntityCapability<T> create(Identifier key, Class<? extends Entity> owner, Supplier<T> maker,
                                                 Function<T, CompoundTag> save, BiConsumer<T, CompoundTag> load) {
        return createFor(key, owner, entity -> maker.get(), save, load);
    }

    /** For objects that have to know their entity. */
    public static <T> EntityCapability<T> createFor(Identifier key, Class<? extends Entity> owner,
                                                    Function<Entity, T> maker, Function<T, CompoundTag> save,
                                                    BiConsumer<T, CompoundTag> load) {
        EntityCapability<T> capability = new EntityCapability<>(key.toString(), owner, maker, save, load);
        ALL.add(capability);
        return capability;
    }

    /** Null for entities of another kind. */
    @SuppressWarnings("unchecked")
    public T of(Entity entity) {
        if (!owner.isInstance(entity)) {
            return null;
        }

        Kept kept = ((Holder) entity).wdmlib$capabilities();
        T object = (T) kept.objects.get(this);

        if (object == null) {
            object = maker.apply(entity);
            kept.objects.put(this, object);
            read(object, kept.saved);
        }

        return object;
    }

    private void read(T object, CompoundTag saved) {
        if (saved.contains(key)) {
            load.accept(object, saved.getCompoundOrEmpty(key));
        }
    }

    @SuppressWarnings("unchecked")
    private void write(Kept kept, CompoundTag to) {
        Object object = kept.objects.get(this);

        if (object != null) {
            to.put(key, save.apply((T) object));
        }
    }

    /** What nobody asked for stays as it was read, also when its mod is gone. */
    public static CompoundTag saveAll(Kept kept) {
        CompoundTag all = kept.saved.copy();

        for (EntityCapability<?> capability : ALL) {
            capability.write(kept, all);
        }

        return all;
    }

    @SuppressWarnings("unchecked")
    public static void loadAll(Kept kept, CompoundTag saved) {
        kept.saved = saved;
        kept.objects.forEach((capability, object) -> ((EntityCapability<Object>) capability).read(object, saved));
    }

    /** Only what is named in {@code some} changes. */
    @SuppressWarnings("unchecked")
    public static void loadSome(Kept kept, CompoundTag some) {
        CompoundTag saved = kept.saved.copy();

        for (String name : some.keySet()) {
            saved.put(name, some.get(name));
        }

        kept.saved = saved;
        kept.objects.forEach((capability, object) -> ((EntityCapability<Object>) capability).read(object, some));
    }
}
