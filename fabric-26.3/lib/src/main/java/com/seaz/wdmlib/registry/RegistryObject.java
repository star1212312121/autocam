package com.seaz.wdmlib.registry;

import java.util.function.Supplier;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.resources.Identifier;

/** Something a mod registers; it exists after its DeferredRegister has been registered. */
public final class RegistryObject<T> implements Supplier<T> {

    private final Identifier id;
    private final Supplier<? extends T> maker;
    private T value;
    private Holder<?> holder;

    RegistryObject(Identifier id, Supplier<? extends T> maker) {
        this.id = id;
        this.maker = maker;
    }

    <R> void make(Registry<R> registry) {
        value = maker.get();
        @SuppressWarnings("unchecked")
        R entry = (R) value;
        holder = Registry.registerForHolder(registry, id, entry);
    }

    public Identifier getId() {
        return id;
    }

    public boolean isPresent() {
        return value != null;
    }

    @Override
    public T get() {
        if (value == null) {
            throw new IllegalStateException(id + " is not registered yet");
        }

        return value;
    }

    /** The holder of the registry this was put in. */
    @SuppressWarnings("unchecked")
    public <R> Holder<R> holder() {
        return (Holder<R>) holder;
    }
}
