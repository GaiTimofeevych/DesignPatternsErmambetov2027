package shapes;

import java.util.List;

/** Axis-aligned extent of control points. A line may have zero width or height. */
public record Bounds(Pt topLeft, Pt bottomRight) {
    public Bounds {
        if (topLeft.x() > bottomRight.x() || topLeft.y() > bottomRight.y())
            throw new IllegalArgumentException("Перепутаны границы");
    }

    public static Bounds enclosing(List<Pt> points) {
        if (points.isEmpty()) throw new IllegalArgumentException("Нет опорных точек");
        Pt seed = points.get(0);
        int left = seed.x(), right = left, top = seed.y(), bottom = top;
        for (Pt p : points) {
            left = Math.min(left, p.x());
            right = Math.max(right, p.x());
            top = Math.min(top, p.y());
            bottom = Math.max(bottom, p.y());
        }
        return new Bounds(new Pt(left, top), new Pt(right, bottom));
    }

    public int width() { return bottomRight.x() - topLeft.x(); }
    public int height() { return bottomRight.y() - topLeft.y(); }

    public boolean contains(Pt p, int margin) {
        if (margin < 0) throw new IllegalArgumentException("Отрицательный допуск");
        return p.x() >= (long)topLeft.x() - margin && p.x() <= (long)bottomRight.x() + margin
                && p.y() >= (long)topLeft.y() - margin && p.y() <= (long)bottomRight.y() + margin;
    }

    public List<Pt> corners() {
        return List.of(topLeft, new Pt(bottomRight.x(),topLeft.y()),
                bottomRight, new Pt(topLeft.x(),bottomRight.y()));
    }
}
