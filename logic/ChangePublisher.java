package logic;

import java.util.*;

/** Listeners added or removed during delivery affect the next event. */
final class ChangePublisher implements Publisher {
    private final Set<Subscriber> listeners = new LinkedHashSet<>();

    public void subscribe(Subscriber listener) { listeners.add(Objects.requireNonNull(listener)); }
    public void unsubscribe(Subscriber listener) { listeners.remove(listener); }

    void publish(Diff diff) {
        for (Subscriber listener : List.copyOf(listeners)) {
            try { listener.changed(diff); }
            catch (RuntimeException error) {
                System.getLogger("Drawing").log(System.Logger.Level.WARNING, "Сбой подписчика", error);
            }
        }
    }
}
