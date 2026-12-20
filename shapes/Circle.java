package shapes;

import java.util.List;

/** Legacy name: the two points bound an ellipse. */
public final class Circle extends Shape {
    public Circle(Pt a, Pt b, int rgb, boolean fill) {
        super(List.of(a,b), rgb, fill);
        if (a.x() == b.x() || a.y() == b.y())
            throw new IllegalArgumentException("Нужны ненулевые ширина и высота");
    }

    @Override public boolean fillable() { return true; }

    @Override protected Circle copy(List<Pt> p, int rgb, boolean fill) {
        return new Circle(p.get(0), p.get(1), rgb, fill);
    }

    @Override public boolean includes(Pt p) {
        Pt a = first(), b = points().get(1);
        double u = (2.0*p.x()-a.x()-b.x()) / (Math.abs(a.x()-b.x())+4);
        double v = (2.0*p.y()-a.y()-b.y()) / (Math.abs(a.y()-b.y())+4);
        return u*u + v*v <= 1;
    }
}
