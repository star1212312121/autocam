package com.seaz.wdmlib.event;

import java.io.Serializable;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.lang.invoke.SerializedLambda;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

/**
 * Hands events to listeners, used like Forge's bus. One difference: a listener gets exactly the class it names and not
 * its subclasses, so asking for an abstract event is an error.
 */
public final class EventBus {

    /** Serializable, because only then a lambda can tell which event it takes. */
    @FunctionalInterface
    public interface Listener<T extends Event> extends Consumer<T>, Serializable {
    }

    private record Entry(Object owner, EventPriority priority, boolean receiveCanceled, Consumer<Event> work) {
    }

    private static final Entry[] NONE = {};

    private final Map<Class<?>, Entry[]> listeners = new ConcurrentHashMap<>();

    public <T extends Event> void addListener(Listener<T> listener) {
        addListener(EventPriority.NORMAL, listener);
    }

    public <T extends Event> void addListener(EventPriority priority, Listener<T> listener) {
        addListener(priority, false, listener);
    }

    @SuppressWarnings("unchecked")
    public <T extends Event> void addListener(EventPriority priority, boolean receiveCanceled, Listener<T> listener) {
        add(eventOf(listener), new Entry(listener, priority, receiveCanceled, (Consumer<Event>) (Consumer<?>) listener));
    }

    /** For a listener that is not a lambda or is not known by its event. */
    @SuppressWarnings("unchecked")
    public <T extends Event> void addListener(EventPriority priority, boolean receiveCanceled, Class<T> event,
                                              Consumer<T> listener) {
        add(event, new Entry(listener, priority, receiveCanceled, (Consumer<Event>) (Consumer<?>) listener));
    }

    /** All methods with {@link SubscribeEvent}: the static ones of a class, or the others of an object. */
    public void register(Object target) {
        boolean isClass = target instanceof Class<?>;
        Class<?> type = isClass ? (Class<?>) target : target.getClass();
        boolean found = false;

        for (Method method : type.getDeclaredMethods()) {
            SubscribeEvent wish = method.getAnnotation(SubscribeEvent.class);

            if (wish != null && Modifier.isStatic(method.getModifiers()) == isClass) {
                add(method.getParameterTypes()[0], new Entry(target, wish.priority(), wish.receiveCanceled(),
                        caller(method, isClass ? null : target)));
                found = true;
            }
        }

        if (!found) {
            throw new IllegalArgumentException(type + " has no method with @SubscribeEvent");
        }
    }

    public void unregister(Object target) {
        listeners.replaceAll((event, entries) -> {
            List<Entry> left = new ArrayList<>(List.of(entries));
            left.removeIf(entry -> entry.owner() == target);
            return left.toArray(NONE);
        });
    }

    private void add(Class<?> event, Entry entry) {
        if (Modifier.isAbstract(event.getModifiers())) {
            throw new IllegalArgumentException(event + " is never sent itself, name one of its subclasses");
        }

        listeners.merge(event, new Entry[] {entry}, (old, added) -> {
            List<Entry> all = new ArrayList<>(List.of(old));
            all.add(entry);
            all.sort(Comparator.comparing(Entry::priority));
            return all.toArray(NONE);
        });
    }

    private static Consumer<Event> caller(Method method, Object target) {
        MethodHandle handle;

        try {
            method.setAccessible(true);
            handle = MethodHandles.lookup().unreflect(method);
        } catch (IllegalAccessException e) {
            throw new IllegalArgumentException(method + " cannot be called", e);
        }

        MethodHandle call = (target == null ? handle : handle.bindTo(target))
                .asType(MethodType.methodType(void.class, Event.class));

        return event -> {
            try {
                call.invokeExact(event);
            } catch (RuntimeException | Error e) {
                throw e;
            } catch (Throwable e) {
                throw new IllegalStateException(method + " failed", e);
            }
        };
    }

    private static Class<?> eventOf(Listener<?> listener) {
        try {
            Method method = listener.getClass().getDeclaredMethod("writeReplace");
            method.setAccessible(true);
            SerializedLambda lambda = (SerializedLambda) method.invoke(listener);
            return MethodType.fromMethodDescriptorString(lambda.getInstantiatedMethodType(),
                    listener.getClass().getClassLoader()).parameterType(0);
        } catch (ReflectiveOperationException e) {
            throw new IllegalArgumentException(listener + " is not a lambda or method reference", e);
        }
    }

    /** False when posting this event would reach nobody. */
    public boolean wants(Class<? extends Event> event) {
        return listeners.getOrDefault(event, NONE).length > 0;
    }

    /** True if a listener canceled it. */
    public boolean post(Event event) {
        for (Entry entry : listeners.getOrDefault(event.getClass(), NONE)) {
            if (!event.isCanceled() || entry.receiveCanceled()) {
                entry.work().accept(event);
            }
        }

        return event.isCanceled();
    }
}
