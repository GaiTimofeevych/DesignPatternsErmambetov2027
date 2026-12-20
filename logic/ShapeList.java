package logic;

import java.util.*;
import java.util.function.UnaryOperator;
import logic.Diff.Change;
import shapes.*;

final class ShapeList {
    private final List<Shape> layers = new ArrayList<>();

    int size() { return layers.size(); }
    Shape get(int i) { return layers.get(i); }
    List<Shape> snapshot() { return List.copyOf(layers); }

    int hit(Pt p) {
        for (int i = size()-1; i >= 0; i--)
            if (get(i).includes(p)) return i;
        return -1;
    }

    List<Change> plan(Collection<Integer> group, UnaryOperator<Shape> operation) {
        List<Change> changes = new ArrayList<>();
        for (int i : new TreeSet<>(group)) {
            Shape old = get(i);
            Shape next = operation.apply(old);
            if (old != next) changes.add(new Change(i, old, next));
        }
        return List.copyOf(changes);
    }

    // Internal batches are homogeneous, unique and sorted by original layer.
    void apply(List<Change> changes) {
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
}
