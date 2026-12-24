package shapes;

/** A displacement has no absolute position and may span the entire coordinate range. */
public record Shift(int horizontal, int vertical) {
    public static final Shift NONE = new Shift(0, 0);

    public static Shift between(Pt origin, Pt destination) {
        return new Shift(destination.x() - origin.x(), destination.y() - origin.y());
    }

    public Pt applyTo(Pt point) {
        return point.plus(horizontal, vertical);
    }
}
