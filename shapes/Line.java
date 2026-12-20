package shapes;

import java.util.List;

public final class Line extends Shape {
    public Line(Pt a, Pt b, int rgb) { super(List.of(a,b), rgb); }

    @Override protected Line copy(List<Pt> p, int rgb, boolean fill) {
        return new Line(p.get(0), p.get(1), rgb);
    }

    @Override public boolean includes(Pt p) {
        return p.distanceTo(first(), points().get(1)) <= 3;
    }
}
