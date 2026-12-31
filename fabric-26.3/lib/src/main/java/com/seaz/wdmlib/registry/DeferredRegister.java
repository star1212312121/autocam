package com.seaz.wdmlib.registry;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.function.Supplier;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;

/** Collects what a mod wants to register and hands it to the game when {@link #register()} is called. */
public final class DeferredRegister<T> {

    /** 26.3 wants items and blocks to know their id while they are being made. */
    private static final ThreadLocal<Identifier> CURRENT = new ThreadLocal<>();

    private final Registry<T> registry;
    private final String modId;
    private final List<RegistryObject<? extends T>> entries = new ArrayList<>();

    private boolean registered;

    private DeferredRegister(Registry<T> registry, String modId) {
        this.registry = registry;
        this.modId = modId;
    }

    public static <T> DeferredRegister<T> create(Registry<T> registry, String modId) {
        return new DeferredRegister<>(registry, modId);
    }

    @SuppressWarnings("unchecked")
    public static <T> DeferredRegister<T> create(ResourceKey<? extends Registry<T>> registry, String modId) {
        Registry<T> found = (Registry<T>) BuiltInRegistries.REGISTRY.getValue(registry.identifier());

        if (found == null) {
            throw new IllegalArgumentException("no registry " + registry.identifier());
        }

        return new DeferredRegister<>(found, modId);
    }

    public <I extends T> RegistryObject<I> register(String name, Supplier<? extends I> maker) {
        if (registered) {
            throw new IllegalStateException(modId + ":" + name + " comes after register()");
        }

        RegistryObject<I> entry = new RegistryObject<>(Identifier.fromNamespaceAndPath(modId, name), maker);
        entries.add(entry);
        return entry;
    }

    public Collection<RegistryObject<? extends T>> getEntries() {
        return Collections.unmodifiableList(entries);
    }

    /** Blocks have to go before their items, and both before the block entity types. */
    public void register() {
        registered = true;

        for (RegistryObject<? extends T> entry : entries) {
            CURRENT.set(entry.getId());

            try {
                entry.make(registry);
            } finally {
                CURRENT.remove();
            }
        }
    }

    /** For mods with a register of their own: makes one entry while its id is known to the helpers below. */
    public static <I> I withId(Identifier id, Supplier<? extends I> maker) {
        Identifier before = CURRENT.get();
        CURRENT.set(id);

        try {
            return maker.get();
        } finally {
            if (before == null) {
                CURRENT.remove();
            } else {
                CURRENT.set(before);
            }
        }
    }

    /** Use instead of {@code new Item.Properties()} inside a registration. */
    public static Item.Properties itemProperties() {
        return new Item.Properties().setId(ResourceKey.create(net.minecraft.core.registries.Registries.ITEM, id()));
    }

    /** Gives the block being registered its id. */
    public static BlockBehaviour.Properties blockProperties(BlockBehaviour.Properties properties) {
        return properties.setId(ResourceKey.create(net.minecraft.core.registries.Registries.BLOCK, id()));
    }

    public static <B extends BlockEntity> BlockEntityType<B> blockEntity(
            BlockEntityType.BlockEntitySupplier<? extends B> maker, Block... blocks) {
        return new BlockEntityType<>(maker, Set.of(blocks));
    }

    /** Use instead of the name in {@code EntityType.Builder.build(name)}. */
    public static ResourceKey<EntityType<?>> entityKey() {
        return ResourceKey.create(net.minecraft.core.registries.Registries.ENTITY_TYPE, id());
    }

    private static Identifier id() {
        Identifier id = CURRENT.get();

        if (id == null) {
            throw new IllegalStateException("item and block properties can only be made while registering");
        }

        return id;
    }
}
