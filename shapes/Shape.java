package shapes;

import java.util.List;

/** Immutable. Subclasses must preserve their type and attributes in copy. */
public abstract class Shape {
    private final List<Pt> points;
    private final int rgb;

    private final boolean filled;

    protected Shape(List<Pt> points, int rgb) {
        this(points, rgb, false);
    }

    protected Shape(List<Pt> points, int rgb, boolean filled) {
        this.filled = filled;
        this.points = List.copyOf(points);
        if (this.points.isEmpty()) throw new IllegalArgumentException("Нет опорных точек");
        this.rgb = rgb | 0xff000000;
    }

    public final List<Pt> points() { return points; }
    public final Bounds bounds() { return Bounds.enclosing(points); }
    public final Pt first() { return points.get(0); }
    public final int rgb() { return rgb; }
    public boolean fillable() { return false; }
    public final boolean filled() { return fillable() && filled; }

    public final Shape move(Shift shift) {
        if (shift.equals(Shift.NONE)) return this;
        return checkedCopy(points.stream().map(shift::applyTo).toList(), rgb, filled());
    }

    public final Shape style(Integer color, Boolean fill) {
        int next = color == null ? rgb : color | 0xff000000;
        boolean solid = fill == null || !fillable() ? filled() : fill;
        return next == rgb && solid == filled() ? this : checkedCopy(points, next, solid);
    }

    private Shape checkedCopy(List<Pt> geometry, int color, boolean fill) {
        Shape result = copy(geometry, color, fill);
        if (result == null || result.getClass() != getClass() || !result.points().equals(geometry)
                || result.fillable() != fillable() || result.rgb() != color || result.filled() != fill)
            throw new IllegalArgumentException("Нарушен контракт Shape.copy");
        return result;
    }

    protected abstract Shape copy(List<Pt> points, int rgb, boolean filled);
    public abstract boolean includes(Pt point);
}
