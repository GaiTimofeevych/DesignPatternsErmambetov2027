package app;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.BooleanSupplier;
import logic.*;
import shapes.Pt;
import shapes.Shape;
import shapes.Shift;

/** Single UI thread. Only private functions receive write access to the active model. */
public final class Controller {
    public enum State { CLEAN, DIRTY, BUSY, CLOSED }
    public enum Action { NEW, OPEN, SAVE, SAVE_AS, EXPORT, QUIT, UNDO, REDO, ALL, CLEAR, DELETE, EDIT, ADD, MOVE, COLOR, FILL }
    @FunctionalInterface public interface Png { byte[] render(Drawing.Read document) throws IOException; }

    private final Dialogs dialogs;
    private final FilesStore files;
    private final DrawFormat format;
    private final Png png;
    private Drawing drawing;
    private Selection selection;
    private Gesture gesture;

    /** Only the current instance is accepted. Even Undo does not revive an old selection. */
    public record Selection(Drawing.Read document, long version, Set<Integer> indices) {
        public Selection { indices = Set.copyOf(indices); }
    }

    /** Only the owner of the current pointer gesture can release it. */
    public static final class Gesture { private Gesture() {} }
    private Path path;
    private long saved;
    private boolean busy, closed, editing;
    private Runnable onStateChange = () -> {};

    private final Subscriber updateSelection = diff ->
            select(diff.structural() ? Set.of() : selection.indices());

    /** The view re-reads available actions after each stable change of state. */
    public void onStateChange(Runnable listener) { onStateChange = java.util.Objects.requireNonNull(listener); }

    public Controller(Dialogs dialogs, FilesStore files, DrawFormat format, Png png) {
        this.dialogs = dialogs;
        this.files = files;
        this.format = format;
        this.png = png;
        format.seal();
        install(new Drawing(500,380),null);
    }

    public Drawing.Read document() { return drawing.read(); }
    public Path path() { return path; }
    public State state() {
        if (closed) return State.CLOSED;
        if (busy) return State.BUSY;
        return drawing.version()==saved ? State.CLEAN : State.DIRTY;
    }

    public Selection selection() { return selection; }

    private void select(Set<Integer> indices) {
        selection = new Selection(document(),drawing.version(),indices);
        // edit() and perform() already notify once their whole operation has finished.
        if (!editing && !busy) onStateChange.run();
    }

    public void selectAll() {
        if (!available(Action.ALL)) return;
        var all = new TreeSet<Integer>();
        for (int i=0; i<drawing.size(); i++) all.add(i);
        select(all);
    }

    public void clearSelection() {
        if (available(Action.CLEAR)) select(Set.of());
    }

    public boolean selectAt(Pt point, boolean shift) {
        if (!available(Action.EDIT) || gesture!=null) return false;
        int hit = drawing.hit(point);
        var indices = new TreeSet<>(selection.indices());
        if (!shift && !indices.contains(hit)) indices.clear();
        if (hit>=0) indices.add(hit);
        select(indices);
        return hit>=0;
    }

    public Gesture beginGesture() {
        if (!available(Action.EDIT) || gesture!=null) return null;
        Gesture started = new Gesture();
        gesture = started;
        onStateChange.run();
        return gesture==started ? started : null;
    }

    public void endGesture(Gesture owner) {
        if (owner==null || owner!=gesture || !available(Action.EDIT)) return;
        gesture = null;
        onStateChange.run();
    }

    public boolean available(Action action) {
        if (editing || busy || closed) return false;
        boolean ready = gesture==null;
        boolean selected = !selection.indices().isEmpty();
        return switch (action) {
            case UNDO -> ready && drawing.canUndo();
            case REDO -> ready && drawing.canRedo();
            case ALL -> ready && drawing.size()>0;
            case DELETE, CLEAR, MOVE -> ready && selected;
            case ADD, EXPORT -> ready;
            case COLOR -> ready && selected;
            case FILL -> ready && selected && selection.indices().stream().anyMatch(i -> drawing.get(i).fillable());
            case SAVE -> state()==State.DIRTY || path==null;
            default -> true;
        };
    }

    /** The next tool style is separate from changes to the current selection. */
    public boolean canSetStyle(Action action, boolean toolActive, boolean toolFillable) {
        if (action!=Action.COLOR && action!=Action.FILL) return false;
        if (!toolActive) return available(action);
        return available(Action.ADD) && (action==Action.COLOR || toolFillable);
    }

