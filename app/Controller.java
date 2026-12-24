package app;

import java.nio.file.Path;
import java.util.Objects;
import java.util.function.BooleanSupplier;
import logic.*;
import shapes.*;

/** Owns the editable document and decides which requests may change it. */
public final class Controller implements Editing {
    public enum State { CLEAN, DIRTY, BUSY, CLOSED }

    private final Dialogs dialogs;
    private final DocumentFiles files;
    private final DrawFormat format;
    private Drawing drawing;
    private Selection selection;
    private Gesture gesture;
    private Path path;
    private long saved;
    private boolean busy, closed, editing;
    private Runnable onStateChange = () -> {};

    private final Subscriber updateSelection = diff -> selection = selection.after(diff);

    public Controller(Dialogs dialogs, FilesStore store, DrawFormat format, PngRenderer png) {
        this.dialogs = dialogs;
        this.format = format;
        this.files = new DocumentFiles(dialogs, store, format, png);
        format.seal();
        install(new Drawing(500, 380), null);
    }

    public void onStateChange(Runnable listener) {
        onStateChange = Objects.requireNonNull(listener);
    }

    public Drawing.Read document() { return drawing.read(); }
    public Path path() { return path; }
    public State state() {
        if (closed) return State.CLOSED;
        if (busy) return State.BUSY;
        return drawing.version() == saved ? State.CLEAN : State.DIRTY;
    }

    public Selection selection() { return selection; }

    private void select(Selection next) {
        selection = next;
        onStateChange.run();
    }

    public void selectAll() {
        if (available(Action.ALL)) select(selection.all());
    }

    public void clearSelection() {
        if (available(Action.CLEAR)) select(Selection.empty(document()));
    }

    public boolean selectAt(Pt point, boolean extend) {
        if (!available(Action.EDIT) || gesture != null) return false;
        int hit = drawing.hit(point);
        Selection next = selection.pick(hit, extend);
        select(next);
        return hit >= 0 && selection == next;
    }

    public Gesture beginGesture(Drawing.Read owner) {
        if (owner != document() || !available(Action.EDIT) || gesture != null) return null;
        Gesture started = new Gesture();
        gesture = started;
        onStateChange.run();
        return gesture == started ? started : null;
    }

    public void endGesture(Gesture owner) {
        if (owner == null || owner != gesture || !available(Action.EDIT)) return;
        gesture = null;
        onStateChange.run();
    }

    public boolean available(Action action) {
        if (editing || busy || closed) return false;
        boolean ready = gesture == null;
        boolean selected = !selection.indices().isEmpty();
        return switch (action) {
            case UNDO -> ready && drawing.canUndo();
            case REDO -> ready && drawing.canRedo();
            case ALL -> ready && drawing.size() > 0;
            case DELETE, CLEAR, MOVE, COLOR -> ready && selected;
            case ADD, EXPORT -> ready;
            case FILL -> ready && selection.canFill();
            case SAVE -> state() == State.DIRTY || path == null;
            case NEW, OPEN, SAVE_AS, QUIT, EDIT -> true;
        };
    }

    /** The next tool style is separate from changes to the current selection. */
    public boolean canSetStyle(Action action, boolean toolActive, boolean toolFillable) {
        if (action != Action.COLOR && action != Action.FILL) return false;
        if (!toolActive) return available(action);
        return available(Action.ADD) && (action == Action.COLOR || toolFillable);
    }

    private boolean edit(Action action, Runnable request) {
        if (!available(action)) return false;
        editing = true;
        long before = drawing.version();
        try {
            request.run();
            return drawing.version() != before;
        } finally {
            editing = false;
            if (drawing.version() != before) onStateChange.run();
        }
    }

    public boolean add(Shape shape) {
        return edit(Action.ADD, () -> {
            if (!format.supports(shape)) throw new IllegalArgumentException("Тип не зарегистрирован");
            drawing.add(shape);
        });
    }

    private boolean current(Selection group) {
        return group == selection && group.document() == document() && group.version() == drawing.version()
                && !group.indices().isEmpty();
    }

    public boolean delete(Selection group) {
        return current(group) && edit(Action.DELETE, () -> drawing.delete(group.indices()));
    }
    public boolean move(Selection group, Shift shift) {
        return current(group) && edit(Action.MOVE, () -> drawing.move(group.indices(), shift));
    }
    public boolean style(Selection group, StyleChange change) {
        Action action = change.changesColor() ? Action.COLOR : Action.FILL;
        return current(group) && edit(action, () -> drawing.style(group.indices(), change));
    }

    public boolean undo() { return edit(Action.UNDO,drawing::undo); }
    public boolean redo() { return edit(Action.REDO,drawing::redo); }

    private boolean perform(Action action, BooleanSupplier task) {
        if (!available(action)) return false;
        busy = true;
        try {
            onStateChange.run();
            return task.getAsBoolean();
        } finally {
            busy = false;
            onStateChange.run();
        }
    }

    private boolean saveTo(Path target) {
        Path written = files.save(document(), target);
        if (written == null) return false;
        path = written;
        saved = drawing.version();
        return true;
    }

    private boolean mayReplace() {
        if (drawing.version() == saved) return true;
        return switch (dialogs.confirmChanges()) {
            case DISCARD -> true;
            case CANCEL -> false;
            case SAVE -> saveTo(path);
        };
    }

    private boolean install(Drawing next, Path source) {
        if (drawing != null) drawing.unsubscribe(updateSelection);
        drawing = next;
        gesture = null;
        selection = Selection.empty(document());
        drawing.subscribe(updateSelection);
        path = source;
        saved = next.version();
        return true;
    }

    public boolean save() { return perform(Action.SAVE, () -> saveTo(path)); }
    public boolean saveAs() { return perform(Action.SAVE_AS, () -> saveTo(null)); }
    public boolean export() { return perform(Action.EXPORT, () -> files.export(document(), path)); }

    public boolean open() {
        return perform(Action.OPEN, () -> {
            Path source = dialogs.chooseOpen();
            if (source == null || !mayReplace()) return false;
            var opened = files.open(source);
            return opened != null && install(opened.drawing(), opened.path());
        });
    }

    public boolean create(int width, int height) {
        return perform(Action.NEW, () -> {
            Drawing next = new Drawing(width, height);
            return mayReplace() && install(next, null);
        });
    }

    public boolean quit() {
        return perform(Action.QUIT, () -> closed = mayReplace());
    }
}
