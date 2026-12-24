package logic;

import java.util.List;
import shapes.Shape;

public record Diff(long from, long to, List<Change> changes) {
    public Diff { changes = List.copyOf(changes); }

    public boolean structural() {
        return changes.stream().anyMatch(c -> c.before() == null || c.after() == null);
    }

    /** Replay one model event on a mutable list in the source version's layer order.
     * Insert from the bottom up and remove from the top down to preserve indices.
     */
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

    /** Missing before denotes insertion, missing after denotes deletion. */
    public record Change(int index, Shape before, Shape after) {
        Change reverse() { return new Change(index, after, before); }
    }
}
