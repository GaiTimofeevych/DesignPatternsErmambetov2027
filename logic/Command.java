package logic;

import java.util.List;
import logic.Diff.Change;

/** A reversible layer edit. The receiver is supplied by the owning document. */
record Command(long from, long to, List<Change> changes) {
    Command { changes = List.copyOf(changes); }

    Diff execute(ShapeList receiver) {
        receiver.apply(changes);
        return new Diff(from, to, changes);
    }

    Diff undo(ShapeList receiver) {
        List<Change> inverse = changes.stream().map(Change::reverse).toList();
        receiver.apply(inverse);
        return new Diff(to, from, inverse);
    }
}
