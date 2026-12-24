package view;

import java.util.Optional;
import shapes.*;

public abstract class DragTool<S extends Shape> extends Tool<S> {
    protected DragTool(String name, Class<S> type) { super(name,type); }
    protected abstract S create(Pt start, Pt end, Style style);

    @Override public final Optional<Draft<S>> begin(Pt start, Style style) {
        return Optional.of(new Draft<S>() {
            private Optional<S> preview = Optional.empty();
            private boolean released;

            public void hover(Pt p) {
                try { preview = Optional.of(build(p)); }
                catch (IllegalArgumentException invalid) { preview = Optional.empty(); }
            }
            private S build(Pt p) {
                return create(start, start.equals(p) ? start.plus(25,25) : p, style);
            }
            public boolean needsRelease() { return !released; }
            public void release(Pt p) {
                preview = Optional.of(build(p));
                released = true;
            }
            public Optional<S> result() { return released ? preview : Optional.empty(); }
            public void preview(Ink ink) { preview.ifPresent(s -> paint(s,ink)); }
        });
    }
}
