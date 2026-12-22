package logic;

import java.util.*;
import logic.Diff.Change;
import shapes.*;

/** Single-threaded document. Listeners may read or unsubscribe, never edit. */
public final class Drawing implements Iterable<Shape>, Publisher {
    private final int width, height;
    private final ShapeList layers = new ShapeList();
    private final ChangePublisher events = new ChangePublisher();
    private boolean editing;
    private final History history = new History(layers);

    private final Read read = new Read();
    public Read read() { return read; }

    /** Stable live projection. This is a different object, never a castable Drawing. */
    public final class Read implements Iterable<Shape>, Publisher {
        private Read() {}
        public int width() { return width; }
        public int height() { return height; }
        public int size() { return layers.size(); }
        public Shape get(int index) { return layers.get(index); }
        public int hit(Pt p) { return layers.hit(p); }
        public long version() { return history.version(); }
        public List<Shape> snapshot() { return layers.snapshot(); }
        public Iterator<Shape> iterator() { return Drawing.this.iterator(); }
        public void subscribe(Subscriber listener) { Drawing.this.subscribe(listener); }
        public void unsubscribe(Subscriber listener) { Drawing.this.unsubscribe(listener); }
    }

    public Drawing(int width, int height) {
        if (width < 1 || height < 1 || width > 4096 || height > 4096)
            throw new IllegalArgumentException("Размер холста вне 1–4096");
        this.width = width;
        this.height = height;
    }

    public int width() { return width; }
    public int height() { return height; }
    public int size() { return layers.size(); }
    public Shape get(int index) { return layers.get(index); }
    public int hit(Pt p) { return layers.hit(p); }
    public long version() { return history.version(); }
    @Override public Iterator<Shape> iterator() { return layers.snapshot().iterator(); }

    public void subscribe(Subscriber listener) { events.subscribe(listener); }
    public void unsubscribe(Subscriber listener) { events.unsubscribe(listener); }

    public void add(Shape shape) { edit(() -> history.execute(new Command.Add(shape))); }
    public void delete(Collection<Integer> group) { edit(() -> history.execute(new Command.Delete(group))); }
    public void move(Collection<Integer> group, int dx, int dy) {
        edit(() -> history.execute(new Command.Move(group, dx, dy)));
    }
    public void style(Collection<Integer> group, Integer rgb, Boolean fill) {
        edit(() -> history.execute(new Command.Style(group, rgb, fill)));
    }

    public boolean canUndo() { return history.canUndo(); }
    public boolean canRedo() { return history.canRedo(); }
    public void undo() { edit(history::undo); }
    public void redo() { edit(history::redo); }

    // Keep the same guard during planning, mutation and notification.
    private void edit(java.util.function.Supplier<Diff> operation) {
        if (editing) throw new IllegalStateException("Вложенное изменение рисунка");
        editing = true;
        try {
            Diff diff = operation.get();
            if (diff != null) events.publish(diff);
        } finally { editing = false; }
    }

    void load(List<Shape> values) {
        if (size() != 0 || version() != 0 || canRedo() || editing) throw new IllegalStateException();
        for (Shape s : values) layers.apply(List.of(new Change(size(), null, s)));
    }
}
