package shapes;

import java.util.*;

public final class Polygon extends Shape {
    public Polygon(List<Pt> vertices, int rgb, boolean filled) {
        super(vertices,rgb,filled);
        if (points().size()<3 || new HashSet<>(points()).size()!=points().size())
            throw new IllegalArgumentException("Нужно минимум три разные вершины без повторов");
        Pt a = first(), b = points().get(1);
        long dx = b.x()-a.x(), dy = b.y()-a.y();
        boolean collinear = points().stream().allMatch(p ->
                dx*(p.y()-a.y()) == dy*(p.x()-a.x()));
        if (collinear) throw new IllegalArgumentException("Все вершины лежат на одной прямой");
    }

    @Override public boolean fillable() { return true; }

    @Override protected Polygon copy(List<Pt> p, int rgb, boolean filled) {
        return new Polygon(p,rgb,filled);
    }

    @Override public boolean includes(Pt p) {
        boolean inside = false;
        Pt a = points().get(points().size()-1);
        for (Pt b : points()) {
            if (p.distanceTo(a,b)<=3) return true;
            if ((a.y()>p.y()) != (b.y()>p.y())) {
                double x = a.x() + (double)(p.y()-a.y())*(b.x()-a.x())/(b.y()-a.y());
                if (p.x()<x) inside = !inside;
            }
            a = b;
        }
        return inside;
    }
}
