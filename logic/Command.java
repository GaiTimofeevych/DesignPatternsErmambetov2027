package logic;

import java.util.*;
import logic.Diff.Change;
import shapes.Shape;
import shapes.Shift;

/** A command plans once. Redo replays the original values and layer indices. */
abstract sealed class Command {
    private Diff result;

    abstract List<Change> plan(ShapeList receiver);

    final Diff execute(ShapeList receiver, long from, long to) {
        List<Change> changes = plan(receiver);
        if (changes.isEmpty()) return null;
        result = new Diff(from, to, changes);
        return redo(receiver);
    }

    final Diff undo(ShapeList receiver) {
        var inverse = result.changes().stream().map(Change::reverse).toList();
        Diff rollback = new Diff(result.to(), result.from(), inverse);
        receiver.apply(rollback);
        return rollback;
    }

    final Diff redo(ShapeList receiver) {
        receiver.apply(result);
        return result;
    }

    static final class Add extends Command {
        private final Shape shape;
        Add(Shape shape) { this.shape = Objects.requireNonNull(shape); }
        @Override List<Change> plan(ShapeList receiver) {
            return List.of(new Change(receiver.size(), null, shape));
        }
    }

    abstract static sealed class Group extends Command {
        private final List<Integer> group;
        Group(Collection<Integer> group) { this.group = List.copyOf(group); }
        abstract Shape transform(Shape shape);
        @Override final List<Change> plan(ShapeList receiver) {
            return receiver.plan(group, this::transform);
        }
    }

    static final class Delete extends Group {
        Delete(Collection<Integer> group) { super(group); }
        @Override Shape transform(Shape shape) { return null; }
    }

    static final class Move extends Group {
        private final Shift shift;
        Move(Collection<Integer> group, Shift shift) {
            super(group);
            this.shift = Objects.requireNonNull(shift);
        }
        @Override Shape transform(Shape shape) { return shape.move(shift); }
    }

    static final class Style extends Group {
        private final Integer rgb;
        private final Boolean fill;
        Style(Collection<Integer> group, Integer rgb, Boolean fill) {
            super(group);
            this.rgb = rgb;
            this.fill = fill;
        }
        @Override Shape transform(Shape shape) { return shape.style(rgb, fill); }
    }
}
