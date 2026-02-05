package br.amparo.gestaoturma.util;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Pequeno barramento de eventos para notificações entre janelas.
 */
public class EventBus {

    public interface Listener {
        void onEvent(String event);
    }

    private static final List<Listener> listeners = new CopyOnWriteArrayList<>();

    public static void addListener(Listener l) {
        listeners.add(l);
    }

    public static void removeListener(Listener l) {
        listeners.remove(l);
    }

    public static void fire(String event) {
        for (Listener l : listeners) {
            try { l.onEvent(event); } catch (Exception ignored) {}
        }
    }
}
