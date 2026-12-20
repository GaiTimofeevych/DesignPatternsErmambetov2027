package shapes;

import java.util.List;

public final class Rectangle extends Shape {
    public Rectangle(Pt a, Pt b, int rgb, boolean fill) {
        super(List.of(a,b), rgb, fill);
        if (a.x() == b.x() || a.y() == b.y())
            throw new IllegalArgumentException("Нужны ненулевые ширина и высота");
    }

    @Override public boolean fillable() { return true; }

    @Override protected Rectangle copy(List<Pt> p, int rgb, boolean fill) {
        return new Rectangle(p.get(0), p.get(1), rgb, fill);
    }

    @Override public boolean includes(Pt p) {
        Pt a = first(), b = points().get(1);
        return p.x() >= Math.min(a.x(),b.x())-2 && p.x() <= Math.max(a.x(),b.x())+2
            && p.y() >= Math.min(a.y(),b.y())-2 && p.y() <= Math.max(a.y(),b.y())+2;
    }
}
