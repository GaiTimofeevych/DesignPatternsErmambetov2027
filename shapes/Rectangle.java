package shapes;

import java.util.List;

public final class Rectangle extends Shape {
    public Rectangle(Pt anchor, Pt opposite, int rgb, boolean fill) {
        super(List.of(anchor,opposite), rgb, fill);
        if (anchor.x() == opposite.x() || anchor.y() == opposite.y())
            throw new IllegalArgumentException("Нужны ненулевые ширина и высота");
    }

    @Override public boolean fillable() { return true; }

    @Override protected Rectangle copy(List<Pt> p, int rgb, boolean fill) {
        return new Rectangle(p.get(0), p.get(1), rgb, fill);
    }

    @Override public boolean includes(Pt p) {
        return bounds().contains(p, 2);
    }
}
