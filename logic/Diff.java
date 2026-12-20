package logic;

import java.util.List;
import shapes.Shape;

public record Diff(long from, long to, List<Change> changes) {
    public Diff { changes = List.copyOf(changes); }

    /** Missing before denotes insertion, missing after denotes deletion. */
    public record Change(int index, Shape before, Shape after) {
        Change reverse() { return new Change(index, after, before); }
    }
}
