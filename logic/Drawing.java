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
    private long version;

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

    public void subscribe(Subscriber listener) { events.subscribe(listener); }
    public void unsubscribe(Subscriber listener) { events.unsubscribe(listener); }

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
        if (editing) throw new IllegalStateException("Вложенное изменение рисунка");
        editing = true;
        try { return layers.plan(group, operation); }
        finally { editing = false; }
    }

    void load(List<Shape> values) {
        if (size() != 0 || version != 0) throw new IllegalStateException();
        layers.load(values);
    }

    /** Temporary bridge for the original undo manager. Only accepts a complete, applicable edit. */
    public void replay(Diff diff, boolean reverse) {
        List<Change> changes = reverse
                ? diff.changes().stream().map(Change::reverse).toList() : diff.changes();
        layers.validate(changes);
        edit(changes);
    }

    private void edit(List<Change> changes) {
        if (editing) throw new IllegalStateException("Вложенное изменение рисунка");
        if (changes.isEmpty()) return;
        Diff diff = new Diff(version, version + 1, changes);
        editing = true;
        try {
            layers.apply(diff);
            version = diff.to();
            events.publish(diff);
        } finally { editing = false; }
    }
}
