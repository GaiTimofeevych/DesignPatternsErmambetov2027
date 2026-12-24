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

    void apply(Diff diff) { diff.applyTo(layers); }
    void load(List<Shape> values) { layers.addAll(values); }
}
