package logic;

import java.util.*;
import java.util.function.Consumer;
import logic.Diff.Change;
import shapes.*;

/** Single-threaded document. Listeners may read or unsubscribe, never edit. */
public final class Drawing implements Iterable<Shape> {
    private final int width, height;
    private final ShapeList layers = new ShapeList();
    private final Set<Consumer<Diff>> listeners = new LinkedHashSet<>();
    private boolean notifying, planning;
    private long version, lastId;
    private final Deque<Command> done = new ArrayDeque<>();
    private final Deque<Command> undone = new ArrayDeque<>();

    private final Read read = new Read();
    public Read read() { return read; }

    /** Stable live projection. This is a different object, never a castable Drawing. */
    public final class Read implements Iterable<Shape> {
        private Read() {}
        public int width() { return width; }
        public int height() { return height; }
        public int size() { return layers.size(); }
        public Shape get(int index) { return layers.get(index); }
        public int hit(Pt p) { return layers.hit(p); }
        public long version() { return version; }
        public List<Shape> snapshot() { return layers.snapshot(); }
        public Iterator<Shape> iterator() { return Drawing.this.iterator(); }
        public void subscribe(Consumer<Diff> listener) { Drawing.this.subscribe(listener); }
        public void unsubscribe(Consumer<Diff> listener) { Drawing.this.unsubscribe(listener); }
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
    public long version() { return version; }
    @Override public Iterator<Shape> iterator() { return layers.snapshot().iterator(); }

    public void subscribe(Consumer<Diff> listener) { listeners.add(Objects.requireNonNull(listener)); }
    public void unsubscribe(Consumer<Diff> listener) { listeners.remove(listener); }

    public void add(Shape shape) {
        edit(List.of(new Change(size(), null, Objects.requireNonNull(shape))));
    }

    public void delete(Collection<Integer> group) {
        edit(plan(group, s -> null));
    }

    public void move(Collection<Integer> group, int dx, int dy) {
        edit(plan(group, s -> s.move(dx, dy)));
    }

    public void style(Collection<Integer> group, Integer rgb, Boolean fill) {
        edit(plan(group, s -> s.style(rgb, fill)));
    }

    // An extension may call back into the document from Shape.copy or from an iterator.
    private List<Change> plan(Collection<Integer> group, java.util.function.UnaryOperator<Shape> operation) {
        if (notifying || planning) throw new IllegalStateException("Вложенное изменение рисунка");
        planning = true;
        try { return layers.plan(group, operation); }
        finally { planning = false; }
    }

    void load(List<Shape> values) {
        if (size() != 0 || version != 0) throw new IllegalStateException();
        for (Shape s : values) layers.apply(List.of(new Change(size(), null, s)));
    }

    private void edit(List<Change> changes) {
        if (notifying || planning) throw new IllegalStateException("Вложенное изменение рисунка");
        if (changes.isEmpty()) return;
        Command command = new Command(version, ++lastId, changes);
        Diff diff = command.execute(layers);
        done.push(command);
        undone.clear();
        publish(diff);
    }

    public boolean canUndo() { return !done.isEmpty(); }
    public boolean canRedo() { return !undone.isEmpty(); }

    public void undo() {
        if (notifying || planning) throw new IllegalStateException("Вложенное изменение рисунка");
        if (!canUndo()) return;
        Command command = done.pop();
        Diff diff = command.undo(layers);
        undone.push(command);
        publish(diff);
    }

    public void redo() {
        if (notifying || planning) throw new IllegalStateException("Вложенное изменение рисунка");
        if (!canRedo()) return;
        Command command = undone.pop();
        Diff diff = command.execute(layers);
        done.push(command);
        publish(diff);
    }

    private void publish(Diff diff) {
        version = diff.to();
        notifying = true;
        try {
            for (var listener : List.copyOf(listeners)) {
                try { listener.accept(diff); }
                catch (RuntimeException error) {
                    System.getLogger("Drawing").log(System.Logger.Level.WARNING, "Сбой подписчика", error);
                }
            }
        } finally { notifying = false; }
    }
}
