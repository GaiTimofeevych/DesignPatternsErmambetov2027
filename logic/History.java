package logic;

import java.util.*;

/** Пустая или отклонённая команда сохраняет возможность повтора. */
final class History {
    private final ShapeList receiver;
    private final Deque<Command> done = new ArrayDeque<>();
    private final Deque<Command> undone = new ArrayDeque<>();
    private long version, lastId;

    History(ShapeList receiver) { this.receiver = receiver; }
    long version() { return version; }
    boolean canUndo() { return !done.isEmpty(); }
    boolean canRedo() { return !undone.isEmpty(); }

    Diff execute(Command command) {
        Diff diff = command.execute(receiver, version, lastId + 1);
        if (diff == null) return null;
        done.push(command);
        undone.clear();
        lastId = version = diff.to();
        return diff;
    }

    Diff undo() {
        if (!canUndo()) return null;
        Diff diff = done.peek().undo(receiver);
        undone.push(done.pop());
        version = diff.to();
        return diff;
    }

    Diff redo() {
        if (!canRedo()) return null;
        Diff diff = undone.peek().redo(receiver);
        done.push(undone.pop());
        version = diff.to();
        return diff;
    }
}
