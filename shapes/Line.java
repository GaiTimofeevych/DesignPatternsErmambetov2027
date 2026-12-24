package shapes;

import java.util.List;

public final class Line extends Shape {
    public Line(Pt origin, Pt destination, int rgb) { super(List.of(origin,destination), rgb); }

    public Pt origin() { return first(); }
    public Pt destination() { return points().get(1); }

    @Override protected Line copy(List<Pt> p, int rgb, boolean fill) {
        return new Line(p.get(0), p.get(1), rgb);
    }

    @Override public boolean includes(Pt p) {
        return p.distanceTo(origin(), destination()) <= 3;
    }
}
