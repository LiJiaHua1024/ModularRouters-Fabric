package me.desht.modularrouters.porting.bus;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/** Small synchronous event bus preserving the semantics Modular Routers uses internally. */
public class SimpleEventBus {
    private record Listener(Object owner, Method method, Class<?> eventType) {
        void invoke(Event event) throws Exception {
            method.invoke(owner, event);
        }
    }

    private final List<Listener> listeners = new CopyOnWriteArrayList<>();
    private final Map<Class<?>, List<Listener>> byType = new ConcurrentHashMap<>();

    public void register(Object owner) {
        for (Method method : owner.getClass().getMethods()) {
            if (!method.isAnnotationPresent(SubscribeEvent.class) || method.getParameterCount() != 1) continue;
            Class<?> eventType = method.getParameterTypes()[0];
            if (!Event.class.isAssignableFrom(eventType)) continue;
            method.setAccessible(true);
            Listener listener = new Listener(owner, method, eventType);
            listeners.add(listener);
            byType.computeIfAbsent(eventType, k -> new ArrayList<>()).add(listener);
        }
    }

    public void unregister(Object owner) {
        List<Listener> removed = listeners.stream().filter(listener -> listener.owner() == owner).toList();
        listeners.removeIf(listener -> listener.owner() == owner);
        for (Listener listener : removed) {
            List<Listener> typed = byType.get(listener.eventType());
            if (typed != null) typed.remove(listener);
        }
    }

    public <T extends Event> T post(T event) {
        for (Listener listener : listeners) {
            if (listener.eventType().isAssignableFrom(event.getClass())) {
                try {
                    listener.invoke(event);
                } catch (Exception e) {
                    throw new RuntimeException("Exception in Modular Routers event listener", e);
                }
            }
        }
        return event;
    }
}
