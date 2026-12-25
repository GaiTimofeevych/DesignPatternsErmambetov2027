package shapes;

import java.util.List;

/** В исходном Draw класс Circle задаёт эллипс по двум углам рамки. */
public final class Circle extends Shape {
    public Circle(Pt anchor, Pt opposite, int rgb, boolean fill) {
        super(List.of(anchor,opposite), rgb, fill);
        if (anchor.x() == opposite.x() || anchor.y() == opposite.y())
            throw new IllegalArgumentException("Нужны ненулевые ширина и высота");
    }

    @Override public boolean fillable() { return true; }

    @Override protected Circle copy(List<Pt> p, int rgb, boolean fill) {
        return new Circle(p.get(0), p.get(1), rgb, fill);
    }

    @Override public boolean includes(Pt p) {
        Bounds box = bounds();
        double u = (2.0*(p.x()-box.topLeft().x()) - box.width()) / (box.width()+4);
        double v = (2.0*(p.y()-box.topLeft().y()) - box.height()) / (box.height()+4);
        return u*u + v*v <= 1;
    }
}