    private boolean edit(Action action, Runnable request) {
        if (!available(action)) return false;
        editing = true;
        long before = drawing.version();
        try {
            request.run();
            return drawing.version()!=before;
        } finally {
            editing = false;
            if (drawing.version()!=before) onStateChange.run();
        }
    }

    public boolean add(Shape shape) {
        return edit(Action.ADD,() -> {
            if (!format.supports(shape)) throw new IllegalArgumentException("Тип не зарегистрирован");
            drawing.add(shape);
        });
    }

    private boolean current(Selection group) {
        return group==selection && group.document()==document() && group.version()==drawing.version()
                && !group.indices().isEmpty();
    }

    public boolean delete(Selection group) {
        return current(group) && edit(Action.DELETE,() -> drawing.delete(group.indices()));
    }
    public boolean move(Selection group, Shift shift) {
        return current(group) && edit(Action.MOVE,() -> drawing.move(group.indices(),shift));
    }
    public boolean style(Selection group, Integer rgb, Boolean fill) {
        if (!current(group) || (rgb==null && fill==null)) return false;
        return edit(fill==null ? Action.COLOR : Action.FILL,() -> drawing.style(group.indices(),rgb,fill));
    }
    public boolean undo() { return edit(Action.UNDO,drawing::undo); }
    public boolean redo() { return edit(Action.REDO,drawing::redo); }

    private boolean perform(Action action, BooleanSupplier task) {
        if (!available(action)) return false;
        busy = true;
        try {
            onStateChange.run();
            return task.getAsBoolean();
        }
        finally {
            busy = false;
            onStateChange.run();
        }
    }

    private boolean write(Path target, boolean export) {
        Drawing.Read source = document();
        long version = source.version();
        boolean ask = target==null;
        while (true) {
            if (target==null) target = dialogs.chooseSave(export ? "png" : "draw");
            if (target==null) return false;
            try {
                if (export && path!=null && files.same(target,path))
                    throw new IllegalArgumentException("Выберите другое имя для PNG");
                if (ask && files.exists(target) && !dialogs.overwrite(target)) return false;
                if (export) {
                    files.write(target, png.render(source));
                    return true;
                }
                files.writeText(target, format.encode(source));
                path = target;
                saved = version;
                return source==document() && source.version()==version;
            } catch (IOException | IllegalArgumentException | SecurityException e) {
                switch (dialogs.recover(target,"Запись — " + e.getMessage())) {
                    case CANCEL -> { return false; }
                    case OTHER -> { target = null; ask = true; }
                    case RETRY -> { }
                }
            }
        }
    }

    private boolean mayReplace() {
        if (drawing.version()==saved) return true;
        return switch (dialogs.confirmChanges()) {
            case DISCARD -> true;
            case CANCEL -> false;
            case SAVE -> write(path,false);
        };
    }

    private boolean install(Drawing next, Path source) {
        if (drawing != null) drawing.unsubscribe(updateSelection);
        drawing = next;
        gesture = null;
        select(Set.of());
        drawing.subscribe(updateSelection);
        path = source;
        saved = next.version();
        return true;
    }

    public boolean save() { return perform(Action.SAVE, () -> write(path,false)); }
    public boolean saveAs() { return perform(Action.SAVE_AS, () -> write(null,false)); }
    public boolean export() { return perform(Action.EXPORT, () -> write(null,true)); }

    public boolean open() {
        return perform(Action.OPEN, () -> {
            Path source = dialogs.chooseOpen();
            if (source==null || !mayReplace()) return false;
            while (source!=null) {
                try { return install(format.decode(files.read(source)),source); }
                catch (IOException | IllegalArgumentException | SecurityException e) {
                    switch (dialogs.recover(source,"Чтение — " + e.getMessage())) {
                        case CANCEL -> { return false; }
                        case OTHER -> source = dialogs.chooseOpen();
                        case RETRY -> { }
                    }
                }
            }
            return false;
        });
    }

    public boolean create(int width, int height) {
        return perform(Action.NEW, () -> {
            Drawing next = new Drawing(width,height);
            return mayReplace() && install(next,null);
        });
    }

    public boolean quit() {
        return perform(Action.QUIT, () -> closed = mayReplace());
    }
}
