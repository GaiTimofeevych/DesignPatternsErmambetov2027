package shapes;

import java.util.*;

public final class Polygon extends Shape {
    public Polygon(List<Pt> vertices, int rgb, boolean filled) {
        super(vertices,rgb,filled);
        if (vertices().size()<3 || new HashSet<>(vertices()).size()!=vertices().size())
            throw new IllegalArgumentException("Нужно минимум три разные вершины без повторов");
        Pt pivot = vertices().get(0);
        Shift edge = Shift.between(pivot,vertices().get(1));
        boolean collinear = vertices().stream().allMatch(p ->
                (long)edge.horizontal()*(p.y()-pivot.y()) == (long)edge.vertical()*(p.x()-pivot.x()));
        if (collinear) throw new IllegalArgumentException("Все вершины лежат на одной прямой");
    }

    public List<Pt> vertices() { return points(); }

    @Override public boolean fillable() { return true; }

    @Override protected Polygon copy(List<Pt> p, int rgb, boolean filled) {
        return new Polygon(p,rgb,filled);
    }

    @Override public boolean includes(Pt p) {
        boolean inside = false;
        Pt a = vertices().get(vertices().size()-1);
        for (Pt b : vertices()) {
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
