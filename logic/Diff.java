package logic;

import java.util.List;
import shapes.Shape;

public record Diff(long from, long to, List<Change> changes) {
    public Diff { changes = List.copyOf(changes); }

    public boolean structural() {
        return changes.stream().anyMatch(c -> c.before() == null || c.after() == null);
    }

    /** Удаляем слои с конца, а вставляем с начала, чтобы не сбить индексы. */
    public void applyTo(List<Shape> layers) {
        if (changes.isEmpty()) return;
        if (changes.get(0).after() == null) {
            for (int i = changes.size()-1; i >= 0; i--)
                layers.remove(changes.get(i).index());
        } else {
            for (Change c : changes) {
                if (c.before() == null) layers.add(c.index(), c.after());
                else layers.set(c.index(), c.after());
            }
        }
    }

    /** При добавлении before равен null, при удалении — after. */
    public record Change(int index, Shape before, Shape after) {
        Change reverse() { return new Change(index, after, before); }
    }
}
